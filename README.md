# Diona Linux Integration

Systemless Linux userspace integration for Android, initially targeting Nothing Phone (2) (A065), Evolution X 12.4 / Android 17, ARM64 and KernelSU-compatible root environments.

> **Status: early development.** This repository is not yet a flashable or end-user-ready build. The current implementation is being developed in independently testable layers. Do not install experimental modules on a daily-driver device.

## Project goals

- Install and manage ARM64 Debian packages without modifying the Android system partition.
- Resolve package metadata and dependencies using Debian tooling rather than pretending Android Package Manager can install ELF binaries.
- Integrate with KernelSU through a systemless module.
- Expose Linux desktop entries through a dedicated Android host application.
- Provide an auditable bridge between Android and the Linux userspace.
- Build and test reproducible artifacts with GitHub Actions.

## Architecture

| Component | Responsibility |
| --- | --- |
| `core` | Debian control metadata, desktop-entry parsing and shared models |
| `runtime` | Debian root filesystem and process/runtime integration |
| `module` | KernelSU module packaging and lifecycle scripts |
| `android` | Android host UI and platform integration |
| `installerx` | Integration research and future InstallerX Revived adapter |

Android's PackageManager does not install arbitrary Linux ELF executables. Linux apps will be managed as Linux packages and launched by the Linux runtime; an Android launcher entry is a host-side adapter, not a claim that the ELF is an Android APK.

## Safety model

- No writes to `/system`, `/vendor`, or other read-only Android partitions.
- No global SELinux permissive mode.
- No automatic execution of package maintainer scripts with unrestricted host privileges.
- Runtime paths stay under the module-managed data directory.
- Package installation and removal must be transactional and recoverable.
- Root operations must be explicit, bounded and logged.

## Development

The project uses Gradle and Kotlin. Run the available checks with:

```bash
./gradlew test
```

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/ROADMAP.md](docs/ROADMAP.md), and [CONTRIBUTING.md](CONTRIBUTING.md).

## Upstream

InstallerX Revived: https://github.com/wxxsfxyzm/InstallerX-Revived

InstallerX Revived is a separate GPL-3.0 project. This repository does not yet embed or redistribute its source. Integration must respect its license and existing installation-flow boundaries.
