---
type: epic
title: "Core Activity & Daily Goal Glance Widgets"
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
after: [epic-health-connect-sync-and-obtainium, epic-evidence-based-insight-engine]
refined: false
risk: medium
---

# Core Activity & Daily Goal Glance Widgets

## Description

Build the shared Jetpack Glance snapshot infrastructure (`GlanceTheme`, `WorkManager` `.updateAll()` coordinator, off-screen `Canvas` / `Vico` bitmap helpers within `RemoteViews` memory caps) plus `SizeMode.Responsive` (`2x2`, `4x2`, `4x3`) widgets for daily movement (`Steps`, `Active Burn`, `Distance`, `ActivityIntensity`, configurable rings) with tap-to-refresh.

## Outcome

Responsive Material You `Glance` activity widgets update reliably via shared `WorkManager` Room snapshots without exceeding `RemoteViews` limits, providing reusable widget infrastructure for `E05` and `E06`.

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

- Shared Glance foundation (`GlanceTheme`, one-shot Room snapshot reads, `WorkManager` `.updateAll()`, downsampled bitmap rendering) runs within `SessionWorker` and `RemoteViews` memory limits.
- Activity widgets (`2x2`, `4x2`, `4x3`) render `Steps`, `Active Burn`, `Distance`, `ActivityIntensity`, and configurable rings using dynamic wallpaper colors and tap-to-refresh (`ActionCallback` enqueuing `WorkManager`).
- Denied activity permissions degrade cleanly without breaking granted metrics (`INV-4`).
- `E05` and `E06` can reuse the shared Glance snapshot coordinator and bitmap helpers.

## Boundaries

- Non-goal: No continuous Room `Flow` collection inside `provideContent` or inline Health Connect queries inside `ActionCallback`.
- Non-goal: No sleep/recovery widgets (`E05`) or workout/timeline widgets (`E06`).
- Touch point: Android Launcher & Jetpack Glance shared snapshot foundation (`WorkManager`, `GlanceTheme`, bitmap helpers) — owner: `E04`.

## References

- parent — `_bmad-output/initiative-local-health-connect/initiative-local-health-connect.md`, section Capabilities
- prd — `_bmad-output/prd-local-health-connect/prd-local-health-connect.md`, section Epic map (`E04`)
- design — `_bmad-output/design-direction-local-health-connect/DESIGN.md`, section Components (`glance-widget-container`)
- research — `_bmad-output/research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md`, section 4

## Notes

- Decision (2026-12-19): Target Samsung One UI default launcher on latest Android; do not spend scope handling edge-case third-party launchers lacking preview/widget support.
- Parked: Deferred until `E02` research finishes; refine and slice after `E02` (per initiative scope gate).
- Open question: `OQ-2` and `OQ-3` — Final goal/intensity context (`E02`) and widget polish (`Sally`) settle before refining `E04` stories.
