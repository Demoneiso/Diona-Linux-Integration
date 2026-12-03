#!/usr/bin/env python3
"""Apply an idempotent Debian hand-off and resilient Maven mirror overlay."""
from pathlib import Path
import sys

root = Path(sys.argv[1] if len(sys.argv) > 1 else ".").resolve()
manifest_path = root / "app/src/main/AndroidManifest.xml"
activity_path = root / "app/src/main/java/com/rosan/installer/ui/activity/InstallerActivity.kt"
settings_path = root / "settings.gradle.kts"
versions_path = root / "gradle/libs.versions.toml"
build_config_path = root / "build-plugins/src/main/kotlin/BuildConfig.kt"
gradle_properties_path = root / "gradle.properties"
mimes = ("application/vnd.debian.binary-package", "application/x-debian-package")
if not manifest_path.is_file() or not activity_path.is_file() or not settings_path.is_file():
    raise SystemExit("Not an InstallerX Revived checkout: required files are missing")
manifest, activity, settings = manifest_path.read_text(), activity_path.read_text(), settings_path.read_text()
build_config = build_config_path.read_text()
gradle_properties = gradle_properties_path.read_text()
versions = versions_path.read_text()

# Maven Central can rate-limit CI runners. Keep the mirror first so plugin and
# library transitive dependencies have a second source before the public portals.
mirror = '        maven { setUrl("https://maven.aliyun.com/repository/public/") }'
if mirror not in settings:
    settings = settings.replace(
        "    repositories {\n        // maven { setUrl(\"https://maven.aliyun.com/repository/public/\") }",
        "    repositories {\n" + mirror + "\n        // maven { setUrl(\"https://maven.aliyun.com/repository/public/\") }",
        1,
    )
    settings = settings.replace(
        "    repositories {\n        // maven { setUrl(\"https://maven.aliyun.com/repository/public/\") }",
        "    repositories {\n" + mirror + "\n        // maven { setUrl(\"https://maven.aliyun.com/repository/public/\") }",
        1,
    )
if "maven.aliyun.com/repository/public/" not in settings:
    raise SystemExit("Could not insert Maven mirror into settings.gradle.kts")

# The pinned InstallerX revision points at a private Miuix SNAPSHOT in GitHub
# Packages. Use the public Maven Central release line so CI needs no personal
# token or cross-repository package permissions.
snapshot_version = 'miuix = "0.9.4-9d4b9c85-SNAPSHOT"'
central_version = 'miuix = "0.9.5-beta03"'
if snapshot_version in versions:
    versions = versions.replace(snapshot_version, central_version, 1)
elif central_version not in versions:
    raise SystemExit("Unexpected Miuix version catalog entry")

# Miuix 0.9.5-beta03 requires Android compile SDK 37.2. Keep target SDK
# unchanged; only expose the newer compile-time API surface.
if "const val COMPILE_SDK_MINOR = 0" in build_config:
    build_config = build_config.replace(
        "const val COMPILE_SDK_MINOR = 0",
        "const val COMPILE_SDK_MINOR = 1",
        1,
    )
elif "const val COMPILE_SDK_MINOR = 1" not in build_config:
    raise SystemExit("Unexpected InstallerX compile SDK minor configuration")

# Android 37.2 is not yet listed by the public SDK manager. Build against
# the available 37.1 platform and let compilation verify actual API usage;
# disable only AGP's AAR metadata gate, not Kotlin/Java/resource compilation.
if "android.experimental.disableCompileSdkChecks=true" not in gradle_properties:
    gradle_properties += "\\nandroid.experimental.disableCompileSdkChecks=true\\n"

# The plugin marker lookup can fail on CI mirrors even when the Kotlin plugin
# implementation is available from Maven Central. Map the marker directly to
# JetBrains' published implementation module.
resolution = """    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "org.jetbrains.kotlin.plugin.serialization") {
                useModule("org.jetbrains.kotlin:kotlin-serialization:${requested.version}")
            } else if (requested.id.id == "com.google.devtools.ksp") {
                useModule("com.google.devtools.ksp:symbol-processing-gradle-plugin:${requested.version}")
            }
        }
    }
"""
if "org.jetbrains.kotlin:kotlin-serialization:" not in settings:
    anchor = "pluginManagement {\n"
    if anchor not in settings:
        raise SystemExit("pluginManagement block marker changed upstream")
    settings = settings.replace(anchor, anchor + resolution, 1)

# build-plugins is an included build with independent repository declarations.
# Add the same mirror there so convention-plugin dependencies can resolve.
build_plugins_settings = root / "build-plugins/settings.gradle.kts"
if build_plugins_settings.is_file():
    included = build_plugins_settings.read_text()
    mirror_line = '        maven { setUrl("https://maven.aliyun.com/repository/public/") }'
    if mirror_line not in included:
        included = included.replace(
            "    repositories {\n",
            "    repositories {\n" + mirror_line + "\n",
        )
    build_plugins_settings.write_text(included)

