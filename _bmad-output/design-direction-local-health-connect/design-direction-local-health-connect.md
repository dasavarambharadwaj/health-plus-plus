---
title: "Design Direction — Local Health Connect App & Widgets"
template: design-direction
version: 1.0.0
category: ux-strategy
status: final
created: "2026-12-19"
updated: "2026-12-19"
mode: freeform
sources:
  - ../health-connect-data-catalog.md
  - ../research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md
---

# Design Direction — Local Health Connect App & Widgets

## Table of Contents
- [Context and audience](#context-and-audience)
- [Comp and inspiration dissection](#comp-and-inspiration-dissection)
- [Taste dials and anti-patterns](#taste-dials-and-anti-patterns)
- [Visual explorations](#visual-explorations)
- [Token foundation](#token-foundation)
- [External tool bridge](#external-tool-bridge)
- [Open questions](#open-questions)

## Context and audience
- **Product:** 100% local, zero-server Android app built on Google Health Connect (`Kotlin` + `Jetpack Compose` + `Material 3` + `Jetpack Glance`), sideloaded via GitHub Releases + Obtainium.
- **Target surfaces:** Mobile app screens (`Today`, `Vitals`, `Workouts`, metric configurator, permission/battery onboarding, local export) and a comprehensive home-screen widget suite (`SizeMode.Responsive` 2x2, 4x2, 4x3).
- **Primary user goal:** Make passive wearable Health Connect metrics effortless to scan at a glance while keeping a chronological story of the day—calm, text-first, and visually cohesive with the user's Android wallpaper.
- **Constraints inherited:** Glance widgets render static off-screen charts/bitmaps (`Vico` / `Canvas`), refresh via `WorkManager`, and distinguish Health Connect native records (`PlannedExerciseSessionRecord` for upcoming workouts) from local app routine schedules (no native planned sleep record exists in Health Connect).

## Comp and inspiration dissection
- **Locked direction:** **Calm Monochrome Material You Expressive — Paged 3-Slot Top Carousel + Open-Canvas Today's Track**, locked in [design-direction-local-health-connect.html](design-direction-local-health-connect.html).
  - **Take this:**
    - Clean 3-column swipeable top carousel (`HorizontalPager`) with pill-dot indicators below (`Edit (N)` picker for adding/removing any Health Connect metric) and **no summary banner underneath**.
    - **3 calm, text-first metric display rules** capped at 2 data points + 1 label: **Thin Goal % Ring** for daily targets (Steps `84%` + `8,420`, Active Burn `74%` + `462 kcal`, Distance, Intensity, Floors), **Value + Score / Pair** for sessions/splits (Sleep `7h 38m` + `82 score`, Total Burn `2,140` + `kcal total`), and **Pure Number** for vitals (`68 ms` HRV, `52 bpm` Resting HR, `48–146 bpm` Heart Rate, `98%` Blood O2, `116/74 mmHg` Blood Pressure).
    - **Today's Track** vertical spine directly on the open canvas with generous `18dp` row spacing, crisp 2-line entries, and **grayed-out planned/upcoming nodes** on a dashed spine (`PlannedExerciseSessionRecord` from Health Connect + local bedtime/routine targets from app settings).
    - **Strict single-hue monochrome Material You tonal ramp** per wallpaper seed across every ring, number, dot, and timeline line.
  - **Reject this:** Repetitive "boxes-in-boxes" grids, cluttered multi-stat subtitles, tiny inline bars/dot-tracks inside 3-column top slots, contrasting off-theme cyan/teal accents, Readiness summary banners under the carousel, and manual water/nutrition loggers on the default dashboard.

## Taste dials and anti-patterns
- **Dynamic Color & Modes:** Android 12+ Wallpaper Dynamic Color ON by default (`dynamicLightColorScheme` / `dynamicDarkColorScheme` + `GlanceTheme`, compatible with Pixel, Samsung One UI 4+ Color Palette, and stock Android); Sage, Ocean, Terracotta, and Lilac fallback seeds + Light, Dark, and pure AMOLED Black (`#000000`).
- **Top Metric Posture:** Paged 3-column `HorizontalPager` with expanded Health Connect catalog (`42` concrete `*Record` classes in `1.1.0` / `1.2.0-alpha06` + `12` experimental FHIR `MedicalResource` categories) all obeying the exact same 3 display rules and monochrome theme.
- **Timeline Posture:** Open-canvas vertical Today's Track spine separating recorded moments (solid line, filled nodes) from upcoming planned moments (dashed muted line, hollow dashed nodes at `~50%` opacity).
- **Default Scope Rule:** Passive wearable metrics by default; manual Nutrition/Hydration/Cycle and experimental FHIR records remain optional toggles.
- **Anti-patterns:** Crowding 3+ data points into a top metric slot, squeezing 4+ rings onto a single row, mixing off-theme colors into non-blue themes, or presenting developer record names inside user-facing timeline rows.

## Visual explorations
- **Locked Visual Direction Prototype (with Full 39-Card Health Connect Catalog & Glance Widgets):** [design-direction-local-health-connect.html](design-direction-local-health-connect.html)
- *(Intermediate `.working/` exploration HTML files were cleaned up after locking the final direction.)*

## Token foundation
See [DESIGN.md](DESIGN.md) for the complete monochrome Material You semantic token set (`colors.*` light/dark/AMOLED, `typography.*`, `rounded.*`, `spacing.*`, `components.*`, and Do's/Don'ts).

## External tool bridge
Skipped — visual explorations and `DESIGN.md` were built directly via self-contained HTML previews without external Figma, Stitch, or Claude Design handoffs.

## Open questions
- None for Visual Direction (locked on 2026-12-19). Non-blocking handoff items for **System UX** and **Product Requirements**:
  - Define exact navigation and chart patterns for the `Vitals` and `Workouts` secondary tabs using the same monochrome token ramp and 2-line simplicity.
  - Define the local routine schedule settings for non-HC planned items (such as target bedtime) shown grayed out in Today's Track.
