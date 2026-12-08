# Hannibomb 1.2.3 — Reconstructed Android Studio Source

This is a **reconstructed, build-oriented source project** rebadged as Hannibomb from the supplied Comatoze v2.100.2 package. It is not the original publisher's uncompiled source tree.

## Network and Wi-Fi backup

The Network page includes the PingPimp-derived DNS provider catalog, manual and Smart Auto DNS selection (separate saved choices for Wi-Fi and mobile data), Android Wi-Fi low-latency controls, and a conservative reversible TCP profile. Both the HanniBomb Android app and the Magisk/KernelSU WebUI can list saved Wi-Fi profiles, reveal a password only on explicit request, export AES-256-GCM encrypted `.hbwifi` backups, and restore compatible personal networks with user/system confirmation. The app WebView bridge is restricted to fixed HanniBomb module commands; the app and module identities remain `com.hannibomb` and `hannibomb`. See `docs/PINGPIMP-NETWORK-ADAPTATION.md` for compatibility limits and details.

## Hannibomb identity

- Module ID: `hannibomb`
- Module name: `Hannibomb`
- Module version: `1.2.3` (`versionCode=123`)
- Module author: `hannipham03`
- Android application label: `Hannibomb`
- Android application ID / namespace: `com.hannibomb`
- Android version: `1.2.3` (`versionCode=123`)
- Local WebView origin: `https://hannibomb.local/`
- Module runtime paths: `/data/adb/modules/hannibomb` and `/data/adb/hannibomb`

## Project layout

- `app/`: reconstructed Android Studio application project (Java host layer, manifest, resources, and WebUI assets).
- `module/`: KernelSU/Magisk module payload, WebUI, and shell scripts.
- `docs/`: reconstruction notes and migration cautions.

## Important source limitation

The supplied APK contained compiled `classes.dex`, not the publisher's Java source. The Java files under `app/src/main/java/com/hannibomb` are a reconstructed host implementation inferred from the APK's observable interfaces and strings. The upstream APK/DEX and redundant input ZIP are intentionally excluded from this cleaned package. The reconstructed Java files are not guaranteed to be identical to the original implementation.

The WebUI and module shell payloads were rebranded and their module/application paths updated. The legacy companion package `com.ultrapower.fps` remains an external compatibility reference. The in-app and installer Telegram destination is `https://t.me/hannibomb_project`.

## Build

Requirements: JDK 17, Android SDK platform 35, Android Build Tools 35.0.0, and Gradle 8.7 or newer.

```bash
gradle --no-daemon :app:assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`. For release signing, configure your own keystore in the local Gradle signing configuration; do not commit signing credentials.

The archive delivered for this revision is **source-only**. It is not directly flashable and does not contain a compiled APK. Build the All-in-One APK/module package in Termux after installing the JDK, Gradle, Android SDK, and configuring your private signing key.

## Install/migration caution

Hannibomb uses a **new module ID** (`hannibomb`) and **new Android application ID** (`com.hannibomb`). It will not update the previous `ultrapower` module or `com.comatoze` application in place. Before installing on a device that still has the old package, disable/uninstall the old module and reboot to avoid two modules competing to apply CPU/GPU and system-property tweaks. Uninstall the old app separately if you no longer need it. Back up your configuration first.

The module can be distributed as an All-in-One ZIP containing both the KernelSU/Magisk payload and the signed Android app at `apk/hannibomb.apk`. The installer attempts `pm install -r` while flashing and retries after boot if Package Manager is not ready. Build and bundle both together with `bash tools/build-termux-all.sh`; this requires the local `keystore.properties` and keeps that file out of the ZIP.


## Hannibomb visual refresh

The app launcher icon, status-bar small notification icon, and Hanni mascot are copied from the user's Hannibomb Library assets. The home hero uses a replaceable black-and-gold `banner.png` background plus a separate fixed foreground asset, `hanni-banner-mascot.png`. The small mascot remains visible even when a user chooses a different banner image in Settings. The splash screen and root gate retain their mascot treatment. The UI uses an iOS-inspired black theme with gold/yellow accents, reorganized tweak categories, and a Liquid Glass splash screen.

Native notification: `R.drawable.ic_stat_hannibomb` is the monochrome status-bar icon; `R.drawable.hanni_mascot` is the expanded notification artwork.


