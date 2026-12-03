#!/system/bin/sh
STATE_DIR="/data/adb/diona-linux"
mkdir -p "$STATE_DIR/logs" "$STATE_DIR/rootfs" "$STATE_DIR/packages" || exit 1
chmod 0700 "$STATE_DIR" "$STATE_DIR/logs" "$STATE_DIR/rootfs" "$STATE_DIR/packages"
