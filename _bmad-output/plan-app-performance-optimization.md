---
title: 'Batch SQLite range queries, single HR-minute fetch, in-memory caching, and IO dispatch optimization'
type: refactor
ticket: ''
created: '2026-12-26'
status: built
baseline_revision: '710fbe6bfb591b604e105fe464ea3e4cf5ae9d2d'
route: full
route_source: auto
risk: medium
review: quick
review_source: pinned
lenses_ran: [quick]
review_loop_iteration: 0
followup_review_recommended: true
context:
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
warnings: []
deferred: []
---

<intent-contract>

## Intent

**Problem:** Compared to Google Health, `health ++` feels dramatically slower on cold launch, tab switches, chart switches (`D/W/M/3M/Y`), and `You` settings edits because it executes ~150–365+ sequential single-day SQLite queries, fetches `heart_rate_minutes` 60+ separate times in a loop, lacks in-memory caching, runs `InsightEvaluationCoordinator.evaluate()` on `dispatchers.default` from root `HealthNavHost` on every profile edit, lacks a composite `(type_code, end_time_epoch_ms, start_time_epoch_ms)` index for `findOverlappingByType`, and re-scans `Explore` provenance on every `type_state` emission.

**Approach:** Replace N+1 aggregate bucket queries with one batched SQL range query (`getAggregateBucketsInRange`), fetch `heart_rate_minutes` once per evaluation spanning 42 days and slice in memory, move root evaluation onto `dispatchers.io`, decouple rough-estimate profile tweaks from full re-evaluation, add lightweight L1 in-memory caches in `InsightEvaluationCoordinator` and `TimeSeriesLoader` invalidated on data/sync changes, add a non-destructive `health_cache.db` v1→v2 composite index migration, and skip redundant `Explore` provenance scans when record counts/last sync timestamps are unchanged.

## Boundaries & Constraints

**Always:**
- Preserve `INV-1` (zero network permission), `INV-2` (strict read-only Health Connect), `INV-3` (exact same cited calculations & non-diagnostic copy), and `INV-4` (exact same permission gating & graceful degradation).
- Keep all SQLite DDL/DML compatible with SQLite `<=3.22` and never use `fallbackToDestructiveMigration` (`health_cache.db` v1→v2 must use an explicit `MIGRATION_1_2`).
- Keep computed metric values, rounding, and UI behavior identical to `v0.9.0`.

**Never:**
- No Baseline Profile Gradle module or macrobenchmark setup in this change.
- No changes to Health Connect sync logic, permissions, manifest, or `:core:insights` math rules.
- No destructive Room migrations or breaking changes to `HealthCacheRepository` test fakes (provide a safe default fallback on the interface).

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|---|---|---|---|---|
| PERF-01 | Batched aggregate buckets range query | `getAggregateBucketsInRange("steps", "2026-11-20", "2026-12-26")` | Returns all matching rows in 1 SQL query ordered by `local_date ASC` | Empty list if none; no throw |
| PERF-02 | Single 42d HR-minutes fetch & in-memory slicing | 30 sleep nights + 10 workouts over 42 days | Exactly 1 `getHeartRateMinutes` call; identical `NocturnalHrDip` and `FitnessFatigue` results | Empty list when HR denied/empty |
| PERF-03 | `You` rough-estimate toggle/waist/HUNT change | `userProfile` changes only `showRoughEstimates`, `waistCircumferenceCm`, or `huntActivityIndex` | Reuses cached core `Epic2InsightSnapshot` and recomputes only HUNT/Uth without re-querying HR/sleep/steps | Falls back cleanly when base snapshot is null |
| PERF-04 | `TimeSeriesLoader` repeat loads & `Y` chart | Opening `Sleep`/`Vitals`/`HeartRate` or `Y` (365d) range | Uses 1 batched bucket query for `Y` (0 per-day queries) and serves repeat identical calls from in-memory cache until invalidated | Cache cleared cleanly on `invalidateCache()` / sync |
| PERF-05 | `health_cache.db` v1 → v2 migration | Existing v1 schema with rows in all 5 tables | `MIGRATION_1_2` creates `idx_record_entries_type_end_start` preserving 100% of rows | Verified on real SQLite in `RoomSchemaSqliteTest` |
| PERF-06 | `ExploreViewModel` unchanged type states | `type_state` emits with identical `(typeCode, recordCount, lastSyncEpochMs)` | Skips redundant `getLatestRecordPerType` + `getProvenanceCounts` queries while still updating permission gating | Permission change or count/sync change forces fresh read |

