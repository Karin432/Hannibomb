#!/system/bin/sh
MODDIR=${0%/*}
while [ "$(getprop sys.boot_completed)" != "1" ]; do sleep 3; done
echo 0 > /data/adb/hannibomb/boot_try 2>/dev/null
mkdir -p /data/adb/hannibomb 2>/dev/null
_tok=$(cat /data/adb/hannibomb/event.token 2>/dev/null)
case "$_tok" in *[!0-9a-f]*|'') _tok=$(od -An -N32 -tx1 /dev/urandom 2>/dev/null | tr -d ' \n');; esac
[ ${#_tok} -eq 64 ] && case "$_tok" in *[!0-9a-f]*) :;; *) printf '%s\n' "$_tok" > /data/adb/hannibomb/event.token; chmod 600 /data/adb/hannibomb/event.token 2>/dev/null;; esac
sleep 12
[ -f /data/adb/hannibomb/skip ] && exit 0
# Publish daemon lifecycle state through the stable HanniBomb API directory.
[ -x "$MODDIR/system/bin/hannibomb-api" ] && "$MODDIR/system/bin/hannibomb-api" daemon starting >/dev/null 2>&1
# Retry companion APK installation only when it was absent or the install was deferred.
if [ -s "$MODDIR/apk/hannibomb.apk" ]; then
  sh "$MODDIR/install-app.sh" boot >/dev/null 2>&1
fi
sh "$MODDIR/system/bin/hannibomb" boot
[ -x "$MODDIR/system/bin/hannibomb-api" ] && "$MODDIR/system/bin/hannibomb-api" daemon active >/dev/null 2>&1
