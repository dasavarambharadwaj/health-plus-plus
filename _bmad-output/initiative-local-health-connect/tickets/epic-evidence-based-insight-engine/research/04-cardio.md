# 04 — Cardio & Cardiorespiratory Fitness Research Report

- **Metric Family:** Cardiorespiratory Fitness (`VO2Max`), Resting Heart Rate Epidemiology & Reference Bands, Age-Predicted `HRmax` Formulas, Continuous Heart Rate Context
- **Access Date:** `2026-12-25`
- **Status:** Draft for Author sign-off (`OQ-2`, `E02-REQ-01`, `E02-REQ-02`, `E02-REQ-07`)
- **Health Connect Inputs Mapped (not cited as evidence):** `Vo2MaxRecord` (`vo2MillilitersPerMinuteKilogram`, `measurementMethod`), `RestingHeartRateRecord`, `HeartRateRecord` (plus `heart_rate_minutes` cache rollup per `AD-3`)
- **Target Downstream Epics:** `E07` (Explore Sleep/Recovery/Cardio), `E08` (Explore Workouts — HRmax input for zones)
- **Non-Diagnostic Framing (`INV-3`):** CRF norms, RHR bands, and HRmax equations are educational references for general adult populations. Consumer wearable `VO2max` estimates and predicted `HRmax` values are **not** substitutes for clinical cardiopulmonary exercise testing (CPET) or medical cardiac evaluation.

---

## 1. Evidence Synthesis

### 1.1 Cardiorespiratory Fitness (`VO2Max`) & FRIEND Registry Norms
- **AHA Scientific Statement — Ross et al. (2016), *Circulation* (`aha_crf_2016`):** Advocates treating cardiorespiratory fitness (CRF) as an important clinical indicator because higher CRF strongly tracks lower cardiovascular and all-cause mortality independent of traditional risk factors.
- **FRIEND Registry Reference Standards (directly measured CPET):**
  - **Kaminsky et al. (2015), *Mayo Clinic Proceedings* (`friend_2015`):** 7,783 maximal treadmill tests (U.S. adults aged 20–79, RER ≥ 1.0). Median (50th percentile) reference values (mL/kg/min): 20–29y Men 48.0 / Women 37.6; 50–59y Men 32.6 / Women 23.4; 70–79y Men 24.4 / Women 18.3 (~10% decline/decade).
  - **Kaminsky et al. (2022), *Mayo Clinic Proceedings* (`friend_2022`):** Expanded registry (16,278 treadmill + 6,101 cycle tests, ages up to 89). Updated **50th percentile treadmill `VO2peak` (mL/kg/min)** — preferred contemporary baseline (1.5–4.6 mL/kg/min lower than 2015):
    | Age Group | Men (50th pct) | Women (50th pct) |
    | --- | --- | --- |
    | 20–29 | 46.5 | 36.6 |
    | 30–39 | 39.7 | 28.3 |
    | 40–49 | 35.3 | 25.7 |
    | 50–59 | 29.2 | 22.9 |
    | 60–69 | 24.6 | 19.6 |
    | 70–79 | 20.6 | 17.2 |

    *(Note: `friend_2022` covers ages up to 89, but the `80–89` row was not retrieved verbatim in this run and is omitted rather than guessed.)*
- **Wearable estimation caveat — INTERLIVE Network Meta-Analysis, Molina-Garcia et al. (2022), *Sports Medicine* (`interlive_vo2_2022`):** Consumer wearables estimate `VO2max` submaximally via proprietary heart-rate/speed algorithms rather than direct gas exchange. While group-level mean bias can be modest, **individual limits of agreement are wide** (studies show typical MAPEs ranging ~7–8% on some chest-strap-paired running devices up to ~13–16% underestimation on some wrist-only watches). **Always surface `Vo2MaxRecord.measurementMethod`** (`METABOLIC_CART` vs `HEART_RATE_RATIO` / `COOPER_TEST` / `ROCKPORT_FITNESS_TEST` / `MULTISTAGE_FITNESS_TEST` / `OTHER`) and note that wearable estimates are best for **within-device trend tracking**, not diagnostic labeling.
- **Demographic gap:** Health Connect lacks age and biological sex, both required to look up FRIEND percentile references (`required_for_band`). Without them, display absolute value + personal 90-day trend only.

