#!/bin/sh
set -eu
SRC="$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)/module/system/bin/hannibomb"
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT HUP INT TERM
DIR="$T/state"; CFG="$T/config"; mkdir -p "$DIR"; : > "$CFG"; : > "$DIR/ingame"
getcfg(){ awk -F= -v k="$1" '$1==k{v=$2} END{print v}' "$CFG"; }
setcfg(){ grep -v "^$1=" "$CFG" > "$CFG.t" || :; printf '%s=%s\n' "$1" "$2" >> "$CFG.t"; mv "$CFG.t" "$CFG"; }
game_sync(){ :; }; gp_ai_battery_tick(){ echo tick >> "$T/actions"; }
gp_enter(){ echo "enter:$1" >> "$T/actions"; : > "$DIR/prof_on"; }
extract(){ awk -v fn="$1" 'index($0,fn "(){")==1 {on=1} on{print} on && /^}/ {exit}' "$SRC"; }
extract ai_global > "$T/fn.sh"; . "$T/fn.sh"
out=$(ai_global on)
[ "$(getcfg GP_MODE)" = ai ] || { echo 'FAIL: AI must be globally locked'; exit 1; }
[ "$(getcfg F_gameprofile)" = on ] || { echo 'FAIL: game watcher must be forced on'; exit 1; }
grep -q tick "$T/actions" || { echo 'FAIL: enabling command must evaluate idle state'; exit 1; }
case "$out" in OK\|*) :;; *) echo "FAIL: unexpected ON result: $out"; exit 1;; esac
out=$(ai_global off 2>&1 || true)
case "$out" in ERR\|*) :;; *) echo "FAIL: manual OFF must be rejected: $out"; exit 1;; esac
[ "$(getcfg GP_MODE)" = ai ] || { echo 'FAIL: OFF request must not disable AI'; exit 1; }
echo 'PASS: global AI is permanent; manual disable is rejected'
