---
name: "HISAB Mobile — Modern Islamic Scientific"
description: "Editorial Islamic astronomy design system pairing deep Burgundy (#790D16) and warm Ivory (#F5EFE1) with Sand Gold (#E5D3AF) and Sky Blue (#AEC4D4) for scientific precision and serene clarity."
---

## Overview

HISAB Mobile embodies a **Modern Islamic Scientific** aesthetic—merging the precision of an astronomical observatory with the warmth and editorial clarity of classical Islamic *ilmu falak* manuscripts. The interface is calm, authoritative, and accessible to both everyday worshippers checking Hijri dates or prayer times and falak practitioners comparing multi-method hilal visibility criteria.

We use a **Minimalist Editorial** layout philosophy: generous Ivory breathing room, crisp hairline borders, restrained tonal layering, and high-contrast typographic hierarchy without decorative clutter.

## Colors

The palette is anchored by **Ivory** (`#F5EFE1`, ~55% surface area) for warm, paper-like readability, **Burgundy** (`#790D16`, ~20%) for brand authority, navigation, and primary actions, **Sand Gold** (`#E5D3AF`, ~15%) for astronomical highlights and Islamic event accents, **Sky Blue** (`#AEC4D4`, ~7%) for celestial data and predictions, and **Dark Brown** (`#4D2A00`, ~3%) for editorial headings and fine details.

- **Brand & Accent:** `burgundy`, `sand`, `ivory`, `sky`, and `brown` remain available across modes for brand moments and celestial illustrations.
- **Semantic Status:** `success`, `warning`, `error`, and `info` are reserved strictly for calculation status, validation, and system feedback—never used decoratively.
- **Mode Surfaces:** Light mode is the primary experience, pairing warm Ivory surfaces with deep ink-charcoal text for >10:1 contrast. Dark mode uses deep warm obsidian neutrals (`#15130B`) rather than pure black to prevent halation.

```yaml
colors:
  burgundy: "#790D16"
  sand: "#E5D3AF"
  ivory: "#F5EFE1"
  sky: "#AEC4D4"
  brown: "#4D2A00"
  success: "#287A54"
  on-success: "#FFFFFF"
  warning: "#B7791F"
  on-warning: "#1F1F1F"
  info: "#426D8B"
  on-info: "#FFFFFF"
  light:
    primary: "#790D16"
    on-primary: "#FFFFFF"
    primary-container: "#540008"
    on-primary-container: "#FFDAD7"
    secondary: "#6A5D40"
    on-secondary: "#FFFFFF"
    secondary-container: "#E5D3AF"
    on-secondary-container: "#4D2A00"
    tertiary: "#132834"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#AEC4D4"
    on-tertiary-container: "#071E2A"
    error: "#B93838"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#F5EFE1"
    on-background: "#1D1C13"
    surface: "#F5EFE1"
    surface-dim: "#DFDACC"
    surface-bright: "#FFF9EB"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F9F3E5"
    surface-container: "#EFE9DA"
    surface-container-high: "#E8E2D4"
    surface-container-highest: "#DFD9CA"
    on-surface: "#1D1C13"
    surface-variant: "#E5D3AF"
    on-surface-variant: "#4D2A00"
    outline: "#8B716F"
    outline-variant: "#D6C5A1"
    inverse-surface: "#333027"
    inverse-on-surface: "#F5EFE1"
    inverse-primary: "#FFB3AF"
  dark:
    primary: "#FFB3AF"
    on-primary: "#68000D"
    primary-container: "#790D16"
    on-primary-container: "#FFDAD7"
    secondary: "#E5D3AF"
    on-secondary: "#3A2F16"
    secondary-container: "#51452A"
    on-secondary-container: "#F3E1BC"
    tertiary: "#AEC4D4"
    on-tertiary: "#1E333F"
    tertiary-container: "#293E4B"
    on-tertiary-container: "#CFE6F6"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#15130B"
    on-background: "#E8E2D4"
    surface: "#15130B"
    surface-dim: "#15130B"
    surface-bright: "#3C3930"
    surface-container-lowest: "#100E07"
    surface-container-low: "#1D1C13"
    surface-container: "#222017"
    surface-container-high: "#2C2A21"
    surface-container-highest: "#37352B"
    on-surface: "#E8E2D4"
    surface-variant: "#51452A"
    on-surface-variant: "#E5D3AF"
    outline: "#A68A88"
    outline-variant: "#584140"
    inverse-surface: "#E8E2D4"
    inverse-on-surface: "#333027"
    inverse-primary: "#790D16"
```

## Typography

HISAB Mobile specifies `LiberationSans-Regular.ttf` for clean, neutral legibility across Indonesian prose and dense astronomical tables. Because `Liberation Sans` is not hosted on Google Fonts, we use **Arimo** (its metrically identical Google Fonts counterpart) across display, headline, body, and label roles, paired with **JetBrains Mono** for tabular coordinates, azimuths, and timestamps.

