---
title: 'Synthesize open institutional health research and approve metric catalog'
type: feature
ticket: '1'
created: '2026-12-25'
status: done
baseline_revision: '194ac462463b20ea1494ba9a8ce2cadaf35def6e'
route: full
route_source: auto
risk: medium
review: quick
review_source: pinned
lenses_ran: [quick]
review_loop_iteration: 0
context:
  - _bmad-output/health-connect-data-catalog.md
  - _bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Traces:** `E02-REQ-01`, `E02-REQ-02`, `E02-REQ-02b`, `E02-REQ-07`, `OQ-1`, `OQ-2`, `INV-3`

**Problem:** Stage 1 (`E01` + `E03`) displays raw Health Connect values only because `health ++` lacks verified, open, non-diagnostic institutional research rules and citations required by `INV-3` before `:core:insights` (`2.2`) or Stage 2 epics (`E04`–`E09`) can compute or show derived insights.

**Approach:** Retrieve current primary publications from reputable open health institutions (WHO, CDC, AHA/ACC, ACSM, AASM, NIH/NHLBI, ADA, USPSTF, peer-reviewed PMC/DOI literature) across all seven target metric families via live web search, persist one cited report per family plus a consolidated rule catalog and claims ledger under `_bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/`, and pause for Author sign-off (`OQ-2`) before `2.2` or `E04`–`E09` refinement.

## Boundaries & Constraints

**Always:** `INV-3` — every derived score, threshold band, baseline recommendation, or interpretation must cite an open, reputable institutional or peer-reviewed source with verified URL, institution name, publication date, access date, and non-diagnostic wording.

**Never:**
- No production code edits anywhere in `app/`, `core/`, `gradle/`, or UI files currently modified by the separate UI agent.
- No proprietary black-box score formulas (e.g., vendor Readiness/Sleep/Body Battery algorithms) and no medical/diagnostic claims or AI/ML inference.
- No fabricated URLs, guessed thresholds, or unverified training-data-only numbers; every claim must trace to a source retrieved in this run.
- Do not implement `:core:insights` math (`2.2`), refine parked epics (`E04`–`E10`), or add UI changes (`E03`/`E07`–`E09`).
- Do not alter `E01`/`E03` ticket files or `deferred-work.md`.

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
| --- | --- | --- | --- | --- |
| E02-REQ-01 | Seven metric family reports | Live web retrieval across 7 families mapped to `health-connect-data-catalog.md` | 7 standalone cited markdown reports saved under `epic-evidence-based-insight-engine/research/` | Record thin public evidence or disagreements explicitly as findings; never invent values |
| E02-REQ-02 | Citation completeness | Every proposed rule, threshold band, and baseline | Contains `CitationId`, verified `https://` URL, institution, publication date, access date (`2026-12-25`), and non-diagnostic copy | Mark rules lacking an open primary source as `excluded` or `unverified` |
| E02-REQ-02b | Black-box / diagnostic exclusion | Candidate metric concept (e.g., composite sleep/readiness score) | Proprietary or diagnostic rules excluded; only open transparent formulas/thresholds kept | Document excluded candidates and why they failed `INV-3` |
| E02-REQ-07 | Contract alignment for `2.2` & `E04`–`E09` | Approved rule table vs. `core/insights` contracts & HC SDK catalog | `metric-rule-catalog.md` maps each rule to exact HC `*Record`/aggregate inputs, `BaselineWindow` (`7d`/`30d`/`90d` + min samples), output fields, non-diagnostic copy, `CitationId`s, and target epics | Flag missing HC inputs (e.g., age/sex demographics not in HC) explicitly as caller-supplied parameters or deferred inputs |

</frozen-after-approval>

## Code Map

