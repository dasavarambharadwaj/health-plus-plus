---
id: 2
type: story
title: "Sync granted Health Connect records into health_cache.db and verify quotas"
parent: epic-health-connect-sync-and-obtainium
covers: [E01-REQ-05, E01-REQ-07, E01-REQ-08, E01-REQ-09, E01-REQ-10, E01-REQ-11, E01-REQ-12, E01-REQ-13, E01-REQ-14]
okrs: []
invariants: [INV-1, INV-2, INV-4]
context:
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
  - _bmad-output/health-connect-data-catalog.md
  - _bmad-output/research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md
after: [1]
refined: true
hitl: true
risk: high
---

# Sync granted Health Connect records into health_cache.db and verify quotas

## Description

Implement the single Health Connect rate-limit guard, read-only `Changes` delta sync engine, whole-day aggregate cache, per-minute heart rate rollups, and local diagnostics screen inside `health_cache.db`. The author runs the synced build on Samsung One UI across partial permissions and background intervals to confirm quota stability for `E03`, `E02`, and `E04`–`E10`.

## Requirements

- **E01-REQ-05 — Partial permission sync:** IF a user denies or revokes specific Health Connect permissions, THEN the sync engine shall still sync every granted record type.
- **E01-REQ-07 — Safe cursor ordering:** WHEN syncing a permission group, the sync engine shall fetch a new `Changes` token before draining the previous token.
- **E01-REQ-08 — Same-page delete-and-upsert:** IF a `Changes` page contains one record ID in both upserts and deletions, THEN the sync engine shall keep the record.
- **E01-REQ-09 — Expired cursor fallback:** IF a `Changes` token expires, THEN the sync engine shall run a time-range read and persist a fresh token.
- **E01-REQ-10 — Background visibility gate:** IF the app lacks foreground state and background read grant, THEN the sync engine shall skip pulls without deleting cached rows.
- **E01-REQ-11 — Single rate-limit guard:** WHEN Health Connect throws rate-limit or quota errors across any cause chain, the guard shall apply one climbing backoff (1m, 2m, 5m, 15m).
- **E01-REQ-11b — Concurrency and pacing:** The client guard shall enforce a shared concurrency cap, call pacer, and per-operation counter across all Health Connect calls.
- **E01-REQ-12 — Whole-day aggregate cache:** The cache shall store Health Connect whole-day `aggregate()` buckets with a weekly TTL and invalidate today's `TotalCaloriesBurned` plus BMR/weight/height spans.
- **E01-REQ-12b — Heart rate minute rollups:** The cache shall compute per-minute heart rate rollups directly from cached heart rate records without calling Health Connect.
- **E01-REQ-13 — Withheld route re-read:** WHEN the app enters the foreground, the sync engine shall re-read workouts whose `ExerciseRoute` was previously withheld.
- **E01-REQ-13b — Unlogged import sweep:** The sync engine shall run a periodic add-only sweep capturing Health Connect records omitted from `Changes` logs.
- **E01-REQ-14 (OQ-1) — Diagnostics view and redacted logs:** The diagnostics screen shall show per-type counts, provenance, permissions, and call counters while omitting health values from logs.

## Invariants & Boundaries

- Binding invariants: `INV-1` (zero network privacy), `INV-2` (strict Health Connect read-only), `INV-4` (progressive permission resilience).
- Must not change: Store zero app-owned settings or insight outputs inside `health_cache.db` (`AD-3`); map Health Connect records via public getters only (`AD-6`).
- Scope handoff: Expose `WorkManager` periodic sync triggers, change-notification flow, permission-state stream, and read-only repositories to `E03`, `E02`, and `E04`–`E10`.

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| E01-REQ-05 | Sleep permission denied; Steps granted | Steps sync and persist; Sleep reports denied state with zero crash | Unit test + phone check (`hitl`) |
| E01-REQ-07 / 08 / 09 | Mock `Changes` stream (new token, overlap ID, expired token) | Fresh token saved; overlapped ID kept; expired token triggers time-range read | Automated JVM unit test |
| E01-REQ-10 | Background trigger with no background grant | Pull skips; existing cached rows remain intact | Automated JVM unit test |
| E01-REQ-11 / 11b | Wrapped `IllegalStateException` with quota error | Backoff climbs 1m → 2m → 5m → 15m; call counter increments; pacer spaces starts | Automated JVM unit test |
| E01-REQ-12 / 12b | Multi-day steps/calories and 1 Hz HR fixture | Whole-day buckets cached and invalidated per rule; minute rollups match raw samples | Automated Room SQLite JVM test |
| E01-REQ-13 / 13b | Withheld workout route and unlogged import fixture | Foreground visit populates route; add-only sweep inserts missing record without deletions | Automated JVM unit test |
| E01-REQ-14 | Sync run on Samsung One UI across background interval | Diagnostics lists counts, provenance, permissions, and call counts; logcat holds zero values | Physical-phone soak (`hitl`) |

Verify: On the author's Samsung One UI phone, leave one permission denied, sync granted types (including `ActivityIntensityRecord` when available), inspect diagnostics counts and provenance after a background interval, and record any quota errors observed.

## References

- parent — `_bmad-output/initiative-local-health-connect/tickets/epic-health-connect-sync-and-obtainium/epic-health-connect-sync-and-obtainium.md`, section Requirements
- architecture — `_bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md`, `AD-3`, `AD-6`, `AD-7`, Consistency conventions
- companion — `_bmad-output/health-connect-data-catalog.md`, section 1–9
- research — `_bmad-output/research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md`, section 3–4

## Notes

- High-risk extra check: Run a multi-origin unit test where phone and wearable records overlap the same day and confirm daily step and active-calorie totals come from Health Connect's deduplicated `aggregate()` bucket rather than summing raw rows.
- HITL steps: (1) Leave one permission denied and trigger sync; (2) leave app running across a background interval (few hours or overnight); (3) capture diagnostics counts, call counter total, and any rate-limit refusal notes for `OQ-1` and `E02` validation.
- S1 scaffold ready (no local JDK/git): swap AppContainer NoOpSyncTrigger with WorkManager delta sync, keep HealthCacheDatabase/AppStateDatabase migrations explicit, and commit Android Studio-generated gradlew/gradle-wrapper.jar + core/healthdata/schemas/**/1.json.
