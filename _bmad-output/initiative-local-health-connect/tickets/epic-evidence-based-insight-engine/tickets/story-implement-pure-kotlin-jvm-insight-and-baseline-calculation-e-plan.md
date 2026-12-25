---
title: 'Implement pure Kotlin/JVM insight and baseline calculation engine'
type: feature
ticket: '2'
created: '2026-12-25'
status: done
baseline_revision: '194ac462463b20ea1494ba9a8ce2cadaf35def6e'
route: full
route_source: auto
risk: medium
review: ''
review_source: ''
lenses_ran: []
review_loop_iteration: 0
context:
  - _bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/metric-rule-catalog.md
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
  - _bmad-output/health-connect-data-catalog.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Traces:** `E02-REQ-03`, `E02-REQ-03b`, `E02-REQ-03c`, `E02-REQ-04`, `E02-REQ-05`, `E02-REQ-06`, `INV-1`, `INV-3`, `INV-4`

**Problem:** `:core:insights` currently contains only minimal contract stubs (`BaselineWindow`, `BaselineCalculator`, `InsightRuleId`, `InsightResult`, `InsightRuleContract`, `CitationId`, `InstitutionalCitation`), while Story `2.1`'s approved `metric-rule-catalog.md` (`OQ-2`, `2026-12-25`) defines 33 deterministic evidence-based rules, 58 open institutional citations, and 5 approved design choices waiting to be implemented.

**Approach:** Implement the complete pure Kotlin/JVM `:core:insights` engine matching `metric-rule-catalog.md` — immutable `@Serializable` citation catalog (58 citations), rolling baseline calculators (`7d`, `14d`, `30d`, `35d` uncoupled weeks, `90d`), explicit `InsightEvaluation` / insufficient-data sealed outcomes, all 33 deterministic rules across 7 families with exact `§2b` non-diagnostic copy templates, optional `UserProfileContext(age, sex, measuredHrMax, diabetesContext)` with graceful fallbacks (`INV-4`), zero Android/network/AI dependencies (`INV-1`, `AD-2`), and repeatable JVM unit tests covering every rule, baseline window, citation, and edge case.

## Boundaries & Constraints

**Always:**
- `INV-1`: Zero network permissions or dependencies; pure Kotlin/JVM only (no `android.*`, `androidx.*`, HTTP clients, or AI/ML libraries).
- `INV-3`: Every rule emits exact approved `CitationId`s and non-diagnostic educational copy templates from `metric-rule-catalog.md` `§2b`.
- `INV-4`: Missing history, null optional demographics (`age`, `sex`, `measuredHrMax`, `diabetesContext`), zero sessions, non-finite inputs, or `rMSSD <= 0` return explicit typed insufficient-data / fallback states without throwing.
- Preserve existing public stub signatures (`BaselineWindow(dayCount, minimumSamples)`, `BaselineCalculator`, `InsightRuleId`, `InsightResult`, `InsightRuleContract`, `CitationId`, `InstitutionalCitation`) with backward compatibility so `InsightsModuleContractTest` continues passing unchanged.
- Honor all 5 `OQ-2` approvals (`2026-12-25`): all 33 rules (`#1–#33`); optional on-device `age`/`sex`/`measuredHrMax`/`diabetesContext`; `7,000 steps/day` default step milestone (`ding_steps_2025`, user-overridable); AHA/ACC 2025 BP, ADA 2026 glucose/CGM, and WHO SpO2 non-diagnostic reference labels; `14d` (`cgmSampleDensity >= 0.70`) and `35d` (uncoupled prior 4 weeks, days `-35..-8`, `unit="weeks"`).

