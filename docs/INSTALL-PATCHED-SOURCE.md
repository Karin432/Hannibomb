# Applying the HanniBomb 1.2.3 UI + Game Overlay source update in Termux

The source ZIP intentionally excludes `keystore.properties`, the JKS keystore, passwords, and release credentials. Keep your existing local signing files private. When extracting into the existing project folder, do not delete the local keystore configuration.

1. Download `HanniBomb-1.2.3-BitChord-Overlay-UI-Fix-Source.zip` to Android `Download`.
2. Extract the source into your existing project folder (merging files keeps untracked local signing files):

```sh
termux-setup-storage
mkdir -p "$HOME/Hannibomb-1.2.3-AI-Priority-Clean-Full-Source"
unzip -oq "$HOME/storage/downloads/HanniBomb-1.2.3-BitChord-Overlay-UI-Fix-Source.zip" -d "$HOME"
cd "$HOME/Hannibomb-1.2.3-AI-Priority-Clean-Full-Source"
test -s keystore.properties || { echo 'keystore.properties belum ada'; exit 1; }
```

3. Build the signed Release APK and one-ZIP module/app package:

```sh
gradle --no-daemon --max-workers=2 :app:clean :app:assembleRelease
bash tools/build-termux-all.sh
```

The first command builds the APK. The second script rebuilds Release, verifies `com.hannibomb`, embeds the APK in the KernelSU/Magisk module, and copies the All-in-One ZIP into Download. Requirements: Java 17, Gradle compatible with the project's Android Gradle Plugin, Android SDK Platform 35, and a valid local `keystore.properties`.

4. Flash the All-in-One ZIP in KernelSU/Magisk and reboot. Open HanniBomb, go to **Sistem → Tampilan di atas aplikasi**, and explicitly grant Android's **Display over other apps** special access. Without this permission the Android entry/exit notifications still work (when notification permission is enabled), but the floating game chip stays hidden.

5. Launch a registered game. A `Game dimulai` notification should appear, and the draggable HanniBomb chip should remain above the game while the session is active. On exit, `Game selesai` appears and the chip fades away. These final behaviors must be verified on the target ROM; source regression tests do not replace device testing.

The product version remains 1.2.3. Keep your JKS and `keystore.properties` private.
