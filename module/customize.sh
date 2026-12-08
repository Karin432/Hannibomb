SKIPUNZIP=0

TELEGRAM_URL="https://t.me/hannibomb_project"

_nap(){ sleep 0.25 2>/dev/null; }
_bar(){
  n=$(( $1 / 10 )); b=""; i=0
  while [ $i -lt 10 ]; do
    if [ $i -lt $n ]; then b="${b}#"; else b="${b}-"; fi
    i=$((i+1))
  done
  ui_print "  [$b] $(printf '%3d' "$1")%"
  ui_print "      $2"
  _nap
}

ui_print " "
ui_print "  ################################"
ui_print "  #                              #"
ui_print "  #          HANNIBOMB           #"
ui_print "  #                              #"
ui_print "  ################################"
ui_print "  Gaming Control Center · All in One"
ui_print "  Module ID : hannibomb"
ui_print "  App ID    : com.hannibomb"
ui_print "  Version   : $(grep '^version=' "$MODPATH/module.prop" 2>/dev/null | cut -d= -f2-)"
ui_print " "
_nap

_bar 10 "Memasang modul HanniBomb"
set_perm_recursive "$MODPATH" 0 0 0755 0644
set_perm "$MODPATH/system/bin/hannibomb" 0 0 0755
set_perm "$MODPATH/system/bin/hannibomb-api" 0 0 0755
set_perm "$MODPATH/system/bin/uplite" 0 0 0755
set_perm "$MODPATH/service.sh" 0 0 0755
set_perm "$MODPATH/post-fs-data.sh" 0 0 0755
set_perm "$MODPATH/install-app.sh" 0 0 0755
_bar 30 "Mengatur izin file"

_bar 45 "Memindai file thermal"
find /system/vendor/ -name '*thermal*.conf' -type f 2>/dev/null | while read -r nama; do
  echo "${nama#/}" >> "$MODPATH/thermal_overlay.list"
done
sort -u "$MODPATH/thermal_overlay.list" > "$MODPATH/thermal_overlay.tmp" 2>/dev/null && mv "$MODPATH/thermal_overlay.tmp" "$MODPATH/thermal_overlay.list"
njml=0
[ -f "$MODPATH/thermal_overlay.list" ] && njml=$(wc -l < "$MODPATH/thermal_overlay.list")
_bar 60 "Thermal: $njml file ditemukan"

mkdir -p /data/adb/hannibomb 2>/dev/null
rm -f /data/adb/hannibomb/skip
: > /data/adb/hannibomb/apk_install_pending
_bar 75 "Menyiapkan aplikasi HanniBomb"
if [ -s "$MODPATH/apk/hannibomb.apk" ]; then
  if sh "$MODPATH/install-app.sh" install; then
    _bar 90 "Aplikasi HanniBomb berhasil dipasang"
  else
    _bar 90 "APK akan dicoba dipasang ulang setelah boot"
    ui_print "      Lihat /data/adb/hannibomb/app-install.log"
  fi
else
  _bar 90 "APK belum dibundel ke dalam ZIP"
  ui_print "      Buat ZIP All-in-One dengan tools/build-termux-all.sh"
fi

_bar 100 "Instalasi modul selesai"
ui_print " "
ui_print "  Modul     : hannibomb"
ui_print "  Aplikasi  : com.hannibomb"
ui_print "  WebUI     : HanniBomb"
ui_print "  Telegram  : t.me/hannibomb_project"
ui_print "  "
ui_print "  Reboot perangkat untuk mengaktifkan modul."
ui_print " "
# Tidak membuka Telegram secara otomatis; installer tidak mengganggu alur instalasi.
