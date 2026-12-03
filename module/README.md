# KernelSU module payload

This directory is the root of the KernelSU module ZIP. Keep `module.prop` at the archive root. The lifecycle scripts do not overlay Android system binaries or alter SELinux policy.

- `bin/diona-probe` reports root/device prerequisites without changing the device.
- `bin/diona-rootfs` verifies a supplied SHA-256, extracts the Debian ARM64 rootfs into a private staging directory, checks Debian/ARM64 markers and atomically activates it under `/data/adb/diona-linux/rootfs`.
- `bin/diona-guest` runs commands in the installed rootfs using a private mount namespace and chroot.

The guest runner is not a full container and shares the Android kernel and network namespace. The rootfs installer and guest runner are experimental and have not been validated on the target phone. The module service remains inactive; no Linux daemon is started automatically.
