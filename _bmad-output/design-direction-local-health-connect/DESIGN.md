---
name: Local Health Connect (Material 3 Expressive — Google Health Focus Grid + Track Spine)
description: Material 3 Expressive visual system combining Android wallpaper dynamic colors, expressive motion physics, a swipeable Google Health-style 4x6 Focus top grid, an open-canvas Today's Track timeline spine, and locked Epic 2 UX variants for Today 3.3, Explore, Sleep/Recovery, Adaptive Workouts, Visual Body/Clinical, Interactive You Hub, Glance Widgets, and Quiet Citations.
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
    note: 'Android Headline Small · ExtraBold (Today / Explore / You)'
  track-title:
    note: 'Android Body Medium · Bold (13sp, crisp 2-line max)'
  body:
    note: 'Android Body Small · Regular/Medium (11.5sp muted metadata)'
rounded:
  sm: 12px
  md: 18px
  lg: 26px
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
  focus-grid:
    rows: 6
    cols: 2
    locked-height: '417dp'
    large-tile: '3x2 (204dp tall, 26dp radius)'
    small-tile: '1x2 (62dp tall, 18dp radius)'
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

This app presents 100% local, read-only Google Health Connect data with calm, visual-first **Material 3 Expressive** clarity (`Jetpack Compose` + `MaterialExpressiveTheme` + `MotionScheme.expressive()` + `Jetpack Glance`):

1. **Navigation (Locked — PRD Precedence):** Bottom 3-tab pill nav strictly uses **`Today` / `Explore` / `You`** (never `Today / Vitals / Workouts`). Sync runs via **pull-to-refresh** (no `Sync` pill button on `Today`).
2. **Google Health M3E Fixed 4×6 Focus Grid (`HorizontalPager`):** Locked `417dp` page height across every page (zero jumping on swipe), supporting unlimited **`metric box large` (`3×2`, `204dp`, `26dp` radius)** and **`metric box small` (`1×2`, `62dp`, `18dp` radius)** with drag-and-drop editing and automatic Page 3+ overflow.
3. **Today's Track (Concept `#1` — M3E Upgraded Spine):** Live kicker header (`TODAY'S TRACK` + `X logged · Y upcoming`) above a rounded `26dp` tonal card with vertical solid/dashed timeline nodes (`purple` sleep, `teal` workouts, `blue` summary/now, dashed hollow ring at `~56%` opacity for planned HC sessions and local routine targets). Tapping expands inline provenance and raw detail.
4. **Epic 2 Evidence-Based Visual Language (`INV-3`, `INV-4`):** Zero black-box vendor scores (`Sleep Score`, `Readiness Score`, `Fitness Age`, `ACWR risk`, hard-coded `10k` minimum, `GMI`). Every screen surfaces visual baselines, mini-charts, and quiet `ⓘ` institutional citation pills opening the full formula/caveat/DOI sheet.

## Locked Epic 2 Screen Choices (Author Sign-Off `2026-12-26`)

| Surface | Locked Variant | Refinement Contract |
| --- | --- | --- |
| **1. Today (`E03` Story `3.3`)** | **V1 — Date-Ribbon Focus Grid** | Locked. 7-day equal-width pill strip at top; tiles with no record today fall back to latest cached reading with subtle muted/amber date chip; all 42 record types selectable. |
| **2. Explore Hub (`E07`)** | **V1 — Editorial Lens Stack** | **Upgrade:** More vibrant category tonal fills and richer inline data (7d sparklines, sleep-stage ribbon, SWC range dot, strength pips, BP/SpO2 chips) inside each lens card. |
| **3. Sleep, Recovery & Cardio (`E07`)** | **V4 — Stacked Hypnogram & Vitals Waterfall** | Locked. Overnight hypnogram, HR curve, and HRV samples aligned on one shared time axis; site-locked skin temp, resp rate, SRI, VO2max, Tanaka HRmax below. |
| **4. Workouts & Routes (`E08`)** | **V1 — Offline Route Hero + `%HRR` Zone Bars** | **Upgrade:** **Adaptive per workout type & available data** — show offline SVG route only when GPS exists, power/cadence only when recorded, sets/volume for strength, calm HR/duration for yoga/mobility. Never show empty dead boxes. |
| **5. Body & Clinical Vitals (`E09`)** | **B1 — Vibrant Gauge Grid (Locked `2026-12-26`)** | Replaces text-heavy V1. Hero BP 4-segment pill bar + marker, radial SpO2 arc, Temp pill gauge, Weight area sparkline, BMI/BF dual bars, Lean/Bone/Water strip, CGM vertical stacked bar; details tucked behind `ⓘ` Citation Sheet. |
| **6. You Hub (`E10`)** | **V2 — My Device & Data Dashboard** | **Upgrade:** Keep V2 theme/layout (zero-network shield, permission coverage ring, wearable chips, color swatches, rule-unlock counter, JSON/CSV buttons) and make every control fully interactive. |
| **7. Glance Widgets (`E04`–`E06`)** | **V1 — M3E Focus Tiles Widgets** | Locked. `2×2`, `4×2`, and `4×3` widgets mirror the Focus grid progress-fill tiles and `Today's Track` mini-spine using `GlanceTheme` + off-screen bitmaps. |
| **8. Citations & States (`E07` Shared)** | **V1 — Quiet Footnote Pill + Full Sheet** | Locked. Subtle `ⓘ [Institution Year]` pill keeps primary screens clean; tapping opens the bottom sheet with non-diagnostic summary, rule window, formula, caveats, and DOI links. |

