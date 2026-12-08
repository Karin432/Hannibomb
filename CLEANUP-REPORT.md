# HanniBomb 1.2.3 — Source Cleanup Report

This source package was reviewed for stale build tooling, unused image copies, obsolete documentation, and generated artifacts.

## Removed

- `app/src/main/assets/hanni-mascot.png` and `module/webroot/hanni-mascot.png`: byte-identical duplicates of the fixed `hanni-banner-mascot.png`; splash and gate now reuse the permanent mascot asset.
- `app/src/main/assets/ic_stat_hannibomb.png` and `module/webroot/ic_stat_hannibomb.png`: unused WebView/module copies. Native Android notifications continue to use `app/src/main/res/drawable-nodpi/ic_stat_hannibomb.png`.
- `docs/assets/hannibomb-banner-original.webp`: unreferenced historical artwork.
- `docs/RECOVERY-NOTES.md`: obsolete recovery snapshot whose UI/theme notes no longer match this source.
- `build-termux.sh`: old Debug-only build shortcut.
- `tools/build-all-in-one.sh`: superseded Release bundler shortcut without the current full preflight/test/verification flow.

## Consolidated

- All Termux build guidance now points to `tools/build-termux-all.sh`.
- Splash, root gate, and banner reuse one fixed `hanni-banner-mascot.png` asset.
- `SHA256SUMS.txt` was regenerated from the cleaned source tree (excluding itself).

## Intentionally retained

- Mirrored `app/src/main/assets/` and `module/webroot/` copies of the HTML, banner background, persistent mascot, and launcher icon. These are required by two separate runtime surfaces and are tested for byte identity.
- `app/src/main/res/drawable-nodpi/ic_stat_hannibomb.png` and `hanni_mascot.png`, which are native Android resources used by notifications.
- `module/apk/README.txt`, which documents the APK output location and keeps that directory visible in source control; the signed APK is inserted there only when bundling.
- Existing tests, module payload binaries, Gradle configuration, docs that describe current behavior, and `keystore.properties.example`.

## Verification

- 20 shell regression tests pass.
- Shell script syntax checks pass.
- The Python module-bundling script compiles.
- Android app and module WebUI mirrors match byte-for-byte.
- The source archive contains no local signing properties, JKS/keystore files, Gradle build output, Python bytecode cache, or prebuilt APK.

A real APK build still requires the user's Termux Java/Gradle/Android SDK and private release keystore.
