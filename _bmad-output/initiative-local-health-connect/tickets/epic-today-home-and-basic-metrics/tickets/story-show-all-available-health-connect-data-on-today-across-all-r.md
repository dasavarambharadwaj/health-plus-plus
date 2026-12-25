---
id: 3
type: story
title: "Show all available Health Connect data on Today across all record types and dates"
parent: epic-today-home-and-basic-metrics
covers: [E03-REQ-12, E03-REQ-13]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-4]
context:
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
  - _bmad-output/health-connect-data-catalog.md
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
after: [1, 2]
refined: true
hitl: false
risk: medium
---

# Show all available Health Connect data on Today across all record types and dates

## Description

Expand the `Today` screen beyond today's local date window and the initial 12-metric pool so users can see **all available cached Health Connect data** directly on `Today`: all 42 record types in the Focus grid/picker (reusing human-readable catalog titles) and latest available cached readings with date/timestamp plus multi-day browsing when today has no records.

## Requirements

- **E03-REQ-12 — Full available metric catalog on Today:** The `Today` Focus grid and picker shall expose all 42 Health Connect record types grouped by category using human-readable titles (reusing `ExploreCatalog` / no Kotlin `*Record` class names), rather than restricting `Today` to the initial 12-metric pool.
- **E03-REQ-12b — Dynamic box formatting & provenance:** Each added metric box on `Today` shall render its raw cached value and unit, preserve source/device provenance in its tap-to-open detail sheet, and keep denied/unavailable permissions isolated with a grant affordance while granted metrics remain visible (`INV-4`).
- **E03-REQ-13 — Latest available fallback when today is empty:** WHEN a metric has no record inside the selected local date window, THEN the `Today` metric box and detail sheet shall fall back to the latest available cached reading from `health_cache.db` (via `HealthCacheRepository.getLatestRecordPerType()` / `getRecentRecords()`) and clearly label its actual date/timestamp instead of showing an unexplained `—`.
- **E03-REQ-13b — Multi-day browsing for Today & Today's Track:** The `Today` screen shall allow browsing available cached dates/history (for metrics and `Today's Track` recorded rows) with a clear indicator when viewing a date other than today, while showing raw values only until `E02` rules apply (`INV-3`).

## Invariants & Boundaries

- Binding invariants: `INV-1` (zero network privacy), `INV-2` (strict Health Connect read-only), `INV-3` (no derived scores without cited `E02` rules), `INV-4` (progressive permission resilience).
- Must not break: Keep the existing 4×6 Focus grid layout (`metric box small` `1×2`, `metric box large` `3×2`, `417dp` page height, drag-and-drop editing, pull-to-refresh sync) and existing `app_state.db` pinned-slot persistence intact without destructive migration.
- Scope boundary: Rich deep-dive charts, workout routes/splits, personal baselines, citations, and optional FHIR Health Vault remain owned by `E07`–`E09`.

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| E03-REQ-12 | Open `Today` Edit picker / catalog | All 42 Health Connect record types are selectable with human-readable titles and no `*Record` class names | Unit + Compose UI test |
| E03-REQ-12b | Partial permission fixture + pin a newly added record type (e.g., Weight, Blood Pressure, VO2 Max) | Granted record renders raw value + unit and source provenance; denied type shows grant affordance without hiding other tiles | Unit + Compose UI test |
| E03-REQ-13 | Metric has no record today but has a cached record from an earlier date | Box displays the latest cached raw value with its date/timestamp badge instead of `—` | Unit + Compose UI test |
| E03-REQ-13b | Cached records span multiple dates | User can browse available cached dates/records for `Today` and `Today's Track` with zero derived scores | Unit + Compose UI test |

Verify: Unit and Compose tests verify that `Today` exposes all 42 catalog record types in the Focus grid/picker with human-readable titles, falls back to the latest available cached value labeled with its date/timestamp when today has no record, supports browsing available cached dates/records on `Today` and `Today's Track`, keeps denied metrics isolated with grant affordances, preserves the 4×6 Focus grid and pull-to-refresh behavior, and derives zero unresearched scores.

## References

- parent — _bmad-output/initiative-local-health-connect/tickets/epic-today-home-and-basic-metrics/epic-today-home-and-basic-metrics.md
- design — _bmad-output/design-direction-local-health-connect/DESIGN.md (Brand & Style, Colors, Components)
- companion — _bmad-output/health-connect-data-catalog.md (section 1–9)
- architecture — _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md (AD-2, AD-3, AD-4)

## Notes

- Added via `2026-12-25` scope correction after Stage 1 feedback: user wants all available Health Connect data visible on `Today`, not only today's date window or the initial 12-metric subset.
- Reuse existing `HealthCacheRepository.getLatestRecordPerType()`, `getRecentRecords()`, and `ExploreCatalog.displayTitle()` / `ExploreRecordFormatter` where practical to avoid duplicating mapping logic.
