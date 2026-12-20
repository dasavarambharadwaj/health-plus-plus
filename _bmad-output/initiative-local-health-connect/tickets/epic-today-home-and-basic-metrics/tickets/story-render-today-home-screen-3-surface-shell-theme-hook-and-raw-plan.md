---
title: 'Render Today Home screen, 3-surface shell, theme hook, and raw detail sheets'
type: feature
ticket: 1
created: '2026-12-20'
status: built
baseline_revision: '59adbdcf2b10056453957a76d789804d2e964331'
route: full
route_source: auto
risk: medium
review: quick
review_source: pinned
lenses_ran: [quick]
review_loop_iteration: 0
context:
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
  - _bmad-output/design-direction-local-health-connect/design-direction-local-health-connect.md
  - _bmad-output/design-direction-local-health-connect/design-direction-local-health-connect.html
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Traces:** E03-REQ-01, E03-REQ-02, E03-REQ-03, E03-REQ-04, E03-REQ-05, E03-REQ-05b, E03-REQ-06, E03-REQ-07, E03-REQ-10, INV-1, INV-3, INV-4

**Problem:** Post-onboarding `MainActivity` currently drops straight into `SyncDiagnosticsScreen` with no `Today / Explore / You` shell, no `Today` carousel or `Today's Track` timeline, no persisted theme or pinned-slot wiring, no routine-target scheduling field, no raw detail sheets, and no canonical internal deep-link URIs.

**Approach:** Add `navigation-compose` root navigation (`Today / Explore / You` + basic `WorkoutDetail` + reachable `SyncDiagnostics`), bind a reactive `app_state.db` theme preference hook to `HealthPlusPlusTheme`, migrate `app_state.db` v1 → v2 (`routine_targets.scheduled_minute_of_day`), extend `HealthCacheRepository` with read-only overlap/by-ID queries, and implement the locked `DESIGN.md` `Today` screen (3-slot `HorizontalPager`, `Edit (N)` persistence, `Today's Track` spine with routine-target consumer contract, raw tap-to-open `ModalBottomSheet`s, zero derived scores) with Robolectric Compose UI, SQLite migration, and JVM navigation tests.

## Boundaries & Constraints

**Always:** `INV-1` (zero network permissions/calls, no exported web/browsable deep-link intent filters), `INV-3` (raw Health Connect values only — zero sleep/readiness/recovery scores or interpretations before `E02`), `INV-4` (denied/missing permissions render `—` calmly while granted metrics still render), PRD tab labels `Today / Explore / You`, single-hue monochrome ramp per seed, explicit non-destructive `app_state.db` Room migration (`SQLite <= 3.22` safe, exported schemas committed), and zero `HealthConnectClient` imports outside `:core:healthdata` or `runBlocking` in `main`.

