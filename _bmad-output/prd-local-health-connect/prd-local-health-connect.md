---
title: "Local Health Connect App & Widgets — Initiative PRD"
template: prd
version: 1.5.0
status: final
created: "2026-12-19"
updated: "2026-12-19"
sources:
  - ../research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md
  - ../health-connect-data-catalog.md
  - ../design-direction-local-health-connect/design-direction-local-health-connect.md
  - ../design-direction-local-health-connect/DESIGN.md
---

# Local Health Connect App & Widgets — Initiative PRD

## Table of Contents
- [Problem and users](#problem-and-users) — Target audience, Fitbit Air gap, and v1-to-v2 trajectory
- [OKRs](#okrs) — User review validation posture and deferred target bands
- [Scope and non-goals](#scope-and-non-goals) — v1 offline read-only boundary, staged rollout, and v2+ exclusions
- [Invariants](#invariants) — Non-negotiable privacy, read-only, citation, and permission rules
- [Shared nouns and seams](#shared-nouns-and-seams) — Core domain nouns, relationships, and Android external contracts
- [Journeys](#journeys) — Day-1 install, daily widget/Today glance, and Explore deep-dive flows
- [Capabilities Matrix](#capabilities-matrix) — Mapping durable capabilities to vertical delivery epics
- [Epic map](#epic-map) — 10 vertical slices, build-first order, and epic-level notes
- [Deferred decisions and risks](#deferred-decisions-and-risks) — Open questions (`OQ-1`–`OQ-3`) and initiative-wide risks

## Problem and users
This document guides the author, UX design (Sally), architecture (Winston), and story planning (Sofia) based on [technical Health Connect & Glance research](../research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md), the [Health Connect data catalog](../health-connect-data-catalog.md), and the locked [Home Design Direction](../design-direction-local-health-connect/design-direction-local-health-connect.md).

- **Problem:** Existing health apps (including Google Health) bury useful wearable data behind shallow summaries, lack customizable home-screen widgets, and rarely turn raw Health Connect metrics into clear, evidence-backed understanding.
- **Primary users (v1):** The author and open-source Android enthusiasts, led by **Fitbit Air** users who already sync hardware through the official Google Health app into Android Health Connect.
- **Non-users (v1):** iOS users, users seeking cloud sync or social leaderboards, and users wanting manual calorie/food-database logging (deferred to v2+).
- **Why now & stakes:** Open-source v1 proves on-device Health Connect + Jetpack Glance capabilities locally without server/CASA costs before deciding on a v2 expansion to Google Health cloud APIs and a broad multi-platform user base.

## OKRs
- **Validation approach:** The author will collect qualitative reviews directly from initial open-source and Fitbit Air v1 users after shipping an installable Obtainium build with real Health Connect data.
- **Deferred bands (`OQ-1`):** Concrete `Passable`, `Good`, and `Excellent` numeric thresholds and measurement intervals are explicitly deferred to [OQ-1](#deferred-decisions-and-risks) for later discussion after basic v1 dogfooding.

## Scope and non-goals
- **In now (v1 — staged execution):**
  - **Stage 1 (Working Foundation):** 100% offline, server-free Android app (`Kotlin` + `Jetpack Compose` + `Material 3` + `Jetpack Glance`) published via GitHub Releases + Obtainium, accepting Health Connect permissions and displaying all available Health Connect data as basic metrics alongside the locked `Today` Home screen.
  - **Stage 2 (Research-Driven Intelligence & Full UI):** Open institutional research (`E02`) followed by refined UI, dedicated responsive `Glance` widgets (`E04`–`E06`), full `Explore` lenses (`E07`–`E09`), and `You` settings/export (`E10`) surfacing useful, understandable insights without overwhelming users.
  - **3-surface navigation:** **Today** (locked 3-slot carousel + `Today's Track` + tap-to-drill-down sheets), **Explore** (progressive lenses across Recovery/Sleep, Training/Workouts, and Body/Vitals/Catalog), and **You** (sources/devices, permissions, local routine targets, theme/AMOLED, local export).
- **Later (v2+ — when scaling to a vast user base):**
  - **Google Health cloud APIs** and cross-platform support (such as iOS).
  - **Community & challenges** for social accountability.
  - **MyFitnessPal-grade calorie & nutrition logging** to unify all fitness data on one platform.
- **Never / out of v1:**
  - Any `INTERNET` permission, backend server, user account, or cloud API call.
  - Any write, edit, or deletion of records inside Health Connect.
  - Proprietary black-box scores or ungrounded medical claims without open institutional research.
  - Manual food-database logging or social feeds.

## Invariants
- **INV-1 — Zero network privacy:** The v1 app shall declare no Android `INTERNET` permission, ensuring zero outbound network requests.
- **INV-2 — Strict Health Connect read-only:** The v1 app shall read Health Connect records without writing, modifying, or deleting records in Health Connect.
- **INV-3 — Open reputable-source derivations:** WHEN presenting a derived score or interpretation, the v1 app shall cite open research from reputable health institutions using non-diagnostic framing.
- **INV-4 — Progressive permission resilience:** IF a user denies or revokes specific Health Connect permissions, THEN the v1 app shall render all granted metrics cleanly.

## Shared nouns and seams

| Shared Noun | Meaning & Key States | System of Record |
|---|---|---|
| **Health Record** | Normalized local copy of any Health Connect `*Record` (or optional `MedicalResource`) with `dataOrigin` and `Device` provenance (`synced` / `deleted`) | Health Connect (source) → local Room cache |
| **Sync Cursor** | Per-record-type Health Connect `Changes` token and sync timestamp (`active` / `expired-fallback` / `permission-revoked`) | Local Room database |
| **Metric Rule & Citation** | Display pattern (Goal Ring / Value+Pair / Pure Number), personal baseline window, and open institutional reference backing a derived insight | App domain config / Room |
| **Widget Surface** | Configured `Glance` widget instance (`2x2` / `4x2` / `4x3`) bound to selected metrics and Material You dynamic theme (`ready` / `partial-permission` / `stale`) | `Glance` state + Room snapshot |
| **Routine Target** | Local user-set schedule or goal (e.g., target bedtime, daily step goal) stored strictly on-device (`active` / `unset`) | Local DataStore / Room |

```mermaid
erDiagram
    HEALTH_RECORD }o--|| SYNC_CURSOR : "tracked by record type"
    METRIC_RULE_CITATION ||--o{ HEALTH_RECORD : "interprets"
    WIDGET_SURFACE }o--o{ METRIC_RULE_CITATION : "renders"
    WIDGET_SURFACE }o--o{ ROUTINE_TARGET : "compares against"
```

- **External seams (v1):**
  - **Android Health Connect (`connect-client`):** Read-only `Changes` & `readRecords` APIs, runtime permission dialogs, and `ACTION_SHOW_PERMISSIONS_RATIONALE` / `VIEW_PERMISSION_USAGE` manifest contracts.
  - **Android Launcher & Jetpack Glance:** `WorkManager` periodic sync + `.updateAll()` snapshot renders (`RemoteViews` memory caps, `GlanceTheme`).
  - **GitHub Releases + Obtainium:** Signed APK distribution and Android Developer Verification key registration.

```mermaid
flowchart LR
    HC["Android Health Connect (Fitbit / Wearables)"] -->|"Read-only Changes & readRecords"| SYNC["Local Sync Engine + Room Cache (E01)"]
    SYNC -->|"Room Snapshots + WorkManager"| WIDGETS["Jetpack Glance Widgets (E04–E06)"]
    SYNC -->|"Local Queries + Citations (E02)"| APP["Compose App: Today / Explore / You (E03, E07–E10)"]
    GH["GitHub Releases + Obtainium"] -->|"Signed APK Install / Updates"| APP
```

## Journeys

```mermaid
flowchart LR
    J1["UJ-1: Obtainium Install & Permissions (E01)"] --> J2["Basic Today + All Metrics (E03)"]
    J2 --> J3["UJ-2: Daily Widget & Today Glance (E03–E06, E10)"]
    J2 --> J4["UJ-3: Explore Research-Backed Deep Dives (E02, E07–E09)"]
```

- **UJ-1 — Day-1 Obtainium Install & Permission Setup (`E01` → `E03`):** A Fitbit Air / open-source user installs the signed APK via Obtainium, completes the Health Connect rationale and permission flow (plus optional OEM battery exemption), triggers an initial read-only Room sync, and immediately sees their real Health Connect data on `Today`.
- **UJ-2 — Daily Glance on Widgets & Today Home (`E04`–`E06`, `E03`, `E10`):** Throughout the day, the user scans Material You `Glance` home-screen widgets or opens `Today` to check their 3-slot carousel and `Today's Track` (including grayed-out planned workouts and local routine targets), tapping any item to view its detail sheet.
- **UJ-3 — Evidence-Backed Exploration (`E02`, `E07`–`E09`, `E10`):** When the user wants deeper meaning, they open `Explore` to view recovery, sleep, workout, or body trends contextualized by personal baselines and open institutional citations, or open `You` to inspect connected devices/apps, manage permissions, and export local data.

## Capabilities Matrix

| ID | Capability | Owning Epics | OKRs Moved |
|---|---|---|---|
| **CAP-1** | Offline Read-Only Health Connect Sync & Obtainium Delivery | `E01` | `OQ-1` (v1 user reviews) |
| **CAP-2** | Evidence-Based Metric & Insight Synthesis | `E02`, `E07` | `OQ-1` (v1 user reviews) |
| **CAP-3** | Today Home Screen & Basic All-Metric Display | `E03` | `OQ-1` (v1 user reviews) |
| **CAP-4** | Responsive Material You Glance Widgets | `E04`, `E05`, `E06` | `OQ-1` (v1 user reviews) |
| **CAP-5** | Full-Catalog Health, Workout & Clinical Exploration | `E07`, `E08`, `E09` | `OQ-1` (v1 user reviews) |
| **CAP-6** | Local Provenance, Routines, Themes & Data Export | `E10` | `OQ-1` (v1 user reviews) |

## Epic map
**Build order:** Start with **`E01`** (app scaffolding, GitHub + Obtainium release, Health Connect permissions & sync) followed immediately by **`E03`** (locked `Today` Home screen + basic all-metric Health Connect display) so real phone dogfooding starts early. Run **`E02`** institutional research before designing and building **`E04`–`E10`**.

### E01: Health Connect Sync Engine & Obtainium Release
- **Owns:** `CAP-1` (`OQ-1`) · **Needs:** None (first epic).
- **Delivers:** App scaffolding, signed GitHub Releases + Obtainium pipeline, permission/rationale onboarding, OEM battery helper, and offline read-only Room `Changes` delta sync.
- **Done when:** A user installs the APK via Obtainium on a real phone, grants Health Connect permissions, and inspects synced local records across granted data types.
- **Saved for this epic:** Setup app, publish to GitHub, install through Obtainium, accept Health Connect permissions, and pull all Health Connect data reliably.

### E02: Evidence-Based Metric & Insight Research Engine
- **Owns:** `CAP-2` (`OQ-1`) · **Needs:** `E01` real-data validation (runs before `E04`–`E09` UI/builds).
- **Delivers:** Open institutional research synthesis (`bmad-deep-recon`) and a local calculation engine producing personal baselines, threshold interpretations, and cited methodologies.
- **Done when:** Every derived metric or insight carries a verified calculation rule and open institutional citation ready for `Glance` widgets and `Explore` screens.
- **Saved for this epic:** Research each health topic/component with open research from reputable organizations before finalizing advanced UI and features.

### E03: Today Home Screen & Basic All-Metric Display
- **Owns:** `CAP-3` (`OQ-1`) · **Needs:** `E01`.
- **Delivers:** Locked `Today` screen (`HorizontalPager` 3-slot carousel, `Edit (N)` picker, `Today's Track` timeline), tap-to-open detail sheets, and an initial basic viewer showing all synced Health Connect metrics on-device.
- **Done when:** A user sees real Health Connect metrics in the designed Home screen and can inspect any granted Health Connect record type cleanly.
- **Saved for this epic:** Show all Health Connect data as basic metrics with the designed Home page first so real-phone testing can begin immediately.

### E04: Core Activity & Daily Goal Glance Widgets
- **Owns:** `CAP-4` (`OQ-1`) · **Needs:** `E01`, `E02` (for goal/intensity context).
- **Delivers:** Carefully crafted `SizeMode.Responsive` (`2x2`, `4x2`, `4x3`) Glance widgets for daily movement (`Steps`, `Active Burn`, `Distance`, `ActivityIntensity`, configurable rings) with `GlanceTheme` and tap-to-refresh.
- **Done when:** Activity widgets update reliably via `WorkManager` Room snapshots and reflect dynamic wallpaper colors without exceeding `RemoteViews` limits.

### E05: Sleep & Recovery Glance Widgets
- **Owns:** `CAP-4` (`OQ-1`) · **Needs:** `E01`, `E02`.
- **Delivers:** Dedicated responsive Glance widgets surfacing overnight `Sleep` duration/stages and morning `Recovery` signals (`HRV`, `Resting HR`, `SkinTemperature` delta vs. baseline).
- **Done when:** Morning recovery and sleep widgets render clear, non-cluttered overnight insights with graceful handling when sleep or HRV permissions are absent.

### E06: Workouts, Timeline & Quick-Glance Widgets
- **Owns:** `CAP-4` (`OQ-1`) · **Needs:** `E01`, `E02`, `E03`.
- **Delivers:** Responsive Glance widgets for latest/planned workouts (`ExerciseSession`, `PlannedExerciseSession`), weekly intensity load, and compact `Today's Track` progress.
- **Done when:** Users can glance at upcoming/recent workouts and daily progress directly from their launcher and tap straight into the matching in-app view.

### E07: Explore — Sleep, Recovery & Cardio Insights
- **Owns:** `CAP-2`, `CAP-5` (`OQ-1`) · **Needs:** `E01`, `E02`.
- **Delivers:** Progressive `Explore` views for Sleep stages, HRV, Resting HR, Skin Temperature, SpO2, Respiratory Rate, and VO2 Max with 7d/30d/90d personal baselines and visible citations.
- **Done when:** Frequent recovery metrics sit upfront in plain language while full stage/baseline charts stay one tap away without overwhelming the UI.

### E08: Explore — Workouts, Routes & Planned Training
- **Owns:** `CAP-5` (`OQ-1`) · **Needs:** `E01`, `E02`.
- **Delivers:** Deep workout analysis across 61 exercise types (segments, laps, speed/power/cadence charts, GPS `ExerciseRoute` maps), `ActivityIntensity`, and `PlannedExerciseSession` views.
- **Done when:** A Fitbit Air user can inspect any workout's route, splits, HR/intensity zones, and upcoming planned sessions cleanly on-device.

### E09: Explore — Body, Clinical Vitals & Optional Health Vault
- **Owns:** `CAP-5` (`OQ-1`) · **Needs:** `E01`, `E02`.
- **Delivers:** Clean progressive views for Body Composition (7 types), Blood Pressure/Glucose/Temperature, and opt-in toggles for Cycle, read-only Nutrition/Hydration, and experimental FHIR Medical Records.
- **Done when:** Every remaining Health Connect record type (and optional FHIR category) is cleanly inspectable when granted without cluttering default views.

### E10: You Hub — Sources, Routines, Themes & Local Export
- **Owns:** `CAP-6` (`OQ-1`) · **Needs:** `E01`, `E03`.
- **Delivers:** Connected Health Connect app/device provenance (`dataOrigin`, `Device`), permission coverage matrix, local routine targets (e.g., target bedtime for `Today's Track`), Material You/AMOLED settings, and local JSON/CSV export.
- **Done when:** A user can audit which app/watch wrote each metric, configure local routine targets/themes, and export their local cache without network access.

## Deferred decisions and risks

| ID | Open Question / Deferred Decision | Owner | Needed By |
|---|---|---|---|
| **OQ-1** | Concrete `Passable` / `Good` / `Excellent` OKR targets & personal user-review rubric | Author | After Stage 1 (`E01` + `E03`) dogfooding |
| **OQ-2** | Open institutional methodologies & derived metric formulas (`E02` deep research) | Author + Research (`bmad-deep-recon`) | Before `E04`–`E09` UI & implementation |
| **OQ-3** | Progressive UI & navigation design for `Explore`, `You`, and Home detail sheets | Sally (`ux-system` / `ux-epic`) | After `E02` research |

- **Initiative-wide risks:**
  - **Android Developer Verification (2026–2027):** Non-Play Obtainium installs may face OS verification blocks unless package ID and signing key are registered (e.g., Limited Distribution tier) — mitigate in `E01` release setup.
  - **OEM background killing & Health Connect quotas:** Samsung/Xiaomi/OnePlus battery savers can freeze `WorkManager` widget syncs — mitigate via sync-on-app-open, widget tap-to-refresh, and optional battery-unrestricted onboarding in `E01`.
  - **UX bloat from 42+ record types:** Showing raw records everywhere destroys calm clarity — mitigate via Stage 2 research (`E02`) and strict progressive disclosure in `OQ-3`.