**Never:**
- Do NOT touch `app/`, `core/healthdata/`, `core/designsystem/`, `gradle/libs.versions.toml`, or any file modified by the separate UI agent.
- Do NOT add Android plugins, `:core:healthdata` dependencies, `runBlocking`, or any `androidx.health.connect` / `HealthConnectClient` / `PERMISSION_WRITE_` references (even in code strings — breaks `ArchitectureGuardrailsTest`).
- Do NOT implement proprietary black-box scores (Sleep Score, Readiness Score, coupled ACWR injury risk, `220 - age` primary HRmax, diagnostic labels).

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
| --- | --- | --- | --- | --- |
| E02-REQ-03 | All 33 approved rules | Valid inputs matching `metric-rule-catalog.md` `#1–#33` | Deterministic computed outputs, bands, non-diagnostic `summaryText`, and exact `citationIds` | Never throws on valid/boundary inputs |
| E02-REQ-03b | Baseline windows `7d`, `14d`, `30d`, `35d`, `90d` | Synthetic daily/weekly series with exact and boundary counts | Exact mean, SD, delta, z-score, and SWC bands (`±0.5 SD` for lnRMSSD) | Uncoupled `35d` uses strictly days `-35..-8` (excludes active 7d) |
| E02-REQ-03c | JSON serialization (`AD-3`) | `InsightOutputRecord` / `InsightResult` / `InstitutionalCitation` | Round-trips cleanly via `kotlinx.serialization.json.Json` | Zero Android types in serialized models |
| E02-REQ-04 | Insufficient data / missing optional params | Empty list, `< minimumSamples`, `cgmSampleDensity < 0.70`, `rMSSD <= 0` / `NaN`, missing `age`/`sex`/`measuredHrMax`, `STAGE_TYPE_UNKNOWN > 20%`, `< 13y` sleep, `< 20y`/`>= 80y` body fat, non-CGM glucose | Returns `InsufficientData(reason, ...)` or graceful fallback (raw value / adult default / personal trend) without throwing | Zero uncaught exceptions |
| E02-REQ-05 | Module purity & guardrails | `core/insights/build.gradle.kts` & `src/main/**/*.kt` | Zero Android, network, AI/ML, `runBlocking`, or `:core:healthdata` dependencies | Checked by Gradle + `ArchitectureGuardrailsTest` rules |
| E02-REQ-06 | Deterministic JVM unit tests | `:core:insights:test` | All tests pass repeatably on JVM without emulator | Non-zero exit blocks completion |

</frozen-after-approval>

## Code Map