### 1.2 Resting Heart Rate (RHR) Reference Bands & Mortality Context
- **AHA Target & Resting Heart Rate Guidance (`aha_thr_rhr`):** Typical healthy adult RHR is **60–100 bpm**. Well-conditioned endurance athletes commonly sit below 60 bpm (e.g., 40–50 bpm). Outside of conditioning, persistent RHR `< 60 bpm` (bradycardia) or `> 100 bpm` (tachycardia) warrants discussing with a clinician, particularly with symptoms.
- **Epidemiological gradient (observational, non-causal):**
  - **Zhang et al. (2016), *CMAJ* (`zhang_rhr_2016`):** Meta-analysis (N > 1.2M; ~78,000 deaths). Risk rises progressively even within 60–100 bpm — roughly **+9% all-cause mortality risk per +10 bpm increment**.
  - **Jensen et al. (2013), *Heart* (`jensen_rhr_2013`):** Copenhagen Male Study (N = 2,798; 16-year follow-up). Elevated RHR remained an independent predictor of mortality after adjusting for `VO2max` and lifestyle factors.
- **Real-world wearable distribution:** **Quer et al. (2020), *PLOS ONE* (`quer_rhr_2020`):** Mean daily RHR ~65 bpm across 92,457 adults (wide healthy span 40–109 bpm).

### 1.3 Age-Predicted Maximal Heart Rate (`HRmax`) Formulas
Empirical equations outperform the traditional `220 − age` convention (graphical rule of thumb that systematically underestimates `HRmax` in older adults):
- **Tanaka et al. (2001), *JACC* (`tanaka_hrmax_2001`):** **`208 − (0.7 × age)`** — meta-analysis of 351 studies (N = 18,712) + lab validation (N = 514); independent of sex and habitual activity status. **Recommended default equation** when user supplies age and has no measured `HRmax`.
- **Gellish et al. (2007), *MSSE* (`gellish_hrmax_2007`):** **`207 − (0.7 × age)`** — 25-year longitudinal tracking (132 subjects, 908 tests); corroborates Tanaka slope.
- **Nes et al. (2013), *HUNT Fitness Study* (`nes_hrmax_2013`):** **`211 − (0.64 × age)`** — population-based sample (N = 3,320) with verified CPET; **SEE ≈ 10.8 bpm**.
- **Critical caveat:** *All* age-predicted equations carry a standard error of roughly **±10–11 bpm**! Users on HR-lowering medications (e.g., beta-blockers) or with directly measured max HR should be able to override `HRmax` explicitly in settings (`E10`).

---

## 2. Health Connect Input Mapping & Gaps

| Metric | Primary HC Record / Aggregate | Fields | Known Gaps / Caveats |
| --- | --- | --- | --- |
| `VO2max` | `Vo2MaxRecord` | `vo2MillilitersPerMinuteKilogram`, `measurementMethod` | Age & sex required for FRIEND lookup (`required_for_band`); **no treadmill/cycle modality field exists in HC**; wearable vs CPET methods are not interchangeable |
| Resting HR | `RestingHeartRateRecord` | `beatsPerMinute`, `BPM_AVG/MIN/MAX` | Combine with `recovery.rhr_baseline_delta`; clinical flag note handled in `07-clinical-reference-ranges.md` |
| Continuous HR context | `HeartRateRecord` (+ `heart_rate_minutes` rollup) | `samples` (BPM), `BPM_AVG/MIN/MAX` | Distinguish resting vs. exercise context; wrist PPG has motion artifacts at high intensity |
| `HRmax` (predicted) | None in HC | Caller-supplied `age` (or user-entered measured `HRmax`) | Required input missing from HC (`INV-4` fallback: do not compute age-predicted zones without age) |

---

## 3. Proposed Rules Summary

| `InsightRuleId` | Formula / Logic | `BaselineWindow` | Insufficient Data Rule | Target Epics | `CitationId`s |
| --- | --- | --- | --- | --- | --- |
| `cardio.vo2max_friend_reference` | Latest `Vo2MaxRecord` (prefer same `measurementMethod`) vs 90d trend + optional FRIEND 2022 treadmill 50th-percentile general reference (only if age & sex supplied in `20–79`; note HC has no treadmill/cycle field) | `90d` (min `2` measurements for trend) | Show raw value + method label if `<2` readings, no age/sex, or age outside `20–79` | `E07` | `aha_crf_2016`, `friend_2022`, `friend_2015`, `interlive_vo2_2022` |
| `cardio.rhr_reference_band` | 7d/30d avg RHR contextualized against AHA `60–100 bpm` typical adult band + observational epidemiologic note (`<60` common in athletes) | `30d` (min `14` days); `7d` (min `5`) | Show single reading w/o trend if `<min` days | `E07`, `E09` | `aha_thr_rhr`, `zhang_rhr_2016`, `jensen_rhr_2013`, `quer_rhr_2020` |
| `cardio.hrmax_estimate` | Pure helper: user-override `measuredHrMax` if supplied; else **Tanaka** `208 − 0.7 × age` (optionally compare Gellish/Nes); always attach `±10–11 bpm` SEE note | None (parameterized by user `age` or `measuredHrMax`) | Return `insufficient_data` if neither `age` nor `measuredHrMax` is provided | `E07`, `E08` | `tanaka_hrmax_2001`, `gellish_hrmax_2007`, `nes_hrmax_2013` |

