# Roadmap

- [x] Define architecture and security invariants.
- [x] Debian control-file parser and tests.
- [x] Debian version ordering primitive and basic edge-case tests.
- [x] Debian .deb ar container inspection and required-member validation.
- [x] Read control metadata from uncompressed, gzip and xz control tar archives.
- [x] Validate tar checksums, archive paths and expanded-size limits while reading control metadata.
- [x] Freedesktop desktop-entry parser and Exec argv tokenizer without shell execution.
- [x] Android host dashboard, device probe and .deb metadata preview.
- [x] KernelSU systemless module skeleton, probe and experimental private-mount-namespace chroot runner.
- [x] CI builds debug APK and KernelSU module ZIP artifacts.
- [x] Research InstallerX Revived package-format and licensing boundaries.
- [ ] Verify Debian version comparator against the complete dpkg test vectors.
- [ ] Build and validate the ARM64 Debian rootfs artifact with the manual workflow.
- [ ] Safe, transactional rootfs installation and upgrade flow.
- [ ] Device-test KernelSU module and chroot runner on Nothing Phone (2) / Evolution X.
- [ ] Debian package install/upgrade/remove via dpkg/APT inside the guest root.
- [ ] Safe data.tar.* extraction with symlink/hardlink protections.
- [ ] Android launcher shortcuts from installed desktop entries.
- [ ] Constrained process IPC and runtime supervisor.
- [ ] Display bridge prototype and ROM compatibility matrix.
- [ ] InstallerX adapter for a real Android companion APK, if a concrete use case exists.
- [ ] Reproducible release artifacts and device tests.

A checkbox is complete only when implementation and relevant automated tests exist. CI artifact generation does not imply device validation.
