package dev.diona.linux.host

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.diona.linux.deb.DebPackageInspector
import dev.diona.linux.deb.DebianPackageMetadata
import java.io.ByteArrayOutputStream

/**
 * Entry point used by InstallerX Revived's Diona Debian hand-off.
 * This activity only inspects metadata; it never sends a .deb to Android PackageInstaller.
 */
class DebPackageActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val packageUri = intent?.data
        setContent {
            val metadata = remember { mutableStateOf<DebianPackageMetadata?>(null) }
            val error = remember { mutableStateOf<String?>(null) }
            LaunchedEffect(packageUri) {
                if (packageUri == null) {
                    error.value = "Installer did not provide a package URI"
                    return@LaunchedEffect
                }
                runCatching { inspect(packageUri) }
                    .onSuccess { metadata.value = it }
                    .onFailure { error.value = it.message ?: "Invalid Debian package" }
            }
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Debian package", style = MaterialTheme.typography.headlineMedium)
                        when {
                            error.value != null -> Text(error.value!!, color = MaterialTheme.colorScheme.error)
                            metadata.value == null -> Text("Reading package metadata…")
                            else -> metadata.value!!.let { pkg ->
                                Text(pkg.packageName, style = MaterialTheme.typography.titleLarge)
                                Text("Version: ${pkg.version.value}")
                                Text("Architecture: ${pkg.architecture}")
                                pkg.section?.let { Text("Section: $it") }
                                pkg.installedSizeKiB?.let { Text("Installed size: $it KiB") }
                                pkg.description?.let { Text(it) }
                                pkg.preDepends?.let { Text("Pre-Depends: $it") }
                                pkg.depends?.let { Text("Depends: $it") }
                                Text(
                                    "Package inspection is available. Debian installation is not enabled yet; " +
                                        "the file has not been installed or modified.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun inspect(uri: Uri): DebianPackageMetadata {
        val input = contentResolver.openInputStream(uri)
            ?: error("Cannot open the selected .deb file")
        val bytes = input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                total += count
                require(total <= 256 * 1024 * 1024) { "Debian package exceeds the 256 MiB inspection limit" }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        return DebPackageInspector.inspect(bytes)
    }
}
