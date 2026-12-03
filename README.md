# Diona Linux Integration

Systemless Linux userspace integration for Android, initially targeting Nothing Phone (2) (A065), Evolution X 12.4 / Android 17, ARM64 and KernelSU-compatible root environments.

> **Status: experimental development.** CI builds a debug Android APK and a KernelSU module ZIP containing an ARM64 rootfs installer and an experimental chroot runner. The app can inspect Debian package metadata and manually install a checksum-verified rootfs after the user selects its archive and checksum. A separate workflow builds the Debian ARM64 rootfs. Rootfs installation and guest execution have not been validated on the target phone; this is not yet a ready-to-use Linux desktop environment.

## Current functionality

- Parse Debian control metadata and compare Debian package versions.
- Inspect .deb ar archives and read control metadata from uncompressed, gzip or xz control archives without extracting package contents.
- Validate tar header checksums, archive paths and expanded-size limits.
- Parse freedesktop desktop entries and tokenize Exec arguments without invoking a shell.
- Preview .deb package name, version, architecture, description and dependency fields in the Android app.
- Probe root, KernelSU module, ABI, SELinux mode, chroot/unshare availability and free storage.
- Build a Debian 13 (trixie) ARM64 rootfs from the official Debian slim image.
- Install the selected rootfs through the app using an explicit SHA-256 file, a root-only staging directory, Debian/ARM64 checks and atomic activation under `/data/adb/diona-linux/rootfs`.
- Run guest commands through an experimental chroot in a private mount namespace.

## Not implemented or not validated yet

Debian package installation/removal, dependency resolution, safe data.tar.* extraction, Android launcher integration, Linux GUI forwarding and InstallerX adapter code are still pending. The rootfs installer and guest runner are not device-tested. The chroot is not a full container and shares the Android kernel and network namespace.

## Architecture

| Component | Responsibility |
| --- | --- |
| `core` | Debian metadata, .deb inspection, archive path checks and desktop-entry parsing |
| `native/diona-rootfs` | Checksum-verified ARM64 rootfs installer and transactional activation |
| `runtime` | ARM64 Debian root filesystem and process/runtime integration |
| `module` | KernelSU module packaging, capability probe, rootfs installer and guest runner |
| `android` | Android host UI, .deb metadata preview and rootfs install flow |
| `installerx` | Future boundary adapter; InstallerX itself remains an Android APK installer |

Android's PackageManager does not install arbitrary Linux ELF executables. Linux apps must be managed as Debian packages and launched by the Linux runtime; an Android launcher entry is a host-side adapter, not a claim that the ELF is an Android APK.

See [architecture](docs/ARCHITECTURE.md), [KernelSU module status](docs/KERNELSU-MODULE.md), [InstallerX integration boundary](docs/INSTALLERX-INTEGRATION.md), and [roadmap](docs/ROADMAP.md).

## Safety model

- No writes to `/system`, `/vendor`, or other read-only Android partitions.
- No global SELinux permissive mode.
- Package maintainer scripts must run only inside the guest root.
- Rootfs extraction is checksum-verified, path-checked and staged before activation.
- The current chroot runner uses a private mount namespace but is not a full container.

## Development

```bash
./gradlew :core:test
./gradlew :android:app:assembleDebug
cargo test --manifest-path native/diona-rootfs/Cargo.toml
sh scripts/build-module.sh
```

GitHub Actions uploads the debug APK, ARM64 rootfs helper and KernelSU module ZIP. The **Build ARM64 Debian rootfs** workflow also uploads the Debian rootfs tarball and SHA-256 file. Extract the workflow artifact ZIP, then select both files in the Android app to install the rootfs. Treat installation and guest execution as experimental until verified on the target phone.

## Upstream

InstallerX Revived: https://github.com/wxxsfxyzm/InstallerX-Revived
