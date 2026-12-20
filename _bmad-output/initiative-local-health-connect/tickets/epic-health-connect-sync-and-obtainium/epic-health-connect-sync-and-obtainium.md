---
type: epic
title: "Health Connect Sync Engine & Obtainium Release"
parent: initiative-local-health-connect
covers: [CAP-1]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-4]
sources:
  - _bmad-output/initiative-local-health-connect/initiative-local-health-connect.md
  - _bmad-output/prd-local-health-connect/prd-local-health-connect.md
  - _bmad-output/research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md
  - _bmad-output/health-connect-data-catalog.md
companions:
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
after: []
refined: true
status: done
risk: high
---

# Health Connect Sync Engine & Obtainium Release

## Description

Scaffold the offline-only `health ++` 4-module Android project (`:app`, `:core:healthdata`, `:core:insights`, `:core:designsystem`), ship a signed GitHub Releases + Obtainium APK, implement Health Connect rationale/permission onboarding plus optional Samsung battery-unrestricted helper, and run a read-only `Changes` delta sync engine caching records, whole-day aggregates, and per-minute heart rate rollups into `health_cache.db` (keeping app-owned state separate in `app_state.db`). Optional experimental FHIR `MedicalResource` sync and storage remain deferred to `E09`.

## Outcome

The author installs the signed `health ++` APK via Obtainium on their latest Android Samsung One UI phone, grants Health Connect read permissions, and inspects synced local cache counts, provenance, and quota behavior for downstream epics.

## OKRs

| ID | Measure | Baseline | Passable | Good | Excellent | How Measured | Owning Stories |
| --- | --- | --- | --- | --- | --- | --- | --- |
| OQ-1 | Qualitative user review validation from initial open-source & Fitbit Air v1 users | None (pre-v1) | Deferred (`OQ-1`) | Deferred (`OQ-1`) | Deferred (`OQ-1`) | Direct qualitative feedback after Stage 1 Obtainium dogfooding | S2 |

## Invariants

- **INV-1 — Zero network privacy:** The v1 app shall declare no Android `INTERNET` permission, ensuring zero outbound network requests.
- **INV-2 — Strict Health Connect read-only:** The v1 app shall read Health Connect records without writing, modifying, or deleting records in Health Connect.
- **INV-3 — Open reputable-source derivations:** WHEN presenting a derived score or interpretation, the v1 app shall cite open research from reputable health institutions using non-diagnostic framing.
- **INV-4 — Progressive permission resilience:** IF a user denies or revokes specific Health Connect permissions, THEN the v1 app shall render all granted metrics cleanly.

## Requirements