if not all(mime in manifest for mime in mimes):
    marker = '            android:name="com.rosan.installer.ui.activity.InstallerActivity"'
    start = manifest.find(marker)
    end = manifest.find("        </activity>", start)
    if start < 0 or end < 0:
        raise SystemExit("InstallerActivity manifest marker changed upstream")
    filters = ""
    for mime in mimes:
        filters += f'''            <intent-filter>
                <action android:name="android.intent.action.VIEW" />
                <category android:name="android.intent.category.DEFAULT" />
                <data android:scheme="content" android:mimeType="{mime}" />
            </intent-filter>
            <intent-filter>
                <action android:name="android.intent.action.SEND" />
                <category android:name="android.intent.category.DEFAULT" />
                <data android:mimeType="{mime}" />
            </intent-filter>
'''
    manifest = manifest[:end] + filters + manifest[end:]

old = '''        super.onCreate(savedInstanceState)
        Timber.d("onCreate. SavedInstanceState is'''
new = '''        super.onCreate(savedInstanceState)
        if (forwardDebToDiona(intent)) return
        Timber.d("onCreate. SavedInstanceState is'''
if "forwardDebToDiona(intent)" not in activity:
    if old not in activity:
        raise SystemExit("InstallerActivity onCreate marker changed upstream")
    activity = activity.replace(old, new, 1)

lifecycle_marker = "    private suspend fun recoverFromAndroid17SelfUpdate(): Boolean {"
hook = '''    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (forwardDebToDiona(intent)) return
    }

'''
if "override fun onNewIntent(intent: Intent)" not in activity:
    if lifecycle_marker not in activity:
        raise SystemExit("InstallerActivity lifecycle marker changed upstream")
    activity = activity.replace(lifecycle_marker, hook + lifecycle_marker, 1)

method = f'''    /**
     * Delegate Debian archives before APK resolution or PackageInstaller sessions.
     */
    @Suppress("DEPRECATION")
    private fun forwardDebToDiona(source: Intent?): Boolean {{
        if (source == null) return false
        val mimeType = source.type?.substringBefore(';')?.lowercase()
        val debMime = mimeType == "application/vnd.debian.binary-package" ||
            mimeType == "application/x-debian-package"
        val uri = when (source.action) {{
            Intent.ACTION_SEND -> (source.getParcelableExtra(Intent.EXTRA_STREAM) as? android.net.Uri)
                ?: source.data ?: source.clipData?.getItemAt(0)?.uri
            Intent.ACTION_SEND_MULTIPLE -> {{
                val streams = source.getParcelableArrayListExtra<android.net.Uri>(Intent.EXTRA_STREAM)
                val candidates = streams ?: source.clipData?.let {{ clip ->
                    (0 until clip.itemCount).mapNotNull {{ clip.getItemAt(it).uri }}
                }}
                if (candidates.isNullOrEmpty()) source.data else {{
                    val debUris = candidates.filter {{ candidate ->
                        val name = contentResolver.query(candidate,
                            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                            null, null, null)?.use {{ cursor ->
                                if (cursor.moveToFirst()) cursor.getString(0) else null
                            }}
                        name?.endsWith(".deb", ignoreCase = true) == true ||
                            (candidates.size == 1 && debMime)
                    }}
                    if (debUris.isEmpty()) return false
                    if (debUris.size != 1 || candidates.size != 1) {{
                        android.widget.Toast.makeText(this,
                            "Diona Linux accepts one .deb at a time",
                            android.widget.Toast.LENGTH_LONG).show()
                        finish()
                        return true
                    }}
                    debUris.single()
                }}
            }}
            else -> source.data ?: source.clipData?.getItemAt(0)?.uri
        }} ?: return false

        val name = contentResolver.query(uri,
            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
            null, null, null)?.use {{ cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }}
        val isDeb = name?.endsWith(".deb", ignoreCase = true) == true || debMime
        if (!isDeb) return false
        if (uri.scheme != "content") {{
            android.widget.Toast.makeText(this,
                "Open the .deb through a file picker to grant URI access",
                android.widget.Toast.LENGTH_LONG).show()
            finish()
            return true
        }}
        return try {{
            val target = Intent("dev.diona.linux.action.INSTALL_DEB").apply {{
                setClassName("dev.diona.linux.host",
                    "dev.diona.linux.host.DebPackageActivity")
                data = uri
                clipData = android.content.ClipData.newRawUri("Debian package", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }}
            startActivity(target)
            finish()
            true
        }} catch (error: Exception) {{
            Timber.e(error, "Unable to hand Debian package to Diona Linux")
            android.widget.Toast.makeText(this,
                "Diona Linux is not installed or cannot open this package",
                android.widget.Toast.LENGTH_LONG).show()
            finish()
            true
        }}
    }}

'''
if "private fun forwardDebToDiona(source: Intent?)" not in activity:
    if lifecycle_marker not in activity:
        raise SystemExit("InstallerActivity method marker changed upstream")
    activity = activity.replace(lifecycle_marker, method + lifecycle_marker, 1)

manifest_path.write_text(manifest)
activity_path.write_text(activity)
versions_path.write_text(versions)
build_config_path.write_text(build_config)
gradle_properties_path.write_text(gradle_properties)
settings_path.write_text(settings)
print("Diona Debian hand-off and Maven mirror overlay applied.")
