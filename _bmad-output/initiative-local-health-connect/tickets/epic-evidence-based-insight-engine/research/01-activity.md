# 01 — Activity & Daily Movement Research Report

- **Metric Family:** Activity, Steps, Intensity Minutes, Energy Expenditure & Sedentary Guidance (primary adult target: ages 18–64; adults 65+ add multicomponent balance/strength work per `who_pa_2020` / `hhs_pag_2018`)
- **Access Date:** `2026-12-25`
- **Status:** Draft for Author sign-off (`OQ-2`, `E02-REQ-01`, `E02-REQ-02`, `E02-REQ-07`)
- **Health Connect Inputs Mapped (not cited as evidence):** `StepsRecord`, `StepsCadenceRecord`, `DistanceRecord`, `ActiveCaloriesBurnedRecord`, `TotalCaloriesBurnedRecord`, `ActivityIntensityRecord` (`1.2.0-alpha06` / `FEATURE_ACTIVITY_INTENSITY`), `ElevationGainedRecord`, `FloorsClimbedRecord`, `WheelchairPushesRecord`
- **Target Downstream Epics:** `E04` (Core Activity Glance Widgets), `E07` (Explore shell / cross-family context), `E10` (You / routine targets)
- **Non-Diagnostic Framing (`INV-3`):** All targets, ranges, and interpretations are general educational guidelines for apparently healthy adults. They do not constitute medical advice, exercise prescriptions, or clinical diagnoses.

---

## 1. Evidence Synthesis

### 1.1 Weekly Moderate-to-Vigorous Physical Activity (MVPA)
Both the **WHO 2020 Guidelines on Physical Activity and Sedentary Behaviour** (`who_pa_2020`) and the **HHS Physical Activity Guidelines for Americans, 2nd Edition (2018)** (`hhs_pag_2018`, summarized in `piercy_pag_2018` and echoed by `cdc_pa_overview`) converge on the same weekly aerobic guidance for adults (18–64 years):
- **Moderate-intensity aerobic activity:** `150–300 minutes/week` (3.0–5.9 METs)
- **Vigorous-intensity aerobic activity:** `75–150 minutes/week` (≥ 6.0 METs)
- **Equivalent combination rule:** `1 minute vigorous ≈ 2 minutes moderate`, so:
  $$\text{MVPA\_eq\_minutes} = \text{moderate\_minutes} + (2 \times \text{vigorous\_minutes})$$
- **Volume bands (HHS 2018 `hhs_pag_2018`):**
  - *No recorded MVPA:* 0 eq. min/week (note: absence of recorded data is not proof of inactivity)
  - *Below guideline range:* 1–149 eq. min/week ("some activity is better than none")
  - *Meets guideline range (Active):* 150–300 eq. min/week (~500–1,000 MET-minutes/week)
  - *Above guideline range (Highly active):* > 300 eq. min/week ("additional health benefits")
- **Muscle-strengthening complement:** ≥ 2 days/week involving all major muscle groups (tracked via `ExerciseSessionRecord` types where available; see `05-workouts.md`).
- **Core principle:** Doing *some* physical activity is better than doing none; no minimum bout length (e.g., 10-minute bout rule was removed in 2018/2020 guidelines).

### 1.2 Daily Step Counts & Dose-Response Plateaus
Large device-measured prospective meta-analyses refute the unverified cultural "10,000 steps/day" rule:
- **Paluch et al. (2022), *The Lancet Public Health* (`paluch_steps_2022`):** Harmonized meta-analysis of 15 cohorts (N = 47,471 adults; median 7.1-year follow-up). Compared to the lowest quartile (~3,553 steps/day), higher step quartiles showed progressively lower all-cause mortality risk (Q2 ~5,801: HR 0.60; Q3 ~7,842: HR 0.55; Q4 ~10,901: HR 0.47). Risk reduction plateaued at:
  - **Adults ≥ 60 years:** `6,000–8,000 steps/day`
  - **Adults < 60 years:** `8,000–10,000 steps/day`
