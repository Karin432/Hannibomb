#!/system/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/mod/apk" "$TMP/bin" "$TMP/state" "$TMP/localtmp"
printf 'fake-signed-apk-payload' > "$TMP/mod/apk/hannibomb.apk"
cp "$ROOT/module/install-app.sh" "$TMP/mod/install-app.sh"
cat > "$TMP/bin/pm" <<'PM'
#!/bin/sh
case "$1" in
  path) echo 'package:/data/app/com.hannibomb/base.apk'; exit 0 ;;
  install) echo "${PM_INSTALL_RESULT:-Success}"; exit "${PM_INSTALL_RC:-0}" ;;
  grant) exit 0 ;;
esac
exit 0
PM
chmod +x "$TMP/bin/pm"
export PATH="$TMP/bin:$PATH"
export HANNIBOMB_STATE_DIR="$TMP/state"
export HANNIBOMB_TMP_APK="$TMP/localtmp/hannibomb.apk"
# Install action copies and installs the exact embedded APK.
sh "$TMP/mod/install-app.sh" install
[ -f "$TMP/state/apk_install_ok" ]
[ ! -f "$TMP/state/apk_install_pending" ]
grep -q 'BERHASIL memasang com.hannibomb' "$TMP/state/app-install.log"
# Boot action skips a completed install when the package is already present.
sh "$TMP/mod/install-app.sh" boot
# Failed installation is queued for retry, never uninstalls the old app.
rm -f "$TMP/state/apk_install_ok"
export PM_INSTALL_RESULT='Failure [INSTALL_FAILED_UPDATE_INCOMPATIBLE]'
export PM_INSTALL_RC=1
if sh "$TMP/mod/install-app.sh" install; then
  echo 'FAIL: installer reported success for a failed package install' >&2; exit 1
fi
[ -f "$TMP/state/apk_install_pending" ]
! grep -q 'pm uninstall' "$TMP/mod/install-app.sh"
echo 'PASS: embedded APK installs, boot retry guard works, failed update is deferred without uninstalling the existing app'
