---
id: 14
slug: epic-you-sex-edit-pages-explore-scores-transitions-widgets
title: You Sex Fix, Paged 4x6 Edit Focus, Explore Daily Scores, Smooth Nav & Glance Widgets Redesign
status: done
target_version: 0.12.0-dev
created: "2026-12-26"
updated: "2026-12-26"
---

# Epic 14 — On-Device Polish Round 2 (5 Targeted Fixes)

## User Requests (from Wireless Debugging Review on `SM_S731B`)
1. **You tab — Reference sex selector:** Selecting `M`, `F`, or `Off` appears unselected/unresponsive. Fix optimistic state + high-contrast selected pill styling so selection is immediate and unmistakable in every theme/mode.
2. **Overview Edit Focus — Grouped 4×6 Pages:** Replace the continuous column-by-column `LazyHorizontalGrid` with discrete **4×6 page screens** (both columns grouped tightly inside one rounded page card inside a `HorizontalPager`, identical to Overview), keeping all metric boxes the exact same size (`62dp` small / `204dp` large) with clean drag/swap & cross-page move controls.
3. **Edit Focus categories + Explore Daily Scores:** Remove the confusing `"Scores — configurable on any page"` heading in `EditFocusScreen`, categorize picker items cleanly (`Activity`, `Sleep & Recovery`, `Heart & Vitals`, `Body & More`), and surface **Readiness**, **Sleep score**, **Cardio load**, and **Biological age** in uniform `96.dp` 2-column boxes inside `ExploreScreen` (tapping opens `ScoreAlgorithmSheet`).
4. **Navigation Transitions:** Remove Navigation Compose's sluggish zoom-out/scale pop animation and replace with crisp, fast (`180–220ms`) horizontal slide + fade transitions across all routes.
5. **Glance Widgets End-to-End:** Overhaul `ActivityGoalWidget`, `SleepRecoveryWidget`, and `WorkoutsTrackWidget` to match the app's design language (light/dark Material You + adaptive tonal surfaces, real progress bars, Sleep/Readiness/Cardio metrics from user's saved profile & targets, proper Today's Track preview, zero jargon like `"Ding 5k–7k ref"` or `"No Score"`, proper XML previews/metadata, and automatic widget refresh on sync/settings changes).

## Binding Invariants
- `INV-1`: Zero network permissions or outbound calls.
- `INV-2`: Read-only Health Connect access.
- `INV-3`: Transparent, explainable on-device calculations (zero black-box hidden claims).
- `INV-4`: Strict permission gating across app and Glance widgets.

## Stories
- **14.1** You tab `Reference sex` optimistic state & high-contrast selected styling
- **14.2** Overview `Edit focus` discrete 4×6 `HorizontalPager` pages (2 columns grouped as one screen)
- **14.3** Categorized `Edit focus` picker (remove weird `"Scores — configurable on any page"`) + Daily Scores uniform grid inside `Explore`
- **14.4** Fast, smooth slide+fade Navigation transitions (zero zoom-out pop)
- **14.5** End-to-end Glance Widgets redesign & automatic refresh wiring