See [EXPERIENCE.md](EXPERIENCE.md) for adaptive workout rules, visual-first Body/Clinical component specs, and interactive You Hub states. See [health-pp-epic2-v2-refinements.html](health-pp-epic2-v2-refinements.html) for the updated interactive mockups for Pages 2, 4, 5, and 6.

## Colors

- **Category Accent Ramps (M3E Default) + Dynamic Wallpaper First:** Compose (`dynamicLightColorScheme` / `dynamicDarkColorScheme`) and Glance (`GlanceTheme`) derive tonal palettes from the user's wallpaper on Android 12+.
- **Category Semantics (Default M3E Palette):** Activity/Steps (`teal`), Intensity/MVPA/Load (`amber`), Sleep/Recovery (`purple`), Heart/HRV/Clinical (`blue`).
- **4 Static Fallback Seeds + AMOLED:** Ships **Sage**, **Ocean**, **Terracotta**, and **Lilac** static seed fallbacks, with **Light**, **Dark**, and pure black **AMOLED (`#000000`)** modes.
- **Clinical Reference Colors (Non-Diagnostic):** Used strictly on educational reference bands (`status-recovery-high`, `status-recovery-mid`, `status-alert`) paired with quiet `ⓘ` citations.

## Typography

- **Platform Native Material 3 Scale:** Inherits Android M3 type roles and respects system `sp` scaling.
- **Tabular Numerals (`tnum`):** Applied to all orbital percentages, hero vitals numbers, charts, and timeline timestamps.
- **Minimal-Text Rule:** Short labels + hero numbers first; explanations, formulas, and citations belong inside the expandable `ⓘ` bottom sheet (never paragraphs on cards).

## Elevation & Depth

- **Open-Canvas Surface:** `{colors.surface-base}` / `{colors.surface-amoled-dark}` hosts the Focus grid, Explore lenses, and dashboard; rounded `18dp`–`26dp` tonal fills carry hierarchy without heavy borders.

## Shapes

- **Expressive Rounded Forms:** `18dp` small tiles, `26dp` large cards/bottom sheets, `StrokeCap.Round` arcs, `9999dp` full pills for date ribbon, tabs, badges, and bottom nav.

## Do's and Don'ts

| Do | Don't |
| --- | --- |
| Keep cards visual-first (hero value + chart/arc/bar + tiny `ⓘ` pill) | Fill cards with explanatory paragraphs or raw Kotlin `*Record` class names |
| Adapt Workout detail strictly to the sensors/data recorded for that session | Show empty GPS maps on indoor runs/strength or empty power charts on walks |
| Use thin `%` rings / bars only for daily additive goals (Steps, MVPA) | Put fake goal percentages or 0–100 vendor scores on HRV, RHR, Sleep, or Recovery |
| Frame clinical bands as educational references with quiet `ⓘ` sheet | Use diagnostic labels ("You have hypertension", "high injury risk", "GMI/A1C") |
| Use `Today / Explore / You` + pull-to-refresh | Re-introduce `Vitals / Workouts` tab labels or a `Sync` pill button |
