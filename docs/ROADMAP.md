# Roadmap

- [x] Define architecture and security invariants.
- [x] Debian control-file parser and tests.
- [x] Debian version ordering primitive and tests (dpkg edge-case validation still in progress).
- [x] Debian .deb ar container inspection and required-member validation.
- [x] Archive path validation primitive.
- [x] Freedesktop desktop-entry parser.
- [x] Desktop Exec argv tokenizer without shell execution.
- [x] Android host dashboard and read-only device capability probe.
- [x] CI builds debug APK and KernelSU module ZIP artifacts.
- [x] Research InstallerX Revived package-format and licensing boundaries.
- [ ] Verify Debian version comparator against dpkg test vectors.
- [ ] Parse control.tar.xz/gz and display Debian package metadata in Android UI.
- [ ] Safe extraction of data.tar.* with path/symlink/hardlink protections.
- [ ] Package database model and transactional operation journal.
- [ ] ARM64 Debian rootfs bootstrap and verified installation.
- [ ] KernelSU runtime capability validation on Nothing Phone (2).
- [ ] Constrained guest process runner and IPC.
- [ ] Debian package install/upgrade/remove via dpkg/APT inside guest root.
- [ ] Android launcher shortcuts from installed desktop entries.
- [ ] Display bridge prototype and ROM compatibility matrix.
- [ ] InstallerX adapter for a real Android companion APK, if a concrete use case exists.
- [ ] Reproducible release artifacts and device tests.

A checkbox is complete only when implementation and relevant automated tests exist. CI artifact generation does not imply device validation.
