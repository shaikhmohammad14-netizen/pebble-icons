# Pebble Icons v2.0.0

**Pebble Icons** is a native Kotlin + Jetpack Compose Android icon creator, standalone APK icon-pack builder, wallpaper studio, and 3rd-party icon pack manager — guided by the 3D animated companion **MUSE**.

## Direct APK Download (Android Phone)
- **Download v2.0.0 APK:** https://raw.githubusercontent.com/shaikhmohammad14-netizen/pebble-icons/apk-release/Pebble-Icons-v2.0.0.apk
- **GitHub Releases:** https://github.com/shaikhmohammad14-netizen/pebble-icons/releases/tag/v2.0.0
- **Version:** `2.0.0` (`versionCode 2`, package `com.pebble.icons`)
- **Size:** `20.1 MB` (`21,027,208` bytes)
- **SHA-256:** `90473e2ade427629ddddf89d6a7c62530df5cdf88f4401e9dc5df463b4aa0f05`

## What's New in v2.0.0

- **Create / Edit Navigation Fixed:** Unique `editorSessionId` + `BackHandler` + `clearEditor()` so you can create and edit multiple icons consecutively, press Android Back cleanly, and use **Save & Create Another** or **Create Blank Custom Icon** without ever getting stuck.
- **Real Standalone Icon Pack APK Export:** On-device pure-Kotlin builder (`BinaryXmlWriter`, `ResourcesArscWriter`, compiled `classes.dex`, and `ApkV2Signer` RSA-2048 Scheme v2) produces genuine, `aapt2` & `apksigner` verified installable APKs saved via MediaStore + SAF with progress bar, real filename/size, **Save to Files**, **Share**, and **Install** actions.
- **Unapply Icons & Restore Originals:** Confirmation dialogs, honest launcher guidance, and live Applied / Unapplied status pill.
- **3D MUSE Mascot:** 6 cohesive studio 3D WebP renders (`idle`, `wave`, `think`, `happy`, `celebrate`, `error`) with breathing, floating, natural blinking, touch eye-tracking parallax, and Dark Mode edge blending.
- **Preferred Launcher Redesign:** Removed the confusing System Home Screen option; shows current default launcher, compatible installed launchers, supported directory, and troubleshooting.
- **Settings Categories & Direct Icons Access:** Top-level **Icons** management card, **Home Screen**, **Lock Screen** (with live clock style previews), **Wallpaper Studio** (6 original HD wallpapers, custom import, collections, favorites, recents, pinch-to-crop, Home/Lock/Both apply), accessibility/MUSE toggles, storage readout, backup/restore, reset customization, and on-demand GitHub Releases update check.
- **Complete Icon Management:** Search, categories, favorites, rename, duplicate, delete, bulk select, and selected/full APK export.
- **Dark Mode & Frosted Glass Redesign:** High-contrast OLED-friendly dark tokens, glass rim borders, readable dialogs/buttons/inputs/disabled states.
- **Safe Upgrade:** Non-destructive Room `MIGRATION_1_2` preserves all existing v1 user icons, layers, and packs.

## Install on vivo V70 Elite (OriginOS 7)
1. Tap the direct APK download link above.
2. Open `Pebble-Icons-v2.0.0.apk` from Notifications or Files.
3. Allow **Install unknown apps** if prompted, then tap **Install**. (Updates cleanly over v1.0.0.)
4. Use **Apply → Create Signed APK** to export & install standalone packs for Lawnchair, Nova, Niagara, Smart Launcher, or Action Launcher — or tap **Pin** to place custom icons directly on OriginOS home screen.

## Build & Verify from Source
```bash
./gradlew assembleDebug --no-daemon
./gradlew testDebugUnitTest --no-daemon
```
