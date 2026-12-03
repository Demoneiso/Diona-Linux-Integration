# KernelSU module payload

This directory is the root of the KernelSU module ZIP. Keep `module.prop` at the archive root. The lifecycle scripts do not overlay Android system binaries or alter SELinux policy. The read-only `bin/diona-probe` script reports runtime prerequisites; it does not initialize or launch Linux.
