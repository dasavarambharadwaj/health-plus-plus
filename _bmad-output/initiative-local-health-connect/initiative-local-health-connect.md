---
type: initiative
title: "Local Health Connect App & Widgets"
okrs: []
sources:
  - _bmad-output/prd-local-health-connect/prd-local-health-connect.md
  - _bmad-output/design-direction-local-health-connect/design-direction-local-health-connect.md
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
  - _bmad-output/research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md
  - _bmad-output/health-connect-data-catalog.md
companions:
  - _bmad-output/prd-local-health-connect/prd-local-health-connect.md
  - _bmad-output/design-direction-local-health-connect/DESIGN.md
  - _bmad-output/design-direction-local-health-connect/design-direction-local-health-connect.md
  - _bmad-output/design-direction-local-health-connect/design-direction-local-health-connect.html
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
risk: medium
---

# Local Health Connect App & Widgets

## Description

Deliver a 100% local, zero-server Android application (`Kotlin`, `Jetpack Compose`, `Material 3`, `Jetpack Glance`, `Room`, `WorkManager`) distributed via GitHub Releases and Obtainium that reads Google Health Connect data offline, ships a calm Material You `Today` home and full metric viewer early for real-phone dogfooding, and builds evidence-based insights, responsive home-screen widgets, `Explore` deep dives, and `You` local provenance controls in Stage 2, grounded in [the Initiative PRD](_bmad-output/prd-local-health-connect/prd-local-health-connect.md) and [the Design Direction](_bmad-output/design-direction-local-health-connect/design-direction-local-health-connect.md).

## Outcome

Fitbit Air and open-source Android users replace shallow health summaries with a private, on-device Health Connect app and Material You widget suite backed by cited open research and verified through qualitative initial user reviews.

## OKRs

<!-- Concrete numeric Passable/Good/Excellent bands and intervals are deferred to OQ-1 after Stage 1 (E01 + E03) dogfooding. -->

| ID | Measure | Baseline | Passable | Good | Excellent | How Measured | Owning Children |
| --- | --- | --- | --- | --- | --- | --- | --- |
| OQ-1 | Qualitative user review validation from initial open-source & Fitbit Air v1 users | None (pre-v1) | Deferred (`OQ-1`) | Deferred (`OQ-1`) | Deferred (`OQ-1`) | Direct qualitative feedback after shipping installable Obtainium build with real Health Connect data | `E01`–`E10` |

## Capabilities

| ID | Capability / Workstream | Owning Children | OKRs Moved |
| --- | --- | --- | --- |
| CAP-1 | Offline Read-Only Health Connect Sync & Obtainium Delivery | `E01` | `OQ-1` (v1 user reviews) |
| CAP-2 | Evidence-Based Metric & Insight Synthesis | `E02`, `E07` | `OQ-1` (v1 user reviews) |
| CAP-3 | Today Home Screen & Basic All-Metric Display | `E03` | `OQ-1` (v1 user reviews) |
| CAP-4 | Responsive Material You Glance Widgets | `E04`, `E05`, `E06` | `OQ-1` (v1 user reviews) |
| CAP-5 | Full-Catalog Health, Workout & Clinical Exploration | `E07`, `E08`, `E09` | `OQ-1` (v1 user reviews) |
| CAP-6 | Local Provenance, Routines, Themes & Data Export | `E10` | `OQ-1` (v1 user reviews) |

## Invariants

- **INV-1 — Zero network privacy:** The v1 app shall declare no Android `INTERNET` permission, ensuring zero outbound network requests.
- **INV-2 — Strict Health Connect read-only:** The v1 app shall read Health Connect records without writing, modifying, or deleting records in Health Connect.
- **INV-3 — Open reputable-source derivations:** WHEN presenting a derived score or interpretation, the v1 app shall cite open research from reputable health institutions using non-diagnostic framing.
- **INV-4 — Progressive permission resilience:** IF a user denies or revokes specific Health Connect permissions, THEN the v1 app shall render all granted metrics cleanly.

## Done when