- `core/insights/build.gradle.kts` -- add `alias(libs.plugins.kotlin.serialization)` and `implementation(libs.kotlinx.serialization.json)` (do NOT modify `gradle/libs.versions.toml` — already defines both!).
- `core/insights/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/citations/CitationContract.kt` -- add `@Serializable` to `CitationId` and `InstitutionalCitation` (keep existing constructor signature intact).
- `core/insights/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/citations/InstitutionalCitationCatalog.kt` -- all 58 verified `InstitutionalCitation` entries from `metric-rule-catalog.md` §4 (exact `id`, `title`, `institution`, `referenceYear`, `referenceUrl`, plus helper `byId(CitationId)` and `all()`).
- `core/insights/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/baselines/BaselineWindowContract.kt` -- add `@Serializable` to `BaselineWindow`, keep constructor backward-compatible, add `BaselineWindows` standard presets (`W7`, `W14`, `W30`, `W35_WEEKS`, `W90`) + `BaselineStats(mean, sampleSd, count)` and deterministic rolling calculator helpers (`computeRollingStats`, `computeWeeklyUncoupledStats`, `zScore`).
- `core/insights/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/rules/InsightRuleContract.kt` -- add `@Serializable` to `InsightRuleId`, `InsightResult`; add `UserProfileContext(ageYears, biologicalSex, measuredHrMaxBpm, diabetesContext, customDailyStepTarget)`, `BiologicalSex`, `InsufficientDataReason`, `InsightEvaluation<T>` sealed interface (`Computed`, `InsufficientData`), and `SerializedInsightEnvelope` (`AD-3` plain serializable output for `app_state.db`).
- `core/insights/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/rules/ActivityRules.kt` -- rules `#1–#4` (`activity.mvpa_weekly_minutes`, `activity.steps_daily_reference`, `activity.cadence_intensity_minutes`, `activity.active_energy_baseline`).
- `core/insights/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/rules/SleepRules.kt` -- rules `#5–#9` (`sleep.duration_band`, `sleep.efficiency_ratio`, `sleep.stages_personal_baseline`, `sleep.regularity_index` incl. exact Phillips/Windred closed-form SRI + clamp option, `sleep.mindfulness_weekly_context`).
- `core/insights/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/rules/RecoveryRules.kt` -- rules `#10–#14` (`recovery.hrv_lnrmssd_baseline` w/ `rMSSD > 0 && isFinite()` guard & `±0.5 SD`, `recovery.rhr_baseline_delta`, `recovery.skin_temp_delta_baseline`, `recovery.resp_rate_baseline_delta`, `recovery.signal_summary_unweighted`).
- `core/insights/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/rules/CardioRules.kt` -- rules `#15–#17` (`cardio.vo2max_friend_reference` incl. FRIEND 2022 50th-pct table, `cardio.rhr_reference_band`, `cardio.hrmax_estimate` Tanaka `208 - 0.7 * age`).
- `core/insights/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/rules/WorkoutRules.kt` -- rules `#18–#21` (`workouts.hrr_zone_minutes` w/ non-overlapping `%HRmax` fallback, `workouts.srpe_session_load`, `workouts.weekly_volume_trend` uncoupled days `-35..-8` w/ optional sRPE AU outputs, `workouts.strength_days_weekly`).
- `core/insights/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/rules/BodyCompositionRules.kt` -- rules `#22–#26` (`body.weight_rolling_trend`, `body.bmi_reference`, `body.body_fat_reference` Gallagher 2000, `body.composition_personal_trends`, `body.bmr_mifflin_st_jeor`).
- `core/insights/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/rules/ClinicalReferenceRules.kt` -- rules `#27–#33` (`clinical.bp_reference_category` AHA/ACC 2025, `clinical.spo2_reference_band`, `clinical.glucose_reference_band`, `clinical.glucose_cgm_tir` w/ `>=0.70` density gate & nested subsets, `clinical.body_temp_reference_band`, `clinical.resp_rate_reference_band`, `clinical.rhr_reference_flag`).
- `core/insights/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/rules/InsightCatalogRegistry.kt` -- master registry listing all 33 `InsightRuleId`s, citation resolution validation helper.
- `core/insights/src/test/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/` -- keep `InsightsModuleContractTest.kt` untouched; add thorough JVM unit test suites (`BaselineCalculatorsTest.kt`, `InstitutionalCitationCatalogTest.kt`, `ActivityAndWorkoutRulesTest.kt`, `SleepAndRecoveryRulesTest.kt`, `CardioBodyAndClinicalRulesTest.kt`, `InsightsSerializationAndGuardrailTest.kt`).

## Tasks & Acceptance

**Execution:**
- [x] `core/insights/build.gradle.kts` -- add `kotlin.serialization` plugin and `kotlinx-serialization-json` dependency (no `gradle/libs.versions.toml` edit).
- [x] `core/insights/src/main/kotlin/.../citations/` -- annotate contracts `@Serializable` and implement `InstitutionalCitationCatalog` (all 58 citations).
- [x] `core/insights/src/main/kotlin/.../baselines/` -- annotate `BaselineWindow`, add presets (`7d`/`14d`/`30d`/`35d`/`90d`), rolling stats, sample SD, z-score, and uncoupled weekly average calculators.
- [x] `core/insights/src/main/kotlin/.../rules/InsightRuleContract.kt` -- annotate contracts `@Serializable`, add `UserProfileContext`, `InsightEvaluation`, `InsufficientDataReason`, and `SerializedInsightEnvelope`.
- [x] `core/insights/src/main/kotlin/.../rules/*Rules.kt` + `InsightCatalogRegistry.kt` -- implement all 33 approved rules across 7 family files with exact half-open intervals, age guards, `INV-4` fallbacks, exact `CitationId`s, and exact `§2b` non-diagnostic copy.
- [x] `core/insights/src/test/kotlin/.../*Test.kt` -- unit tests for all 33 rules, all 5 baseline windows (`7d`/`14d`/`30d`/`35d`/`90d`), every edge case (`NaN`, `<=0`, `<minSamples`, `cgmSampleDensity < 0.70`, `STAGE_TYPE_UNKNOWN > 20%`, missing `age`/`sex`/`measuredHrMax`, nested CGM subsets, uncoupled `35d`, non-overlapping `%HRmax`, zero mindfulness sessions), serialization round-trips, citation completeness, and module purity.

