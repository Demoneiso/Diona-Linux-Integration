# Architecture
Android PackageManager cannot install or execute Debian ELF binaries. Debian packages must be managed inside an ARM64 Linux userspace. Android launcher visibility is a host-side adapter generated from installed .desktop metadata; launch requests cross a narrow IPC boundary.

## Layers
1. Metadata core: Debian control parsing, Debian version ordering, freedesktop desktop-entry discovery.
2. Package backend: Debian-native dpkg/APT semantics. Do not ship a pretend partial dependency solver. Maintainer scripts execute only inside the guest root with a constrained environment.
3. Runtime: Debian ARM64 rootfs in app/module-owned storage. Select PRoot or root-assisted namespaces/chroot only after probing kernel and SELinux capabilities; chroot alone is not isolation.
4. KernelSU module: systemless module and lifecycle scripts. Persistent Linux state stays outside Android system partitions.
5. Android host: Material 3 Expressive UI, app discovery, launch intents, logs and runtime status.
6. Graphics: investigate Wayland/X11 display paths. True freeform windows depend on ROM/window-manager support.
7. InstallerX: integration adapter after mapping upstream APIs. InstallerX installs Android packages; .deb files must never be passed to Android PackageInstaller.

## Security invariants
- Never change global SELinux mode or modify /system, /vendor or read-only Android partitions.
- Reject absolute archive paths and path traversal before extraction.
- Run maintainer scripts only in the guest root, never as unrestricted host scripts.
- Do not expose an unauthenticated root shell over IPC.
- Use restrictive permissions for runtime directories and IPC endpoints.
- Make package operations recoverable and preserve package database consistency.

## Current implementation
The core module provides testable Debian control metadata parsing, Debian version ordering and desktop-entry parsing. Runtime execution, archive extraction, privileged operations, graphical surfaces and InstallerX integration remain unimplemented.
