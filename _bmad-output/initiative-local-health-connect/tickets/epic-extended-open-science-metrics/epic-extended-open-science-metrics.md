---
type: epic
title: "Extended Open-Science Recovery, Workload & Opt-In Rough Estimates"
parent: initiative-local-health-connect
covers: [CAP-2, CAP-3, CAP-5, CAP-6]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-4]
sources:
  - _bmad-output/initiative-local-health-connect/initiative-local-health-connect.md
  - _bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/metric-rule-catalog.md
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
after: [epic-health-connect-sync-and-obtainium, epic-evidence-based-insight-engine, epic-today-home-and-basic-metrics, epic-explore-sleep-recovery-cardio, epic-explore-workouts-routes-planned, epic-you-hub-sources-routines-export]
refined: true
status: done
risk: medium
---

# Extended Open-Science Recovery, Workload & Opt-In Rough Estimates

## Description

Extend `health ++` with seven transparent, peer-reviewed metrics built on top of existing Android Health Connect records (`INV-1`–`INV-4`) — explicitly separating high-trust personal trends, descriptive training-load bookkeeping, and off-by-default rough estimates so users get deeper features without hiding scientific error margins or inventing black-box scores.

## Outcome

Users can inspect overnight HR dipping, 1-minute post-workout HR recovery trends, a validated Ru-SATED 6-pillar sleep health check, Banister TRIMP & `CTL`/`ATL`/`TSB` workload bookkeeping curves, Foster weekly monotony/strain, and — strictly behind an off-by-default toggle with explicit sample-size/error disclosures — HUNT Fitness Age and Uth HR-ratio `VO2max` estimates.

## Invariants

- **INV-1 — Zero network privacy:** All computations, self-check inputs, and rough-estimate settings run and persist 100% locally in `app_state.db` with zero `INTERNET` permission.
- **INV-2 — Strict Health Connect read-only:** Never write, edit, or delete Health Connect records (including Ru-SATED self-ratings, waist size, or exercise habit answers).
- **INV-3 — Open reputable-source derivations:** Every new rule carries verified peer-reviewed citations, non-diagnostic copy, and transparent error caveats. **Never** frame TRIMP/CTL/ATL/TSB/Monotony/Strain as injury prediction, **never** frame HR recovery as a clinical pass/fail screen, and **never** frame HUNT/Uth as DNA/cellular biological age.
- **INV-4 — Progressive permission resilience:** Missing HR samples, missing sleep sessions, missing `sRPE`, or missing optional profile inputs degrade cleanly to explicit insufficient-data states without throwing.

## Requirements

