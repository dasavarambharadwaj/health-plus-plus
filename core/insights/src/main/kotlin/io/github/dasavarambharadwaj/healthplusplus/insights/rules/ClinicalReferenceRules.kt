package io.github.dasavarambharadwaj.healthplusplus.insights.rules

import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineCalculators
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindow
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindows
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.CitationId
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitationCatalog
import kotlinx.serialization.Serializable
import java.time.LocalDate

/**
 * Rules #27–#33 (`clinical.*`) per `metric-rule-catalog.md` and `research/07-clinical-reference-ranges.md`.
 * Strictly non-diagnostic educational reference bands (`INV-3`).
 */
object ClinicalReferenceRules {

    val BP_REFERENCE_CATEGORY_ID = InsightRuleId("clinical.bp_reference_category")
    val SPO2_REFERENCE_BAND_ID = InsightRuleId("clinical.spo2_reference_band")
    val GLUCOSE_REFERENCE_BAND_ID = InsightRuleId("clinical.glucose_reference_band")
    val GLUCOSE_CGM_TIR_ID = InsightRuleId("clinical.glucose_cgm_tir")
    val BODY_TEMP_REFERENCE_BAND_ID = InsightRuleId("clinical.body_temp_reference_band")
    val RESP_RATE_REFERENCE_BAND_ID = InsightRuleId("clinical.resp_rate_reference_band")
    val RHR_REFERENCE_FLAG_ID = InsightRuleId("clinical.rhr_reference_flag")

    const val MIN_CGM_SAMPLE_DENSITY: Double = 0.70