- `_bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/` -- new target directory for all 7 metric-family reports, `metric-rule-catalog.md`, and `claims.md` (no code changes).
- `_bmad-output/health-connect-data-catalog.md` -- verified HC SDK record types, fields, and aggregates (`1.2.0-alpha06` incl. `ActivityIntensityRecord`); shapes *what inputs exist*, never cited as health evidence.
- `_bmad-output/initiative-local-health-connect/arch-spine-local-health-connect/arch-spine-local-health-connect.md` -- `AD-2` (`:core:insights` pure JVM), `AD-3` (serialized insight outputs in `app_state.db`), and `E02` ownership boundary.
- `core/insights/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/baselines/BaselineWindowContract.kt` -- existing `BaselineWindow(dayCount, minimumSamples)` and `BaselineCalculator` contracts (read-only alignment reference).
- `core/insights/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/rules/InsightRuleContract.kt` -- existing `InsightRuleId`, `InsightResult(ruleId, summaryText, citationIds, baselineWindow)`, and `InsightRuleContract` (read-only alignment reference).
- `core/insights/src/main/kotlin/io/github/dasavarambharadwaj/healthplusplus/insights/citations/CitationContract.kt` -- existing `CitationId` and `InstitutionalCitation(id, title, institution, referenceYear, referenceUrl)` (read-only alignment reference).

## Tasks & Acceptance

**Execution:**
- [x] `_bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/01-activity.md` -- research and write cited activity report (steps, moderate/vigorous `ActivityIntensityRecord`, active/total energy, sedentary/movement guidelines) -- WHO/CDC/HHS/ACSM open guidance mapped to HC activity inputs.
- [x] `_bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/02-sleep.md` -- research and write cited sleep report (duration by age, sleep efficiency, stages light/deep/REM/awake, regularity/midpoint, mindfulness context) -- AASM/NSF/CDC open guidance; explicitly exclude proprietary sleep scores.
- [x] `_bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/03-recovery.md` -- research and write cited recovery report (HRV rMSSD personal baseline vs population, resting HR trends, skin temp delta baseline, respiratory rate stability, composite readiness alternatives) -- peer-reviewed PMC/open-access sports physiology & institutional guidance; exclude black-box readiness formulas.
- [x] `_bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/04-cardio.md` -- research and write cited cardio report (`Vo2MaxRecord` CRF norms & method caveats, resting HR bands, continuous HR zones, age-predicted HRmax formulas) -- AHA/ACSM/FRIEND registry/open literature.
- [x] `_bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/05-workouts.md` -- research and write cited workouts report (MET/intensity minutes, %HRR/Karvonen vs %HRmax zones, session RPE/sRPE load, acute:chronic workload ratio evidence & caveats, weekly volume progression) -- ACSM/WHO/peer-reviewed sports medicine literature.
- [x] `_bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/06-body-composition.md` -- research and write cited body composition report (weight trend smoothing, BMI caveats, body fat %, lean/bone/water mass context, BMR equations like Mifflin-St Jeor vs `BasalMetabolicRateRecord`) -- WHO/CDC/ACSM/NIH open references, flagging demographic inputs HC lacks.
- [x] `_bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/07-clinical-reference-ranges.md` -- research and write cited clinical reference ranges report (`BloodPressureRecord`, `OxygenSaturationRecord`, `BloodGlucoseRecord`, `BodyTemperatureRecord`, `RespiratoryRateRecord`, resting HR clinical flags) -- AHA/ACC, ADA, WHO, NIH/NHLBI/MedlinePlus non-diagnostic reference bands and disclaimers.
- [x] `_bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/metric-rule-catalog.md` -- synthesize the consolidated Stage 2 rule catalog mapping every proposed rule (`InsightRuleId`, HC inputs, `BaselineWindow`, formula/thresholds, insufficient-data rule, non-diagnostic copy, `CitationId` + `InstitutionalCitation` table, excluded black-box rules, demographic-input notes, and `E04`–`E09` surface mapping) -- primary HITL artifact for Author sign-off (`E02-REQ-07`, `OQ-2`).
- [x] `_bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/claims.md` -- record run ledger with source URLs, publication dates, verification status, and access date (`2026-12-25`) -- provides auditable evidence trail and citation verification.
- [x] Author HITL review gate -- present the consolidated `metric-rule-catalog.md` summary, open caveats, and excluded candidates to the Author and capture explicit approval/edits before marking `2.1` done (`E02-REQ-07`, `OQ-2`).

