> Historical implementation notes only. The manual per-game profile choices mentioned below have since been removed; current HanniBomb uses permanent global AI Auto. See `AI-AUTO-PROFILE.md`.

# HanniBomb 1.2.3 — Global AI + iOS Black/Gold revision

- AI Auto Profile is controlled only from Beranda → Profil Aktif.
- Removed the AI Auto selection from Profil Game and Profil Per Game.
- All game profiles inherit the global AI decision whenever AI Global is enabled.
- Manual per-game modes remain Performa / Performa Lite / Ikut global when global AI is disabled; per-game refresh-rate choices remain available.
- Backend rejects per-game AI commands and treats old saved per-game `ai` values as inherited global mode.
- App WebView and KernelSU/Magisk WebUI share a fixed iOS-inspired black + gold/yellow palette. Theme settings expose Dark iOS / AMOLED and Gold accent only.
- Version remains 1.2.3.
