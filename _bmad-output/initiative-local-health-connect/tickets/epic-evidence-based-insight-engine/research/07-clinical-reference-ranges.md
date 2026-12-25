# 07 — Clinical Vital Signs & Reference Ranges Research Report

- **Metric Family:** Blood Pressure, Oxygen Saturation (`SpO2`), Blood Glucose & CGM Time-in-Range, Body Temperature, Respiratory Rate & Resting HR Reference Flags
- **Access Date:** `2026-12-25`
- **Status:** Draft for Author sign-off (`OQ-2`, `E02-REQ-01`, `E02-REQ-02`, `E02-REQ-02b`, `E02-REQ-07`)
- **Health Connect Inputs Mapped (not cited as evidence):** `BloodPressureRecord`, `OxygenSaturationRecord`, `BloodGlucoseRecord`, `BodyTemperatureRecord`, `RespiratoryRateRecord`, `RestingHeartRateRecord`
- **Target Downstream Epics:** `E09` (Explore Body, Clinical & Optional FHIR), `E07` (cross-reference for resting HR / respiratory rate)
- **Non-Diagnostic Framing (`INV-3` — CRITICAL):** This family carries the highest medical-misinterpretation risk. **Every output in this family is strictly an educational reference band comparison**, NEVER a clinical diagnosis, triage device, or substitute for a qualified healthcare professional. Consumer wearables and home meters have measurement errors, and single readings cannot diagnose chronic conditions.

---

## 1. Evidence Synthesis

### 1.1 Blood Pressure (`BloodPressureRecord`)
- **2025 AHA/ACC High Blood Pressure Guideline — Jones et al. (2025), *JACC* / *Circulation* (`aha_acc_bp_2025`, `aha_acc_bp_2025_circ`)** — updating Whelton et al. (2017/2018) (`aha_acc_bp_2017`) and summarized in `aha_bp_readings`:
  - Retains the established adult blood pressure categories (when systolic and diastolic fall in different categories, use the **higher** category):
    | Reference Category Label | Systolic (mm Hg) | Operator | Diastolic (mm Hg) |
    | --- | --- | --- | --- |
    | Normal | `< 120` | AND | `< 80` |
    | Elevated | `120–129` | AND | `< 80` |
    | Stage 1 Hypertension (reference range) | `130–139` | OR | `80–89` |
    | Stage 2 Hypertension (reference range) | `≥ 140` | OR | `≥ 90` |
    | Severe Hypertension / Crisis Threshold | `> 180` | AND/OR | `> 120` |
- **2025 update note:** Risk calculation for clinical treatment decisions moved from Pooled Cohort Equations (PCE) to **PREVENT** (`aha_acc_bp_2025`) — **explicitly out of scope** for `health ++` because it requires clinical lab inputs and constitutes treatment decision support.
- **Educational framing rule:** Display reading + 7d/30d average + AHA/ACC reference band label prefixed with *"reference range"* (never *"You have hypertension"*). For readings `> 180/120 mm Hg`, display calm, standard AHA educational guidance (`aha_bp_readings`): retest after 5 minutes if feeling well and contact a clinician promptly; seek emergency medical care immediately if experiencing chest pain, shortness of breath, numbness, weakness, vision changes, or difficulty speaking.
- **Context fields:** Surface `bodyPosition` and `measurementLocation` from `BloodPressureRecord` because posture and cuff placement alter readings.

### 1.2 Oxygen Saturation (`OxygenSaturationRecord` / `SpO2`)
- **WHO Pulse Oximetry Training Manual (2011) (`who_spo2_2011`) & MedlinePlus (`medlineplus_vitals`):**
  - **Typical healthy adult at sea level:** **`95%–100%`** (WHO manual notes 95%–99% normal; maintain ≥ 95%).
  - **Lower than typical / warning threshold:** **`90%–94%`** (`≤ 94%` flagged in clinical training manuals as warranting verification/attention).
  - **Severely low reference threshold:** **`< 90%`** (associated with hypoxemia in clinical settings; urgent medical attention warranted if verified or symptomatic).
