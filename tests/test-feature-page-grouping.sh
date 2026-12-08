#!/system/bin/sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)"
HTML="$ROOT/app/src/main/assets/index.html"
[ "$(grep -c '<button data-t=' "$HTML")" -eq 4 ]
grep -q 'data-t="home"' "$HTML"
grep -q 'data-t="apps"' "$HTML"
grep -q 'data-t="network"' "$HTML"
grep -q 'data-t="system"' "$HTML"
! grep -Eq 'data-t="(tweaks|power|set)"' "$HTML"
grep -q 'function pageDevice(s)' "$HTML"
grep -q 'function pageTweaks(s)' "$HTML"
grep -q 'function pagePower(s)' "$HTML"
grep -q 'function pageSystem(s)' "$HTML"
grep -q 'function pageSet(s)' "$HTML"
grep -q 'function pageNetwork(s)' "$HTML"
grep -q 'function pageApps(s)' "$HTML"
grep -q 'class="liquid-backdrop"' "$HTML"
grep -q 'liquid-nav' "$HTML"
python3 - "$HTML" <<'PYTEST'
from pathlib import Path
import sys
s=Path(sys.argv[1]).read_text()
def block(a,b): return s[s.index(a):s.index(b,s.index(a))]
game=block('function pageGame(s){','async function delGame')
system=block('function pageSystem(s){','async function fixBoot')
device=block('function pageDevice(s){','const TG_URL=')
assert 'pageTweaks(s)' in game
assert 'memCard(s)' in game and 'dramCard(s)' in game and 'idleCard(s)' in game
assert "'I/O Scheduler'" in game
assert 'pageTweaks(s)' not in device
assert 'memCard(s)' not in system and 'dramCard(s)' not in system and 'idleCard(s)' not in system
assert 'I/O Scheduler' not in system
assert 'pagePower(s)' in device and 'pageSet(s)' in system
print('PASS: all performance tuning is grouped under Game; System contains general device settings')
PYTEST
echo 'PASS: exactly four primary pages; performance features belong to Game'
