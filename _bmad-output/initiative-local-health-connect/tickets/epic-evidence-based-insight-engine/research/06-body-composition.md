# 06 — Body Measurements & Composition Research Report

- **Metric Family:** Weight Trend Smoothing, BMI Categories & Limitations, Body Fat % Norms, Lean/Bone/Water Mass Context, BMR Equations vs. `BasalMetabolicRateRecord`
- **Access Date:** `2026-12-25`
- **Status:** Draft for Author sign-off (`OQ-2`, `E02-REQ-01`, `E02-REQ-02`, `E02-REQ-07`)
- **Health Connect Inputs Mapped (not cited as evidence):** `WeightRecord`, `HeightRecord`, `BodyFatRecord`, `LeanBodyMassRecord`, `BoneMassRecord`, `BodyWaterMassRecord`, `BasalMetabolicRateRecord` (`BASAL_CALORIES_TOTAL`)
- **Target Downstream Epics:** `E09` (Explore Body, Clinical & Optional FHIR), `E10` (You — optional demographics)
- **Non-Diagnostic Framing (`INV-3`):** Body mass index (BMI), body fat percentage estimates, and metabolic-rate equations are educational screening/reference tools only — never diagnoses of health status or disease, and never weight-loss prescriptions.

---

## 1. Evidence Synthesis

### 1.1 Weight Trend Smoothing *(Descriptive Statistical Convention)*
- Day-to-day scale weight fluctuates due to hydration, glycogen storage, sodium intake, and gastrointestinal contents; evaluating single daily deltas overstates noise.
- Use a transparent **7-day simple rolling average** alongside a **30-day / 90-day personal trend** (delta between rolling means) — this is a **descriptive statistical convention** (`AD-2`), **not** a clinical threshold or formula prescribed by `cdc_bmi_categories`.

### 1.2 Adult BMI Classification & Essential Caveats
- **WHO (`who_bmi_factsheet`) & CDC (`cdc_bmi_categories`):** Adult BMI (ages 20+) is calculated as:
  $$\text{BMI} = \frac{\text{weight (kg)}}{\text{height (m)}^2}$$
  *(Evaluate unrounded `Double`; display rounded to 1 decimal place.)*
  - **Underweight:** `< 18.5 kg/m²`
  - **Healthy weight:** `[18.5, 25.0) kg/m²`
  - **Overweight:** `[25.0, 30.0) kg/m²`
  - **Obesity:** `≥ 30.0 kg/m²` (Class I: `[30.0, 35.0)`; Class II: `[35.0, 40.0)`; Class III: `≥ 40.0`)
- **Mandatory limitations (`cdc_bmi_categories`, `who_bmi_factsheet`, `who_whr_2011`):**
  1. BMI measures **excess weight relative to height, not body fatness** — it cannot separate fat mass from lean muscle or bone mass.
  2. Does **not** capture **fat distribution** (visceral/abdominal fat carries distinct cardiometabolic risk; WHO 2011 `who_whr_2011` notes waist circumference and WHR as complementary indicators — Health Connect has no waist/hip record type).
  3. Relationship between BMI and body fat varies across **age, sex, and ethnic background** (e.g., some Asian populations exhibit higher metabolic risk at lower BMI thresholds).
  4. **Never intended to diagnose disease**; interpret alongside other indicators.

### 1.3 Body Fat Percentage Reference Ranges & Consumer BIA Caveats
- **Gallagher et al. (2000), *AJCN* (`gallagher_bf_2000`):** Mapped 4-compartment/DXA body fat % to WHO/NIH BMI equivalents across age and sex (primary cohort White & African American adults; paper notes distinct relationships in Asian populations):
  | Age Group | Men (Healthy-equivalent %) | Women (Healthy-equivalent %) |
  | --- | --- | --- |
  | 20–39 y | `8.0%–19.9%` (`<8` low, `20.0–24.9` high, `≥25` very high) | `21.0%–32.9%` (`<21` low, `33.0–38.9` high, `≥39` very high) |
  | 40–59 y | `11.0%–21.9%` (`<11` low, `22.0–27.9` high, `≥28` very high) | `23.0%–33.9%` (`<23` low, `34.0–39.9` high, `≥40` very high) |
  | 60–79 y | `13.0%–24.9%` (`<13` low, `25.0–29.9` high, `≥30` very high) | `24.0%–35.9%` (`<24` low, `36.0–41.9` high, `≥42` very high) |
- **Demographic gap:** Requires **age and biological sex** (`required_for_band`), neither stored in Health Connect. Also note ethnic-population variability documented in `gallagher_bf_2000`.
- **Consumer BIA scale limitation:** Home foot-to-foot bioelectrical impedance scales rely on closed manufacturer equations sensitive to hydration, caffeine, alcohol, recent exercise, and meal timing. They exhibit wide individual limits of agreement vs. DXA and are best viewed as **multi-week trend indicators under consistent measurement conditions** (e.g., morning fasted) rather than absolute values.

