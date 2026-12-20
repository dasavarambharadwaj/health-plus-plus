---
id: 2
type: story
title: "Implement pure Kotlin/JVM insight and baseline calculation engine"
parent: epic-evidence-based-insight-engine
covers: [E02-REQ-03, E02-REQ-04, E02-REQ-05, E02-REQ-06]
okrs: []
invariants: [INV-1, INV-3, INV-4]
context:
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
  - _bmad-output/health-connect-data-catalog.md
after: [1]
refined: true
hitl: false
risk: medium
---

# Implement pure Kotlin/JVM insight and baseline calculation engine

## Description

Using `1.1`'s pre-configured JVM test setup and `2.1`'s approved rule catalog, implement deterministic formulas, 7-day, 30-day, and 90-day personal baselines, threshold bands, citation metadata, and insufficient-data states inside `:core:insights`, exposing plain serializable outputs for `:app` and `E04`–`E09`.

## Requirements

- **E02-REQ-03 — Pure Kotlin insight engine:** The `:core:insights` module shall implement every rule approved in `2.1` using pure Kotlin with zero Android dependencies.
- **E02-REQ-03b — Personal baseline windows:** The engine shall compute deterministic 7-day, 30-day, and 90-day personal baselines plus threshold bands from caller-supplied time series.
- **E02-REQ-03c — Serializable output contract:** The engine shall emit plain serializable output records carrying value, band, non-diagnostic copy, and citation metadata for `app_state.db` (`AD-3`).
- **E02-REQ-04 — Insufficient-data resilience:** IF input history is shorter than the window or absent, THEN the engine shall return an explicit insufficient-data state without throwing.
- **E02-REQ-05 — No black-box or AI inference:** The `:core:insights` module shall contain zero network calls, zero AI/ML inference libraries, and zero ungrounded diagnostic claims.
- **E02-REQ-06 — Deterministic JVM unit tests:** Each approved formula, baseline window, citation record, and missing-data edge case shall pass repeatable JVM unit tests without an emulator.

## Invariants & Boundaries

- Binding invariants: `INV-1` (zero network privacy), `INV-3` (open reputable-source derivations), `INV-4` (progressive permission resilience).
- Must not change: Keep `:core:insights` independent of `:core:healthdata` and Android SDK (`AD-2`); `:app` combines both modules and persists serialized outputs in `app_state.db`.

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| E02-REQ-03 / 03c | Approved rule inputs from `2.1` | Outputs match reference math, serialize cleanly, and attach exact citation metadata | Automated JVM unit test |
| E02-REQ-03b | Synthetic 7d, 30d, and 90d series | Baseline means/deltas and threshold bands match expected values deterministically | Automated JVM unit test |
| E02-REQ-04 | Empty list or 3 days for a 30d window | Returns explicit insufficient-data state with zero exceptions | Negative JVM unit test |
| E02-REQ-05 | Module dependency & import inspection | Zero Android SDK, network, or AI/ML dependencies in `:core:insights` | Gradle dependency check + layering test |
| E02-REQ-06 | Full `:core:insights:test` run | All unit tests pass without an Android emulator | Gradle CLI |

Verify: Run `:core:insights:test` and confirm zero Android/network dependencies plus 100% passing unit tests across every rule, baseline window, citation, and insufficient-data case approved in `2.1`.

## References

- parent — `_bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/epic-evidence-based-insight-engine.md`, section Requirements
- architecture — `_bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md`, `AD-2`, `AD-3`, Design paradigm and boundaries
- companion — `_bmad-output/health-connect-data-catalog.md`, section 1–7

## Notes

- Prerequisite handoff: Consumes the approved research rule catalog from `2.1` (`epic-evidence-based-insight-engine/research/`).
