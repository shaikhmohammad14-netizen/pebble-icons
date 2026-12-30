# PROMPT: Build "Pebble Icons" as a real native Kotlin Android app and give me an installable APK

You are a senior Android engineer working autonomously in this workspace. Build the app described below, make the build pass, and hand me a **debug APK that installs directly on my phone**. Do not stop at a plan, a partial app, or a "next steps" list. Keep going until `./gradlew assembleDebug` succeeds and the APK is copied to `/release/Pebble-debug.apk`.

## 0. Target device
- vivo V70 Elite, OriginOS 7 (Android 16 base). Personal use, sideloaded APK, no Play Store.
- `minSdk 26`, `compileSdk 35`, `targetSdk 35`. Portrait. Light, dark and system themes.
- Ad-free, no analytics, no accounts. Fully offline.

## 1. Inputs (already in this workspace under `/stitch`)
Read all of them before writing code:
- `stitch/design_system.md`: colors (light and dark), typography, spacing, radii, motion. **This is the source of truth for design tokens.**
- `stitch/PRD.md`: product scope and features.
- `stitch/screens/*.html`: Stitch reference for 4 screens (Home dashboard, Packs library, Icon editor, Apply and export). Recreate their layout, spacing, labels and hierarchy in Jetpack Compose. Do NOT use a WebView and do not embed the HTML.
- `stitch/mascot/pebb_wave.png`, `pebb_packs.png`, `pebb_apply.png`: the mascot "Pebb" (plush character with headphones). `reference_characters.png` shows the wider character family, for mood only.

Where the HTML references a Material Symbols glyph by name (e.g. `palette`, `inventory_2`, `rocket_launch`, `upload_file`), use the matching icon from `androidx.compose.material:material-icons-extended`.

## 2. Non-negotiable rules for a build that succeeds the first time
1. **Pin these versions exactly** (do not float or "upgrade"):
   - Gradle wrapper `8.9`, Android Gradle Plugin `8.7.3`, Kotlin `2.0.21` with `org.jetbrains.kotlin.plugin.compose` (the Compose compiler plugin), KSP `2.0.21-1.0.28`
   - Compose BOM `2024.10.01`, Activity-Compose `1.9.3`, Navigation-Compose `2.8.4`, Lifecycle `2.8.7`, Room `2.6.1`, DataStore `1.1.1`, Coil `2.7.0`, Coroutines `1.9.0`
   - JDK 17 (`jvmTarget = "17"`)
2. Use version catalog `gradle/libs.versions.toml`. Single module `:app`. Package `com.pebble.icons`.
3. **No Rive, no Lottie, no exotic SDKs.** Mascot animation is done in pure Compose (see section 5). Fewer dependencies means fewer build failures.
4. Check the environment first: JDK 17, Android SDK (platform 35, build-tools 35.0.0), `ANDROID_HOME`/`local.properties`. If something is missing, install or configure it yourself. If you truly cannot, stop and tell me the exact command I must run.
5. **Build after every milestone** (`./gradlew assembleDebug --no-daemon --stacktrace`). Read errors, fix them, rebuild. Never leave the project in a non-compiling state.
6. No placeholder or fake data in shipped logic. The demo numbers in the HTML ("142 icons", "Lawnchair 14") are layout samples only; real values come from the device.
7. Debug signing is fine and gives a directly installable APK. Do not require a keystore.
8. Do not ask me questions mid-build. If a detail is unclear, make the best decision, then list the assumptions at the end.

## 3. Design (from `design_system.md`)
- Whole UI is **floating pills**: top bar, bottom nav, buttons, chips, search, sliders = fully rounded (`RoundedCornerShape(50)`). Cards and panels use 24 to 28 dp radius. Page margin 24 dp. 4/8 dp spacing rhythm.
- Colors: implement the exact light and dark tokens as a custom `PebbleColors` set mapped into a Material3 `ColorScheme`. Background `#FAF8FF` (light) / `#11131B` (dark). Primary `#004AC6` / `#B4C5FF`.
- Ambient background: soft radial accent gradients behind content.
- Floating surfaces: soft shadow `0 10 30 -8` in primary at about 14% alpha, translucent surface, no heavy borders. (Use `Modifier.shadow` with an ambient/spot color, plus a semi-transparent surface. Real blur is optional; on Android 12+ you may use `Modifier.blur`/`RenderEffect` only on the background layer, never on text.)
- Fonts: bundle **Plus Jakarta Sans**, **Rubik**, **Red Hat Mono** as static `.ttf` files in `res/font` (download from Google Fonts at build time into the repo; if download is impossible use `FontFamily.SansSerif` and note it). Package names and hex values use the mono face.
- Bottom nav pill: Home, Packs, **Create (raised center pill)**, Apply, Settings. Active tab scales slightly and shows a glow dot. Modern rounded line icons.
- Respect system "reduce animations": fall back to simple fades.
- Edge-to-edge with correct status/nav bar insets. Haptic feedback on key taps.

