---
id: 1
type: story
title: "Render Today Home screen, 3-surface shell, theme hook, and raw detail sheets"
parent: epic-today-home-and-basic-metrics
covers: [E03-REQ-01, E03-REQ-02, E03-REQ-03, E03-REQ-04, E03-REQ-05, E03-REQ-06, E03-REQ-07, E03-REQ-10]
okrs: []
invariants: [INV-1, INV-3, INV-4]
context:
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
  - _bmad-output/design-direction-local-health-connect/design-direction-local-health-connect.md
  - _bmad-output/design-direction-local-health-connect/design-direction-local-health-connect.html
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
after: ["1.2"]
refined: true
hitl: false
risk: medium
---

# Render Today Home screen, 3-surface shell, theme hook, and raw detail sheets

## Description

Consuming `1.2`'s synced `health_cache.db` and read-only repositories, build the `Today / Explore / You` Compose root shell, dynamic monochrome theme hook, canonical internal deep-link URIs, 3-slot `Today` carousel with `Edit (N)` persistence in `app_state.db`, `Today's Track` timeline spine, and raw tap-to-open detail sheets.

## Requirements

- **E03-REQ-01 — Three-surface navigation shell:** The `:app` module shall render `Today`, `Explore` (hosting Stage 1's all-metric viewer), and `You` placeholder tabs.
- **E03-REQ-02 — Monochrome dynamic theme hook:** The `:core:designsystem` module shall apply dynamic wallpaper colors, four fallback seeds (Sage, Ocean, Terracotta, Lilac), and Light/Dark/AMOLED modes.
- **E03-REQ-03 — Three-slot metric carousel:** The `Today` screen shall render a `HorizontalPager` displaying three slots per page using the three `DESIGN.md` display rules.
- **E03-REQ-04 — Configurable pinned slots:** WHEN the user updates slots via `Edit (N)`, the app shall persist pinned selections in `app_state.db` via an explicit Room migration.
- **E03-REQ-05 — Today's Track timeline spine:** The `Today` screen shall render recorded daily events chronologically on a vertical spine without inventing planned sleep records.
- **E03-REQ-05b — Routine-target consumer hook:** The `Today` screen shall expose a local routine-target consumer contract so `E10` renders grayed-out schedule items on the dashed spine.
- **E03-REQ-06 — Raw values before research:** WHILE `E02` has not shipped verified rules, the `Today` screen shall show raw Health Connect values without derived scores.
- **E03-REQ-07 — Tap-to-open detail sheets:** WHEN the user taps a carousel slot or timeline row, the `Today` screen shall open a raw metric detail sheet.
- **E03-REQ-10 — Stable deep-link URI constants:** The navigation layer shall publish canonical internal deep-link URIs for `Today's Track` and a basic workout detail route for `E06` and `E08`.

## Invariants & Boundaries

- Binding invariants: `INV-1` (zero network privacy), `INV-3` (open reputable-source derivations — raw values only here), `INV-4` (progressive permission resilience).
- Must not change: Use PRD `Today / Explore / You` tab labels instead of `DESIGN.md`'s `Today / Vitals / Workouts`; never use destructive Room migrations on `app_state.db`.
- Scope handoff: `3.2` fills the `Explore` Stage 1 all-metric viewer; `E06` consumes the deep-link URIs; `E08` upgrades the workout destination without changing its URI; `E10` plugs into the theme and routine-target hooks.

## Verification

| Case / ID | Input / Condition | Expected Observable Output | Check Method |
| --- | --- | --- | --- |
| E03-REQ-01 | Root shell navigation taps | `Today`, `Explore`, and `You` switch reliably with Stage 1 placeholders | Compose UI test |
| E03-REQ-02 | Dynamic color off + each fallback seed & mode | Sage, Ocean, Terracotta, Lilac render in Light, Dark, and `#000000` AMOLED | Compose UI / screenshot check |
| E03-REQ-03 / 06 | Sample Activity, Sleep, and HRV data | 3 slots/page obey Goal Ring, Value+Pair, and Pure Number rules with zero derived scores | Compose UI test |
| E03-REQ-04 | Pin/unpin slots in `Edit (N)` + recreate DB/VM | Updated pages persist across restart via explicit `app_state.db` migration | Room migration + UI test |
| E03-REQ-05 / 05b / 07 | Recorded events + sample routine target + tap | Spine renders recorded items solid, sample routine target dashed/muted, tap opens raw sheet | Compose UI test |
| E03-REQ-10 | Resolve `Today's Track` and workout URIs | Both canonical internal URIs navigate to matching in-app destinations | Navigation unit test |

Verify: Run the Compose UI and navigation test suite and confirm `Today / Explore / You`, monochrome themes, 3-slot carousel editing, `Today's Track`, raw detail sheets, and canonical deep-link URIs all pass with zero derived scores.

## References

- parent — `_bmad-output/initiative-local-health-connect/tickets/epic-today-home-and-basic-metrics/epic-today-home-and-basic-metrics.md`, section Requirements
- design — `_bmad-output/design-direction-local-health-connect/DESIGN.md`, section Brand & Style, Colors, Typography, Shapes, Components
- design — `_bmad-output/design-direction-local-health-connect/design-direction-local-health-connect.md`, section Comp and inspiration dissection
- mockup — `_bmad-output/design-direction-local-health-connect/design-direction-local-health-connect.html`, locked Home prototype
- architecture — `_bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md`, `AD-2`–`AD-4`, Contract index

## Notes

- Decision (2026-12-19): Verified via automated Compose UI tests (`hitl = false`); hands-on Samsung One UI dogfooding covers both `3.1` and `3.2` in Story `3.2`.
- Parked: `OQ-3` — Home detail-sheet visual polish waits for Sally (`ux-system` / `ux-epic`) after `E02` research completes.
