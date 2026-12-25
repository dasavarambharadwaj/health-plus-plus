package io.github.dasavarambharadwaj.healthplusplus.insights.rules

import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineCalculators
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindows
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.CitationId
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitationCatalog
import kotlinx.serialization.Serializable
import java.time.LocalDate

/**
 * Rules #22–#26 (`body.*`) per `metric-rule-catalog.md` and `research/06-body-composition.md`.
 */
object BodyCompositionRules {

    val WEIGHT_ROLLING_TREND_ID = InsightRuleId("body.weight_rolling_trend")
    val BMI_REFERENCE_ID = InsightRuleId("body.bmi_reference")
    val BODY_FAT_REFERENCE_ID = InsightRuleId("body.body_fat_reference")
    val COMPOSITION_PERSONAL_TRENDS_ID = InsightRuleId("body.composition_personal_trends")
    val BMR_MIFFLIN_ST_JEOR_ID = InsightRuleId("body.bmr_mifflin_st_jeor")

    const val WATTS_PER_KCAL_DAY = 0.0484259

    const val BMI_CAVEAT_TEXT =
        "Cannot distinguish muscle from fat, does not capture fat distribution (waist/hip), and varies by age, sex, and ethnicity."
    const val BIA_CAVEAT_TEXT =
        "sensitive to hydration, caffeine, exercise, and meal timing; varies vs. DXA and across ethnic groups"

