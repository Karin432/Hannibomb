#!/bin/sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)"
APP="$ROOT/app/src/main/assets/index.html"
WEB="$ROOT/module/webroot/index.html"
for f in \
  "$ROOT/app/src/main/assets/banner.png" \
  "$ROOT/module/webroot/banner.png" \
  "$ROOT/app/src/main/assets/hanni-banner-mascot.png" \
  "$ROOT/module/webroot/hanni-banner-mascot.png"; do
  [ -s "$f" ] || { echo "FAIL: missing asset $f"; exit 1; }
done
cmp -s "$APP" "$WEB" || { echo 'FAIL: app and module WebUI differ'; exit 1; }
cmp -s "$ROOT/app/src/main/assets/banner.png" "$ROOT/module/webroot/banner.png" || { echo 'FAIL: banner background copies differ'; exit 1; }
cmp -s "$ROOT/app/src/main/assets/hanni-banner-mascot.png" "$ROOT/module/webroot/hanni-banner-mascot.png" || { echo 'FAIL: persistent mascot copies differ'; exit 1; }
grep -Fq '#bar.bar' "$APP"
grep -Fq 'border-radius:999px!important' "$APP"
grep -Fq '.bn-mascot{' "$APP"
grep -Fq 'src="hanni-banner-mascot.png"' "$APP"
grep -Fq 'function bnCard()' "$APP"
grep -Fq 'nav-center-group' "$APP"
grep -Fq ':root[data-acc="gold"] nav.liquid-nav,' "$APP"
grep -Fq 'border:0!important;outline:0!important;border-radius:0!important;padding:0!important;' "$APP"
grep -Fq 'bottom:-8px!important' "$APP"
grep -Fq 'data-t="home"' "$APP"
grep -Fq 'data-t="apps"' "$APP"
grep -Fq 'data-t="network"' "$APP"
grep -Fq 'data-t="system"' "$APP"
grep -Fq '#bar .back[hidden]{display:none!important}' "$APP"
echo 'PASS: capsule header, independent permanent banner mascot, layered banner preview, gallery-style dock, and app/module asset sync'
