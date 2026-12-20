---
id: 2
type: story
title: "Inspect all granted Health Connect metrics and complete Stage 1 dogfooding"
parent: epic-today-home-and-basic-metrics
covers: [E03-REQ-08, E03-REQ-09, E03-REQ-11]
okrs: []
invariants: [INV-1, INV-2, INV-4]
context:
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
  - _bmad-output/health-connect-data-catalog.md
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
after: [1]
refined: true
hitl: true
risk: medium
---

# Inspect all granted Health Connect metrics and complete Stage 1 dogfooding

## Description

Inside `3.1`'s `Explore` Stage 1 placeholder, deliver the basic all-metric viewer grouped by Health Connect category with source provenance from `health_cache.db` and grant affordances for denied permissions. The author dogfoods the complete Stage 1 app (`Today` + all-metric viewer) on real Samsung One UI Health Connect data and records qualitative feedback.

## Requirements

- **E03-REQ-08 — Basic all-metric viewer:** The `Explore` Stage 1 destination shall display every granted synced Health Connect record type grouped by category from `health_cache.db`.
- **E03-REQ-08b — Record provenance display:** Each displayed metric entry in the all-metric viewer shall show its recording app origin and available device metadata.
- **E03-REQ-09 — Denied permission empty state:** IF a metric permission is denied or revoked, THEN the viewer shall render a grant button while keeping granted metrics visible.
- **E03-REQ-11 (OQ-1) — Stage 1 dogfooding flow:** The Stage 1 build shall display real synced Samsung One UI Health Connect data so the author records qualitative feedback.

## Invariants & Boundaries

- Binding invariants: `INV-1` (zero network privacy), `INV-2` (strict Health Connect read-only), `INV-4` (progressive permission resilience).
- Must not change: Show raw values only (no derived scores until `E02` ships); never show developer Kotlin `*Record` class names in primary user-facing titles (`DESIGN.md`).

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| E03-REQ-08 / 08b | Cached records across multiple categories and origins | Every granted record type renders grouped with app origin and device label | Compose UI test |
| E03-REQ-09 | Partial permissions fixture (one category denied) | Denied category shows grant affordance; remaining categories still render data | Compose UI test |
| E03-REQ-11 | Author installs updated `health ++` APK on Samsung One UI | Author browses `Today` and every granted metric category and notes qualitative feedback | Physical-phone dogfood (`hitl`) |

Verify: On the author's Samsung One UI phone, open `health ++` with real Health Connect data, verify `Today` plus every granted category in the all-metric viewer shows accurate raw values and source attribution, and log Stage 1 feedback for `OQ-1`.

## References

- parent — `_bmad-output/initiative-local-health-connect/tickets/epic-today-home-and-basic-metrics/epic-today-home-and-basic-metrics.md`, section Requirements
- design — `_bmad-output/design-direction-local-health-connect/DESIGN.md`, section Brand & Style, Typography
- companion — `_bmad-output/health-connect-data-catalog.md`, section 1–9
- architecture — `_bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md`, `AD-3`, Consistency conventions

## Notes

- HITL steps: (1) Update `health ++` via Obtainium; (2) check `Today` slots, `Edit (N)`, `Today's Track`, and raw detail sheets; (3) browse all granted categories and tap a denied-metric grant prompt; (4) share qualitative Stage 1 notes to inform `OQ-1` and Stage 2 refinement.
