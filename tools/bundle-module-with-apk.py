#!/usr/bin/env python3
"""Bundle a verified com.hannibomb APK into a KernelSU/Magisk module ZIP."""
from __future__ import annotations
import argparse
import os
from pathlib import Path
import shutil
import subprocess
import sys
import zipfile

ROOT = Path(__file__).resolve().parents[1]
MODULE = ROOT / "module"
EXPECTED_PACKAGE = "com.hannibomb"


def run(cmd: list[str]) -> str:
    p = subprocess.run(cmd, text=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    if p.returncode:
        raise RuntimeError(f"Command failed ({p.returncode}): {' '.join(cmd)}\n{p.stdout}")
    return p.stdout.strip()


def find_aapt2() -> str | None:
    env = os.environ.get("AAPT2")
    if env and Path(env).is_file():
        return env
    found = shutil.which("aapt2")
    if found:
        return found
    prefix = os.environ.get("PREFIX")
    if prefix:
        candidate = Path(prefix) / "bin/aapt2"
        if candidate.is_file():
            return str(candidate)
    return None


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("apk", type=Path, help="Signed HanniBomb Release APK (applicationId com.hannibomb)")
    parser.add_argument("--output", type=Path, default=ROOT / "dist/HanniBomb-1.2.3-All-in-One-KSU-Magisk.zip")
    args = parser.parse_args()
    apk = args.apk.expanduser().resolve()
    if not apk.is_file() or apk.stat().st_size < 100_000:
        raise SystemExit(f"APK tidak ditemukan atau ukurannya tidak wajar: {apk}")
    aapt2 = find_aapt2()
    if not aapt2:
        raise SystemExit("aapt2 tidak ditemukan. Atur AAPT2=/path/to/aapt2 atau pastikan aapt2 ada di PATH.")
    package = run([aapt2, "dump", "packagename", str(apk)]).strip()
    if package != EXPECTED_PACKAGE:
        raise SystemExit(f"Package APK salah: {package!r}; harus {EXPECTED_PACKAGE!r}")

    apksigner = shutil.which("apksigner")
    android_home = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    if not apksigner and android_home:
        candidates = sorted((Path(android_home) / "build-tools").glob("*/apksigner"), reverse=True)
        if candidates:
            apksigner = str(candidates[0])
    if apksigner:
        print(run([apksigner, "verify", "--verbose", str(apk)]))
    else:
        print("PERINGATAN: apksigner tidak ditemukan; package ID diverifikasi, signature belum diverifikasi oleh script.")

    if not (MODULE / "customize.sh").is_file() or not (MODULE / "module.prop").is_file():
        raise SystemExit("Folder module tidak lengkap.")
    args.output.parent.mkdir(parents=True, exist_ok=True)
    temp = args.output.with_suffix(args.output.suffix + ".tmp")
    with zipfile.ZipFile(temp, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as zf:
        for p in sorted(MODULE.rglob("*")):
            if p.is_dir():
                continue
            rel = p.relative_to(MODULE).as_posix()
            if rel == "apk/README.txt":
                continue
            info = zipfile.ZipInfo(rel)
            mode = p.stat().st_mode & 0o777
            info.external_attr = (0o100000 | mode) << 16
            info.compress_type = zipfile.ZIP_DEFLATED
            zf.writestr(info, p.read_bytes())
        info = zipfile.ZipInfo("apk/hannibomb.apk")
        info.external_attr = (0o100644) << 16
        info.compress_type = zipfile.ZIP_DEFLATED
        zf.writestr(info, apk.read_bytes())
    with zipfile.ZipFile(temp) as zf:
        bad = zf.testzip()
        names = set(zf.namelist())
        if bad or "apk/hannibomb.apk" not in names or "customize.sh" not in names or "module.prop" not in names:
            temp.unlink(missing_ok=True)
            raise SystemExit(f"ZIP verifikasi gagal: {bad or 'file wajib tidak ada'}")
    temp.replace(args.output)
    print(f"All-in-One ZIP: {args.output}")
    print(f"Size: {args.output.stat().st_size:,} bytes")
    return 0

if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (OSError, RuntimeError) as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        raise SystemExit(1)
