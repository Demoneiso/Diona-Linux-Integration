package dev.diona.linux.host

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.diona.linux.deb.DebPackageInspector
import dev.diona.linux.deb.DebianPackageMetadata
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.launch

/**
 * Entry point used by InstallerX Revived's Diona Debian hand-off.
 * Debian maintainer scripts are executed only by dpkg/apt inside a DroidSpaces guest.
 */
class DebPackageActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val packageUri = intent?.data
        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val metadata = remember { mutableStateOf<DebianPackageMetadata?>(null) }
            val error = remember { mutableStateOf<String?>(null) }
            val installStatus = remember { mutableStateOf<String?>(null) }
            val installFailed = remember { mutableStateOf(false) }
            val containers = remember { mutableStateOf<List<DistroContainer>>(emptyList()) }
            val selectedContainer = remember { mutableStateOf<DistroContainer?>(null) }
            val loadingContainers = remember { mutableStateOf(false) }
            val installing = remember { mutableStateOf(false) }
            val showContainerPicker = remember { mutableStateOf(false) }
            val showInstallConfirmation = remember { mutableStateOf(false) }

            LaunchedEffect(packageUri) {
                if (packageUri == null) {
                    error.value = "Installer did not provide a package URI"
                    return@LaunchedEffect
                }
                runCatching { inspect(packageUri) }
                    .onSuccess { metadata.value = it }
                    .onFailure { error.value = it.message ?: "Invalid Debian package" }
            }

            fun beginInstall(container: DistroContainer) {
                val pkg = metadata.value ?: return
                val uri = packageUri ?: return
                selectedContainer.value = container
                showInstallConfirmation.value = false
                installing.value = true
                installStatus.value = "Передача пакета в Linux-контейнер…"
                installFailed.value = false
                scope.launch {
                    runCatching {
                        DroidSpacesInstaller.install(
                            contentResolver = context.contentResolver,
                            uri = uri,
                            packageArchitecture = pkg.architecture,
                            container = container,
                        )
                    }.onSuccess {
                        installStatus.value = "Установка завершена в ${container.name}.\n$it"
                    }.onFailure {
                        installStatus.value = it.message ?: "Не удалось установить пакет"
                        installFailed.value = true
                    }
                    installing.value = false
                }
            }

            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Debian package", style = MaterialTheme.typography.headlineMedium)
                        when {
                            error.value != null -> Text(
                                error.value!!,
                                color = MaterialTheme.colorScheme.error,
                            )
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
                                    "Пакет будет установлен через apt/dpkg внутри выбранного DroidSpaces-контейнера. " +
                                        "Скрипты пакета не запускаются в Android.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    enabled = !installing.value && !loadingContainers.value,
                                    onClick = {
                                        loadingContainers.value = true
                                        installStatus.value = null
                                        scope.launch {
                                            runCatching {
                                                DroidSpacesInstaller.findCompatibleContainers()
                                            }.onSuccess { found ->
                                                containers.value = found
                                                when (found.size) {
                                                    0 -> {
                                                        installStatus.value =
                                                            "Не найден запущенный Debian/Ubuntu-контейнер с apt-get. " +
                                                            "Проверь, что DroidSpaces backend установлен и контейнер запущен."
                                                        installFailed.value = true
                                                    }
                                                    1 -> {
                                                        selectedContainer.value = found.single()
                                                        showInstallConfirmation.value = true
                                                    }
                                                    else -> showContainerPicker.value = true
                                                }
                                            }.onFailure {
                                                installStatus.value = it.message ?: "Не удалось проверить DroidSpaces"
                                                installFailed.value = true
                                            }
                                            loadingContainers.value = false
                                        }
                                    },
                                ) {
                                    Text("Установить в DroidSpaces")
                                }
                                if (loadingContainers.value || installing.value) {
                                    CircularProgressIndicator()
                                }
                                installStatus.value?.let {
                                    Text(
                                        it,
                                        color = if (installFailed.value) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showContainerPicker.value) {
                AlertDialog(
                    onDismissRequest = { showContainerPicker.value = false },
                    title = { Text("Выбери Linux-контейнер") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            containers.value.forEach { container ->
                                TextButton(
                                    onClick = {
                                        selectedContainer.value = container
                                        showContainerPicker.value = false
                                        showInstallConfirmation.value = true
                                    },
                                ) {
                                    Text("${container.name} · ${container.architecture}")
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showContainerPicker.value = false }) {
                            Text("Отмена")
                        }
                    },
                )
            }

            if (showInstallConfirmation.value) {
                val container = selectedContainer.value
                AlertDialog(
                    onDismissRequest = { showInstallConfirmation.value = false },
                    title = { Text("Установить Debian-пакет?") },
                    text = {
                        Text(
                            "Контейнер: ${container?.name ?: "—"}. " +
                                "apt-get разрешит зависимости. Maintainer scripts будут выполнены с root " +
                                "правами только внутри контейнера.",
                        )
                    },
                    confirmButton = {
                        Button(
                            enabled = container != null,
                            onClick = { container?.let(::beginInstall) },
                        ) {
                            Text("Установить")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showInstallConfirmation.value = false }) {
                            Text("Отмена")
                        }
                    },
                )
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
                require(total <= 256 * 1024 * 1024) {
                    "Debian package exceeds the 256 MiB inspection limit"
                }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        return DebPackageInspector.inspect(bytes)
    }
}