## Profil Game HanniBomb 1.2.3 (AI Auto Profile)

Satu pengendali AI Auto global selalu aktif: **game foreground → Performa**, termasuk ketika baterai 15% atau kurang; **idle dengan baterai ≤15% → Eco**; dan **idle normal / baterai pulih ≥17% → Balance**. Tidak ada pemilih profil manual global maupun CPU/GPU per-game. Override refresh rate per-game tetap tersedia. Detail dan tabel skenario ada di `docs/AI-AUTO-PROFILE.md`.

## Cleanup

Pembersihan source menghapus artwork historis yang tidak direferensikan, file gambar duplikat yang identik, script build lama yang tumpang tindih, cache/hasil build, dan catatan recovery yang sudah tidak sesuai. Aset yang memang dibutuhkan oleh APK dan module tetap tersedia; salinan UI app/module dipertahankan dan diuji agar tetap identik.


## Patch: AI Global, Color Enhancer, and motion UI

- Game foreground detection checks resumed Activity/window focus before falling back to top-app cgroup/PID data. This improves detection on ROMs whose `top-app` task files are stale or unavailable.
- The global `GP_MODE=ai` controller is permanently enabled. All manual global and per-game CPU/GPU profile choices have been removed; all registered games follow the same automatic decision. Per-game refresh-rate options remain separate.
- The previous multi-channel color matrix/presets have been replaced by an Ayunda Risu-style SurfaceFlinger saturation control (1.0×–2.0×, ON/OFF). The reference project is archived; HanniBomb implements its own UI and shell bridge.
- Main tabs support horizontal swipe gestures and direction-aware page transitions. The visual style uses a consistent dark liquid-glass/Material-inspired system; this WebView project does not port BitChord's native Jetpack Compose architecture or copy its source code.
- Telegram destination: `https://t.me/hannibomb_project`.


## Perubahan kontrol AI Global

- AI Auto Profile · Global selalu aktif dan tidak mempunyai sakelar ON/OFF.
- Backend menolak perintah pergantian profil manual agar keputusan AI tidak tertimpa.
- Profil CPU/GPU manual per-game telah dihapus; halaman Profil Per Game hanya mempertahankan override refresh rate dan opsi game lain yang bukan pemilihan profil.
- Tema aplikasi dan WebUI menggunakan hitam bergaya iOS dengan aksen gold/kuning.

## Latest UI / AI revision

- Global AI applies `Performa` synchronously when a registered game is confirmed as the foreground activity; the dedicated `dumpsys activity top-resumed` result is checked before the broader ActivityManager and WindowManager fallbacks.
- The notification small icon is the user-supplied PNG copied byte-for-byte into the Android drawable, app assets, and module WebUI assets.
- Four-page navigation: Beranda, Game, Jaringan, and Sistem. All CPU/GPU, FPS/frame pacing, thermal, RAM/ZRAM/DRAM, idle RAM cleanup, and I/O Scheduler tuning is grouped under Game.
- All functional glyphs use a consistent iOS Settings-inspired rounded tile style over the Black & Gold theme.
- Local shell/unit checks and JavaScript syntax checks are included under `tests/`. Hardware runtime behavior must still be verified on the target ROM/device.


## All-in-One module package

Run `bash tools/build-termux-all.sh` from Termux to build the signed Release APK, verify its application ID (`com.hannibomb`), embed it as `apk/hannibomb.apk`, create a flashable ZIP, and copy that ZIP to the Download folder. The ZIP installer identifies itself as HANNIBOMB / module ID `hannibomb`; it does not display the legacy Comatoze name. If the installed app already exists with a different signing certificate, Android blocks the update and the installer preserves the existing app rather than uninstalling it.


## Liquid Glass Four-Page UI

The primary navigation is consolidated to four destinations: Beranda, Game, Jaringan, and Sistem. The Game page groups gaming and performance tuning, while Sistem contains general system functions, storage maintenance, diagnostics, display, and app preferences. The app WebView and KernelSU/Magisk WebUI share the same Liquid Glass design and page layout. See `docs/LIQUID-GLASS-FOUR-PAGE-UI.md`.


### Foreground game and status notification diagnostics

