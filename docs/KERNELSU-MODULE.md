# KernelSU module

The module is packaged as a ZIP with `module.prop` at its root. It is systemless and does not overlay Android system binaries or change SELinux policy. The lifecycle creates a private state directory at `/data/adb/diona-linux`; module removal preserves that state.

`bin/diona-probe` is a read-only capability probe. It reports ABI, SELinux mode, chroot/unshare availability, mount-namespace visibility, module presence and free data storage. It does not create namespaces, change policy, mount filesystems, install Debian or launch Linux processes.

The service remains dormant until a real runtime daemon is shipped. Device installation and probing have not yet been tested on the target phone.
