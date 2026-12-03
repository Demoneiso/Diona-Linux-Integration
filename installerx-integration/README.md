# InstallerX Revived → Diona Linux

This directory contains a reproducible source patch for InstallerX Revived. It does not vendor or pretend that upstream source has already been forked.

## What it changes

- Adds Debian package MIME associations to InstallerActivity.
- Intercepts .deb VIEW / INSTALL_PACKAGE / SEND intents before InstallerX resolves an Android installation session.
- Resolves the display name for content URIs, with MIME fallback.
- Forwards the original URI to dev.diona.linux.host using the explicit action dev.diona.linux.action.INSTALL_DEB and temporary read permission.
- Leaves APK/APKS/APKM/XAPK and module flows on their original InstallerX paths.
- Never sends a Debian archive to Android PackageInstaller.

## Apply

```sh
git clone https://github.com/wxxsfxyzm/InstallerX-Revived.git
python3 installerx-integration/apply-diona-deb-handoff.py InstallerX-Revived
```

Build with upstream requirements (JDK 25 and authenticated GitHub Packages access for Miuix dependencies). Never commit credentials.

## Current boundary

Diona Linux has an exported DebPackageActivity that accepts this explicit hand-off and inspects metadata. It does not yet execute dpkg/APT installation. This patch completes intent routing, not end-to-end package installation. The next stage is a confirmed Debian backend operation with dependency resolution inside the Debian rootfs.

## Security

- Preserves content URI read grants.
- Targets Diona by explicit package name; do not expose a generic shell endpoint.
- Maintainer scripts must run only inside Debian rootfs.
- No global SELinux permissive mode or /system /vendor modifications.
- InstallerX Revived is GPL-3.0-only; preserve upstream license and copyright notices in distributed derivatives.
