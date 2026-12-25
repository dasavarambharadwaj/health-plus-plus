package io.github.dasavarambharadwaj.healthplusplus.insights.rules

import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineCalculators
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindow
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindows
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.CitationId
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitationCatalog
import kotlinx.serialization.Serializable
import java.time.LocalDate

/**
 * Rules #15–#17 (`cardio.*`) per `metric-rule-catalog.md` and `research/04-cardio.md`.
 */
object CardioRules {

    val VO2MAX_FRIEND_REFERENCE_ID = InsightRuleId("cardio.vo2max_friend_reference")
    val RHR_REFERENCE_BAND_ID = InsightRuleId("cardio.rhr_reference_band")
    val HRMAX_ESTIMATE_ID = InsightRuleId("cardio.hrmax_estimate")

    val VO2MAX_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.AHA_CRF_2016,
        InstitutionalCitationCatalog.FRIEND_2022,
        InstitutionalCitationCatalog.FRIEND_2015,
        InstitutionalCitationCatalog.INTERLIVE_VO2_2022,
    )

    val RHR_REF_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.AHA_THR_RHR,
        InstitutionalCitationCatalog.ZHANG_RHR_2016,
        InstitutionalCitationCatalog.JENSEN_RHR_2013,
        InstitutionalCitationCatalog.QUER_RHR_2020,
    )

    val HRMAX_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.TANAKA_HRMAX_2001,
        InstitutionalCitationCatalog.GELLISH_HRMAX_2007,
        InstitutionalCitationCatalog.NES_HRMAX_2013,
    )

    // --- Rule #15: cardio.vo2max_friend_reference ---

    @Serializable
    enum class Vo2MaxMethod {
        METABOLIC_CART,
        HEART_RATE_RATIO,
        COOPER_TEST,
        MULTISTAGE_FITNESS_TEST,
        ROCKPORT_FITNESS_TEST,
        OTHER,
    }

    data class Vo2MaxSample(
        val date: LocalDate,
        val vo2MlKgMin: Double,
        val measurementMethod: Vo2MaxMethod,
    )

    data class Vo2MaxInput(
        val samples: List<Vo2MaxSample>,
        val referenceDate: LocalDate,
        val profile: UserProfileContext = UserProfileContext(),
    )

    @Serializable
    data class Vo2MaxPayload(
        val latestVo2: Double,
        val measurementMethod: Vo2MaxMethod,
        val trendDelta: Double?,
        val friendMedian: Double?,
    )

    /**
     * Exact FRIEND 2022 treadmill 50th-percentile VO2peak reference values (mL/kg/min)
     * from `research/04-cardio.md` (ages 20–79 only; 80–89 intentionally omitted).
     */
    fun friend2022TreadmillMedian(ageYears: Int?, sex: BiologicalSex?): Double? {
        if (ageYears == null || sex == null) return null
        return when (sex) {
            BiologicalSex.MALE -> when (ageYears) {
                in 20..29 -> 46.5
                in 30..39 -> 39.7
                in 40..49 -> 35.3
                in 50..59 -> 29.2
                in 60..69 -> 24.6
                in 70..79 -> 20.6
                else -> null
            }
            BiologicalSex.FEMALE -> when (ageYears) {
                in 20..29 -> 36.6
                in 30..39 -> 28.3
                in 40..49 -> 25.7
                in 50..59 -> 22.9
                in 60..69 -> 19.6
                in 70..79 -> 17.2
                else -> null
            }
        }
    }

    fun evaluateVo2MaxFriendReference(input: Vo2MaxInput): InsightEvaluation<Vo2MaxPayload> {
        val window = BaselineWindows.W90_MIN2
        val valid = input.samples.filter {
            !it.date.isAfter(input.referenceDate) &&
                it.vo2MlKgMin.isFinite() && it.vo2MlKgMin > 0.0
        }
        val latest = valid.maxByOrNull { it.date }
            ?: return InsightEvaluation.InsufficientData(
                ruleId = VO2MAX_FRIEND_REFERENCE_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No VO2max readings available.",
                citationIds = VO2MAX_CITATIONS,
                baselineWindow = window,
            )

        val windowStart = input.referenceDate.minusDays((window.dayCount - 1).toLong())
        val sameMethodInWindow = valid
            .filter { it.measurementMethod == latest.measurementMethod && !it.date.isBefore(windowStart) }
            .sortedBy { it.date }

        val friendMedian = friend2022TreadmillMedian(input.profile.ageYears, input.profile.biologicalSex)
        val friendText = friendMedian?.let { "${DisplayFormat.dec1(it)} mL/kg/min" } ?: "unavailable"

        if (sameMethodInWindow.size < window.minimumSamples) {
            val partial = Vo2MaxPayload(
                latestVo2 = latest.vo2MlKgMin,
                measurementMethod = latest.measurementMethod,
                trendDelta = null,
                friendMedian = friendMedian,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = VO2MAX_FRIEND_REFERENCE_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Estimated VO2max: ${DisplayFormat.dec1(latest.vo2MlKgMin)} mL/kg/min " +
                    "(${latest.measurementMethod.name}; trend delta N/A). FRIEND 2022 treadmill median ref: $friendText. " +
                    "Wearable estimates differ from lab CPET.",
                citationIds = VO2MAX_CITATIONS,
                baselineWindow = window,
                partialPayload = partial,
            )
        }

        val trendDelta = sameMethodInWindow.last().vo2MlKgMin - sameMethodInWindow.first().vo2MlKgMin
        val payload = Vo2MaxPayload(
            latestVo2 = latest.vo2MlKgMin,
            measurementMethod = latest.measurementMethod,
            trendDelta = trendDelta,
            friendMedian = friendMedian,
        )
        val summary = "Estimated VO2max: ${DisplayFormat.dec1(latest.vo2MlKgMin)} mL/kg/min " +
            "(${latest.measurementMethod.name}; trend delta ${DisplayFormat.signedDec1(trendDelta)}). " +
            "FRIEND 2022 treadmill median ref: $friendText. Wearable estimates differ from lab CPET."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = VO2MAX_FRIEND_REFERENCE_ID,
                summaryText = summary,
                citationIds = VO2MAX_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }

    // --- Rule #16: cardio.rhr_reference_band ---

    @Serializable
    enum class RhrReferenceBand(val label: String) {
        BELOW_TYPICAL("below typical adult band"),
        TYPICAL_ADULT("within typical adult band (60–100 bpm)"),
        ABOVE_TYPICAL("above typical adult band"),
    }

    data class CardioRhrInput(
        val dailyBpm: List<Pair<LocalDate, Double>>,
        val referenceDate: LocalDate,
        val window: BaselineWindow = BaselineWindows.W30_MIN14,
    )

    @Serializable
    data class CardioRhrPayload(
        val avgBpm: Double?,
        val latestBpm: Double,
        val band: RhrReferenceBand,
        val athleteCaveat: Boolean,
    )

    fun evaluateRhrReferenceBand(input: CardioRhrInput): InsightEvaluation<CardioRhrPayload> {
        val valid = input.dailyBpm.filter { it.second.isFinite() && it.second > 0.0 }
        val latest = valid.filter { !it.first.isAfter(input.referenceDate) }.maxByOrNull { it.first }
            ?: return InsightEvaluation.InsufficientData(
                ruleId = RHR_REFERENCE_BAND_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No resting heart rate readings available.",
                citationIds = RHR_REF_CITATIONS,
                baselineWindow = input.window,
            )

        val stats = BaselineCalculators.computeRollingStats(valid, input.referenceDate, input.window)
        if (stats == null) {
            val singleBand = classifyRhrBand(latest.second)
            val partial = CardioRhrPayload(
                avgBpm = null,
                latestBpm = latest.second,
                band = singleBand,
                athleteCaveat = singleBand == RhrReferenceBand.BELOW_TYPICAL,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = RHR_REFERENCE_BAND_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Latest resting HR: ${DisplayFormat.int(latest.second)} bpm (insufficient baseline for ${input.window.dayCount}d average).",
                citationIds = RHR_REF_CITATIONS,
                baselineWindow = input.window,
                partialPayload = partial,
            )
        }

        val band = classifyRhrBand(stats.mean)
        val athleteCaveat = band == RhrReferenceBand.BELOW_TYPICAL
        val payload = CardioRhrPayload(
            avgBpm = stats.mean,
            latestBpm = latest.second,
            band = band,
            athleteCaveat = athleteCaveat,
        )
        val summary = "Avg resting HR: ${DisplayFormat.dec1(stats.mean)} bpm — ${band.label} " +
            "(AHA typical adult 60–100 bpm; athlete caveat: $athleteCaveat). " +
            "Observational trends; educational reference only."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = RHR_REFERENCE_BAND_ID,
                summaryText = summary,
                citationIds = RHR_REF_CITATIONS,
                baselineWindow = input.window,
            ),
            payload = payload,
        )
    }

    internal fun classifyRhrBand(bpm: Double): RhrReferenceBand = when {
        bpm < 60.0 -> RhrReferenceBand.BELOW_TYPICAL
        bpm <= 100.0 -> RhrReferenceBand.TYPICAL_ADULT
        else -> RhrReferenceBand.ABOVE_TYPICAL
    }

    // --- Rule #17: cardio.hrmax_estimate ---

    @Serializable
    data class HrMaxEstimatePayload(
        val hrMaxBpm: Double,
        val source: String,
        val seeBpm: String,
        val gellishComparisonBpm: Double? = null,
        val nesComparisonBpm: Double? = null,
    )

    fun evaluateHrMax(profile: UserProfileContext): InsightEvaluation<HrMaxEstimatePayload> {
        val measured = profile.measuredHrMaxBpm
        if (measured != null) {
            if (!measured.isFinite() || measured <= 0.0) {
                return InsightEvaluation.InsufficientData(
                    ruleId = HRMAX_ESTIMATE_ID,
                    reason = InsufficientDataReason.INVALID_INPUT,
                    detail = "User-entered measured HRmax must be a positive finite number.",
                    citationIds = HRMAX_CITATIONS,
                )
            }
            val payload = HrMaxEstimatePayload(
                hrMaxBpm = measured,
                source = "measured",
                seeBpm = "0",
            )
            val summary = "HRmax: ${DisplayFormat.int(measured)} bpm (source: measured, typical error ±0 bpm). " +
                "Replace with measured value or clinician guidance if known."
            return InsightEvaluation.Computed(
                result = InsightResult(
                    ruleId = HRMAX_ESTIMATE_ID,
                    summaryText = summary,
                    citationIds = HRMAX_CITATIONS,
                ),
                payload = payload,
            )
        }

        val age = profile.ageYears
            ?: return InsightEvaluation.InsufficientData(
                ruleId = HRMAX_ESTIMATE_ID,
                reason = InsufficientDataReason.MISSING_DEMOGRAPHICS,
                detail = "Supply age or a measured HRmax to estimate maximal heart rate.",
                citationIds = HRMAX_CITATIONS,
            )
        if (age <= 0) {
            return InsightEvaluation.InsufficientData(
                ruleId = HRMAX_ESTIMATE_ID,
                reason = InsufficientDataReason.INVALID_INPUT,
                detail = "Age must be positive to compute Tanaka HRmax.",
                citationIds = HRMAX_CITATIONS,
            )
        }

        val tanaka = 208.0 - (0.7 * age.toDouble())
        val gellish = 207.0 - (0.7 * age.toDouble())
        val nes = 211.0 - (0.64 * age.toDouble())
        val payload = HrMaxEstimatePayload(
            hrMaxBpm = tanaka,
            source = "tanaka_2001",
            seeBpm = "10–11",
            gellishComparisonBpm = gellish,
            nesComparisonBpm = nes,
        )
        val summary = "HRmax: ${DisplayFormat.int(tanaka)} bpm (source: tanaka_2001, typical error ±10–11 bpm). " +
            "Replace with measured value or clinician guidance if known."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = HRMAX_ESTIMATE_ID,
                summaryText = summary,
                citationIds = HRMAX_CITATIONS,
            ),
            payload = payload,
        )
    }
}
