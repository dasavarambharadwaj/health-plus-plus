# 02 — Sleep & Mindfulness Research Report

- **Metric Family:** Sleep Duration, Sleep Continuity/Efficiency, Sleep Stages, Sleep Regularity & Mindfulness Context
- **Access Date:** `2026-12-25`
- **Status:** Draft for Author sign-off (`OQ-2`, `E02-REQ-01`, `E02-REQ-02`, `E02-REQ-07`)
- **Health Connect Inputs Mapped (not cited as evidence):** `SleepSessionRecord` (`stages`, `SLEEP_DURATION_TOTAL`), `MindfulnessSessionRecord` (`mindfulnessSessionType`, `MINDFULNESS_DURATION_TOTAL`)
- **Target Downstream Epics:** `E05` (Sleep & Recovery Glance Widgets), `E07` (Explore Sleep/Recovery/Cardio)
- **Non-Diagnostic Framing (`INV-3`):** All sleep ranges and regularity indicators are educational wellness references. Consumer wearables are not polysomnography (PSG) and cannot screen for or diagnose sleep disorders (e.g., sleep apnea, insomnia).

---

## 1. Evidence Synthesis

### 1.1 Recommended Sleep Duration by Age
- **AASM & SRS Joint Consensus Statement — Watson et al. (2015), *SLEEP* (`aasm_srs_sleep_2015`):** Adults should regularly sleep **≥ 7 hours/night** for optimal health. Habitually sleeping `< 7 hours/night` is associated with adverse cardiometabolic, mental health, and mortality outcomes. Some individuals (e.g., young adults, recovering from sleep debt or illness) may require **9+ hours/night**.
- **CDC Age-Stratified Duration Recommendations (`cdc_sleep_duration`):**
  - Teens (13–17 y): **8–10 hours/night**
  - Adults (18–60 y): **≥ 7 hours/night**
  - Adults (61–64 y): **7–9 hours/night**
  - Adults (65+ y): **7–8 hours/night**
- **Demographic gap:** Health Connect lacks user age. Without age input, apply the adult **≥ 7 hours/night** baseline (`aasm_srs_sleep_2015`) and unlock age-specific upper/lower bounds only if the user opts in to supplying age (`required_for_band`).

### 1.2 Sleep Continuity & Sleep Efficiency
- **National Sleep Foundation (NSF) Sleep Quality Recommendations — Ohayon et al. (2017), *Sleep Health* (`nsf_quality_2017`):** Multidisciplinary RAND/UCLA expert consensus across lifespan:
  - **Sleep efficiency (`total sleep time ÷ time in bed × 100`):**
    - **≥ 85%:** Appropriate indicator of good sleep quality across adult age groups
    - **75%–84%:** Uncertain / intermediate range
    - **≤ 74%** (≤ 64% for young adults): Generally *not* indicative of good sleep quality
  - **Sleep latency:** ≤ 30 minutes is broadly agreed upon as an indicator of healthy continuity.
- **Health Connect calculation note:** `SleepSessionRecord` contains stage intervals (`STAGE_TYPE_AWAKE`, `STAGE_TYPE_LIGHT`, `STAGE_TYPE_DEEP`, `STAGE_TYPE_REM`, `STAGE_TYPE_SLEEPING`, `STAGE_TYPE_AWAKE_IN_BED`, `STAGE_TYPE_OUT_OF_BED`, `STAGE_TYPE_UNKNOWN`).
  - `totalSleepTime` (`TST`) = sum of `LIGHT + DEEP + REM + SLEEPING` stage durations.
  - `timeInBed` (`TIB`) = session window minus `OUT_OF_BED` and `STAGE_TYPE_UNKNOWN` (or `endTime - startTime` minus `STAGE_TYPE_UNKNOWN` if `OUT_OF_BED` is absent). Exclude `STAGE_TYPE_UNKNOWN` from **both** `TST` and `TIB`; return `insufficient_data` if no known stage breakdown exists or if `STAGE_TYPE_UNKNOWN` exceeds `20%` (`>0.20`) of total session duration (conservative guard pending Author sign-off).
  - Band boundaries (evaluate unrounded `%`, display rounded integer `%`): `≥85.0%` good continuity reference, `[75.0%, 85.0%)` intermediate, `<75.0%` lower continuity reference (note: `nsf_quality_2017` cites `≤64%` for young adults ages 18–25 when age is supplied; `<75.0%` is kept as the conservative adult default).
  - Note: Health Connect does **not** reliably distinguish "lights out / attempting sleep" from `AWAKE_IN_BED`, so **sleep onset latency** can only be approximated when `AWAKE_IN_BED` precedes first sleep — label clearly as an estimate or omit from scored rules.

