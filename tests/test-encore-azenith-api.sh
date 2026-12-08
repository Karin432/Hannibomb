#!/bin/sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)"
API="$ROOT/module/system/bin/hannibomb-api"
MAIN="$ROOT/module/system/bin/hannibomb"
[ -x "$API" ] || { echo "FAIL: API helper missing/executable"; exit 1; }
sh -n "$API"
sh -n "$MAIN"
grep -Fq 'api_sync "profile:$1"' "$MAIN"
grep -Fq 'api_sync "game:enter:$1"' "$MAIN"
grep -Fq 'api_sync "game:leave-restore"' "$MAIN"
grep -Fq 'thermal_framework=preserved' "$API"
grep -Fq 'atomic "$API/current_profile"' "$API"
grep -Fq 'atomic "$API/capabilities"' "$API"
! grep -Eq 'service call SurfaceFlinger|echo .* > /sys/|echo .* > /proc/' "$API" || { echo "FAIL: capability helper must not write kernel nodes"; exit 1; }
echo "PASS: staged Encore/AZenith state API and read-only capability inventory"