**Acceptance Criteria:**
- E02-REQ-03: WHEN evaluated on deterministic inputs, every rule `#1–#33` in `metric-rule-catalog.md` shall emit exact math, band labels, non-diagnostic `summaryText`, and `CitationId`s with zero Android dependencies.
- E02-REQ-03b: WHEN supplied 7d, 14d, 30d, 35d (uncoupled prior 4 weeks), and 90d synthetic series, baseline calculators shall compute exact means, sample SDs, deltas, and z-scores deterministically.
- E02-REQ-03c: WHEN serialized with `kotlinx.serialization.json.Json`, `InstitutionalCitation`, `BaselineWindow`, `InsightResult`, and `SerializedInsightEnvelope` shall round-trip cleanly for `app_state.db` (`AD-3`).
- E02-REQ-04: WHEN history is shorter than `minimumSamples`, inputs are missing/null/non-finite/`<=0`, or optional demographics are unset, rules shall return explicit `InsufficientData` or documented fallback outputs without throwing.
- E02-REQ-05: WHEN `:core:insights` sources and Gradle config are inspected, zero Android, network, AI/ML, `runBlocking`, or `:core:healthdata` dependencies exist.
- E02-REQ-06: WHEN `:core:insights:test` executes on JVM without an emulator, 100% of unit tests pass.

## Design Notes

- **Use `java.time.LocalDate` / `Instant` / `ZoneOffset`** (standard JDK 17, zero Android deps, already `jvmTarget = 17`). Keep all rule evaluators pure, stateless, and thread-safe (zero mutable globals, zero `Clock.systemDefaultZone()` — callers pass `referenceDate: LocalDate` or `zoneOffset` explicitly for determinism!).
- **Half-open intervals everywhere** per approved `metric-rule-catalog.md`: evaluate on unrounded `Double`s, round only in formatted `summaryText` display strings.
- **No external logging/IO**, no `runBlocking`, no reflection, no `androidx.*`, no `HealthConnectClient` / `PERMISSION_WRITE_` strings.
- **Keep each family file cohesive and clean** (`~120–250` lines each), no unnecessary abstraction layers.
- **For `cardio.vo2max_friend_reference`**, transcribe the exact FRIEND 2022 treadmill 50th-percentile table from `research/04-cardio.md` (read that report during implementation — do NOT guess numbers!). Same for `06-body-composition.md` (Gallagher 2000 table) and `07-clinical-reference-ranges.md` (Geneva 2019 site ranges & AHA/ACC 2025 BP table).

## Verification

**Commands:**
- `/home/bharadwaj/.local/bin/gradle :core:insights:test --offline --no-daemon` -- expected: `BUILD SUCCESSFUL`, 100% passing JVM unit tests (note: run with `BypassSandbox: true` if sandbox lacks `/home/bharadwaj/.local/gradle-9.6.0` and `/home/bharadwaj/.local/jdk-17`).
- `git status -s -- app/ core/healthdata/ core/designsystem/ gradle/libs.versions.toml` -- expected: zero new diffs introduced outside `core/insights/`.
