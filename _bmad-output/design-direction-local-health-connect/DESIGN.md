---
name: Local Health Connect (Material You Expressive — Calm Top Carousel + Track Spine)
description: Monochrome Material 3 Expressive visual system combining Android wallpaper dynamic colors, a swipeable 3-slot HorizontalPager carousel using 3 calm text-first display rules, and an open-canvas Today's Track timeline spine with grayed-out planned items.
colors:
  surface-base: '#F4F7F0'
  surface-container: '#E6EEDB'
  surface-container-high: '#CBE7A2'
  primary: '#35691E'
  primary-soft: '#678D52'
  on-primary: '#FFFFFF'
  primary-container: '#CBE7A2'
  on-primary-container: '#102006'
  track-bg: '#DCE5CF'
  ink-primary: '#171D14'
  ink-secondary: '#636D5D'
  border-subtle: '#CFD6C7'
  surface-base-dark: '#10140E'
  surface-amoled-dark: '#000000'
  surface-container-dark: '#1B2117'
  surface-container-high-dark: '#283222'
  primary-dark: '#A7D379'
  primary-soft-dark: '#7EA855'
  on-primary-dark: '#163800'
  primary-container-dark: '#27500B'
  on-primary-container-dark: '#CBE7A2'
  track-bg-dark: '#283222'
  ink-primary-dark: '#E6E9E0'
  ink-secondary-dark: '#949E8E'
  border-subtle-dark: '#323A2E'
  status-recovery-high: '#2E7D32'
  status-recovery-mid: '#D97706'
  status-alert: '#BA1A1A'
typography:
  metric-hero-number:
    note: 'Android Title Large / Headline Small · Tabular numerals (tnum) · ExtraBold in primary hue'
  orbital-percent:
    note: 'Android Label Medium · Tabular numerals (tnum) · ExtraBold inside 56dp ring'
  metric-primary-line:
    note: 'Android Title Small / Body Medium · Tabular numerals (tnum) · Bold below visual'
  headline:
    note: 'Android Headline Small · ExtraBold (Today)'
  track-title:
    note: 'Android Body Medium · Bold (13sp, crisp 2-line max)'
  body:
    note: 'Android Body Small · Regular/Medium (11.5sp muted metadata)'
rounded:
  sm: 12px
  md: 20px
  lg: 24px
  xl: 34px
  full: 9999px
spacing:
  '1': 4px
  '2': 8px
  '3': 12px
  '4': 18px
  '5': 22px
  '6': 32px
components:
  top-metric-carousel:
    track-color: '{colors.track-bg}'
    arc-primary: '{colors.primary}'
    value-accent: '{colors.primary}'
    dot-active: '{colors.primary}'
    dot-inactive: '{colors.border-subtle}'
  today-track-spine:
    line-recorded: '{colors.primary-soft}'
    line-planned-dashed: '{colors.border-subtle}'
    dot-recorded: '{colors.primary}'
    dot-planned-border: '{colors.ink-secondary}'
    node-border: '{colors.surface-base}'
    divider: '{colors.border-subtle}'
  glance-widget-container:
    background: '{colors.surface-base}'
    secondary-background: '{colors.surface-container}'
    accent: '{colors.primary}'
    radius: '{rounded.lg}'
---

## Brand & Style

This app presents local Google Health Connect data with calm, text-first **Material You Expressive** clarity (`Jetpack Compose` + `Material 3` + `Jetpack Glance`):

1. **Paged 3-Slot Top Metrics Carousel (`HorizontalPager`):** Displays 3 breathable columns per page with pill-shaped dot indicators underneath and **no banner or readiness pill beneath the carousel**. Every metric follows **3 calm display rules** (maximum 2 numbers + 1 label per slot):
   - **Thin Goal % Ring:** Only for additive daily goals (`Steps`, `Active Burn`, `Distance`, `Intensity`, `Floors`, `Elevation`, optional `Water`) — `%` centered inside a `56dp` (`5dp` stroke) ring, count and label underneath.
   - **Value + Score / Pair:** For sessions and splits (`Sleep`: `7h 38m` + `82 score`, `Total Burn`: `2,140` + `kcal total`, `Last Workout`, `Planned Workout`) — bold value on top, secondary score/unit and label below.
   - **Pure Number:** For physiological vitals and body metrics (`HRV`: `68 ms`, `Resting HR`: `52 bpm`, `Heart Rate`: `48–146 bpm`, `Blood O2`: `98%`, `Blood Pressure`: `116/74 mmHg`, `VO2 Max`, `Weight`, etc.) — clean oversized value in primary hue, unit and label underneath.