    val WEIGHT_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.CDC_BMI_CATEGORIES,
    )

    val BMI_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.WHO_BMI_FACTSHEET,
        InstitutionalCitationCatalog.CDC_BMI_CATEGORIES,
        InstitutionalCitationCatalog.WHO_WHR_2011,
    )

    val BODY_FAT_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.GALLAGHER_BF_2000,
    )

    val COMPOSITION_TREND_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.GALLAGHER_BF_2000,
    )

    val BMR_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.MIFFLIN_REE_1990,
        InstitutionalCitationCatalog.FRANKENFIELD_RMR_2005,
    )

    fun wattsToKcalPerDay(watts: Double): Double? =
        if (watts.isFinite() && watts >= 0.0) watts / WATTS_PER_KCAL_DAY else null

    // --- Rule #22: body.weight_rolling_trend ---

    data class WeightTrendInput(
        val dailyWeightsKg: List<Pair<LocalDate, Double>>,
        val referenceDate: LocalDate,
    )

    @Serializable
    data class WeightTrendPayload(
        val latestKg: Double,
        val avg7dKg: Double?,
        val avg30dKg: Double?,
        val avg90dKg: Double? = null,
        val deltaKg: Double?,
    )

    fun evaluateWeightRollingTrend(input: WeightTrendInput): InsightEvaluation<WeightTrendPayload> {
        val window = BaselineWindows.W30_MIN4
        val valid = input.dailyWeightsKg.filter {
            !it.first.isAfter(input.referenceDate) && it.second.isFinite() && it.second > 0.0
        }
        val latest = valid.maxByOrNull { it.first }
            ?: return InsightEvaluation.InsufficientData(
                ruleId = WEIGHT_ROLLING_TREND_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No weight readings available.",
                citationIds = WEIGHT_CITATIONS,
                baselineWindow = window,
            )

        val stats7d = BaselineCalculators.computeRollingStats(valid, input.referenceDate, BaselineWindows.W7_MIN1)
        val stats30d = BaselineCalculators.computeRollingStats(valid, input.referenceDate, window)
        val stats90d = BaselineCalculators.computeRollingStats(valid, input.referenceDate, BaselineWindows.W90_MIN8)

        if (stats30d == null) {
            val partial = WeightTrendPayload(
                latestKg = latest.second,
                avg7dKg = stats7d?.mean,
                avg30dKg = null,
                avg90dKg = stats90d?.mean,
                deltaKg = null,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = WEIGHT_ROLLING_TREND_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Latest: ${DisplayFormat.dec1(latest.second)} kg (insufficient 30d weight history; minimum ${window.minimumSamples} entries).",
                citationIds = WEIGHT_CITATIONS,
                baselineWindow = window,
                partialPayload = partial,
            )
        }

        val avg7d = stats7d?.mean ?: latest.second
        val delta = avg7d - stats30d.mean
        val payload = WeightTrendPayload(
            latestKg = latest.second,
            avg7dKg = avg7d,
            avg30dKg = stats30d.mean,
            avg90dKg = stats90d?.mean,
            deltaKg = delta,
        )
        val summary = "Latest: ${DisplayFormat.dec1(latest.second)} kg " +
            "(7d avg ${DisplayFormat.dec1(avg7d)} vs 30d avg ${DisplayFormat.dec1(stats30d.mean)}, " +
            "delta ${DisplayFormat.signedDec1(delta)} kg). Descriptive smoothing trend only; daily shifts reflect hydration."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = WEIGHT_ROLLING_TREND_ID,
                summaryText = summary,
                citationIds = WEIGHT_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }

    // --- Rule #23: body.bmi_reference ---

    data class BmiInput(
        val dailyWeightsKg: List<Pair<LocalDate, Double>>,
        val heightMeters: Double?,
        val referenceDate: LocalDate,
        val profile: UserProfileContext = UserProfileContext(),
    )

    @Serializable
    data class BmiPayload(
        val bmi: Double,
        val category: String,
        val caveatText: String = BMI_CAVEAT_TEXT,
    )

    fun evaluateBmiReference(input: BmiInput): InsightEvaluation<BmiPayload> {
        val window = BaselineWindows.W7_MIN1
        val age = input.profile.ageYears
        if (age != null && age < 20) {
            return InsightEvaluation.InsufficientData(
                ruleId = BMI_REFERENCE_ID,
                reason = InsufficientDataReason.UNSUPPORTED_AGE,
                detail = "Adult BMI cutoffs apply to ages 20+; age $age is outside adult reference scope.",
                citationIds = BMI_CITATIONS,
                baselineWindow = window,
            )
        }
        val heightM = input.heightMeters
        if (heightM == null || !heightM.isFinite() || heightM <= 0.0) {
            return InsightEvaluation.InsufficientData(
                ruleId = BMI_REFERENCE_ID,
                reason = InsufficientDataReason.MISSING_HEIGHT_OR_WEIGHT,
                detail = "Valid positive height is required to calculate BMI.",
                citationIds = BMI_CITATIONS,
                baselineWindow = window,
            )
        }
        val validWeights = input.dailyWeightsKg.filter {
            !it.first.isAfter(input.referenceDate) && it.second.isFinite() && it.second > 0.0
        }
        if (validWeights.isEmpty()) {
            return InsightEvaluation.InsufficientData(
                ruleId = BMI_REFERENCE_ID,
                reason = InsufficientDataReason.MISSING_HEIGHT_OR_WEIGHT,
                detail = "Valid positive weight is required to calculate BMI.",
                citationIds = BMI_CITATIONS,
                baselineWindow = window,
            )
        }
        val smoothedWeight = BaselineCalculators.computeRollingStats(validWeights, input.referenceDate, window)?.mean
            ?: validWeights.maxByOrNull { it.first }!!.second

        val bmi = smoothedWeight / (heightM * heightM)
        val category = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Healthy weight"
            bmi < 30.0 -> "Overweight"
            bmi < 35.0 -> "Obesity (Class I)"
            bmi < 40.0 -> "Obesity (Class II)"
            else -> "Obesity (Class III)"
        }
        val payload = BmiPayload(bmi = bmi, category = category, caveatText = BMI_CAVEAT_TEXT)
        val summary = "BMI: ${DisplayFormat.dec1(bmi)} kg/m² — WHO/CDC adult band: $category. " +
            "$BMI_CAVEAT_TEXT Screening ratio only; not a diagnosis."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = BMI_REFERENCE_ID,
                summaryText = summary,
                citationIds = BMI_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }

    // --- Rule #24: body.body_fat_reference ---

    data class BodyFatInput(
        val dailyBodyFatPct: List<Pair<LocalDate, Double>>,
        val referenceDate: LocalDate,
        val profile: UserProfileContext = UserProfileContext(),
    )

    @Serializable
    data class BodyFatPayload(
        val latestPct: Double,
        val avg30dPct: Double?,
        val gallagherBand: String,
        val biaCaveat: String = BIA_CAVEAT_TEXT,
    )

    /**
     * Exact Gallagher et al. (2000) half-open body fat percentage bands (ages 20–79 only).
     */
    fun gallagher2000Band(bodyFatPct: Double, ageYears: Int?, sex: BiologicalSex?): String? {
        if (ageYears == null || sex == null || ageYears < 20 || ageYears >= 80 || !bodyFatPct.isFinite()) {
            return null
        }
        val (lowUpper, healthyUpper, highUpper) = when (sex) {
            BiologicalSex.MALE -> when (ageYears) {
                in 20..39 -> Triple(8.0, 20.0, 25.0)
                in 40..59 -> Triple(11.0, 22.0, 28.0)
                else -> Triple(13.0, 25.0, 30.0) // 60..79
            }
            BiologicalSex.FEMALE -> when (ageYears) {
                in 20..39 -> Triple(21.0, 33.0, 39.0)
                in 40..59 -> Triple(23.0, 34.0, 40.0)
                else -> Triple(24.0, 36.0, 42.0) // 60..79
            }
        }
        return when {
            bodyFatPct < lowUpper -> "Low"
            bodyFatPct < healthyUpper -> "Healthy-equivalent"
            bodyFatPct < highUpper -> "High"
            else -> "Very high"
        }
    }

    fun evaluateBodyFatReference(input: BodyFatInput): InsightEvaluation<BodyFatPayload> {
        val window = BaselineWindows.W30_MIN4
        val valid = input.dailyBodyFatPct.filter {
            !it.first.isAfter(input.referenceDate) && it.second.isFinite() && it.second in 0.0..100.0
        }
        val latest = valid.maxByOrNull { it.first }
            ?: return InsightEvaluation.InsufficientData(
                ruleId = BODY_FAT_REFERENCE_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No valid body fat percentage readings available.",
                citationIds = BODY_FAT_CITATIONS,
                baselineWindow = window,
            )

        val stats30d = BaselineCalculators.computeRollingStats(valid, input.referenceDate, window)
        if (stats30d == null) {
            val singleBand = gallagher2000Band(latest.second, input.profile.ageYears, input.profile.biologicalSex)
                ?: "personal trend only (age/sex required, 20–79y)"
            val partial = BodyFatPayload(
                latestPct = latest.second,
                avg30dPct = null,
                gallagherBand = singleBand,
                biaCaveat = BIA_CAVEAT_TEXT,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = BODY_FAT_REFERENCE_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Body fat: ${DisplayFormat.dec1(latest.second)}% (insufficient 30d history; minimum ${window.minimumSamples} entries).",
                citationIds = BODY_FAT_CITATIONS,
                baselineWindow = window,
                partialPayload = partial,
            )
        }

        val band = gallagher2000Band(stats30d.mean, input.profile.ageYears, input.profile.biologicalSex)
            ?: "personal trend only (age/sex required, 20–79y)"
        val payload = BodyFatPayload(
            latestPct = latest.second,
            avg30dPct = stats30d.mean,
            gallagherBand = band,
            biaCaveat = BIA_CAVEAT_TEXT,
        )
        val summary = "Body fat: ${DisplayFormat.dec1(latest.second)}% (30d avg ${DisplayFormat.dec1(stats30d.mean)}%) — " +
            "Gallagher 2000 ref: $band. Consumer BIA caveat ($BIA_CAVEAT_TEXT); track multi-week trends."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = BODY_FAT_REFERENCE_ID,
                summaryText = summary,
                citationIds = BODY_FAT_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }

    // --- Rule #25: body.composition_personal_trends ---

    @Serializable
    enum class CompositionMetricType(val label: String) {
        LEAN_BODY_MASS("Lean body mass"),
        BONE_MASS("Bone mass"),
        BODY_WATER_MASS("Body water mass"),
    }

    data class CompositionTrendInput(
        val metricType: CompositionMetricType,
        val dailyMassKg: List<Pair<LocalDate, Double>>,
        val referenceDate: LocalDate,
    )

    @Serializable
    data class CompositionTrendPayload(
        val metricType: CompositionMetricType,
        val latestKg: Double,
        val delta30dKg: Double?,
        val delta90dKg: Double?,
    )

    fun evaluateCompositionPersonalTrend(input: CompositionTrendInput): InsightEvaluation<CompositionTrendPayload> {
        val window = BaselineWindows.W90_MIN6
        val valid = input.dailyMassKg.filter {
            !it.first.isAfter(input.referenceDate) && it.second.isFinite() && it.second > 0.0
        }
        val latest = valid.maxByOrNull { it.first }
            ?: return InsightEvaluation.InsufficientData(
                ruleId = COMPOSITION_PERSONAL_TRENDS_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No ${input.metricType.label} readings available.",
                citationIds = COMPOSITION_TREND_CITATIONS,
                baselineWindow = window,
            )

        val stats30d = BaselineCalculators.computeRollingStats(valid, input.referenceDate, BaselineWindows.W30_MIN4)
        val stats90d = BaselineCalculators.computeRollingStats(valid, input.referenceDate, window)

        if (stats30d == null && stats90d == null) {
            val partial = CompositionTrendPayload(
                metricType = input.metricType,
                latestKg = latest.second,
                delta30dKg = null,
                delta90dKg = null,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = COMPOSITION_PERSONAL_TRENDS_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "${input.metricType.label}: ${DisplayFormat.dec1(latest.second)} kg (insufficient baseline entries).",
                citationIds = COMPOSITION_TREND_CITATIONS,
                baselineWindow = window,
                partialPayload = partial,
            )
        }

        val delta30 = stats30d?.let { latest.second - it.mean }
        val delta90 = stats90d?.let { latest.second - it.mean }
        val payload = CompositionTrendPayload(
            metricType = input.metricType,
            latestKg = latest.second,
            delta30dKg = delta30,
            delta90dKg = delta90,
        )
        val summary = "${input.metricType.label}: ${DisplayFormat.dec1(latest.second)} kg " +
            "(30d delta ${DisplayFormat.optSignedDec1(delta30)} kg, 90d delta ${DisplayFormat.optSignedDec1(delta90)} kg). " +
            "Descriptive BIA personal trend only; no clinical cutoff applies."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = COMPOSITION_PERSONAL_TRENDS_ID,
                summaryText = summary,
                citationIds = COMPOSITION_TREND_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }

    // --- Rule #26: body.bmr_mifflin_st_jeor ---

    data class BmrInput(
        val recordedKcalDay: Double?,
        val dailyWeightsKg: List<Pair<LocalDate, Double>>,
        val heightMeters: Double?,
        val referenceDate: LocalDate,
        val profile: UserProfileContext = UserProfileContext(),
    )

    @Serializable
    data class BmrPayload(
        val recordedKcalDay: Double?,
        val estimatedKcalDay: Double?,
        val source: String,
    )

    fun evaluateBmrMifflinStJeor(input: BmrInput): InsightEvaluation<BmrPayload> {
        val window = BaselineWindows.W7_MIN1
        val recorded = input.recordedKcalDay?.takeIf { it.isFinite() && it > 0.0 }

        val validWeights = input.dailyWeightsKg.filter {
            !it.first.isAfter(input.referenceDate) && it.second.isFinite() && it.second > 0.0
        }
        val weightKg = BaselineCalculators.computeRollingStats(validWeights, input.referenceDate, window)?.mean
        val heightCm = input.heightMeters?.takeIf { it.isFinite() && it > 0.0 }?.times(100.0)
        val age = input.profile.ageYears?.takeIf { it > 0 }
        val sex = input.profile.biologicalSex

        val estimated = if (weightKg != null && heightCm != null && age != null && sex != null) {
            val sexOffset = when (sex) {
                BiologicalSex.MALE -> 5.0
                BiologicalSex.FEMALE -> -161.0
            }
            (10.0 * weightKg) + (6.25 * heightCm) - (5.0 * age.toDouble()) + sexOffset
        } else {
            null
        }

        if (recorded == null && estimated == null) {
            return InsightEvaluation.InsufficientData(
                ruleId = BMR_MIFFLIN_ST_JEOR_ID,
                reason = InsufficientDataReason.MISSING_DEMOGRAPHICS,
                detail = "No recorded BMR present, and age, sex, height, and weight are required for Mifflin–St Jeor.",
                citationIds = BMR_CITATIONS,
                baselineWindow = window,
            )
        }

        val source = when {
            recorded != null && estimated != null -> "recorded_and_mifflin_st_jeor"
            recorded != null -> "recorded"
            else -> "mifflin_st_jeor"
        }
        val payload = BmrPayload(
            recordedKcalDay = recorded,
            estimatedKcalDay = estimated,
            source = source,
        )
        val summary = "BMR ($source): recorded ${DisplayFormat.optInt(recorded)} kcal/day · " +
            "Mifflin–St Jeor est. ${DisplayFormat.optInt(estimated)} kcal/day (±10% typical error). " +
            "Educational estimate only."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = BMR_MIFFLIN_ST_JEOR_ID,
                summaryText = summary,
                citationIds = BMR_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }
}