**Acceptance Criteria:**
- E02-REQ-01: WHEN the research run finishes, all 7 metric-family markdown reports plus `metric-rule-catalog.md` and `claims.md` shall exist under `_bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/`.
- E02-REQ-02: WHEN any rule or threshold is inspected in `metric-rule-catalog.md` or a family report, it shall cite a retrieved primary URL, institution name, publication date/year, access date, and non-diagnostic wording.
- E02-REQ-02b: WHEN proprietary black-box scores or diagnostic claims are evaluated, the catalog shall exclude them and document the exclusion reason.
- E02-REQ-07: WHEN the Author reviews `metric-rule-catalog.md`, every rule shall specify exact HC record/aggregate inputs, baseline window (`7d`/`30d`/`90d` + minimum samples), output fields compatible with `:core:insights` contracts, and owning downstream epics (`E04`–`E09`).
- INV-3: WHEN any interpretation or reference band is worded, it shall use non-diagnostic educational framing with zero medical advice or diagnostic labels.

## Implementation Notes

- Created all 9 markdown artifacts under `_bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/` (7 metric-family reports + `metric-rule-catalog.md` with 33 rules & 58 primary citations + `claims.md`).
- Zero changes made to `app/`, `core/`, `gradle/`, `E01`/`E03` tickets, or `deferred-work.md`.
- Author signed off on `OQ-2` (`2026-12-25`): approved all 33 rules (`#1–#33`), optional on-device `E10` profile fields (`age`, `sex`, `measuredHrMax`, `diabetesContext`), `7,000 steps/day` default milestone, non-diagnostic `E09` clinical reference bands, and `14d`/`35d` `BaselineWindow` spans for Story `2.2`.

## Plan Change Log

## Review Triage Log

- **Pass 1 (`quick`)** — `0 high / 9 medium / 5 low / 2 false / 0 maybe-false`
  1. `medium` | `patch` | `metric-rule-catalog.md` §2 & family reports §3 — Only 14/33 rules have concrete non-diagnostic copy templates; 19 rules lack explicit copy (`E02-REQ-02`, `E02-REQ-07`).
  2. `medium` | `patch` | `06-body-composition.md` §1.1/§1.4 & `metric-rule-catalog.md` lines 49, 52 — Uncited descriptive weight/BIA sections mapped to mismatched citations (`cdc_bmi_categories`, `gallagher_bf_2000`).
  3. `medium` | `patch` | `metric-rule-catalog.md` §4 & `claims.md` — 8 web-only citations conflate access year (`2026`) with publication/last-reviewed date (`E02-REQ-02`).
  4. `medium` | `patch` | `metric-rule-catalog.md` lines 47, 189 & `05-workouts.md` line 72 — Non-standard `BaselineWindow(35, 3)` (3 weeks) omitted from §7 sign-off and blurs `minimumSamples` units.
  5. `medium` | `patch` | `metric-rule-catalog.md` line 57 vs `07-clinical-reference-ranges.md` line 86 — `clinical.glucose_cgm_tir` window mismatch and `minimumSamples = 1` does not encode `≥70%` sample density gate.
  6. `low` | `patch` | `metric-rule-catalog.md` lines 36, 50, 53 & `02-sleep.md` line 74 — `sleep.mindfulness_weekly_context` zero-session neutral behavior conflicts with `minimumSamples = 1`; `body.bmi_reference` & `body.bmr_mifflin_st_jeor` omit `BaselineWindow(7, 1)` for 7d avg weight.
  7. `medium` | `patch` | `metric-rule-catalog.md` lines 37–41 & `03-recovery.md` lines 58–63 — Recovery summary aggregates inconsistent/incomplete criteria (`#11` one-sided, `#12` no SD/°C threshold), `#10` lacks `rMSSD > 0 && isFinite()` guard, and copy placeholders `{avgMs}/{lowMs}/{highMs}` drift from `ln` output fields.
  8. `low` | `patch` | `metric-rule-catalog.md` §4 & `claims.md` — `who_pa_bjsm_2020` and `compendium_2024` have no referencing rule row in §2 (label as context-only background citations or attach where relevant).
  9. `low` | `patch` | `05-workouts.md` line 72 vs `metric-rule-catalog.md` line 47 — `workouts.weekly_volume_trend` drops optional `sRPE` AU output fields.
  10. `medium` | `patch` | `02-sleep.md` lines 28, 45, 71, 73 & `metric-rule-catalog.md` lines 33, 35 — Missing `≤64%` young-adult efficiency note, missing closed-form SRI equation & `[-100,100]`→`[0,100]` clamp rule, missing Windred quintile note.
  11. `medium` | `patch` | `01-activity.md`, `02-sleep.md`, `04-cardio.md`, `07-clinical-reference-ranges.md`, `metric-rule-catalog.md` — HC schema alignment gaps: `BodyTemperatureRecord.measurementLocation` constants not verbatim in catalog, `SleepSessionRecord` uses nullable start/end zone offsets, `Vo2MaxRecord` has no ergometer modality field (+ missing FRIEND `80–89` note), `INTENSITY_MINUTES_TOTAL` weighting undefined, `STAGE_TYPE_UNKNOWN` handling in efficiency undefined.
  12. `medium` | `patch` | `07-clinical-reference-ranges.md` & `metric-rule-catalog.md` lines 56–57 — Glucose fasting thresholds ignore `specimenSource` caveat, lack meal-start elapsed-time note & non-diabetes pre/post-meal default, and CGM TIR omits nested-subset warning (`<54`⊂`<70`, `>250`⊂`>180`).
  13. `low` | `patch` | `05-workouts.md` & `metric-rule-catalog.md` line 45 — `%HRmax` fallback overlaps at `70%` and omits `<50%`/`>85%`; `HRrest` `minimumSamples = 5` unexplained vs `14` (`#11`/`#16`) and `7` (`#33`).
  14. `medium` | `patch` | `01`–`07` & `metric-rule-catalog.md` — Fractional boundary gaps (need half-open intervals/rounding rules) and missing age guards (`activity.mvpa_weekly_minutes`, `activity.cadence_intensity_minutes`, `sleep.duration_band` `<13y`, `body.body_fat_reference` `<20y`/`≥80y`).
  15. `false` | `reject` | `metric-rule-catalog.md` §7 & plan checkboxes — Open Author HITL gate (`OQ-2`) is the intentional terminal checkpoint of Story `2.1`, not a defect.
  16. `false` | `reject` | Working tree `app/`, `core/`, `gradle/` — Pre-existing uncommitted files belong to the separate UI agent; `/tmp/story-2-1-research.diff` contains only the 9 new `research/*.md` files.

