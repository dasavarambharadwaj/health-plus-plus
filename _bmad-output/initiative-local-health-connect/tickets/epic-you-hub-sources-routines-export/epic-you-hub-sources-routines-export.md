---
type: epic
title: "You Hub — Sources, Routines, Themes & Local Export"
parent: initiative-local-health-connect
covers: [CAP-6]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-4]
sources:
  - _bmad-output/initiative-local-health-connect/initiative-local-health-connect.md
  - _bmad-output/prd-local-health-connect/prd-local-health-connect.md
companions:
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
  - _bmad-output/health-connect-data-catalog.md
after: [epic-health-connect-sync-and-obtainium, epic-today-home-and-basic-metrics]
refined: false
risk: medium
---

# You Hub — Sources, Routines, Themes & Local Export

## Description

Deliver the `You` surface inside `E03`'s `Today / Explore / You` shell: connected Health Connect app and device provenance (`dataOrigin`, `Device`), permission coverage matrix, local routine targets (such as target bedtime feeding `E03`'s `Today's Track` consumer contract), Material You / fallback seed / AMOLED `#000000` theme controls (wired to `E03`'s `Theme` hook), and offline JSON/CSV export of the local Room cache.

## Outcome

A user audits which app or watch wrote each metric, inspects permissions, configures local routine targets and themes, and exports their local cache without network access.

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

- Connected apps/devices (`dataOrigin`, `Device`) and permission coverage status render accurately from `E01`'s Room provenance metadata (`INV-4`).
- Local routine targets persist strictly on-device and reflect immediately inside `E03`'s `Today's Track` timeline without inventing Health Connect records.
- Dynamic Material You, Sage/Ocean/Terracotta/Lilac fallback seeds, Light/Dark, and pure AMOLED `#000000` settings drive `E03`'s `Theme` hook.
- Local JSON/CSV export saves the Room cache via Android storage picker with zero network access (`INV-1`).

## Boundaries

- Non-goal: No cloud backups, user accounts, or extra app-level encryption/lock layer (normal OS lock suffices per Decision 2026-12-19).
- Touch point: Local DataStore / Room routine targets & JSON/CSV file export — owner: `E10`.

## References

- parent — `_bmad-output/initiative-local-health-connect/initiative-local-health-connect.md`, section Capabilities
- prd — `_bmad-output/prd-local-health-connect/prd-local-health-connect.md`, section Epic map (`E10`)
- design — `_bmad-output/design-direction-local-health-connect/DESIGN.md`, section Colors & Brand & Style
- companion — `_bmad-output/health-connect-data-catalog.md`, section 9

## Notes

- Parked: Deferred until `E02` research finishes; refine and slice after `E02` (per initiative scope gate).
- Decision (2026-12-19): Normal Android OS device lock suffices with no extra app lock or DB encryption; `E10` plugs into `E03`'s `Theme` preference hook and `Today's Track` routine target contract.
- Open question: `OQ-3` — Progressive `You` UI layout details settle with Sally (`ux-system` / `ux-epic`) after `E02` research.
