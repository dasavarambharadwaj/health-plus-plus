---
type: epic
title: "Today Home Screen & Basic All-Metric Display"
parent: initiative-local-health-connect
covers: [CAP-3]
okrs: []
invariants: [INV-1, INV-2, INV-3, INV-4]
sources:
  - _bmad-output/initiative-local-health-connect/initiative-local-health-connect.md
  - _bmad-output/prd-local-health-connect/prd-local-health-connect.md
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
  - _bmad-output/design-direction-local-health-connect/design-direction-local-health-connect.md
companions:
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
  - _bmad-output/design-direction-local-health-connect/design-direction-local-health-connect.md
  - _bmad-output/design-direction-local-health-connect/design-direction-local-health-connect.html
  - _bmad-output/health-connect-data-catalog.md
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
after: [epic-health-connect-sync-and-obtainium]
refined: true
risk: medium
---

# Today Home Screen & Basic All-Metric Display

## Description

Deliver the `health ++` `Today` screen (`HorizontalPager` 3-slot carousel, `Edit (N)` picker persisted in `app_state.db`, `Today's Track` timeline spine) on the `Today / Explore / You` Compose navigation shell, tap-to-open raw detail sheets, and an initial basic viewer showing every granted Health Connect metric from `health_cache.db` (no derived scores until `E02` research completes) so Stage 1 dogfooding runs on real phone data.

## Outcome

The author views raw Health Connect metrics inside the locked `Today` Home screen and inspects every granted record type on their phone, exposing `Today's Track` state, stable deep-link URIs, theme hooks, and routine-target hooks for later epics.

## OKRs

| ID | Measure | Baseline | Passable | Good | Excellent | How Measured | Owning Stories |
| --- | --- | --- | --- | --- | --- | --- | --- |
| OQ-1 | Qualitative user review validation from initial open-source & Fitbit Air v1 users | None (pre-v1) | Deferred (`OQ-1`) | Deferred (`OQ-1`) | Deferred (`OQ-1`) | Direct qualitative feedback after Stage 1 Obtainium dogfooding | S2 |

## Invariants

- **INV-1 — Zero network privacy:** The v1 app shall declare no Android `INTERNET` permission, ensuring zero outbound network requests.
- **INV-2 — Strict Health Connect read-only:** The v1 app shall read Health Connect records without writing, modifying, or deleting records in Health Connect.
- **INV-3 — Open reputable-source derivations:** WHEN presenting a derived score or interpretation, the v1 app shall cite open research from reputable health institutions using non-diagnostic framing.
- **INV-4 — Progressive permission resilience:** IF a user denies or revokes specific Health Connect permissions, THEN the v1 app shall render all granted metrics cleanly.

## Requirements