2. **Today's Track (Open Canvas Timeline Spine):** Flows chronologically below the top divider with generous `18dp` row spacing and crisp 2-line entries (`time · title` + short detail line). Upcoming planned workouts (`PlannedExerciseSessionRecord`) and local routine targets (e.g., `Sleep Target` from app settings) render grayed out at ~`50%` opacity on a dashed spine with hollow dashed nodes.

## Colors

- **Strict Single-Hue Monochrome Ramp:** All rings, numbers, active dots, and Today's Track lines stay strictly inside one wallpaper-derived tonal family (`{colors.primary}`, `{colors.primary-soft}`, `{colors.primary-container}`, `{colors.track-bg}`). Never introduce contrasting off-theme cyan/teal accents alongside green/terracotta/lilac seeds.
- **Dynamic Wallpaper First (Android 12+):** Both the Compose UI (`dynamicLightColorScheme` / `dynamicDarkColorScheme`) and Glance widgets (`GlanceTheme`) derive tonal palettes from the user's wallpaper (supported on Pixel, Samsung One UI 4+ Color Palette, and stock Android).
- **Sage Meadow Fallback + Optional AMOLED:** Ships Sage, Ocean, Terracotta, and Lilac static seed fallbacks, with Light, Dark, and pure black AMOLED (`{colors.surface-amoled-dark}` `#000000`) modes.

## Typography

- **Platform Native Material 3 Scale:** Inherits Android M3 type roles and respects system `sp` scaling.
- **Tabular Numerals (`tnum`):** Applied to all orbital percentages, hero vitals numbers, and timeline timestamps.
- **Calm 2-Line Cap:** No multi-stat subtitles, nested chips, or developer record names inside mobile tiles or timeline rows.

## Layout & Spacing

- **Breathable Vertical Rhythm:** `22dp` horizontal/top padding (`20dp` side margins on compact screens), `22dp` section gaps across Header (`Today` + `Edit (N)`), 3-Slot Carousel + Dots + hairline divider, Today's Track, and 3-Tab Bottom Pill Nav (`Today`, `Vitals`, `Workouts`).
- **3-Up Configurable Pagination:** Users tap `Edit (N)` (or cards in the full Health Connect catalog) to pin/unpin metrics; pages always group 3-up so nothing squeezes or overflows horizontally.

## Elevation & Depth

- **Open-Canvas Surface:** `{colors.surface-base}` / `{colors.surface-amoled-dark}` hosts both the top metric slots and Today's Track without heavy card borders; only the `Edit` pill, active nav pill (`{colors.primary-container}`), and Glance widget shells (`{rounded.lg}`) carry tonal fills.

## Shapes

- **Clean Rings & Pills:** `StrokeCap.Round` thin `5dp` progress arcs, `{rounded.full}` for page dots, `Edit` chip, and bottom tab pill; `{rounded.lg}` (`24px`) for Glance widgets (`SizeMode.Responsive`).

## Components

- **Top Metric Carousel (`components.top-metric-carousel`):** 3 equal columns aligned to a consistent `58dp` visual zone + 2-line caption, with animated pill-dot indicators (`18dp` active vs `6dp` inactive).
- **Today's Track Spine (`components.today-track-spine`):** Vertical `2dp` `{colors.primary-soft}` spine + `12dp` filled nodes for recorded events; transitions cleanly to a dashed `{colors.border-subtle}` spine + hollow dashed nodes at `~50%` opacity for planned Health Connect (`PlannedExerciseSessionRecord`) and local schedule events.
- **Glance Widget Suite (`components.glance-widget-container`):** Mirrors the locked top slots and Today's Track (`Top 3 Metrics 4x2`, `Vitals Strip 4x2`, `Today's Track 4x3`) using `GlanceTheme` + off-screen Canvas/Vico rendering.

## Do's and Don'ts

| Do | Don't |
|---|---|
| Show at most 2 values + label per metric slot | Pack mini-bars, baseline dot tracks, or multi-stat subtitles into top slots |
| Use thin `%` rings only for daily additive goals | Put fake goal percentages on HRV, RHR, BP, or Sleep |
| Keep every chart, dot, and line in one monochrome theme hue | Mix contrasting light-blue/teal accents into non-blue themes |
| Render planned sessions grayed out on a dashed spine | Invent planned sleep data as if it came from Health Connect |
