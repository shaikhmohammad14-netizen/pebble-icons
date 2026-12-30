# Pebble Icons — PRD

*Icon creator app with 3rd-party icon pack support · Android · v1.0 draft*

## 1. Vision

Pebble is an all-in-one icon studio: import any 3rd-party icon pack, restyle it, build brand-new icons, and apply them to the home screen. The entire UI is made of **floating pills** and is guided by one animated mascot, **Pebb**. It is an original design, not a reskin of any existing icon pack app.

## 2. Goals

- Create, edit and apply custom icons in under 60 seconds per app.
- Import and mix icon packs from third parties (ADW/Nova/Apex/Lawnicons-style, Icon Pack API, zip/XML).
- Ad-free, offline-first, fast on Android 8 to 17+.
- No shape option: icons keep their own artwork and silhouette; creativity comes from color, glyph, layers and effects.

## 3. Target users

Launcher customizers, theme creators, designers who want matching icon sets, casual users wanting a fresh look.

## 4. Design language

- **Floating pills everywhere:** top bar pill, bottom nav pill, cards as soft pills, sliders, chips, dialogs and sheets float above content with blur, shadow and 24–32 dp margins.
- **Modern icon set** for nav bar, home bar and dashboard: 24 dp, rounded line glyphs with a filled active state and a small glow dot.
- Light, dark and system themes; ambient gradient background that follows the active accent.
- Motion: spring physics, 200–350 ms, reduced-motion respected.

## 5. Mascot — Pebb

One animated mascot (Lottie/Rive), reused across the app:

- **Boot-up (opening):** Pebb hops in, stretches, blinks, waves; a progress pill fills while packs and launchers are scanned. Under 2.5 s, skippable on warm start.
- **Closing:** Pebb waves goodbye, shrinks into the home pill and fades; app state is saved first.
- **Idle/contextual:** blinks on dashboard, cheers on a successful apply, tilts its head on empty states, shows a sad face on errors, sleeps after inactivity.
- Tappable for tips; can be hidden in Settings (static logo instead).

## 6. Information architecture (floating bottom pill)

1. **Home** – dashboard
2. **Packs** – library and importer
3. **Create** – icon editor (center, raised pill button)
4. **Apply** – launcher apply and export
5. **Settings**

## 7. Features

### 7.1 Dashboard

- Stat pills: customized icons, installed packs, apps still unthemed, last apply.
- Quick actions: Import pack, New icon, Auto-theme all, Apply.
- Recent edits strip and Pebb tips.

### 7.2 3rd-party icon pack support

- Detect installed icon packs (appfilter.xml via Icon Pack API) and import .zip packs.
- Browse, search and preview any pack; per-app icon picker across all packs.
- Mix and match: choose a different pack per app; set pack priority and fallback order.
- Auto-match by package name and component, fuzzy match by app label, report unmatched apps.
- Request missing icon (generates a shareable request list).
- Pack metadata: author, version, icon count, license note.

### 7.3 Icon editor (core creativity)

- Source: pack icon, app’s original icon, imported SVG/PNG, built-in glyph library, or text/emoji.
- Background: solid, gradient (linear/radial/angular), mesh, image, transparent.
- Glyph: tint, scale, offset, rotation, flip, stroke weight.
- Layers: add, reorder, lock, blend modes, opacity.
- Effects: shadow, inner glow, glass blur, noise/grain, outline, 3D bevel, duotone.
- Adaptive icon layers: foreground/background/monochrome (themed icon) preview.
- Color tools: eyedropper, palette from wallpaper (Material You), saved swatches, contrast checker.
- Batch editing: apply a style to many icons, copy and paste style, style presets.
- Undo/redo history, compare original vs edited, live preview on a mock home screen.
- Icon size preview from 48 px to 512 px.

### 7.4 Apply and export

- Apply through launchers (Nova, Lawnchair, Niagara, Smart Launcher, others via Icon Pack API, and system shortcuts as fallback).
- Export the custom set as an Icon Pack API compatible .apk/.zip with appfilter.xml, drawable.xml and icon\_pack.xml.
- Import and export Pebble style files (.pebble) for sharing.
- Backup/restore to local storage or Drive.

### 7.5 Settings

Theme, accent, mascot on/off, animation speed, default launcher, icon cache, language, about and licenses.

## 8. Non-functional requirements

- Cold start under 1.5 s (excluding mascot boot), editor preview at 60 fps (120 Hz where supported).
- Fully offline; no ads, no tracking; permissions limited to package queries and storage via SAF.
- Accessibility: TalkBack labels, 48 dp touch targets, contrast AA, reduced-motion mode.

## 9. Tech stack

Kotlin, Jetpack Compose, Material 3 with custom pill components, Room, DataStore, Coroutines/Flow, Coil, Rive/Lottie, Android Canvas/RenderEffect/AGSL for effects, WorkManager for batch jobs, GitHub Actions for APK builds.

## 10. Success metrics

- 70% of users apply at least 10 custom icons in the first session.
- Median time to restyle an icon under 30 s.
- Crash-free sessions above 99.5%.

## 11. Milestones

1. M1 – Pill design system, mascot boot/close, navigation.
2. M2 – Pack scanner, importer, matching engine.
3. M3 – Icon editor and effects.
4. M4 – Apply/export, launcher integrations.
5. M5 – Polish, accessibility, beta.

## 12. Out of scope (v1)

Icon shape/mask selection, cloud accounts, a built-in pack store, iOS version.
