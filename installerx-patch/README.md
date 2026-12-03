# InstallerX Revived — Diona Debian hand-off

This source overlay targets the pinned upstream InstallerX Revived revision
caccb787c1a4189da3f917eb990fb949305e3899.

Apply it to a checkout of https://github.com/wxxsfxyzm/InstallerX-Revived:
python3 /path/to/Diona-Linux-Integration/installerx-patch/apply.py .

The idempotent overlay adds VIEW and SEND handlers for Debian MIME, intercepts
the initial launch before APK processing, and handles onNewIntent for the
singleInstance activity. It forwards one content:// URI with a temporary read
grant. Multi-file Debian shares are rejected explicitly.

Diona currently inspects package metadata only. It does not install .deb files.
No Debian archive is sent to Android PackageInstaller. Actual installation
requires a DroidSpaces container adapter, Diona-owned staging, architecture
checks, APT dependency resolution, user confirmation, and dpkg execution only
inside the guest. The CI validates overlay application/idempotence, not a full
InstallerX APK build or device behavior.