### 1.3 Sleep Architecture (Light / Deep / REM Stages) & Wearable Accuracy Caveats
- **Ohayon et al. (2017) (`nsf_quality_2017`):** The NSF expert panel found **limited or no consensus** for rigid standalone percentages of REM or deep (N3) sleep as universal "good sleep quality" cutoffs for healthy adults because inter-individual variation is wide (though normal adult REM is often observed around 20–30%).
- **Consumer wearable validation vs. PSG:**
  - **Chinoy et al. (2021), *Sleep* (`chinoy_sleep_2021`):** Seven consumer devices vs. in-lab PSG showed high sleep sensitivity (≥ 0.93) but low-to-moderate wake specificity (0.18–0.54), with degraded accuracy on nights of poor/disrupted sleep.
  - **Schyvens et al. (2024), *JMIR mHealth and uHealth* (`schyvens_sleep_2024`):** Systematic review of Fitbit Charge 4, Garmin Vivosmart 4, and WHOOP vs. PSG found moderate multistage agreement (~62% overall across evaluated devices), with light sleep showing the weakest accuracy and substantial inter-device variation.
- **Design implication:** Display stage durations/proportions descriptively alongside **personal 30-day baselines** and an explicit **wearable-estimate caveat**. Do **not** grade a user's night "good/poor" solely on REM% or Deep%.

### 1.4 Sleep Regularity & Timing Consistency
- **NSF Sleep Regularity Consensus — Sletten et al. (2023), *Sleep Health* (`nsf_regularity_2023`):** Expert panel concluded that consistent day-to-day sleep-wake timing supports circadian alignment, cardiometabolic health, and cognitive performance; modest catch-up sleep (1–2 extra hours on non-work days) may partially offset short weekday sleep debt.
- **Windred et al. (2024), *Sleep* (`windred_sri_2024`):** Prospective UK Biobank cohort (N = 60,977 adults, wrist accelerometry). Higher **Sleep Regularity Index (SRI, 0–100 scale)** was associated with 20%–48% lower all-cause mortality risk (top 4 quintiles vs. lowest quintile), 16%–39% lower cancer mortality, and 22%–57% lower cardiometabolic mortality — and **sleep regularity was a stronger predictor of mortality risk than sleep duration** (observational association).
- **SRI mathematical definition (open formula — Phillips et al. 2017 / Windred et al. 2024):**
  $$\text{SRI} = -100 + \frac{200}{M(N - 1)} \sum_{j=1}^{M} \sum_{i=1}^{N - 1} \delta(s_{i,j}, s_{i+1,j})$$
  where $N$ = days recorded, $M$ = epochs per day (e.g., `1440` for 1-minute epochs), $s_{i,j} \in \{0, 1\}$ is awake/asleep state at epoch $j$ on day $i$, and $\delta = 1$ when $s_{i,j} = s_{i+1,j}$ (`0` otherwise). Native mathematical range is `[-100, 100]` (`0` = random/chance, `100` = identical day-to-day schedule, `-100` = inverted). Preserve raw `[-100, 100]` in calculation contract and optionally `clamp(sri, 0.0, 100.0)` only if UI requires a non-negative bar.
  - **Quintile cutoff caveat:** Exact numeric UK Biobank quintile cutoffs from `windred_sri_2024` were **not** verified verbatim in the retrieved abstract/snippet (cohort median ~81; Q1 least regular vs. Q2–Q5 higher regularity). Do **not** hard-code Windred quintile cutoffs as universal pass/fail bands; show SRI with personal 7d/30d trend instead.
  - **Simpler companion metric:** **Bedtime/wake-time & sleep-midpoint standard deviation (minutes)** over 7d/30d, which requires only `SleepSessionRecord.startTime`, `endTime`, and nullable `startZoneOffset`/`endZoneOffset` (fall back to device local zone when null).

