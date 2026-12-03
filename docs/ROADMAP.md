# Roadmap

- [x] Debian control parser, version comparator, .deb ar inspection and control.tar metadata reader.
- [x] Freedesktop desktop-entry parser and safe Exec argv tokenizer.
- [x] Android dashboard and .deb metadata preview.
- [x] InstallerX-to-Diona Debian URI hand-off entry point.
- [x] Initial DroidSpaces runtime presence/daemon probe.
- [x] Discover running DroidSpaces containers and filter apt-get/dpkg guests.
- [x] Check guest architecture before package installation.
- [x] Detect DroidSpaces CLI version and require v7+ before using its JSON/stdin interface.
- [x] Stream .deb into the guest and invoke apt-get install inside DroidSpaces only.
- [x] Build patched InstallerX debug APK and Diona Android host APK in GitHub Actions.
- [ ] Physical-device validation of the InstallerX -> Diona -> DroidSpaces installation flow on Nothing Phone (2), Evolution X, KernelSU/BakaSU.
- [ ] Validate the installed DroidSpaces CLI version and command behavior on the target device.
- [ ] Provision/import Debian ARM64 through DroidSpaces' supported container workflow.
- [ ] Add package removal/upgrade history and rollback UI.
- [ ] Generate Android launcher entries from installed .desktop files.
- [ ] Launch Linux GUI apps through the configured DroidSpaces display bridge.

The package-install adapter assumes an initialized DroidSpaces backend and an
already running Debian/Ubuntu container. It uses the public CLI and does not
modify DroidSpaces-managed container configuration. A checked box means the
implementation exists and CI builds; device validation is tracked separately.
