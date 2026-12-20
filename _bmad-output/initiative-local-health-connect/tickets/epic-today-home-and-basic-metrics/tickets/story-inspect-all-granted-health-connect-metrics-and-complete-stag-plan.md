---
title: 'Inspect all granted Health Connect metrics and complete Stage 1 dogfooding'
type: feature
ticket: 2
created: '2026-12-20'
status: in-review
baseline_revision: '25cdd6419d034a6155bb9729e8fe4c6acc4a599f'
route: full
route_source: auto
risk: medium
review: quick
review_source: pinned
lenses_ran: [quick]
review_loop_iteration: 0
context:
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
  - _bmad-output/health-connect-data-catalog.md
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Traces:** E03-REQ-08, E03-REQ-08b, E03-REQ-09, E03-REQ-11, INV-1, INV-2, INV-4

**Problem:** Story `3.1` left the `Explore` tab as a bare placeholder (`ExplorePlaceholderScreen`), `HealthCacheRepository` has no bounded latest-per-type or recent-records queries, and `HealthNavHost` does not wire the permission launcher or post-grant sync trigger—preventing Stage 1 inspection of all granted Health Connect metrics and real-phone dogfooding (`OQ-1`).

**Approach:** Add SQLite `<=3.22`-safe read-only `findLatestPerType` and `findRecentByType` queries to `health_cache.db` (no schema change), replace `ExplorePlaceholderScreen` with a category-grouped all-metric viewer covering all 42 `RecordTypeCode`s with raw values, source provenance, raw detail sheets, and denied-permission grant affordances, wire `MainActivity`'s permission launcher, Health Connect settings fallback, and post-grant `SyncReason.MANUAL_REFRESH`, then hand off physical-phone dogfooding for `OQ-1`.

## Boundaries & Constraints

**Always:** `INV-1` (zero network permissions or calls), `INV-2` (strict Health Connect read-only; `HealthConnectClient` stays internal to `:core:healthdata`), `INV-4` (denied, revoked, or unavailable permissions affect only those metrics while granted metrics still render cleanly), raw values only with zero derived scores (`E02` has not shipped), never show developer Kotlin `*Record` class names in primary user-facing titles (`DESIGN.md`), monochrome `DESIGN.md` tokens with `HealthTypography` tabular numerals (`tnum`), SQLite `<=3.22` safe queries only, zero `runBlocking` in production code.

**Never:** Do not build `E07`–`E09` full `Explore` lenses, baselines, citations, workout route polylines, or FHIR `MedicalResource` storage; do not modify `TodayMetricCatalog`, `YouPlaceholderScreen`, `WorkoutDetailScreen`, `HealthRoutes`, or `HealthDeepLinks`; do not change any Room schema or add migrations; do not request `UNAVAILABLE` feature-flagged permissions or `READ_EXERCISE_ROUTES` through the runtime launcher.

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| E03-REQ-08 | All granted record types grouped | Cached records across multiple `HealthPermissionGroup` categories | Every granted `RecordTypeCode` renders under its category with human-readable title, raw latest value, count, and timestamp; zero `*Record` names in primary titles | Granted type with 0 rows shows `"No synced records yet"` and `"—"` |
| E03-REQ-08b | Record provenance & multi-source detail | Cached records from multiple `dataOriginPackage` / `Device` / `recordingMethod` values | Row displays origin package, available device label (manufacturer/model/type fallback), recording method, and `"+N sources"` when >1 source; tapping opens `ModalBottomSheet` with full provenance rollup and recent entries (`limit = 15`) | Missing device metadata omits device segment cleanly; malformed payload JSON renders `"Raw value unavailable"` without crashing |
| E03-REQ-09 / INV-4 | Partial, full-denied, revoked & unavailable permissions | One category denied, one category partially denied (with cached row for revoked perm), one `UNAVAILABLE` feature-flagged metric | Granted categories and granted sibling metrics stay visible; revoked metric hides stale cached data and shows inside its category's denied card with `"Grant access"` (requesting only denied requestable perms) and `"Settings"` fallback; `UNAVAILABLE` metric renders muted note and is excluded from requests | Empty permission snapshot shows calm prompt to grant access or open Health Connect settings |
| E03-REQ-09 | Permission grant result triggers sync | `OnboardingViewModel.onPermissionResult` sees newly granted permissions after onboarding is complete | Saves updated snapshots and calls `syncTrigger.requestSync(SyncReason.MANUAL_REFRESH)`; `ExploreViewModel` reloads automatically via `syncChangeNotifier.changes`, `observeTypeStates()`, and `permissionStateRepository.observeSnapshots()` | No redundant sync fired when nothing new was granted or before `enterApp()` |
| E03-REQ-11 | Stage 1 physical-phone dogfooding | Updated `health ++` APK installed via Obtainium on Samsung One UI | Author checks `Today`, `Edit (N)`, `Today's Track`, detail sheets, all granted `Explore` categories, and a denied-metric grant prompt, recording `OQ-1` feedback | `hitl` verification performed by author after build passes |