- Stage 1 APK installs via GitHub Releases and Obtainium on a physical Android phone, syncs granted Health Connect records into Room offline (`INV-1`, `INV-2`), and renders the locked `Today` screen plus basic all-metric views (`E01`, `E03`).
- Open institutional research rules and citations back every derived score, threshold, and baseline (`E02`, `INV-3`).
- Responsive `Glance` widgets (`2x2`, `4x2`, `4x3`) refresh from Room snapshots via `WorkManager` using dynamic wallpaper colors without exceeding `RemoteViews` limits (`E04`–`E06`).
- Progressive `Explore` lenses and `You` provenance, routine target, theme, and local JSON/CSV export views operate offline across partial permissions (`E07`–`E10`, `INV-4`).
- Qualitative v1 user review feedback is collected and numeric OKR bands (`OQ-1`) are evaluated for v1-to-v2 decisions.

## Boundaries

- Non-goal: Any `INTERNET` permission, backend server, user account, or Google Health cloud API call in v1 (deferred to v2+).
- Non-goal: Any write, edit, or deletion of records inside Android Health Connect.
- Non-goal: Proprietary black-box health scores or ungrounded medical/diagnostic claims.
- Non-goal: iOS / cross-platform support, community/challenges, and manual food-database calorie logging (deferred to v2+).
- Touch point: Android Health Connect (`connect-client` alpha SDK for `ActivityIntensityRecord`, read-only APIs, `Changes` tokens, runtime permissions) — consumed/synced; owner: `E01` (optional experimental FHIR `MedicalResource` sync/storage deferred to `E09`).
- Touch point: GitHub Releases + Obtainium pipeline — configured/published; owner: `E01` (Android Developer Verification deferred per Decision 2026-12-19).
- Touch point: Android Launcher & Jetpack Glance (`WorkManager` periodic snapshots, `GlanceTheme`, off-screen bitmap rendering) — configured/rendered; owner: `E04` (shared Glance snapshot foundation, consumed by `E05`, `E06`).
- Touch point: Compose root navigation shell (`Today`, `Explore`, `You`), theme wrapper, `Today's Track` state, and deep-link routes — owned by `E03` (consumed by `E06`, `E07`–`E10`); shared `Explore` shell and citation/baseline components owned by `E07` (consumed by `E08`, `E09`).
- Touch point: Local DataStore / Room routine targets & local JSON/CSV export — stored/exported on-device; owner: `E10`.

## References

- prd — `_bmad-output/prd-local-health-connect/prd-local-health-connect.md`, section Capabilities Matrix & Epic map
- design — `_bmad-output/design-direction-local-health-connect/DESIGN.md`, section Brand & Style, Colors, Typography, Shapes, Components
- design — `_bmad-output/design-direction-local-health-connect/design-direction-local-health-connect.md`, section Comp and inspiration dissection
- mockup — `_bmad-output/design-direction-local-health-connect/design-direction-local-health-connect.html`, locked Home & widget visual prototype
- companion — `_bmad-output/health-connect-data-catalog.md`, verified Health Connect SDK record catalog
- research — `_bmad-output/research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md`, section 1–7
- architecture — `_bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md`, `AD-1`–`AD-7`, module scaffold & stack

## Notes

