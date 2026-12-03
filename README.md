# Diona Linux Integration

Systemless Linux userspace integration for Android, initially targeting Nothing Phone (2) (A065), Evolution X 12.4 / Android 17, ARM64 and KernelSU-compatible root environments.

> **Experimental development.** The repository contains Debian metadata tooling, a Diona Android host app, a KernelSU module and an InstallerX Revived source overlay. The overlay forwards one .deb URI to Diona before Android package installation starts. Diona currently previews metadata only; Debian package installation, the DroidSpaces runtime adapter, Linux GUI forwarding and device validation remain pending.

## Current functionality

- Debian control metadata parsing, version comparison and .deb archive inspection.
- Safe metadata reading and archive path validation.
- Desktop-entry parsing and Exec argument tokenization without invoking a shell.
- Android metadata preview for Debian packages.
- InstallerX Revived overlay intercepting VIEW/SEND of one .deb before Android PackageInstaller and forwarding its content URI to Diona.
- Root, KernelSU, ABI, SELinux and DroidSpaces capability probing.

## Not implemented or not validated

Debian package installation/removal, dependency resolution, safe data.tar extraction, DroidSpaces runtime operations, Linux GUI forwarding and device validation are pending. CI checks the overlay against a pinned upstream revision; it does not claim a full InstallerX APK build or on-device validation.

See docs/ARCHITECTURE.md, docs/KERNELSU-MODULE.md, installerx-patch/README.md and docs/ROADMAP.md.

Upstream InstallerX Revived: https://github.com/wxxsfxyzm/InstallerX-Revived