### 1.5 Mindfulness Session Context
- **Rusch et al. (2019), *Annals of the NY Academy of Sciences* (`rusch_mindfulness_2019`):** Meta-analysis of 18 RCTs (N = 1,654). Compared with nonspecific active controls, mindfulness meditation showed **moderate evidence** of improving sleep quality (post-intervention ES = 0.33, 95% CI 0.17–0.48; follow-up ES = 0.54, 95% CI 0.24–0.84). Compared with specific evidence-based active controls (e.g., CBT-I), evidence showed **no significant difference** (ES = 0.03, low certainty).
- **Design implication:** Track `MindfulnessSessionRecord` count and weekly duration descriptively alongside sleep trends — never claim mindfulness replaces clinical sleep treatment.

---

## 2. Health Connect Input Mapping & Gaps

| Metric | Primary HC Record / Aggregate | Required Fields | Known Gaps / Caveats |
| --- | --- | --- | --- |
| Sleep duration | `SleepSessionRecord` (`SLEEP_DURATION_TOTAL`) | `startTime`, `endTime`, `stages` | Merge fragmented overnight naps/segments carefully; separate primary night sleep from daytime naps |
| Sleep efficiency | `SleepSessionRecord` | `stages` (`LIGHT`, `DEEP`, `REM`, `SLEEPING`, `AWAKE`, `AWAKE_IN_BED`, `OUT_OF_BED`) | Unavailable if writer records only start/end with no stages or `STAGE_TYPE_UNKNOWN` |
| Sleep stages | `SleepSessionRecord` | `stages` (`LIGHT`, `DEEP`, `REM`) | ~60–75% / ~62% multistage agreement vs PSG (`schyvens_sleep_2024`); descriptive only |
| Sleep regularity (SRI & midpoint SD) | `SleepSessionRecord` | `startTime`, `endTime`, nullable `startZoneOffset`/`endZoneOffset` (fallback to device zone when null), optional `stages` | Requires consistent multi-night history; travel/timezone shifts distort SRI if not normalized to local clock time |
| Mindfulness context | `MindfulnessSessionRecord` (`MINDFULNESS_DURATION_TOTAL`) | `startTime`, `endTime`, `mindfulnessSessionType` | Optional permission (`FEATURE_MINDFULNESS_SESSION`) |

---

## 3. Proposed Rules Summary

| `InsightRuleId` | Formula / Logic | `BaselineWindow` | Insufficient Data Rule | Target Epics | `CitationId`s |
| --- | --- | --- | --- | --- | --- |
| `sleep.duration_band` | Primary night sleep duration vs `≥7h` adult guideline (or age-band if age provided: `13–17y`: `8–10h`, `18–60y`: `≥7h`, `61–64y`: `7–9h`, `65+y`: `7–8h`; **age `<13y` unsupported — raw duration only**) + rolling average | `30d` (min `14` nights); companions `7d` (min `5`), `90d` (min `45`) | Return single-night duration without trend delta if `<min` nights | `E05`, `E07` | `aasm_srs_sleep_2015`, `cdc_sleep_duration` |
| `sleep.efficiency_ratio` | `TST / TIB × 100` excluding `STAGE_TYPE_UNKNOWN` from both `TST` & `TIB` (evaluate unrounded, display rounded int `%`); bands: `≥85.0%` (good continuity), `[75.0%, 85.0%)` (intermediate), `<75.0%` (lower continuity; note young-adult `≤64%` caveat if `age` `18–25y`) | `30d` (min `14` staged nights); `7d` (min `5`) | Return `insufficient_data` if no known stages or `STAGE_TYPE_UNKNOWN > 20%` of session | `E05`, `E07` | `nsf_quality_2017`, `chinoy_sleep_2021` |
| `sleep.stages_personal_baseline` | Stage minutes and `% of totalSleepTime` (`LIGHT`, `DEEP`, `REM`) compared solely to personal 30d mean/SD (no universal pass/fail band) | `30d` (min `14` staged nights) | Return `insufficient_data` if writer lacks `LIGHT`/`DEEP`/`REM` stages | `E05`, `E07` | `nsf_quality_2017`, `chinoy_sleep_2021`, `schyvens_sleep_2024` |
| `sleep.regularity_index` | Open Phillips/Windred SRI (`[-100, 100]` raw; optional `clamp(0, 100)` UI bar) + local-clock bedtime/wake/midpoint SD (min) using `startZoneOffset`/`endZoneOffset` (device zone fallback if null) | `7d` (min `5` consecutive pairs) & `30d` (min `14` nights) | Return `insufficient_data` when `<5` paired nights exist | `E05`, `E07` | `nsf_regularity_2023`, `windred_sri_2024` |
| `sleep.mindfulness_weekly_context` | Rolling 7d count & total minutes of `MindfulnessSessionRecord` alongside sleep trend (descriptive only) | `7d` (min `1` session for non-empty stats; `0` sessions emitted neutrally as `count=0, min=0`) | Return `insufficient_data` only if `FEATURE_MINDFULNESS_SESSION` unavailable or permission denied (never for `0` sessions) | `E05`, `E07` | `rusch_mindfulness_2019` |