</frozen-after-approval>

## Code Map

- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/cache/CacheDaos.kt` -- Add SQLite `<=3.22` safe `RecordEntryDao.findLatestPerType()` (deterministic `MAX(start_time_epoch_ms)` + `MAX(record_id)` tie-breaker) and `findRecentByType(typeCode, limit)`. Leave `findByTypeOrderedDesc` untouched.
- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/repository/HealthCacheRepository.kt` -- Expose read-only `getLatestRecordPerType(): List<CachedRecordRow>` and `getRecentRecords(typeCode: RecordTypeCode, limit: Int): List<CachedRecordRow>`.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/onboarding/OnboardingViewModel.kt` -- In `onPermissionResult`, compare previous `GRANTED` snapshots vs resolved `effectiveGranted`; when `completed && newlyGranted.isNotEmpty()`, call `syncTrigger.requestSync(SyncReason.MANUAL_REFRESH)`.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/navigation/HealthNavHost.kt` -- Add optional default-no-op `onRequestPermissions: (Set<String>) -> Unit = {}` and `onOpenHealthConnectSettings: () -> Unit = {}`; replace `ExplorePlaceholderScreen()` at `HealthRoutes.EXPLORE` with `ExploreScreen` wired to `ExploreViewModel`.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/MainActivity.kt` -- Pass `permissionLauncher::launch` (non-empty guard) and `{ openHealthConnectSettings(container) }` into `HealthNavHost`.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/explore/ExploreCatalog.kt` -- Human-readable display title for all 42 `RecordTypeCode`s (no `*Record` names), grouped by the 7 non-special `HealthPermissionGroup`s.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/explore/ExploreRecordFormatter.kt` -- Raw value formatter for all 42 `RecordTypeCode` payloads using `RecordPayloadCodec.json` and existing payload classes, plus `formatDeviceTypeLabel` and provenance formatting reusing `TodayProvenance` and `TodayFormatting.kt`.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/explore/ExploreModels.kt` -- UI state models (`ExploreUiState`, `ExploreCategoryUi`, `ExploreMetricRowUi`, `ExploreMetricDetailUi`, `ExploreProvenanceItemUi`, `ExploreRecentEntryUi`).
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/explore/ExploreViewModel.kt` -- Observes `permissionStateRepository.observeSnapshots()`, `healthCacheRepository.observeTypeStates()`, and `syncChangeNotifier.changes` (matching `TodayViewModel`); gates cache reads on `GRANTED` state (`INV-4`); loads bounded detail sheet entries via `getRecentRecords(type, 15)` and provenance via `getProvenanceSummaries()`.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/explore/ExploreScreen.kt` -- Open-canvas `DESIGN.md` category-grouped list (`testTag("explore_screen")`), header counts, `StatusPill`, granted metric rows with provenance, denied-permission card (`"Grant access"` + `"Settings"`), unavailable note, and raw `ModalBottomSheet`. Remove `ExplorePlaceholderScreen.kt` once replaced.
- `core/healthdata/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/HealthCacheLatestQueryTest.kt` -- JVM SQLite test verifying `findLatestPerType` (multi-type, tie-break by `record_id`, empty table) and `findRecentByType` (ordering + limit).
- `app/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/TodayTestFakes.kt` -- Extend `FakeHealthCacheRepository` to support `getLatestRecordPerType()`, `getRecentRecords()`, `getProvenanceSummaries()`, and `observeTypeStates()`.
- `app/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/ExploreRecordFormatterTest.kt` -- Pure JVM test covering all 42 `RecordTypeCode` display names (zero `"Record"` suffix), raw payload formatting across all payload types, device type labels, and malformed JSON handling.
- `app/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/ExploreScreenComposeTest.kt` -- Robolectric Compose UI tests covering I/O matrix cases (`E03-REQ-08`, `08b`, `09`, `INV-4`, detail sheet, permission request callback, post-grant sync reload, revoked cache gating).
- `app/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/TodayShellComposeTest.kt` -- Update the 3 `explore_placeholder` assertions (lines 382–385, 709, 725) to `explore_screen`.
- `app/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/OnboardingViewModelTest.kt` -- Add test verifying `onPermissionResult` triggers `SyncReason.MANUAL_REFRESH` only when onboarding is complete and new permissions were granted.

## Tasks & Acceptance

