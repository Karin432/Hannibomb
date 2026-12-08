# Hannibomb module payload

- Module ID: `hannibomb`
- Display name: `Hannibomb`
- Version: `1.2.3` (`versionCode=123`)
- Author: `hannipham03`

The runtime entrypoint is `system/bin/hannibomb`; the lightweight helper remains `system/bin/uplite`. Persistent module data is stored under `/data/adb/hannibomb`.

The All-in-One installer embeds the signed Release APK at `apk/hannibomb.apk`. The installer attempts `pm install -r` during module installation and retries once after Android boot if Package Manager is not ready. Build the signed APK and create the combined ZIP with `bash tools/build-termux-all.sh` from the source root.


Hannibomb UI assets: `webroot/banner.png`, `webroot/hanni-banner-mascot.png`, and `webroot/launcher_icon.png` provide the HanniBomb Black & Gold visual identity. The fixed banner mascot is reused by splash and gate screens; native Android notification icons are kept in `app/src/main/res/drawable-nodpi/`.


## AI Auto Profile (revisi)
AI Auto Profile memakai prioritas game: selama game aktif, profil selalu Performa termasuk ketika baterai 15% atau kurang. Eco otomatis hanya diterapkan ketika tidak ada game aktif dan baterai <=15%. Saat game ditutup, profil harian dipulihkan, kecuali baterai masih <=15% sehingga Eco tetap aktif. Eco baterai dilepas pada >=17%. Lihat `../docs/AI-AUTO-PROFILE.md`.


AI Auto Profile is global by default after one-time migration. The foreground detector reads the resumed Activity/window focus before cgroup fallback. Display saturation is controlled by `color on|off|set 1.0..2.0` and stored across boots when enabled.


## AI Auto Global permanen

AI Auto Profile selalu aktif dan tidak memiliki sakelar OFF maupun pemilih profil manual. Backend mengunci `GP_MODE=ai` dan menolak perintah pergantian profil manual agar keputusan otomatis tidak tertimpa.

Urutan keputusan: game foreground → Performa (tetap menang pada baterai ≤15%); idle dengan baterai ≤15% → Eco; idle normal atau baterai pulih hingga ≥17% → Balance. Override refresh rate per-game tetap tersedia.

## Revisi Global AI + iOS Black/Gold

Semua game terdaftar mengikuti AI Auto Global. Pilihan profil manual Performa / Performa Lite / Eco dihapus dari halaman game dan beranda; hanya override refresh rate dan opsi game non-profil yang tetap tersedia.

WebUI modul memakai tema hitam AMOLED dengan aksen gold/kuning, gerakan halaman horizontal bergaya spring, backdrop statis, dan dukungan reduced-motion; aset aplikasi dan module WebUI disinkronkan.


## All-in-One installation

- ZIP root contains the KernelSU/Magisk module and `apk/hannibomb.apk`.
- `customize.sh` displays the HANNIBOMB identity, module ID `hannibomb`, and app ID `com.hannibomb`.
- The installer installs or updates the companion app without uninstalling an existing app on failure.
- If Package Manager is unavailable during flashing, `service.sh` retries installation after boot.
- APK installation result is recorded in `/data/adb/hannibomb/app-install.log`.
- If APK signing certificates differ from an already-installed copy, Android refuses the update; uninstall that app manually only after backing up its data, then flash again.


## Encore / AZenith architecture adaptation (HanniBomb 1.2.3)

HanniBomb now publishes a stable read-only state API under `/data/adb/hannibomb/api/`:

- `current_profile` — effective profile, source (global AI/game/manual/battery), active game and battery.
- `gameinfo` — package and PID for the foreground game.
- `app_status` — compact foreground/battery snapshot.
- `daemon_state` — module and game-monitor state.
- `capabilities` — read-only SoC/kernel node inventory (CPUFreq, PPM, GPU, GED, FPSGO, DVFSRC, thermal, touchpanel, ZRAM).
- `events.log` / `last_event` — bounded transition journal.

Inspect with `su -c /data/adb/modules/hannibomb/system/bin/hannibomb api status` or `... hannibomb doctor`. The capability inventory does not change kernel values. Unsupported nodes are reported as unavailable; the stock thermal framework is deliberately preserved.

This is a staged adaptation of the architecture patterns documented by Encore and AZenith: state/API separation, capability inventory, explicit profile source, and observable game transitions. HanniBomb still uses its existing shell watcher; it is **not** yet a native Binder/C++/Rust event daemon like Encore/AZenith. A native companion is a later phase requiring device-side foreground callback and lifecycle validation. No third-party source code or branding was copied.


## Notifikasi game dan floating overlay

Root watcher mengirim event broadcast eksplisit saat game dimulai, selesai, atau berganti. App receiver menampilkan notifikasi Android; StatusService menampilkan chip HanniBomb yang bisa digeser dan tetap mengambang selama sesi game jika pengguna memberikan izin **Tampilan di atas aplikasi** pada halaman Sistem di aplikasi. Saat game selesai, chip menghilang setelah notifikasi penutup.
