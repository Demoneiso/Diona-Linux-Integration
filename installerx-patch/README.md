# InstallerX Revived — Diona Debian hand-off

This is an overlay integration for upstream `wxxsfxyzm/InstallerX-Revived`.
It preserves the native APK/APKS/APKM/XAPK install flow and intercepts a
`.deb` before InstallerX creates an Android PackageInstaller session.

## Apply

From the repository root:

```sh
python3 /path/to/Diona-Linux-Integration/installerx-patch/apply.py .
```

The patch expects upstream files:
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/rosan/installer/ui/activity/InstallerActivity.kt`

The Diona Linux app must be installed with application ID
`dev.diona.linux.host`. The hand-off uses an explicit component and temporary
read permission for the original content URI.

## Current boundary

This implements file hand-off and safe package metadata preview. It does **not**
claim dpkg/APT installation is ready. Diona reads the archive through
ContentResolver with a 256 MiB inspection limit and uses the existing Debian
archive inspector. It never routes a Debian archive into Android PackageInstaller.

Before enabling actual installation, the Debian backend must own the copied
file, verify package architecture and rootfs state, resolve dependencies via
APT, request explicit confirmation, and run dpkg only inside the Debian rootfs.
