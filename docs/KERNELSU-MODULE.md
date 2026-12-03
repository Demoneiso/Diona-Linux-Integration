# KernelSU module

The module package is a ZIP with `module.prop` at its root. It is systemless and does not overlay Android system binaries or change SELinux policy. Its lifecycle creates a private state directory at `/data/adb/diona-linux`; module removal preserves that state.

## Read-only probe

`bin/diona-probe` reports ABI, SELinux mode, chroot/unshare availability, mount-namespace visibility, module presence and free data storage. It does not create namespaces, change policy, mount filesystems, install Debian or launch Linux processes.

## Experimental guest runner

`bin/diona-guest exec <command> [args...]` and `bin/diona-guest apt <apt-get|dpkg> [args...]` run a command in the rootfs at `/data/adb/diona-linux/rootfs`. The runner creates a private mount namespace, verifies it differs from PID 1's mount namespace, makes mounts recursively private, binds /dev, mounts proc and read-only sysfs, mounts tmpfs at /run, optionally binds DNS configuration, then invokes chroot. Mounts are cleaned up on exit and the namespace disappears with the process.

This is a chroot in a private mount namespace, not a full container: it shares the Android kernel and network namespace, and does not provide PID, user, network or seccomp isolation. It requires root, unshare, chroot, mount/umount and compatible SELinux policy. If any prerequisite fails, it exits rather than falling back to host mounts. It does not change SELinux mode or write to Android system partitions.

The Debian rootfs is not yet installed automatically, and the runner has not been device-tested. The service remains dormant until a separately verified runtime supervisor is implemented.
