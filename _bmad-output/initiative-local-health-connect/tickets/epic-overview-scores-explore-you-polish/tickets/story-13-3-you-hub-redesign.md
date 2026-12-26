---
title: You Hub Redesign and Removal of Redundant Privacy Banner
type: feature
ticket: story-13-3-you-hub-redesign
created: "2026-12-26"
status: done
baseline_revision: 6f546b1c246482b7958450b540f5331d3544eb05
route: full
route_source: auto
risk: low
context:
  - app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/you/YouScreen.kt
  - app/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/TodayShellComposeTest.kt
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Traces:** E13-REQ-08, E13-REQ-09, E13-REQ-10, INV-1, INV-2, INV-3, INV-4

**Problem:** The `You` page wastes its top viewport on a `"100% On-Device · Read-Only / No internet permission · No uploads · Tap for details"` banner and feels visually heavy and long instead of a crisp, 2-click personal hub.

**Approach:** Remove the top privacy banner completely (privacy rationale remains 1 tap away inside the compact `Data & System` menu row), lead immediately with sleek interactive `Permissions` + `Insights` ring cards and a 2-up Quick Actions row (`Diagnostics` + `Export CSV`), followed by tightened, cohesive M3 Expressive grouped cards for `Appearance`, `Daily Goals`, `Profile`, `Rough Estimates`, `Data Sources`, and `Tools & Privacy`.

## Boundaries & Constraints

**Always:** Preserve existing test tags (`you_screen`, `you_permissions_ring`, `you_rules_ring`, `you_swatch_*`, `you_mode_*`, `you_rough_estimates_card`, `you_open_diagnostics`, `you_reopen_onboarding`, `you_open_rationale`) and full Light / Dark / AMOLED / Dynamic theme compatibility.

**Never:**
- Never show the top `"100% On-Device · Read-Only"` banner on `YouScreen`.
- Never force users to scroll through 6 giant cards just to reach Diagnostics, Permissions, or Export (2-click rule).

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| E13-REQ-08 | Open You tab | Default state | No top `"100% On-Device · Read-Only"` banner; clean header + interactive Permissions/Insights rings + Quick Actions visible above the fold | None |
| E13-REQ-09 | Theme & mode switching | Tap swatch / mode pill | Updates live with clean M3E tonal hierarchy | None |
| E13-REQ-10 | Quick access to Diagnostics / Onboarding / Rationale | Tap row or quick pill | Opens destination in 1 click from You (2 clicks from anywhere in app) | None |

</frozen-after-approval>

## Code Map
- `app/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/features/you/YouScreen.kt` -- Remove top privacy banner, polish visual hierarchy, add compact top quick-action strip (`Sync status`, `Permissions`, `Export CSV`), refine `Appearance`, `Goals`, `Profile`, `Sources`, and `Tools & Privacy` cards
- `app/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/TodayShellComposeTest.kt` -- Remove assertion for deleted top banner and assert clean You hub behavior

## Tasks & Acceptance
**Execution:**
- [ ] `YouScreen.kt` -- Remove `privacy_shield` top banner, add sleek compact horizontal layout for rings + 1-tap quick action pills, tighten card padding, section headers, and visual rhythm across Appearance / Daily Goals / Profile / Rough Estimates / Sources / Tools
- [ ] `TodayShellComposeTest.kt` -- Assert `"100% On-Device · Read-Only"` banner is absent and all interactive You actions remain reachable

**Acceptance Criteria:**
- E13-REQ-08: WHEN the user opens the You tab, the system shall NOT display the top `"100% On-Device · Read-Only"` banner.
- E13-REQ-09: WHEN the user views the top fold of You, the system shall display Permissions, Insights, Quick Actions, and Appearance controls immediately.
- E13-REQ-10: WHEN the user navigates to Diagnostics, Permissions/Onboarding, or Privacy Rationale from any tab, the system shall complete the action in at most 2 clicks.
