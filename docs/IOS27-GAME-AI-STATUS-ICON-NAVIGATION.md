# HanniBomb 1.2.3 — Game AI, notification icon, and navigation revision

- AI Global applies the Performa profile synchronously as soon as the foreground game is confirmed by the game watcher. The existing delayed worker remains for secondary game tweaks and foreground stability checks.
- The user-provided `ic_stat_hb.png` is copied byte-for-byte into the Android notification drawable, app assets, and KernelSU WebUI assets. No recoloring, resizing, or redrawing is performed.
- Feature navigation is grouped by purpose: Game, Network, Performance, Power, System, and Settings/Display.
- F2FS garbage collection is shown under System / Storage, rather than the Power utility subpage.
- Icon tiles are styled as rounded iOS Settings-style glyph containers on the existing Black & Gold theme. This is a visual interpretation, not an assertion of affiliation with Apple or a literal copy of a proprietary OS design.
- Device runtime behavior still requires validation on the target PHP110 ROM; local tests do not substitute for an on-device game launch test.
