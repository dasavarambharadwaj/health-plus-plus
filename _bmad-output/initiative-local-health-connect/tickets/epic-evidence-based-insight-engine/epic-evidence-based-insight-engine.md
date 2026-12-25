---
type: epic
title: "Evidence-Based Metric & Insight Research Engine"
parent: initiative-local-health-connect
covers: [CAP-2]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-4]
sources:
  - _bmad-output/initiative-local-health-connect/initiative-local-health-connect.md
  - _bmad-output/prd-local-health-connect/prd-local-health-connect.md
  - _bmad-output/health-connect-data-catalog.md
companions:
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
  - _bmad-output/health-connect-data-catalog.md
after: [epic-health-connect-sync-and-obtainium]
refined: true
status: done
risk: medium
---

# Evidence-Based Metric & Insight Research Engine

## Description

Run open institutional health research (`bmad-deep-recon`) on each metric family and build the pure Kotlin/JVM `:core:insights` calculation engine producing personal baselines, threshold bands, and non-diagnostic cited methodologies. Its outputs decide what to surface and unlock refining `E04`–`E09` after Stage 1 real-data sync is validated.

## Outcome

Every derived metric, personal baseline, and interpretation carries a verified formula and open institutional citation in `:core:insights`, ready to drive Stage 2 widgets (`E04`–`E06`) and `Explore` planning (`E07`–`E09`).

## OKRs

| ID | Measure | Baseline | Passable | Good | Excellent | How Measured | Owning Stories |
| --- | --- | --- | --- | --- | --- | --- | --- |
| OQ-1 | Qualitative user review validation from initial open-source & Fitbit Air v1 users | None (pre-v1) | Deferred (`OQ-1`) | Deferred (`OQ-1`) | Deferred (`OQ-1`) | Direct qualitative feedback after Stage 2 builds | S1 |

## Invariants

- **INV-1 — Zero network privacy:** The v1 app shall declare no Android `INTERNET` permission, ensuring zero outbound network requests.
- **INV-2 — Strict Health Connect read-only:** The v1 app shall read Health Connect records without writing, modifying, or deleting records in Health Connect.
- **INV-3 — Open reputable-source derivations:** WHEN presenting a derived score or interpretation, the v1 app shall cite open research from reputable health institutions using non-diagnostic framing.
- **INV-4 — Progressive permission resilience:** IF a user denies or revokes specific Health Connect permissions, THEN the v1 app shall render all granted metrics cleanly.

## Requirements

- **E02-REQ-01 — Institutional research reports:** The research pass shall deliver cited reports covering activity, sleep, recovery, cardio, workouts, body composition, and clinical reference ranges (`OQ-2`). (`INV-3`)
- **E02-REQ-02 — Non-diagnostic citation records:** WHEN defining any derived metric or threshold, the rule catalog shall include source URL, institution, publication date, and non-diagnostic text. (`INV-3`)
- **E02-REQ-03 — Pure Kotlin insight engine:** The `:core:insights` module shall implement deterministic formulas, 7-day, 30-day, and 90-day personal baselines, and threshold bands with zero Android dependencies. (`INV-1`)
- **E02-REQ-04 — Insufficient-data resilience:** IF a metric lacks required history or permission grant, THEN `:core:insights` shall return an explicit insufficient-data state without throwing. (`INV-4`)
- **E02-REQ-05 — No black-box or AI inference:** The `:core:insights` module shall exclude proprietary ungrounded scores, diagnostic medical claims, network calls, and AI inference. (`INV-1`, `INV-3`)
- **E02-REQ-06 — Deterministic JVM unit tests:** Each formula, baseline window, and missing-data edge case in `:core:insights` shall pass repeatable JVM unit tests.
- **E02-REQ-07 (OQ-1) — Stage 2 planning handoff:** The rule catalog shall summarize verified inputs, outputs, and citations so post-research epics (`E04`–`E09`) can be refined cleanly.

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | Synthesize open institutional research reports and confirm metric rules (`hitl`) | `E02-REQ-01`, `E02-REQ-02`, `E02-REQ-07` | `INV-3` | `OQ-1` |
| **S2** | Implement pure Kotlin/JVM `:core:insights` engine with verified unit tests | `E02-REQ-03`, `E02-REQ-04`, `E02-REQ-05`, `E02-REQ-06` | `INV-1`, `INV-3`, `INV-4` | `OQ-1` |

## Done when

- Research reports cite open reputable institutional sources across all target metric families and gain Author sign-off (`OQ-2`, `INV-3`, `E02-REQ-01`, `E02-REQ-02`).
- Pure Kotlin/JVM `:core:insights` computes deterministic formulas, 7d/30d/90d baselines, threshold bands, and insufficient-data states with zero Android or network imports (`INV-1`, `INV-4`, `E02-REQ-03`–`E02-REQ-05`).
- All unit tests pass on JVM without an emulator (`E02-REQ-06`).
- Completed rule catalog unblocks post-research refinement of `E04`–`E09` (`E02-REQ-07`).

## Boundaries

- Non-goal: No proprietary black-box scores, diagnostic medical claims, or server/on-device AI inference.
- Non-goal: No widget UI (`E04`–`E06`) or `Explore` screen UI (`E07`–`E09`); those epics stay parked until `E02` finishes.

## References

- parent — `_bmad-output/initiative-local-health-connect/initiative-local-health-connect.md`, section Capabilities
- prd — `_bmad-output/prd-local-health-connect/prd-local-health-connect.md`, section Epic map (`E02`)
- architecture — `_bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md`, `AD-2`, `INV-3`, Capability map
- companion — `_bmad-output/health-connect-data-catalog.md`, section 1–7

## Notes

- Decision (2026-12-19): Sequencing — `S1` waits on `1.2` (`E01.2` real-data validation; runs parallel with `E03` unless Author prefers gating on `E03.2`); `S2` waits on `S1` (Author-approved rule catalog).
- Decision (2026-12-19): No epic PRD needed — `E02` is a research-plus-pure-engine epic whose outputs inform creating/refining `E04`–`E09`.
- Decision (2026-12-19): `:core:insights` stays independent of `:core:healthdata` (`AD-2`); `:app` combines both and writes plain serialized insight outputs to `app_state.db` (`AD-3`).
- Open question: `OQ-2` — Open institutional methodologies and derived metric formulas are resolved by executing `S1` (`bmad-deep-recon`) after `E01` real-data validation (Owner: Author + Research).
