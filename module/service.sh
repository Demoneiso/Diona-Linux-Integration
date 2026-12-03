#!/system/bin/sh
MODDIR="${0%/*}"
DAEMON="$MODDIR/bin/diona-runtime"
LOG="/data/adb/diona-linux/logs/service.log"
mkdir -p "$(dirname "$LOG")"
if [ -x "$DAEMON" ]; then "$DAEMON" --supervise >> "$LOG" 2>&1; else echo "Runtime daemon not installed; module remains inactive." >> "$LOG"; fi