- Decision (2026-12-19): Build order locked to `E01` -> `E03` -> `E02` -> `E04`–`E10` per PRD Epic map so real-phone Obtainium dogfooding with raw Health Connect data precedes `E02` research and Stage 2 UI/widget/Explore builds.
- Decision (2026-12-19): App display name is `health ++`; lowercase Android `applicationId` and Kotlin namespace are locked to `io.github.dasavarambharadwaj.healthplusplus` (GitHub username `dasavarambharadwaj`).
- Decision (2026-12-19): Scope gate — refine and slice only through research (`E01`, `E03`, `E02`) now; keep `E04`–`E10` parked unrefined until `E02` research finishes.
- Decision (2026-12-19): Adopt [the Architecture Spine](_bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md) (`AD-1`–`AD-7`, lean 4-module core, separate `health_cache.db` and `app_state.db`, read-only public-getter mapping, single HC guard, snapshot-driven Glance).
- Decision (2026-12-19): Try latest compatible Android/Kotlin/Gradle versions first during `E01` (superseding the spine's conservative `Kotlin 2.4.20` / `AGP 9.4.1` note); fall back to OpenVitals's verified versions only if incompatibilities or runtime bugs occur.
- Decision (2026-12-19): Ignore Android Developer Verification registration for now (regional pilot only in BR/ID/SG/TH; global rollout is 2027+, and F-Droid/Obtainium installs currently work). Revisit only if enforcement blocks installs.
- Decision (2026-12-19): Primary dogfooding device runs latest Android on Samsung One UI default launcher (built-in Health Connect framework); do not spend v1 scope on edge-case third-party launchers for Glance widgets.
- Decision (2026-12-19): PRD takes precedence over `DESIGN.md` for navigation; v1 uses 3-surface navigation (`Today`, `Explore`, `You`), while `DESIGN.md` and `design-direction-local-health-connect.md` supply visual design language only.
- Decision (2026-12-19): Standard Android OS device lock is sufficient for v1; no extra app-level biometric/PIN lock or extra Room encryption layer is required.
- Decision (2026-12-19): `E01` starts on the Health Connect alpha SDK (`connect-client:1.2.0-alpha06` or latest checked on Maven) so `ActivityIntensityRecord` is available from the start; optional experimental FHIR `MedicalResource` storage and sync are deferred to `E09`.
- Decision (2026-12-19): Stage 1 (`E01` + `E03`) shows raw Health Connect metrics only (no derived sleep/health scores until `E02` lands per `INV-3`). `E06` deep-links to `E03`'s basic workout view first (upgraded when `E08` ships); `E07`–`E09` build on `E03`'s Compose nav shell with `E07` owning shared `Explore` shell and citation/baseline UI; `E10` consumes `E03`'s `Theme` preference hook and routine target contract.
- Decision (2026-12-19): Approved pre-research epic breakdowns — `E01` (`1.1` → `1.2`), `E03` (`3.1` → `3.2`, automated Compose tests on `3.1` and phone dogfood in `3.2`), and `E02` (`2.1` → `2.2`, parallel with `E03` after `1.2`); `E04`–`E10` stay parked unrefined until `E02` completes.
- Decision (2026-12-25): Local pre-push phone testing uses lightweight CLI Gradle + Android Wireless Debugging (`adb`) only via `scripts/phone_preview.sh` (no Android Studio, no local QR server).
- Decision (2026-12-25): Adopt **Material 3 Expressive** (`MaterialExpressiveTheme` + `MotionScheme.expressive()`) with the Google Health fixed **4×6** grid (`4` cols × `6` rows per page, `417dp` locked height). Locked naming: **`metric box small`** (`1×2`) and **`metric box large`** (`3×2`). Unlimited large/small boxes with drag-and-drop editing, automatic Page 3+ overflow, and **pull-to-refresh** sync (no `Sync` pill button). Preserves `INV-1`–`INV-4` (raw values only until `E02` ships).
- Decision (2026-12-25): Scope correction for `Today` (`E03`) — `Today` is no longer restricted to today's date window or the initial 12-metric pool. Add `E03` Story `3.3` (`E03-REQ-12`, `E03-REQ-13`) so `Today` exposes all available cached Health Connect data across all 42 record types (reusing human-readable catalog titles) and surfaces latest available readings with timestamps plus multi-day browsing when today has no records. `E07`–`E09` still own rich deep-dive insights, routes/splits, baselines, citations, and optional FHIR Health Vault.
- Open question: `OQ-1` — Define concrete `Passable`, `Good`, and `Excellent` OKR thresholds and user-review rubric after Stage 1 (`E01` + `E03`) dogfooding (Owner: Author).
- Open question: `OQ-2` — Synthesize open institutional methodologies and derived metric formulas via `bmad-deep-recon` in `E02` before refining or building `E04`–`E10` (Owner: Author + Research).
- Open question: `OQ-3` — Design progressive UI and navigation for `Explore`, `You`, and Home detail sheets in Sally (`ux-system` / `ux-epic`) after `E02` research (Owner: Sally).
- Open question: Technical smoke check — Confirm on the Author's latest Android / Samsung One UI Obtainium install whether Enhanced Confirmation Mode gates `READ_HEALTH_DATA_IN_BACKGROUND` or `READ_HEALTH_DATA_HISTORY`, and measure empirical background Health Connect quotas during `E01` (Owner: Author / `E01`).