**Example non-diagnostic copy (`INV-3`):**
- `cardio.vo2max_friend_reference`: *"Estimated VO2max: {val} mL/kg/min (method: {methodLabel}). For ages {ageBand} ({sex}), FRIEND 2022 treadmill CPET median is {median} mL/kg/min. Consumer wearable estimates can differ substantially from lab gas-exchange testing — best used to track personal trends over time."*
- `cardio.hrmax_estimate`: *"Estimated HRmax: {hrMax} bpm (Tanaka formula: 208 − 0.7 × age; typical individual error ±10–11 bpm). Replace with a measured value or clinician guidance if known."*

---

## 4. Excluded Candidates (`INV-3` / `E02-REQ-02b`)

- **"Fitness Age" / "Cardio Age" years-offset formulas:** Excluded. Commercial fitness-age scores vary widely across vendors without a single open institutional formula validated for consumer wearables.
- **Treating `220 − age` as primary `HRmax` equation:** Excluded as primary default because `tanaka_hrmax_2001`, `gellish_hrmax_2007`, and `nes_hrmax_2013` show systematic underestimation in older adults (may be referenced only as historical context).
- **Heart-rate recovery (HRR1/HRR2) abnormal diagnostic cutoff without structured cooldown protocol:** Deferred/excluded until workout cooldown tagging is standardized; free-living HR drops post-activity are confounded by posture and residual movement.

---

## 5. Citations

| `CitationId` | Title | Institution / Journal | Pub Date / Year | Verified URL | Access Date |
| --- | --- | --- | --- | --- | --- |
| `aha_crf_2016` | Importance of Assessing Cardiorespiratory Fitness in Clinical Practice (Ross et al.) | American Heart Association (*Circulation*) | Dec 2016 | https://doi.org/10.1161/CIR.0000000000000461 | 2026-12-25 |
| `friend_2015` | Reference Standards for Cardiorespiratory Fitness Measured With CPET: FRIEND (Kaminsky et al.) | *Mayo Clinic Proceedings* | Nov 2015 | https://doi.org/10.1016/j.mayocp.2015.07.026 | 2026-12-25 |
| `friend_2022` | Updated Reference Standards for Cardiorespiratory Fitness Measured with CPET: FRIEND (Kaminsky et al.) | *Mayo Clinic Proceedings* | Feb 2022 | https://doi.org/10.1016/j.mayocp.2021.08.020 | 2026-12-25 |
| `interlive_vo2_2022` | Validity of Estimating Maximal Oxygen Consumption by Consumer Wearables: INTERLIVE Network (Molina-Garcia et al.) | *Sports Medicine* | 2022 | https://doi.org/10.1007/s40279-021-01639-y | 2026-12-25 |
| `aha_thr_rhr` | Target Heart Rates Chart & Resting Heart Rate Guidance | American Heart Association (AHA) | Rolling web guidance (last-reviewed: Aug 12, 2024) | https://www.heart.org/en/healthy-living/fitness/fitness-basics/target-heart-rates | 2026-12-25 |
| `tanaka_hrmax_2001` | Age-predicted maximal heart rate revisited (Tanaka et al.) | *Journal of the American College of Cardiology* | 2001 | https://doi.org/10.1016/s0735-1097(00)01054-8 | 2026-12-25 |
| `gellish_hrmax_2007` | Longitudinal modeling of the relationship between age and maximal heart rate (Gellish et al.) | *Medicine & Science in Sports & Exercise* | 2007 | https://doi.org/10.1097/mss.0b013e31803349c6 | 2026-12-25 |
| `nes_hrmax_2013` | Age-predicted maximal heart rate in healthy subjects: The HUNT fitness study (Nes et al.) | *Scand J Med Sci Sports* | 2013 | https://doi.org/10.1111/j.1600-0838.2012.01445.x | 2026-12-25 |
| `zhang_rhr_2016` | Resting heart rate and all-cause and cardiovascular mortality in the general population: meta-analysis (Zhang et al.) | *CMAJ* | 2016 | https://doi.org/10.1503/cmaj.150535 | 2026-12-25 |
| `jensen_rhr_2013` | Elevated resting heart rate, physical fitness and all-cause mortality: Copenhagen Male Study (Jensen et al.) | *Heart* | 2013 | https://doi.org/10.1136/heartjnl-2012-303375 | 2026-12-25 |
| `quer_rhr_2020` | Inter- and intraindividual variability in daily resting heart rate (Quer et al.) | *PLOS ONE* | Feb 2020 | https://doi.org/10.1371/journal.pone.0227709 | 2026-12-25 |