## 4. Screens and REAL behavior
### Home (dashboard)
Pebb tip pill, **Auto-Theme All**, four stat pills, quick actions (New Icon, Import Pack, Apply Set), recent edits strip. All stats are computed from Room and PackageManager (customized icons, active packs, apps not yet themed, last apply time and launcher).

### Packs (library)
- **Detect installed icon packs** via `PackageManager.queryIntentActivities` for the actions `org.adw.launcher.THEMES`, `com.novalauncher.THEME`, `com.gau.go.launcherex.theme`, `com.fede.launcher.THEME_ICONPACK`, `home.solo.launcher.free.THEMES`, `org.adw.launcher.icons.ACTION_PICK_ICON`. Declare `<queries>` for these and `QUERY_ALL_PACKAGES` (sideloaded personal app).
- **Parse `appfilter.xml`** from each pack (`res/xml/appfilter` via `Resources.getXml`, or `assets/appfilter.xml`). Handle `<item component="ComponentInfo{pkg/activity}" drawable="name"/>` and `<calendar>`. Load drawables from the pack's own `Resources`.
- **Import `.zip` packs** via the Storage Access Framework: unzip into app storage, parse `appfilter.xml` and PNG/WebP/vector drawables.
- Match installed apps by component, then package, then fuzzy label match. Show match percent per pack, pack list with search, filter chips (All, Installed, Imported .zip, Unmatched), **priority/fallback order** (drag to reorder, saved in DataStore), and the **Unmatched Apps Report** with a shareable **Request List** (plain text via share sheet).
- Per-pack detail screen: grid of icons, search, tap an icon to use it for an app.

### Create (icon editor), the creative core
Select an app (real installed apps with real original icons) and edit with tabs **Source, Backdrop, Glyph, Layers, Effects**:
- **Source:** pack icon (from any imported pack), app's original icon, imported PNG/SVG-as-image from gallery, built-in glyph library (Material icons), emoji/text.
- **Backdrop:** Solid, Gradient (linear/radial/sweep, 2 to 4 stops), Mesh (blended radial blobs), Glass, Wallpaper Palette (Material You via `dynamicColorScheme` on Android 12+), eyedropper from preview, saved swatches.
- **Glyph:** tint, scale, offset X/Y, rotation, flip, opacity.
- **Layers:** add/remove/reorder/lock layers, per-layer opacity and blend mode (`BlendMode`).
- **Effects:** drop shadow, inner glow (64% sample), glass blur (18 dp sample), noise/grain, outline, duotone, 3D bevel highlight.
- Contrast checker readout (e.g. "Contrast AA 7.2:1" computed for real), preview at 48 to 512 px, adaptive icon preview (foreground/background/monochrome), **Compare** (original vs edited), **Home Mock** preview, undo/redo stack, **Copy Style / Batch Apply** to many apps, style presets.
- **No icon shape/mask selector.** Icons keep their own silhouette. Do not add shape options anywhere.
- Render each icon with a Compose Canvas into a `Bitmap` (512 px) and persist to app files. Store the edit recipe in Room (`IconStyle`, `LayerEntity`, `PackEntity`, `AppliedState`), so it can be re-edited later.
- **Auto-Theme All:** for every installed app, pick the best icon by pack priority and match; optionally apply a chosen style preset to unmatched apps. Run as a coroutine with a progress pill and cancel.

### Apply and export (be honest and real)
Android does not let one app silently replace icons in another launcher. Implement all of these and explain the limits in the UI:
1. **Pin to home screen:** `ShortcutManager.requestPinShortcut` with the rendered bitmap, one tap per app or a batch queue. Works on any launcher including OriginOS, and is the real way for me to test on my phone.
2. **Launcher icon-pack apply:** detect installed Lawnchair, Nova, Niagara, Smart Launcher, etc. and open their icon-pack settings with the correct intent. Nova: action `com.teslacoilsw.launcher.APPLY_ICON_THEME` with extras `com.teslacoilsw.launcher.extra.ICON_THEME_TYPE="grid"` and `com.teslacoilsw.launcher.extra.ICON_THEME_PACKAGE=<pack package>` (this is for applying a pack that is already installed). If the intent fails, open the launcher's app info and show Pebb's help card. List detected launchers with the Apply button state as in the reference screen.
3. **Export:** create a ZIP in `Downloads` via MediaStore containing `res/drawable-nodpi/*.png`, `appfilter.xml`, `drawable.xml`, `icon_pack.xml` (Icon Pack API compatible) and share it. A "Share .pebble" style file is the JSON of all recipes. Import `.pebble` works too.
4. Backup/restore of all edits to a file the user picks.
(Building an installable icon-pack APK on-device is out of scope for v1. Say so in the README.)