- **Consumer sensor caveats:** Wrist optical `SpO2` sensors are sensitive to cold extremities, motion, dark skin pigmentation, nail polish, altitude, and poor sensor fit; single low nocturnal dips can be artifacts. Always advise rechecking with a properly fitted device or consulting a clinician — never diagnose hypoxemia or sleep apnea.

### 1.3 Blood Glucose (`BloodGlucoseRecord`)
- **ADA Standards of Care in Diabetes — 2026 (`ada_soc_2026_dx`, `ada_soc_2026_goals`):**
- **Standard glycemic *reference* thresholds for fasting / pre-meal & post-meal *plasma* glucose:**
  - Fasting plasma glucose (no caloric intake ≥ 8 h): `< 100 mg/dL` (5.6 mmol/L) non-diabetic reference; **`100–125 mg/dL` (5.6–6.9 mmol/L)** impaired fasting / prediabetes diagnostic criterion; **`≥ 126 mg/dL` (7.0 mmol/L)** diabetes diagnostic criterion *(clinical diagnosis requires formal lab confirmation, never a single consumer reading; **specimen caveat:** annotate explicitly when `BloodGlucoseRecord.specimenSource` is capillary, whole blood, interstitial fluid, or unknown rather than `PLASMA`/`SERUM`)*.
  - For many nonpregnant adults *already managing diabetes* (`ada_soc_2026_goals`, enabled only when `diabetesContext == true`): preprandial target **`80–130 mg/dL` (4.4–7.2 mmol/L)**; peak postprandial (1–2 h after start of meal — **note:** HC has no elapsed-time-since-meal-start field, so `AFTER_MEAL` timing cannot be verified!) **`< 180 mg/dL` (< 10.0 mmol/L)**. When `diabetesContext == false`, display `BEFORE_MEAL` / `AFTER_MEAL` readings as raw value + context label only (no diabetes target band).
  - Hypoglycemia reference thresholds: Level 1 **`< 70 mg/dL` (3.9 mmol/L)**; Level 2 **`< 54 mg/dL` (3.0 mmol/L)**.
- **International Consensus on CGM Time-in-Range (TIR) — Battelino et al. (2019), *Diabetes Care* (`battelino_cgm_2019`):**
  - Only applicable when continuous interstitial-fluid data exist (`specimenSource == INTERSTITIAL_FLUID`) — **not** for sparse fingerstick readings!
  - Standard adult (Type 1 / Type 2, nonpregnant, non-frail) educational targets (**subset note:** `<54 mg/dL` is a **subset** of `<70 mg/dL`, and `>250 mg/dL` is a **subset** of `>180 mg/dL`; **disjoint** primary buckets summing to 100% are `<70`, `[70, 180]`, and `>180`):
    - **Time in Range (`[70, 180] mg/dL`):** `> 70%`
    - **Time Above Range (`> 180 mg/dL`):** `< 25%` (subset **`> 250 mg/dL`**: `< 5%`)
    - **Time Below Range (`< 70 mg/dL`):** `< 4%` (subset **`< 54 mg/dL`**: `< 1%`)
    - **Glycemic variability (`%CV`):** `< 36%`
  - **Population caveat:** Older/frail adults (`TIR > 50%`, `TBR < 70: < 1%`) and pregnancy (`63–140 mg/dL`) use **different** targets. Health Connect lacks pregnancy/diabetes-status fields (`INV-4`). Display TIR strictly as neutral descriptive `%` in standard bands (`70–180`, `<70`, `>180`, `<54`, `>250`) with a clear disclaimer to follow clinician-individualized targets.

