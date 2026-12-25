# 03 — Recovery & Autonomic Baseline Research Report

- **Metric Family:** HRV (rMSSD), Resting Heart Rate Trends, Skin Temperature Delta, Respiratory Rate Stability & Transparent Recovery Alternatives
- **Access Date:** `2026-12-25`
- **Status:** Draft for Author sign-off (`OQ-2`, `E02-REQ-01`, `E02-REQ-02`, `E02-REQ-02b`, `E02-REQ-07`)
- **Health Connect Inputs Mapped (not cited as evidence):** `HeartRateVariabilityRmssdRecord`, `RestingHeartRateRecord`, `SkinTemperatureRecord` (`FEATURE_SKIN_TEMPERATURE`), `RespiratoryRateRecord`, `SleepSessionRecord` (context)
- **Target Downstream Epics:** `E05` (Sleep & Recovery Glance Widgets), `E07` (Explore Sleep/Recovery/Cardio)
- **Non-Diagnostic Framing (`INV-3`):** Recovery signals reflect **personal intra-individual variation** across physiological markers. They do **not** compute proprietary "readiness scores," diagnose overtraining syndrome, or detect/diagnose infection or illness.

---

## 1. Evidence Synthesis

### 1.1 Heart Rate Variability (rMSSD) — Personal Baseline Over Population Norms
- **Shaffer & Ginsberg (2017), *Frontiers in Public Health* (`shaffer_hrv_2017`):**
  - RMSSD (root mean square of successive differences between normal heartbeats, ms) is the primary time-domain measure of **vagally mediated (parasympathetic)** heart rate variability.
  - Because raw RMSSD is right-skewed, log transformation (**`lnRMSSD`**) is commonly applied to normalize distributions for longitudinal comparison.
  - Pooled short-term (~5 min resting ECG) adult reference mean cited in the review (from Nunan et al., 2010) is **~42 ms (SD ~15 ms; range ~19–75 ms)**, *however*, Shaffer & Ginsberg explicitly warn that **24-hour, 5-minute, and ultra-short/nocturnal recordings are NOT interchangeable** and baseline HRV varies strongly with age and sex.
- **Plews et al. (2013), *Sports Medicine* (`plews_hrv_2013`) & Plews et al. (2014), *IJSPP* (`plews_hrv_2014`):**
  - Single isolated daily HRV readings are noisy (affected by sleep, alcohol, posture, stress, artifacts).
  - Using a **7-day rolling average of `lnRMSSD`** smooths acute noise and tracks autonomic adaptation relative to an individual's own rolling baseline (typically 30–60 days).
  - **Smallest Worthwhile Change (SWC) band:** Open sports-physiology convention defines the normal individual range as **`baseline_mean ± 0.5 × baseline_SD`** (within-subject SD of `lnRMSSD`; some protocols use `0.5–0.6 × SD`). A 7-day rolling average dipping **below `-0.5 × SD`** flags lower-than-usual parasympathetic activity (educational prompt to consider recovery/load context, not a medical alert).
  - **Minimum sampling compliance (`plews_hrv_2014`):** At least **3 randomly spaced readings per week** produce weekly `lnRMSSD` averages comparable to daily collection.
- **Design implication:** Always compare a user to **their own rolling `lnRMSSD` baseline**. Display raw population context only with a clear recording-method mismatch warning; never rank a user's ms value "good/bad" against an unadjusted adult average.

### 1.2 Resting Heart Rate (RHR) Longitudinal Stability
- **Quer et al. (2020), *PLOS ONE* (`quer_rhr_2020`):** Longitudinal wearable cohort (N = 92,457 adults). Population mean daily RHR was ~65 bpm (spanning **40–109 bpm**); demographics (age, sex, BMI, sleep duration) explained `< 10%` of inter-individual variance. However, **intra-individual RHR is remarkably stable** in the short term, exhibits mild seasonality (higher in January, lower in July), and sustained spikes of **≥ 10 bpm lasting > 1 week** (~20% of users) often reflect physiological stress or systemic change.
- **Design implication:** For recovery framing, compare 7-day rolling RHR and latest RHR against the user's **30-day and 90-day personal baseline** (using mean and SD / z-score) rather than assuming 60 bpm is optimal for everyone. Population clinical flags (`<60` / `>100` bpm) are covered separately in `04-cardio.md` and `07-clinical-reference-ranges.md`.

