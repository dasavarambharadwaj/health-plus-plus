# 05 — Workouts, Intensity Zones & Training Load Research Report

- **Metric Family:** METs & Intensity Minutes, `%HRR` (Karvonen) vs `%HRmax` Zones, Session RPE (`sRPE`), Training Load & ACWR Evidence/Caveats, Resistance/Weekly Volume Progression
- **Access Date:** `2026-12-25`
- **Status:** Draft for Author sign-off (`OQ-2`, `E02-REQ-01`, `E02-REQ-02`, `E02-REQ-02b`, `E02-REQ-07`)
- **Health Connect Inputs Mapped (not cited as evidence):** `ExerciseSessionRecord` (`exerciseType`, `rateOfPerceivedExertion`, `segments`, `laps`, `EXERCISE_DURATION_TOTAL`), `PlannedExerciseSessionRecord`, `HeartRateRecord`, `RestingHeartRateRecord`, `SpeedRecord`, `PowerRecord`, `CyclingPedalingCadenceRecord`, `ActivityIntensityRecord` (`1.2.0-alpha06`)
- **Target Downstream Epics:** `E06` (Workouts & Timeline Glance Widgets), `E08` (Explore Workouts, Routes & Planned)
- **Non-Diagnostic Framing (`INV-3`):** Exercise intensity zones and workload ratios are descriptive training-awareness tools for healthy adults. They do **not** prescribe medical exercise regimens, prevent injuries, or predict injury risk.

---

## 1. Evidence Synthesis

### 1.1 Absolute Intensity: METs & 2024 Adult Compendium
- **2024 Adult Compendium of Physical Activities — Herrmann et al. (2024), *J Sport Health Sci* (`compendium_2024`):** Updates measured energy costs of 1,114 activities for adults aged 19–59 (separating 60+ into an Older Adult Compendium). Standard 1 MET = 3.5 mL O₂/kg/min (quiet sitting). Intensity bands (matching `hhs_pag_2018` and `who_pa_2020`):
  - **Sedentary:** `1.0–1.5 METs`
  - **Light:** `1.6–2.9 METs`
  - **Moderate:** `3.0–5.9 METs`
  - **Vigorous:** `≥ 6.0 METs`
- **Health Connect mapping note:** `ExerciseSessionRecord.exerciseType` has 61 constants but lacks exact speed/grade/resistance metadata for many modalities; therefore MET-based estimates should be tagged as **activity-type estimates** when used as fallback. Prefer `ActivityIntensityRecord` or measured HR-zone minutes where available.

### 1.2 Relative Intensity: `%HRR` (Karvonen) vs. `%HRmax`
- **ACSM Position Stand — Garber et al. (2011), *MSSE* (`acsm_garber_2011`):** Classifies cardiorespiratory intensity using **Heart Rate Reserve (`HRR = HRmax − HRrest`)**, also known as the **Karvonen formula**:
  $$\text{Target HR} = (\text{HRR} \times \%\text{Intensity}) + \text{HR}_{\text{rest}}$$
  - **Moderate intensity:** **`40%–59% HRR`** (approx. Borg 6–20 RPE 12–13)
  - **Vigorous intensity:** **`60%–89% HRR`** (approx. Borg 6–20 RPE 14–17)
  - **Near-maximal to maximal:** **`≥ 90% HRR`**
- **Comparison with AHA `%HRmax` (`aha_thr_rhr`):** When resting HR is unavailable, simpler `%HRmax` reference bands are widely used in public guidance (half-open at `70%` to prevent overlap):
  - **Light / below moderate:** `< 50% HRmax`
  - **Moderate:** `[50%, 70%) HRmax`
  - **Vigorous:** `[70%, 85%] HRmax`
  - **Above vigorous / near-maximal:** `> 85% HRmax`
- **Preference & caveat:** Prefer **`%HRR` (Karvonen)** when both a personal resting HR baseline (`RestingHeartRateRecord`) and `HRmax` (user-measured or Tanaka `208 − 0.7 × age`, `tanaka_hrmax_2001`) exist because `%HRR` adapts to individual resting HR; fall back to `%HRmax` when RHR is missing. Always note ±10–11 bpm `HRmax` estimation error and medications (e.g., beta-blockers) that blunt HR response.

### 1.3 Internal Training Load: Session RPE (`sRPE`)
- **Foster et al. (2001), *JSCR* (`foster_srpe_2001`):** Quantifies internal session load via the modified Borg CR-10 scale (`0` = rest, `10` = maximal), ideally recorded ~30 minutes post-session:
  $$\text{sRPE load (AU)} = \text{session\_duration\_minutes} \times \text{RPE}_{0\text{–}10}$$
  Strongly correlates with heart-rate-derived training impulse (TRIMP) across continuous and intermittent exercise.
- **Health Connect alignment:** `ExerciseSessionRecord.rateOfPerceivedExertion: Float?` exists natively in the SDK! Always check scale bounds (ignore null/out-of-range values) and note whether the source app uses Borg CR-10 (0–10) vs. 6–20 (only compute `sRPE` directly when values sit in `[0, 10]`, flagging unknown scales conservatively).