- **Ding et al. (2025), *The Lancet Public Health* (`ding_steps_2025`):** Systematic review and dose-response meta-analysis across 57 studies / 35 cohorts. Found an inverse, non-linear association with an **inflection around 5,000–7,000 steps/day**; compared with 2,000 steps/day, **7,000 steps/day** was associated with a 47% lower all-cause mortality risk (HR 0.53, 95% CI 0.46–0.60), with attenuated marginal gains above ~7,000 steps/day across several outcomes.
- **Disagreement / nuance to surface:** Optimal plateau ranges differ modestly by age (< 60 vs ≥ 60) and study cohort (7,000 in Ding 2025 vs 8,000–10,000 for < 60 in Paluch 2022). Because Health Connect does not supply user age, default educational context should use **7,000 steps/day** as a research-backed reference milestone alongside personal baselines, and optionally widen to the age-stratified Paluch band only if the user supplies age (`required_for_band`). Note also that observational cohort associations are non-causal.

### 1.3 Walking Cadence as Intensity Heuristic
- **Tudor-Locke et al. (2018), *BJSM* (`tudor_locke_2018`):** Narrative review establishing **`100 steps/min`** as a practical heuristic threshold for absolutely-defined moderate-intensity walking (≥ 3.0 METs) in adults.
- **Tudor-Locke et al. (2019), *IJBNPA* CADENCE-adults (`tudor_locke_2019`):** Empirical calibration in 21–40-year-olds supporting **`100 steps/min`** for moderate (≥ 3 METs) and **`130 steps/min`** (regression ~129 steps/min) for vigorous (≥ 6 METs) walking.
- **Caveat:** Applies strictly to continuous ambulatory walking/running; non-ambulatory activities (cycling, swimming, strength training, wheelchair propulsion) are misclassified by step cadence. Prefer `ActivityIntensityRecord` when available and treat `StepsCadenceRecord` only as a fallback heuristic explicitly tagged as cadence-estimated.

### 1.4 Sedentary Behaviour
- **WHO 2020 (`who_pa_2020`) & HHS 2018 / CDC (`hhs_pag_2018`, `cdc_pa_overview`):** Both strongly advise adults to *limit sedentary time and replace it with movement of any intensity (including light)*.
- **Evidence gap:** WHO explicitly concluded in 2020 that evidence was **insufficient to set a single numeric daily sitting-time cutoff** (e.g., "max X hours sitting"). Therefore, `health ++` **must not invent a rigid numeric sedentary threshold**; it may only display contextual educational reminders or count active vs. zero-step waking hours descriptively without claiming a validated cutoff.

### 1.5 Active & Total Energy Expenditure
- CDC (`cdc_pa_overview`) notes that energy expenditure increases with physical activity and varies substantially across individuals by body mass, composition, and metabolic factors.
- Wearable-estimated `ActiveCaloriesBurnedRecord` and `TotalCaloriesBurnedRecord` vary across devices/algorithms and lack a single open institutional "target kcal/day" guideline independent of dietary intake and body composition goals. Therefore, energy expenditure rules should use **personal rolling baselines** (7d/30d/90d) rather than generic population calorie targets.

---

## 2. Health Connect Input Mapping & Gaps

