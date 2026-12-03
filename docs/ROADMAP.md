# Roadmap

- [x] Define architecture and security invariants.
- [x] Debian control-file parser and tests.
- [x] Debian version ordering primitive and basic edge-case tests.
- [x] Debian .deb ar container inspection and required-member validation.
- [x] Read control metadata from uncompressed, gzip and xz control tar archives.
- [x] Validate tar checksums, archive paths and expanded-size limits while reading control metadata.
- [x] Freedesktop desktop-entry parser and Exec argv tokenizer without shell execution.
- [x] Android host dashboard, device probe and .deb metadata preview.
- [x] Android rootfs archive/checksum picker and explicit root-helper install flow.
- [x] KernelSU systemless module skeleton, probe and private-mount-namespace chroot runner.
- [x] ARM64 rootfs installer source with checksum verification, safe staged extraction, Debian/ELF checks and atomic activation.
- [x] CI builds debug APK, ARM64 rootfs helper and KernelSU module ZIP.
- [x] Manual/automatic-on-rootfs-change workflow for Debian 13 ARM64 rootfs artifacts.
- [x] Research InstallerX Revived package-format and licensing boundaries.
- [ ] Verify rootfs workflow artifact and rootfs installer on Nothing Phone (2) / Evolution X.
- [ ] Verify Debian version comparator against the complete dpkg test vectors.
- [ ] Package installation/upgrade/removal via dpkg/APT inside the guest root.
- [ ] Safe data.tar.* extraction with symlink/hardlink protections.
- [ ] Android launcher shortcuts from installed desktop entries.
- [ ] Constrained process IPC and runtime supervisor.
- [ ] Display bridge prototype and ROM compatibility matrix.
- [ ] InstallerX adapter for a real Android companion APK, if a concrete use case exists.
- [ ] Reproducible signed releases and device tests.

A checkbox is complete only when implementation and relevant automated tests exist. CI artifact generation does not imply device validation.
