#!/system/bin/sh
set -eu
SRC="$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)/module/system/bin/hannibomb"
entry=$(grep -n 'AI Global harus menerapkan Performa segera' "$SRC" | cut -d: -f1)
worker=$(grep -n '( sleep 8;' "$SRC" | head -n1 | cut -d: -f1)
[ -n "$entry" ] && [ -n "$worker" ] && [ "$entry" -lt "$worker" ] || { echo 'FAIL: immediate AI entry must precede delayed worker' >&2; exit 1; }
sed -n "${entry},$((worker-1))p" "$SRC" | grep -Fq 'gp_enter "$cur"' || { echo 'FAIL: game entry must call gp_enter immediately' >&2; exit 1; }
sed -n "${entry},$((worker-1))p" "$SRC" | grep -Fq 'getcfg GP_MODE' || { echo 'FAIL: immediate path must be gated by global AI mode' >&2; exit 1; }
echo 'PASS: global AI applies Performa synchronously on foreground game entry'
