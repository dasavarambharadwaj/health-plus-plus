---
title: 'Sync granted Health Connect records into health_cache.db and verify quotas'
type: feature
ticket: '2'
created: '2026-12-20'
status: built
baseline_revision: 'b3b28cc7417112d5f72cc9b70a7cb6cb4674ccd8'
route: full
route_source: auto
risk: high
review: quick
review_source: pinned
lenses_ran: [quick]
review_loop_iteration: 0
context:
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
  - _bmad-output/health-connect-data-catalog.md
  - _bmad-output/research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Traces:** E01-REQ-05, E01-REQ-07, E01-REQ-08, E01-REQ-09, E01-REQ-10, E01-REQ-11, E01-REQ-11b, E01-REQ-12, E01-REQ-12b, E01-REQ-13, E01-REQ-13b, E01-REQ-14, INV-1, INV-2, INV-4

**Problem:** Story 1.1 delivered the 4-module `health ++` scaffold, dual Room v1 schemas, and permission onboarding, but `AppContainer` still uses `NoOpSyncTrigger` with no Health Connect rate-limit guard, delta sync engine, aggregate cache, heart rate rollups, or local diagnostics screen.

**Approach:** Implement the single process-wide `HealthConnectGuard`, read-only `Changes` delta sync engine with 42-type public-getter mapping, whole-day `aggregate()` caching, local per-minute heart rate rollups, withheld-route re-reads, periodic add-only import sweeps, `WorkManager` scheduling in `:app`, and a privacy-safe local Diagnostics screen replacing `AppReadyPlaceholderScreen`.

## Boundaries & Constraints

**Always:**
- `INV-1` (zero network privacy): Zero network permissions, requests, or telemetry; Diagnostics stays strictly local.
- `INV-2` (strict Health Connect read-only): `HealthConnectClient` stays internal to `:core:healthdata`; zero write/update/delete Health Connect APIs; cache reads stay read-only outside the sync engine.
- `INV-4` (progressive permission resilience): Denied/revoked permissions remain typed `SecurityException` cause-chain errors (never message matching for permissions) and never block syncing granted record types.
- `AD-3`: Keep Health Connect data, `type_state`, `change_tokens`, `aggregate_buckets`, and `heart_rate_minutes` in `health_cache.db`; store guard counters, backoff state, per-area granted-type snapshots, and sweep timestamps in `app_state.db` (`user_settings`) without bumping either Room schema beyond v1.
- `AD-6`: Map all 42 non-FHIR `*Record` classes using public getters only (zero reflection, zero internal constructors).
- `AD-7`: Route every Health Connect call (including `HealthPermissionGateway` feature/permission checks) through one shared `HealthConnectGuard`.
- Keep SQL strictly SQLite <=3.22 safe, zero `fallbackToDestructiveMigration`, zero `runBlocking` in `src/main`, never renumber `RecordTypeCode` (1..42), and omit health values, record timestamps, names, and record IDs from logs and Diagnostics.

