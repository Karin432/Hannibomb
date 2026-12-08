# HanniBomb 1.2.3 — Global Auto Profile (Encore-style)

## User-facing behavior

HanniBomb now uses one permanent global automatic profile controller. Manual global profile selection, the AI on/off switch, and manual per-game CPU/GPU profile choices have been removed. Refresh-rate overrides per game remain available.

| Condition | Effective profile |
|---|---|
| Registered game is foreground | **Performa** |
| No game; battery ≤15% | **Eco** |
| No game; battery recovers to ≥17% | **Balance** |
| No game; battery is 16% | Keep the previous low-battery state (15%/17% hysteresis) |

Game foreground has priority over the low-battery rule: an active game remains on Performa even at 15%, 10%, or lower. When the game closes, the engine returns to Eco if the battery remains in the low-battery latch; otherwise it returns to Balance.

## Architecture

- A single background watcher samples the current foreground Activity and maps it to the installed game catalogue.
- The catalogue is merged into the user's game list at watcher startup and `game_sync`, so an older non-empty list does not prevent newly installed supported games from being detected.
- Foreground detection checks the dedicated `dumpsys activity top-resumed` output first, followed by ActivityManager's resumed Activity, `cmd activity get-top-activity`, Activity top output, and focused-window fallbacks for Android 12–15 / ColorOS variations.
- The profile engine applies Performa synchronously on first game entry and reasserts it while the registered game remains foreground.
- Idle state is always Balance unless the 15% Eco threshold is reached. Hysteresis releases Eco at 17%.
- Atomic state/API publication exposes profile, game package/PID, daemon state, capabilities, and bounded event history.
- Vendor thermal services remain enabled; thermal protection remains separate from AI profile decisions.

## Diagnostics

Run as root:

```sh
/data/adb/modules/hannibomb/system/bin/hannibomb gdiag
/data/adb/modules/hannibomb/system/bin/hannibomb api status
cat /data/adb/hannibomb/game.log
cat /data/adb/hannibomb/api/current_profile
```

For Free Fire MAX, check that `game_di_layar=com.dts.freefiremax`, `AI_ACTIVE=perf`, `emode=perf`, `GP_MODE=ai`, and the monitor is alive. The package must also appear in `/data/adb/hannibomb/games.txt`.

## Validation note

Shell-level regression tests are included. They validate state transitions and parsers with mocked Android command output; actual foreground detection and kernel profile application still require testing on the target ROM and device.
