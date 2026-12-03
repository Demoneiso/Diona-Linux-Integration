# Diona Linux Integration

Systemless Linux userspace integration for Android, initially targeting Nothing Phone (2) (A065), Evolution X 12.4 / Android 17, ARM64 and KernelSU-compatible root environments.

> **Status: experimental development.** CI currently produces a debug Android APK and an initial KernelSU module ZIP. The Debian root filesystem, package installation, process execution and graphical integration are not implemented yet. Do not treat this as a ready-to-install Linux environment.

## Project goals

- Install and manage ARM64 Debian packages without modifying the Android system partition.
- Resolve dependencies with Debian-native dpkg/APT tooling rather than pretending Android Package Manager can install ELF binaries.
- Integrate with KernelSU through a systemless module.
- Expose Linux desktop entries through Android launcher integration.
- Provide an auditable bridge between Android and the Linux userspace.
- Build and test reproducible artifacts with GitHub Actions.

## Architecture

| Component | Responsibility |
| --- | --- |
| `core` | Debian control metadata, version ordering, .deb ar inspection, archive path checks and desktop-entry parsing |
| `runtime` | Debian root filesystem and process/runtime integration (planned) |
| `module` | KernelSU module packaging and lifecycle scripts |
| `android` | Android host UI and platform integration |
| `installerx` | Future boundary adapter; InstallerX itself remains an Android APK installer |

Android's PackageManager does not install arbitrary Linux ELF executables. Linux apps will be managed as Debian packages and launched by the Linux runtime; an Android launcher entry is a host-side adapter, not a claim that the ELF is an Android APK.

See [architecture](docs/ARCHITECTURE.md), [KernelSU module status](docs/KERNELSU-MODULE.md), [InstallerX integration boundary](docs/INSTALLERX-INTEGRATION.md), and [roadmap](docs/ROADMAP.md).

## Safety model

- No writes to `/system`, `/vendor`, or other read-only Android partitions.
- No global SELinux permissive mode.
- No automatic execution of package maintainer scripts with unrestricted host privileges.
- Runtime paths stay under module/app-managed data directories.
- Package installation and removal must be transactional and recoverable.
- Root operations must be explicit, bounded and logged.

## Development

The project uses Gradle and Kotlin. Run checks with:

```bash
./gradlew :core:test
./gradlew :android:app:assembleDebug
sh scripts/build-module.sh
```

The CI workflow uploads build artifacts for the debug APK and KernelSU module ZIP. Device installation has not yet been validated.

## Upstream

InstallerX Revived: https://github.com/wxxsfxyzm/InstallerX-Revived
