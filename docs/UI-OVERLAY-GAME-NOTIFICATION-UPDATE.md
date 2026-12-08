# HanniBomb 1.2.3 — UI, game notifications, and overlay update

## What changed

- Replaced the default home banner artwork with a black/gold gaming composition and a small HanniBomb chibi mascot on the right.
- Stabilized the Spoof sub-page: adaptive compact title bar, constrained cards and empty state, safe-area spacing for the fixed bottom navigation, and a plain AMOLED backdrop instead of moving purple/pink color blobs.
- Added BitChord-inspired motion timing and easing: fast 100 ms, normal 150 ms, slow 200 ms, reveal 400 ms, plus horizontal page transitions and reduced-motion support.
- Added a root-daemon game-edge broadcast. A confirmed game entry posts a `Game dimulai` notification and shows a draggable floating HanniBomb chip with **AI Auto · Performa**. The chip remains above the active game; after game exit, `Game selesai` is notified and the chip fades away.
- Added Android's `SYSTEM_ALERT_WINDOW` permission and a permission launcher inside **Sistem → Tampilan di atas aplikasi**. The overlay appears only after the user explicitly grants this special access.

## Event flow

`module/system/bin/hannibomb` → explicit `com.hannibomb.ACTION_GAME_EVENT` broadcast → `GameEventReceiver` → Android notification + `StatusService` → `WindowManager.TYPE_APPLICATION_OVERLAY`.

The receiver accepts only `enter` / `exit` and package-name-shaped identifiers. The notification channel is separate from the persistent service-status channel.

## Build

The source ZIP does not include signing credentials or a prebuilt APK. Keep the user's existing root-level `keystore.properties` and release JKS private, then run this from the source root in Termux:

```sh
bash tools/build-termux-all.sh
```

`tools/build-termux-all.sh` is the single supported Termux entry point. It checks Java 17, Gradle 8.x, Android SDK Platform 35 and the private signing configuration, runs the regression suite, builds the signed Release APK, verifies the package/signature, and creates the All-in-One KernelSU/Magisk ZIP. The module WebUI assets are synchronized under `module/webroot/`.

## Verification scope

The shell regression suite and WebView JavaScript syntax checks are run on the source. A real Android build and device-side checks are still required to validate notification channel behavior, overlay permission handling, and WindowManager behavior on the target ROM.
