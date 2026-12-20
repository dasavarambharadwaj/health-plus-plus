---
type: epic
title: "Explore — Workouts, Routes & Planned Training"
parent: initiative-local-health-connect
covers: [CAP-5]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-4]
sources:
  - _bmad-output/initiative-local-health-connect/initiative-local-health-connect.md
  - _bmad-output/prd-local-health-connect/prd-local-health-connect.md
companions:
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
  - _bmad-output/health-connect-data-catalog.md
after: [epic-health-connect-sync-and-obtainium, epic-evidence-based-insight-engine, epic-today-home-and-basic-metrics, epic-explore-sleep-recovery-cardio]
refined: false
risk: medium
---

# Explore — Workouts, Routes & Planned Training

## Description

Deliver deep workout analysis across 61 Health Connect exercise types (segments, laps, speed/power/cadence charts, GPS `ExerciseRoute` maps), `ActivityIntensity`, and `PlannedExerciseSession` views inside `E07`'s shared `Explore` shell, upgrading workout deep-link targets from `E03` / `E06`.

## Outcome

A Fitbit Air user inspects any workout's route, splits, heart-rate or intensity zones, and upcoming planned sessions cleanly on-device with cited training-load context (`E02`).

## OKRs

| ID | Measure | Baseline | Passable | Good | Excellent | How Measured | Owning Stories |
| --- | --- | --- | --- | --- | --- | --- | --- |
| OQ-1 | Qualitative user review validation from initial open-source & Fitbit Air v1 users | None (pre-v1) | Deferred (`OQ-1`) | Deferred (`OQ-1`) | Deferred (`OQ-1`) | Direct qualitative feedback after Stage 2 builds | TBD at refinement |

## Invariants

- **INV-1 — Zero network privacy:** The v1 app shall declare no Android `INTERNET` permission, ensuring zero outbound network requests.
- **INV-2 — Strict Health Connect read-only:** The v1 app shall read Health Connect records without writing, modifying, or deleting records in Health Connect.
- **INV-3 — Open reputable-source derivations:** WHEN presenting a derived score or interpretation, the v1 app shall cite open research from reputable health institutions using non-diagnostic framing.
- **INV-4 — Progressive permission resilience:** IF a user denies or revokes specific Health Connect permissions, THEN the v1 app shall render all granted metrics cleanly.

## Done when

- Exercise sessions across 61 types display segments, laps, speed/power/cadence charts, `ActivityIntensity`, and offline GPS `ExerciseRoute` visualizations when `PERMISSION_READ_EXERCISE_ROUTES` is granted (`INV-1`, `INV-4`).
- Planned training sessions render upcoming blocks/steps cleanly inside `E07`'s shared `Explore` shell with cited `E02` intensity/load framing (`INV-3`).
- Workout deep-link routes from `E06` open the upgraded workout detail experience.

## Boundaries

- Non-goal: No map tile network calls (`INV-1`); route rendering must operate 100% offline.
- Non-goal: No sleep/recovery lenses (`E07`) or body/clinical/FHIR lenses (`E09`).

## References

- parent — `_bmad-output/initiative-local-health-connect/initiative-local-health-connect.md`, section Capabilities
- prd — `_bmad-output/prd-local-health-connect/prd-local-health-connect.md`, section Epic map (`E08`)
- design — `_bmad-output/design-direction-local-health-connect/DESIGN.md`, section Brand & Style & Tokens
- companion — `_bmad-output/health-connect-data-catalog.md`, section 1

## Notes

- Parked: Deferred until `E02` research finishes; refine and slice after `E02` (per initiative scope gate).
- Decision (2026-12-19): Reuses `E07`'s shared `Explore` shell and citation/baseline components; upgrades workout deep-link targets used by `E06`.
- Open question: `OQ-2` and `OQ-3` — Zone/load citations (`E02`) and Sally's `Explore` UX design settle before refining `E08` stories.
