# KernelSU module status

The module package is systemless and does not overlay Android system binaries or alter SELinux policy. Its lifecycle currently validates ARM64 and creates a private state directory at `/data/adb/diona-linux`. User state is preserved on module removal.

The service remains dormant until a real runtime daemon is shipped. The module does not yet install Debian, mount a rootfs, launch Linux processes or provide a GUI. Device installation has not been tested.
