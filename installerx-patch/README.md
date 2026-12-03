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

Diona inspects package metadata, discovers running DroidSpaces containers
with apt-get/dpkg, checks guest architecture and streams the .deb into the
guest through the DroidSpaces CLI stdin channel. After explicit confirmation,
apt-get install runs inside the selected guest. Maintainer scripts never run
on the Android host, and no .deb is passed to Android PackageInstaller.

Requirements: initialized DroidSpaces CLI v7 or newer backend, a running
Debian/Ubuntu container, and valid APT package indexes. The device/runtime flow still needs
physical-device validation. CI builds the patched InstallerX debug APK and
checks overlay application/idempotence; that is not a substitute for testing
on the target phone.