**Never:**
- No FHIR `MedicalResource` sync or tables (`E09`).
- No `Today` / `Explore` / `You` feature UI (`E03`, `E07`–`E10`) or Glance widgets (`E04`–`E06`).
- No write outbox, tombstones, `android:largeHeap`, expedited/foreground sync workers, or extra Room encryption/PIN layers.
- Do not call `deleteRecords`, `insertRecords`, `updateRecords`, or match `SecurityException` message strings.

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
| --- | --- | --- | --- | --- |
| E01-REQ-05 | Partial permissions | Sleep denied; Steps granted (incl. partial grants within one group) | Steps sync and persist; Sleep skipped with `PERMISSION_DENIED`/denied state; group token requests granted types only | Zero crash; other granted types continue |
| E01-REQ-07 | Safe cursor ordering | Existing `previousToken` + active granted types | Fetches `freshToken` before draining `previousToken`; saves `freshToken` only after drain succeeds | Keep `previousToken` on transient/rate-limit failure |
| E01-REQ-08 | Same-page upsert+delete | `Changes` page lists ID `x` in both `UpsertionChange` and `DeletionChange` | Upserts `x` and skips deleting `x`; deletes IDs not present in page upserts | Transactionally applied per page |
| E01-REQ-09 | Expired cursor fallback | `changesTokenExpired == true` or expired-token failure | Runs time-range `readRecords()` for granted types from `lastSync - overlap` (or backfill window), then saves `freshToken` | Record typed error on type if read fails |
| E01-REQ-10 | Background visibility gate | `isForeground == false` and no `READ_HEALTH_DATA_IN_BACKGROUND` grant/feature | Skips all Health Connect pulls; leaves cached rows and tokens intact | Returns `SkippedBackgroundRestricted` |
| E01-REQ-11 | Rate-limit climbing backoff | Wrapped `IllegalStateException` with quota text or API 34+ `ERROR_RATE_LIMIT_EXCEEDED` | Walks cause chain; backoff climbs `1m → 2m → 5m → 15m` (clamped); resets step on next success; short-circuits calls while backed off | Returns `HealthDataError.RateLimited` |
| E01-REQ-11b | Concurrency & pacing | Concurrent calls across guard operations | Enforces shared semaphore cap, minimum start-to-start pacer delay, and per-operation counter increments | Persists counters/backoff in `app_state.db` |
| E01-REQ-12 | Whole-day aggregate cache | Multi-day phone + wearable overlap; BMR/weight/height change | Daily totals come from `aggregate()` (weekly TTL), never raw row sum; today's `TotalCaloriesBurned` invalidated every pull; BMR/weight/height changes invalidate `[affectedDate..today]` (or cached range on unknown delete) | Missing/ungranted metrics omitted cleanly |
| E01-REQ-12b | Heart rate minute rollups | 1 Hz `HeartRateRecord` fixture inserted, updated, deleted | Computes `(epochMinute, dataOriginPackage)` `min/max/avg/count` purely from cached `record_entries` | Recomputes overlapping spans; removes stale minutes |
| E01-REQ-13 | Withheld route re-read | Cached `ExerciseSessionRecord` with `routeStatus = CONSENT_REQUIRED` on foreground visit | Re-reads session (capped per visit) via guard; updates payload when `DATA`/`NO_DATA` | Leaves row intact on `PermissionDenied` |
| E01-REQ-13b | Unlogged import sweep | Periodic 24h window elapsed; Health Connect holds record absent from `Changes` | Runs add-only `INSERT OR IGNORE` sweep over recent window; inserts missing row without deleting or overwriting existing rows | Updates counts, aggregates, and HR minutes for inserts |
| E01-REQ-14, INV-1 | Diagnostics & redacted logs | Sync run with partial grants, provenance, and call counters | Displays per-type counts, origin/device/recordingMethod provenance, permissions, call counts, backoff state; logs omit health values/timestamps/names/IDs | Survives process death via `app_state.db` |

</frozen-after-approval>

## Code Map

- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/common/HealthDataError.kt` -- Extend `HealthDataError` with `ChangesTokenExpired` (keep `SecurityException` check strict and message-free); add cycle-safe `isRateLimitThrowable(t, platformCheck)` helper.
- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/common/HealthLog.kt` -- Add privacy-safe sync/skip/guard log summary formatters (counts, types, operation names, codes only).
- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/client/HealthConnectGuard.kt` (new) -- Single process-wide guard: `GuardOperation` enum, `GuardSnapshot`, `GuardStateStore` interface, `HealthConnectGuard` (1m/2m/5m/15m climbing backoff, `Semaphore` cap, `Mutex` start-to-start pacer, per-operation counters, API 34+ `HealthConnectException.ERROR_RATE_LIMIT_EXCEEDED` + cause-chain quota check).
- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/client/HealthPermissionGateway.kt` -- Route `probeFeatures()` and `getGrantedPermissions()` through shared `HealthConnectGuard`.
- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/cache/CacheDaos.kt` -- Add SQLite <=3.22-safe queries (no DDL change, v1 schema unchanged): `RecordEntryDao` (`insertIgnore`, `findByIds`, `findOverlappingByType`, `findByTypeOrderedDesc`, `getProvenanceCounts`), `TypeStateDao` (`getAll`/`observeAll`), `AggregateBucketDao` (`deleteByMetricFromDate`, `deleteByMetric`, `getAll`), `HeartRateMinuteDao` (`deleteInRange`).
- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/cache/RecordPayloadCodec.kt` (new) -- Versioned JSON (`payload_version = 1`) DTOs for all 42 record types (incl. `ExerciseSessionPayload` with `routeStatus` + route points, `HeartRatePayload` samples, 42 `NutritionRecord` optional fields).
- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/sync/` (new package):
  - `SyncModels.kt` -- `SyncConfig`, `SyncRunResult`, `SyncStatusSnapshot`, `SyncDataSource` interface (isolates `HealthConnectClient` for JVM tests), `SyncStateStore` interface (`app_state.db` `user_settings` persistence for guard state, per-area granted type codes, sweep timestamp), `readsOtherAppsDataNow()`.
  - `HealthRecordMapper.kt` -- Maps all 42 `*Record` classes to `RecordEntryEntity` via public getters only (`AD-6`).
  - `HealthConnectSyncDataSource.kt` -- Internal `HealthConnectClient` wrapper calling `HealthConnectGuard` for `getChangesToken`, `getChanges`, `readRecords`, `readRecord`, and `aggregate`.
  - `HeartRateMinuteRollup.kt` -- Pure local rollup calculator (`HeartRateRecord` cached rows → `HeartRateMinuteEntity` per `(epochMinute, dataOriginPackage)`).
  - `AggregateCacheCoordinator.kt` -- Whole-day `aggregate()` bucket planner, 7-day TTL, today `TOTAL_CALORIES_KCAL` invalidation, and `WEIGHT`/`HEIGHT`/`BASAL_METABOLIC_RATE` span invalidation.
  - `DeltaSyncEngine.kt` -- Orchestrates visibility gate, partial-permission grouping, token-first `Changes` drain, same-page delete/upsert handling, expired-cursor time-range fallback, withheld-route foreground re-reads, periodic add-only sweep, HR rollups, aggregate refresh, `type_state` updates, and `SyncChangeNotifier` emission.
- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/repository/HealthCacheRepository.kt` -- Add read-only `ProvenanceSummary`, `observeTypeStates()`, and `getProvenanceSummaries()` for Diagnostics.
- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/repository/SyncStateStores.kt` (new) -- `AppStateSyncStore` implementing `GuardStateStore` + `SyncStateStore` over `AppStateRepository` (`user_settings` keys: `sync_guard_state`, `sync_token_types:<area>`, `unlogged_import_sweep_last_epoch_ms`, `sync_last_outcome`).
- `app/build.gradle.kts` -- Add `implementation(libs.androidx.work.runtime.ktx)`.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/sync/` (new): `HealthSyncWorker.kt` (plain `CoroutineWorker`), `WorkManagerSyncTrigger.kt` (replaces `NoOpSyncTrigger`, schedules unique one-shot + periodic `30m` sync).
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/AppContainer.kt` & `HealthPlusPlusApp.kt` -- Track foreground activity count via `ActivityLifecycleCallbacks`, wire single `HealthConnectGuard`, `DeltaSyncEngine`, `WorkManagerSyncTrigger`, schedule periodic sync, trigger `APP_OPEN` foreground sync.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/diagnostics/` (new): `SyncDiagnosticsViewModel.kt`, `SyncDiagnosticsScreen.kt` (reusing `:core:designsystem` `StatusPill`, `HealthSpacing`, `HealthStatusColors`, `HealthTypography`).
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/MainActivity.kt` -- Swap `AppReadyPlaceholderScreen` for `SyncDiagnosticsScreen` and trigger foreground `APP_OPEN` sync cleanly.
- Tests: `core/healthdata/src/test/.../HealthConnectGuardTest.kt`, `DeltaSyncEngineTest.kt`, `AggregateAndHeartRateRollupTest.kt`, plus updates to `RoomSchemaSqliteTest.kt`, `HealthDataErrorTest.kt`, and `app/src/test/.../SyncDiagnosticsViewModelTest.kt`.

## Tasks & Acceptance

**Execution:**
- [x] `core/healthdata/.../common/HealthDataError.kt`, `HealthLog.kt`, `client/HealthConnectGuard.kt`, `client/HealthPermissionGateway.kt` -- Add `ChangesTokenExpired`, rate-limit cause-chain helper, privacy-safe log formatters, single `HealthConnectGuard` (1m/2m/5m/15m backoff, semaphore, pacer, counters), and wire gateway calls through it -- Enforces `E01-REQ-11`, `E01-REQ-11b`, `INV-4`, `AD-7`.
- [x] `core/healthdata/.../cache/CacheDaos.kt`, `repository/HealthCacheRepository.kt`, `repository/SyncStateStores.kt` -- Add SQLite <=3.22-safe queries (`insertIgnore`, overlapping range, provenance `GROUP BY`, range deletes), read-only provenance API, and `AppStateSyncStore` over `app_state.db` `user_settings` (v1 schemas unchanged) -- Enforces `AD-3`, `E01-REQ-12`, `E01-REQ-13b`, `E01-REQ-14`.
- [x] `core/healthdata/.../cache/RecordPayloadCodec.kt`, `sync/SyncModels.kt`, `sync/HealthRecordMapper.kt`, `sync/HealthConnectSyncDataSource.kt` -- Define versioned payload DTOs, `SyncDataSource` seam, public-getter mapper for all 42 `*Record` types, and guarded `HealthConnectClient` adapter (zero write APIs) -- Enforces `AD-6`, `INV-2`.
- [x] `core/healthdata/.../sync/HeartRateMinuteRollup.kt`, `sync/AggregateCacheCoordinator.kt`, `sync/DeltaSyncEngine.kt` -- Build local HR minute rollups, whole-day `aggregate()` caching + invalidations, token-first `Changes` engine with same-page overlap, expired-cursor fallback, visibility gate, withheld-route re-read, and add-only sweep -- Enforces `E01-REQ-05`, `E01-REQ-07`–`E01-REQ-13b`.
- [x] `app/build.gradle.kts`, `app/src/main/kotlin/.../sync/*`, `AppContainer.kt`, `HealthPlusPlusApp.kt`, `MainActivity.kt` -- Wire `WorkManager` (`HealthSyncWorker`, `WorkManagerSyncTrigger`), foreground activity tracker, shared guard, and `DeltaSyncEngine` in `AppContainer` -- Replaces `NoOpSyncTrigger` per `E01-REQ-16`, `E01-REQ-10`, `E01-REQ-13`.
- [x] `app/src/main/kotlin/.../diagnostics/SyncDiagnosticsViewModel.kt`, `SyncDiagnosticsScreen.kt` (and remove unused `AppReadyPlaceholderScreen` call in `MainActivity.kt`) -- Build local Diagnostics view showing sync status, call counters, backoff state, permissions, per-type counts, and provenance with zero health values/timestamps/IDs -- Enforces `E01-REQ-14`, `INV-1`.
- [x] `core/healthdata/src/test/...` & `app/src/test/...` -- Add unit + real-SQL `BundledSQLiteDriver` JVM tests covering every I/O Matrix row (including multi-origin phone+wearable overlap aggregate check, wrapped `IllegalStateException` quota ladder, pacer spacing, partial grants, same-page overlap, expired token, background skip, HR minute rollup insert/update/delete, withheld route, add-only sweep, and redacted log/diagnostics checks) -- Verifies all requirements and `E01-REQ-15` guardrails.

**Acceptance Criteria:**
- E01-REQ-05: WHEN one or more permissions are denied or revoked, the sync engine shall persist and sync every other granted record type without crashing.
- E01-REQ-07: WHEN syncing a permission group with an existing token, the sync engine shall request the new `Changes` token before draining the previous token and persist it only after drain completes.
- E01-REQ-08: IF a `Changes` page contains one record ID in both upserts and deletions, THEN the sync engine shall retain the upserted record.
- E01-REQ-09: IF a `Changes` token expires, THEN the sync engine shall run a time-range read and persist a fresh token.
- E01-REQ-10: IF the app is not in the foreground and lacks background read grant/feature, THEN the sync engine shall skip all pulls without deleting cached rows.
- E01-REQ-11 / E01-REQ-11b: WHEN Health Connect throws rate-limit or quota errors across any cause chain, the single guard shall climb backoff `1m → 2m → 5m → 15m`, enforce concurrency cap + start-to-start pacer, and increment per-operation counters.
- E01-REQ-12 / E01-REQ-12b: WHEN multi-day data syncs, the cache shall store Health Connect whole-day `aggregate()` buckets (7-day TTL; invalidate today's `TotalCaloriesBurned` every pull and BMR/weight/height spans on change) and compute `heart_rate_minutes` locally without calling Health Connect.
- E01-REQ-13 / E01-REQ-13b: WHEN the app enters the foreground, the sync engine shall re-read withheld `ExerciseRoute` sessions (capped per visit); WHEN the 24h sweep window elapses, it shall run an add-only `INSERT OR IGNORE` sweep without deleting rows.
- E01-REQ-14 / INV-1 / INV-2 / INV-4: WHEN Diagnostics is opened after a sync run, it shall display per-type counts, origin/device provenance, permission states, and guard call counters while logs contain zero health values, record timestamps, names, or IDs.

## Implementation Notes

- Implemented the single process-wide `HealthConnectGuard`, 42-type public-getter record mapper, read-only `Changes` delta sync engine, whole-day `aggregate()` cache, local per-minute heart rate rollups, foreground withheld-route re-reads, periodic 24h add-only import sweep, `WorkManager` scheduling, and privacy-safe local `SyncDiagnosticsScreen` without bumping either Room schema beyond v1 (`core/healthdata/schemas/**/1.json` untouched).
- Pass 1 `quick` review filed 20 findings (3 high, 14 medium, 3 low): applied 19 patches directly (including switching aggregate invalidation to `UPDATE ... SET expires_epoch_ms = 0` with post-success empty-day cleanup, atomic guard persistence + post-pacer backoff re-check, per-metric aggregate fallback, narrowed partial-group token persistence, transactional HR rollup recomputation, clock-rollback clamping, `ChangesTokenExpired` handling, repeating-token guard, dark/AMOLED pill contrast, ticking backoff countdown, `Result.retry()` for one-shot workers, and overlapping raw-row aggregate test coverage) and deferred 1 pre-existing S1 `HealthPermissionGateway.probeFeatures()` contract item to `../../../deferred-work.md`.
- Final verification passed via cached Gradle `9.6.0` + Android Studio JBR (JDK 25): `:core:insights:test` (2/2), `:core:healthdata:testDebugUnitTest` (31/31), `:app:testDebugUnitTest` (17/17; 50/50 total), `:app:lintDebug`, `:app:assembleRelease`, and `./scripts/verify_release_manifest.sh` (`0 network/wifi, 42 READ_* HC permissions, rationale + alias present, allowBackup=false`).
- Manual Samsung One UI HITL verification (partial permission denial with `ActivityIntensityRecord`, multi-hour/overnight background interval quota soak, and `adb logcat` inspection) remains pending on device.

## Plan Change Log

## Review Triage Log

Pass 1 (`quick`, 2026-12-20): high=3, medium=14, low=3, false=0, maybe-false=0.

| Finding | Verdict | Route | Evidence |
| --- | --- | --- | --- |
| `HealthConnectGuard.kt:208-257` — `stateStore.save(persisted)` outside `stateMutex.withLock` | high | patch | Both `onCallSuccess` and `onCallFailure` release `stateMutex` before saving, letting two concurrent calls overwrite a newer `RateLimited` backoff snapshot with an older success snapshot. |
| `HealthConnectGuard.kt:155-166` — missing `isCurrentlyBackedOff()` re-check after `paceCallStart()` | high | patch | A second permit holder waiting inside `sleeper(waitMs)` proceeds to increment `callCounts` and invoke `block()` even after the first call activated backoff. |
| `HealthPermissionGateway.kt:106-129` — `probeFeatures()` discards `HealthDataResult.Failure` and returns all `false` | medium | defer | Pre-existing S1 `HealthPermissionGateway.probeFeatures(): Map<HealthFeatureFlag, Boolean>` contract already returned all-false on failure (`RateLimited` is caught by the follow-up `getGrantedPermissions()` short-circuit in `DeltaSyncEngine`, leaving transient non-rate-limit errors). Fixing cleanly requires changing the S1 public interface. |
| `HealthPermissionGateway.kt:116-121`, `HealthDataError.kt:73-94,100-116` — `isRateLimitThrowable` skips `SecurityException` nodes | medium | patch | Outer quota text wrapping a `SecurityException` makes `guard.isRateLimitError(t)` return `true`, rethrowing out of the flag loop so `guard.execute` classifies it as `PermissionDenied` and collapses all flags to `false`. |
| `DeltaSyncEngine.kt:512-520`, `HealthDataError.kt:33-35` — `ChangesTokenExpired` never matched in `drainChanges()` | low | patch | `drainChanges()` maps every `Failure` to `DrainResult.Failed` without matching `HealthDataError.ChangesTokenExpired` to `DrainResult.Expired`. |
| `DeltaSyncEngine.kt:294-305`, `HealthConnectSyncDataSource.kt:127-130` — `fallbackStart == now` breaks `TimeRangeFilter.between` | medium | patch | Clock rollback past `earliestLastSync - overlap` yields `fallbackStart == now`, violating `TimeRangeFilter.between`'s strict `startTime.isBefore(endTime)` requirement. |
| `AggregateCacheCoordinator.kt:139-182`, `DeltaSyncEngine.kt:405-438` — invalidated past-day buckets permanently lost on failure/rate-limit | high | patch | `applyInvalidations()` deletes past-day rows before `refreshBuckets()` runs, so any failed/rate-limited refresh drops those dates from `existingBuckets` with nothing re-queuing them on subsequent syncs. |
| `HealthConnectSyncDataSource.kt:167-182` — `aggregateDay()` batches all metrics in one call and ignores `startEpochMs`/`endEpochMs`/`zoneId` | medium | patch | One revoked/unsupported metric fails the entire day's aggregate call, and `startEpochMs`/`endEpochMs`/`zoneId` are ignored in favor of `LocalDate.parse(...).atStartOfDay()`. |
| `AggregateCacheCoordinator.kt:230-247` — `refreshBuckets()` keeps issuing failing calls on persistent `PermissionDenied` | medium | patch | Loop only returns early on `RateLimited`, wasting up to `historyBackfillDays` guarded `AGGREGATE` calls when permission is revoked. |
| `DeltaSyncEngine.kt:226-244` — partial group `PermissionDenied` fallback omits saving a `Changes` token for surviving types | medium | patch | After `backfillTypes()`, `continue` skips acquiring/persisting a token and `tokenTypes` for `succeededTypes`, forcing full re-backfills on every future sync. |
| `DeltaSyncEngine.kt:265-270` — `previousTokenTypes == null` defaults `newlyGranted` to `emptySet()` | medium | patch | Missing `sync_token_types:<area>` in `app_state.db` while a token exists silently skips backfill for newly granted types lacking `backfilledFromEpochMs`. |
| `DeltaSyncEngine.kt:286-292` — stale `type_state.record_count` when `drainChanges()` succeeds but `newlyGranted` backfill fails | medium | patch | Skipping `markTypeSynced()` for `areaTypes - newlyGranted` leaves `type_state.record_count` (preferred by Diagnostics) out of sync with committed `record_entries`. |
| `DeltaSyncEngine.kt:555-558` — `drainChanges()` omits empty/repeating `nextChangesToken` guard | medium | patch | When `hasMore == true`, an empty or repeating token causes an unbounded loop and quota drain. |
| `HeartRateMinuteRollup.kt:47-55` — `deleteInRange` and `replaceAll` run outside a transaction | medium | patch | Concurrent readers or process death between delete and insert observe missing `heart_rate_minutes` rows; wrap call in `transactionRunner.runInTransaction`. |
| `SyncDiagnosticsViewModel.kt:132-136,147-158,214-215,233-234` — frozen backoff countdown on `Refresh` | medium | patch | `MutableStateFlow<List<ProvenanceSummary>>` conflates equal lists, so `Refresh` never re-evaluates `backoffRemainingSeconds` or clears an expired `BACKED OFF` pill. |
| `SyncDiagnosticsViewModel.kt:229` — `lastSyncErrorCode` falls back to `guard.lastErrorCode` on clean `COMPLETED` sync | low | patch | Absorbed withheld-route `PermissionDenied` leaks into `Last code:` on an otherwise clean completed sync with `outcome.errorCode == null`. |
| `SyncDiagnosticsScreen.kt:135-142,295-303` — dark `onPrimary` text on dark `HealthStatusColors` pills in Dark/AMOLED themes | medium | patch | Dark theme `onPrimary` tokens (`#163800`, `#00324D`, `#4D1E08`, `#361951`) render dark text on dark semantic pill backgrounds (`#BA1A1A`, `#2E7D32`, `#D97706`). |
| `AggregateAndHeartRateRollupTest.kt:41-83` — multi-origin overlap test omits overlapping raw `record_entries` | medium | patch | Test asserts `6_200L` from fake aggregate response without inserting overlapping `com.phone`/`com.watch` `STEPS` rows summing to `9_000L` into `record_entries`. |
| `CacheDaos.kt:98-99` — `RecordEntryDao.getCachedTimeBounds()` / `TimeBoundsTuple` unused | low | patch | Zero callers in `src/main` or `src/test` across the repo. |
| `HealthSyncWorker.kt:29-40` — `SyncRunResult.RateLimited` returns `Result.success()` | medium | patch | Drops explicit one-shot sync requests (`MANUAL_REFRESH`, `APP_OPEN`, `ONBOARDING_COMPLETE`, `WIDGET_REFRESH`) during backoff instead of returning `Result.retry()`. |

