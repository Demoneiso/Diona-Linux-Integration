# InstallerX Revived integration boundary

Research target: https://github.com/wxxsfxyzm/InstallerX-Revived

## What InstallerX actually installs

InstallerX Revived is an Android package installer. Its documented formats are APK, APKS, APKM, XAPK, APKs contained in ZIP archives, and batches of APK files. Its privileged executor uses Android's `PackageInstaller` APIs and `PackageInstaller.SessionParams`.

A Debian `.deb` is not an Android application package. Passing a Debian archive to InstallerX or Android's PackageInstaller would be incorrect: Android cannot register a Linux ELF executable as an Android package or Activity.

## Intended division of responsibility

- Diona Linux handles Debian package metadata, dependency resolution, installation, upgrades and removal inside the ARM64 Debian userspace using Debian-native `dpkg`/APT.
- Diona Linux exposes installed desktop entries through Android launcher integration and starts their commands through the Linux runtime.
- InstallerX remains the Android APK installer. A future bridge may hand InstallerX a generated Android companion APK only if that APK has a real, well-defined Android-side purpose. It must not be a fake wrapper presented as the Linux executable itself.

## Source and license constraints

InstallerX Revived is GPL-3.0-only and documents JDK 25 plus authenticated GitHub Packages access for its Miuix snapshot dependencies. This repository currently does not copy, fork, embed or redistribute InstallerX source. A future source-level fork or embedded derivative must be separately reviewed for GPL-3.0 compliance and its own build/toolchain requirements.

## Current status

No InstallerX adapter is implemented. The integration is intentionally deferred until there is a concrete Android APK artifact to hand off and a supported upstream API or an explicitly maintained fork. Debian package operations remain separate from Android PackageInstaller.
