# HanniBomb 1.2.3 — Liquid Glass Four-Page UI

## Primary navigation
1. Beranda — global AI profile and device overview.
2. Game — game library, AI/game profiles, automation, CPU/GPU tuning, extra performance tweaks, frame pacing/FPS, thermal controls, RAM/ZRAM/DRAM, idle memory cleanup, and I/O scheduler.
3. Jaringan — Wi-Fi latency, network boost, data saver, DNS and network privacy.
4. Sistem — power/charging, general system controls, storage maintenance, diagnostics, display and app settings. Performance tuning has been moved to Game.

The seven former top-level content areas are consolidated into four navigation destinations. Existing sub-pages remain reachable from their feature cards. The Game page composes all performance-specific controls, including CPU/GPU, frame pacing, thermal, memory tuning and I/O scheduler. The System page contains general device maintenance, power, storage, diagnostics, display and application preferences; no performance tuning controls remain there.

## Visual system
The UI uses a layered gradient backdrop with blurred color fields, translucent glass panels, backdrop blur/saturation, thin luminous borders, and a four-item floating glass navigation dock. Tab transitions slide in the direction of navigation and honor reduced-motion preferences.

Navigation icon tiles use four distinct iOS Settings-inspired gradient treatments. No external icon or font runtime is required for the navigation glyphs; they remain inline SVG.

## Source synchronization
`app/src/main/assets/index.html` and `module/webroot/index.html` are byte-identical so the in-app WebView and module WebUI present the same four-page interface.


## Splash / opening screen
The opening manager splash follows the same liquid-glass palette as the four-page UI: multicolor blurred aurora fields (violet, orange, pink, cyan), a translucent frosted-glass mascot/wordmark card, fine reflective edges, a glass Enter control, and restrained floating/entrance motion. The previous glitch/crack letter animation is disabled for a calmer consistent presentation. On compact screens, the card and mascot scale down to keep the Enter control inside the safe area.
