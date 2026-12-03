# InstallerX Revived — Diona Debian hand-off

This source overlay targets upstream InstallerX Revived commit
caccb787c1a4189da3f917eb990fb949305e3899.

Apply it to a checkout of https://github.com/wxxsfxyzm/InstallerX-Revived:
python3 /path/to/Diona-Linux-Integration/installerx-patch/apply.py .

The idempotent overlay adds VIEW handlers for content:// URIs and SEND
handlers without a data scheme (Android share intents carry the stream URI
in EXTRA_STREAM). It supports the common Debian MIME types, intercepts before
APK processing, and handles onNewIntent for the singleInstance activity.
One shared URI is forwarded with a temporary read grant; multi-file Debian
shares are rejected explicitly.

Diona currently inspects package metadata only. It does not install .deb files.
No Debian archive is sent to Android PackageInstaller. Actual installation
requires a DroidSpaces container adapter, Diona-owned staging, architecture
checks, APT dependency resolution, user confirmation, and dpkg execution only
inside the guest. CI validates overlay application/idempotence, not a complete
InstallerX APK build or on-device behavior.
