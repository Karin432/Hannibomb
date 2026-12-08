#!/system/bin/sh
set -eu
SRC="$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)/module/system/bin/hannibomb"
T=$(mktemp -d)
trap 'rm -rf "$T"' EXIT HUP INT TERM
DIR="$T/state"; mkdir -p "$DIR" "$T/bin"
printf '%s\n' com.dts.freefiremax > "$DIR/games.txt"
export DIR MOCK_FG=com.dts.freefiremax MOCK_FORMAT=u0
cat > "$T/bin/dumpsys" <<'EOF'
#!/bin/sh
case "$1" in
  activity)
    case "$2:$MOCK_FORMAT" in
      top-resumed:dedicated) echo "ACTIVITY MANAGER TOP-RESUMED"; echo "ActivityRecord{a1 u0 ${MOCK_FG}/.MainActivity}" ;;
      *) case "$MOCK_FORMAT" in
        u0) echo "topResumedActivity=ActivityRecord{a1 u0 ${MOCK_FG}/.MainActivity t10}" ;;
        plain) echo "topResumedActivity=ActivityRecord{a1 ${MOCK_FG}/${MOCK_FG}.MainActivity t10}" ;;
        legacy) echo "mResumedActivity: ActivityRecord{a1 ${MOCK_FG}/.MainActivity}" ;;
        window_only|cmd_top|display_focus|dedicated) : ;;
      esac ;;
    esac
    ;;
  window)
    case "$MOCK_FORMAT:$2" in
      window_only:*) echo "mCurrentFocus=Window{a2 u0 ${MOCK_FG}/.MainActivity}" ;;
      display_focus:displays) echo "mCurrentFocus=Window{a2 u0 ${MOCK_FG}/${MOCK_FG}.MainActivity}" ;;
    esac ;;
esac
EOF
cat > "$T/bin/pidof" <<'EOF'
#!/bin/sh
[ "$1" = com.dts.freefiremax ] && echo 4321
EOF
cat > "$T/bin/cmd" <<'EOF'
#!/bin/sh
if [ "$1 $2" = "activity get-top-activity" ] && [ "$MOCK_FORMAT" = cmd_top ]; then echo "ACTIVITY ${MOCK_FG}/.MainActivity"; fi
EOF
chmod +x "$T/bin/dumpsys" "$T/bin/pidof" "$T/bin/cmd"
PATH="$T/bin:$PATH"; export PATH
getfn(){ awk -v fn="$1" 'index($0, fn "(){") == 1 {on=1} on{print} on && /^}/ {exit}' "$SRC"; }
{
  getfn pkg_from_activity_text
  getfn fg_pkg
  getfn fg_pkg_active
  getfn game_fgp
} > "$T/functions.sh"
top_tasks(){ echo ''; }
pid_top(){ return 1; }
. "$T/functions.sh"
for format in dedicated u0 plain legacy; do
  MOCK_FORMAT=$format; export MOCK_FORMAT
  result=$(game_fgp)
  [ "$result" = 'com.dts.freefiremax 4321' ] || { echo "FAIL: $format foreground activity not detected: [$result]" >&2; exit 1; }
  echo "PASS: $format ActivityManager format detects the foreground game"
done
MOCK_FORMAT=window_only; MOCK_FG=com.dts.freefiremax; export MOCK_FORMAT MOCK_FG
result=$(game_fgp)
[ "$result" = 'com.dts.freefiremax 4321' ] || { echo "FAIL: focused window fallback not detected: [$result]" >&2; exit 1; }
echo 'PASS: focused-window fallback detects the foreground game'
MOCK_FORMAT=cmd_top; MOCK_FG=com.dts.freefiremax; export MOCK_FORMAT MOCK_FG
result=$(game_fgp)
[ "$result" = 'com.dts.freefiremax 4321' ] || { echo "FAIL: cmd activity fallback not detected: [$result]" >&2; exit 1; }
echo 'PASS: cmd activity get-top-activity fallback detects the foreground game'
MOCK_FORMAT=display_focus; MOCK_FG=com.dts.freefiremax; export MOCK_FORMAT MOCK_FG
result=$(game_fgp)
[ "$result" = 'com.dts.freefiremax 4321' ] || { echo "FAIL: focused-display fallback not detected: [$result]" >&2; exit 1; }
echo 'PASS: focused-display fallback detects the foreground game'
MOCK_FORMAT=u0; MOCK_FG=com.android.launcher3; export MOCK_FORMAT MOCK_FG
result=$(game_fgp)
[ -z "$result" ] || { echo "FAIL: launcher incorrectly detected as game: [$result]" >&2; exit 1; }
echo 'PASS: non-game foreground Activity is ignored'
