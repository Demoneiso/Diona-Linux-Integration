#!/bin/sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
OUT="$ROOT/dist"
if [ "$#" -gt 0 ]; then OUT="$1"; fi
command -v zip >/dev/null 2>&1 || { echo "zip is required" >&2; exit 1; }
[ -f "$ROOT/module/bin/diona-rootfs" ] || { echo "diona-rootfs Android helper is missing" >&2; exit 1; }
mkdir -p "$OUT"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT HUP INT TERM
cp -R "$ROOT/module/." "$TMP/"
chmod 0755 "$TMP/customize.sh" "$TMP/post-fs-data.sh" "$TMP/service.sh" "$TMP/uninstall.sh" "$TMP/action.sh" "$TMP/bin/diona-probe" "$TMP/bin/diona-guest" "$TMP/bin/diona-rootfs"
(cd "$TMP" && zip -X -qr "$OUT/diona-linux-integration-dev.zip" .)
echo "$OUT/diona-linux-integration-dev.zip"
