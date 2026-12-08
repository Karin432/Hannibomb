#!/system/bin/sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
RES="$ROOT/app/src/main/res/drawable-nodpi/ic_stat_hannibomb.png"
[ -s "$RES" ] || { echo 'FAIL: Android notification drawable is missing' >&2; exit 1; }
grep -Fq 'setSmallIcon(R.drawable.ic_stat_hannibomb)' "$ROOT/app/src/main/java/com/hannibomb/StatusService.java" || { echo 'FAIL: status service is not using the supplied icon resource' >&2; exit 1; }
grep -Fq 'setSmallIcon(R.drawable.ic_stat_hannibomb)' "$ROOT/app/src/main/java/com/hannibomb/GameEventReceiver.java" || { echo 'FAIL: game event notifications are not using the supplied icon resource' >&2; exit 1; }
echo 'PASS: native notification icon resource is present and wired to both Android notification paths'
