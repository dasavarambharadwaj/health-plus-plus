---
id: 1
type: story
title: "Synthesize open institutional health research and approve metric catalog"
parent: epic-evidence-based-insight-engine
covers: [E02-REQ-01, E02-REQ-02, E02-REQ-07]
okrs: []
invariants: [INV-3]
context:
  - _bmad-output/health-connect-data-catalog.md
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
after: ["1.2"]
refined: true
hitl: true
risk: medium
---

# Synthesize open institutional health research and approve metric catalog

## Description

After `1.2` validates real-phone Health Connect data, run open institutional research (`bmad-deep-recon`) across activity, sleep, recovery, cardio, workouts, body composition, and clinical reference ranges, saving reports under `epic-evidence-based-insight-engine/research/`. The author reviews and approves the cited rule catalog before `2.2` implementation or `E04`–`E09` refinement begins.

## Requirements

- **E02-REQ-01 — Institutional research reports:** The research pass shall save cited reports covering activity, sleep, recovery, cardio, workouts, body composition, and clinical reference ranges.
- **E02-REQ-02 — Non-diagnostic citation records:** Each proposed metric rule or threshold shall record source URL, institution name, publication date, and non-diagnostic wording.
- **E02-REQ-02b — Open reputable sources only:** The research pass shall exclude proprietary black-box score formulas and ungrounded diagnostic claims.
- **E02-REQ-07 (OQ-1) — Stage 2 planning catalog:** The approved catalog shall list each rule's input Health Connect types, baseline window, output fields, and citations for `2.2` and `E04`–`E09`.

## Invariants & Boundaries

- Binding invariants: `INV-3` (open reputable-source derivations).
- Must not change: No production code edits in this story; wait for Author sign-off before refining parked epics `E04`–`E10`.
- Target output path: `_bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/`.

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| E02-REQ-01 | Research run completes | Reports exist for all 7 metric families under `epic-evidence-based-insight-engine/research/` | File inspection |
| E02-REQ-02 / 02b | Sample every proposed metric rule | Every rule includes verified URL, institution, date, non-diagnostic copy, and open methodology | Manual citation audit (`hitl`) |
| E02-REQ-07 | Author reviews rule catalog | Author approves input/output mapping and decides which metrics appear in `E04`–`E09` | Author sign-off (`hitl`) |

Verify: The author reads the consolidated rule catalog and confirms every derived metric carries an open institutional citation and non-diagnostic wording before approving `2.2` and Stage 2 planning.

## References

- parent — `_bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/epic-evidence-based-insight-engine.md`, section Requirements
- companion — `_bmad-output/health-connect-data-catalog.md`, section 1–7
- architecture — `_bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md`, `AD-2`, Capability map

## Notes

- Decision (2026-12-19): Runs parallel with `E03` after `1.2` real-data validation completes.
- Open question: `OQ-2` is resolved when the author approves the rule catalog delivered by this story.
- HITL steps: Review the research reports and sign off on which derived rules and reference ranges advance into `2.2` and post-research epics `E04`–`E09`.
