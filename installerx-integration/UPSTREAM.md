# Upstream integration target

- Upstream: https://github.com/wxxsfxyzm/InstallerX-Revived
- Branch: main
- Files patched:
  - app/src/main/AndroidManifest.xml
  - app/src/main/java/com/rosan/installer/ui/activity/InstallerActivity.kt
- Patch script: apply-diona-deb-handoff.py

The source is patched at checkout/build time instead of copying the complete upstream project into this repository. Revalidate patch anchors before updating the upstream revision.
