---
type: epic
title: "Explore — Sleep, Recovery & Cardio Insights"
parent: initiative-local-health-connect
covers: [CAP-2, CAP-5]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-4]
sources:
  - _bmad-output/initiative-local-health-connect/initiative-local-health-connect.md
  - _bmad-output/prd-local-health-connect/prd-local-health-connect.md
companions:
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
  - _bmad-output/health-connect-data-catalog.md
after: [epic-health-connect-sync-and-obtainium, epic-evidence-based-insight-engine, epic-today-home-and-basic-metrics]
refined: false
risk: medium
---

# Explore — Sleep, Recovery & Cardio Insights

## Description

Establish the shared `Explore` shell and reusable citation/baseline chart components on top of `E03`'s `Today / Explore / You` Compose navigation shell, and deliver progressive `Explore` views for Sleep stages, HRV, Resting HR, Skin Temperature, SpO2, Respiratory Rate, and VO2 Max with 7d/30d/90d personal baselines and visible `E02` citations.

## Outcome

Frequent recovery and cardio metrics sit upfront in plain language with personal baselines and open institutional citations while full stage and trend charts stay one tap away, providing reusable `Explore` scaffolding for `E08` and `E09`.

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

- Shared `Explore` shell and reusable citation/baseline UI components integrate cleanly into `E03`'s `Today / Explore / You` Compose navigation shell.
- Sleep stages, HRV, Resting HR, Skin Temperature, SpO2, Respiratory Rate, and VO2 Max render 7d/30d/90d personal baselines and visible non-diagnostic `E02` citations (`INV-3`).
- Partial permissions hide or show empty states only for ungranted metrics without blocking granted ones (`INV-4`).

## Boundaries

- Non-goal: No workout/route/planned session lenses (`E08`) or body/clinical/FHIR vault lenses (`E09`).
- Touch point: Shared `Explore` shell and reusable citation/baseline UI components — owner: `E07` (consumed by `E08`, `E09`).

## References

- parent — `_bmad-output/initiative-local-health-connect/initiative-local-health-connect.md`, section Capabilities
- prd — `_bmad-output/prd-local-health-connect/prd-local-health-connect.md`, section Epic map (`E07`)
- design — `_bmad-output/design-direction-local-health-connect/DESIGN.md`, section Brand & Style & Tokens
- companion — `_bmad-output/health-connect-data-catalog.md`, section 2–3, 5

## Notes

- Parked: Deferred until `E02` research finishes; refine and slice after `E02` (per initiative scope gate).
- Decision (2026-12-19): Builds on `E03`'s `Today / Explore / You` nav shell and owns the shared `Explore` shell plus citation/baseline UI components for `E08` and `E09`.
- Open question: `OQ-2` and `OQ-3` — Baseline research (`E02`) and Sally's `Explore` UX design settle before refining `E07` stories.
