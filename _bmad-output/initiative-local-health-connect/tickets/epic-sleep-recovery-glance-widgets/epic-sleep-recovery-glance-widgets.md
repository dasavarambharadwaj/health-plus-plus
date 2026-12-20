---
type: epic
title: "Sleep & Recovery Glance Widgets"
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
after: [epic-health-connect-sync-and-obtainium, epic-evidence-based-insight-engine, epic-core-activity-glance-widgets]
refined: false
risk: medium
---

# Sleep & Recovery Glance Widgets

## Description

Build dedicated `SizeMode.Responsive` Jetpack Glance widgets surfacing overnight `Sleep` duration and stages plus morning `Recovery` signals (`HRV`, `Resting HR`, `SkinTemperature` delta vs personal baseline), reusing `E04`'s shared Glance snapshot and bitmap infrastructure and `E02`'s cited baseline rules.

## Outcome

Morning recovery and sleep widgets render clear, uncluttered overnight insights with dynamic Material You styling and clean fallback when sleep, HRV, or skin temperature permissions are absent.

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

- Sleep and Recovery widgets (`2x2`, `4x2`, `4x3`) render duration/stages and `HRV`/`Resting HR`/`SkinTemperature` baseline deltas via `E04`'s shared Glance snapshot foundation.
- Any derived recovery or sleep framing cites `E02` open institutional rules using non-diagnostic language (`INV-3`).
- Missing sleep, HRV, or skin temperature permissions show clean fallback states without breaking remaining metrics (`INV-4`).

## Boundaries

- Non-goal: No in-app `Explore` sleep/recovery trend screens (`E07`) or ungrounded readiness scores (`INV-3`).
- Non-goal: Do not duplicate Glance coordinator or bitmap helpers owned by `E04`.

## References

- parent — `_bmad-output/initiative-local-health-connect/initiative-local-health-connect.md`, section Capabilities
- prd — `_bmad-output/prd-local-health-connect/prd-local-health-connect.md`, section Epic map (`E05`)
- design — `_bmad-output/design-direction-local-health-connect/DESIGN.md`, section Components (`glance-widget-container`)
- research — `_bmad-output/research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md`, section 4

## Notes

- Parked: Deferred until `E02` research finishes; refine and slice after `E02` (per initiative scope gate).
- Open question: `OQ-2` and `OQ-3` — Baseline rules (`E02`) and widget layout details (`Sally`) settle before refining `E05` stories.
