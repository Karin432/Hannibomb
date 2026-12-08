#!/system/bin/sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)"
MAIN="$ROOT/app/src/main/java/com/hannibomb/MainActivity.java"
SERVICE="$ROOT/app/src/main/java/com/hannibomb/StatusService.java"
MANIFEST="$ROOT/app/src/main/AndroidManifest.xml"
BOOT="$ROOT/app/src/main/java/com/hannibomb/BootReceiver.java"
grep -Fq 'import android.os.Build;' "$MAIN" || { echo 'FAIL: MainActivity must import Build for API checks' >&2; exit 1; }
grep -Fq 'ensureStatusNotificationPermission();' "$MAIN" || { echo 'FAIL: manager entry must request notification permission/start status service' >&2; exit 1; }
grep -Fq 'startForegroundService(status)' "$MAIN" || { echo 'FAIL: Android O+ must start service in foreground' >&2; exit 1; }
grep -Fq 'onRequestPermissionsResult' "$MAIN" || { echo 'FAIL: notification permission result not handled' >&2; exit 1; }
grep -Fq 'android.permission.POST_NOTIFICATIONS' "$MANIFEST" || { echo 'FAIL: notification permission missing from manifest' >&2; exit 1; }
grep -Fq 'setSmallIcon(R.drawable.ic_stat_hannibomb)' "$SERVICE" || { echo 'FAIL: supplied small icon not used' >&2; exit 1; }
grep -Fq 'startForeground(NOTIFICATION_ID, n)' "$SERVICE" || { echo 'FAIL: status service does not enter foreground' >&2; exit 1; }
grep -Fq 'context.startForegroundService(status)' "$BOOT" || { echo 'FAIL: status service is not restored after boot' >&2; exit 1; }
echo 'PASS: notification permission, foreground service, boot restart, and exact small icon are wired'