**Never:** Do not build `3.2`'s `Explore` Stage 1 all-metric viewer or denied-category grant flow; do not add `E04`–`E06` Glance widgets, `E08` route polylines/analytics, or `E10` settings/export UI; do not use `Today / Vitals / Workouts` labels from `DESIGN.md`; do not invent planned sleep records as Health Connect records; do not use `fallbackToDestructiveMigration`; do not show developer Kotlin `*Record` class names in primary user-facing titles.

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| E03-REQ-01 | Root tab switching | Tap `Today`, `Explore`, `You` | Switches tabs with active `primaryContainer` pill; `Explore`/`You` show Stage 1 placeholders (`You` links to Diagnostics, Onboarding, Rationale) | Preserves tab state across switches |
| E03-REQ-02 | Dynamic off + static seeds & modes | `useDynamicColor=false`, each of `SAGE`/`OCEAN`/`TERRACOTTA`/`LILAC` in `LIGHT`/`DARK`/`AMOLED` | Distinct monochrome primary/surface tokens; `AMOLED` uses `#000000` base surfaces; persisted pref updates `HealthPlusPlusTheme` | Unknown stored string falls back to `SYSTEM`/`SAGE`/`true` |
| E03-REQ-03 / 06 | 3-slot display rules & raw values | Cached Activity, Sleep, HRV, RHR, HR, SpO2 | 3 slots/page: Goal Ring (`Steps`/`Burn`/`Distance`/`Intensity`/`Floors`), Pair (`Sleep`: duration + raw wake/stage subtitle, `Total Burn`), Pure Number (`HRV`, `RHR`, `HR`, `SpO2`, `Skin Temp`); zero derived scores or banners | Missing/ungranted metric renders `—` without crashing (`INV-4`) |
| E03-REQ-04 | `Edit (N)` toggle & restart | Pin/unpin metrics, recreate VM/DB | Ordered pages (`slot_index = idx`, `page_index = idx / 3`) persist in `app_state.db` `pinned_slots` | Block unpin below 3; partial last page keeps 3-column alignment |
| E03-REQ-04 | `app_state.db` v1 → v2 migration | Populated v1 DB with all 5 tables | Explicit `MIGRATION_1_2` adds nullable `scheduled_minute_of_day` on `routine_targets`; all v1 rows intact | No destructive fallback |
| E03-REQ-05 / 05b | `Today's Track` + routine targets | Overnight sleep, workout, steps, `PlannedExerciseSession`, `RoutineTargetItem` | Recorded items on solid `primarySoft` spine (overnight sleep included via overlap); planned HC + local routine items dashed/muted (`~0.48f`); last recorded segment transitions to dashed | Empty day shows calm empty message; never fabricates planned sleep |
| E03-REQ-07 | Tap slot or track row | Tap any carousel slot, recorded row, planned HC row, or routine row | Opens M3 `ModalBottomSheet` with raw values, times/stages, origin/device metadata (or local-routine label); workout row exposes `Open Workout Detail` | Denied/missing row explains no data or permission state calmly |
| E03-REQ-10 | Internal deep-link URIs | `healthplusplus://today/track` & `healthplusplus://workout/{encodedId}` | Resolves to `Today` (track focus) and `WorkoutDetail(recordId)`; URL-encoded IDs round-trip cleanly on pure JVM | Invalid/missing record shows calm not-found state on `WorkoutDetail` |

</frozen-after-approval>

## Code Map

