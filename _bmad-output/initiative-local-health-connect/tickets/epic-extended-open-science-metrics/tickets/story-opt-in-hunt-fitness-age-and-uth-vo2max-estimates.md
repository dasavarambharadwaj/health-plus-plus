---
id: 5
type: story
title: "Add off-by-default Rough Estimates: HUNT Fitness Age and Uth VO2max ratio"
parent: epic-extended-open-science-metrics
covers: [E12-REQ-06, E12-REQ-07, E12-REQ-08]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-4]
context:
  - _bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/metric-rule-catalog.md
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
after: []
refined: true
hitl: false
risk: medium
---

# Add off-by-default Rough Estimates: HUNT Fitness Age and Uth VO2max ratio

## Description

Add two rough, non-clinical aerobic estimates **strictly behind an off-by-default `"Show rough estimates"` toggle** in `YouScreen`, with full inline sample-size and error-margin disclosures so users explicitly opt into noisy approximations without mistaking them for lab measurements or DNA/cellular biological age:

1. **HUNT Non-Exercise "Fitness Age" (`cardio.hunt_fitness_age_estimate`)**: Uses NTNU HUNT non-exercise equations (age, sex, waist circumference, resting HR, and self-reported exercise habit score) to estimate `VO2peak` and map it to a rough aerobic "Fitness Age" vs. Norwegian population averages.
   - **Required caveats:** Ethnically homogenous Norwegian cohort (may skew globally), self-reported activity bias, error margin `±5–6 mL/kg/min` (`~10+ years` of "age"), **not** cellular/epigenetic biological age.
   - Whenever real synced `VO2max` exists in Health Connect, prefer `cardio.vo2max_friend_reference` (`FRIEND 2022`).
2. **Uth HR-Ratio `VO2max` Estimate (`cardio.uth_vo2max_ratio_estimate`)**: `15.3 × (HRmax / HRrest)` fallback **only when opted in AND no real synced `VO2max` record exists**.
   - **Required caveats:** Derived on just **10 well-trained men** and validated on **36 well-trained men** (Uth et al., 2004); `±8%` SEE with age-predicted `HRmax`; caffeine, stress, poor sleep, heat, and HR-lowering meds heavily skew `HRrest`.

## Requirements

- **E12-REQ-06:** Add explicit, non-destructive `app_state.db` migration adding `showRoughEstimates: Boolean = false`, optional `waistCircumferenceCm: Double?`, and optional `huntActivityScore` fields to user settings, exposed in a `"Rough Estimates (Experimental)"` section of `YouScreen`. Strictly local (`INV-1`, `INV-2`).
- **E12-REQ-07:** Pure Kotlin rule `cardio.hunt_fitness_age_estimate` in `:core:insights` + verified NTNU HUNT citation(s) (verify exact formula coefficients, publication year, and DOI before committing). Returns `insufficient_data` when required inputs are absent.
- **E12-REQ-08:** Pure Kotlin rule `cardio.uth_vo2max_ratio_estimate` in `:core:insights` + verified Uth 2004 citation (verify exact DOI before committing). Suppressed in UI whenever real synced `VO2max` is available.
- **UI gating:** When `showRoughEstimates == false` (default), **neither** estimate appears on `Explore` or `MetricTrendDetailScreen`. When `true`, display each card under a subtle `"Rough estimate"` badge with inline error/sample-size text and `Learn more` DOI sheet.

## Invariants & Boundaries

- Binding invariants: `INV-1`, `INV-2`, `INV-3`, `INV-4`.
- Must not change: Never label either estimate as "Biological Age", "Cellular Age", or medical fitness clearance; never let Uth override a real Health Connect `Vo2MaxRecord`.

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| E12-REQ-06 | Fresh install / migrated `app_state.db` | `showRoughEstimates == false`; existing settings preserved | Room migration test |
| E12-REQ-07 | Valid age, sex, waist, RHR, activity inputs | Matches verified HUNT equation + shows `±5–6` / Norwegian-cohort caveat | JVM unit test |
| E12-REQ-07 | Missing waist or activity score | Explicit `insufficient_data`, zero exception | JVM unit test |
| E12-REQ-08 | No synced `VO2max`, toggle ON | Shows Uth estimate with `n=10/n=36` & `±8%` SEE inline caveats | JVM + Compose test |
| E12-REQ-08 | Real synced `VO2max` present, toggle ON | Suppresses Uth fallback; shows real `VO2max` + `FRIEND 2022` | JVM + Compose test |
| Default gating | Toggle OFF (default) | Zero rough-estimate cards rendered on `Explore` or detail screens | Compose UI test |

Verify: Run `:core:insights:test :core:healthdata:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug`.
