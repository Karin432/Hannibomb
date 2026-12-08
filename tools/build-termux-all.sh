#!/data/data/com.termux/files/usr/bin/bash
set -Eeuo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

say(){ printf '\n\033[1;33m[HanniBomb] %s\033[0m\n' "$*"; }
fail(){ printf '\n[ERROR] %s\n' "$*" >&2; exit 1; }

command -v pkg >/dev/null 2>&1 || fail "Jalankan script ini dari Termux."

# Install only missing build prerequisites; keep existing user signing files untouched.
if ! command -v python >/dev/null 2>&1 || ! command -v java >/dev/null 2>&1 || ! command -v gradle >/dev/null 2>&1; then
  say "Memasang dependensi Termux yang belum tersedia..."
  pkg update -y
  pkg install -y python openjdk-17 gradle
fi

export JAVA_HOME="${JAVA_HOME:-$PREFIX/lib/jvm/java-17-openjdk}"
[ -x "$JAVA_HOME/bin/java" ] || JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")"
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/android-sdk}"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export AAPT2="${AAPT2:-$PREFIX/bin/aapt2}"

[ -x "$JAVA_HOME/bin/java" ] || fail "OpenJDK 17 tidak ditemukan. Periksa JAVA_HOME."
command -v gradle >/dev/null 2>&1 || fail "Gradle tidak ditemukan setelah instalasi."
GRADLE_VERSION="$(gradle --version | awk '/^Gradle /{print $2; exit}')"
case "$GRADLE_VERSION" in 8.*) ;; *) fail "Gunakan Gradle 8.x yang kompatibel dengan Android Gradle Plugin 8.5.2; terdeteksi: ${GRADLE_VERSION:-unknown}." ;; esac
command -v python >/dev/null 2>&1 || fail "Python tidak ditemukan."
[ -s "$ANDROID_HOME/platforms/android-35/android.jar" ] || fail "Android SDK Platform 35 tidak ditemukan di $ANDROID_HOME. Jalankan setup SDK terlebih dahulu."
if [ ! -x "$AAPT2" ]; then AAPT2="$(command -v aapt2 2>/dev/null || true)"; fi
[ -n "$AAPT2" ] && [ -x "$AAPT2" ] || fail "aapt2 tidak ditemukan. Install aapt2 atau set AAPT2."
[ -s "$ROOT/keystore.properties" ] || fail "keystore.properties tidak ada. Salin konfigurasi signing pribadi ke root proyek; jangan bagikan JKS/password."

# Verify the keystore path referenced by keystore.properties without printing secrets.
STORE_FILE="$(sed -n 's/^storeFile[[:space:]]*=[[:space:]]*//p' "$ROOT/keystore.properties" | tail -n1 | tr -d '\r')"
[ -n "$STORE_FILE" ] || fail "storeFile belum diisi pada keystore.properties."
case "$STORE_FILE" in /*) KEY_PATH="$STORE_FILE" ;; *) KEY_PATH="$ROOT/$STORE_FILE" ;; esac
[ -s "$KEY_PATH" ] || fail "File keystore tidak ditemukan: $KEY_PATH"

say "Lingkungan build"
java -version
gradle --version | head -n 8

say "Menjalankan seluruh tes regresi"
for test_file in "$ROOT"/tests/*.sh; do
  [ -f "$test_file" ] || continue
  printf ' - %s\n' "$(basename "$test_file")"
  bash "$test_file" || fail "Tes gagal: $(basename "$test_file")"
done

say "Membangun APK Release bertanda tangan"
gradle --no-daemon --max-workers=2 :app:clean :app:assembleRelease
APK="$ROOT/app/build/outputs/apk/release/app-release.apk"
[ -s "$APK" ] || fail "APK Release tidak dihasilkan."

say "Memverifikasi package dan signature"
PKG="$("$AAPT2" dump packagename "$APK" 2>/dev/null || aapt2 dump packagename "$APK")"
[ "$PKG" = "com.hannibomb" ] || fail "Application ID salah: $PKG"
APKSIGNER="$(find "$ANDROID_HOME/build-tools" -type f -name apksigner 2>/dev/null | sort -V | tail -n1)"
[ -n "$APKSIGNER" ] || fail "apksigner tidak ditemukan di Android SDK Build Tools."
"$APKSIGNER" verify --verbose "$APK"

say "Membuat ZIP All-in-One KernelSU/Magisk"
python "$ROOT/tools/bundle-module-with-apk.py" "$APK" --output "$ROOT/dist/HanniBomb-1.2.3-All-in-One-KSU-Magisk.zip"
ZIP="$ROOT/dist/HanniBomb-1.2.3-All-in-One-KSU-Magisk.zip"
[ -s "$ZIP" ] || fail "ZIP All-in-One tidak terbentuk."
python - "$ZIP" <<'PYZIP'
import sys, zipfile
p=sys.argv[1]
with zipfile.ZipFile(p) as z:
    bad=z.testzip()
    required={'module.prop','customize.sh','service.sh','apk/hannibomb.apk'}
    missing=required-set(z.namelist())
    if bad or missing:
        raise SystemExit(f"ZIP invalid: bad={bad}, missing={sorted(missing)}")
print('ZIP integrity: OK')
PYZIP

say "Menyalin hasil ke Download"
mkdir -p "$HOME/storage/downloads"
cp "$APK" "$HOME/storage/downloads/HanniBomb-1.2.3-Release-AI-Global.apk"
cp "$ZIP" "$HOME/storage/downloads/HanniBomb-1.2.3-All-in-One-KSU-Magisk.zip"

say "BUILD SELESAI"
ls -lh "$HOME/storage/downloads/HanniBomb-1.2.3-Release-AI-Global.apk" "$HOME/storage/downloads/HanniBomb-1.2.3-All-in-One-KSU-Magisk.zip"
sha256sum "$HOME/storage/downloads/HanniBomb-1.2.3-Release-AI-Global.apk" "$HOME/storage/downloads/HanniBomb-1.2.3-All-in-One-KSU-Magisk.zip"
echo "Flash ZIP All-in-One melalui KernelSU/Magisk, lalu reboot."
