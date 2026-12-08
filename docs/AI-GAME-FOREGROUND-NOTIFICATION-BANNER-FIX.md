# HanniBomb 1.2.3 — AI foreground, network placement, notification and banner fix

- AI Global is the single game-profile controller. The monitor is kept alive while `GP_MODE=ai`, regardless of a stale legacy `F_gameprofile` flag.
- Foreground package parsing first checks the dedicated `dumpsys activity top-resumed` record, then accepts ActivityManager formats with or without the `u0` token and falls back through `cmd activity get-top-activity`, `dumpsys activity top`, then focused window.
- AI applies Performa on first foreground detection, checks the effective mode on every game-monitor pass, and re-applies Performa if the same game marker exists but the mode was overwritten.
- Polling is 1 second while the background battery policy is sampled every 10 passes. The AI watchdog reasserts Performa on every pass while the registered game remains foreground. Game-exit hysteresis remains unchanged.
- WiFi Low Latency, Boost Jaringan, and Data Saver have `group=net`, so their controls render on Jaringan rather than Sistem.
- MainActivity imports the Android API-level constant, requests Android 13+ POST_NOTIFICATIONS permission, and starts StatusService from the foreground after permission is granted. BootReceiver restarts the notification service after reboot only when notification permission is granted. The service uses the exact user-supplied white notification icon resource.
- The home banner uses a replaceable `banner.png` background plus a separate permanent `hanni-banner-mascot.png` foreground in both app assets and module WebUI. The same mascot file is reused on splash and gate screens.
- Splash styling is black iOS liquid glass with gold highlights, consistent with the manager palette.
- `gdiag` also prints abbreviated ActivityManager and focused-window probes so device-specific foreground parsing can be diagnosed from the phone.

Host regression tests validate the Activity parser with mocked Android output. Build on Termux with `bash tools/build-termux-all.sh` after confirming `keystore.properties` is present locally. Runtime behavior still needs device validation on the target ROM.