### 1.4 Weekly Volume Progression & Acute:Chronic Workload Ratio (ACWR) Controversy
- **Gabbett (2016), *BJSM* (`gabbett_acwr_2016`):** Popularized the coupled **ACWR** (`7-day rolling load ÷ 28-day rolling weekly average load`), proposing `0.8–1.3` as a "sweet spot" and `> 1.5` as elevated injury-risk spike zone.
- **Critical methodological rebuttal — Impellizzeri et al. (2020), *IJSPP* (`impellizzeri_acwr_2020`) & *JAT* (`impellizzeri_jat_2020`):** Exposed fundamental flaws in coupled ACWR:
  - **Mathematical coupling:** Including the 7-day acute load inside the 28-day chronic denominator induces spurious correlation.
  - **Arbitrary time windows & weak individual prediction:** No single `7d:28d` ratio universally predicts injury across sports, modalities, or individuals.
  - **Noise across mixed units:** Combining heterogeneous sessions (e.g., running + strength) inflates variance.
- **Design decision (`E02-REQ-02b`):** Do **NOT** display coupled ACWR as an "injury risk predictor" or traffic-light "danger zone." Instead, expose a **transparent, descriptive Weekly Load Trend**: `7-day total load (or duration)` alongside the **preceding 28-day uncoupled weekly average** (days `-35` to `-8`, or plainly labeled 4-week average) with an explicit note that rapid spikes warrant listening to recovery cues rather than citing an injury-risk ratio.

### 1.5 Muscle-Strengthening Frequency
- **WHO 2020 (`who_pa_2020`) & HHS 2018 (`hhs_pag_2018`):** Adults should perform muscle-strengthening activities involving major muscle groups on **`≥ 2 days/week`**.
- Map via `ExerciseSessionRecord.exerciseType` constants representing resistance/strength/calisthenics/bodyweight training (distinct calendar days per rolling 7-day window).

---

## 2. Health Connect Input Mapping & Gaps

| Metric | Primary HC Record / Aggregate | Fields | Known Gaps / Caveats |
| --- | --- | --- | --- |
| Workout duration & count | `ExerciseSessionRecord` (`EXERCISE_DURATION_TOTAL`) | `startTime`, `endTime`, `exerciseType` | Overlapping multi-app sessions need deduplication (`dataOrigin` awareness) |
| HR exercise zones | `HeartRateRecord` + `RestingHeartRateRecord` | `samples` (BPM), `beatsPerMinute` | Requires caller-supplied `age` or `measuredHrMax` (`required_for_band`); beta-blockers invalidate standard HR zones |
| Session RPE load (`sRPE`) | `ExerciseSessionRecord` | `rateOfPerceivedExertion: Float?`, duration | Many apps leave RPE `null`; verify `0–10` scale before computing AU |
| Strength days/week | `ExerciseSessionRecord` | `exerciseType`, `segments` | Cannot verify "all major muscle groups" without user-logged muscle groups |
| Power / speed / cadence | `PowerRecord`, `SpeedRecord`, `CyclingPedalingCadenceRecord` | `samples`, aggregates | Descriptive workout metrics & personal bests only; no universal population cutoffs |
| Planned vs. completed | `PlannedExerciseSessionRecord` | `completedExerciseSessionId`, `blocks` | Adherence tracking only (descriptive) |

---

## 3. Proposed Rules Summary

| `InsightRuleId` | Formula / Logic | `BaselineWindow` | Insufficient Data Rule | Target Epics | `CitationId`s |
| --- | --- | --- | --- | --- | --- |
| `workouts.hrr_zone_minutes` | Time in `%HRR` bands (evaluate unrounded, display rounded int min): `<40%` light, `[40%, 60%)` moderate, `[60%, 90%)` vigorous, `≥90%` near-max using `HRmax` (measured or Tanaka) & 30d `HRrest`; fallback to AHA `%HRmax` (`<50%`, `[50%, 70%)`, `[70%, 85%]`, `>85%`) if `HRrest` missing | `HRrest`: `30d`, min `5` days (lower bar than `#11`/`#16` `14d` trend or `#33` `7d` flag so newer users still get adaptive zones); `7d` weekly rollup | Return `insufficient_data` if no `age`/`measuredHrMax` or no session HR samples | `E06`, `E08` | `acsm_garber_2011`, `aha_thr_rhr`, `tanaka_hrmax_2001` |
| `workouts.srpe_session_load` | `duration_min × rpe` (when `0 <= rpe <= 10`); weekly sum vs personal 30d/90d weekly baseline | `30d` (min `2` rated weeks) & `90d` (min `4` rated weeks) | Return `insufficient_data` if `rateOfPerceivedExertion` is null or out of `0–10` | `E06`, `E08` | `foster_srpe_2001` |
| `workouts.weekly_volume_trend` | Rolling 7-day total exercise duration (plus optional `sRPE` AU when rated: `current7dLoadAu`, `prior4wAvgLoadAu`, `loadPctDelta`) vs preceding 4-week (`28d` uncoupled) weekly average (`% change`, descriptive only — **no injury-risk ACWR score**) | `35d` uncoupled span (`unit="weeks"`: ≥3 completed prior weeks in days `-35..-8` vs current `7d`; `90d` optional long trend) | Return current 7d total with `insufficient_baseline` if `<3` prior weeks | `E06`, `E08` | `impellizzeri_acwr_2020`, `impellizzeri_jat_2020`, `gabbett_acwr_2016` |
| `workouts.strength_days_weekly` | Distinct local calendar days in rolling 7d with strength-classified `ExerciseSessionRecord`; compare to `≥ 2 days/week` | `7d` (rolling) | Report `0` neutrally or `permission_missing` if `ExerciseSessionRecord` denied | `E06`, `E08`, `E10` | `who_pa_2020`, `hhs_pag_2018` |

