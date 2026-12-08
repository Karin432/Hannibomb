#!/bin/sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)"
MAIN="$ROOT/module/system/bin/hannibomb"
RECEIVER="$ROOT/app/src/main/java/com/hannibomb/GameEventReceiver.java"
SERVICE="$ROOT/app/src/main/java/com/hannibomb/StatusService.java"
MANIFEST="$ROOT/app/src/main/AndroidManifest.xml"
[ -s "$RECEIVER" ] && [ -s "$SERVICE" ] || { echo 'FAIL: receiver or overlay service missing'; exit 1; }
sh -n "$MAIN"
TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT HUP INT TERM
DIR="$TMP/state"; mkdir -p "$DIR"; printf '%064d\n' 0 > "$DIR/event.token"
am(){ printf '%s\n' "$*" >> "$TMP/am.log"; }
awk 'index($0,"hb_game_event(){")==1{on=1} on{print} on && /^}/ {exit}' "$MAIN" > "$TMP/event.sh"
. "$TMP/event.sh"
hb_game_event enter com.example.game
hb_game_event exit com.example.game
before=$(wc -l < "$TMP/am.log")
hb_game_event enter 'com.example.game;touch /tmp/unsafe'
after=$(wc -l < "$TMP/am.log")
[ "$before" -eq 2 ] && [ "$after" -eq "$before" ] || { echo 'FAIL: event helper did not safely validate package names'; exit 1; }
grep -Fq 'com.hannibomb.ACTION_GAME_EVENT' "$TMP/am.log" || { echo 'FAIL: explicit event action missing from broadcast'; exit 1; }
grep -Fq -- '--es token' "$TMP/am.log" || { echo 'FAIL: authenticated event token missing'; exit 1; }
grep -Fq -- '--el timestamp' "$TMP/am.log" || { echo 'FAIL: timestamp missing'; exit 1; }
grep -Fq 'hb_game_event enter "$cur"' "$MAIN" || { echo 'FAIL: game enter event is not emitted'; exit 1; }
grep -Fq 'hb_game_event exit "$lastg"' "$MAIN" || { echo 'FAIL: game exit event is not emitted'; exit 1; }
grep -Fq 'hb_game_event exit "$_hb_old_game"' "$MAIN" || { echo 'FAIL: direct game switch must close old session'; exit 1; }
grep -Fq 'com.hannibomb.ACTION_GAME_EVENT' "$RECEIVER"
grep -Fq 'NotificationManager.IMPORTANCE_HIGH' "$RECEIVER"
grep -Fq 'manager.notify(entering ? ENTER_ID : EXIT_ID, notification)' "$RECEIVER"
grep -Fq 'android:name=".GameEventReceiver"' "$MANIFEST"
grep -Fq 'android:exported="true"' "$MANIFEST"
grep -Fq 'android.permission.SYSTEM_ALERT_WINDOW' "$MANIFEST"
grep -Fq 'WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY' "$SERVICE"
grep -Fq 'Settings.canDrawOverlays(this)' "$SERVICE"
grep -Fq 'setDuration(280)' "$SERVICE"
grep -Fq 'setDuration(180)' "$SERVICE"
echo 'PASS: game enter/exit broadcasts, Android notifications, and permission-gated floating overlay are wired'
