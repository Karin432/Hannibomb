#!/system/bin/sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)"
APP="$ROOT/app/src/main/assets/index.html"
WEB="$ROOT/module/webroot/index.html"
grep -q 'HANNIBOMB LIQUID GLASS SPLASH' "$APP"
grep -q 'hbSplashAurora' "$APP"
grep -q 'backdrop-filter:blur(34px) saturate(178%)' "$APP"
grep -q 'hbSplashCardIn' "$APP"
grep -q 'hbMascotFloat' "$APP"
grep -q 'HANNIBOMB LIQUID GLASS SPLASH' "$WEB"
cmp -s "$APP" "$WEB"
python3 - "$APP" <<'PYTEST'
from pathlib import Path
import sys
s=Path(sys.argv[1]).read_text()
assert '<div class="sp-mascot"><img src="hanni-banner-mascot.png"' in s
assert '<span class="pbtn">ENTER</span>' in s
assert '#splash .crack-svg{display:none!important}' in s
assert 'prefers-reduced-motion:reduce' in s
print('PASS: liquid-glass splash, mascot, ENTER control, no glitch/crack effects, reduced-motion support')
PYTEST
echo 'PASS: app and module splash source are byte-identical'