**Example non-diagnostic copy (`INV-3`):**
- `sleep.duration_band`: *"Last night: {hours}h {mins}m asleep (30-night average: {avg30}). AASM/SRS and CDC guidelines recommend 7 or more hours per night for most adults. Educational reference only."*
- `sleep.efficiency_ratio`: *"Sleep efficiency: {eff}%. National Sleep Foundation consensus links ≥85% with good sleep continuity, noting consumer wearable staging has lower wake specificity than lab polysomnography."*

---

## 4. Excluded Candidates (`INV-3` / `E02-REQ-02b`)

- **Proprietary composite "Sleep Score" (0–100):** Excluded. Vendor sleep scores rely on closed weighting formulas combining duration, stages, restlessness, and HR with no open consensus validation.
- **Strict Deep % or REM % pass/fail grades:** Excluded. `nsf_quality_2017` lacked universal consensus for stage-percentage cutoffs, and `chinoy_sleep_2021` / `schyvens_sleep_2024` demonstrate ~62% multistage accuracy on consumer devices.
- **Sleep apnea / insomnia screening labels:** Excluded as diagnostic medical claims.
- **Hard-coded "optimal bedtime" or chronotype classification from HC alone:** Deferred/excluded without validated questionnaire input (e.g., MCTQ/MEQ).

---

## 5. Citations

| `CitationId` | Title | Institution / Journal | Pub Date / Year | Verified URL | Access Date |
| --- | --- | --- | --- | --- | --- |
| `aasm_srs_sleep_2015` | Recommended Amount of Sleep for a Healthy Adult: A Joint Consensus Statement (Watson et al.) | AASM / Sleep Research Society (*SLEEP*) | 2015 | https://doi.org/10.5665/sleep.4716 | 2026-12-25 |
| `cdc_sleep_duration` | About Sleep — Recommended Sleep Duration by Age | Centers for Disease Control and Prevention (CDC) | Rolling web guidance (last-updated: May 15, 2024) | https://www.cdc.gov/sleep/ | 2026-12-25 |
| `nsf_quality_2017` | National Sleep Foundation's sleep quality recommendations: first report (Ohayon et al.) | National Sleep Foundation (*Sleep Health*) | Feb 2017 | https://doi.org/10.1016/j.sleh.2016.11.006 | 2026-12-25 |
| `nsf_regularity_2023` | The importance of sleep regularity: A consensus statement of the National Sleep Foundation (Sletten et al.) | National Sleep Foundation (*Sleep Health*) | Dec 2023 | https://doi.org/10.1016/j.sleh.2023.07.016 | 2026-12-25 |
| `windred_sri_2024` | Sleep regularity is a stronger predictor of mortality risk than sleep duration: A prospective cohort study (Windred et al.) | *Sleep* | 2024 | https://doi.org/10.1093/sleep/zsad253 | 2026-12-25 |
| `chinoy_sleep_2021` | Performance of seven consumer sleep-tracking devices compared with polysomnography (Chinoy et al.) | *Sleep* | May 2021 | https://doi.org/10.1093/sleep/zsaa291 | 2026-12-25 |
| `schyvens_sleep_2024` | Accuracy of Fitbit Charge 4, Garmin Vivosmart 4, and WHOOP Versus Polysomnography: Systematic Review (Schyvens et al.) | *JMIR mHealth and uHealth* | Mar 2024 | https://doi.org/10.2196/52192 | 2026-12-25 |
| `rusch_mindfulness_2019` | The effect of mindfulness meditation on sleep quality: a systematic review and meta-analysis of RCTs (Rusch et al.) | *Annals of the New York Academy of Sciences* | 2019 | https://doi.org/10.1111/nyas.13996 | 2026-12-25 |
