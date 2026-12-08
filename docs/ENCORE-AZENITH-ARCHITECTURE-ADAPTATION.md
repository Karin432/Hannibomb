# HanniBomb 1.2.3 — Encore / AZenith-inspired Auto Profile Architecture

## Design basis

HanniBomb uses clean-room architectural patterns inspired by public documentation for Encore Tweaks and AZenith; it does not copy their source code or branding.

- Encore documents automatic Performance, Balanced, and Powersave profiles selected from foreground apps, screen state, and battery-saver context. Its FAQ explicitly says it has no manual profile picker; its add-on guide documents a file interface for current profile and game-session state.
- AZenith's public changelog documents an event-driven service refactor, foreground-game process detection improvements, and fixes for profiles failing to rotate. Its changelog also records removal of a manual force-performance toggle in earlier releases.
- HanniBomb adopts those user-facing principles in its own shell service and state API. It does not claim to reproduce Encore's native daemon or AZenith's Rust/event-driven implementation.

References:

- https://encore.rem01gaming.dev/guide/getting-started
- https://encore.rem01gaming.dev/guide/faq
- https://encore.rem01gaming.dev/guide/addon
- https://github.com/Liliya2727/AZenith/blob/main/changelog.md

## HanniBomb behavior

1. One global AI controller is always enabled; there is no manual global or per-game CPU/GPU profile picker.
2. A foreground registered game applies Performa immediately and keeps it active for the session, including at low battery.
3. Idle with battery ≤15% applies Eco; battery recovery to ≥17% returns to Balance.
4. Per-game refresh-rate overrides and non-profile game options remain independently configurable.
5. The profile engine is separate from the app/WebUI. The backend publishes atomic state records for the UI and diagnostic tools.

## Runtime flow

```text
Android foreground Activity / installed game catalogue
                       |
                       v
           Global HanniBomb game watcher
            (fallback parser, 1 s sample)
                       |
             +---------+---------+
             |                   |
          Game active          Idle state
             |                   |
             v                   v
        Performance       Battery <=15%?
             |              /       \
             |            Yes        No
             |             |          |
             |             v          v
             |            Eco       Balance
             |             \          /
             +--------------+--------+
                            |
                            v
              Profile engine + API publisher
                            |
              current_profile / gameinfo /
              app_status / events.log
                            |
                            v
                     App / WebUI
```

## Game detection hardening

- ActivityManager `topResumedActivity` / `mResumedActivity` parsing.
- `cmd activity get-top-activity` fallback.
- `dumpsys activity top` fallback.
- Focused display/window fallbacks for ROM-specific formats.
- Installed packages from the bundled supported-game catalogue are merged even when the user's existing game list is non-empty.
- The game-session state file remains the explicit handoff between the watcher and profile engine.

## Safety model

- The capability inventory remains read-only.
- No new device-specific CPU/GPU node writes were introduced by the API adaptation; existing profile engine paths remain the only writers.
- Stock vendor thermal protection is preserved.
- No unconditional thermal-service kill or chipset-agnostic max-frequency recipe is imported.

## Validation boundary

The included host tests mock Android shell commands and validate parser/state logic. They do not prove that every ColorOS build reports its foreground Activity identically; verify `gdiag`, `game.log`, and `api/current_profile` on the target ROM before treating the runtime fix as confirmed.
