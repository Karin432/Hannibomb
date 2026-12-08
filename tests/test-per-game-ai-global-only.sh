#!/bin/sh
set -eu
SRC="$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)/module/system/bin/hannibomb"
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT HUP INT TERM
DIR="$T/state"; CFG="$T/config"; mkdir -p "$DIR"; : > "$CFG"
getcfg(){ awk -F= -v k="$1" '$1==k{v=$2} END{print v}' "$CFG"; }
setcfg(){ grep -v "^$1=" "$CFG" > "$CFG.t" || :; printf '%s=%s\n' "$1" "$2" >> "$CFG.t"; mv "$CFG.t" "$CFG"; }
game_sync(){ :; }
extract(){ awk -v fn="$1" 'index($0,fn "(){")==1 {on=1} on{print} on && /^}/ {exit}' "$SRC"; }
extract gp_game > "$T/gp_game.sh"; . "$T/gp_game.sh"
out=$(gp_game com.example.game perf 120 2>&1 || true)
case "$out" in ERR\|*) :;; *) echo "FAIL: manual per-game profile must be rejected: $out"; exit 1;; esac
[ -z "$(getcfg GPM_com.example.game)" ] || { echo 'FAIL: manual game mode must not be persisted'; exit 1; }
out=$(gp_game com.example.game - 120 2>&1)
case "$out" in OK*) :;; *) echo "FAIL: refresh-only setting should be accepted: $out"; exit 1;; esac
[ -z "$(getcfg GPM_com.example.game)" ] || { echo 'FAIL: per-game profile key must remain empty'; exit 1; }
[ "$(getcfg GPH_com.example.game)" = 120 ] || { echo 'FAIL: per-game Hz should be saved'; exit 1; }
echo 'PASS: per-game manual CPU/GPU modes are removed; refresh-rate override remains'
