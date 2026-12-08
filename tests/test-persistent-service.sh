#!/system/bin/sh
set -eu
M="$(dirname "$0")/../app/src/main/AndroidManifest.xml"
S="$(dirname "$0")/../app/src/main/java/com/hannibomb/StatusService.java"
B="$(dirname "$0")/../app/src/main/java/com/hannibomb/BootReceiver.java"
grep -q 'android:stopWithTask="false"' "$M"
grep -q 'return START_STICKY' "$S"
grep -q 'void onTaskRemoved' "$S"
grep -q 'startForegroundService(status)' "$B"
echo "PASS: foreground service restart and boot startup wiring"
