---
id: 4
type: story
title: "Add Foster weekly training monotony and strain variety check"
parent: epic-extended-open-science-metrics
covers: [E12-REQ-05]
okrs: []
invariants: [INV-1, INV-3, INV-4]
context:
  - _bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/metric-rule-catalog.md
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
after: [3]
refined: true
hitl: false
risk: low
---

# Add Foster weekly training monotony and strain variety check

## Description

Extend the existing `workouts.srpe_session_load` rule (`foster_srpe_2001`) with **Foster's Weekly Training Monotony & Strain** (`workouts.foster_monotony_strain`) over a 7-day daily load array:

- `weeklyTotal = sum(dailyLoads)`
- `mean = weeklyTotal / 7.0`
- `sampleSd = sampleStdDev(dailyLoads)` (strictly guarded against `0.0`)
- `monotony = mean / sampleSd` (only when `sampleSd > 0.0` and at least 1 active day)
- `strain = weeklyTotal * monotony`

Optionally allow computing weekly monotony/strain from `sRPE` load (preferred, per Foster) or, clearly tagged as a separate method, from Banister TRIMP (`12.3`) when `sRPE` is absent. Label strictly as a **"Weekly variety check"** — explicitly noting that rest days (`0`) affect SD and that empirical studies show mixed links to actual injury.

## Requirements

- **E12-REQ-05a:** Pure Kotlin rule `workouts.foster_monotony_strain` in `:core:insights` reusing `foster_srpe_2001` (plus any verified follow-up citation) with safe guards for all-rest weeks, identical daily loads (`SD == 0`), and missing `sRPE`.
- **E12-REQ-05b:** Wire a compact descriptive **"Weekly variety check"** card on `WorkoutsOverviewScreen` with `Learn more` sheet disclosing rest-day math quirks and non-predictive nature (zero injury-risk alarms).

## Invariants & Boundaries

- Binding invariants: `INV-1`, `INV-3`, `INV-4`.
- Must not change: No "injury danger" or red warning alarm at `monotony > 2.0`; descriptive copy only.

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| E12-REQ-05a | Varied 7-day sRPE loads | Exact mean, sample SD, monotony, and strain | JVM unit test |
| E12-REQ-05a | 7 identical positive days (`SD = 0`) | Explicit `undefined_zero_variance` / guarded state (no `Infinity`/`NaN`) | JVM unit test |
| E12-REQ-05a | All 7 rest days (`0`) | Reports `weeklyTotal = 0`, `insufficient_data` for monotony/strain | JVM unit test |
| E12-REQ-05b | `WorkoutsOverviewScreen` | Shows variety check copy + `Learn more` caveat; zero injury alarm | Compose/unit test + `:app:lintDebug` |

Verify: Run `:core:insights:test :app:testDebugUnitTest :app:lintDebug`.