| Metric | Primary HC Record / Aggregate | Fallback / Companion | Known Gaps / Caveats |
| --- | --- | --- | --- |
| Weekly MVPA minutes | `ActivityIntensityRecord` (`MODERATE_DURATION_TOTAL`, `VIGOROUS_DURATION_TOTAL`, `INTENSITY_MINUTES_TOTAL`) | `StepsCadenceRecord` (heuristic `[100, 130)` / `≥130` spm) or HR-zone workout minutes (`05-workouts.md`) | `ActivityIntensityRecord` requires `connect-client:1.2.0-alpha06` + `FEATURE_ACTIVITY_INTENSITY`; prefer computing `mod + 2*vig` from `MODERATE_DURATION_TOTAL` + `VIGOROUS_DURATION_TOTAL` rather than blindly trusting `INTENSITY_MINUTES_TOTAL` (verify SDK weighting in Story `2.2`) |
| Daily steps & baseline | `StepsRecord` (`COUNT_TOTAL`) | `WheelchairPushesRecord` (`COUNT_TOTAL`) shown separately, never merged | No age in HC for Paluch `<60` vs `≥60` plateau band |
| Walking cadence intensity | `StepsCadenceRecord` (`samples`: steps/min) | None | Valid only for walking/running; age-calibrated primarily on 21–40y in `tudor_locke_2019` |
| Active & total energy | `ActiveCaloriesBurnedRecord` (`ACTIVE_CALORIES_TOTAL`), `TotalCaloriesBurnedRecord` (`ENERGY_TOTAL`) | `BasalMetabolicRateRecord` (see `06-body-composition.md`) | Consumer kcal estimates carry large inter-device error; invalidate today's `TotalCaloriesBurned` per `AD-3` |
| Distance / elevation / floors | `DistanceRecord`, `ElevationGainedRecord`, `FloorsClimbedRecord` | — | Descriptive tracking & personal baseline only; no institutional daily cutoff |

---

## 3. Proposed Rules Summary

| `InsightRuleId` | Formula / Logic | `BaselineWindow` | Insufficient Data Rule | Target Epics | `CitationId`s |
| --- | --- | --- | --- | --- | --- |
| `activity.mvpa_weekly_minutes` | `eqMin = mod + 2 * vig` from `MODERATE_DURATION_TOTAL` + `VIGOROUS_DURATION_TOTAL` (evaluate unrounded, display rounded int min) over rolling 7d; half-open bands: `0` (none), `(0, 150)` (below), `[150, 300]` (meets), `>300` (above). Primary adult guidance `18–64y` (note `65+` balance/strength) | `7d`, min `1` day w/ intensity data (flag partial week if `<7` days covered) | Return `insufficient_data` if `ActivityIntensityRecord` permission denied or no records and no cadence fallback | `E04`, `E07`, `E10` | `who_pa_2020`, `who_pa_bjsm_2020`, `hhs_pag_2018`, `piercy_pag_2018`, `cdc_pa_overview` |
| `activity.steps_daily_reference` | Daily `COUNT_TOTAL` vs 7d/30d/90d rolling mean; contextualize against 5,000–7,000 inflection (or 6–8k `≥60` / 8–10k `<60` if age supplied) | `30d` (min `14` days); companions `7d` (min `5`) & `90d` (min `45`) | Return raw today count with `insufficient_baseline` if fewer than min days | `E04`, `E07`, `E10` | `paluch_steps_2022`, `ding_steps_2025` |
| `activity.cadence_intensity_minutes` | Count minutes where `steps/min` is `[100, 130)` (moderate heuristic) or `≥130` (vigorous heuristic; evaluate unrounded, display rounded int min) when `ActivityIntensityRecord` is absent; note calibration primarily on ages `21–40y` (`tudor_locke_2019`) | `7d`, min `3` days w/ cadence samples | Return `insufficient_data` if `StepsCadenceRecord` unavailable or sparse | `E04`, `E07` | `tudor_locke_2018`, `tudor_locke_2019` |
| `activity.active_energy_baseline` | Daily `ACTIVE_CALORIES_TOTAL` compared to personal rolling average (`% delta` and kcal delta); no population kcal target | `30d` (min `14` days); companion `7d` (min `5`) | Return `insufficient_baseline` when `<14` days (or `<5` for 7d) | `E04`, `E07` | `cdc_pa_overview` |