### 1.4 Lean Body Mass, Bone Mass & Body Water Mass *(Descriptive Personal Trends)*
- Health Connect exposes `LeanBodyMassRecord`, `BoneMassRecord`, and `BodyWaterMassRecord`.
- Consumer BIA scales lack standardized, universally validated open population cutoffs for standalone bone mass (kg) or water mass (kg) comparable to DXA T-scores; therefore present these strictly as **descriptive values with personal 30d/90d rolling trends** (no external cutoff backing; `gallagher_bf_2000` is cited solely as body-composition caveat context and does **not** validate BIA bone or water mass). Never compare bone mass against clinical osteoporosis cutoffs.

### 1.5 Basal Metabolic Rate (BMR): Mifflin–St Jeor Equation vs. `BasalMetabolicRateRecord`
- **Mifflin et al. (1990), *AJCN* (`mifflin_ree_1990`):** Derived from 498 healthy adults (ages 19–78) via indirect calorimetry:
  - **Male:** $\text{REE (kcal/day)} = (10 \times \text{weight}_{\text{kg}}) + (6.25 \times \text{height}_{\text{cm}}) - (5 \times \text{age}_{\text{y}}) + 5$
  - **Female:** $\text{REE (kcal/day)} = (10 \times \text{weight}_{\text{kg}}) + (6.25 \times \text{height}_{\text{cm}}) - (5 \times \text{age}_{\text{y}}) - 161$
- **Frankenfield et al. (2005), *JADA* (`frankenfield_rmr_2005`):** Systematic review confirming **Mifflin–St Jeor** as the most reliable standard predictive equation for healthy non-obese and obese adults (narrowest error range, highest rate within ±10% of measured indirect calorimetry vs. Harris–Benedict/Owen/WHO).
- **Comparison rule:** When `BasalMetabolicRateRecord` is present in HC, display the recorded value directly (converted from Power/watts to kcal/day: `1 kcal/day = 0.0484259 W`, or via `BASAL_CALORIES_TOTAL` aggregate). If missing *and* user supplies `age` + `sex` alongside HC `weight` + `height`, optionally compute Mifflin–St Jeor labeled **"predictive estimate (±10% typical accuracy)"** — never silently mix predicted and device-reported values.

---

## 2. Health Connect Input Mapping & Gaps

| Metric | Primary HC Record / Aggregate | Fields | Known Gaps / Caveats |
| --- | --- | --- | --- |
| Weight trend | `WeightRecord` (`WEIGHT_AVG/MIN/MAX`) | `weight: Mass` | Sparse manual/scale entries possible; average multiple same-day entries |
| BMI | `WeightRecord` + `HeightRecord` | `weight`, `height` | Adult (`20+`) cutoffs only; no waist/hip circumference or ethnicity in HC |
| Body fat % | `BodyFatRecord` | `percentage: Percentage` | Needs `age` & `sex` (`required_for_band`) for Gallagher 2000; consumer BIA hydration noise |
| Lean / bone / water mass | `LeanBodyMassRecord`, `BoneMassRecord`, `BodyWaterMassRecord` | `mass: Mass` | No open clinical cutoff for consumer BIA bone/water mass; personal trend only |
| BMR / REE | `BasalMetabolicRateRecord` (`BASAL_CALORIES_TOTAL`) | `basalMetabolicRate: Power` | Needs `age` & `sex` (`required_for_band`) to compute Mifflin–St Jeor comparison/fallback |

---

## 3. Proposed Rules Summary

