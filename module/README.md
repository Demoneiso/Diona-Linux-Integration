# KernelSU module payload

This directory is the root of the KernelSU module ZIP. Keep `module.prop` at the archive root. The lifecycle scripts do not overlay Android system binaries or alter SELinux policy.

- `bin/diona-probe` reports root/device prerequisites without changing the device.
- `bin/diona-guest` is an experimental chroot command runner. It requires a Debian rootfs manually placed at `/data/adb/diona-linux/rootfs`, root access, chroot, unshare and mount support. It creates a private mount namespace and refuses to mount if that namespace check fails.

The guest runner is not a full container and shares the Android kernel and network namespace. It has not been validated on the target phone. The module service remains inactive; no Linux daemon is started automatically.
