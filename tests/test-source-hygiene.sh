#!/system/bin/sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
# Obsolete duplicate graphics and superseded build/recovery files must stay out of releases.
for stale in \
  "$ROOT/app/src/main/assets/hanni-mascot.png" \
  "$ROOT/module/webroot/hanni-mascot.png" \
  "$ROOT/app/src/main/assets/ic_stat_hannibomb.png" \
  "$ROOT/module/webroot/ic_stat_hannibomb.png" \
  "$ROOT/docs/assets/hannibomb-banner-original.webp" \
  "$ROOT/docs/RECOVERY-NOTES.md" \
  "$ROOT/build-termux.sh" \
  "$ROOT/tools/build-all-in-one.sh"; do
  [ ! -e "$stale" ] || { echo "FAIL: obsolete file remains: ${stale#"$ROOT"/}" >&2; exit 1; }
done
# The permanent mascot asset is shared by splash, gate and banner.
[ -s "$ROOT/app/src/main/assets/hanni-banner-mascot.png" ]
[ -s "$ROOT/module/webroot/hanni-banner-mascot.png" ]
grep -Fq 'src="hanni-banner-mascot.png"' "$ROOT/app/src/main/assets/index.html"
grep -Fq 'src="hanni-banner-mascot.png"' "$ROOT/app/src/main/assets/gate.html"
grep -Fq 'src="hanni-banner-mascot.png"' "$ROOT/module/webroot/index.html"
grep -Fq 'src="hanni-banner-mascot.png"' "$ROOT/module/webroot/gate.html"
# UI files are mirrored exactly between Android and the root module.
for name in index.html gate.html banner.png hanni-banner-mascot.png launcher_icon.png; do
  cmp -s "$ROOT/app/src/main/assets/$name" "$ROOT/module/webroot/$name" || {
    echo "FAIL: Android/module asset drift: $name" >&2; exit 1;
  }
done
# Only the Android drawable resource is retained for native status-bar notifications.
[ -s "$ROOT/app/src/main/res/drawable-nodpi/ic_stat_hannibomb.png" ]
! grep -R -n --exclude='test-source-hygiene.sh' 'ic_stat_hannibomb.png' "$ROOT/app/src/main/assets" "$ROOT/module/webroot" >/dev/null 2>&1
# One documented, comprehensive Termux build entry point remains.
[ -x "$ROOT/tools/build-termux-all.sh" ]
! grep -R -n 'build-all-in-one.sh\|bash build-termux.sh' "$ROOT/README.md" "$ROOT/docs" "$ROOT/module" >/dev/null 2>&1
# Signing secrets never belong in source archives.
! find "$ROOT" -type f \( -name 'keystore.properties' -o -name '*.jks' -o -name '*.keystore' \) | grep -q .
echo 'PASS: source hygiene, persistent mascot references, mirrored assets and single build entry point'