## Design Notes

- **Zero Room schema bump:** Existing `health_cache.db` and `app_state.db` v1 tables cover every column needed. Persisted guard counters, backoff state, granted-type sets per token area, and sweep timestamp live in `app_state.db` `user_settings` (`AD-3`).
- **Default sync tunables (`SyncConfig`):** `periodicIntervalMinutes = 30L`, `minCallSpacingMs = 150L`, `maxConcurrency = 2`, `defaultBackfillDays = 30`, `historyBackfillDays = 90`, `aggregateTtlMs = 7d`, `withheldRouteRetryLimit = 20`, `unloggedSweepIntervalMs = 24h`, `unloggedSweepLookbackDays = 7`, `backoffScheduleMs = [60_000, 120_000, 300_000, 900_000]`.
- **Safe `Changes` drain order:**
  ```kotlin
  val freshToken = dataSource.getChangesToken(activeTypes) // fetch BEFORE drain
  val drainResult = drainChanges(previousToken, activeTypes) // keep ID if in upserts & deletes
  if (drainResult is DrainResult.Expired) backfillRange(activeTypes, fallbackStart, now)
  if (drainResult.succeeded) tokenDao.replace(ChangeTokenEntity(area, freshToken, now, now))
  ```
- **API 34+ rate-limit check:** Keep `android.health.connect.HealthConnectException.ERROR_RATE_LIMIT_EXCEEDED` behind an injected `platformRateLimitCheck: (Throwable) -> Boolean` lambda so JVM unit tests run with `unitTests.isReturnDefaultValues = false` without stub crashes.
- **Avoid guardrail false positives:** Never name methods or variables `deleteRecords`, `insertRecords`, or `updateRecords` (`ArchitectureGuardrailsTest`).
- **Plain `CoroutineWorker`:** `HealthSyncWorker` never uses `setForeground` or expedited flags; `WorkManagerSyncTrigger` uses `ExistingPeriodicWorkPolicy.KEEP` and `ExistingWorkPolicy.KEEP` (or `REPLACE` for `MANUAL_REFRESH`).

## Verification

**Commands:**
- `./gradlew :core:insights:test :core:healthdata:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug` (or `gradle` 9.6.0 / Android Studio Gradle Sync if `gradlew` not yet generated) -- expected: all unit tests, Room SQLite tests, architecture guardrails, and lint pass.
- `./gradlew :app:assembleRelease` -- expected: R8-minified APK builds cleanly.
- `./scripts/verify_release_manifest.sh app/build/outputs/apk/release/app-release.apk` (or `app-release-unsigned.apk`) -- expected: exit 0; zero network/wifi/`WRITE_*` permissions; rationale handlers preserved.

**Manual checks (HITL on Samsung One UI — Story 1.2):**
- Leave one permission denied (e.g., Sleep) and trigger sync; verify granted types (including `ActivityIntensityRecord` when supported) sync cleanly and Sleep reports denied state with zero crash.
- Keep app installed across a background interval (few hours or overnight); inspect Diagnostics per-type counts, source provenance, call counter totals, and any rate-limit backoff notes for `OQ-1` and `E02`.
- Verify `adb logcat` filtered to `healthplusplus` contains zero health values, record timestamps, names, or record IDs.
