# HanniBomb 1.2.3 — Gallery-style navigation and persistent banner mascot

## Visual requirements implemented

1. **Top header:** one full-width elongated capsule. The app icon and device subtitle remain grouped on the left; the power action is a circular control on the right.
2. **Banner layering:** `banner.png` supplies only the replaceable background artwork. `hanni-banner-mascot.png` is a separate foreground image and remains visible when a custom banner is selected.
3. **Banner settings preview:** shows the background and the fixed mascot as independent layers.
4. **Bottom dock:** the navigation follows the supplied Photos-gallery geometry: a round Beranda button, an elongated center pill for Game and Jaringan, and a round Sistem button.
5. **Safe-area:** the dock remains above Android's gesture/navigation area and page content retains bottom clearance.
6. **Motion:** existing spring-like navigation feedback is retained, and reduced-motion preferences disable the transitions.

## Source synchronization

The same WebUI is copied to `app/src/main/assets/index.html` and `module/webroot/index.html`. The same background and fixed mascot assets are present in both `app/src/main/assets/` and `module/webroot/`.

## Validation boundary

Structural tests and JavaScript parsing can validate the WebUI source. Final sizing and safe-area behavior should still be checked on the target Android screen because WebView density, display cutouts, and gesture insets vary by device and ROM.
