---
id: 3
type: story
title: "Add Banister TRIMP cardio load and CTL/ATL/TSB workload bookkeeping"
parent: epic-extended-open-science-metrics
covers: [E12-REQ-04]
okrs: []
invariants: [INV-1, INV-3, INV-4]
context:
  - _bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/metric-rule-catalog.md
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
after: []
refined: true
hitl: false
risk: medium
---

# Add Banister TRIMP cardio load and CTL/ATL/TSB workload bookkeeping

## Description

Add classic open sports-science **training-load bookkeeping** built on continuous workout `HeartRateRecord` samples, resting HR, and `HRmax` (from existing `cardio.hrmax_estimate`):

1. **Banister TRIMP (`workouts.banister_trimp_load`)**: Per-workout cardiovascular impulse integrated across HR segments:
   `TRIMP = t_min * HRR * 0.64 * e^(1.92 * HRR)` where `HRR = clamp((HR - HRrest) / (HRmax - HRrest), 0.0, 1.0)`.
   *(Clearly disclose standard Banister gender-neutral coefficient note or optional sex-specific Banister constants if desired — document choice explicitly in code and `Learn more`.)*
2. **Fitness / Fatigue / Form (`workouts.fitness_fatigue_form`)**: Daily exponentially weighted moving averages using exact exponential decay `k = 1 - e^(-1 / tau)` with defaults `tauCtl = 42` days and `tauAtl = 7` days (configurable), returning `ctl`, `atl`, and `tsb = ctlYesterday - atlYesterday`.

Because validation studies (e.g., Hellard et al., 2006) show wide individual error bars and commercial TSB drops original gain factors, **every UI label must frame this as "Training load bookkeeping"**, never as injury prediction, race prediction, or Fitbit-style proprietary readiness/cardio-load.

## Requirements

- **E12-REQ-04a:** Pure Kotlin rules `workouts.banister_trimp_load` and `workouts.fitness_fatigue_form` in `:core:insights` with deterministic JVM tests and explicit `insufficient_data` when `HRmax`/`HRrest` or workout HR samples are missing.
- **E12-REQ-04b:** Add verified citations (`banister_1975` / `hellard_2006` — verify exact DOIs/URLs before committing) to `InstitutionalCitationCatalog.kt`.
- **E12-REQ-04c:** Wire into `InsightEvaluationCoordinator`, display per-session TRIMP on `WorkoutDetailScreen`, and display calm matte `CTL / ATL / TSB` trend chart on `WorkoutsOverviewScreen` labeled **"Training load bookkeeping"** with `Learn more` caveats (generic 42d/7d constants, equates all modalities, excludes life stress/sleep).

## Invariants & Boundaries

- Binding invariants: `INV-1`, `INV-3`, `INV-4`.
- Must not change: Zero injury-risk labels, zero coupled ACWR alarms, zero black-box proprietary scores; `:core:insights` remains pure Kotlin/JVM.

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| E12-REQ-04a | Known HR array, `HRrest`, `HRmax`, duration | Matches hand-computed Banister TRIMP within tolerance | JVM unit test |
| E12-REQ-04a | Missing `HRmax` or empty HR samples | Explicit `insufficient_data`, zero exception | JVM unit test |
| E12-REQ-04a | 60-day daily load series (`tau=42, 7`) | Matches exact `1 - e^(-1/tau)` recurrence; rest days (`0`) decay properly | JVM unit test |
| E12-REQ-04c | `WorkoutsOverviewScreen` & `WorkoutDetailScreen` | Displays "Training load bookkeeping" wording + `Learn more` caveats | Compose/unit test + `:app:lintDebug` |

Verify: Run `:core:insights:test :app:testDebugUnitTest :app:lintDebug`.
