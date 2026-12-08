#!/bin/sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)"
APP="$ROOT/app/src/main/assets/index.html"
WEB="$ROOT/module/webroot/index.html"
BANNER="$ROOT/app/src/main/assets/banner.png"
[ -s "$BANNER" ] || { echo 'FAIL: banner art missing'; exit 1; }
cmp -s "$APP" "$WEB" || { echo 'FAIL: app and module WebUI differ'; exit 1; }
grep -Fq '.liquid-backdrop:before,.liquid-backdrop:after{display:none!important' "$APP"
grep -Fq '@keyframes hbPageEnter' "$APP"
grep -Fq -- '--hb-motion-normal:150ms' "$APP" || grep -Fq 'hb-motion-normal:150ms' "$APP"
grep -Fq 'prefers-reduced-motion:reduce' "$APP"
grep -Fq '.spoof-empty{' "$APP"
grep -Fq 'font-size:clamp(18px,4.6vw,24px)' "$APP"
grep -Fq 'function refreshOverlayPermissionStatus()' "$APP"
grep -Fq 'hasOverlayPermission()' "$ROOT/app/src/main/java/com/hannibomb/MainActivity.java"
grep -Fq 'requestOverlayPermission()' "$ROOT/app/src/main/java/com/hannibomb/MainActivity.java"
grep -Fq 'hanni-banner-mascot' "$APP"
echo 'PASS: dark stable backdrop, adaptive header, balanced empty state, motion tokens and app/module WebUI sync'
