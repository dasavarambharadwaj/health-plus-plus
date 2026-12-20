---
type: epic
title: "Explore — Body, Clinical Vitals & Optional Health Vault"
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

# Explore — Body, Clinical Vitals & Optional Health Vault

## Description

Deliver progressive views inside `E07`'s shared `Explore` shell for Body Composition (7 types), Blood Pressure, Blood Glucose, Body Temperature, and opt-in toggles for Cycle, read-only Nutrition/Hydration, and experimental FHIR `MedicalResource` records (adding optional FHIR Room storage and read-only sync in `E09`).

## Outcome

Every remaining Health Connect record type and optional FHIR medical category is cleanly inspectable when granted without cluttering default passive-wearable views.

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

- Body composition (7 types) and clinical vitals (Blood Pressure, Blood Glucose, Body Temperature) render with cited non-diagnostic reference ranges (`E02`, `INV-3`).
- Opt-in toggles reveal Cycle (7 types), read-only Nutrition/Hydration, and experimental FHIR `MedicalResource` categories (12 categories via `@ExperimentalPersonalHealthRecordApi` Room migration/sync added in `E09`) only when enabled and granted (`INV-4`).
- Default views remain uncluttered by opt-in categories.

## Boundaries

- Non-goal: No manual food-database logging or Health Connect writes (`INV-2`).
- Non-goal: No extra app-level lock or extra Room encryption layer (normal OS lock suffices per Decision 2026-12-19).

## References

- parent — `_bmad-output/initiative-local-health-connect/initiative-local-health-connect.md`, section Capabilities
- prd — `_bmad-output/prd-local-health-connect/prd-local-health-connect.md`, section Epic map (`E09`)
- design — `_bmad-output/design-direction-local-health-connect/DESIGN.md`, section Brand & Style & Tokens
- companion — `_bmad-output/health-connect-data-catalog.md`, section 4–8

## Notes

- Parked: Deferred until `E02` research finishes; refine and slice after `E02` (per initiative scope gate).
- Decision (2026-12-19): Experimental FHIR `MedicalResource` storage and sync live in `E09` rather than `E01`; normal Android OS device lock suffices with no extra app lock or DB encryption.
- Open question: `OQ-2` and `OQ-3` — Reference ranges (`E02`) and Sally's `Explore` UX design settle before refining `E09` stories.
