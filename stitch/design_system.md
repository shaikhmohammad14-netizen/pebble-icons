---
name: "Pebble Icons — Floating Pill Studio"
description: "A tactile, playful Android icon studio design system built around floating pill surfaces, ambient accent gradients, rounded geometric typography, and the plush mascot Pebb."
---

## Overview

Pebble Icons is an all-in-one Android icon creator and 3rd-party icon pack studio. The interface feels tactile, buoyant, and approachable—every control surface floats as a soft pill above an ambient accent-tinted canvas, guided by **Pebb**, an expressive plush mascot. Designed for launcher customizers, theme creators, and everyday Android users, the system balances playful warmth with crisp studio precision.

## Colors

The palette pairs a vibrant cobalt **Primary** (`#004AC6` / `#2563EB`) with a warm amber **Secondary** (`#855300` / `#FEA619`) and a playful magenta-pink **Tertiary** (`#A60063` / `#C8297D`), echoing the studio-lit plush palette of Pebb and its companion characters. Light mode uses a crisp, airy lavender-white ground (`#FAF8FF`) so floating white pills (`#FFFFFF`) and soft containers (`#F3F3FE`, `#EDEDF9`) lift cleanly with ambient glow.

- **Primary:** Core actions, active pill states, and primary studio controls.
- **Secondary:** Warm highlights, pack badges, and creative energy accents.
- **Tertiary:** Layer/effect highlights, Pebb's playful accents, and special badges.
- **Success:** Confirmation states such as "Applied to Launcher" and matched icon counts.

```yaml
colors:
  success: "#15803D"
  on-success: "#FFFFFF"
  light:
    primary: "#004AC6"
    on-primary: "#FFFFFF"
    primary-container: "#2563EB"
    on-primary-container: "#EEEFFF"
    secondary: "#855300"
    on-secondary: "#FFFFFF"
    secondary-container: "#FEA619"
    on-secondary-container: "#3B2200"
    tertiary: "#A60063"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#C8297D"
    on-tertiary-container: "#FFECF0"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FAF8FF"
    on-background: "#191B23"
    surface: "#FAF8FF"
    surface-dim: "#D9D9E5"
    surface-bright: "#FAF8FF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F3F3FE"
    surface-container: "#EDEDF9"
    surface-container-high: "#E7E7F3"
    surface-container-highest: "#E1E2ED"
    on-surface: "#191B23"
    surface-variant: "#DFE1F4"
    on-surface-variant: "#434655"
    outline: "#737686"
    outline-variant: "#C3C6D7"
    inverse-surface: "#2E3039"
    inverse-on-surface: "#F0F0FB"
    inverse-primary: "#B4C5FF"
  dark:
    primary: "#B4C5FF"
    on-primary: "#002A78"
    primary-container: "#2563EB"
    on-primary-container: "#EEEFFF"
    secondary: "#FFB95F"
    on-secondary: "#472A00"
    secondary-container: "#EE9800"
    on-secondary-container: "#3B2200"
    tertiary: "#FFB0CD"
    on-tertiary: "#640039"
    tertiary-container: "#C8297D"
    on-tertiary-container: "#FFECF0"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#11131B"
    on-background: "#E1E2ED"
    surface: "#11131B"
    surface-dim: "#11131B"
    surface-bright: "#373942"
    surface-container-lowest: "#0C0E16"
    surface-container-low: "#191B23"
    surface-container: "#1D1F27"
    surface-container-high: "#282A32"
    surface-container-highest: "#32343D"
    on-surface: "#E1E2ED"
    surface-variant: "#434655"
    on-surface-variant: "#C3C6D7"
    outline: "#8D90A0"
    outline-variant: "#434655"
    inverse-surface: "#E1E2ED"
    inverse-on-surface: "#2E3039"
    inverse-primary: "#0053DB"
```

## Typography

**Plus Jakarta Sans** leads headlines and pill titles with geometric clarity, paired with **Rubik** for friendly, rounded body copy and **Red Hat Mono** for icon package names, component IDs, and hex/pixel readouts.

```yaml
typography:
  display-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 40px
    fontWeight: 800
    lineHeight: 48px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 30px
    fontWeight: 800
    lineHeight: 36px
    letterSpacing: -0.4px
  headline-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 34px
    fontWeight: 700
    lineHeight: 40px
    letterSpacing: -0.3px
  headline-lg-mobile:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 30px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 20px
    fontWeight: 700
    lineHeight: 26px
    letterSpacing: -0.15px
  title-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 16px
    fontWeight: 700
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Rubik"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Rubik"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.3px
  mono-sm:
    fontFamily: "Red Hat Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile-first (`390px` Android viewport) with generous `24px` horizontal safe margins so floating pills breathe above the ambient background. Spacing follows a strict `4px` / `8px` rhythm, keeping internal pill padding distinct from outer section gaps. Sticky floating top and bottom pills use explicit `z-index` layering with matching top/bottom scroll clearance.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 28px
  page-margin: 24px
```

## Elevation & Depth

Everything floats. Primary navigation, top bars, action chips, and sheets sit above the canvas with soft ambient shadows (`0 10px 30px -8px rgba(0, 74, 198, 0.14)`), subtle translucent backdrop blur (`backdrop-blur-md`), and clean tonal surface separation (`surface-container-lowest` `#FFFFFF` over `background` `#FAF8FF`). Avoid heavy 1px borders—let tonal contrast and soft shadow carry the hierarchy.

## Shapes

**Floating pills everywhere.** Navigation bars, buttons, sliders, chips, and search bars use full pill capsules (`9999px`). Multi-row cards and editor panels use soft-pill radii (`24px` and `28px`) so corners feel sculpted and friendly, while nested swatches and icon tiles step down to `16px` or `12px`.

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 16px
  lg: 24px
  xl: 28px
  full: 9999px
```

## Motion & Micro-interaction

Spring-inspired physics (`200ms–350ms`) give pills a buoyant, responsive feel without ever blocking fast icon workflows. Active bottom-nav tabs scale gently and illuminate a small glow dot; Pebb responds to taps and successful applies with a quick bounce. Respect `prefers-reduced-motion` by falling back to instant opacity fades.

```yaml
motion:
  state-change:
    duration: 180ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0.8, 0.2, 1)
  pill-spring:
    duration: 280ms
    delay: 0ms
    timingFunction: cubic-bezier(0.34, 1.56, 0.64, 1)
  sheet-enter:
    duration: 320ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

- **Tone:** Friendly, encouraging, and direct—like a creative studio partner. Pebb offers short, helpful one-line tips without clutter.
- **Capitalisation:** Sentence case for headings, pill labels, and body copy; concise 1–2 word labels on bottom nav (`Home`, `Packs`, `Create`, `Apply`, `Settings`).
- **Action labels:** Verb-led and outcome-focused (`Import Pack`, `Auto-Theme All`, `Apply to Lawnchair`, `Export .apk`).
- **Numbers:** Tabular numerals for icon counts, pack sizes, and pixel dimensions (`142 icons`, `512 px`, `24 matched`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Searchbar** → `@components/searchbar.html` — `searchbar-standard`, `searchbar-with-suggestions`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