The global AI monitor reads the dedicated top-resumed Activity first, then falls back through ActivityManager, `cmd activity`, Activity top, and focused-window data. On game entry it applies Performa immediately and verifies the effective profile every monitor pass. Use the in-app **Cek Pemantau Game** action to inspect `foreground_activity`, `activity_probe`, `window_probe`, `ai_marker`, `emode`, and `prof_on`. Android 13+ requires notification permission; the foreground status service is started after permission is granted and is restored after reboot while permission remains allowed. See `docs/AI-AUTO-FOREGROUND-FIX.md` for device diagnostics.


## Encore / AZenith-inspired module architecture

This revision adds a stable root-owned file API at `/data/adb/hannibomb/api/` for profile state, foreground game information, daemon/monitor health, a read-only chipset capability inventory, and a bounded transition journal. Inspect it with `su -c /data/adb/modules/hannibomb/system/bin/hannibomb api status` or run the read-only capability report with `su -c /data/adb/modules/hannibomb/system/bin/hannibomb doctor`. See `docs/ENCORE-AZENITH-ARCHITECTURE-ADAPTATION.md` for the implementation boundary and safety notes.


## Automatic profile policy

HanniBomb 1.2.3 uses one permanently enabled global AI Auto Profile: game foreground = Performa, idle battery ≤15% = Eco, and normal/recovered idle = Balance. Manual global and per-game CPU/GPU profile selectors are removed; only per-game refresh-rate overrides remain. See `docs/AI-AUTO-PROFILE.md` and `docs/ENCORE-AZENITH-ARCHITECTURE-ADAPTATION.md`.

## Game event notifications and floating HanniBomb chip

The root game watcher sends one explicit app broadcast at each confirmed game-session edge (enter, exit, or direct switch). `GameEventReceiver` posts a separate Android notification for the transition, while the already-running `StatusService` displays a draggable HanniBomb chip above the game when the user has granted **Display over other apps**. The chip remains visible for the active game session and disappears after the exit notice. The permission entry is in **Sistem → Tampilan di atas aplikasi**. Notification permission is still controlled by Android and can be revoked by the user.

The manager's page transitions and touch feedback use a small motion scale (100/150/200/400 ms) with spring-like easing and a `prefers-reduced-motion` fallback. The Black & Gold backdrop stays dark and non-animated so empty sub-pages do not expose the old purple/pink moving background.


## Capsule header, persistent banner mascot, and gallery-style dock

- The top app header is a full-width rounded capsule with a fixed app icon, compact device subtitle, and circular power control.
- The home banner is layered: a replaceable background (`banner.png` or the user's selected image) and a separate permanent foreground mascot (`hanni-banner-mascot.png`). Changing the background does not replace or hide the foreground mascot.
- The banner settings preview also displays the permanent mascot as its own image layer.
- The four primary destinations are arranged like the supplied gallery dock: circular Beranda and Sistem endpoints with a long center capsule containing Game and Jaringan.
- App and module WebUI assets are kept byte-identical.


## Build otomatis Termux (Release + All-in-One)

Dari root proyek jalankan `bash tools/build-termux-all.sh`. Script memasang dependensi Termux yang belum ada, memeriksa Java 17/Gradle/SDK Platform 35/keystore, menjalankan tes, membangun APK Release, memverifikasi package dan signature, membuat ZIP KSU/Magisk All-in-One, lalu menyalin APK dan ZIP ke `~/storage/downloads`. File keystore dan `keystore.properties` pribadi tidak disertakan dalam source archive.


## Latest live-state and background update

The latest source patch fixes AI Auto status reporting by reading the effective profile maintained by the root daemon, adds a lightweight foreground live-status channel, separates active Android DNS from HanniBomb's saved DNS policy, and reduces Smart Auto route re-evaluation to five seconds. Game exit notification detection uses a shorter anti-flicker window; game notifications have a dedicated high-importance channel and use the profile state reported by the daemon.

The Settings page now fixes the theme to Black & Gold dark and offers a user-consented Android battery-optimization exemption request. On ColorOS, enable Auto-launch / Allow Background Activity or No restrictions, and lock HanniBomb in Recents as well. **No app can guarantee persistence after Android Force stop.** See `docs/LIVE-STATUS-BACKGROUND-NOTIFICATION-FIX.md`.