</intent-contract>

## Code Map

- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/cache/CacheEntities.kt` -- Add composite index `idx_record_entries_type_end_start` on `RecordEntryEntity(type_code, end_time_epoch_ms, start_time_epoch_ms)`.
- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/cache/CacheDaos.kt` -- Add `AggregateBucketDao.findInDateRange(metricType, startDate, endDate)`.
- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/cache/HealthCacheDatabase.kt` -- Bump `version = 1` → `2`, add explicit non-destructive `MIGRATION_1_2` (`CREATE INDEX IF NOT EXISTS ...`).
- `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/repository/HealthCacheRepository.kt` -- Add `getAggregateBucketsInRange` with safe default loop fallback on interface and single SQL range override on `RoomHealthCacheRepository`.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/insights/InsightEvaluationCoordinator.kt` -- Batch steps/kcal bucket reads, fetch `heart_rate_minutes` once for 42 days and slice in memory for sleep waterfall / nocturnal HR dip / TRIMP, and expose `recomputeRoughEstimatesOnly(base, profile)`.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/TodayDataLoader.kt` -- Replace 14 sequential `getAggregateBucket` date-ribbon calls with 2 batched range calls.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/charts/TimeSeriesLoader.kt` -- Replace per-day `loadAggregateValueForDate` loops in `aggregateByLocalDate` with 1 batched `getAggregateBucketsInRange` map lookup; add bounded in-memory cache with `invalidateCache()`.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/navigation/HealthNavHost.kt` -- Move `insightCoordinator.evaluate` onto `dispatchers.io`, cache last snapshot by `(syncVersion, permSignature, coreProfileKey)` so rough-estimate tweaks call `recomputeRoughEstimatesOnly`, and call `timeSeriesLoader.invalidateCache()` on sync/permission changes.
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/explore/ExploreViewModel.kt` -- Skip redundant `getLatestRecordPerType` + `getProvenanceCounts` scans when `grantedTypes` and `(typeCode, recordCount, lastSyncEpochMs)` fingerprint haven't changed (unless explicit `refresh()`).
- `core/healthdata/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/RoomSchemaSqliteTest.kt` -- Update expected `health_cache.db` schema to v2, verify `MIGRATION_1_2` preserves all rows and creates index.
- `app/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/TimeSeriesLoaderTest.kt` -- Verify batched range lookup, cache hit/invalidation, and unchanged math.

## Tasks & Acceptance

**Execution:**
- [x] `core/healthdata/.../cache/{CacheEntities,CacheDaos,HealthCacheDatabase}.kt` and `repository/HealthCacheRepository.kt` -- Add `findInDateRange`, `getAggregateBucketsInRange`, and `health_cache.db` `v1→v2` index `MIGRATION_1_2` -- eliminates N+1 single-day bucket queries and unindexed overlap scans without breaking existing fakes.
- [x] `app/.../features/insights/InsightEvaluationCoordinator.kt` -- Batch bucket reads, fetch `heart_rate_minutes` once for the 42-day span and slice in memory, and add `recomputeRoughEstimatesOnly` helper -- drops root evaluation from ~150+ queries to ~20.
- [x] `app/.../features/today/TodayDataLoader.kt` -- Batch the 7-day date ribbon bucket existence checks into 2 range queries -- cuts 14 queries to 2 on every `Today` load.
- [x] `app/.../features/charts/TimeSeriesLoader.kt` -- Batch aggregate bucket reads in `aggregateByLocalDate` and add a lightweight thread-safe in-memory cache + `invalidateCache()` -- eliminates up to 365 sequential queries on `Y` charts and makes repeat opens instant.
- [x] `app/.../navigation/HealthNavHost.kt` -- Run `evaluate()` on `dispatchers.io`, split rough-estimate profile updates to `recomputeRoughEstimatesOnly`, and invalidate `TimeSeriesLoader` cache on sync/permission change -- prevents UI/CPU starvation and eliminates full recomputation on `You` edits.
- [x] `app/.../features/explore/ExploreViewModel.kt` -- Memoize latest/provenance snapshot by `(grantedTypes, typeStateFingerprint, refreshTick)` -- stops redundant full-table `GROUP BY` scans on unchanged sync emissions.
- [x] `core/healthdata/src/test/.../RoomSchemaSqliteTest.kt`, `app/src/test/.../TimeSeriesLoaderTest.kt`, and a focused unit test verifying single HR-minutes fetch & rough-estimate reuse in `InsightEvaluationCoordinator` -- proves all I/O matrix cases (`PERF-01`–`PERF-06`).