### 1.4 Body Temperature (`BodyTemperatureRecord`)
- **Geneva et al. (2019), *Open Forum Infectious Diseases* (`geneva_temp_2019`)** — systematic review of normal adult temperature by anatomical site:
  - **Rectal:** `36.32°C–37.76°C` (`97.38°F–99.97°F`)
  - **Tympanic (ear):** `35.76°C–37.52°C` (`96.37°F–99.54°F`)
  - **Oral (mouth):** `35.73°C–37.41°C` (`96.31°F–99.34°F`)
  - **Axillary (armpit):** `35.01°C–36.93°C` (`95.02°F–98.47°F`)
- **Protsiv et al. (2020), *eLife* (`protsiv_temp_2020`):** Modern population averages sit below the classic `37.0°C (98.6°F)` benchmark, and older adults (60+) average ~0.23°C lower (`geneva_temp_2019`).
- **Common fever reference (`medlineplus_vitals`):** Oral/core readings **`≥ 38.0°C (100.4°F)`** are commonly referenced as fever in general adult health education. Always stratify display by `BodyTemperatureRecord.measurementLocation` and avoid labeling mild fluctuations as disease.

### 1.5 Respiratory Rate (`RespiratoryRateRecord`) & Resting Heart Rate (`RestingHeartRateRecord`)
- **StatPearls Vital Sign Assessment — Sapra et al. (`statpearls_vitals`) & MedlinePlus (`medlineplus_vitals`):**
  - **Adult resting respiratory rate:** **`12–20 breaths/min`** (`< 12` lower than typical resting reference / bradypnea; `> 20` higher than typical resting reference / tachypnea).
  - **Adult resting heart rate (`aha_thr_rhr`, `statpearls_vitals`):** **`60–100 bpm`** (`< 60` common in endurance athletes, otherwise discuss if persistent/symptomatic; `> 100` higher than typical resting reference).

---

## 2. Health Connect Input Mapping & Gaps

| Metric | Primary HC Record / Aggregate | Fields | Known Gaps / Caveats |
| --- | --- | --- | --- |
| Blood pressure | `BloodPressureRecord` (`SYSTOLIC_AVG/MIN/MAX`, `DIASTOLIC_AVG/MIN/MAX`) | `systolic`, `diastolic`, `bodyPosition`, `measurementLocation` | Posture & cuff size affect readings; single readings != diagnosis |
| Oxygen saturation | `OxygenSaturationRecord` | `percentage` | Wrist optical sensors prone to artifacts; altitude not in HC |
| Blood glucose | `BloodGlucoseRecord` | `level`, `specimenSource`, `mealType`, `relationToMeal` | Do NOT compute CGM TIR from sparse capillary fingersticks; no pregnancy/diabetes-status field |
| Body temperature | `BodyTemperatureRecord` | `temperature`, `measurementLocation` | Integer constants for `measurementLocation` are **not** listed verbatim in `health-connect-data-catalog.md` — verify SDK constants in Story `2.2` and handle unmapped sites neutrally (personal same-site trend only); distinct from `SkinTemperatureRecord` deltas |
| Respiratory rate | `RespiratoryRateRecord` | `rate` (breaths/min) | Confirm resting/sleep context; exertional readings exceed 12–20 |
| Resting HR | `RestingHeartRateRecord` | `beatsPerMinute` | Athletic conditioning shifts baseline `<60` bpm |

---

## 3. Proposed Rules Summary