**Execution:**
- [ ] `core/healthdata/.../cache/CacheDaos.kt`, `core/healthdata/.../repository/HealthCacheRepository.kt` -- Add `findLatestPerType` and `findRecentByType` DAO queries and expose `getLatestRecordPerType`/`getRecentRecords` on `HealthCacheRepository` -- eliminates N+1 and unbounded full-history loads with SQLite `<=3.22` safety.
- [ ] `app/.../onboarding/OnboardingViewModel.kt`, `app/.../MainActivity.kt`, `app/.../navigation/HealthNavHost.kt` -- Trigger `SyncReason.MANUAL_REFRESH` on newly granted post-onboarding permissions and pass permission-launcher + HC-settings callbacks into `HealthNavHost` -- connects denied-metric grant buttons to real Android permission flow and auto-backfills newly granted types.
- [ ] `app/.../features/explore/{ExploreCatalog,ExploreRecordFormatter,ExploreModels}.kt` -- Map all 42 `RecordTypeCode`s to human-readable titles, category groupings, raw payload formatters, and provenance labels reusing `TodayProvenance` and `TodayFormatting.kt` -- satisfies `E03-REQ-08`, `E03-REQ-08b`, and `DESIGN.md` naming rules.
- [ ] `app/.../features/explore/ExploreViewModel.kt`, `ExploreScreen.kt` (delete `ExplorePlaceholderScreen.kt`) -- Build reactive permission-gated ViewModel, category-grouped list, denied-permission cards, unavailable notes, and raw detail `ModalBottomSheet` -- delivers Stage 1 `Explore` all-metric viewer.
- [ ] `core/healthdata/src/test/.../HealthCacheLatestQueryTest.kt`, `app/src/test/.../{TodayTestFakes,ExploreRecordFormatterTest,ExploreScreenComposeTest,TodayShellComposeTest,OnboardingViewModelTest}.kt` -- Add SQLite query, 42-type formatter, post-grant sync, and Robolectric Compose UI tests, and update the 3 `explore_placeholder` checks -- proves all requirements and keeps existing tests and guardrails green.

**Acceptance Criteria:**
- E03-REQ-08: WHEN the user opens `Explore`, the screen shall list every granted Health Connect `RecordTypeCode` grouped across the 7 non-special `HealthPermissionGroup` categories using human-readable titles and raw values from `health_cache.db`.
- E03-REQ-08b: WHEN a granted metric has cached records, the viewer row and its detail sheet shall display app origin (`dataOriginPackage`), available device metadata (manufacturer, model, and device type fallback), and recording method label.
- E03-REQ-09: IF a permission is denied or revoked, THEN the viewer shall hide stale cached data for that metric, display a `"Grant access"` button (plus `"Settings"` fallback) scoped to that category's denied requestable permissions, exclude `UNAVAILABLE` feature-flagged types, and keep all granted metrics visible (`INV-4`).
- E03-REQ-11: WHEN the author installs the release build on a Samsung One UI phone, `Today` and `Explore` shall present real synced Health Connect data for qualitative Stage 1 feedback (`OQ-1`, `hitl`).

## Implementation Notes

## Plan Change Log

## Review Triage Log

## Design Notes

- **Why `findLatestPerType` uses nested `MAX` subqueries instead of window functions:** `CacheDaos.kt` enforces SQLite `<=3.22` compatibility (`ROW_NUMBER() OVER` is unavailable). Joining `MAX(start_time_epoch_ms)` with `MAX(record_id)` returns strictly one row per `type_code` deterministically without N+1 queries or full-history scans.
- **Why `RecordPayloadCodec` stays unchanged:** All 42 `@Serializable` payload classes and `RecordPayloadCodec.json` are already public, so decoding inside `:app`'s `ExploreRecordFormatter.kt` avoids growing `:core:healthdata` with UI formatting or a large sealed hierarchy.
- **Why device-type labels stay in `ExploreRecordFormatter.kt`:** Reusing `TodayProvenance` directly avoids touching `TodayModels.kt` or `SyncDiagnosticsViewModel.kt`; `formatDeviceLabel` uses `TodayProvenance.deviceLabel` and falls back to device type (e.g., `"Watch"`, `"Phone"`, `"Fitness band"`) when manufacturer and model are both null.
- **Special access permissions excluded from `Explore` categories:** `BACKGROUND_ACCESS`, `HISTORY_ACCESS`, and `EXERCISE_ROUTES` have no `RecordTypeCode` rows and remain managed inside Onboarding (reachable via `You`).

## Verification

**Commands:**
- `./gradlew :core:insights:test :core:healthdata:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug` -- expected: all unit, SQLite query, architecture guardrail, navigation, and Robolectric Compose UI tests pass with clean lint.
- `./gradlew :app:assembleRelease && ./scripts/verify_release_manifest.sh` -- expected: R8 release build succeeds and manifest check passes (`0` network/wifi, `READ_*` HC perms only, `allowBackup=false`, rationale + alias preserved).

**Manual checks (if no CLI):**
- `E03-REQ-11` (`hitl`): (1) Update `health ++` via Obtainium on Samsung One UI; (2) check `Today` slots, `Edit (N)`, `Today's Track`, and raw detail sheets; (3) browse all granted `Explore` categories for accurate raw values and source provenance, and tap a denied-metric `"Grant access"` prompt; (4) share qualitative Stage 1 notes to inform `OQ-1` and Stage 2 refinement.
