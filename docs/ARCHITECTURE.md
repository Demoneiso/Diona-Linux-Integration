# Architecture

Diona Linux is an Android host and package-management frontend for a real ARM64 Linux userspace. Android PackageManager cannot install or execute Debian ELF binaries. DroidSpaces is the preferred container runtime; Diona integrates with its existing lifecycle instead of creating a competing chroot runtime.

## Layers
1. Metadata core: Debian control parsing, Debian version ordering, .deb ar inspection, control.tar.gz/xz metadata reading and freedesktop desktop-entry/Exec parsing.
2. InstallerX hand-off: .deb files are delegated to Diona before InstallerX creates an Android PackageInstaller session. APK/APKS/XAPK remain on InstallerX's existing Android installation path.
3. Package backend: Debian-native dpkg/APT semantics inside a selected Debian container. Maintainer scripts execute only inside the guest container.
4. Runtime adapter: detect DroidSpaces and integrate through its supported interface. Discover an existing Debian container, query state, start/stop it and execute package operations without guessing CLI syntax or mutating private state.
5. Rootfs provisioning: import Debian ARM64 through DroidSpaces' supported flow. The Diona standalone rootfs helper is legacy only and must never overwrite a DroidSpaces-managed image.
6. KernelSU module: systemless Diona helpers only. Do not duplicate DroidSpaces' daemon, namespace manager or supervisor.
7. Graphics: use the container's configured DroidSpaces display/audio/GPU bridge (Termux:X11, VirGL, PulseAudio, Turnip or Anland where supported). Freeform Android windows still depend on ROM/window-manager support.

## Security
- Never change global SELinux mode or modify /system, /vendor or read-only Android partitions.
- Never pass .deb to Android PackageInstaller or execute maintainer scripts on Android host.
- Never assume a DroidSpaces version, path, container ID or CLI grammar; verify the installed build first.
- Never mutate DroidSpaces private state or launch a competing namespace supervisor.
- Reject archive path traversal; keep package operations recoverable and preserve dpkg/APT database consistency.
- Do not expose an unauthenticated root shell over IPC.

## Current implementation
The core parses Debian control metadata and .deb archives. Android can preview .deb metadata and has a Debian hand-off activity. The KernelSU probe is being extended to detect DroidSpaces binary/daemon presence without starting or modifying it. The experimental chroot runner and standalone rootfs installer predate this integration and are not the primary runtime path. Debian installation/removal, dependency resolution, actual DroidSpaces adapter, GUI launch and device validation remain unimplemented.
