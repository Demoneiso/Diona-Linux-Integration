#!/system/bin/sh
STATE="/data/adb/diona-linux"
if [ -d "$STATE" ]; then echo "Diona Linux state: $STATE"; else echo "Runtime is not initialized."; fi
