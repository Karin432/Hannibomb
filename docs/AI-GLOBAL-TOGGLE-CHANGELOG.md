> Historical implementation notes only. This toggle was later removed: current HanniBomb always keeps AI Auto Global enabled and has no manual global or per-game CPU/GPU profile picker. See `AI-AUTO-PROFILE.md` for the current behavior.

# HanniBomb 1.2.3 — AI Auto Global Toggle

## UI
- Added a persistent-state AI Auto Profile · Global switch to the Profil Aktif bottom sheet.
- The switch reads the backend `GP_MODE` value and displays the currently applied AI profile when available.
- Manual mode choices and home quick-select tiles are disabled while AI Global is enabled.
- The Profil Game card routes AI enablement through the same global switch command and blocks manual override while AI is active.
- The APK WebView page and KernelSU WebUI page are kept byte-identical.

## Backend
- Added `ai_global on|off` command.
- ON stores the previous game-profile mode, sets `GP_MODE=ai`, enables the game-profile watcher, and immediately evaluates low-battery Eco state when idle.
- OFF clears AI battery latches, restores the saved manual game-profile mode (or a daily-profile-derived fallback), and reapplies the current game/daily profile.
- Manual profile commands are rejected while AI Global is ON so manual controls cannot silently override AI.
- The one-time AI migration now saves a pre-existing manual game mode before switching to AI.

## AI policy retained
- Game foreground always wins and selects Performa, including at battery <=15%.
- No game + battery <=15% selects Eco.
- Battery recovery at >=17% releases Eco and restores the daily profile.

## Verification
- `tests/test-ai-global-toggle.sh`
- `tests/test-ai-profile-priority.sh`
- `tests/test-game-foreground-detection.sh`
- `tests/test-ayunda-color.sh`

All listed tests and static shell/JavaScript syntax checks passed in the build workspace. Device runtime verification is still required.