### 1.3 Skin Temperature Delta & Respiratory Rate Baseline Shifts
- **Smarr et al. (2020), *Scientific Reports* (`smarr_temp_2020`):** Continuous peripheral skin temperature deviations from an individual's personal baseline tracked physiologically meaningful shifts and fever episodes across wearable ring users; absolute peripheral skin temperature depends heavily on measurement site (`FINGER`, `TOE`, `WRIST`) and ambient environment.
- **Mishra et al. (2020), *Nature Biomedical Engineering* (`mishra_wearable_2020`):** Smartwatch cohort showing that personal-baseline deviations in heart rate, steps, and sleep preceded symptom onset in some viral-illness cases — but **with substantial false-positive risk** from non-illness stressors (travel, alcohol, intense training).
- **Miller et al. (2020), *PLOS ONE* (`miller_rr_2020`):** Elevated nocturnal respiratory rate relative to an individual's personal baseline correlated with heightened physiological strain/illness risk in wearable users; absolute healthy adult resting RR is **12–20 breaths/min** (see `07-clinical-reference-ranges.md`).
- **Critical `INV-3` framing:** These studies establish **feasibility of personal-baseline deviation tracking**, NOT validated diagnostic or pre-symptomatic screening thresholds for consumer apps. `health ++` must present skin temp deltas and RR deltas strictly as **"above/below/within your usual baseline"** with zero illness-prediction or fever-diagnosis claims. Note also that menstrual cycle luteal-phase shifts naturally raise basal/skin temperature by a modest amount (Health Connect cycle records are separate and optional).

### 1.4 Composite "Readiness" / "Recovery" Score Assessment
- Peer-reviewed consensus **does not endorse** a single open, universal numeric formula combining HRV, RHR, sleep, skin temperature, and respiratory rate into a `0–100` "Readiness Score."
- Consumer validation literature (`chinoy_sleep_2021`, `schyvens_sleep_2024`, plus lack of peer-reviewed open validation of proprietary black-box readiness weights) confirms vendor readiness scores change silently with firmware updates and lack transparent physiological weights.
- **Approved open alternative (`E02-REQ-02b`):** Expose an **unweighted, transparent Multi-Signal Baseline Status summary** (e.g., *"3 of 4 tracked signals within your usual 30-day range; HRV 7-day average slightly below your usual range"*), listing every underlying signal, its baseline window, and its individual delta — **never** collapsing them into an invented weighted 0–100 number.

---

## 2. Health Connect Input Mapping & Gaps

| Metric | Primary HC Record / Aggregate | Fields | Known Gaps / Caveats |
| --- | --- | --- | --- |
| HRV (`rMSSD`) | `HeartRateVariabilityRmssdRecord` | `heartRateVariabilityMillis: Double` (ms) | No metadata flag for measurement window duration (5-min spot vs. nocturnal average); mixing data sources (`dataOrigin`) breaks baseline comparability |
| Resting HR delta | `RestingHeartRateRecord` | `beatsPerMinute: Long`, `BPM_AVG/MIN/MAX` | Different wearables compute RHR differently (sleep-only vs. waking-rest); keep source consistent or note origin mix |
| Skin temp delta | `SkinTemperatureRecord` (`FEATURE_SKIN_TEMPERATURE`) | `deltas: List<Delta>`, `baseline: Temperature?`, `measurementLocation` (`FINGER`, `TOE`, `WRIST`, `UNKNOWN`), `TEMPERATURE_DELTA_AVG/MIN/MAX` | Deltas depend on location (`FINGER` vs `WRIST`); menstrual cycle shifts not auto-adjusted |
| Respiratory rate stability | `RespiratoryRateRecord` | `rate: Double` (breaths/min) | Sparse on some devices (often sleep-only once per night) |

---

## 3. Proposed Rules Summary

| `InsightRuleId` | Formula / Logic | `BaselineWindow` | Insufficient Data Rule | Target Epics | `CitationId`s |
| --- | --- | --- | --- | --- | --- |
| `recovery.hrv_lnrmssd_baseline` | Guard `rMSSD > 0.0 && rMSSD.isFinite()` before `ln(rMSSD)` (skip invalid samples); 7d rolling mean vs 30d/90d mean ± `0.5 × SD` (SWC band); symmetric within/outside: `[swcLowLn, swcHighLn]` | `30d` (min `14` days); `7d` rolling requires min `3` days (`plews_hrv_2014`); `90d` (min `45`) | Return `insufficient_baseline` if `<14` days for 30d band or `<3` days for 7d mean | `E05`, `E07` | `shaffer_hrv_2017`, `plews_hrv_2013`, `plews_hrv_2014` |
| `recovery.rhr_baseline_delta` | Daily RHR and 7d rolling mean vs 30d/90d personal mean & SD; symmetric convention (pending Author sign-off): within if `abs(zScore) < 1.0`, outside if `abs(zScore) >= 1.0` (also note sustained `≥+10 bpm` over 7d separately) | `30d` (min `14` days); `7d` (min `5`); `90d` (min `45`) | Return raw latest RHR with `insufficient_baseline` when `<min` days | `E05`, `E07` | `quer_rhr_2020` |
| `recovery.skin_temp_delta_baseline` | Mean nightly `TEMPERATURE_DELTA_AVG` vs rolling 30d mean/SD (stratified by `measurementLocation`); symmetric convention (pending Author sign-off): within if `abs(zScore) < 1.5`, outside if `abs(zScore) >= 1.5` | `30d` (min `14` nights) | Return `insufficient_data` if `FEATURE_SKIN_TEMPERATURE` unavailable or `<14` nights | `E05`, `E07` | `smarr_temp_2020`, `mishra_wearable_2020` |
| `recovery.resp_rate_baseline_delta` | Daily `rate` vs 30d mean ± SD; symmetric convention (pending Author sign-off): within if `abs(zScore) < 1.5`, outside if `abs(zScore) >= 1.5` (reference `12–20` adult band separately in `07-clinical-reference-ranges.md`) | `30d` (min `14` days); `7d` (min `5`) | Return `insufficient_baseline` when `<min` days | `E05`, `E07` | `miller_rr_2020` |
| `recovery.signal_summary_unweighted` | Transparent count of available recovery signals (`HRV`, `RHR`, `SkinTemp`, `RespRate`) within vs. outside personal 30d range using each rule's explicit symmetric bound above (**convention pending Author sign-off; no numeric score or hidden weights**) | Uses each component's `30d` baseline | Render only granted/populated signals (`INV-4`); require ≥ 2 signals for summary phrasing | `E05`, `E07` | `plews_hrv_2013`, `quer_rhr_2020`, `smarr_temp_2020`, `miller_rr_2020` |