| `InsightRuleId` | Formula / Logic | `BaselineWindow` | Insufficient Data Rule | Target Epics | `CitationId`s |
| --- | --- | --- | --- | --- | --- |
| `body.weight_rolling_trend` | **Descriptive statistical trend** (no cutoff source): 7d rolling avg weight vs 30d/90d rolling means (`kg`/`lb` delta); `cdc_bmi_categories` cited as screening-context caveat only (does not prescribe window lengths) | `30d` (min `4` entries) & `90d` (min `8` entries) | Return latest weight w/o trend if `<min` entries | `E09` | `cdc_bmi_categories` *(context caveat only)* |
| `body.bmi_reference` | `weight_kg / (height_m^2)` (unrounded eval, 1-dec display); WHO/CDC half-open bands: `<18.5`, `[18.5, 25.0)`, `[25.0, 30.0)`, `[30.0, 35.0)`, `[35.0, 40.0)`, `≥40.0` + mandatory caveats | `BaselineWindow(7, 1)` weight smoothing + latest height | Return `insufficient_data` if `HeightRecord` or `WeightRecord` missing, or if user flags age `<20` | `E09` | `who_bmi_factsheet`, `cdc_bmi_categories`, `who_whr_2011` |
| `body.body_fat_reference` | `BodyFatRecord` rolling 30d avg (unrounded eval, 1-dec display) vs optional Gallagher 2000 half-open age/sex bands (ages `20–79` only; e.g. 20–39y M: `<8.0`, `[8.0, 20.0)`, `[20.0, 25.0)`, `≥25.0`) + BIA & ethnicity caveats | `30d` (min `4` entries) | Personal trend only if `age`/`sex` missing or age `<20`/`≥80` (`INV-4`) | `E09` | `gallagher_bf_2000` |
| `body.composition_personal_trends` | **Descriptive personal trend** (no cutoff source): 30d/90d rolling deltas for `LeanBodyMassRecord`, `BoneMassRecord`, `BodyWaterMassRecord`; `gallagher_bf_2000` cited as body-composition caveat only (does **not** validate BIA bone/water mass) | `90d` (min `6` entries); `30d` (min `4`) | Degrade per record type (`INV-4`) | `E09` | `gallagher_bf_2000` *(context caveat only)* |
| `body.bmr_mifflin_st_jeor` | Report `BasalMetabolicRateRecord` (`BASAL_CALORIES_TOTAL`) if present; optional Mifflin–St Jeor REE comparison/estimate if `age`+`sex`+`weight`+`height` exist | `BaselineWindow(7, 1)` optional 7d weight smoothing | Return `insufficient_data` for formula when `age` or `sex` or `height` or `weight` missing | `E09`, `E10` | `mifflin_ree_1990`, `frankenfield_rmr_2005` |

**Example non-diagnostic copy (`INV-3`):**
- `body.bmi_reference`: *"BMI: {bmi} kg/m² (WHO/CDC adult reference band: {band}). BMI is a screening ratio of weight to height and cannot distinguish muscle from fat, show fat distribution, or reflect ethnic/age differences. Not a diagnosis."*
- `body.bmr_mifflin_st_jeor`: *"Estimated resting metabolic rate (Mifflin–St Jeor): {kcal} kcal/day (typically within ±10% of measured indirect calorimetry in healthy adults). Educational estimate only."*

---

## 4. Excluded Candidates (`INV-3` / `E02-REQ-02b`)

- **DXA-equivalent osteoporosis / bone-density classification from `BoneMassRecord`:** Excluded — consumer BIA bone mass cannot diagnose osteopenia or osteoporosis.
- **Automated calorie-deficit / weight-loss meal prescriptions:** Excluded as individualized nutritional/medical advice.
- **Proprietary "Metabolic Age" or "Body Composition Score" (0–100):** Excluded as unvalidated vendor formulas.
- **Waist-to-Hip Ratio computation without input:** Health Connect has no waist/hip circumference record; noted as a data gap (`who_whr_2011`).

---

## 5. Citations

| `CitationId` | Title | Institution / Journal | Pub Date / Year | Verified URL | Access Date |
| --- | --- | --- | --- | --- | --- |
| `who_bmi_factsheet` | Obesity and Overweight Fact Sheet (Adult BMI Classification) | World Health Organization (WHO) | Rolling web fact sheet (major update: Mar 2024; revisions tracked through 2026) | https://www.who.int/news-room/fact-sheets/detail/obesity-and-overweight | 2026-12-25 |
| `cdc_bmi_categories` | Body Mass Index (BMI) — Adult Categories & Limitations | Centers for Disease Control and Prevention (CDC) | Rolling web guidance (last-reviewed: Jun–Jul 2024) | https://www.cdc.gov/bmi/ | 2026-12-25 |
| `who_whr_2011` | Waist circumference and waist-hip ratio: report of a WHO expert consultation (ISBN 978-92-4-150149-1) | World Health Organization (WHO) | 2011 | https://www.who.int/publications/i/item/9789241501491 | 2026-12-25 |
| `gallagher_bf_2000` | Healthy percentage body fat ranges: an approach for developing guidelines based on BMI (Gallagher et al.) | *American Journal of Clinical Nutrition* | Sep 2000 | https://doi.org/10.1093/ajcn/72.3.694 | 2026-12-25 |
| `mifflin_ree_1990` | A new predictive equation for resting energy expenditure in healthy individuals (Mifflin et al.) | *American Journal of Clinical Nutrition* | 1990 | https://doi.org/10.1093/ajcn/51.2.241 | 2026-12-25 |
| `frankenfield_rmr_2005` | Comparison of predictive equations for resting metabolic rate in healthy nonobese and obese adults (Frankenfield et al.) | *Journal of the American Dietetic Association* | 2005 | https://doi.org/10.1016/j.jada.2005.02.005 | 2026-12-25 |
