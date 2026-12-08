#!/system/bin/sh
# HanniBomb companion APK installer for KernelSU / Magisk.
MODDIR=${0%/*}
APK="$MODDIR/apk/hannibomb.apk"
STATE=${HANNIBOMB_STATE_DIR:-/data/adb/hannibomb}
LOG="$STATE/app-install.log"
PENDING="$STATE/apk_install_pending"
PACKAGE=com.hannibomb

mkdir -p "$STATE" 2>/dev/null
log() { echo "$(date '+%F %T' 2>/dev/null) $*" >> "$LOG"; }

if [ ! -s "$APK" ]; then
  log "APK tidak ditemukan: $APK"
  exit 2
fi

MODE=${1:-boot}
if [ "$MODE" = "boot" ] && [ ! -f "$PENDING" ]; then
  if pm path "$PACKAGE" >/dev/null 2>&1; then
    exit 0
  fi
fi

TMP=${HANNIBOMB_TMP_APK:-/data/local/tmp/hannibomb-install.apk}
rm -f "$TMP" 2>/dev/null
if ! cp "$APK" "$TMP" 2>/dev/null; then
  log "GAGAL: tidak dapat menyalin APK ke $TMP"
  : > "$PENDING"
  exit 1
fi
chmod 0644 "$TMP" 2>/dev/null

RESULT=$(pm install -r "$TMP" 2>&1)
RC=$?
rm -f "$TMP" 2>/dev/null
log "pm install exit=$RC: $RESULT"

case "$RESULT" in
  Success*)
    rm -f "$PENDING"
    touch "$STATE/apk_install_ok"
    pm grant "$PACKAGE" android.permission.POST_NOTIFICATIONS >/dev/null 2>&1
    log "BERHASIL memasang $PACKAGE"
    exit 0
    ;;
  *)
    : > "$PENDING"
    log "Pemasangan ditunda/gagal; akan dicoba lagi setelah boot. Jangan uninstall aplikasi otomatis."
    exit 1
    ;;
esac