**Acceptance Criteria:**
- PERF-01: WHEN `RoomHealthCacheRepository.getAggregateBucketsInRange` is called for any date span, the system shall return matching buckets in ascending `local_date` order via a single SQL query.
- PERF-02: WHEN `InsightEvaluationCoordinator.evaluate` runs with 30+ sleep nights and multiple workouts, the system shall call `getHeartRateMinutes` at most once and produce identical dip/TRIMP/CTL/ATL/TSB values.
- PERF-03: WHEN only `showRoughEstimates`, `waistCircumferenceCm`, or `huntActivityIndex` changes, the system shall reuse the cached base snapshot instead of re-querying Room.
- PERF-04: WHEN `TimeSeriesLoader` loads a `Y` (365-day) range or repeats an identical request before cache invalidation, the system shall batch bucket reads into 1 query and serve repeat requests from memory.
- PERF-05: WHEN an existing `health_cache.db` v1 database migrates to v2 via `MIGRATION_1_2`, the system shall preserve all rows and expose `idx_record_entries_type_end_start`.
- PERF-06: WHEN `type_state` emits without changing granted types, counts, or sync timestamps, `ExploreViewModel` shall skip re-querying latest records and provenance.

## Implementation Notes

- Baseline commit: `710fbe6bfb591b604e105fe464ea3e4cf5ae9d2d`.
- Implemented via fresh subagent (`496ef6f1-31ff-48d4-b2f3-b9e9ace918a1`) and patched in-place after Quick review.
- `HealthCacheDatabase/2.json` exported via KSP and matches `MIGRATION_1_2_SQL`.
- All 6 I/O matrix cases (`PERF-01`–`PERF-06`) verified by automated tests.

## Plan Change Log

## Review Triage Log

### 2026-12-26 — Review pass
- verdicts: 5 findings — high 0, medium 3, low 2, false 0, maybe-false 0
- findings:
  - `[medium]` `[patch]` `TimeSeriesLoader.kt`: `invalidateCache()` lacked a generation/epoch counter checked on write, letting in-flight loads repopulate stale cache entries — added `cacheEpoch` incremented inside `synchronized(cacheLock)` and validated in `putCached`.
  - `[medium]` `[patch]` `TimeSeriesLoader.kt`: `runCatching` swallowed `CancellationException` and transient DB errors while `putCached` ran unconditionally — added `safeRepoRead` rethrowing `CancellationException`, tracked `hadError`, and skipped caching when errored or inactive.
  - `[medium]` `[patch]` `TimeSeriesLoader.kt`: Cache lookups happened before `permissionMap()` and omitted permission state from keys — moved `permissionMap()` ahead of cache lookup, included primary and secondary permission signatures in keys, and skipped caching when `perms` is empty.
  - `[low]` `[patch]` `HealthNavHost.kt`: `InsightCacheKey` omitted current local date (`referenceDate`) — added `localDate` from `Instant.ofEpochMilli(clockEpochMs()).atZone(zoneId).toLocalDate()`.
  - `[low]` `[patch]` `RoomSchemaSqliteTest.kt`: `expectedIndices` in `cacheSchemaV1MigratesToV2PreservingAllRowsOnRealSqlite` was populated without asserting equality — added `readIndexNames` and `assertEquals(expectedIndexNames, migratedIndexNames)`.

## Design Notes

- Keep `getAggregateBucketsInRange` on `HealthCacheRepository` with a default loop fallback so existing test fakes (`FakeHealthCacheRepository` in `TodayTestFakes.kt` etc.) compile untouched while `RoomHealthCacheRepository` executes one indexed range query.
- In `InsightEvaluationCoordinator`, keep the single 42-day HR-minute slice using `binarySearch`/filter by `epochMinute` after collapsing once with `TimeSeriesLoader.collapseHeartRateMinutes`. Store `latestRhrBpm: Double? = null` and `hasSyncedVo2Max: Boolean = false` on `Epic2InsightSnapshot` so `recomputeRoughEstimatesOnly(base, profile)` recomputes HUNT/Uth purely in memory with zero DB reads. Note that `evaluate()` must not cache mutable state across callers itself — `HealthNavHost` tracks `(syncVersion, permSignature, coreProfileKey)` and calls `recomputeRoughEstimatesOnly(cached, profile)`.
- `TimeSeriesLoader` uses a synchronized `LinkedHashMap` (max 32 entries) cleared by `invalidateCache()`.