| `InsightRuleId` | Formula / Logic | `BaselineWindow` | Insufficient Data Rule | Target Epics | `CitationId`s |
| --- | --- | --- | --- | --- | --- |
| `clinical.bp_reference_category` | Latest + 7d/30d avg `systolic`/`diastolic` mapped to AHA/ACC 2025 adult reference band (higher category wins); surface posture/location & `>180/120` urgent educational note | `30d` (min `3` readings); `7d` (min `2`) | Show single reading w/o average if `<min` readings | `E09` | `aha_acc_bp_2025`, `aha_acc_bp_2025_circ`, `aha_acc_bp_2017`, `aha_bp_readings` |
| `clinical.spo2_reference_band` | Latest + 7d/30d avg `SpO2` (unrounded eval, rounded int `%` display); half-open sea-level adult bands: `[95.0, 100.0]` typical, `[90.0, 95.0)` lower-than-typical, `<90.0` severely low educational notice | `30d` (min `7` days) | Show raw reading w/ artifact caveat if `<min` days | `E09` | `who_spo2_2011`, `medlineplus_vitals` |
| `clinical.glucose_reference_band` | Context-aware by `relationToMeal`: `FASTING` vs ADA *plasma* `<100` / `100–125` / `≥126` ref ranges (annotate non-plasma `specimenSource`); `diabetesContext == true` enables `80–130` pre / `<180` post (flag missing elapsed meal-start time); non-diabetes `BEFORE_MEAL`/`AFTER_MEAL` shows raw value + context label only; `<70` / `<54` low notice | `30d` (min `5` readings per context) | Do not compare `UNKNOWN`/`GENERAL` against fasting thresholds | `E09` | `ada_soc_2026_dx`, `ada_soc_2026_goals` |
| `clinical.glucose_cgm_tir` | For `specimenSource == INTERSTITIAL_FLUID` only: disjoint `%` buckets `<70`, `[70, 180]`, `>180` mg/dL (sum=100%), plus **nested subsets** `<54` (subset of `<70`) & `>250` (subset of `>180`), and `%CV` (`SD/mean × 100`) | `BaselineWindow(14, 1)` + explicit separate gate `cgmSampleDensity >= 0.70` | Return `insufficient_data` for sparse/non-CGM records or `cgmSampleDensity < 0.70` | `E09` | `battelino_cgm_2019`, `ada_soc_2026_goals` |
| `clinical.body_temp_reference_band` | Compare `BodyTemperatureRecord` against site-specific `geneva_temp_2019` range + `≥38.0°C (100.4°F)` common fever reference (verify SDK `measurementLocation` int constants in Story `2.2`; handle unmapped sites neutrally as personal same-site trend only) | `30d` (min `3` same-site readings) | Never mix different `measurementLocation` values in one baseline | `E09` | `geneva_temp_2019`, `protsiv_temp_2020`, `medlineplus_vitals` |
| `clinical.resp_rate_reference_band` | Adult resting `rate` vs `12–20 breaths/min` reference band (companion to `recovery.resp_rate_baseline_delta`) | `30d` (min `7` days) | Show raw reading w/o baseline if `<min` days | `E07`, `E09` | `statpearls_vitals`, `medlineplus_vitals` |
| `clinical.rhr_reference_flag` | Adult resting HR vs `60–100 bpm` typical band with endurance-athlete `<60 bpm` caveat (companion to `cardio.rhr_reference_band`) | `30d` (min `7` days) | Show raw reading w/o baseline if `<min` days | `E07`, `E09` | `aha_thr_rhr`, `statpearls_vitals` |

**Example non-diagnostic copy (`INV-3`):**
- `clinical.bp_reference_category`: *"Latest reading: {sys}/{dia} mm Hg ({position}). Within the AHA/ACC 2025 reference range labeled '{categoryLabel}'. Educational reference only — not a medical diagnosis; consult a healthcare professional about repeated elevated or unusual readings."*
- `clinical.spo2_reference_band`: *"SpO2: {pct}%. Typical sea-level adult readings are 95%–100% (WHO/MedlinePlus). Wrist sensors can read low from motion or cold skin — recheck if unexpected and seek medical advice for persistent low readings or symptoms."*

---

## 4. Excluded Candidates (`INV-3` / `E02-REQ-02b`)

- **AHA PREVENT 10-year/30-year CVD Risk Calculator:** Excluded. Requires clinical labs (lipids, eGFR, diabetes/smoking status, medications) and constitutes clinical risk prediction/treatment guidance.
- **Estimated A1C (GMI) / diabetes diagnosis labeling from consumer glucose logs:** Excluded as diagnostic claims.
- **Clinical triage / automated emergency calling / medication-dosing recommendations:** Excluded — strictly outside `health ++` scope and `INV-3`.
- **Single-point nocturnal SpO2 "sleep apnea risk score":** Excluded as an unvalidated diagnostic screening claim.