    val BP_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.AHA_ACC_BP_2025,
        InstitutionalCitationCatalog.AHA_ACC_BP_2025_CIRC,
        InstitutionalCitationCatalog.AHA_ACC_BP_2017,
        InstitutionalCitationCatalog.AHA_BP_READINGS,
    )

    val SPO2_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.WHO_SPO2_2011,
        InstitutionalCitationCatalog.MEDLINEPLUS_VITALS,
    )

    val GLUCOSE_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.ADA_SOC_2026_DX,
        InstitutionalCitationCatalog.ADA_SOC_2026_GOALS,
    )

    val CGM_TIR_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.BATTELINO_CGM_2019,
        InstitutionalCitationCatalog.ADA_SOC_2026_GOALS,
    )

    val BODY_TEMP_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.GENEVA_TEMP_2019,
        InstitutionalCitationCatalog.PROTSIV_TEMP_2020,
        InstitutionalCitationCatalog.MEDLINEPLUS_VITALS,
    )

    val RESP_RATE_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.STATPEARLS_VITALS,
        InstitutionalCitationCatalog.MEDLINEPLUS_VITALS,
    )

    val RHR_FLAG_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.AHA_THR_RHR,
        InstitutionalCitationCatalog.STATPEARLS_VITALS,
    )

    // --- Rule #27: clinical.bp_reference_category ---

    @Serializable
    enum class BpCategory(val label: String) {
        NORMAL("Normal"),
        ELEVATED("Elevated"),
        STAGE_1("Stage 1 Hypertension (reference range)"),
        STAGE_2("Stage 2 Hypertension (reference range)"),
        SEVERE_CRISIS("Severe Hypertension / Crisis Threshold"),
    }

    data class BpReading(
        val date: LocalDate,
        val systolicMmHg: Double,
        val diastolicMmHg: Double,
        val bodyPosition: String? = null,
        val measurementLocation: String? = null,
    )

    data class BpReferenceInput(
        val readings: List<BpReading>,
        val referenceDate: LocalDate,
        val window: BaselineWindow = BaselineWindows.W30_MIN3,
    )

    @Serializable
    data class BpReferencePayload(
        val systolic: Double,
        val diastolic: Double,
        val avgSys: Double?,
        val avgDia: Double?,
        val categoryLabel: String,
        val category: BpCategory,
        val urgentNotice: String,
        val bodyPosition: String? = null,
        val measurementLocation: String? = null,
    )

    fun classifyBp(systolic: Double, diastolic: Double): BpCategory = when {
        systolic > 180.0 || diastolic > 120.0 -> BpCategory.SEVERE_CRISIS
        systolic >= 140.0 || diastolic >= 90.0 -> BpCategory.STAGE_2
        systolic >= 130.0 || diastolic >= 80.0 -> BpCategory.STAGE_1
        systolic >= 120.0 && diastolic < 80.0 -> BpCategory.ELEVATED
        else -> BpCategory.NORMAL
    }

    fun evaluateBpReference(input: BpReferenceInput): InsightEvaluation<BpReferencePayload> {
        val valid = input.readings.filter {
            !it.date.isAfter(input.referenceDate) &&
                it.systolicMmHg.isFinite() && it.systolicMmHg > 0.0 &&
                it.diastolicMmHg.isFinite() && it.diastolicMmHg > 0.0
        }
        val latest = valid.maxByOrNull { it.date }
            ?: return InsightEvaluation.InsufficientData(
                ruleId = BP_REFERENCE_CATEGORY_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No valid blood pressure readings available.",
                citationIds = BP_CITATIONS,
                baselineWindow = input.window,
            )

        val category = classifyBp(latest.systolicMmHg, latest.diastolicMmHg)
        val urgentNotice = if (category == BpCategory.SEVERE_CRISIS) {
            "Urgent: if feeling well, retest after 5 minutes and contact a clinician promptly; seek emergency care for symptoms."
        } else {
            ""
        }

        val sysStats = BaselineCalculators.computeRollingStats(
            valid.map { it.date to it.systolicMmHg },
            input.referenceDate,
            input.window,
        )
        val diaStats = BaselineCalculators.computeRollingStats(
            valid.map { it.date to it.diastolicMmHg },
            input.referenceDate,
            input.window,
        )

        if (sysStats == null || diaStats == null) {
            val partial = BpReferencePayload(
                systolic = latest.systolicMmHg,
                diastolic = latest.diastolicMmHg,
                avgSys = null,
                avgDia = null,
                categoryLabel = category.label,
                category = category,
                urgentNotice = urgentNotice,
                bodyPosition = latest.bodyPosition,
                measurementLocation = latest.measurementLocation,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = BP_REFERENCE_CATEGORY_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Latest BP: ${DisplayFormat.int(latest.systolicMmHg)}/${DisplayFormat.int(latest.diastolicMmHg)} mm Hg " +
                    "(avg N/A/N/A) — AHA/ACC 2025 ref band: '${category.label}'. $urgentNotice Educational only; not a diagnosis.",
                citationIds = BP_CITATIONS,
                baselineWindow = input.window,
                partialPayload = partial,
            )
        }

        val payload = BpReferencePayload(
            systolic = latest.systolicMmHg,
            diastolic = latest.diastolicMmHg,
            avgSys = sysStats.mean,
            avgDia = diaStats.mean,
            categoryLabel = category.label,
            category = category,
            urgentNotice = urgentNotice,
            bodyPosition = latest.bodyPosition,
            measurementLocation = latest.measurementLocation,
        )
        val urgentPart = if (urgentNotice.isNotEmpty()) "$urgentNotice " else ""
        val summary = "Latest BP: ${DisplayFormat.int(latest.systolicMmHg)}/${DisplayFormat.int(latest.diastolicMmHg)} mm Hg " +
            "(avg ${DisplayFormat.int(sysStats.mean)}/${DisplayFormat.int(diaStats.mean)}) — " +
            "AHA/ACC 2025 ref band: '${category.label}'. ${urgentPart}Educational only; not a diagnosis."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = BP_REFERENCE_CATEGORY_ID,
                summaryText = summary,
                citationIds = BP_CITATIONS,
                baselineWindow = input.window,
            ),
            payload = payload,
        )
    }

    // --- Rule #28: clinical.spo2_reference_band ---

    @Serializable
    enum class Spo2Band(val label: String) {
        TYPICAL("typical sea-level adult range"),
        LOWER_THAN_TYPICAL("lower than typical"),
        SEVERELY_LOW("severely low reference threshold"),
    }

    data class Spo2Input(
        val dailyPct: List<Pair<LocalDate, Double>>,
        val referenceDate: LocalDate,
    )

    @Serializable
    data class Spo2Payload(
        val latestPct: Double,
        val avgPct: Double?,
        val band: Spo2Band,
    )

    fun classifySpo2(pct: Double): Spo2Band = when {
        pct >= 95.0 && pct <= 100.0 -> Spo2Band.TYPICAL
        pct >= 90.0 -> Spo2Band.LOWER_THAN_TYPICAL
        else -> Spo2Band.SEVERELY_LOW
    }

    fun evaluateSpo2Reference(input: Spo2Input): InsightEvaluation<Spo2Payload> {
        val window = BaselineWindows.W30_MIN7
        val valid = input.dailyPct.filter {
            !it.first.isAfter(input.referenceDate) && it.second.isFinite() && it.second in 0.0..100.0
        }
        val latest = valid.maxByOrNull { it.first }
            ?: return InsightEvaluation.InsufficientData(
                ruleId = SPO2_REFERENCE_BAND_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No valid SpO2 readings available.",
                citationIds = SPO2_CITATIONS,
                baselineWindow = window,
            )

        val stats = BaselineCalculators.computeRollingStats(valid, input.referenceDate, window)
        val evalValue = stats?.mean ?: latest.second
        val band = classifySpo2(evalValue)

        if (stats == null) {
            val partial = Spo2Payload(
                latestPct = latest.second,
                avgPct = null,
                band = band,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = SPO2_REFERENCE_BAND_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "SpO2: ${DisplayFormat.int(latest.second)}% (avg N/A%) — ${band.label}. " +
                    "WHO/MedlinePlus sea-level adult ref (95–100% typical); wrist sensors have artifacts. Not a diagnosis.",
                citationIds = SPO2_CITATIONS,
                baselineWindow = window,
                partialPayload = partial,
            )
        }

        val payload = Spo2Payload(
            latestPct = latest.second,
            avgPct = stats.mean,
            band = band,
        )
        val summary = "SpO2: ${DisplayFormat.int(latest.second)}% (avg ${DisplayFormat.int(stats.mean)}%) — ${band.label}. " +
            "WHO/MedlinePlus sea-level adult ref (95–100% typical); wrist sensors have artifacts. Not a diagnosis."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = SPO2_REFERENCE_BAND_ID,
                summaryText = summary,
                citationIds = SPO2_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }

    // --- Rule #29: clinical.glucose_reference_band ---

    @Serializable
    enum class GlucoseRelationToMeal {
        GENERAL,
        FASTING,
        BEFORE_MEAL,
        AFTER_MEAL,
        UNKNOWN,
    }

    @Serializable
    enum class GlucoseSpecimenSource {
        INTERSTITIAL_FLUID,
        CAPILLARY_BLOOD,
        PLASMA,
        SERUM,
        TEARS,
        WHOLE_BLOOD,
        UNKNOWN,
    }

    data class GlucoseReading(
        val date: LocalDate,
        val valueMgDl: Double,
        val relationToMeal: GlucoseRelationToMeal = GlucoseRelationToMeal.UNKNOWN,
        val specimenSource: GlucoseSpecimenSource = GlucoseSpecimenSource.UNKNOWN,
    )

    data class GlucoseReferenceInput(
        val reading: GlucoseReading,
        val profile: UserProfileContext = UserProfileContext(),
    )

    @Serializable
    data class GlucoseReferencePayload(
        val valueMgDl: Double,
        val context: GlucoseRelationToMeal,
        val specimenNote: String,
        val band: String,
        val lowAlert: String,
    )

    fun evaluateGlucoseReference(input: GlucoseReferenceInput): InsightEvaluation<GlucoseReferencePayload> {
        val window = BaselineWindows.W30_MIN5
        val r = input.reading
        if (!r.valueMgDl.isFinite() || r.valueMgDl <= 0.0) {
            return InsightEvaluation.InsufficientData(
                ruleId = GLUCOSE_REFERENCE_BAND_ID,
                reason = InsufficientDataReason.INVALID_INPUT,
                detail = "Blood glucose reading must be finite and positive (mg/dL).",
                citationIds = GLUCOSE_CITATIONS,
                baselineWindow = window,
            )
        }

        val lowAlert = when {
            r.valueMgDl < 54.0 -> "Level 2 low glucose ref (<54 mg/dL)."
            r.valueMgDl < 70.0 -> "Level 1 low glucose ref (<70 mg/dL)."
            else -> ""
        }
        val specimenNote = when (r.specimenSource) {
            GlucoseSpecimenSource.PLASMA, GlucoseSpecimenSource.SERUM ->
                "Specimen: ${r.specimenSource.name.lowercase()}."
            else ->
                "Non-plasma specimen (${r.specimenSource.name}); ADA diagnostic cutoffs apply to lab plasma."
        }

        val (band, isUnmapped) = when (r.relationToMeal) {
            GlucoseRelationToMeal.FASTING -> {
                val label = when {
                    r.valueMgDl < 54.0 -> "below 54 mg/dL (Level 2 low ref)"
                    r.valueMgDl < 70.0 -> "below 70 mg/dL (Level 1 low ref)"
                    r.valueMgDl < 100.0 -> "non-diabetic fasting plasma ref (<100 mg/dL)"
                    r.valueMgDl <= 125.0 -> "impaired fasting / prediabetes ref range (100–125 mg/dL)"
                    else -> "diabetes fasting ref range (≥126 mg/dL; lab confirmation required)"
                }
                label to false
            }
            GlucoseRelationToMeal.BEFORE_MEAL -> {
                if (input.profile.diabetesContext) {
                    val label = when {
                        r.valueMgDl < 80.0 -> "below ADA diabetes pre-meal target (80–130 mg/dL)"
                        r.valueMgDl <= 130.0 -> "within ADA diabetes pre-meal target (80–130 mg/dL)"
                        else -> "above ADA diabetes pre-meal target (80–130 mg/dL)"
                    }
                    label to false
                } else {
                    "raw reading with BEFORE_MEAL context only (non-diabetes)" to false
                }
            }
            GlucoseRelationToMeal.AFTER_MEAL -> {
                if (input.profile.diabetesContext) {
                    val label = if (r.valueMgDl < 180.0) {
                        "below 180 mg/dL ADA post-meal target (elapsed meal-start time unavailable)"
                    } else {
                        "at/above 180 mg/dL ADA post-meal target (elapsed meal-start time unavailable)"
                    }
                    label to false
                } else {
                    "raw reading with AFTER_MEAL context only (non-diabetes)" to false
                }
            }
            GlucoseRelationToMeal.UNKNOWN, GlucoseRelationToMeal.GENERAL -> {
                "raw reading only (fasting cutoffs not applied to ${r.relationToMeal.name})" to true
            }
        }

        val payload = GlucoseReferencePayload(
            valueMgDl = r.valueMgDl,
            context = r.relationToMeal,
            specimenNote = specimenNote,
            band = band,
            lowAlert = lowAlert,
        )
        val lowPart = if (lowAlert.isNotEmpty()) "$lowAlert " else ""
        val summary = "Glucose (${r.relationToMeal.name}): ${DisplayFormat.dec1(r.valueMgDl)} mg/dL — $band. " +
            "$specimenNote ${lowPart}Educational reference only; consult a clinician for lab interpretation."

        if (isUnmapped) {
            return InsightEvaluation.InsufficientData(
                ruleId = GLUCOSE_REFERENCE_BAND_ID,
                reason = InsufficientDataReason.UNMAPPED_CONTEXT,
                detail = summary,
                citationIds = GLUCOSE_CITATIONS,
                baselineWindow = window,
                partialPayload = payload,
            )
        }
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = GLUCOSE_REFERENCE_BAND_ID,
                summaryText = summary,
                citationIds = GLUCOSE_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }

    // --- Rule #30: clinical.glucose_cgm_tir ---

    data class CgmTirInput(
        val readings: List<GlucoseReading>,
        val referenceDate: LocalDate,
        /** Explicit 14d CGM sample wear/capture density fraction in `[0.0, 1.0]`. Gate: `>= 0.70`. */
        val cgmSampleDensity: Double,
    )

    @Serializable
    data class CgmTirPayload(
        val tirPct: Double,
        val tar180Pct: Double,
        /** Nested subset of `tar180Pct` (`>250 mg/dL`). */
        val tar250SubsetPct: Double,
        val tbr70Pct: Double,
        /** Nested subset of `tbr70Pct` (`<54 mg/dL`). */
        val tbr54SubsetPct: Double,
        val cvPct: Double,
        val sampleCount: Int,
    )

    fun evaluateCgmTir(input: CgmTirInput): InsightEvaluation<CgmTirPayload> {
        val window = BaselineWindows.W14_MIN1
        val start = input.referenceDate.minusDays((window.dayCount - 1).toLong())
        val inWindow = input.readings.filter {
            !it.date.isBefore(start) && !it.date.isAfter(input.referenceDate) &&
                it.valueMgDl.isFinite() && it.valueMgDl > 0.0
        }
        if (inWindow.isEmpty()) {
            return InsightEvaluation.InsufficientData(
                ruleId = GLUCOSE_CGM_TIR_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No glucose readings available in the 14-day CGM window.",
                citationIds = CGM_TIR_CITATIONS,
                baselineWindow = window,
            )
        }
        val cgmOnly = inWindow.filter { it.specimenSource == GlucoseSpecimenSource.INTERSTITIAL_FLUID }
        if (cgmOnly.isEmpty()) {
            return InsightEvaluation.InsufficientData(
                ruleId = GLUCOSE_CGM_TIR_ID,
                reason = InsufficientDataReason.NON_CGM_SPECIMEN,
                detail = "CGM Time-in-Range requires INTERSTITIAL_FLUID readings (not capillary fingersticks).",
                citationIds = CGM_TIR_CITATIONS,
                baselineWindow = window,
            )
        }
        if (!input.cgmSampleDensity.isFinite() || input.cgmSampleDensity < MIN_CGM_SAMPLE_DENSITY) {
            return InsightEvaluation.InsufficientData(
                ruleId = GLUCOSE_CGM_TIR_ID,
                reason = InsufficientDataReason.LOW_CGM_DENSITY,
                detail = "CGM sample density (${DisplayFormat.dec1(input.cgmSampleDensity * 100.0)}%) is below the 70% minimum gate.",
                citationIds = CGM_TIR_CITATIONS,
                baselineWindow = window,
            )
        }

        val total = cgmOnly.size.toDouble()
        val tbr70Count = cgmOnly.count { it.valueMgDl < 70.0 }
        val tbr54Count = cgmOnly.count { it.valueMgDl < 54.0 }
        val tirCount = cgmOnly.count { it.valueMgDl in 70.0..180.0 }
        val tar180Count = cgmOnly.count { it.valueMgDl > 180.0 }
        val tar250Count = cgmOnly.count { it.valueMgDl > 250.0 }

        val tbr70Pct = (tbr70Count / total) * 100.0
        val tbr54Pct = (tbr54Count / total) * 100.0
        val tirPct = (tirCount / total) * 100.0
        val tar180Pct = (tar180Count / total) * 100.0
        val tar250Pct = (tar250Count / total) * 100.0

        val stats = BaselineCalculators.computeStats(cgmOnly.map { it.valueMgDl }, 1)!!
        val cvPct = if (stats.mean > 0.0) (stats.sampleSd / stats.mean) * 100.0 else 0.0

        val payload = CgmTirPayload(
            tirPct = tirPct,
            tar180Pct = tar180Pct,
            tar250SubsetPct = tar250Pct,
            tbr70Pct = tbr70Pct,
            tbr54SubsetPct = tbr54Pct,
            cvPct = cvPct,
            sampleCount = cgmOnly.size,
        )
        val summary = "CGM (14d): <70 ${DisplayFormat.dec1(tbr70Pct)}% (subset <54: ${DisplayFormat.dec1(tbr54Pct)}%), " +
            "70–180 ${DisplayFormat.dec1(tirPct)}%, >180 ${DisplayFormat.dec1(tar180Pct)}% " +
            "(subset >250: ${DisplayFormat.dec1(tar250Pct)}%), CV ${DisplayFormat.dec1(cvPct)}%. " +
            "Follow clinician-set targets."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = GLUCOSE_CGM_TIR_ID,
                summaryText = summary,
                citationIds = CGM_TIR_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }

    // --- Rule #31: clinical.body_temp_reference_band ---

    @Serializable
    enum class BodyTempLocation {
        RECTAL,
        TYMPANIC,
        ORAL,
        AXILLARY,
        FOREHEAD,
        WRIST,
        OTHER,
        UNKNOWN,
    }

    data class BodyTempSample(
        val date: LocalDate,
        val tempC: Double,
        val location: BodyTempLocation,
    )

    data class BodyTempInput(
        val samples: List<BodyTempSample>,
        val referenceDate: LocalDate,
    )

    @Serializable
    data class BodyTempPayload(
        val tempC: Double,
        val location: BodyTempLocation,
        val siteRange: String,
        val withinSiteRange: Boolean?,
        val feverRefFlag: Boolean,
        val baselineMeanC: Double? = null,
    )

    /**
     * Exact Geneva et al. (2019) normal adult temperature ranges (°C) by anatomical site.
     * Unmapped sites return `null` (neutral personal same-site trend only).
     */
    fun genevaSiteRangeC(location: BodyTempLocation): ClosedFloatingPointRange<Double>? = when (location) {
        BodyTempLocation.RECTAL -> 36.32..37.76
        BodyTempLocation.TYMPANIC -> 35.76..37.52
        BodyTempLocation.ORAL -> 35.73..37.41
        BodyTempLocation.AXILLARY -> 35.01..36.93
        BodyTempLocation.FOREHEAD,
        BodyTempLocation.WRIST,
        BodyTempLocation.OTHER,
        BodyTempLocation.UNKNOWN -> null
    }

    fun evaluateBodyTempReference(input: BodyTempInput): InsightEvaluation<BodyTempPayload> {
        val window = BaselineWindows.W30_MIN3
        val valid = input.samples.filter { !it.date.isAfter(input.referenceDate) && it.tempC.isFinite() }
        val latest = valid.maxByOrNull { it.date }
            ?: return InsightEvaluation.InsufficientData(
                ruleId = BODY_TEMP_REFERENCE_BAND_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No body temperature readings available.",
                citationIds = BODY_TEMP_CITATIONS,
                baselineWindow = window,
            )

        val range = genevaSiteRangeC(latest.location)
        val siteRangeLabel = range?.let {
            "${DisplayFormat.dec2(it.start)}–${DisplayFormat.dec2(it.endInclusive)}°C"
        } ?: "unmapped site (personal same-site trend only)"
        val withinRange = range?.contains(latest.tempC)
        val feverRefFlag = latest.tempC >= 38.0

        // Never mix different measurement locations in one baseline.
        val sameSiteSeries = valid
            .filter { it.location == latest.location }
            .map { it.date to it.tempC }
        val stats = BaselineCalculators.computeRollingStats(sameSiteSeries, input.referenceDate, window)

        if (stats == null) {
            val partial = BodyTempPayload(
                tempC = latest.tempC,
                location = latest.location,
                siteRange = siteRangeLabel,
                withinSiteRange = withinRange,
                feverRefFlag = feverRefFlag,
                baselineMeanC = null,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = BODY_TEMP_REFERENCE_BAND_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Temp (${latest.location.name}): ${DisplayFormat.dec2(latest.tempC)}°C " +
                    "(site ref: $siteRangeLabel; fever ref flag: $feverRefFlag). Do not mix sites; educational reference only.",
                citationIds = BODY_TEMP_CITATIONS,
                baselineWindow = window,
                partialPayload = partial,
            )
        }

        val payload = BodyTempPayload(
            tempC = latest.tempC,
            location = latest.location,
            siteRange = siteRangeLabel,
            withinSiteRange = withinRange,
            feverRefFlag = feverRefFlag,
            baselineMeanC = stats.mean,
        )
        val summary = "Temp (${latest.location.name}): ${DisplayFormat.dec2(latest.tempC)}°C " +
            "(site ref: $siteRangeLabel; fever ref flag: $feverRefFlag). " +
            "Do not mix sites; educational reference only."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = BODY_TEMP_REFERENCE_BAND_ID,
                summaryText = summary,
                citationIds = BODY_TEMP_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }

    // --- Rule #32: clinical.resp_rate_reference_band ---

    @Serializable
    enum class RespRateBand(val label: String) {
        LOWER_THAN_TYPICAL("lower than typical resting reference"),
        TYPICAL_ADULT("within typical adult resting band"),
        HIGHER_THAN_TYPICAL("higher than typical resting reference"),
    }

    data class ClinicalRespRateInput(
        val dailyRate: List<Pair<LocalDate, Double>>,
        val referenceDate: LocalDate,
    )

    @Serializable
    data class ClinicalRespRatePayload(
        val latestRate: Double,
        val avgRate: Double?,
        val band: RespRateBand,
    )

    fun evaluateRespRateReferenceBand(input: ClinicalRespRateInput): InsightEvaluation<ClinicalRespRatePayload> {
        val window = BaselineWindows.W30_MIN7
        val valid = input.dailyRate.filter {
            !it.first.isAfter(input.referenceDate) && it.second.isFinite() && it.second > 0.0
        }
        val latest = valid.maxByOrNull { it.first }
            ?: return InsightEvaluation.InsufficientData(
                ruleId = RESP_RATE_REFERENCE_BAND_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No respiratory rate readings available.",
                citationIds = RESP_RATE_CITATIONS,
                baselineWindow = window,
            )

        val stats = BaselineCalculators.computeRollingStats(valid, input.referenceDate, window)
        val evalRate = stats?.mean ?: latest.second
        val band = when {
            evalRate < 12.0 -> RespRateBand.LOWER_THAN_TYPICAL
            evalRate <= 20.0 -> RespRateBand.TYPICAL_ADULT
            else -> RespRateBand.HIGHER_THAN_TYPICAL
        }

        if (stats == null) {
            val partial = ClinicalRespRatePayload(latestRate = latest.second, avgRate = null, band = band)
            return InsightEvaluation.InsufficientData(
                ruleId = RESP_RATE_REFERENCE_BAND_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Resting resp rate: ${DisplayFormat.dec1(latest.second)} breaths/min (avg N/A) — " +
                    "${band.label} (typical adult 12–20 breaths/min). Educational reference only.",
                citationIds = RESP_RATE_CITATIONS,
                baselineWindow = window,
                partialPayload = partial,
            )
        }

        val payload = ClinicalRespRatePayload(
            latestRate = latest.second,
            avgRate = stats.mean,
            band = band,
        )
        val summary = "Resting resp rate: ${DisplayFormat.dec1(latest.second)} breaths/min " +
            "(avg ${DisplayFormat.dec1(stats.mean)}) — ${band.label} " +
            "(typical adult 12–20 breaths/min). Educational reference only."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = RESP_RATE_REFERENCE_BAND_ID,
                summaryText = summary,
                citationIds = RESP_RATE_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }

    // --- Rule #33: clinical.rhr_reference_flag ---

    data class ClinicalRhrFlagInput(
        val dailyBpm: List<Pair<LocalDate, Double>>,
        val referenceDate: LocalDate,
    )

    @Serializable
    data class ClinicalRhrFlagPayload(
        val latestBpm: Double,
        val avgBpm: Double?,
        val band: CardioRules.RhrReferenceBand,
    )

    fun evaluateRhrReferenceFlag(input: ClinicalRhrFlagInput): InsightEvaluation<ClinicalRhrFlagPayload> {
        val window = BaselineWindows.W30_MIN7
        val valid = input.dailyBpm.filter {
            !it.first.isAfter(input.referenceDate) && it.second.isFinite() && it.second > 0.0
        }
        val latest = valid.maxByOrNull { it.first }
            ?: return InsightEvaluation.InsufficientData(
                ruleId = RHR_REFERENCE_FLAG_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No resting heart rate readings available.",
                citationIds = RHR_FLAG_CITATIONS,
                baselineWindow = window,
            )

        val stats = BaselineCalculators.computeRollingStats(valid, input.referenceDate, window)
        val evalBpm = stats?.mean ?: latest.second
        val band = CardioRules.classifyRhrBand(evalBpm)

        if (stats == null) {
            val partial = ClinicalRhrFlagPayload(latestBpm = latest.second, avgBpm = null, band = band)
            return InsightEvaluation.InsufficientData(
                ruleId = RHR_REFERENCE_FLAG_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Resting HR: ${DisplayFormat.int(latest.second)} bpm (avg N/A) — ${band.label} " +
                    "(typical adult 60–100 bpm; lower common in athletes). Educational reference only.",
                citationIds = RHR_FLAG_CITATIONS,
                baselineWindow = window,
                partialPayload = partial,
            )
        }

        val payload = ClinicalRhrFlagPayload(
            latestBpm = latest.second,
            avgBpm = stats.mean,
            band = band,
        )
        val summary = "Resting HR: ${DisplayFormat.int(latest.second)} bpm " +
            "(avg ${DisplayFormat.dec1(stats.mean)}) — ${band.label} " +
            "(typical adult 60–100 bpm; lower common in athletes). Educational reference only."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = RHR_REFERENCE_FLAG_ID,
                summaryText = summary,
                citationIds = RHR_FLAG_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }
}
