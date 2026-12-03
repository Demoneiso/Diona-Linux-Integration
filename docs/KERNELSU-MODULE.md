# KernelSU module

Diona's module is systemless. It must not duplicate DroidSpaces' container daemon or namespace supervisor.

The read-only probe reports ABI, SELinux, chroot/unshare availability, mount namespace visibility, Diona module presence, free storage, known DroidSpaces binary path and whether a process named droidspaces is visible. It does not invoke unknown CLI syntax, start containers or modify DroidSpaces state.

Known discovery candidates:
- /data/local/Droidspaces/bin/droidspaces
- /data/adb/modules/droidspaces/bin/droidspaces
- /data/adb/modules/Droidspaces/bin/droidspaces
- /system/bin/droidspaces
- /vendor/bin/droidspaces

These are candidates only; actual paths vary by installation/build.

DroidSpaces is the preferred runtime. The adapter must use the exact installed build's documented interface and select an existing Debian container. Do not guess flags, IDs, config paths or sockets. Do not replace its rootfs, storage image, boot scripts, daemon or namespace lifecycle.

The existing diona-guest chroot runner and standalone rootfs installer are legacy experimental components, not automatic fallback when DroidSpaces is detected. Any fallback must be explicitly selected and must not mutate a DroidSpaces-managed container.
