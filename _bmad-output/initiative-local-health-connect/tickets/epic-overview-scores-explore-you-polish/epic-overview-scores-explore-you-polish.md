---
id: 13
slug: epic-overview-scores-explore-you-polish
title: Configurable Score Focus Boxes, Today-Aggregated Explore & Clean You Hub
status: done
baseline_revision: 6f546b1c246482b7958450b540f5331d3544eb05
target_version: 0.12.0
created: "2026-12-26"
updated: "2026-12-26"
---

# Epic 13 — Configurable Score Focus Boxes, Today-Aggregated Explore & Clean You Hub

## User-Stated Policy (2-Click Action Rule)
- **Primary policy:** Whatever the user comes to the app for, they should reach and start that action in **2 clicks ideal (max 3 clicks)**.
- Zero clutter banners, zero buried controls, zero misleading raw delta values when the user expects today's total.

## Problem Statement (from v0.11.0 On-Device Review)
1. **Overview (`TodayScreen`)**: Readiness, Cardio load, Biological age, and Sleep score are rendered in a hardcoded 2×2 grid **below** the configurable 4×6 Focus pager. Users cannot choose which of these boxes to show, remove them, or place/reorder them inside the upper Focus grid.
2. **Explore (`ExploreScreen` & `ExploreViewModel`)**: Explore calls `getLatestRecordPerType()` for every metric, displaying single raw delta rows (e.g., `13 steps`, `8 m`, `2 kcal` from `Dec 26, 15:23`) instead of **today's aggregated totals** (`7,006 steps`, `5.3 km`, `293.7 kcal`). The UI also stacks flat single-line rows in one dull box instead of a scannable, well-categorized, 2-click visual experience.
3. **You (`YouScreen`)**: Opens with a redundant top banner (`100% On-Device · Read-Only / No internet permission · No uploads`) that wastes prime above-the-fold space, and the screen feels long and visually basic instead of a polished, compact, 2-click control hub.

## Binding Invariants
- `INV-1`: Zero network permissions or outbound calls.
- `INV-2`: Read-only Health Connect access.
- `INV-3`: Transparent, explainable on-device calculations (score tiles tap through to `ScoreAlgorithmSheet` with exact formulas & weights; zero hidden black-box claims).
- `INV-4`: Strict permission gating — revoked/denied types never leak stale cached rows.

## Stories
1. [Story 13.1 — Configurable Score Focus Boxes](tickets/story-13-1-configurable-score-focus-boxes.md) (`E13-REQ-01`–`E13-REQ-03`)
2. [Story 13.2 — Explore Today-Aggregated Totals & UX Redesign](tickets/story-13-2-explore-today-totals-and-ux.md) (`E13-REQ-04`–`E13-REQ-07`)
3. [Story 13.3 — You Hub Redesign & Banner Removal](tickets/story-13-3-you-hub-redesign.md) (`E13-REQ-08`–`E13-REQ-10`)
