# Architecture
Android PackageManager cannot install or execute Debian ELF binaries. Debian packages are managed inside an ARM64 Linux userspace. Android launcher visibility is a host-side adapter generated from installed .desktop metadata; launch requests cross a narrow IPC boundary.

## Layers
1. **Metadata core:** Debian control parsing, Debian version ordering, .deb ar inspection, control.tar.gz/xz metadata reading and freedesktop desktop-entry/Exec parsing.
2. **Package backend:** Debian-native dpkg/APT semantics. Do not ship a pretend partial dependency solver. Maintainer scripts execute only inside the guest root with a constrained environment.
3. **Rootfs installer:** Native ARM64 helper verifies SHA-256, extracts the Debian rootfs into a root-only staging directory with path/size/type checks, validates Debian metadata and AArch64 dpkg ELF, then atomically swaps the rootfs directory. The Android app selects the archive and checksum and invokes the helper with explicit root approval.
4. **Runtime:** Debian ARM64 rootfs in app/module-owned storage. The current experimental runner uses chroot in a private mount namespace; it is not a full container and is not yet device-validated. A broader isolation model is still required.
5. **KernelSU module:** systemless module and lifecycle scripts. Persistent Linux state stays outside Android system partitions.
6. **Android host:** Material 3 Expressive UI, device capability probe, read-only Debian package metadata preview and manual rootfs install flow.
7. **Graphics:** investigate Wayland/X11 display paths. True freeform windows depend on ROM/window-manager support.
8. **InstallerX:** integration adapter after mapping upstream APIs. InstallerX installs Android packages; .deb files must never be passed to Android PackageInstaller.

## Security invariants
- Never change global SELinux mode or modify /system, /vendor or read-only Android partitions.
- Reject absolute archive paths and path traversal before reading or extracting archive entries.
- Rootfs extraction requires an expected SHA-256, rejects special device/FIFO entries, uses a private staging directory and activates by same-filesystem rename.
- Run maintainer scripts only in the guest root, never as unrestricted host scripts.
- Do not expose an unauthenticated root shell over IPC.
- Use restrictive permissions for runtime directories and IPC endpoints.
- Make package operations recoverable and preserve package database consistency.

## Current implementation
The core module parses Debian control metadata, compares Debian versions, inspects ar containers and reads the `control` file from gzip/xz/uncompressed control tar archives without extracting package contents. It validates tar checksums, archive paths and decompressed size limits. The Android app can select a .deb and preview package metadata, or select a rootfs archive plus checksum and invoke the root helper. The native rootfs helper verifies checksums, extracts a Debian ARM64 rootfs to staging, validates it and swaps it into place. The KernelSU module includes a read-only probe and an experimental chroot runner. Debian package installation/removal, dependency resolution, data archive extraction, GUI forwarding, graphical surfaces and InstallerX adapter code remain unimplemented.
