---
title: Explore Today-Aggregated Totals and Scannable 2-Click UX
type: feature
ticket: story-13-2-explore-today-totals-and-ux
created: "2026-12-26"
status: done
baseline_revision: 6f546b1c246482b7958450b540f5331d3544eb05
route: full
route_source: auto
risk: medium
context:
  - app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/explore/ExploreViewModel.kt
  - app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/explore/ExploreModels.kt
  - app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/explore/ExploreScreen.kt
  - app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/TodayDataLoader.kt
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Traces:** E13-REQ-04, E13-REQ-05, E13-REQ-06, E13-REQ-07, INV-1, INV-2, INV-3, INV-4

**Problem:** Explore displays single raw latest rows (`13 steps`, `8 m`, `2 kcal` from `Dec 26, 15:23`) instead of today's totals, and renders all metrics as monotonous single-line rows inside one flat box.

**Approach:** Compute today's local-date aggregates (from `aggregate_buckets` first, falling back to summing today's cached raw records) for every cumulative metric (`STEPS`, `DISTANCE`, `ACTIVE_CALORIES_BURNED`, `TOTAL_CALORIES_BURNED`, `ELEVATION_GAINED`, `FLOORS_CLIMBED`, `HYDRATION`, `WHEELCHAIR_PUSHES`, `ACTIVITY_INTENSITY`), label them clearly as `Today` (or `Latest · <date>` when no record exists today), and redesign Explore with 2-click quick lens cards (Sleep, Recovery & Heart, Workouts, Body & Vitals) plus **all** metrics under each category heading in a uniform-height 2-column card grid (no category filter tabs/chips, and no shrunk empty-metric chips — empty metrics render the exact same box size showing `—` / `No data`).

## Boundaries & Constraints

**Always:** INV-1 (offline), INV-2 (read-only), INV-3 (zero hidden vendor scores), INV-4 (every cumulative aggregate and latest row strictly gated on `GRANTED` permission state; revoked metrics hide stale cached data immediately).

**Never:**
- Never show Kotlin `*Record` class names or raw package IDs (`com.fitbit.FitbitMobile`).
- Never show a single delta record (e.g., `13 steps`) as the headline value when today's aggregate exists.
- Never exceed 2 clicks from Explore to reach any rich detail screen (Sleep, Heart Rate, Workouts, Body/Vitals, or any metric trend).

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| E13-REQ-04 | Cumulative metric has today aggregate bucket | `STEPS_COUNT` bucket = `7006`, latest raw row = `13` | Explore shows `7,006 steps` with subtitle `Today` | Missing bucket sums today's raw records |
| E13-REQ-05 | Cumulative metric has multiple raw rows today, no bucket | 18 step rows summing to `17,100` on today's date | Explore sums today's rows (`17,100 steps · Today`) | Falls back to latest row with date badge if none today |
| E13-REQ-06 | Uniform category grid (no tabs) | User opens Explore | Top 2×2 Quick Hub cards (Sleep, Cardio, Workouts, Body), zero category filter tabs/chips, and ALL metrics under each category heading rendered sequentially in identical-size 2-column boxes (empty metrics show `—` / `No data` in the exact same card size) | Search filters across all 42 metrics |
| E13-REQ-07 | Permission revoked | `ACTIVE_CALORIES_BURNED` revoked after load | Value vanishes immediately; denied card appears with 1-tap `Grant access` | Unavailable types excluded from request set |

</frozen-after-approval>

## Code Map
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/explore/ExploreModels.kt` -- Add optional `isTodayTotal: Boolean`, `categoryIcon` metadata, `unitText` if needed
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/explore/ExploreViewModel.kt` -- Load today's `aggregate_buckets` + today's raw records for cumulative types (strictly gated on `GRANTED`), label `Today` vs `Latest · <date>`
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/explore/ExploreScreen.kt` -- Redesign with vibrant 2×2 Quick Lens Hub (Sleep, Heart & Recovery, Workouts, Body & Vitals), sticky-style horizontal category filter chips, clean 2-column metric cards for active/data-bearing metrics + compact list for empty/no-data metrics so there is zero dead vertical bloat
- `app/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/ExploreScreenComposeTest.kt` -- Update assertions to verify today aggregation & new UX tags

## Tasks & Acceptance
**Execution:**
- [ ] `ExploreModels.kt` -- Extend `ExploreMetricRowUi` with `isTodayAggregate: Boolean`
- [ ] `ExploreViewModel.kt` -- Aggregate today's cumulative metrics using `aggregate_buckets` first, then sum of today's raw rows, then latest fallback with clear timestamp
- [ ] `ExploreScreen.kt` -- Add 2×2 Quick Hub cards (1-click to Sleep, Workouts, Recovery/Heart, Body/Vitals), category filter pills, and crisp 2-column card grid for metrics with data + compact muted strip for empty metrics
- [ ] Update `ExploreScreenComposeTest.kt` to cover today totals, revoked gating, and search/category filtering

**Acceptance Criteria:**
- E13-REQ-04: WHEN `aggregate_buckets` contains a value for today, the system shall display that today total instead of the latest raw delta row.
- E13-REQ-05: WHEN a cumulative metric has raw records on today's local date without an aggregate bucket, the system shall sum today's records and display the `Today` label.
- E13-REQ-06: WHEN the user lands on Explore, the system shall present 2×2 Quick Hub cards and display ALL metrics under each category heading in uniform-size 2-column boxes (including `No data` cards) with zero horizontal category filter tabs.
- E13-REQ-07: WHEN a metric's permission is revoked, the system shall immediately clear its cached total and show an isolated `Grant access` action.