**Example non-diagnostic copy (`INV-3`):**
- `workouts.hrr_zone_minutes`: *"Moderate (40–59% HRR): {modMin} min · Vigorous (60–89% HRR): {vigMin} min. Zones use ACSM Heart Rate Reserve with your resting HR ({rhr} bpm) and estimated HRmax ({hrMax} bpm ±10–11 bpm)."*
- `workouts.weekly_volume_trend`: *"Past 7 days: {w7Min} min total exercise vs. prior 4-week average of {prev4wAvg} min/week ({pctDelta}%). Shown for training awareness only — ratios do not predict injury risk."*

---

## 4. Excluded Candidates (`INV-3` / `E02-REQ-02b`)

- **Coupled ACWR "injury risk / danger zone" (`0.8–1.3` sweet spot, `>1.5` high risk):** Excluded as a predictive risk alert per `impellizzeri_acwr_2020` and `impellizzeri_jat_2020` (mathematical coupling & weak individual prediction).
- **Proprietary "Training Readiness" / "Training Load Focus" / "Recovery Time (hours)" algorithms:** Excluded as closed vendor models.
- **Automated Functional Threshold Power (FTP) or Lactate Threshold estimation from submaximal wrist PPG:** Excluded without validated open protocol and lab/field test inputs.
- **Fixed universal "10% weekly mileage increase rule" as a safety guarantee:** Excluded as folklore lacking causal validation across all populations; show descriptive `% change` instead.

---

## 5. Citations

| `CitationId` | Title | Institution / Journal | Pub Date / Year | Verified URL | Access Date |
| --- | --- | --- | --- | --- | --- |
| `compendium_2024` | 2024 Adult Compendium of Physical Activities (Herrmann et al.) *(background context only — no bound rule uses unverified MET lookups)* | *Journal of Sport and Health Science* | 2024 | https://doi.org/10.1016/j.jshs.2023.10.010 | 2026-12-25 |
| `acsm_garber_2011` | Quantity and Quality of Exercise for Developing and Maintaining Fitness: ACSM Position Stand (Garber et al.) | ACSM (*MSSE*) | 2011 | https://doi.org/10.1249/MSS.0b013e318213fefb | 2026-12-25 |
| `foster_srpe_2001` | A new approach to monitoring exercise training (Foster et al.) | *Journal of Strength and Conditioning Research* | 2001 | https://doi.org/10.1519/00124278-200102000-00019 | 2026-12-25 |
| `gabbett_acwr_2016` | The training-injury prevention paradox: should athletes be training smarter and harder? (Gabbett) | *British Journal of Sports Medicine* | 2016 | https://doi.org/10.1136/bjsports-2015-095788 | 2026-12-25 |
| `impellizzeri_acwr_2020` | Acute:Chronic Workload Ratio: Conceptual Issues and Fundamental Pitfalls (Impellizzeri et al.) | *Int J Sports Physiol Perform* | Jun 2020 | https://doi.org/10.1123/ijspp.2019-0864 | 2026-12-25 |
| `impellizzeri_jat_2020` | Training Load and Its Role in Injury Prevention, Part 2: Conceptual and Methodological Pitfalls (Impellizzeri et al.) | *Journal of Athletic Training* | Sep 2020 | https://doi.org/10.4085/1062-6050-501-19 | 2026-12-25 |
| `aha_thr_rhr` | Target Heart Rates Chart | American Heart Association (AHA) | Rolling web guidance (last-reviewed: Aug 12, 2024) | https://www.heart.org/en/healthy-living/fitness/fitness-basics/target-heart-rates | 2026-12-25 |
| `tanaka_hrmax_2001` | Age-predicted maximal heart rate revisited (Tanaka et al.) | *JACC* | 2001 | https://doi.org/10.1016/s0735-1097(00)01054-8 | 2026-12-25 |
| `who_pa_2020` | WHO guidelines on physical activity and sedentary behaviour | WHO | 2020 | https://www.who.int/publications/i/item/9789240015128 | 2026-12-25 |
| `hhs_pag_2018` | Physical Activity Guidelines for Americans, 2nd edition | HHS | 2018 | https://health.gov/sites/default/files/2019-09/Physical_Activity_Guidelines_2nd_edition.pdf | 2026-12-25 |
