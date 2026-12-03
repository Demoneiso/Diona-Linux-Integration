#!/usr/bin/env python3
"""Apply the Diona .deb hand-off to a checked-out InstallerX Revived tree."""
from pathlib import Path
import sys

root = Path(sys.argv[1] if len(sys.argv) > 1 else ".").resolve()
manifest = root / "app/src/main/AndroidManifest.xml"
activity = root / "app/src/main/java/com/rosan/installer/ui/activity/InstallerActivity.kt"
if not manifest.is_file() or not activity.is_file():
    raise SystemExit("Not an InstallerX Revived checkout: required files are missing")

m = manifest.read_text()
a = activity.read_text()
manifest_marker = '''        <activity
            android:name="com.rosan.installer.ui.activity.InstallerActivity"'''
intent_filter = '''            <intent-filter>
                <action android:name="android.intent.action.VIEW" />
                <category android:name="android.intent.category.DEFAULT" />
                <data android:scheme="content" android:mimeType="application/vnd.debian.binary-package" />
            </intent-filter>

'''
if "application/vnd.debian.binary-package" not in m:
    if manifest_marker not in m:
        raise SystemExit("InstallerActivity manifest marker not found; upstream changed")
    m = m.replace(manifest_marker, manifest_marker, 1)
    # Insert into InstallerActivity immediately before its existing intent filters.
    activity_start = m.index(manifest_marker)
    filter_pos = m.index("            <intent-filter>", activity_start)
    m = m[:filter_pos] + intent_filter + m[filter_pos:]

oncreate_marker = '''        super.onCreate(savedInstanceState)
        Timber.d("onCreate. SavedInstanceState is'''
oncreate_replacement = '''        super.onCreate(savedInstanceState)
        if (forwardDebToDiona(intent)) return
        Timber.d("onCreate. SavedInstanceState is'''
if "forwardDebToDiona(intent)" not in a:
    if oncreate_marker not in a:
        raise SystemExit("InstallerActivity onCreate marker not found; upstream changed")
    a = a.replace(oncreate_marker, oncreate_replacement, 1)

method_marker = "    private suspend fun recoverFromAndroid17SelfUpdate(): Boolean {"
method = '''    /**
     * Debian archives are not Android packages. Delegate before session creation,
     * parsing, authorization, or PackageInstaller is involved.
     */
    private fun forwardDebToDiona(source: Intent?): Boolean {
        val uri = source?.data ?: return false
        val displayName = contentResolver.query(
            uri,
            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
        val name = displayName ?: uri.lastPathSegment.orEmpty()
        if (!name.endsWith(".deb", ignoreCase = true)) return false

        return try {
            val target = Intent("dev.diona.linux.action.INSTALL_DEB").apply {
                setClassName(
                    "dev.diona.linux.host",
                    "dev.diona.linux.host.DebPackageActivity",
                )
                data = uri
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                source.clipData?.let { clipData = it }
            }
            startActivity(target)
            finish()
            true
        } catch (error: Exception) {
            Timber.e(error, "Unable to hand Debian package to Diona Linux")
            android.widget.Toast.makeText(
                this,
                "Diona Linux is not installed or cannot open this package",
                android.widget.Toast.LENGTH_LONG,
            ).show()
            finish()
            true
        }
    }

'''
if "private fun forwardDebToDiona" not in a:
    if method_marker not in a:
        raise SystemExit("InstallerActivity insertion marker not found; upstream changed")
    a = a.replace(method_marker, method + method_marker, 1)

manifest.write_text(m)
activity.write_text(a)
print("Diona .deb hand-off applied. APK/APKS/XAPK paths remain unchanged.")