---

## 5. Citations

| `CitationId` | Title | Institution / Journal | Pub Date / Year | Verified URL | Access Date |
| --- | --- | --- | --- | --- | --- |
| `aha_acc_bp_2025` | 2025 AHA/ACC Guideline for High Blood Pressure in Adults (Jones et al., *JACC*) | AHA / ACC (*J Am Coll Cardiol*) | 2025 | https://doi.org/10.1016/j.jacc.2025.05.007 | 2026-12-25 |
| `aha_acc_bp_2025_circ` | 2025 AHA/ACC Guideline for High Blood Pressure in Adults (Jones et al., *Circulation*) | AHA / ACC (*Circulation*) | 2025 | https://doi.org/10.1161/CIR.0000000000001356 | 2026-12-25 |
| `aha_acc_bp_2017` | 2017 ACC/AHA Guideline for High Blood Pressure in Adults (Whelton et al.) | ACC / AHA (*Hypertension*) | 2017/2018 | https://doi.org/10.1161/HYP.0000000000000065 | 2026-12-25 |
| `aha_bp_readings` | Understanding Blood Pressure Readings | American Heart Association (AHA) | Rolling web guidance (last-reviewed: Aug 14, 2025) | https://www.heart.org/en/health-topics/high-blood-pressure/understanding-blood-pressure-readings | 2026-12-25 |
| `ada_soc_2026_dx` | 2. Diagnosis and Classification of Diabetes: Standards of Care in Diabetes—2026 | American Diabetes Association (*Diabetes Care*) | Jan 2026 | https://doi.org/10.2337/dc26-S002 | 2026-12-25 |
| `ada_soc_2026_goals` | 6. Glycemic Goals, Hypoglycemia, and Hyperglycemic Crises: Standards of Care—2026 | American Diabetes Association (*Diabetes Care*) | Jan 2026 | https://doi.org/10.2337/dc26-S006 | 2026-12-25 |
| `battelino_cgm_2019` | Clinical Targets for CGM Data Interpretation: International Consensus on Time in Range (Battelino et al.) | *Diabetes Care* | Aug 2019 | https://doi.org/10.2337/dci19-0028 | 2026-12-25 |
| `who_spo2_2011` | Pulse Oximetry Training Manual | World Health Organization (WHO) | 2011 | https://cdn.who.int/media/docs/default-source/patient-safety/pulse-oximetry/who-ps-pulse-oxymetry-training-manual-en.pdf?sfvrsn=322cb7ae_6 | 2026-12-25 |
| `geneva_temp_2019` | Normal Body Temperature: A Systematic Review (Geneva et al.) | *Open Forum Infectious Diseases* | 2019 | https://doi.org/10.1093/ofid/ofz032 | 2026-12-25 |
| `protsiv_temp_2020` | Decreasing human body temperature in the United States since the Industrial Revolution (Protsiv et al.) | *eLife* | 2020 | https://doi.org/10.7554/eLife.49555 | 2026-12-25 |
| `statpearls_vitals` | Vital Sign Assessment (Sapra et al.; updated Kareem et al.) | NCBI StatPearls | Living reference (last-updated: Jul 5, 2026) | https://www.ncbi.nlm.nih.gov/books/NBK553213/ | 2026-12-25 |
| `medlineplus_vitals` | Vital Signs (Medical Encyclopedia) | NIH / MedlinePlus | Rolling medical encyclopedia (review date: Jan 1, 2025) | https://medlineplus.gov/ency/article/002341.htm | 2026-12-25 |
| `aha_thr_rhr` | Target Heart Rates Chart & Resting Heart Rate Guidance | American Heart Association (AHA) | Rolling web guidance (last-reviewed: Aug 12, 2024) | https://www.heart.org/en/healthy-living/fitness/fitness-basics/target-heart-rates | 2026-12-25 |
