---
title: "Local Health Connect App & Widgets — Architecture Spine"
template: arch-spine
label: "Architecture Spine"
version: 1.0.0
status: final
created: "2026-12-19"
updated: "2026-12-19"
sources:
  - ../initiative-local-health-connect.md
  - ../../prd-local-health-connect/prd-local-health-connect.md
  - ../../design-direction-local-health-connect/DESIGN.md
  - ../../design-direction-local-health-connect/design-direction-local-health-connect.md
  - ../../health-connect-data-catalog.md
  - ../../research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md
---

# Local Health Connect App & Widgets — Architecture Spine

## Table of Contents

- [Context and inherited invariants](#context-and-inherited-invariants) — Driving initiative, PRD, invariants, and settled decisions
- [Coupling radar](#coupling-radar) — Cross-epic patterns extracted from PRD and epic notes
- [Design paradigm and boundaries](#design-paradigm-and-boundaries) — Module topology, ownership, and dependency direction
- [Invariants and decisions](#invariants-and-decisions) — Binding `AD-n` architecture decisions
- [Consistency conventions](#consistency-conventions) — Shared naming, storage, error, and concurrency rules
- [Stack](#stack) — Verified platform and library versions
- [Structural seed and operations](#structural-seed-and-operations) — Build/release rails, scaffold, and core entity model
- [Contract index](#contract-index) — Cross-epic contract pointer table
- [Capability map](#capability-map) — Mapping `E01`–`E10` to modules and decisions
- [Explicitly deferred decisions](#explicitly-deferred-decisions) — Decisions owned by child `arch-epic` runs
- [Open questions](#open-questions) — Unsettled `E01` inputs

## Context and inherited invariants

This spine governs all 10 epics of [Local Health Connect App & Widgets](../initiative-local-health-connect.md) and [the Initiative PRD](../../prd-local-health-connect/prd-local-health-connect.md), styled by [DESIGN.md](../../design-direction-local-health-connect/DESIGN.md) and [design-direction-local-health-connect.md](../../design-direction-local-health-connect/design-direction-local-health-connect.md). Health Connect record shapes come from [health-connect-data-catalog.md](../../health-connect-data-catalog.md), and platform limits come from [the technical research report](../../research-android-health-connect-and-jetpack-glanc/research-android-health-connect-and-jetpack-glanc.md).

- **Greenfield status:** No Android source code exists yet; `E01` creates the Gradle project scaffold.
- **Clean-room reference:** `Hale-MTU/OpenVitals` (`AGPL-3.0-or-later`) was inspected strictly for Health Connect failure modes and architectural patterns; zero code, assets, or features are copied.
- **OKR target (`OQ-1`):** Qualitative reviews from initial Fitbit Air and open-source v1 users; numeric `Passable`, `Good`, and `Excellent` bands defer until after Stage 1 (`E01` + `E03`) dogfooding.
- **Inherited binary invariants** (from [the Initiative PRD](../../prd-local-health-connect/prd-local-health-connect.md#invariants)):
  - **Zero network privacy (`INV-1`):** No Android `INTERNET` permission; zero outbound network requests.
  - **Strict Health Connect read-only (`INV-2`):** Read Health Connect records without writing, modifying, or deleting records in Health Connect.
  - **Open reputable-source derivations (`INV-3`):** Derived scores or interpretations cite open institutional research using non-diagnostic framing.
  - **Progressive permission resilience (`INV-4`):** Denied or revoked permissions degrade only those metrics; granted metrics still render.
- **Pre-settled initiative choices:**
  - Build order: `E01` → `E03` → `E02` → `E04`–`E10`; Stage 1 (`E01` + `E03`) displays raw Health Connect metrics only.
  - Navigation: PRD `Today / Explore / You` overrides `DESIGN.md` tab labels.
  - Security: Standard Android OS device lock suffices; no app-level PIN/biometric lock or extra Room encryption layer.
  - SDK posture: Health Connect alpha (`connect-client:1.2.0-alpha06` for `ActivityIntensityRecord`); optional experimental FHIR `MedicalResource` storage and sync defer to `E09`.
  - Distribution: Signed APK published via GitHub Releases and Obtainium.
- **Shared nouns** (from [the Initiative PRD](../../prd-local-health-connect/prd-local-health-connect.md#shared-nouns-and-seams)): **Health Record**, **Sync Cursor**, **Metric Rule & Citation**, **Widget Surface**, and **Routine Target**.

## Coupling radar

Sweeping `Saved for this epic` and cross-epic notes in [the Initiative PRD](../../prd-local-health-connect/prd-local-health-connect.md#epic-map) and [tickets.toml](../tickets/tickets.toml) surfaces six cross-cutting signals:

| Cross-Cutting Signal | Epics Coupled | Architectural Implication |
| --- | --- | --- |
| Read-only local cache & `WorkManager` sync triggers | `E01`, `E03`–`E10` | Widgets and UI never query Health Connect directly; `E01` owns the single sync engine and change notification flow. |
| Permission state & provenance metadata | `E01`, `E03`–`E10` | One permission-state stream and `dataOrigin`/`Device` model feed empty states (`INV-4`), source audits (`E10`), and widget degradation. |
| Evidence-based rules & citation records | `E02`, `E04`–`E09` | Pure deterministic rule engine (`E02`) outputs values, baseline windows, non-diagnostic copy, and citation IDs (`INV-3`); Stage 1 skips derived scores. |
| Shared Glance snapshot foundation | `E04`, `E05`, `E06` | `E04` owns `GlanceTheme`, snapshot loader, off-screen bitmap renderer, `ActionCallback` enqueue helper, and refresh scheduler; `E05`/`E06` add widget surfaces only. |
| Compose root shell, theme hook & deep-link routes | `E03`, `E06`–`E10` | `E03` owns `Today / Explore / You` nav shell, theme preference hook (`E10`), `Today's Track` routine target consumer (`E10`), and stable deep-link URIs (`E06`→`E03`, upgraded by `E08`). |
| Shared `Explore` shell & baseline/citation UI | `E07`, `E08`, `E09` | `E07` owns reusable `Explore` framing and citation/baseline display components consumed by `E08` and `E09`. |

## Design paradigm and boundaries

**Paradigm:** Offline-first, read-only local cache with unidirectional data flow (`Kotlin Coroutines` + `StateFlow`) and a separate, pure deterministic insight engine.

**Gradle modules (lean multi-module core):**

- `:app` — Android application shell, Compose navigation (`Today / Explore / You`), `Today` (`E03`), `Explore` (`E07`–`E09`), `You` (`E10`), Glance widgets (`E04`–`E06`), `WorkManager` workers, and manual `AppContainer`. Runs `:core:insights` rules over `:core:healthdata` reads and persists plain serialized insight outputs into `app_state.db`.
- `:core:healthdata` — Android library owning Health Connect client access, permission/rationale helpers, rate-limit guard, `health_cache.db` (rebuildable read-only mirror), `app_state.db` / DataStore (app-owned settings, routine targets, serialized insight outputs), sync engine, and repositories.
- `:core:insights` — Pure Kotlin/JVM library (zero Android dependencies) owning `E02` deterministic formulas, personal baselines, thresholds, and open institutional citations.
- `:core:designsystem` — Compose Material 3 tokens from `DESIGN.md`, dynamic wallpaper ramp, fallback seeds (Sage, Ocean, Terracotta, Lilac), Light/Dark/AMOLED `#000000` theme wrapper, and shared primitives.

**Core entity ownership:** Health Connect owns raw records (`INV-2`); `health_cache.db` is strictly a disposable local cache of those records. App-owned state — pinned Home slots, theme preferences, routine targets, and derived insight outputs — lives in `app_state.db` / DataStore, never inside `health_cache.db`.

**Telemetry / `OQ-1` posture:** Zero outbound telemetry (`INV-1`). Diagnostics stay strictly local (counts and record types only, never health values or timestamps) and `OQ-1` is measured through direct qualitative user reviews.

```mermaid
flowchart TD
    APP[":app (Nav Shell, Today, Explore, You, Glance Widgets, Workers, AppContainer)"]
    DS[":core:designsystem (M3 Tokens, Themes, Primitives)"]
    INS[":core:insights (Pure Kotlin/JVM Rules, Baselines, Citations)"]
    HD[":core:healthdata (Health Connect Client, Sync Engine, Room DBs, Repositories)"]
    HC["Android Health Connect (OS / Play Store APK)"]

    APP --> DS
    APP --> INS
    APP --> HD
    HD -->|"Read-only Changes, readRecords, aggregate"| HC
```

`:core:healthdata` and `:core:insights` stay completely independent of each other, so `E01` ships without `E02` and `E02` runs pure JVM unit tests without Android or Room.

## Invariants and decisions

### AD-1 — Strict offline and read-only enforcement `[ADOPTED]`
- **Binds:** `all`
- **Prevents:** Transitive dependencies leaking network permissions (`INV-1`) or accidental Health Connect writes (`INV-2`).
- **Rule:** Declare `tools:node="remove"` for `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, and `android.hardware.wifi` in `AndroidManifest.xml`; request only `READ_*` Health Connect permissions and expose zero write APIs.
- **Why:** Enforces `INV-1` and `INV-2` at manifest-merge time instead of relying on manual review.

### AD-2 — Lean multi-module Gradle core
- **Binds:** `all`
- **Prevents:** Widgets or Compose screens bypassing Room to call Health Connect, or `E02` math pulling Android dependencies.
- **Rule:** Split into `:app`, `:core:healthdata`, `:core:insights` (pure Kotlin/JVM), and `:core:designsystem`; keep `HealthConnectClient` internal to `:core:healthdata` and keep `:core:healthdata` and `:core:insights` decoupled.
- **Why:** Enforces clear boundaries and fast JVM tests for `E02` without feature-module Gradle overhead in Stage 1.

### AD-3 — Separate cache DB and app-state DB with hybrid record storage
- **Binds:** `E01`, `E03`–`E10`
- **Prevents:** Mixing disposable Health Connect mirrors with app-owned data, double-counting multi-source records (phone + Fitbit Air), 42-table migration sprawl, and broken `DeletionChange` lookups (which carry only `recordId`).
- **Rule:**
  - Store Health Connect data only in `health_cache.db` (rebuildable; excluded from Android 12+ device-to-device transfer).
  - Store app-owned state (settings, pinned slots, routine targets, plain serialized insight outputs, optional `E09` local state) separately in `app_state.db` / DataStore.
  - Use one indexed `record_entries` table (permanent `type_code`, metadata columns, versioned payload) for all **Health Record** rows.
  - Cache Health Connect whole-day `aggregate()` answers in `aggregate_buckets` with a weekly TTL; invalidate today's `TotalCaloriesBurned` on each pull and after weight, height, or BMR changes.
  - Compute per-minute heart rate rollups in `heart_rate_minutes` directly from cached heart rate records.
  - `E10` exports both databases locally via Android's document picker with zero network access (`INV-1`).
- **Why:** Separates what the app reads from what the app owns, preserves Health Connect's hidden app-priority deduplication, and keeps deletes and widget queries fast.

### AD-4 — Platform floor, manual DI, stable deep-links, and offline routes
- **Binds:** `E01`, `E03`, `E06`, `E08`
- **Prevents:** Dead API 26–27 compatibility code, unnecessary Hilt/annotation-processor overhead, broken widget deep-links after `E08` lands, and network map dependencies (`INV-1`).
- **Rule:**
  - Set `minSdk = 28` (Health Connect's Android 9 floor).
  - Wire a manual `AppContainer` in `Application` for `ViewModel`, `WorkManager`, and Glance receivers.
  - Define canonical internal deep-link URI constants in `E03`; `E08` replaces the workout destination without changing the URI.
  - Render `ExerciseRoute` GPS paths offline as vector polylines on Compose `Canvas` in v1.
- **Why:** Covers the real Health Connect device base with minimal build complexity and zero native map-tile SDK bloat.

### AD-5 — Snapshot-driven Glance widgets `[ADOPTED]`
- **Binds:** `E04`, `E05`, `E06`
- **Prevents:** `SessionWorker` timeouts, `RemoteViews` bitmap crashes, `ActionCallback` ANRs, and blank `"0 steps"` redraws.
- **Rule:** Run one-shot Room snapshot reads in `provideGlance()`, use `SizeMode.Responsive`, render rings/charts off-screen via `Canvas` or `Vico compose-glance`, enqueue `WorkManager` from `ActionCallback` (never inline Health Connect reads or `goAsync()`), and retain the previous snapshot when a background read is skipped or fails.
- **Why:** Matches Glance's `RemoteViews` boundary and ~45s `SessionWorker` window.

### AD-6 — Clean-room read-only mapping without restricted SDK APIs
- **Binds:** `E01`
- **Prevents:** Fragile compile breaks on `connect-client` alpha upgrades and unnecessary write-outbox complexity.
- **Rule:** Map Health Connect `*Record` instances into app-owned cache and domain models via public getters only; do not wrap Room behind `HealthConnectClient`, do not invoke Kotlin `internal` constructors via Java reflection, and do not add write queues, tombstones, or `android:largeHeap="true"`.
- **Why:** Unlike OpenVitals (read-write with Bluetooth sync), read-only v1 stays simpler without restricted-API shims.

### AD-7 — Single Health Connect guard and minimal sync safeguards
- **Binds:** `E01`, `E04`–`E06`, `E08`
- **Prevents:** Quota exhaustion, silent wiping of other apps' records in the background, dropped changes, and permanently missing GPS routes.
- **Rule:**
  - Route every Health Connect call through one guard in `:core:healthdata` with a climbing backoff (1m, 2m, 5m, 15m across cause-chain `ERROR_RATE_LIMIT_EXCEEDED` and quota-message checks), concurrency cap, simple call pacer, and counter.
  - Gate background pulls on foreground-or-background-grant (`readsOtherAppsDataNow()`) so background reads never wipe other apps' data.
  - Request a fresh **Sync Cursor** (`Changes` token) before draining the previous token; group tokens by permission area.
  - Keep any ID appearing in both upserts and deletions on the same `Changes` page.
  - Re-read withheld `ExerciseRoute` sessions on foreground visits (`READ_EXERCISE_ROUTES` is manual-only in Android settings).
  - Run a periodic add-only check sweep to catch unlogged Health Connect imports.
- **Why:** Eliminates real Health Connect failure modes inside one compact sync coordinator without adopting OpenVitals's larger mirror subsystem.

## Consistency conventions

| Concern | Convention |
| --- | --- |
| Storage ownership | `health_cache.db` holds only rebuildable Health Connect data (excluded from cloud backup and device-to-device transfer); `app_state.db` / DataStore holds all app-owned data (settings, routine targets, pinned slots, insight outputs). |
| Room migrations & SQL | Commit exported Room schemas under `schemas/`; write explicit migrations (no `fallbackToDestructiveMigration`); avoid SQLite >3.22 syntax (`RETURNING`, `ON CONFLICT ... DO UPDATE`, window functions); run DAO and migration tests on JVM via `sqlite-bundled-jvm`. |
| Missing permissions | Represent missing or revoked permissions as a typed error state (walking the cause chain for `SecurityException`), never message string matching (`INV-4`). |
| Threading & concurrency | Zero `runBlocking` in production code; inject `DispatcherProvider` (`io` for Room/Health Connect, `default` for mapping and aggregation); never call `goAsync()` in a Glance receiver. |
| Record type IDs | Assign each Health Connect record type a permanent integer `type_code` in `record_entries`; never renumber or reuse retired codes. |
| Privacy in logs & errors | Never log health values, timestamps, names, or record IDs; log counts and record types only. |
| Minimal build guardrails | Keep two small JVM architecture tests (no `HealthConnectClient` outside `:core:healthdata`, no `runBlocking` in `main`) plus one post-R8 verification check confirming manifest components and Glance `ActionCallback` no-arg constructors survive minification. |

## Stack

Latest-first baseline (`Decision 2026-12-19` in [initiative-local-health-connect.md](../initiative-local-health-connect.md)): try latest compatible releases (`Kotlin 2.5.x`, `AGP 9.5.x`, matching KSP, latest `connect-client` / `glance` / `room`) during `E01` scaffold, with OpenVitals's verified late-2026 combo below as fallback if incompatibilities or runtime bugs occur:

| Name | Version | Verification |
| --- | --- | --- |
| Android Gradle Plugin (`agp`) | `9.4.1` `[ASSUMPTION: re-check on Maven in E01]` | Confirmed working with Kotlin `2.4.20` and `compileSdk 37` in OpenVitals; `developer.android.com` lists `9.3.x–9.5.x`. |
| Kotlin | `2.4.20` `[ASSUMPTION: re-check vs 2.5.0 in E01]` | Confirmed with KSP `2.3.12` in OpenVitals; `2.5.0` is latest on `kotlinlang.org`. |
| KSP | `2.3.12` `[ASSUMPTION: re-check on Maven in E01]` | Confirmed with Kotlin `2.4.20` in OpenVitals. |
| `compileSdk` / `targetSdk` / `minSdk` | `37` / `36` / `28` `[ASSUMPTION: confirm compileSdk 37 vs 36 in E01]` | `connect-client 1.1+` requires `compileSdk >= 36`; `minSdk 28` matches Health Connect's Android 9 floor. |
| Compose BOM | `2026.12.00` | Web-verified latest stable on `developer.android.com`. |
| `androidx.health.connect:connect-client` | `1.2.0-alpha06` | Web-verified latest on `developer.android.com`; required for `ActivityIntensityRecord`. |
| `androidx.health.connect:connect-testing` | `1.0.0-alpha04` `[ASSUMPTION: re-check on Maven in E01]` | From research report and OpenVitals. |
| `androidx.glance:glance-appwidget` | `1.2.0` | Web-verified latest stable on `developer.android.com`. |
| `com.patrykandpatrick.vico:compose-glance` | `3.4.0` | Web-verified latest stable on GitHub / `patrykandpatrick.com`. |
| `androidx.room:room-runtime` / `room-ktx` | `2.8.5` | Web-verified latest stable on `developer.android.com`. |
| `androidx.sqlite:sqlite-bundled-jvm` | `2.6.2` `[ASSUMPTION: re-check on Maven in E01]` | Test-only SQLite runtime for Room JVM tests (from OpenVitals). |
| `androidx.work:work-runtime-ktx` | `2.12.0` | Web-verified latest stable on `developer.android.com`. |
| `androidx.navigation:navigation-compose` | `2.10.2` `[ASSUMPTION: re-check on Maven in E01]` | From OpenVitals `libs.versions.toml`. |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | `1.11.0` `[ASSUMPTION: re-check on Maven in E01]` | Type-safe nav routes, payloads, and `E10` JSON export. |

## Structural seed and operations

- **Release & distribution (`E01`):** GitHub Actions builds signed release APKs, runs unit tests, lint, architecture checks, and the post-R8 Glance/manifest keep check, then publishes to GitHub Releases for Obtainium. Set `dependenciesInfo { includeInApk = false; includeInBundle = false }`.
- **Android Developer Verification:** Deferred (`Decision 2026-12-19`: regional pilot only in BR/ID/SG/TH; global rollout 2027+). Revisit only if enforcement blocks Obtainium installs.
- **Backup & transfer rules:** Set `android:allowBackup="false"` and configure `res/xml/data_extraction_rules.xml` to block cloud backup and exclude `health_cache.db` (plus `-wal`, `-shm`, `-journal`) from Android 12+ device-to-device transfer. App-owned settings in `app_state.db` may transfer cleanly `[ASSUMPTION: confirm in E01/E10]`.
- **Background execution:** Plain `CoroutineWorker` only (never expedited or foreground for scheduled sync or widget work); `android:updatePeriodMillis="0"`; midnight redraw schedule for date rollover; skip widget refreshes when zero widgets are placed.
- **Operational envelope:** Zero server or metered cost (`INV-1`). Verify empirical background Health Connect quota behavior on a physical device during `E01`.

**Minimal module scaffold:**

```text
app/src/main/kotlin/<pkg>/
  AppContainer.kt, MainActivity.kt, PermissionsRationaleActivity.kt
  navigation/      # Today / Explore / You + stable deep-link URIs
  features/today/  # E03
  features/explore/# E07 shell + E08 workouts + E09 body/vitals/FHIR
  features/you/    # E10
  widgets/         # E04 coordinator/bitmap helpers + E05 + E06
core/healthdata/src/main/kotlin/<pkg>/healthdata/
  client/          # HealthConnectClient wrapper, backoff, pacer, counter
  cache/           # health_cache.db (Room), payload codec, aggregate buckets, HR minutes
  sync/            # Changes pull engine, backfill, withheld-route & add-only check sweeps
  state/           # app_state.db / DataStore (slots, routine targets, theme, insight outputs, E09 opt-ins)
  repository/      # Read-only Health Connect repositories + app-state repositories
core/insights/src/main/kotlin/<pkg>/insights/
  rules/, baselines/, citations/   # Pure Kotlin/JVM (E02)
core/designsystem/src/main/kotlin/<pkg>/designsystem/
  theme/, tokens/, components/     # Material You tokens from DESIGN.md
```

**Core entity overview (names and relationships only):**

```mermaid
erDiagram
    RECORD_ENTRY }o--|| TYPE_STATE : "coverage tracked by type"
    TYPE_STATE }o--|| CHANGE_TOKEN : "grouped by permission area"
    AGGREGATE_BUCKET }o..o{ RECORD_ENTRY : "invalidated by type + span"
    HEART_RATE_MINUTE }o..o{ RECORD_ENTRY : "rolled up from HR samples"
    INSIGHT_OUTPUT }o..o{ RECORD_ENTRY : "computed from cache into app_state"
    WIDGET_CONFIG }o..o{ INSIGHT_OUTPUT : "renders cited metrics"
    ROUTINE_TARGET }o..o{ RECORD_ENTRY : "displayed alongside on Today's Track"
    MEDICAL_RESOURCE }o--|| MEDICAL_DATA_SOURCE : "optional E09 FHIR cache"
```

## Contract index

| Contract | Status | Owning epic | Canonical path |
| --- | --- | --- | --- |
| Health Connect sync triggers, permission state & provenance | Planned | `E01` | Pending child design in `epic-health-connect-sync-and-obtainium/arch-epic-*/` |
| Calculation rules, baselines & institutional citation schema | Planned | `E02` | Pending child design in `epic-evidence-based-insight-engine/arch-epic-*/` |
| `Today's Track` state, deep-link URI map, theme hook & routine target consumer | Planned | `E03` | Pending child design in `epic-today-home-and-basic-metrics/arch-epic-*/` |
| Shared Glance snapshot coordinator, `GlanceTheme` & bitmap helpers | Planned | `E04` | Pending child design in `epic-core-activity-glance-widgets/arch-epic-*/` |
| Shared `Explore` shell & citation/baseline UI components | Planned | `E07` | Pending child design in `epic-explore-sleep-recovery-cardio/arch-epic-*/` |
| Optional FHIR `MedicalResource` storage & sync contract | Deferred | `E09` | Pending child design in `epic-explore-body-vitals-health-vault/arch-epic-*/` |

## Capability map

| Epic | Capability | Primary Module(s) | Governing Decisions |
| --- | --- | --- | --- |
| `E01` | `CAP-1` — HC Sync Engine & Obtainium Release | `:core:healthdata`, `:app` | `AD-1`, `AD-2`, `AD-3`, `AD-4`, `AD-6`, `AD-7` |
| `E02` | `CAP-2` — Evidence-Based Insight Engine | `:core:insights` | `AD-2`, `INV-3` |
| `E03` | `CAP-3` — Today Home & Basic All-Metric Display | `:app`, `:core:designsystem` | `AD-2`, `AD-3`, `AD-4`, `INV-3`, `INV-4` |
| `E04` | `CAP-4` — Core Activity Glance Widgets & Foundation | `:app` (`widgets/`), `:core:designsystem` | `AD-2`, `AD-3`, `AD-5`, `AD-7` |
| `E05` | `CAP-4` — Sleep & Recovery Glance Widgets | `:app` (`widgets/`) | `AD-2`, `AD-5`, `INV-3`, `INV-4` |
| `E06` | `CAP-4` — Workouts & Timeline Glance Widgets | `:app` (`widgets/`) | `AD-2`, `AD-5`, `INV-3`, `INV-4` |
| `E07` | `CAP-2`, `CAP-5` — Explore Sleep/Recovery/Cardio + Shell | `:app` (`features/explore/`), `:core:insights` | `AD-2`, `AD-3`, `INV-3`, `INV-4` |
| `E08` | `CAP-5` — Explore Workouts, Routes & Planned | `:app` (`features/explore/`), `:core:healthdata` | `AD-2`, `AD-4`, `AD-7`, `INV-1`, `INV-4` |
| `E09` | `CAP-5` — Explore Body, Clinical & Optional FHIR | `:app` (`features/explore/`), `:core:healthdata` | `AD-2`, `AD-3`, `INV-2`, `INV-3`, `INV-4` |
| `E10` | `CAP-6` — You Hub, Sources, Routines, Themes & Export | `:app` (`features/you/`), `:core:healthdata`, `:core:designsystem` | `AD-1`, `AD-2`, `AD-3`, `INV-1`, `INV-4` |

## Explicitly deferred decisions

- **Concrete Room DDL, column lists, indexes, and payload codec (binary vs. JSON):** Owned by `E01` (`arch-epic`); revisit when scaffolding `health_cache.db` and `app_state.db`.
- **Empirical background sync cadence & quota limits (15m vs. 30m vs. 60m `WorkManager`):** Owned by `E01`; revisit during physical-phone Obtainium smoke test.
- **Final Maven Central version checks (`agp`, `kotlin`, `ksp`, `navigation-compose`, `kotlinx-serialization-json`, `connect-testing`, `sqlite-bundled-jvm`):** Owned by `E01`; revisit before locking `libs.versions.toml`.
- **Derived metric formulas, baseline windows, and institutional citations (`OQ-2`):** Owned by `E02` (`bmad-deep-recon`); revisit before `E04`–`E09`.
- **Glance `providePreview()` / `setWidgetPreviews()` launcher support vs. XML `previewLayout`:** Owned by `E04`; revisit on target launcher testing.
- **Exact `Explore` / `You` / detail sheet navigation & UX flows (`OQ-3`):** Owned by Sally (`ux-system` / `ux-epic`) after `E02`.
- **Optional offline vector map tiles (e.g., user-imported `.pmtiles`/Mapsforge):** Deferred post-v1 beyond `E08`'s pure `Canvas` polyline unless requested.
- **Experimental FHIR `MedicalResource` Room tables & source-timestamp sync:** Owned by `E09` (`arch-epic`); Health Connect FHIR lacks a `Changes` log, so poll `MedicalDataSource.lastDataUpdateTime`.
- **Numeric OKR bands (`OQ-1`):** Owned by Author after Stage 1 (`E01` + `E03`) dogfooding.

## Open questions

- Enhanced Confirmation Mode smoke check for `READ_HEALTH_DATA_IN_BACKGROUND` / `READ_HEALTH_DATA_HISTORY` on the Author's latest Android Samsung One UI Obtainium install — owned by `E01` (Owner: Author).

*(Resolved 2026-12-19: `health ++` display name and `applicationId` locked to `io.github.dasavarambharadwaj.healthplusplus`.)*