### Settings
Theme (system/light/dark), accent tint, mascot on/off, boot animation on/off, animation speed, default launcher, clear icon cache, haptics, about and licenses.

## 5. Mascot "Pebb" and animation (pure Compose)
Use `pebb_wave.png` (and the other two for variety). The PNGs have a flat light background, so **clip to a soft circle/pill and place on a matching tinted surface**, or process them at build time into transparent PNGs if you can do it reliably (a simple edge flood-fill is acceptable). Do not stretch.
Create `PebbMascot(state: PebbState)` with states and animations built from `Animatable`, `graphicsLayer` and `infiniteTransition`:
- **Boot (app open):** splash with Pebb dropping in from above with squash-and-stretch (spring), a small bounce, a wave (rotating overlay of hand area via slight rotation of the whole image with pivot at the lower left), a progress pill filling while the app really loads (open Room, load packs, scan apps). Max 2.5 s, skippable with a tap, instant on warm resume. Use the Android 12 `SplashScreen` API for the system splash, then hand off to the Compose boot.
- **Close (app exit):** when user taps the power pill in the top bar or presses back on Home, save state, play Pebb waving goodbye, shrinking toward the bottom pill and fading, then `finishAndRemoveTask()`.
- **Idle:** gentle bob and breathing on Home; **cheer** (jump and tilt) on successful apply or save; **sad/shake** on errors; **think** (head tilt) on empty states; **sleep** (slow bob and dim) after 30 s of inactivity.
- Tapping Pebb shows a one-line tip pill (rotate through useful tips).
- Mascot can be turned off in Settings and replaced with a static logo.

## 6. App icon and name
App name **Pebble Icons**. Create a launcher adaptive icon in XML (vector foreground: stylized pill + sparkle on a cobalt-to-magenta gradient background; also provide the monochrome layer for themed icons). Do not use the plush photo as the launcher icon.

## 7. Project structure
`ui/theme`, `ui/components` (PillButton, PillChip, PillSearchBar, PillNavBar, FloatingTopBar, StatPill, Slider pill, PebbMascot), `ui/home`, `ui/packs`, `ui/editor`, `ui/apply`, `ui/settings`, `data` (Room, DataStore, repositories), `iconpack` (scanner, appfilter parser, zip importer, matcher), `render` (icon renderer), `export`. MVVM with `ViewModel` + `StateFlow`. Hilt is NOT required; use simple manual DI to avoid build risk.

## 8. Build, CI and delivery (do all)
1. Add `./gradlew` wrapper files and `gradle.properties` (`org.gradle.jvmargs=-Xmx3g`, `android.useAndroidX=true`).
2. Run `./gradlew assembleDebug --no-daemon`. Fix until green.
3. Copy the result to `/release/Pebble-debug.apk` and print its path, size and SHA-256.
4. Add `.github/workflows/android.yml`: JDK 17, `android-actions/setup-android`, `./gradlew assembleDebug`, upload `app/build/outputs/apk/debug/*.apk` as an artifact named `Pebble-debug-apk`. Fallback if the local SDK is unavailable.
5. Run `./gradlew lintDebug` and `./gradlew testDebugUnitTest`. Add unit tests for the `appfilter.xml` parser and the matcher.
6. Write `README.md`: how to build, how to install (below), feature list, known limitations.

### Install steps to put in README (for my vivo V70 Elite)
1. Copy `Pebble-debug.apk` to the phone (USB, Drive, or `adb install -r Pebble-debug.apk`).
2. Open it from Files, allow "Install unknown apps" for that file manager when asked, and approve any security-check prompt.
3. First launch: allow notifications if asked. Apps list works through the declared query permission with no runtime dialog.
4. To test icon-pack apply on this phone, also install Lawnchair or Nova Launcher and use the Apply screen. Pinned shortcuts work on the default launcher.

## 9. Definition of done
- [ ] App installs and opens on Android 8 to 16 with the boot animation and Pebb.
- [ ] Real installed apps and real icon packs are listed; matching works.
- [ ] Editor changes render live and save; Undo/Redo works; recents on Home update.
- [ ] Pin shortcuts with custom icons work; ZIP export opens in Files.
- [ ] Close animation plays and the app exits cleanly.
- [ ] Light/dark both match the design tokens. No shape selector exists.
- [ ] `/release/Pebble-debug.apk` exists, built from a clean `assembleDebug`.
- [ ] Final message lists: APK path, assumptions, anything not implemented.

Work in this order and build after each: (1) project + theme + nav shell + boot/close mascot, (2) Room + app scanner, (3) pack scanner + parser + matcher + Packs UI, (4) editor + renderer, (5) Apply/export, (6) Settings, polish, tests, CI, README, APK.

Begin now.
