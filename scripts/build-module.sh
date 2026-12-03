#!/bin/sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
OUT="${1:-$ROOT/dist}"
command -v zip >/dev/null 2>&1 || { echo "zip is required" >&2; exit 1; }
mkdir -p "$OUT"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT HUP INT TERM
cp -R "$ROOT/module/." "$TMP/"
chmod 0755 "$TMP/customize.sh" "$TMP/post-fs-data.sh" "$TMP/service.sh" "$TMP/uninstall.sh" "$TMP/action.sh" "$TMP/bin/diona-probe"
(cd "$TMP" && zip -X -qr "$OUT/diona-linux-integration-dev.zip" .)
echo "$OUT/diona-linux-integration-dev.zip"
