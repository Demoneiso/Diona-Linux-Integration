# ARM64 Debian root filesystem

The manual GitHub Actions workflow builds a minimal Debian 13 (trixie) ARM64 userspace using the official `debian:trixie-slim` image and QEMU/buildx emulation. It includes apt/dpkg, Bash, certificates, core utilities, procps, networking tools and archive utilities.

The resulting tarball is a build artifact, not an installer. It must not be extracted into Android system partitions. A verified, path-safe, transactional installer and runtime mount/namespace design are still required before the rootfs can be used on-device.