- **E01-REQ-01 — Offline-only manifest guard:** The `health ++` manifest shall remove `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, and `android.hardware.wifi` via manifest merge rules. (`INV-1`)
- **E01-REQ-02 — Read-only Health Connect client:** The `:core:healthdata` module shall request only `READ_*` Health Connect permissions and expose zero Health Connect write APIs. (`INV-2`)
- **E01-REQ-03 — Obtainium signed release:** The GitHub Actions workflow shall build a signed `health ++` release APK and publish it to GitHub Releases for Obtainium installs.
- **E01-REQ-04 — Rationale and permission onboarding:** The app shall declare rationale handlers, request grouped read/background/history permissions (including `ActivityIntensityRecord`) after probes, and offer a Samsung battery-unrestricted helper. (`INV-4`)
- **E01-REQ-05 — Partial permission resilience:** IF a user denies or revokes specific Health Connect permissions, THEN the sync engine shall still sync all granted record types. (`INV-4`)
- **E01-REQ-06 — Separate local databases:** The app shall disable cloud backup (`allowBackup="false"`), keep Health Connect data in `health_cache.db` (excluded with `-wal`/`-shm`/`-journal` from transfer), and store app state in `app_state.db`.
- **E01-REQ-07 — Safe Changes token order:** WHEN syncing a permission group, the sync engine shall fetch a new `Changes` token before draining the previous token. (`INV-2`)
- **E01-REQ-08 — Same-page upsert and deletion:** IF a `Changes` page lists one record ID in both upserts and deletions, THEN the sync engine shall keep the record.
- **E01-REQ-09 — Expired cursor fallback:** IF a `Changes` token expires, THEN the sync engine shall run a time-range read and persist a fresh token.
- **E01-REQ-10 — Background visibility gate:** IF the app lacks foreground state and background read grant, THEN the sync engine shall skip pulls without deleting cached rows. (`INV-4`)
- **E01-REQ-11 — Single rate-limit guard:** WHEN Health Connect throws rate-limit or quota errors across any cause chain, the guard shall apply one climbing process-wide backoff, concurrency cap, and pacer.
- **E01-REQ-12 — Whole-day aggregates and HR rollups:** The cache shall store whole-day `aggregate()` buckets (weekly TTL; invalidate today's `TotalCaloriesBurned` and BMR/weight/height spans) and per-minute heart rate rollups.
- **E01-REQ-13 — Withheld routes and unlogged imports:** The sync engine shall re-read withheld `ExerciseRoute` sessions in foreground visits and run periodic add-only checks for unlogged imports.
- **E01-REQ-14 (OQ-1) — Local sync diagnostics view:** The app shall display per-type record counts, source provenance, permission state, and call counters while omitting health values from logs.
- **E01-REQ-15 — Minimal build guardrails:** The build shall run JVM layering tests, no-`runBlocking` checks, real-SQL Room migration tests, and post-R8 manifest verification (`E04` adds Glance callbacks).
- **E01-REQ-16 — Downstream sync and module contract:** The scaffold shall pre-configure `:core:insights` JVM/test setup and expose `WorkManager` sync triggers, change notifications, permission state, and read-only repositories.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Install signed `health ++` APK via Obtainium and grant Health Connect permissions (`hitl`) | `E01-REQ-01`, `E01-REQ-02`, `E01-REQ-03`, `E01-REQ-04`, `E01-REQ-06`, `E01-REQ-15`, `E01-REQ-16` | `INV-1`, `INV-2`, `INV-4` | `OQ-1` |
| **S2** | Sync granted Health Connect records into `health_cache.db` and verify real-phone quotas (`hitl`) | `E01-REQ-05`, `E01-REQ-07`, `E01-REQ-08`, `E01-REQ-09`, `E01-REQ-10`, `E01-REQ-11`, `E01-REQ-12`, `E01-REQ-13`, `E01-REQ-14` | `INV-1`, `INV-2`, `INV-4` | `OQ-1` |

## Done when

- Signed `health ++` APK installs via GitHub Releases + Obtainium on the Author's Samsung One UI phone with zero network permissions (`INV-1`, `E01-REQ-01`, `E01-REQ-03`).
- Rationale, grouped permission requests, background/history feature probes, and optional battery-unrestricted helper work offline (`INV-4`, `E01-REQ-04`).
- Read-only `Changes` delta sync populates `health_cache.db` (including `ActivityIntensityRecord`), whole-day `aggregate_buckets`, and `heart_rate_minutes` with provenance and permission state (`INV-2`, `E01-REQ-06`–`E01-REQ-13`).
- JVM layering, no-`runBlocking`, Room migration, and post-R8 verification checks pass in CI (`E01-REQ-15`).
- Physical-device smoke check records ECM permission behavior and empirical background quota observations for `OQ-1` dogfooding (`E01-REQ-14`).

## Boundaries

- Non-goal: No derived scores, rich `Today` UI (`E03`), Glance widgets (`E04`–`E06`), or `Explore`/`You` screens (`E07`–`E10`).
- Non-goal: No write outbox, tombstones, restricted-API reflection shims, `android:largeHeap`, or experimental FHIR `MedicalResource` sync (deferred to `E09`).
- Non-goal: No extra app-level biometric/PIN lock or extra Room encryption layer (normal OS lock suffices).
- Non-goal: Ignore Android Developer Verification registration for now (global rollout 2027+; revisit if enforcement blocks Obtainium).
- Touch point: Android Health Connect (`connect-client` alpha SDK, `ACTION_SHOW_PERMISSIONS_RATIONALE`, `VIEW_PERMISSION_USAGE`) — owner: `E01`.
- Touch point: GitHub Releases + Obtainium signing pipeline — owner: `E01`.

## References

- parent — `_bmad-output/initiative-local-health-connect/initiative-local-health-connect.md`, section Capabilities
- prd — `_bmad-output/prd-local-health-connect/prd-local-health-connect.md`, section Epic map (`E01`)
- architecture — `_bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md`, `AD-1`–`AD-7`, Stack & Structural seed
- research — `_bmad-output/research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md`, section 2–3
- companion — `_bmad-output/health-connect-data-catalog.md`, section 1–10

## Notes

- Decision (2026-12-19): App display name is `health ++`; Android `applicationId` and Kotlin namespace are locked to `io.github.dasavarambharadwaj.healthplusplus` (`dasavarambharadwaj` GitHub repo).
- Decision (2026-12-19): Try latest compatible Android/Kotlin/Gradle versions first (`Kotlin 2.5.x`, `AGP 9.5.x`, latest `connect-client`, `glance`, and `room`) with OpenVitals's verified versions (`Kotlin 2.4.20`, `AGP 9.4.1`, `KSP 2.3.12`) as fallback if plugin incompatibilities or runtime bugs occur.
- Decision (2026-12-19): Ignore Android Developer Verification tier for now (regional pilot only; F-Droid/Obtainium installs work on Author's latest Android Samsung One UI phone).
- Decision (2026-12-19): Map Health Connect records via public getters only (`AD-6`); no restricted-API reflection shim. Keep sync guard inside one compact coordinator (`AD-7`).
- Decision (2026-12-19): Sequencing — `S2` waits on `S1` because delta sync and diagnostics need the 4-module scaffold, DBs, manifest guards, and granted Health Connect permissions.
- Decision (2026-12-19): No epic PRD needed — `E01` contracts are fully settled by the PRD, Architecture Spine, research report, and data catalog.
- Open question: Confirm during S1/S2 physical-phone smoke check whether Enhanced Confirmation Mode gates `READ_HEALTH_DATA_IN_BACKGROUND` or `READ_HEALTH_DATA_HISTORY`, and record empirical background quota behavior (Owner: Author / `E01`).
