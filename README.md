# Diona Linux Integration

Systemless Linux userspace integration for Android, initially targeting Nothing Phone (2) (A065), Evolution X 12.4 / Android 17, ARM64 and KernelSU-compatible root environments.

> **Status: experimental development.** CI builds a debug Android APK and a KernelSU module ZIP. The Android app can inspect Debian package metadata from .deb files. An experimental chroot runner and a manual ARM64 Debian rootfs build workflow are included, but the rootfs is not installed automatically and device execution has not been validated. This is not yet a ready-to-use Linux desktop environment.

## Current functionality

- Parse Debian control metadata and compare Debian package versions.
- Inspect .deb ar archives and read control metadata from uncompressed, gzip or xz control archives without extracting package contents.
- Validate tar header checksums, archive paths and expanded-size limits.
- Parse freedesktop desktop entries and tokenize Exec arguments without invoking a shell.
- Preview .deb package name, version, architecture, description and dependency fields in the Android app.
- Probe root, KernelSU module, ABI, SELinux mode, chroot/unshare availability and free storage.
- Package a systemless KernelSU module with an experimental chroot runner that requires a manually provisioned Debian rootfs and a private mount namespace.

## Not implemented yet

Debian package installation/removal, dependency resolution, safe data archive extraction, automatic rootfs installation, Android launcher integration, Linux GUI forwarding and InstallerX adapter code are still pending. The chroot runner is not a full container and has not been tested on the target phone.

## Architecture

| Component | Responsibility |
| --- | --- |
| `core` | Debian metadata, .deb inspection, archive path checks and desktop-entry parsing |
| `runtime` | ARM64 Debian root filesystem and process/runtime integration |
| `module` | KernelSU module packaging, capability probe and experimental guest runner |
| `android` | Android host UI and platform integration |
| `installerx` | Future boundary adapter; InstallerX itself remains an Android APK installer |

Android's PackageManager does not install arbitrary Linux ELF executables. Linux apps must be managed as Debian packages and launched by the Linux runtime; an Android launcher entry is a host-side adapter, not a claim that the ELF is an Android APK.

See [architecture](docs/ARCHITECTURE.md), [KernelSU module status](docs/KERNELSU-MODULE.md), [InstallerX integration boundary](docs/INSTALLERX-INTEGRATION.md), and [roadmap](docs/ROADMAP.md).

## Safety model

- No writes to `/system`, `/vendor`, or other read-only Android partitions.
- No global SELinux permissive mode.
- Package maintainer scripts must run only inside the guest root.
- Root operations must be explicit, bounded and logged.
- The current chroot runner uses a private mount namespace but is not a full container.

## Development

```bash
./gradlew :core:test
./gradlew :android:app:assembleDebug
sh scripts/build-module.sh
```

GitHub Actions uploads the debug APK and KernelSU module ZIP. To build a Debian ARM64 rootfs artifact, open **Actions → Build ARM64 Debian rootfs → Run workflow**. The resulting archive is a build artifact only; do not extract it into Android system partitions. A verified on-device installer is still pending.

## Upstream

InstallerX Revived: https://github.com/wxxsfxyzm/InstallerX-Revived
