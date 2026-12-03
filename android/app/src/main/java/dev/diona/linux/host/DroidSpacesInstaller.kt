package dev.diona.linux.host

import android.content.ContentResolver
import android.net.Uri
import org.json.JSONObject
import java.io.InputStream
import java.util.UUID
import kotlin.concurrent.thread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DistroContainer(
    val name: String,
    val architecture: String,
)

object DroidSpacesInstaller {
    private const val BINARY = "/data/local/Droidspaces/bin/droidspaces"
    private const val OUTPUT_LIMIT = 48 * 1024

    private data class CommandResult(val code: Int, val output: String)

    suspend fun findCompatibleContainers(): List<DistroContainer> = withContext(Dispatchers.IO) {
        val probe = runRoot("test -x $BINARY")
        if (probe.code != 0) {
            throw IllegalStateException(
                probe.output.ifBlank {
                    "DroidSpaces backend is missing or root access was denied."
                }
            )
        }

        val versionProbe = runRoot("$BINARY version")
        val versionText = versionProbe.output.trim().lineSequence().lastOrNull().orEmpty()
        val majorVersion = Regex("^v?(\\d+)\\.").find(versionText)
            ?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (versionProbe.code != 0 || majorVersion == null || majorVersion < 7) {
            throw IllegalStateException(
                "Diona requires the DroidSpaces CLI v7 or newer (including --json show and --stdin run). " +
                    "Detected: ${versionText.ifBlank { "unknown" }}."
            )
        }

        val containersProbe = runRoot("$BINARY --json show")
        if (containersProbe.code != 0) {
            throw IllegalStateException(
                containersProbe.output.ifBlank { "DroidSpaces could not list running containers." }
            )
        }

        val running = runCatching {
            JSONObject(containersProbe.output).optJSONArray("running")
        }.getOrNull() ?: throw IllegalStateException("DroidSpaces returned invalid container data.")

        buildList {
            for (i in 0 until running.length()) {
                val name = running.optJSONObject(i)?.optString("name").orEmpty()
                if (name.isBlank() || !name.matches(Regex("[A-Za-z0-9._-]{1,128}"))) continue

                val guest = runRoot(
                    "$BINARY --name=${quote(name)} run sh -c " +
                        quote("command -v apt-get >/dev/null 2>&1 && dpkg --print-architecture")
                )
                val architecture = guest.output.trim().lineSequence().lastOrNull().orEmpty()
                if (guest.code == 0 && architecture.matches(Regex("[a-z0-9-]{2,32}"))) {
                    add(DistroContainer(name, architecture))
                }
            }
        }
    }

    suspend fun install(
        resolver: ContentResolver,
        uri: Uri,
        packageArchitecture: String,
        container: DistroContainer,
    ): String = withContext(Dispatchers.IO) {
        require(packageArchitecture == "all" || packageArchitecture == container.architecture) {
            "Package architecture is $packageArchitecture, but ${container.name} uses ${container.architecture}."
        }

        val fileName = "diona-${UUID.randomUUID().toString().replace("-", "")}.deb"
        val guestPath = "/tmp/$fileName"
        val stageCommand =
            "$BINARY --name=${quote(container.name)} --stdin run sh -c " +
                quote("umask 077; cat > ${quote(guestPath)}")

        val input = resolver.openInputStream(uri)
            ?: throw IllegalStateException("Cannot read the selected .deb file.")

        try {
            val staged = runRoot(stageCommand, input)
            if (staged.code != 0) {
                throw IllegalStateException(
                    staged.output.ifBlank { "Could not transfer the Debian package into the container." }
                )
            }

            val installCommand =
                "$BINARY --name=${quote(container.name)} run " +
                    "env DEBIAN_FRONTEND=noninteractive apt-get install -y " +
                    quote(guestPath)
            val installed = runRoot(installCommand)
            if (installed.code != 0) {
                throw IllegalStateException(
                    installed.output.ifBlank { "apt-get failed with exit code ${installed.code}." }
                )
            }
            installed.output.ifBlank { "Package installed in ${container.name}." }
        } finally {
            runCatching {
                runRoot(
                    "$BINARY --name=${quote(container.name)} run rm -f ${quote(guestPath)}"
                )
            }
        }
    }

    private fun runRoot(command: String, input: InputStream? = null): CommandResult {
        val process = ProcessBuilder("su", "-c", command)
            .redirectErrorStream(true)
            .start()
        val output = StringBuilder()
        val reader = thread(name = "diona-root-output") {
            process.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    synchronized(output) {
                        if (output.length < OUTPUT_LIMIT) {
                            output.append(line).append('\n')
                        }
                    }
                }
            }
        }

        try {
            process.outputStream.use { sink ->
                if (input != null) input.use { source ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val count = source.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= 256L * 1024 * 1024) {
                            "Debian package exceeds the 256 MiB transfer limit."
                        }
                        sink.write(buffer, 0, count)
                    }
                }
            }
            val code = process.waitFor()
            reader.join()
            return CommandResult(code, synchronized(output) { output.toString().trim() })
        } catch (error: Exception) {
            process.destroy()
            throw error
        }
    }

    private fun quote(value: String): String =
        "'" + value.replace("'", "'\\''") + "'"
}
