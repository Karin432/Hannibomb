# Live profile, DNS, background service, and notification update

## What changed

- The root backend now reports the effective AI Auto mode from `ai_mode` while idle and from `emode` while a registered game is foreground. The previous reader fell back to the legacy `MODE` setting when no game marker was present, which could show Balance while AI Auto had selected Eco.
- A bounded `live_status` response exposes only profile, foreground-game marker, DNS state, and monitor health. The foreground UI polls this small response every 1.8 seconds and refreshes Home / Network only when those values change. It refreshes again when the app returns to the foreground.
- Game exit confirmation is reduced from eight checks to five checks (about 3.5 seconds at the current 0.7-second monitor cadence). This retains a short anti-flicker window for notification shade and transient dialogs.
- Smart Auto DNS route adaptation checks every five seconds rather than every thirty seconds. DNS display separates Android's effective Private DNS value from HanniBomb's saved Manual / Smart Auto policy, and never applies a DNS change during a read-only refresh.
- The app exposes Android's battery-optimization exemption request. ColorOS Auto-launch / background activity / Recent Apps lock remain device settings that the user must enable manually. The existing foreground service remains `START_STICKY`, `stopWithTask=false`, and boot-started.
- Game notifications use a new high-importance channel and report the profile state passed by the root daemon. The message no longer claims Performa has been enabled when the profile state is not `perf`.
- Theme selection is removed; Black & Gold dark theme is fixed.

## Limits

Android does not allow an app to guarantee survival after a user performs **Force stop** or after the OS force-stops the package. Swiping the task away from Recents is different, but ColorOS may still require Auto-launch and unrestricted background activity. Notification display also depends on Android notification permission and the user's notification-channel settings.

## Validation

The source regression suite passes 24/24 tests, shell syntax checks pass, the combined inline JavaScript passes `node --check`, and app/module WebUI assets are byte-identical. A signed Android build and runtime verification on the target phone still need to be performed using the user's local Android SDK and signing keystore.
