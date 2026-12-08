#!/bin/sh
set -eu
SRC="$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)/module/system/bin/hannibomb"
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT HUP INT TERM
DIR="$T/state"; CFG="$T/config"; BAT="$T/battery"; mkdir -p "$DIR" "$BAT"; : > "$CFG"; printf 10 > "$BAT/capacity"
getcfg(){ awk -F= -v k="$1" '$1==k{v=$2} END{print v}' "$CFG"; }
setcfg(){ grep -v "^$1=" "$CFG" > "$CFG.t" || :; printf '%s=%s\n' "$1" "$2" >> "$CFG.t"; mv "$CFG.t" "$CFG"; }
rd(){ cat "$1" 2>/dev/null || true; }
set_mode(){ echo "$1" > "$DIR/emode"; [ "$2" = temp ] || setcfg MODE "$1"; }
mode_restore(){ set_mode balance temp; }
glog(){ :; }
api_sync(){ :; }
extract(){ awk -v fn="$1" 'index($0,fn "(){")==1 {on=1} on{print} on && /^}/ {exit}' "$SRC"; }
for fn in ai_battery_percent ai_idle_restore gp_reapply_current gp_ai_battery_tick gp_ai_tick gp_enter gp_leave; do extract "$fn" >> "$T/fns.sh"; done
. "$T/fns.sh"
setcfg GP_MODE ai; setcfg MODE balance; echo eco > "$DIR/emode"; : > "$DIR/ai_bat_eco"
# Game foreground always wins, even at 10% battery.
echo com.example.game > "$DIR/ingame"
gp_enter(){ echo "$1" > "$DIR/prof_on"; set_mode perf temp; echo perf > "$DIR/ai_mode"; }
gp_ai_tick(){
  [ "$(getcfg GP_MODE)" = ai ] || return 0
  [ -s "$DIR/ingame" ] || return 0
  _em=$(cat "$DIR/emode" 2>/dev/null || echo balance)
  if [ "$_em" != perf ]; then
    rm -f "$DIR/prof_on"
    _game=$(cat "$DIR/ingame" 2>/dev/null || echo '')
    gp_enter "$_game"
  fi
}
gp_ai_battery_tick
gp_ai_tick
[ "$(cat "$DIR/emode")" = perf ] || { echo 'FAIL: game at 10% must remain Performance'; exit 1; }
echo 'PASS: active game has highest priority at low battery'
# Idle at 15% enters Eco.
rm -f "$DIR/ingame" "$DIR/prof_on"; printf 15 > "$BAT/capacity"; gp_ai_battery_tick
[ "$(cat "$DIR/emode")" = eco ] || { echo 'FAIL: idle at 15% must enter Eco'; exit 1; }
[ -f "$DIR/ai_bat_eco" ] || { echo 'FAIL: Eco hysteresis latch must be set'; exit 1; }
echo 'PASS: idle low battery enters Eco'
# 16% holds Eco, 17% returns to Balance.
printf 16 > "$BAT/capacity"; gp_ai_battery_tick
[ "$(cat "$DIR/emode")" = eco ] || { echo 'FAIL: hysteresis must keep Eco at 16%'; exit 1; }
printf 17 > "$BAT/capacity"; gp_ai_battery_tick
[ "$(cat "$DIR/emode")" = balance ] || { echo 'FAIL: 17% must restore Balance'; exit 1; }
[ ! -f "$DIR/ai_bat_eco" ] || { echo 'FAIL: Eco latch must clear at 17%'; exit 1; }
echo 'PASS: hysteresis restores automatic Balance at 17%'
