---
type: epic
title: "Workouts, Timeline & Quick-Glance Widgets"
parent: initiative-local-health-connect
covers: [CAP-4]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-4]
sources:
  - _bmad-output/initiative-local-health-connect/initiative-local-health-connect.md
  - _bmad-output/prd-local-health-connect/prd-local-health-connect.md
companions:
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
  - _bmad-output/research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md
after: [epic-health-connect-sync-and-obtainium, epic-evidence-based-insight-engine, epic-today-home-and-basic-metrics, epic-core-activity-glance-widgets]
refined: false
risk: medium
---

# Workouts, Timeline & Quick-Glance Widgets

## Description

Build `SizeMode.Responsive` Jetpack Glance widgets for latest and planned workouts (`ExerciseSession`, `PlannedExerciseSession`), weekly intensity load (`E02` citations), and compact `Today's Track` progress (`E03` state), reusing `E04`'s shared Glance snapshot foundation and deep-linking into `E03`'s basic workout or `Today's Track` view (upgraded when `E08` ships).

## Outcome

Users glance at upcoming or recent workouts, weekly load, and daily `Today's Track` progress on their launcher and tap straight into `E03`'s matching view (later enhanced by `E08`).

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

- Workout, weekly intensity load, and `Today's Track` Glance widgets render cleanly via `E04`'s shared Glance snapshot foundation and `E03`'s timeline state.
- Planned workouts render with hollow/muted distinction matching `DESIGN.md` without inventing planned sleep data from Health Connect.
- Tapping a widget deep-links into `E03`'s basic workout or `Today's Track` route (upgraded transparently when `E08` lands).
- Weekly load framing cites `E02` rules (`INV-3`), and denied exercise/planned permissions degrade cleanly (`INV-4`).

## Boundaries

- Non-goal: No full workout/route/planned training screens (`E08`) or duplicate Glance coordinator/bitmap code (`E04`).

## References

- parent — `_bmad-output/initiative-local-health-connect/initiative-local-health-connect.md`, section Capabilities
- prd — `_bmad-output/prd-local-health-connect/prd-local-health-connect.md`, section Epic map (`E06`)
- design — `_bmad-output/design-direction-local-health-connect/DESIGN.md`, section Components (`glance-widget-container`, `today-track-spine`)
- research — `_bmad-output/research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md`, section 4

## Notes

- Parked: Deferred until `E02` research finishes; refine and slice after `E02` (per initiative scope gate).
- Decision (2026-12-19): `E06` deep-links to `E03`'s basic workout view first; `E08` upgrades that route later.
- Open question: `OQ-2` and `OQ-3` — Load citations (`E02`) and widget layout details (`Sally`) settle before refining `E06` stories.