Hierarchy is established primarily through scale, color (`on-surface`, `brown`, `burgundy`), and spacing—keeping weight disciplined (`400` and `700`). All numerical metrics, coordinates, and countdowns use `tabular-nums`.

```yaml
typography:
  display-lg:
    fontFamily: "Arimo"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 44px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Arimo"
    fontSize: 32px
    fontWeight: 700
    lineHeight: 40px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Arimo"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 36px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Arimo"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 32px
    letterSpacing: 0px
  headline-sm:
    fontFamily: "Arimo"
    fontSize: 20px
    fontWeight: 700
    lineHeight: 28px
    letterSpacing: 0px
  title-lg:
    fontFamily: "Arimo"
    fontSize: 18px
    fontWeight: 700
    lineHeight: 24px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Arimo"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Arimo"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Arimo"
    fontSize: 14px
    fontWeight: 700
    lineHeight: 20px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Arimo"
    fontSize: 12px
    fontWeight: 700
    lineHeight: 16px
    letterSpacing: 0.25px
  caption:
    fontFamily: "Arimo"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 18px
    letterSpacing: 0px
  micro:
    fontFamily: "Arimo"
    fontSize: 10px
    fontWeight: 400
    lineHeight: 14px
    letterSpacing: 0.2px
  mono-md:
    fontFamily: "JetBrains Mono"
    fontSize: 13px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile screens target a `393 × 852 px` reference frame using a **Fluid Grid** with `20px` horizontal page padding, `16px` card padding, and a strict `4px` base spacing grid (`4px`, `8px`, `12px`, `16px`, `20px`, `24px`, `32px`, `40px`, `48px`, `64px`). Bottom navigation occupies `72px` plus safe-area inset, headers are `56px`, and primary interactive controls (buttons and inputs) maintain a minimum `48px–52px` touch target height.

Desktop admin views (`1440 × 900 px`) use a persistent `240px` left sidebar and a fluid main canvas with `24px` gutters.

```yaml
spacing:
  space-1: 4px
  space-2: 8px
  space-3: 12px
  space-4: 16px
  space-5: 20px
  space-6: 24px
  space-8: 32px
  space-10: 40px
  space-12: 48px
  space-16: 64px
```

## Elevation & Depth

HISAB Mobile prioritizes **tonal layering and hairline borders** over heavy drop shadows:
- **Level 0 (Canvas):** `#F5EFE1` (`light-surface`).
- **Level 1 (Subtle Border):** `#FFFFFF` or `#F9F3E5` cards with `1px` `outline-variant` (`#D6C5A1`) borders.
- **Level 2 (Soft Card):** Elevated hero or active cards using subtle tonal contrast (`surface-container-lowest` on `surface`) and minimal shadow.
- **Level 3 & 4 (Floating / Modal):** Bottom sheets and dialogs use crisp `1px` borders and a warm scrim (`rgba(29, 28, 19, 0.45)`), avoiding `backdrop-blur` glassmorphism to preserve scientific legibility.

## Shapes

Corners are structured and approachable, stepping down proportionally when nested:
- Micro badges and chips: `4px` (`xs`) to `8px` (`sm`).
- Buttons, inputs, and data metric cards: `12px` (`md`).
- Standard content cards: `16px` (`lg`).
- Modals, hero celestial cards, and bottom sheets: `20px–24px` (`xl`–`2xl`).
- Pills, avatars, and floating action buttons: `9999px` (`full`).

```yaml
rounded:
  xs: 4px
  sm: 8px
  md: 12px
  lg: 16px
  xl: 20px
  2xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Motion reinforces astronomical understanding and responsive feedback without decorative looping. All transitions respect `prefers-reduced-motion` and animate only `transform`, `opacity`, and `color`.

```yaml
motion:
  button-press:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  tab-transition:
    duration: 200ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  card-transition:
    duration: 250ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  sheet-enter:
    duration: 300ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  chart-entrance:
    duration: 500ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

- **Language:** Bahasa Indonesia is the primary interface language, with standard astronomical terms (*Ijtimak*, *Elongasi*, *Azimut*, *Umur Bulan*, *Ghurub*) preserved accurately.
- **Tone:** Scientific, serene, and respectful—never sensationalized or casual.
- **Scientific Transparency:** Every astronomical value must display its unit (`°`, `%`, `jam`, `m`, `WIB`). Illustrative sample data must never be presented as verified real-time calculation output without context, and each hisab method (Neo-MABIMS, Wujudul Hilal, Yallop, Odeh, Danjon) must be evaluated independently with its own criteria.
- **Action Labels:** Use clear verb phrases (*Hitung Posisi Hilal*, *Simpan Lokasi*, *Bandingkan Metode*) rather than generic *OK* or *Submit*.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Badge** → `@components/badge.html` — `badge-numeric`, `badge-dot`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
