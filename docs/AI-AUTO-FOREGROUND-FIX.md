# HanniBomb 1.2.3 — AI Auto foreground fix

## Current automatic policy

- A registered game in the foreground always selects **Performa**, even at or below 15% battery.
- Outside a game, battery at or below 15% selects **Eco**.
- Outside a game, normal battery or recovery to at least 17% selects **Balance**.
- At 16%, the battery rule keeps the previous low-battery state to prevent profile oscillation.
- AI Auto Global is permanent. Manual global and per-game CPU/GPU profile selectors are removed. Per-game refresh-rate overrides are retained.

## Foreground detection

The module checks Android's dedicated `dumpsys activity top-resumed` record first. It then falls back to the resumed Activity records from `dumpsys activity activities`, `cmd activity get-top-activity`, `dumpsys activity top`, the focused window/display, and finally the game's top-app process/cgroup evidence. The bundled game catalogue is merged into the saved list at watcher startup and every `game_sync`, rather than only when the list is empty.

Free Fire MAX's package is `com.dts.freefiremax`; it is included in the bundled catalogue. When the monitor confirms that package as foreground, the game-entry path calls `gp_enter` immediately. The AI watchdog reasserts Performa while the game remains foreground.

## Diagnostics on the device

After installing the updated module and rebooting, open Free Fire MAX and run:

```sh
su -c '/data/adb/modules/hannibomb/system/bin/hannibomb gdiag'
su -c 'tail -n 30 /data/adb/hannibomb/game.log'
su -c 'cat /data/adb/hannibomb/api/current_profile 2>/dev/null'
```

For Free Fire MAX, `gdiag` should report `foreground_activity=com.dts.freefiremax`, `game_di_layar=com.dts.freefiremax`, `ai_marker=perf`, and `emode=perf`. It should also show `GP_MODE=ai` and `pemantau_hidup=1`. If `foreground_activity` reports a different package, compare the `activity_probe` and `window_probe` lines with the actual foreground Activity reported by the ROM. If the package is detected but `emode` is not `perf`, the profile-application path needs a device-specific investigation.

## Validation boundary

The included shell tests use mocked Android command output. They cover top-resumed/resumed formats, window fallbacks, game catalogue refresh, game-entry priority, low-battery policy, and the absence of manual profile selectors. They do not emulate the target ROM's real `dumpsys` output or write to the device's CPU/GPU nodes. Verify the diagnostics on the actual target ROM after flashing; this source archive itself is not a flashable module ZIP or a compiled APK.

## Banner restoration

The home banner is layered in both the Android app and module WebUI: `banner.png` is the replaceable background and `hanni-banner-mascot.png` is the separate permanent foreground. The same fixed mascot asset is reused by splash and gate screens to avoid duplicate image files.