**Example non-diagnostic copy (`INV-3`):**
- `activity.mvpa_weekly_minutes`: *"Rolling 7-day equivalent moderate-to-vigorous activity: {eqMin} min ({modMin} min moderate, {vigMin} min vigorous). WHO and HHS adult guidelines suggest 150–300 equivalent minutes per week, with any movement providing benefit. Educational reference only."*
- `activity.steps_daily_reference`: *"Today: {steps} steps (30-day average: {avg30}). Meta-analyses observe substantial mortality-risk flattening around 5,000–7,000 steps/day (up to 6,000–8,000 for ages 60+ or 8,000–10,000 under 60), though associations are observational."*

---

## 4. Excluded Candidates (`INV-3` / `E02-REQ-02b`)

- **Hard-coded 10,000 steps/day universal requirement:** Excluded as a health claim (marketing origin; not supported as a universal minimum by `paluch_steps_2022` or `ding_steps_2025`). Users may still set a personal 10,000-step *Routine Target* in `E10`.
- **Numeric "max hours sitting/day" sedentary alarm threshold:** Excluded because WHO 2020 (`who_pa_2020`) explicitly found insufficient evidence for a single numerical cutoff.
- **Generic daily calorie-burn targets (e.g., "burn 500 active kcal/day"):** Excluded due to individual metabolic variance and device estimation error.
- **Proprietary "Active Zone Minutes" / "Move Ring" composite formulas:** Excluded as vendor-specific black-box scoring; use transparent WHO/HHS `1× mod + 2× vig` equivalence instead.

---

## 5. Citations

| `CitationId` | Title | Institution / Journal | Pub Date / Year | Verified URL | Access Date |
| --- | --- | --- | --- | --- | --- |
| `who_pa_2020` | WHO guidelines on physical activity and sedentary behaviour (ISBN 978-92-4-001512-8) | World Health Organization (WHO) | 2020 | https://www.who.int/publications/i/item/9789240015128 | 2026-12-25 |
| `who_pa_bjsm_2020` | World Health Organization 2020 guidelines on physical activity and sedentary behaviour (BJSM summary) | British Journal of Sports Medicine / WHO | 2020 | https://doi.org/10.1136/bjsports-2020-102955 | 2026-12-25 |
| `hhs_pag_2018` | Physical Activity Guidelines for Americans, 2nd edition | U.S. Department of Health and Human Services (HHS) | 2018 | https://health.gov/sites/default/files/2019-09/Physical_Activity_Guidelines_2nd_edition.pdf | 2026-12-25 |
| `piercy_pag_2018` | The Physical Activity Guidelines for Americans (Piercy et al.) | JAMA | 2018 | https://doi.org/10.1001/jama.2018.14854 | 2026-12-25 |
| `cdc_pa_overview` | Adult Activity: An Overview (Physical Activity Basics) | Centers for Disease Control and Prevention (CDC) | Rolling web guidance (last-reviewed: Dec 2025; sub-pages through Mar 2026) | https://www.cdc.gov/physical-activity-basics/ | 2026-12-25 |
| `paluch_steps_2022` | Daily steps and all-cause mortality: a meta-analysis of 15 international cohorts (Paluch et al.) | The Lancet Public Health | Mar 2022 | https://doi.org/10.1016/S2468-2667(21)00302-9 | 2026-12-25 |
| `ding_steps_2025` | Daily steps and health outcomes in adults: a systematic review and dose-response meta-analysis (Ding et al.) | The Lancet Public Health | 2025 | https://doi.org/10.1016/S2468-2667(25)00164-1 | 2026-12-25 |
| `tudor_locke_2018` | How fast is fast enough? Walking cadence (steps/min) as a practical estimate of intensity in adults (Tudor-Locke et al.) | British Journal of Sports Medicine | 2018 | https://doi.org/10.1136/bjsports-2017-097628 | 2026-12-25 |
| `tudor_locke_2019` | Walking cadence (steps/min) and intensity in 21–40 year olds: CADENCE-adults (Tudor-Locke et al.) | International Journal of Behavioral Nutrition and Physical Activity | 2019 | https://doi.org/10.1186/s12966-019-0769-6 | 2026-12-25 |