## Design Notes

- **Parallel research fan-out:** Run parallel `research` subagents? Note: the built-in `research` subagent runs with *no network access* in a read-only sandbox — so the lead agent MUST execute all live `search_web` queries itself in parallel batches, verifying primary institutional URLs directly (`who.int`, `cdc.gov`, `heart.org`, `diabetes.org`, `nhlbi.nih.gov`, `aasm.org`, `acsm.org`, `health.gov`, `pmc.ncbi.nlm.nih.gov`, `pubmed.ncbi.nlm.nih.gov`, `medlineplus.gov`).
- **Research firewall:** Project files (`health-connect-data-catalog.md`, `core/insights/` contracts) shape *which inputs and output slots exist*, never *what health thresholds are true*.
- **Catalog contract alignment (non-code):** Use IDs matching `InsightRuleId` (e.g., `activity.mvpa_weekly_minutes`) and `CitationId` (e.g., `who_pa_2020`) so Story `2.2` translates the approved catalog directly into Kotlin without renaming.
- **Demographic gap transparency:** Health Connect does not provide age, biological sex, or pregnancy status records; rules whose population bands vary by age or sex (e.g., VO2 Max, body fat %, sleep duration, HRmax) must flag optional user-profile inputs as `required_for_band` or fall back to adult/personal-baseline framing cleanly (`INV-4`).

## Verification

**Commands:**
- `ls -la _bmad-output/initiative-local-health-connect/tickets/epic-evidence-based-insight-engine/research/` -- expected: 7 family reports (`01-activity.md`..`07-clinical-reference-ranges.md`), `metric-rule-catalog.md`, and `claims.md`.
- `git diff --stat -- app/ core/ gradle/` -- expected: zero new diffs introduced in production code or Gradle files.
- `python3` check over `research/` verifying every `CitationId` referenced in `metric-rule-catalog.md` resolves to a citation row with an `https://` URL, institution, and publication year, and scanning for prohibited diagnostic/proprietary phrases.

**Manual checks (if no CLI):**
- Author audits sampled URLs/claims, confirms non-diagnostic phrasing, and signs off on which rules advance into Story `2.2` and `E04`–`E09` (`hitl`).
