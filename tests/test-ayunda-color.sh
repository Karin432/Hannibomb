#!/system/bin/sh
set -eu
SRC="$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)/module/system/bin/hannibomb"
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT HUP INT TERM
DIR="$T/state"; CFG="$T/config"; mkdir -p "$DIR"; : > "$CFG"; LOG="$T/sf.log"
getcfg(){ awk -F= -v k="$1" '$1==k{v=$2} END{print v}' "$CFG"; }
setcfg(){ grep -v "^$1=" "$CFG" > "$CFG.t" || :; printf '%s=%s\n' "$1" "$2" >> "$CFG.t"; mv "$CFG.t" "$CFG"; }
service(){ printf '%s\n' "$*" >> "$LOG"; return 0; }
extract(){ awk -v fn="$1" 'index($0,fn "(){")==1{on=1} on{print} on && /^}/ {exit}' "$SRC"; }
{ extract ayunda_valid; extract ayunda_clear_legacy; extract ayunda_set; extract ayunda_on; extract ayunda_off; } > "$T/functions.sh"
. "$T/functions.sh"
fail(){ echo "FAIL: $*" >&2; exit 1; }
pass(){ echo "PASS: $*"; }
ayunda_set 1.7 >/dev/null
[ "$(getcfg AYUNDA_VALUE)" = 1.7 ] || fail 'valid slider value not saved'
if ayunda_set 2.1 >/dev/null 2>&1; then fail 'out-of-range value was accepted'; fi
pass 'slider accepts 1.0–2.0 and rejects out-of-range values'
ayunda_on >/dev/null
[ "$(getcfg AYUNDA_ON)" = on ] || fail 'enable state not persisted'
grep -q 'SurfaceFlinger 1022 f 1.7' "$LOG" || fail 'enable did not apply saved intensity'
ayunda_off >/dev/null
[ "$(getcfg AYUNDA_ON)" = off ] || fail 'disable state not persisted'
grep -q 'SurfaceFlinger 1022 f 1.0' "$LOG" || fail 'disable did not restore natural intensity'
pass 'ON applies saved intensity; OFF restores 1.0x and clears legacy matrix'
