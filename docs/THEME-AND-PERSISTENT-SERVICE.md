# Theme modes and persistent service

## Theme modes
The manager offers three persistent choices: System (follows Android's light/dark appearance and updates when the system setting changes), Dark, and Light. The selected choice is stored in WebView local storage under `ux_theme`. Gold accent remains consistent in all three modes.

## Background behavior
The companion `StatusService` is a foreground service with a persistent low-priority notification, `START_STICKY`, `stopWithTask=false`, and an `onTaskRemoved` restart request. `BootReceiver` attempts to start it after boot. The KernelSU/Magisk module daemon is independent of the app Activity and continues its AI game watcher after the app UI is swiped away.

Android/OEM restrictions still apply: force-stop, battery optimization, vendor auto-start restrictions, and user-disabled notifications can stop or limit app-owned background work. No app can guarantee survival after Force stop. Enable Auto-start and Unrestricted battery usage for HanniBomb in system settings where available.

## Build
Run `bash tools/build-termux-all.sh` from the project root. It runs tests, builds a signed Release APK, verifies package/signature, bundles the APK into the KSU/Magisk ZIP, and copies both artifacts into Download.
