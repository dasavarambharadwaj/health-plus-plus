---
id: 2
type: story
title: "Add Ru-SATED 6-pillar sleep health check with 2 local self-ratings"
parent: epic-extended-open-science-metrics
covers: [E12-REQ-03]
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

# Add Ru-SATED 6-pillar sleep health check with 2 local self-ratings

## Description

Add the validated **Ru-SATED** multidimensional sleep health framework (Dr. Daniel Buysse, University of Pittsburgh) as a transparent 6-pillar checklist (`sleep.ru_sated_check`):

- **4 Objective Pillars (auto-derived from Health Connect):** **R**egularity (bed/wake midpoint consistency), **T**iming (sleep midpoint relative to typical nocturnal window), **E**fficiency (`TST / TIB`), **D**uration (hours of sleep).
- **2 Subjective Pillars (optional 2-tap local check-in):** **S**atisfaction ("How satisfied were you with your sleep?") and Daytime **A**lertness ("Did you stay alert today?"). Stored strictly in `app_state.db` (`INV-1`, `INV-2`).

Display each pillar individually (`Rarely/Never = 0`, `Sometimes = 1`, `Usually/Always = 2`) with optional `X/12` total only when all 6 pillars are available (or `X/8` objective-only, explicitly labeled). Include wearable staging/actigraphy caveat and note that Ru-SATED is a validated *questionnaire framework*, not a clinical diagnosis.

## Requirements

- **E12-REQ-03a — Pure Kotlin rule:** Implement `sleep.ru_sated_check` in `:core:insights` returning per-pillar status/score, `objectiveAvailableCount`, `subjectiveAvailableCount`, transparent copy, and verified citation IDs (`buysse_sated_2014` / Ru-SATED reference — verify exact DOIs before committing).
- **E12-REQ-03b — Local persistence:** Add an explicit, non-destructive `app_state.db` Room migration storing daily optional `satisfactionRating` and `alertnessRating` (nullable `0..2`) keyed by `localDateIso`. Zero Health Connect writes (`INV-2`).
- **E12-REQ-03c — Interactive UI card:** Render a calm matte 6-pillar Ru-SATED card on `SleepDetailScreen` / `SleepRecoveryCardioScreen` with 2-tap chips for Satisfaction and Alertness and a `Learn more` DOI sheet.

## Invariants & Boundaries

- Binding invariants: `INV-1`, `INV-2`, `INV-3`, `INV-4`.
- Must not change: No destructive Room migration; never present Ru-SATED as a Fitbit-style proprietary Sleep Score or apnea/insomnia diagnosis.

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| E12-REQ-03a | 4 objective pillars + 0 subjective | Reports 4/4 objective (`X/8`) and prompts optional 2 taps cleanly | JVM unit test |
| E12-REQ-03a | All 6 pillars supplied | Reports 6/6 (`X/12`) with per-pillar breakdown and wearable caveat | JVM unit test |
| E12-REQ-03b | Upgrade existing `app_state.db` schema | Existing rows preserved; daily self-ratings persist across restarts | Room migration test |
| E12-REQ-03c | Tap Satisfaction / Alertness chips | Updates local state immediately without network or HC write | Compose UI test |

Verify: Run `:core:insights:test :core:healthdata:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug`.
