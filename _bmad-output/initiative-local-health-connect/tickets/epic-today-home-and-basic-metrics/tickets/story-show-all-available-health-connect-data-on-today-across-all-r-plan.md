---
title: 'Show all available Health Connect data on Today across all record types and dates'
type: feature
ticket: 3
created: '2026-12-26'
status: built
baseline_revision: 'f61d7535ccad3091a7f61e83e3604c314ee8751f'
route: full
route_source: auto
risk: medium
review: quick
context:
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
  - _bmad-output/design-direction-local-health-connect/EXPERIENCE.md
  - _bmad-output/health-connect-data-catalog.md
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
---

## Intent

**Traces:** E03-REQ-12, E03-REQ-13, INV-1, INV-2, INV-3, INV-4

Expand `Today` beyond today's date window and the initial 12-metric pool so users see all 42 Health Connect record types in the Focus grid/picker (human-readable labels via `ExploreCatalog.displayTitle()`), latest-available fallback with date/timestamp badge when the selected day has no record, and multi-day date browsing (`V1 Date-Ribbon Focus Grid`) across `Today` and `Today's Track`.

## Code Map

- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/TodayMetricCatalog.kt` — Expand definitions to cover all 42 `RecordTypeCode`s cleanly (preserving the original 12 keys & defaults).
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/TodayModels.kt` — Add `isLatestFallback`, `fallbackDateLabel`, `selectedDateIso`, `isViewingToday`, `availableDateIsos`, and `recentDays`.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/TodayDataLoader.kt` — Support `selectedDate: LocalDate`, latest-available fallback via `getLatestRecordPerType()` + `ExploreRecordFormatter`, and dynamic formatting for all 42 types.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/TodayViewModel.kt` — Add `selectDate(LocalDate)` and `backToToday()`.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/TodayScreen.kt` — Render locked `V1` equal-width 7-day Date Ribbon, subtle `"From Dec 22"` fallback chip on stale tiles, and `"Back to Today"` banner when browsing an earlier date.

## Tasks & Acceptance

- [x] Extend `TodayMetricCatalog` with remaining 30 `RecordTypeCode` definitions (42 total, zero `*Record` names).
- [x] Extend `TodayModels`, `TodayDataLoader`, and `TodayViewModel` with latest-available fallback and multi-day date browsing.
- [x] Render `V1` 7-day Date Ribbon, fallback date chips, and `"Back to Today"` pill in `TodayScreen` + wire callbacks in `HealthNavHost`.
- [x] Verify existing unit/Compose test suite passes with zero regressions (note: new Story 3.3-specific edge-case tests & on-device QA remain optional follow-up).

## Design Notes

- Locked `V1` (`Date-Ribbon Focus Grid`) from `DESIGN.md` (`2026-12-26`).
- Zero Room schema changes; reuses `getLatestRecordPerType()`, `ExploreCatalog.displayTitle()`, and `ExploreRecordFormatter.formatRecord()`.
- Preserves raw-only `Today` behavior and `INV-1`–`INV-4`.

## Verification

- Verified `2026-12-26`:
  - `:core:insights:test`: 37/37 passed
  - `:core:healthdata:testDebugUnitTest`: 35/35 passed
  - `:app:testDebugUnitTest`: 67/67 passed (including `TodayDataLoaderTest`, `TodayShellComposeTest`, `ExploreScreenComposeTest`, `ArchitectureGuardrailsTest`, `BackupAndManifestRulesTest`)
  - `:app:lintDebug` & `:app:lintVitalRelease`: passed
  - `:app:assembleRelease` (R8 minified): `BUILD SUCCESSFUL` (`app-release-unsigned.apk`, 4.8 MB)
  - `./scripts/verify_release_manifest.sh`: `PASS: Release manifest verified (0 network/wifi, 42 READ_* HC permissions, rationale + alias present, allowBackup=false).`
