#!/system/bin/sh
set -eu
F="$(dirname "$0")/../app/src/main/assets/index.html"
grep -q "function curTheme(){return 'dark';}" "$F"
grep -q "function applyTheme(v)" "$F"
grep -q 'Black &amp; Gold · Gelap permanen' "$F"
if grep -q 'Ikuti Sistem' "$F" || grep -q "\['light','Terang'\]" "$F" || grep -q 'APR_OPTS' "$F"; then
  echo 'FAIL: a light/system theme choice remains visible in source'; exit 1
fi
echo "PASS: dark-only Black & Gold theme; system/light selectors removed"