- **E03-REQ-01 — Three-surface navigation shell:** The `:app` module shall render a Compose root shell with `Today`, `Explore` (hosting Stage 1's all-metric viewer), and `You` placeholder tabs.
- **E03-REQ-02 — Monochrome dynamic theme hook:** The `:core:designsystem` module shall apply `DESIGN.md` dynamic wallpaper colors, four fallback seeds, and Light, Dark, and AMOLED modes via a theme hook.
- **E03-REQ-03 — Three-slot metric carousel:** The `Today` screen shall render a `HorizontalPager` displaying three metric slots per page using the three `DESIGN.md` display rules.
- **E03-REQ-04 — Configurable pinned slots:** WHEN the user changes slots via `Edit (N)`, the app shall persist pinned selections in `app_state.db` (explicit Room migration, no destructive fallback).
- **E03-REQ-05 — Today's Track timeline spine:** The `Today` screen shall display daily recorded events chronologically on a vertical spine and expose a routine-target consumer contract for `E10`.
- **E03-REQ-06 — Raw values before research:** WHILE `E02` has not delivered verified rules, the `Today` screen shall display raw Health Connect values without derived scores. (`INV-3`)
- **E03-REQ-07 — Tap-to-open detail sheets:** WHEN the user taps a carousel slot or timeline row, the `Today` screen shall open a raw metric detail sheet.
- **E03-REQ-08 — Basic all-metric viewer:** The app shall list every granted synced Health Connect record type grouped by category with source provenance from `health_cache.db`.
- **E03-REQ-09 — Denied permission empty state:** IF a metric permission is denied or revoked, THEN the UI shall show a grant affordance while keeping granted metrics visible. (`INV-4`)
- **E03-REQ-10 — Stable deep-link URI constants:** The navigation layer shall publish canonical internal deep-link URIs for `Today's Track` and a basic workout detail route upgraded later by `E08`.
- **E03-REQ-11 (OQ-1) — Stage 1 dogfooding flow:** The `Today` screen and basic metric viewer shall render real synced records on Samsung One UI to gather Stage 1 feedback.
- **E03-REQ-12 — Full available metric catalog on Today:** The `Today` Focus grid and picker shall expose all 42 synced Health Connect record types from `health_cache.db` using human-readable titles (no Kotlin `*Record` class names), rather than limiting `Today` to the initial 12-metric pool. (`INV-4`)
- **E03-REQ-13 — Latest available and multi-day data on Today:** WHEN a metric or timeline has no record inside today's local date window, THEN the `Today` screen shall surface the latest available cached value with its date/timestamp and allow browsing all available cached dates and records on `Today` and `Today's Track`, showing raw values only until `E02` rules apply. (`INV-3`, `INV-4`)

## Story Coverage Matrix

| Story | Chunky Vertical Slice | Requirements Covered | Binding Invariants | OKRs Moved |
| --- | --- | --- | --- | --- |
| **S1** | `Today / Explore / You` shell, dynamic theme, 3-slot carousel, `Edit (N)`, `Today's Track`, deep-links, and raw detail sheets | `E03-REQ-01`, `E03-REQ-02`, `E03-REQ-03`, `E03-REQ-04`, `E03-REQ-05`, `E03-REQ-06`, `E03-REQ-07`, `E03-REQ-10` | `INV-1`, `INV-3`, `INV-4` | `OQ-1` |
| **S2** | Basic all-metric viewer with provenance and partial-permission grant affordances (`hitl` dogfood check) | `E03-REQ-08`, `E03-REQ-09`, `E03-REQ-11` | `INV-1`, `INV-2`, `INV-4` | `OQ-1` |
| **S3** | All available Health Connect data on `Today` (all 42 record types in picker/grid + latest available readings with timestamps and multi-day browsing) | `E03-REQ-12`, `E03-REQ-13` | `INV-1`, `INV-2`, `INV-3`, `INV-4` | `OQ-1` |

## Done when

- Compose root shell renders `Today`, `Explore`, and `You` tabs using `DESIGN.md` dynamic monochrome tokens (`E03-REQ-01`, `E03-REQ-02`).
- `Today` displays the 3-slot `HorizontalPager` carousel, `Edit (N)` picker persisted in `app_state.db`, `Today's Track` spine, and raw tap-to-open detail sheets with zero derived scores (`INV-3`, `E03-REQ-03`–`E03-REQ-07`).
- Basic all-metric viewer inspects every granted Health Connect record type with provenance and shows grant affordances for denied types (`INV-4`, `E03-REQ-08`, `E03-REQ-09`).
- Canonical internal deep-link URI constants, theme hook, and routine-target consumer contract are exposed for downstream epics (`E03-REQ-10`, `E03-REQ-02`, `E03-REQ-05`).
- Author completes Stage 1 dogfooding on real Health Connect data (`OQ-1`, `E03-REQ-11`).
- `Today` exposes all available cached Health Connect record types (42 catalog types) and surfaces latest available readings with timestamps plus multi-day browsing when today has no records (`E03-REQ-12`, `E03-REQ-13`, `INV-3`, `INV-4`).

## Boundaries

- Non-goal: No derived sleep, readiness, or training scores until `E02` supplies cited formulas (`INV-3`).
- Non-goal: No Glance home-screen widgets (`E04`–`E06`), full `Explore` lenses (`E07`–`E09`), or `You` settings/export UI (`E10`).
- Non-goal: Do not use `Today / Vitals / Workouts` tab labels from `DESIGN.md`; PRD `Today / Explore / You` governs.
- Touch point: Compose root navigation shell, theme wrapper, `Today's Track` state, and canonical deep-link URI constants — owner: `E03`.

## References

- parent — `_bmad-output/initiative-local-health-connect/initiative-local-health-connect.md`, section Capabilities
- prd — `_bmad-output/prd-local-health-connect/prd-local-health-connect.md`, section Epic map (`E03`)
- architecture — `_bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md`, `AD-2`–`AD-4`, Contract index
- design — `_bmad-output/design-direction-local-health-connect/DESIGN.md`, section Brand & Style, Colors, Typography, Shapes, Components
- companion — `_bmad-output/health-connect-data-catalog.md`, section 1–9
- mockup — `_bmad-output/design-direction-local-health-connect/design-direction-local-health-connect.html`, locked Home prototype

## Notes

- Decision (2026-12-19): Sequencing — `S1` waits on `1.2` (`E01.2` synced cache and repositories); `S2` waits on `S1` (shell, `Explore` route host, and theme wrapper).

- Decision (2026-12-19): Navigation uses PRD `Today / Explore / You` (`DESIGN.md` supplies visual design language only).
- Decision (2026-12-19): Stage 1 shows raw Health Connect metrics only (no derived sleep score or unresearched interpretations until `E02` lands).
- Decision (2026-12-19): No epic PRD needed for Stage 1 — `DESIGN.md`, locked HTML prototype, PRD, and Architecture Spine already lock the screens and contracts.
- Decision (2026-12-25): Scope correction (`S3` / `3.3`) — Expand `Today` beyond today's date window and the initial 12-metric pool so users can see all available cached Health Connect data on `Today` (all 42 record types plus latest-available fallback with timestamps and multi-day browsing). Keeps `S1`/`S2` history intact and preserves `E07`–`E09` ownership of deep-dive insights, routes/splits, baselines, citations, and optional FHIR Health Vault.
- Parked: `OQ-3` — Home detail-sheet visual polish waits for Sally (`ux-system` / `ux-epic`) after `E02` research completes.
