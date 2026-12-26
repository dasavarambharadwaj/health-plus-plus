---
title: Configurable Score Focus Boxes in Overview 4x6 Grid
type: feature
ticket: story-13-1-configurable-score-focus-boxes
created: "2026-12-26"
status: done
baseline_revision: 6f546b1c246482b7958450b540f5331d3544eb05
route: full
route_source: auto
risk: medium
context:
  - app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/TodayMetricCatalog.kt
  - app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/FocusGridLayout.kt
  - app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/TodayScreen.kt
  - app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/insights/DailyScoresCalculator.kt
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Traces:** E13-REQ-01, E13-REQ-02, E13-REQ-03, INV-1, INV-2, INV-3, INV-4

**Problem:** Readiness, Cardio load, Biological age, and Sleep score are hardcoded in a separate 2×2 grid below the Focus pager, so users cannot add, remove, or reorder them alongside Steps, Sleep, Distance, HRV, and other tiles.

**Approach:** Register all 4 score boxes (`readiness`, `sleep_score`, `cardio_load`, `bio_age`) as first-class small Focus grid entries in `TodayMetricCatalog` and `FocusGridCatalog`, render them identically inside the upper 4×6 pager & `Edit focus` picker, persist them in existing `pinned_slots` (`v2|`) with zero DB migration, keep tap-to-explain `ScoreAlgorithmSheet`, and remove the hardcoded below-pager 2×2 grid.

## Boundaries & Constraints

**Always:** INV-1 (offline), INV-2 (read-only), INV-3 (tapping any score box opens `ScoreAlgorithmSheet` showing formula weights and link to full view / You profile), INV-4 (underlying HC metrics respect permission state).

**Never:**
- No Room schema migration — reuse `v2|S|sm-<key>|<key>|<row>|<col>` in `app_state.db`.
- Do not render a duplicate hardcoded score grid below the Focus pager.
- Do not break legacy `v2|` pinned slots decode or existing `TodayDataLoader` raw metric behavior.

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| E13-REQ-01 | Default layout includes score boxes | Fresh install (no saved `pinned_slots`) | `readiness`, `sleep_score`, `cardio_load`, `bio_age` live inside the upper 4×6 pager (Page 1), zero below-pager score grid | None |
| E13-REQ-02 | User edits score boxes | User opens `Edit focus` → removes `bio_age` / drags `readiness` to Page 0 | Layout updates live, persists via `pinned_slots` `v2|` codec, survives restart | Invalid/unknown keys ignored on decode |
| E13-REQ-03 | User taps score box | Taps `readiness` / `sleep_score` / `cardio_load` / `bio_age` tile in pager | Opens `ScoreAlgorithmSheet` with transparent formula & direct action button (2 clicks to full view/profile) | Missing inputs show `—` + clear status hint |

</frozen-after-approval>

## Code Map
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/TodayMetricCatalog.kt` -- Add `KEY_READINESS`, `KEY_SLEEP_SCORE`, `KEY_CARDIO_LOAD`, `KEY_BIO_AGE` and `scoreDefinitions` / `allDefinitions`
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/FocusGridLayout.kt` -- Place the 4 score boxes in `defaultLayout()` on Page 1 (no below-pager block needed)
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/TodayScreen.kt` -- Inject live `DailyScoresCalculator` values into `enrichedMetricsByKey`, render custom icon glyphs & score tap handling inside `FixedFocusPager`, remove `OverviewScoreBoxesGrid` below pager, group score tiles clearly in `EditFocusScreen`
- `app/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/FocusGridLayoutTest.kt` -- Verify score boxes round-trip through `v2|` codec and have zero overlaps
- `app/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/TodayShellComposeTest.kt` -- Update Overview assertions to match unified Focus pager

## Tasks & Acceptance
**Execution:**
- [ ] `TodayMetricCatalog.kt` -- Add 4 score box keys & definitions (`KEY_READINESS`, `KEY_SLEEP_SCORE`, `KEY_CARDIO_LOAD`, `KEY_BIO_AGE`) so Focus grid codec & picker support them natively
- [ ] `FocusGridLayout.kt` -- Include the 4 score boxes inside `defaultLayout()` (Page 1) so they're immediately configurable without sitting below the pager
- [ ] `TodayScreen.kt` -- Enrich `metricsByKey` with `DailyScoresCalculator` outputs, handle clicks on score tiles via `ScoreAlgorithmSheet`, remove hardcoded below-pager `OverviewScoreBoxesGrid`, render a crisp `Scores` section in `EditFocusScreen`
- [ ] Update unit/UI tests in `FocusGridLayoutTest.kt` and `TodayShellComposeTest.kt`

**Acceptance Criteria:**
- E13-REQ-01: WHEN the user views Overview, the system shall render Readiness, Sleep score, Cardio load, and Biological age inside the upper 4×6 Focus pager with zero duplicate grid below the pager dots.
- E13-REQ-02: WHEN the user opens `Edit focus`, the system shall allow adding, removing, and drag-reordering all 4 score boxes alongside standard metric tiles and persisting them in `pinned_slots`.
- E13-REQ-03: WHEN the user taps any placed score box in the Focus pager, the system shall open `ScoreAlgorithmSheet` with formula breakdown and a 1-tap button to the relevant detail or You profile screen.
