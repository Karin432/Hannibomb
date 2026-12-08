#!/system/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
MAIN="$ROOT/module/system/bin/hannibomb"
APP="$ROOT/app/src/main/java/com/hannibomb"
HTML="$ROOT/module/webroot/index.html"
# The root WebView bridge is constrained to the exact HanniBomb entry points.
grep -q 'isAllowedManagerCommand' "$APP/Root.java"
grep -q 'BLOCKED: only HanniBomb module commands' "$APP/MainActivity.java"
# Both manager surfaces expose the same Wi-Fi backup UI and module command.
grep -q "run('wifi_read')" "$HTML"
grep -q 'wifiEncryptBrowser' "$HTML"
grep -q 'AES-GCM' "$HTML"
grep -q 'getSavedWifiSecret' "$HTML"
grep -q 'expectedSsid' "$APP/WifiBackup.java"
grep -q 'Daftar Wi-Fi berubah' "$APP/WifiBackup.java"
grep -q 'wifiReadModuleSecrets' "$HTML"
grep -q 'wifi_read_secrets) wifi_read_secrets' "$MAIN"
grep -q 'launch_game) launch_game' "$MAIN"
grep -q 'open_telegram) open_telegram' "$MAIN"
grep -q 'power_action) power_action' "$MAIN"
! grep -q 'getSavedWifiSecrets' "$APP/MainActivity.java"
grep -q 'restoreWifiBackup' "$HTML"
grep -q 'wifi_read) wifi_read' "$MAIN"
# Wi-Fi config reader has an explicit bounded size and read-only operation.
grep -q '8388608' "$MAIN"
# DNS auto mode distinguishes WLAN/mobile and releases HanniBomb override on VPN/unknown.
grep -q 'wlan\*) _kind=wifi' "$MAIN"
grep -q 'rmnet\*|ccmni\*|v4-rmnet\*|pdp\*' "$MAIN"
grep -q 'release any previous HanniBomb DNS override' "$MAIN"
# Heavy TCP/queue inflation and duplicated BKT net presets are not allowed.
! grep -q 'tcp_max_syn_backlog' "$MAIN"
! grep -q 'netdev_max_backlog' "$MAIN"
! grep -q 'tcp_keepalive_time' "$MAIN"
grep -q 'buffer dan antrean bawaan ROM dipertahankan' "$MAIN"
# Receiver uses token + timestamp checks.
grep -q 'MessageDigest.isEqual' "$APP/GameEventReceiver.java"
grep -q 'Math.abs(now - timestamp) > 120L' "$APP/GameEventReceiver.java"
# Credential metadata is redacted; the secret reader is a separate explicit operation.
grep -q '__HB_SECRET_PRESENT__' "$MAIN"
grep -q 'wifi_read_file yes' "$MAIN"
grep -q 'wifi_read_file no' "$MAIN"
grep -q 'OWE.*WAPI.*DPP.*SUITE_B' "$APP/WifiBackup.java"
grep -q 'OWE|WAPI|DPP|SUITE_B' "$HTML"
grep -q 'finally{networks.forEach' "$HTML"
grep -q 'fill(payloadBytes, (byte) 0)' "$APP/WifiBackup.java"
# App and module WebUI must remain identical.
cmp -s "$ROOT/app/src/main/assets/index.html" "$HTML"
echo 'PASS: constrained root bridge, dual-surface Wi-Fi backup, bounded reads, safer DNS auto, conservative network profile, authenticated game events'