**Example non-diagnostic copy (`INV-3`):**
- `recovery.hrv_lnrmssd_baseline`: *"7-day average HRV: lnRMSSD {avg7dLn} (≈{expAvg7dMs} ms), compared with your 30-day typical range ({swcLowLn}–{swcHighLn}, ≈{expSwcLowMs}–{expSwcHighMs} ms, ±0.5 SD; latest {latestMs} ms). Tracking your own trend is more informative than comparing against population averages. Educational wellness context only."*
- `recovery.signal_summary_unweighted`: *"{inRange} of {total} tracked signals are within your usual 30-day range. Variations can reflect training load, sleep, travel, stress, or cycle phase — not a diagnosis."*

---

## 4. Excluded Candidates (`INV-3` / `E02-REQ-02b`)

- **Proprietary 0–100 "Readiness Score" / "Recovery Score" / "Body Battery":** Excluded. Black-box vendor weighting formulas are closed-source, lack open peer-reviewed consensus validation, and obscure which signal changed.
- **Pre-symptomatic illness / COVID-19 / fever prediction alerts:** Excluded. Observational feasibility studies (`mishra_wearable_2020`, `smarr_temp_2020`, `miller_rr_2020`) demonstrate high false-positive confounding; consumer wellness apps must not predict or diagnose infection.
- **Universal "good/bad" HRV ms cutoff (e.g., "HRV < 30 ms is unhealthy"):** Excluded. `shaffer_hrv_2017` demonstrates wide inter-individual variance and non-interchangeability across recording durations/sensors.
- **"Sympathetic vs. parasympathetic balance" ratios from wearable rMSSD alone:** Excluded; rMSSD reflects vagally mediated variability only and cannot directly quantify sympathetic tone.

---

## 5. Citations

| `CitationId` | Title | Institution / Journal | Pub Date / Year | Verified URL | Access Date |
| --- | --- | --- | --- | --- | --- |
| `shaffer_hrv_2017` | An Overview of Heart Rate Variability Metrics and Norms (Shaffer & Ginsberg) | *Frontiers in Public Health* | 2017 | https://doi.org/10.3389/fpubh.2017.00258 | 2026-12-25 |
| `plews_hrv_2013` | Training adaptation and heart rate variability in elite endurance athletes: opening the door to effective monitoring (Plews et al.) | *Sports Medicine* | 2013 | https://doi.org/10.1007/s40279-013-0071-8 | 2026-12-25 |
| `plews_hrv_2014` | Monitoring training with heart-rate variability: how much compliance is needed for valid assessment? (Plews et al.) | *Int J Sports Physiol Perform* | 2014 | https://doi.org/10.1123/ijspp.2013-0455 | 2026-12-25 |
| `quer_rhr_2020` | Inter- and intraindividual variability in daily resting heart rate (Quer et al.) | *PLOS ONE* (Scripps Research) | Feb 2020 | https://doi.org/10.1371/journal.pone.0227709 | 2026-12-25 |
| `smarr_temp_2020` | Feasibility of continuous fever monitoring using wearable devices (Smarr et al.) | *Scientific Reports* | Dec 2020 | https://doi.org/10.1038/s41598-020-78355-6 | 2026-12-25 |
| `mishra_wearable_2020` | Pre-symptomatic detection of COVID-19 from smartwatch data (Mishra et al.) | *Nature Biomedical Engineering* | Nov 2020 | https://doi.org/10.1038/s41551-020-00640-6 | 2026-12-25 |
| `miller_rr_2020` | Analyzing changes in respiratory rate to predict the risk of COVID-19 infection (Miller et al.) | *PLOS ONE* | Dec 2020 | https://doi.org/10.1371/journal.pone.0243693 | 2026-12-25 |