## Verification

**Commands:**
- `gradle :core:insights:test :core:healthdata:testDebugUnitTest :app:testDebugUnitTest --no-daemon` -- expected: all unit, migration, Compose, and guardrail tests pass.
- `gradle :app:lintDebug :app:assembleRelease --no-daemon` -- expected: clean lint and R8 release build.
- `./scripts/verify_release_manifest.sh` -- expected: `PASS: Release manifest verified`.

## Auto Run Result

- Status: built
- Summary: Eliminated N+1 single-day aggregate bucket loops, replaced 60+ `heart_rate_minutes` queries with a single 42-day batched fetch and in-memory binary-search slicing, moved root `InsightEvaluationCoordinator.evaluate()` onto `dispatchers.io`, decoupled rough-estimate profile edits via zero-DB `recomputeRoughEstimatesOnly`, added epoch-guarded permission-keyed LRU caching in `TimeSeriesLoader`, memoized `ExploreViewModel` provenance/latest scans by `(refreshTick, grantedTypes, typeStateFingerprint)`, and added non-destructive `health_cache.db` v1→v2 composite index `MIGRATION_1_2`.
- Files changed:
  - `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/cache/CacheEntities.kt` — added `idx_record_entries_type_end_start` composite index.
  - `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/cache/CacheDaos.kt` — added `AggregateBucketDao.findInDateRange`.
  - `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/cache/HealthCacheDatabase.kt` — bumped version 1→2 with non-destructive `MIGRATION_1_2`.
  - `core/healthdata/schemas/io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HealthCacheDatabase/2.json` — exported Room v2 schema.
  - `core/healthdata/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/repository/HealthCacheRepository.kt` — added `getAggregateBucketsInRange` (default fallback + SQL range override).
  - `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/insights/InsightEvaluationCoordinator.kt` — batched buckets, single HR-minutes fetch + binary-search slicing, `latestRhrBpm`/`hasSyncedVo2Max`, and `recomputeRoughEstimatesOnly`.
  - `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/today/TodayDataLoader.kt` — batched 7-day date ribbon into 2 range queries.
  - `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/charts/TimeSeriesLoader.kt` — batched range lookups + epoch-guarded, cancellation-safe, permission-keyed LRU cache.
  - `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/navigation/HealthNavHost.kt` — moved evaluation to `dispatchers.io`, date-aware `InsightCacheKey`, rough-estimate fast path, and cache invalidation.
  - `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/explore/ExploreViewModel.kt` — fingerprint memoization for latest/provenance queries.
  - `core/healthdata/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/RoomSchemaSqliteTest.kt` — v1→v2 migration test, index-set assertion, query-plan checks, and `PERF-01` test.
  - `core/healthdata/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/healthdata/SqliteTestCache.kt` — v2 schema and `findInDateRange`.
  - `app/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/TimeSeriesLoaderTest.kt` — `PERF-04`, stale in-flight invalidation, and permission-key isolation tests.
  - `app/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/PerformanceOptimizationTest.kt` — `PERF-02`, `PERF-03`, `PERF-06`, HR-denied gating, and date-ribbon batching tests.
- Review findings breakdown: 5 total — 5 patched (0 high, 3 medium, 2 low), 0 deferred, 0 rejected.
- Follow-up review recommendation: `true` (3 `medium` entries patched on first pass: async race between `invalidateCache()` and concurrent `TimeSeriesLoader` reads under real device sync timing, plus cancellation/error cache-skipping paths, deserve a quick follow-up check if desired).
- Verification performed:
  - `gradle :core:insights:test :core:healthdata:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug :app:assembleRelease --no-daemon`: `BUILD SUCCESSFUL` (166/166 tests: `:core:insights` 45/45, `:core:healthdata` 38/38, `:app` 83/83; 0 failures/errors; lint and R8 minified release APK green).
  - `./scripts/verify_release_manifest.sh`: `PASS: Release manifest verified (0 network/wifi, 42 READ_* HC permissions, rationale + alias present, allowBackup=false).`
- Residual risks:
  - On-device real-world latency/jank profiling on Samsung One UI (and optional custom Baseline Profile) has not been executed yet.
  - Unanalyzed empty SQLite tables may still pick `idx_record_entries_type_start` over `idx_record_entries_type_end_start` when `ORDER BY start_time_epoch_ms ASC` is present.
  - Not yet pushed or released to Obtainium (per workflow rule: commit only, do not push).
