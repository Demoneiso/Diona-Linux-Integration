# Roadmap

- [x] Debian control parser, version comparator, .deb ar inspection and control.tar metadata reader.
- [x] Freedesktop desktop-entry parser and safe Exec argv tokenizer.
- [x] Android dashboard and .deb metadata preview.
- [x] InstallerX-to-Diona Debian URI hand-off entry point.
- [x] Initial DroidSpaces runtime presence/daemon probe.
- [ ] Verify DroidSpaces 3 binary path, version and supported interface on Nothing Phone (2).
- [ ] Implement a versioned DroidSpaces adapter without modifying DroidSpaces-managed state.
- [ ] Discover/select an existing Debian container and query its lifecycle.
- [ ] Provision/import Debian ARM64 through DroidSpaces' supported container workflow.
- [ ] Install/upgrade/remove .deb packages via dpkg/APT inside the selected container.
- [ ] Generate Android launcher entries from installed .desktop files.
- [ ] Launch Linux GUI apps through the configured DroidSpaces display bridge.
- [ ] Build and test the InstallerX patch against a pinned upstream revision.
- [ ] Device validation on Nothing Phone (2), Evolution X, KernelSU/BakaSU.

Legacy standalone rootfs installer and chroot runner are not the primary runtime. A checkbox is complete only when implementation and relevant tests exist; CI artifact generation is not device validation.
