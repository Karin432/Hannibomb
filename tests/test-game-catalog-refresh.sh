#!/bin/sh
set -eu
SRC="$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)/module/system/bin/hannibomb"
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT HUP INT TERM
DIR="$T/state"; MODD="$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)/module"; mkdir -p "$DIR" "$T/bin"; export MODD
printf '%s\n' com.user.custom.game > "$DIR/games.txt"
cat > "$T/bin/pm" <<'EOF'
#!/bin/sh
[ "$1 $2" = "list packages" ] || exit 0
printf '%s\n' package:com.dts.freefiremax package:com.user.custom.game package:com.example.other
EOF
chmod +x "$T/bin/pm"; PATH="$T/bin:$PATH"; export PATH DIR
getfn(){ awk -v fn="$1" 'index($0,fn "(){")==1 {on=1} on{print} on && /^}/ {exit}' "$SRC"; }
{ getfn games_catalog; getfn games_refresh_catalog; } > "$T/functions.sh"
. "$T/functions.sh"
games_refresh_catalog
grep -Fxq com.dts.freefiremax "$DIR/games.txt" || { echo 'FAIL: installed catalogue game was not merged'; exit 1; }
grep -Fxq com.user.custom.game "$DIR/games.txt" || { echo 'FAIL: user-added game was removed'; exit 1; }
! grep -Fxq com.example.other "$DIR/games.txt" || { echo 'FAIL: unsupported package was incorrectly added'; exit 1; }
echo 'PASS: stale game list is refreshed without deleting user-added games'
