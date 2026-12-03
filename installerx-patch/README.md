# InstallerX Revived — Diona Debian hand-off

This is an overlay patch for the upstream InstallerX Revived source at
`wxxsfxyzm/InstallerX-Revived`. It keeps the Android APK/APKS/XAPK path intact
and forwards a `.deb` URI to Diona Linux before InstallerX creates an Android
PackageInstaller session.

## Apply

Use the upstream source revision recorded in `UPSTREAM.md`, then run:

```sh
git apply 0001-forward-deb-to-diona-linux.patch
```

The Diona Linux Android application must be installed with application ID
`dev.diona.linux.host`. The patch uses an explicit component hand-off and
grants temporary read access to the original content URI.

## Current boundary

This patch implements file association and safe metadata-preview delegation.
It does **not** claim that dpkg/APT installation is implemented. The Diona
activity reads the package through ContentResolver with a 256 MiB inspection
limit and invokes the existing Debian archive inspector. It never routes a
Debian archive into Android's PackageInstaller.

Before enabling actual installation, the Debian backend must own the copied
file, verify package architecture and rootfs state, resolve dependencies via
APT, request explicit confirmation, and run dpkg only inside the Debian rootfs.