- **E12-REQ-01 — Overnight HR dip trend:** Compute nightly sleeping HR vs. daytime awake HR (`bpm` delta and `%` dip) plus 7d/30d personal baseline in `:core:insights` and surface it on `SleepRecoveryCardioScreen` / `SleepDetailScreen`. (`INV-3`, `INV-4`)
- **E12-REQ-02 — Post-workout 1-min HR recovery trend:** Compute peak-to-1-minute post-exercise HR drop (`bpm`) from continuous `HeartRateRecord` samples as a personal trend with wrist-PPG motion caveat and "stand still for 1 minute" note (no diagnostic `≤12 bpm` pass/fail label). (`INV-3`, `INV-4`)
- **E12-REQ-03 — Ru-SATED 6-pillar sleep health check:** Combine 4 objective Health Connect pillars (**R**egularity, **T**iming, **E**fficiency, **D**uration) with 2 optional local self-ratings (**S**atisfaction, Daytime **A**lertness) stored in `app_state.db`, displaying all 6 pillars openly on `SleepDetailScreen` / `SleepRecoveryCardioScreen`. (`INV-1`, `INV-2`, `INV-3`, `INV-4`)
- **E12-REQ-04 — Banister TRIMP & `CTL`/`ATL`/`TSB` bookkeeping:** Compute per-workout Banister TRIMP and daily exponentially weighted moving averages (`1 - e^(-1/tau)`, default `tauCTL = 42`, `tauATL = 7`, configurable) in `:core:insights`, labeled strictly as **"Training load bookkeeping"** (no injury-risk, race-prediction, or readiness claim). (`INV-3`, `INV-4`)
- **E12-REQ-05 — Foster weekly monotony & strain:** Extend `workouts.srpe_session_load` to compute rolling 7-day Training Monotony (`mean / SD`) and Strain (`weeklyLoad × monotony`) with safe zero-SD / rest-day handling, labeled strictly as a **"Weekly variety check"** (no injury-risk alarm). (`INV-3`, `INV-4`)
- **E12-REQ-06 — Off-by-default rough estimates toggle:** Add a `"Show rough estimates"` toggle (default `false`) in `YouScreen` persisted in `app_state.db`, plus optional on-device `waistCircumferenceCm` and `huntActivityScore` inputs. (`INV-1`, `INV-2`, `INV-4`)
- **E12-REQ-07 — HUNT Fitness Age rough estimate:** WHEN opted in, compute NTNU HUNT non-exercise `VO2peak` and rough aerobic "Fitness Age" lookup, displaying Norwegian-cohort homogeneity and `±5–6 mL/kg/min` (`~10+ years`) caveats; prefer real synced `VO2max` + `FRIEND 2022` whenever present. (`INV-3`, `INV-4`)
- **E12-REQ-08 — Uth HR-ratio `VO2max` rough fallback:** WHEN opted in and no real synced `VO2max` exists, compute `15.3 × (HRmax / HRrest)` only with prominent inline disclosure (`n=10` calibration / `n=36` validation fit men; `±8%` SEE with age-predicted `HRmax`; caffeine/stress/sleep sensitivity). (`INV-3`, `INV-4`)

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants |
| --- | --- | --- | --- |
| **12.1** | Overnight HR Dip & 1-min Post-Workout HR Recovery (pure rules + citations + coordinator + UI cards + tests) | `E12-REQ-01`, `E12-REQ-02` | `INV-1`, `INV-3`, `INV-4` |
| **12.2** | Ru-SATED 6-Pillar Sleep Health Check (pure rule + citations + `app_state.db` self-ratings + UI card + tests) | `E12-REQ-03` | `INV-1`, `INV-2`, `INV-3`, `INV-4` |
| **12.3** | Banister TRIMP Cardio Load & `CTL`/`ATL`/`TSB` Bookkeeping (pure rules + citations + `WorkoutsOverview`/`WorkoutDetail` UI + tests) | `E12-REQ-04` | `INV-1`, `INV-3`, `INV-4` |
| **12.4** | Foster Weekly Monotony & Strain Variety Check (pure rule + citations + `WorkoutsOverview` UI + tests) | `E12-REQ-05` | `INV-1`, `INV-3`, `INV-4` |
| **12.5** | Opt-In Rough Estimates: HUNT Fitness Age & Uth HR-Ratio `VO2max` (`YouScreen` toggle + `app_state.db` + pure rules + `Explore`/detail UI + tests) | `E12-REQ-06`, `E12-REQ-07`, `E12-REQ-08` | `INV-1`, `INV-2`, `INV-3`, `INV-4` |

## Done when

- All 7 new rules live in `:core:insights` with zero Android/network dependencies, verified peer-reviewed citation entries in `InstitutionalCitationCatalog`, and passing deterministic JVM unit tests.
- All new UI surfaces use the calm matte Google Health design language (`E11`), quiet `Learn more` DOI sheets, and explicit inline caveats matching `INV-3`.
- HUNT Fitness Age and Uth HR-ratio `VO2max` are hidden by default (`showRoughEstimates = false`) and never replace real synced `VO2max` + `FRIEND 2022`.
- All local self-check inputs (Ru-SATED ratings, waist, exercise habit, toggle) persist in `app_state.db` via explicit Room migration (no destructive fallback).
- `:core:insights:test`, `:core:healthdata:testDebugUnitTest`, `:app:testDebugUnitTest`, `:app:lintDebug`, `:app:assembleRelease`, and `./scripts/verify_release_manifest.sh` all pass.

## Boundaries

- Non-goal: No proprietary 0–100 black-box Sleep/Readiness/Cardio-Load scores.
- Non-goal: No cellular/epigenetic biological age (requires blood biomarkers or DNA tests) or raw-accelerometer `CosinorAge`.
- Non-goal: No injury-risk alarms or clinical diagnoses (`INV-3`).
- Non-goal: No changes to Health Connect permissions or manifest (`verify_release_manifest.sh` remains `0` network, `READ_*` only).
- Note on `E11` precedence: `E11` intentionally excluded black-box "Cardio Load"; `E12` Story `12.3` introduces **open Banister TRIMP** labeled strictly as **"Training load bookkeeping"** (not Google's proprietary Cardio Load).
