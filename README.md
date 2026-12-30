# Pebble Icons

**Pebble Icons** is a native Kotlin + Jetpack Compose Android icon creator and 3rd-party icon pack studio built around floating pill surfaces, rounded geometric typography, and the plush mascot **Pebb**.

Fully offline, ad-free, no accounts, no tracking.

## Features

- **Home Dashboard:** Pebb mascot tip card, one-tap **Auto-Theme All** with live progress & cancel, real-time stats (Customized, Packs, Unthemed, Last Apply), quick actions, and recent edits strip.
- **3rd-Party Icon Packs:**
  - Automatically scans installed ADW, Nova, GO, Apex, Solo, and Action Pick Icon packs.
  - Parses `appfilter.xml` (`res/xml`, `assets`, or `res/raw`) including `<item>` and `<calendar>` entries.
  - Imports local `.zip` icon packs via Storage Access Framework.
  - Priority/fallback ordering saved in DataStore + Room.
  - Exact component, package, and fuzzy label matching with percentage readout.
  - Per-pack icon browser grid and shareable **Unmatched Apps Report / Request List**.
- **Icon Editor (No shape/mask selector):**
  - **Source:** Original app icon, matched/picked pack icon, imported gallery PNG, built-in glyph library, or emoji/text.
  - **Backdrop:** Solid, Gradient (Linear/Radial/Sweep), Mesh blobs, Glass, Transparent, Material You wallpaper palette (Android 12+), eyedropper, and saved swatches.
  - **Glyph:** Tint, scale, offset X/Y, rotation, horizontal/vertical flip, opacity.
  - **Layers:** Reorder, visibility, lock, per-layer opacity, and blend modes.
  - **Effects:** Drop shadow, inner glow, glass blur, noise/grain, outline ring, duotone desaturate, and 3D bevel highlight.
  - Real WCAG contrast checker, `48–512 px` live preview slider, adaptive preview (BG / FG / Monochrome), **Compare**, **Home Mock**, **Undo/Redo**, **Style Presets**, **Copy/Paste Style**, and **Batch Apply**.
  - Renders 512 px PNGs with Android Canvas and saves recipes in Room for re-editing.
- **Apply & Export:**
  - **Pin to Home Screen** (`ShortcutManagerCompat.requestPinShortcut`) — works directly on OriginOS and any launcher.
  - **Launcher Apply Intents** (Lawnchair, Nova `APPLY_ICON_THEME`, Niagara, Smart Launcher, etc.) with graceful App Info fallback.
  - **Export Icon Pack `.zip`** into `Downloads/PebbleIcons` with `res/drawable-nodpi/*.png`, `appfilter.xml`, `drawable.xml`, and `icon_pack.xml`.
  - **Share / Import `.pebble`** JSON recipe files and local **Backup / Restore**.
- **Mascot "Pebb" & Motion:**
  - Pure Compose animations (`Animatable`, `graphicsLayer`, `infiniteTransition`): Boot drop/squash/wave splash (skippable, max ~2.5s), Exit goodbye animation, Idle bob, Cheer, Sad/shake, Think, and Sleep after 30s inactivity.
  - Respects system reduced-motion setting; can be disabled in Settings.
- **Settings:** System/Light/Dark theme, 4 accent tints, mascot toggle, boot animation toggle, animation speed, haptics, preferred launcher, clear cache, and about/licenses.

## Install on vivo V70 Elite (OriginOS 7)

1. Copy `Pebble-debug.apk` to the phone (USB, Drive, or `adb install -r Pebble-debug.apk`).
2. Open it from Files, allow "Install unknown apps" for that file manager when asked, and approve any security-check prompt.
3. First launch: allow notifications if asked. Apps list works through the declared query permission with no runtime dialog.
4. To test icon-pack apply on this phone, also install Lawnchair or Nova Launcher and use the Apply screen. Pinned shortcuts work on the default launcher.

## Build from source

Requires JDK 17+ (targeting JVM 17) and Android SDK 35 (`build-tools 35.0.0`).

```bash
./gradlew assembleDebug --no-daemon
./gradlew testDebugUnitTest --no-daemon
./gradlew lintDebug --no-daemon
```

APK output: `app/build/outputs/apk/debug/app-debug.apk` (also copied to `release/Pebble-debug.apk`).

## Known limitations (v1)

- **On-device APK building** (compiling a standalone installable icon-pack APK on the phone) is out of scope for v1. Use **Export `.zip`** for Icon Pack API assets or **Pin to Home Screen** for instant custom icons.
- Android does not allow one app to silently overwrite icons inside another launcher without user action.
- No icon shape/mask selector by design; icons keep their natural silhouette.
