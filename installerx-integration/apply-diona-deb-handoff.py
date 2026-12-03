#!/usr/bin/env python3
"""Apply Diona's .deb hand-off patch to an InstallerX Revived checkout."""
from pathlib import Path
import sys

ROOT = Path(sys.argv[1] if len(sys.argv) > 1 else ".")
ACTIVITY = ROOT / "app/src/main/java/com/rosan/installer/ui/activity/InstallerActivity.kt"
MANIFEST = ROOT / "app/src/main/AndroidManifest.xml"

def replace_once(path: Path, old: str, new: str) -> None:
    source = path.read_text(encoding="utf-8")
    count = source.count(old)
    if count != 1:
        raise SystemExit(f"Expected exactly one patch anchor in {path}, found {count}")
    path.write_text(source.replace(old, new, 1), encoding="utf-8")

if not ACTIVITY.is_file() or not MANIFEST.is_file():
    raise SystemExit("Not an InstallerX Revived checkout: required files are missing")

replace_once(ACTIVITY, "import android.os.Bundle\n",
             "import android.os.Bundle\nimport android.provider.OpenableColumns\n")
replace_once(
    ACTIVITY,
    '''        Timber.d("onCreate. SavedInstanceState is ${if (savedInstanceState == null) "null" else "not null"}")

        lifecycleScope.launch {''',
    '''        Timber.d("onCreate. SavedInstanceState is ${if (savedInstanceState == null) "null" else "not null"}")

        // Debian packages belong to Diona's Debian userspace, never Android PackageInstaller.
        if (routeDebPackageToDiona(intent)) {
            finish()
            return
        }

        lifecycleScope.launch {''',
)
anchor = "    private suspend fun recoverFromAndroid17SelfUpdate(): Boolean {"
handoff = '''    private fun routeDebPackageToDiona(source: Intent): Boolean {
        if (source.action !in setOf(Intent.ACTION_VIEW, Intent.ACTION_INSTALL_PACKAGE,
                Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE)) return false

        val uri = source.data ?: runCatching {
            @Suppress("DEPRECATION")
            source.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM)
        }.getOrNull() ?: return false

        val displayName = runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull().orEmpty()
        val name = displayName.ifBlank { uri.lastPathSegment.orEmpty() }
        val mime = source.type ?: contentResolver.getType(uri).orEmpty()
        val isDeb = name.endsWith(".deb", ignoreCase = true) ||
            mime.equals("application/vnd.debian.binary-package", ignoreCase = true) ||
            mime.equals("application/x-debian-package", ignoreCase = true)
        if (!isDeb) return false

        val handoff = Intent("dev.diona.linux.action.INSTALL_DEB")
            .setPackage("dev.diona.linux.host")
            .setDataAndType(uri, mime.ifBlank { "application/vnd.debian.binary-package" })
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return try {
            startActivity(handoff)
            Timber.i("Forwarded Debian package to Diona Linux: $name")
            true
        } catch (error: Exception) {
            Timber.e(error, "Diona Linux is unavailable; cannot hand off Debian package")
            toast("Diona Linux is not installed")
            true
        }
    }

'''
replace_once(ACTIVITY, anchor, handoff + anchor)

manifest = MANIFEST.read_text(encoding="utf-8")
needle = '''                <data android:mimeType="application/vnd.android.package-archive" />
                <data android:pathPattern=".*" />
                <data android:mimeType="*/*" />
            </intent-filter>'''
replacement = '''                <data android:mimeType="application/vnd.android.package-archive" />
                <data android:pathPattern=".*" />
                <data android:mimeType="*/*" />
            </intent-filter>

            <!-- Explicit Debian MIME associations; .deb is routed to Diona Linux. -->
            <intent-filter>
                <action android:name="android.intent.action.VIEW" />
                <category android:name="android.intent.category.DEFAULT" />
                <data android:scheme="content" />
                <data android:scheme="file" />
                <data android:mimeType="application/vnd.debian.binary-package" />
                <data android:mimeType="application/x-debian-package" />
            </intent-filter>'''
if manifest.count(needle) != 1:
    raise SystemExit(f"Expected exactly one manifest anchor, found {manifest.count(needle)}")
MANIFEST.write_text(manifest.replace(needle, replacement, 1), encoding="utf-8")
print("Applied Diona .deb hand-off patch to InstallerX Revived.")