- `gradle/libs.versions.toml` -- Reuse `navigationCompose = "2.10.2"`; add `robolectric = "4.18.1"`, `androidx-compose-ui-test-junit4`, and `androidx-compose-ui-test-manifest` for JVM Compose UI tests (no emulator on host/CI).
- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/state/{AppStateDatabase,StateEntities,StateDaos}.kt` -- Bump `AppStateDatabase` to `version = 2`, add `MIGRATION_1_2` (`scheduled_minute_of_day INTEGER` on `routine_targets`), register `.addMigrations(MIGRATION_1_2)`.
- `core/healthdata/schemas/io.github.dasavarambharadwaj.healthplusplus.healthdata.state.AppStateDatabase/2.json` -- Commit KSP-exported v2 schema (keep `1.json` untouched).
- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/repository/AppStateRepository.kt` -- Add `scheduledMinuteOfDay: Int? = null` on `RoutineTarget` and `StoredThemePreference` (`observeThemePreference`/`setThemePreference`) in `user_settings`.
- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/repository/HealthCacheRepository.kt` -- Add read-only `getOverlappingRecords` (`findOverlappingByType`) and `getRecordById` (`findByIds`).
- `core/designsystem/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/designsystem/theme/HealthPlusPlusTheme.kt` -- Reuse dynamic/4-seed/AMOLED theme; extract pure color-scheme resolver only if needed for tests.
- `app/build.gradle.kts` -- Add `navigation-compose`, test deps (`ui-test-junit4`, `robolectric`), `debugImplementation(ui-test-manifest)`, and `unitTests.isIncludeAndroidResources = true`.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/MainActivity.kt` -- Observe `observeThemePreference()` into `HealthPlusPlusTheme`; replace post-onboarding `SyncDiagnosticsScreen` root with `HealthNavHost` and handle internal `ACTION_VIEW` intents in `onCreate`/`onNewIntent`.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/navigation/{HealthDeepLinks,HealthRoutes,HealthNavHost}.kt` -- Canonical URI constants, plain string routes (R8-safe, zero reflection), bottom pill nav (`Today`/`Explore`/`You`), and `NavHost`.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/{TodayMetricCatalog,TodayModels,TodayTrackContract,TodayDataLoader,TodayViewModel,TodayScreen,WorkoutDetailViewModel,WorkoutDetailScreen}.kt` -- `Today` feature, routine consumer contract, raw loaders, detail sheets, and basic workout detail route.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/{explore/ExplorePlaceholderScreen,you/YouPlaceholderScreen}.kt` -- Stage 1 tab placeholders (`You` links to existing `SyncDiagnosticsScreen`, Onboarding, and Rationale).
- `core/healthdata/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/RoomSchemaSqliteTest.kt` -- Update state schema check to v2 and add real-SQLite `1.json` → `MIGRATION_1_2` → `2.json` data-preservation test.
- `app/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/{HealthDeepLinksTest,TodayDataLoaderTest,TodayShellComposeTest}.kt` -- Pure JVM deep-link/loader tests and Robolectric Compose UI tests.

## Tasks & Acceptance

**Execution:**
- [x] `gradle/libs.versions.toml`, `app/build.gradle.kts` -- Wire `navigation-compose`, `ui-test-junit4`, `ui-test-manifest`, `robolectric = "4.18.1"`, and `isIncludeAndroidResources = true` -- enables `NavHost` and JVM Compose UI tests matching CI.
- [x] `core/healthdata/.../state/{StateEntities,AppStateDatabase}.kt`, `repository/{AppStateRepository,HealthCacheRepository}.kt`, `schemas/.../2.json` -- Add `scheduled_minute_of_day` + `MIGRATION_1_2`, `StoredThemePreference`, and read-only `getOverlappingRecords`/`getRecordById` -- supports chronological routine targets, theme hook, overnight sleep, and `WorkoutDetail`.
- [x] `app/.../navigation/{HealthDeepLinks,HealthRoutes,HealthNavHost}.kt` -- Publish canonical internal URI constants (pure JVM encoding) and build `Today / Explore / You` bottom-pill `NavHost` with `WorkoutDetail` and `SyncDiagnostics` routes -- satisfies `E03-REQ-01` and `E03-REQ-10`.
- [x] `app/.../features/today/{TodayMetricCatalog,TodayModels,TodayTrackContract,TodayDataLoader,TodayViewModel}.kt` -- Implement 12-metric catalog, raw-only loader (`AggregateMetricKey` + `RecordPayloadCodec`, zero derived scores), `TodayTrackRoutineConsumer`, and `Edit (N)` persistence (min 3 pinned) -- satisfies `E03-REQ-03`–`06` and `E03-REQ-05b`.
- [x] `app/.../features/today/{TodayScreen,WorkoutDetailViewModel,WorkoutDetailScreen}.kt`, `features/{explore,you}/*PlaceholderScreen.kt`, `MainActivity.kt` -- Render locked `DESIGN.md` carousel, `Edit (N)` picker, solid/dashed `Today's Track` spine, raw `ModalBottomSheet`s, `WorkoutDetail`, placeholders, and reactive `HealthPlusPlusTheme` hook -- completes UI & `E03-REQ-02`/`07` wiring.
- [x] `core/healthdata/src/test/.../RoomSchemaSqliteTest.kt`, `app/src/test/.../{HealthDeepLinksTest,TodayDataLoaderTest,TodayShellComposeTest}.kt` -- Test v1→v2 SQLite migration, all I/O Matrix cases, all 4 seeds × 3 modes, deep-link URI navigation, `Edit (N)` persistence, spine states, raw detail sheets, and zero derived scores -- proves all ACs & guardrails stay green.

**Acceptance Criteria:**
- E03-REQ-01: WHEN onboarding is complete, the app shell shall display `Today`, `Explore`, and `You` tabs and navigate between them with `Explore` and `You` Stage 1 placeholders.
- E03-REQ-02: WHEN `useDynamicColor` is enabled on API 31+, `HealthPlusPlusTheme` shall apply dynamic wallpaper colors; WHEN disabled, it shall render distinct Sage, Ocean, Terracotta, and Lilac monochrome schemes across Light, Dark, and `#000000` AMOLED modes driven by persisted `app_state.db` preferences.
- E03-REQ-03: WHEN `Today` renders pinned slots, the `HorizontalPager` shall group 3 slots per page aligned to a `58dp` visual zone using Thin Goal `%` Ring, Value + Pair, and Pure Number rules with pill-dot indicators and no banner below.
- E03-REQ-04: WHEN the user pins or unpins metrics via `Edit (N)`, the app shall persist the updated slot list in `app_state.db` (`pinned_slots`) with explicit `MIGRATION_1_2` registered on `app_state.db` and restore the same pages after ViewModel recreation.
- E03-REQ-05: WHEN daily records exist, `Today's Track` shall list them chronologically on a solid vertical spine without inventing planned sleep Health Connect records.
- E03-REQ-05b: WHEN routine targets are emitted through `TodayTrackRoutineConsumer`, `Today's Track` shall render them muted at `~0.48f` opacity on a dashed spine with hollow dashed nodes.
- E03-REQ-06: WHILE `E02` rules are absent, `Today` and its detail sheets shall show only raw Health Connect values, durations, and stage/range metadata with zero derived scores (`INV-3`).
- E03-REQ-07: WHEN the user taps any carousel slot or `Today's Track` row, `Today` shall open a `ModalBottomSheet` displaying raw values, provenance, and (for workouts) navigation to `WorkoutDetail`.
- E03-REQ-10: WHEN `healthplusplus://today/track` or `healthplusplus://workout/{id}` is dispatched internally, `HealthNavHost` shall route to `Today` (track focus) or `WorkoutDetail` with the decoded `recordId`.

## Implementation Notes

- Fixed all 8 `quick` review findings and the `ModifierParameter` lint warning in `HealthNavHost.kt` in place per user instruction:
  1. Wired `SyncChangeNotifier` through `MainActivity` → `HealthNavHost` → `TodayViewModel` so `Today` reloads after sync completes.
  2. Gated `TodayDataLoader` sleep/workout/planned track queries and `WorkoutDetailViewModel` on `PermissionStateRepository` (`WorkoutDetailUiState.PermissionBlocked` for `DENIED`/`UNAVAILABLE`) to enforce `INV-4` consistently.
  3. Switched `TodayDataLoader.buildSkinTemperature` from `recordsInRange` to `recordsOverlapping`.
  4. Serialized `TodayViewModel.togglePinned` writes via `Channel.CONFLATED` with monotonic write IDs and stale-snapshot filtering so rapid taps cannot race on `Dispatchers.IO` or revert `pinnedKeys` on delayed Room emissions.
  5. Guarded `MainActivity.onCreate` `consumeInternalDeepLink(intent)` with `savedInstanceState == null` and reset `trackFocusToken` via `TodayScreen`'s `onTrackFocusHandled` callback to prevent deep-link replays.
  6. Resolved scheduled routine target `sortEpochMs` via `localDate.atTime(...).atZone(zoneId)` for DST accuracy.
  7. Fixed `TrackRowView` spine geometry (no lines above first / below last node) and `DESIGN.md` tokens (`primary` + `surfaceBase` recorded dot; `inkSecondary` dashed planned dot).
  8. Applied `MaterialTheme.typography.*` roles (inheriting `fontFeatureSettings = "tnum"`) across `TodayScreen` numeric/date/timestamp text.
  9. Moved `modifier: Modifier = Modifier` to be the first optional parameter in `HealthNavHost`.
- Added regression tests covering sync reloads, permission revocation gating (track & `WorkoutDetail`), overnight skin temperature overlap, DST routine sorting, serialized `Edit (N)` persistence, non-replaying deep-link focus, and tabular numerals (`88/88` tests passing: `:core:insights:test` 2/2, `:core:healthdata:testDebugUnitTest` 32/32, `:app:testDebugUnitTest` 54/54; `:app:lintDebug` passed with `0` `ModifierParameter` warnings; `:app:assembleRelease` + `scripts/verify_release_manifest.sh` passed).

## Plan Change Log

## Review Triage Log

| # | Verdict | Route | Location | Verified Evidence |
|---|---------|-------|----------|-------------------|
| 1 | `high` | `bad_plan` | `app/.../features/today/TodayViewModel.kt:118-129,174-176`; `app/.../navigation/HealthNavHost.kt:96-105` | Confirmed: `DeltaSyncEngine.kt:134-140` persists permission snapshots before `drainChanges`/`backfillTypes`/`aggregateCacheCoordinator.refreshBuckets` and only emits `SyncChangeNotifier` at lines `500-506`, while `TodayViewModel` never observes `SyncChangeNotifier` or cache state and `refresh()` has zero callers. |
| 2 | `medium` | `bad_plan` | `app/.../features/today/TodayDataLoader.kt:697,755,841`; `app/.../features/today/WorkoutDetailViewModel.kt:85-97` | Confirmed: `DeltaSyncEngine.kt:166-180` retains previously synced `record_entries` when a permission is revoked, and `buildSleepTrackRows`, `buildWorkoutTrackRows`, `buildPlannedWorkoutTrackRows`, and `WorkoutDetailViewModel.loadRecord` read cached records without gating on `PermissionStateRepository`, diverging from carousel `INV-4` hiding. |
| 3 | `medium` | `patch` | `app/.../features/today/TodayDataLoader.kt:627` | Confirmed: `SkinTemperatureRecord` is an `IntervalRecord` (`HealthRecordMapper.kt:612-615`) that can start before local midnight, yet `buildSkinTemperature` queries `recordsInRange` (`start_time_epoch_ms >= dayStart`) instead of `recordsOverlapping`. |
| 4 | `medium` | `patch` | `app/.../features/today/TodayViewModel.kt:102-113,142-172` | Confirmed: rapid `togglePinned` calls launch unserialized `Dispatchers.IO` coroutines calling `PinnedSlotDao.replaceAll` (`StateDaos.kt:37-43`), and `pendingPersistCount` decrements before Room's asynchronous `InvalidationTracker` emits the updated `observePinnedSlots()` snapshot. |
| 5 | `medium` | `bad_plan` | `app/.../MainActivity.kt:42,150-162`; `app/.../navigation/HealthNavHost.kt:108-128`; `app/.../features/today/TodayScreen.kt:99-108` | Confirmed: `MainActivity.onCreate` calls `consumeInternalDeepLink(intent)` unconditionally even when `savedInstanceState != null` (replaying deep links on rotation), and `HealthNavHost` never resets `trackFocusToken`, re-triggering `LaunchedEffect(trackFocusToken)` scroll on every return to `Today`. |
| 6 | `low` | `patch` | `app/.../features/today/TodayDataLoader.kt:891` | Confirmed: `buildRoutineTrackRows` computes `sortEpochMs = dayStart + minute * 60_000L`, shifting scheduled routine wall-clock sort order by 1 hour on DST transition days instead of resolving `localDate.atTime(...).atZone(zoneId)`. |
| 7 | `medium` | `bad_plan` | `app/.../features/today/TodayScreen.kt:650-687` | Confirmed: `TrackRowView` draws spine lines `0f -> nodeY` when `previous == null` and `nodeY -> size.height` when `next == null`, uses `primarySoft` instead of `MaterialTheme.colorScheme.primary` for recorded dots, and uses `borderSubtle` inside `alpha(0.48f)` instead of `inkSecondary` for planned hollow nodes, deviating from `DESIGN.md` and the locked HTML prototype. |
| 8 | `low` | `bad_plan` | `app/.../features/today/TodayScreen.kt:242,496-550,608,694-707` | Confirmed: `HealthTypography` sets `fontFeatureSettings = "tnum"` on explicit typography roles (`HealthTypography.kt`) while leaving default `bodyLarge` unset, and `TodayScreen` renders `TodayHeader` date, `MetricSlot` numbers, `GoalRing` `%`, and `TrackRowView` timestamps without `style = MaterialTheme.typography.*` or `"tnum"`. |

## Design Notes

- **Why `MIGRATION_1_2` touches `routine_targets` instead of adding dummy columns to `pinned_slots`:** `AppStateDatabase` v1 already ships `pinned_slots(slot_index, metric_key, page_index, updated_epoch_ms)`. Adding nullable `scheduled_minute_of_day INTEGER` to `routine_targets` (`ALTER TABLE routine_targets ADD COLUMN scheduled_minute_of_day INTEGER`, SQLite 3.x safe) enables chronological `Today's Track` scheduling for `E03-REQ-05b` while proving explicit non-destructive `app_state.db` migration and preserving all v1 rows including `pinned_slots`.
- **Default carousel & goal denominators (Stage 1, overridable by `RoutineTarget`):** Default 9 pinned keys = `steps, sleep, burn, hrv, rhr, hr24, dist, int, spo2`; core picker pool = 12 keys matching the locked HTML prototype (`+ skin, totcal, floors`); min pinned = 3. Static additive denominators (Steps `10,000`, Active Burn `600 kcal`, Distance `8,000 m`, Intensity `60 min`, Floors `20`) feed the Goal Ring rule without computing health/readiness scores (`INV-3`).
- **Sleep raw `Pair` rule (`E03-REQ-06`):** Shows duration (e.g., `7h 38m`) on top and raw subtitle (`Wake 06:55` or `458 min`) below — never `"82 score"`.
- **Deep links (`E03-REQ-10`):** Pure-Kotlin `URLEncoder`/`URLDecoder` path helpers in `HealthDeepLinks.kt` keep URI construction/parsing JVM-testable without `android.net.Uri`; `HealthRoutes` uses plain string routes (R8-safe without extra ProGuard rules); no exported `intent-filter` is added to `AndroidManifest.xml` (`INV-1`).
- **Existing `SyncDiagnosticsScreen`:** Kept intact and reachable via `You` placeholder (alongside onboarding & rationale actions) so `1.2` dogfooding diagnostics remain usable until `E10`.
- **Compose UI tests on JVM:** No `adb`/emulator exists locally or in CI; Robolectric `4.18.1` + `ui-test-junit4` runs real Compose UI and `NavHost` tests inside `:app:testDebugUnitTest`.

## Verification

**Commands:**
- `./gradlew :core:insights:test :core:healthdata:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug` -- expected: all unit, SQLite v1→v2 migration, architecture guardrail, navigation, and Robolectric Compose UI tests pass with lint clean.
- `./gradlew :app:assembleRelease && ./scripts/verify_release_manifest.sh` -- expected: R8 release build succeeds and manifest check passes (`0` network/wifi, `READ_*` HC perms only, `allowBackup=false`, rationale + alias preserved).

**Manual checks (if no CLI):**
- Physical-phone Samsung One UI dogfooding covers both `3.1` and `3.2` in Story `3.2` (`hitl = false` here).
