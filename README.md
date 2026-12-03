# Diona Linux Integration

Systemless Linux userspace integration for Android, initially targeting Nothing Phone (2) (A065), Evolution X 12.4 / Android 17, ARM64 and KernelSU-compatible root environments.

> **Experimental.** The repository contains a Diona Android host app, a KernelSU module, Debian archive tooling and a pinned InstallerX Revived source overlay. CI now builds both Android APKs and validates the overlay. Runtime installation still requires an initialized DroidSpaces backend and a running Debian/Ubuntu container; no physical-device test has been performed yet.

## Implemented

- Debian control metadata parsing, Debian version comparison and .deb archive inspection.
- Safe metadata reading, archive path validation, desktop-entry parsing and safe Exec argument tokenization.
- InstallerX Revived intercepts .deb VIEW/SEND intents before Android APK handling and forwards the content URI to Diona.
- Diona discovers running DroidSpaces containers, filters for apt-get/dpkg, checks guest architecture and streams the package into the guest through DroidSpaces run --stdin.
- Installation is delegated to apt-get install inside the selected guest. Debian maintainer scripts do not run on the Android host, and .deb files are never sent to Android PackageInstaller.
- Root, ABI, SELinux, KernelSU and DroidSpaces capability probes.
- GitHub Actions builds the Diona host APK, patched InstallerX debug APK, ARM64 helper and KernelSU module ZIP; core tests and overlay idempotence checks pass.

## Requirements and limitations

- DroidSpaces backend must already be installed and initialized, with CLI v7 or newer at /data/local/Droidspaces/bin/droidspaces. A kernel config option alone is not the userspace backend.
- At least one running Debian/Ubuntu container with apt-get and dpkg is required.
- The package architecture must match the guest architecture (or be all).
- Dependency resolution uses the guest's existing APT sources and package indexes; Diona does not silently run apt-get update.
- GUI app integration, container provisioning/management and full device validation remain pending.
- The build outputs are debug artifacts, not production-signed releases.

See docs/ARCHITECTURE.md, docs/KERNELSU-MODULE.md, installerx-patch/README.md and docs/ROADMAP.md.

Upstream InstallerX Revived: https://github.com/wxxsfxyzm/InstallerX-Revived
