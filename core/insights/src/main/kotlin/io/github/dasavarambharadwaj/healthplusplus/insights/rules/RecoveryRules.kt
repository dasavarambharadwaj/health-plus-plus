package io.github.dasavarambharadwaj.healthplusplus.insights.rules

import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineCalculators
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindow
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindows
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.CitationId
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitationCatalog
import kotlinx.serialization.Serializable
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln

/**
 * Rules #10–#14 (`recovery.*`) per `metric-rule-catalog.md`.
 * Uses personal rolling baselines and unweighted counts — zero black-box readiness scores.
 */
object RecoveryRules {

    val HRV_LNRMSSD_BASELINE_ID = InsightRuleId("recovery.hrv_lnrmssd_baseline")
    val RHR_BASELINE_DELTA_ID = InsightRuleId("recovery.rhr_baseline_delta")
    val SKIN_TEMP_DELTA_BASELINE_ID = InsightRuleId("recovery.skin_temp_delta_baseline")
    val RESP_RATE_BASELINE_DELTA_ID = InsightRuleId("recovery.resp_rate_baseline_delta")
    val SIGNAL_SUMMARY_UNWEIGHTED_ID = InsightRuleId("recovery.signal_summary_unweighted")

    val HRV_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.SHAFFER_HRV_2017,
        InstitutionalCitationCatalog.PLEWS_HRV_2013,
        InstitutionalCitationCatalog.PLEWS_HRV_2014,
    )

    val RHR_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.QUER_RHR_2020,
    )

    val SKIN_TEMP_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.SMARR_TEMP_2020,
        InstitutionalCitationCatalog.MISHRA_WEARABLE_2020,
    )

    val RESP_RATE_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.MILLER_RR_2020,
    )

    val SIGNAL_SUMMARY_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.PLEWS_HRV_2013,
        InstitutionalCitationCatalog.QUER_RHR_2020,
        InstitutionalCitationCatalog.SMARR_TEMP_2020,
        InstitutionalCitationCatalog.MILLER_RR_2020,
    )

    // --- Rule #10: recovery.hrv_lnrmssd_baseline ---

    data class HrvSample(
        val date: LocalDate,
        val rmssdMs: Double,
        val dataOrigin: String? = null,
    )

    data class HrvBaselineInput(
        val samples: List<HrvSample>,
        val referenceDate: LocalDate,
        val preferredOrigin: String? = null,
        val window: BaselineWindow = BaselineWindows.W30_MIN14,
    )

    @Serializable
    data class HrvBaselinePayload(
        val latestMs: Double,
        val avg7dLn: Double?,
        val expAvg7dMs: Double?,
        val baselineMeanLn: Double?,
        val swcLowLn: Double?,
        val swcHighLn: Double?,
        val expSwcLowMs: Double?,
        val expSwcHighMs: Double?,
        val position: BaselinePosition?,
    )

    fun evaluateHrvBaseline(input: HrvBaselineInput): InsightEvaluation<HrvBaselinePayload> {
        val originFiltered = if (input.preferredOrigin != null) {
            input.samples.filter { it.dataOrigin == input.preferredOrigin }
        } else {
            input.samples
        }
        if (originFiltered.isEmpty()) {
            return InsightEvaluation.InsufficientData(
                ruleId = HRV_LNRMSSD_BASELINE_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No HRV (rMSSD) readings available.",
                citationIds = HRV_CITATIONS,
                baselineWindow = input.window,
            )
        }
        // Mandatory guard: rMSSD > 0.0 && isFinite() before ln(rMSSD)
        val valid = originFiltered.filter { it.rmssdMs.isFinite() && it.rmssdMs > 0.0 }
        if (valid.isEmpty()) {
            return InsightEvaluation.InsufficientData(
                ruleId = HRV_LNRMSSD_BASELINE_ID,
                reason = InsufficientDataReason.INVALID_INPUT,
                detail = "HRV (rMSSD) readings must be finite and strictly greater than 0 ms.",
                citationIds = HRV_CITATIONS,
                baselineWindow = input.window,
            )
        }
        val latest = valid.filter { !it.date.isAfter(input.referenceDate) }.maxByOrNull { it.date }
            ?: return InsightEvaluation.InsufficientData(
                ruleId = HRV_LNRMSSD_BASELINE_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No valid HRV (rMSSD) reading on or before ${input.referenceDate}.",
                citationIds = HRV_CITATIONS,
                baselineWindow = input.window,
            )

        val lnSeries = valid.map { it.date to ln(it.rmssdMs) }
        val stats30d = BaselineCalculators.computeRollingStats(lnSeries, input.referenceDate, input.window)
        val stats7d = BaselineCalculators.computeRollingStats(lnSeries, input.referenceDate, BaselineWindows.W7_MIN3)

        if (stats30d == null || stats7d == null) {
            val partial = HrvBaselinePayload(
                latestMs = latest.rmssdMs,
                avg7dLn = stats7d?.mean,
                expAvg7dMs = stats7d?.let { exp(it.mean) },
                baselineMeanLn = stats30d?.mean,
                swcLowLn = stats30d?.let { it.mean - 0.5 * it.sampleSd },
                swcHighLn = stats30d?.let { it.mean + 0.5 * it.sampleSd },
                expSwcLowMs = stats30d?.let { exp(it.mean - 0.5 * it.sampleSd) },
                expSwcHighMs = stats30d?.let { exp(it.mean + 0.5 * it.sampleSd) },
                position = null,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = HRV_LNRMSSD_BASELINE_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Insufficient HRV baseline history (requires ≥${input.window.minimumSamples} days in 30d and ≥3 days in 7d; latest ${DisplayFormat.dec1(latest.rmssdMs)} ms).",
                citationIds = HRV_CITATIONS,
                baselineWindow = input.window,
                partialPayload = partial,
            )
        }

        val swcLowLn = stats30d.mean - 0.5 * stats30d.sampleSd
        val swcHighLn = stats30d.mean + 0.5 * stats30d.sampleSd
        val position = when {
            stats7d.mean < swcLowLn -> BaselinePosition.BELOW_USUAL
            stats7d.mean > swcHighLn -> BaselinePosition.ABOVE_USUAL
            else -> BaselinePosition.WITHIN_USUAL
        }
        val expAvg7d = exp(stats7d.mean)
        val expLow = exp(swcLowLn)
        val expHigh = exp(swcHighLn)

        val payload = HrvBaselinePayload(
            latestMs = latest.rmssdMs,
            avg7dLn = stats7d.mean,
            expAvg7dMs = expAvg7d,
            baselineMeanLn = stats30d.mean,
            swcLowLn = swcLowLn,
            swcHighLn = swcHighLn,
            expSwcLowMs = expLow,
            expSwcHighMs = expHigh,
            position = position,
        )
        val summary = "7d HRV: lnRMSSD ${DisplayFormat.dec2(stats7d.mean)} (≈${DisplayFormat.dec1(expAvg7d)} ms) " +
            "vs 30d typical range ${DisplayFormat.dec2(swcLowLn)}–${DisplayFormat.dec2(swcHighLn)} " +
            "(≈${DisplayFormat.dec1(expLow)}–${DisplayFormat.dec1(expHigh)} ms, ±0.5 SD; " +
            "latest ${DisplayFormat.dec1(latest.rmssdMs)} ms) — ${position.label}. Personal trend only."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = HRV_LNRMSSD_BASELINE_ID,
                summaryText = summary,
                citationIds = HRV_CITATIONS,
                baselineWindow = input.window,
            ),
            payload = payload,
        )
    }

    // --- Rule #11: recovery.rhr_baseline_delta ---

    data class RhrBaselineInput(
        val dailyBpm: List<Pair<LocalDate, Double>>,
        val referenceDate: LocalDate,
        val window: BaselineWindow = BaselineWindows.W30_MIN14,
    )

    @Serializable
    data class RhrBaselinePayload(
        val latestBpm: Double,
        val avg7dBpm: Double?,
        val baselineAvgBpm: Double?,
        val deltaBpm: Double?,
        val zScore: Double?,
        val position: BaselinePosition?,
        val sustainedElevation10Bpm7d: Boolean = false,
    )

    fun evaluateRhrBaselineDelta(input: RhrBaselineInput): InsightEvaluation<RhrBaselinePayload> {
        val valid = input.dailyBpm.filter { it.second.isFinite() && it.second > 0.0 }
        val latest = valid.filter { !it.first.isAfter(input.referenceDate) }.maxByOrNull { it.first }
            ?: return InsightEvaluation.InsufficientData(
                ruleId = RHR_BASELINE_DELTA_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No resting heart rate reading available.",
                citationIds = RHR_CITATIONS,
                baselineWindow = input.window,
            )

        val stats30d = BaselineCalculators.computeRollingStats(valid, input.referenceDate, input.window)
        val stats7d = BaselineCalculators.computeRollingStats(valid, input.referenceDate, BaselineWindows.W7_MIN5)
        if (stats30d == null) {
            val partial = RhrBaselinePayload(
                latestBpm = latest.second,
                avg7dBpm = stats7d?.mean,
                baselineAvgBpm = null,
                deltaBpm = null,
                zScore = null,
                position = null,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = RHR_BASELINE_DELTA_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Resting HR: ${DisplayFormat.int(latest.second)} bpm (insufficient 30d baseline history).",
                citationIds = RHR_CITATIONS,
                baselineWindow = input.window,
                partialPayload = partial,
            )
        }

        val compareValue = latest.second
        val delta = compareValue - stats30d.mean
        val z = computeSymmetricZScore(compareValue, stats30d.mean, stats30d.sampleSd)
        val position = classifySymmetricZ(z, compareValue, stats30d.mean, threshold = 1.0)
        val sustained10 = stats7d != null && (stats7d.mean - stats30d.mean) >= 10.0

        val payload = RhrBaselinePayload(
            latestBpm = latest.second,
            avg7dBpm = stats7d?.mean,
            baselineAvgBpm = stats30d.mean,
            deltaBpm = delta,
            zScore = z,
            position = position,
            sustainedElevation10Bpm7d = sustained10,
        )
        val summary = "Resting HR: ${DisplayFormat.int(latest.second)} bpm " +
            "(7d avg ${DisplayFormat.optDec1(stats7d?.mean)} vs 30d avg ${DisplayFormat.dec1(stats30d.mean)}, " +
            "delta ${DisplayFormat.signedDec1(delta)} bpm, z=${DisplayFormat.optDec2(z)}) — ${position.label}. " +
            "Personal baseline deviation only."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = RHR_BASELINE_DELTA_ID,
                summaryText = summary,
                citationIds = RHR_CITATIONS,
                baselineWindow = input.window,
            ),
            payload = payload,
        )
    }

    // --- Rule #12: recovery.skin_temp_delta_baseline ---

    @Serializable
    enum class SkinTempLocation {
        FINGER,
        TOE,
        WRIST,
        UNKNOWN,
    }

    data class SkinTempSample(
        val date: LocalDate,
        val deltaC: Double,
        val location: SkinTempLocation,
    )

    data class SkinTempBaselineInput(
        val samples: List<SkinTempSample>,
        val referenceDate: LocalDate,
        val featureAvailable: Boolean = true,
        val window: BaselineWindow = BaselineWindows.W30_MIN14,
    )

    @Serializable
    data class SkinTempBaselinePayload(
        val deltaC: Double,
        val baselineMeanC: Double?,
        val zScore: Double?,
        val location: SkinTempLocation,
        val position: BaselinePosition?,
    )

    fun evaluateSkinTempDeltaBaseline(input: SkinTempBaselineInput): InsightEvaluation<SkinTempBaselinePayload> {
        if (!input.featureAvailable) {
            return InsightEvaluation.InsufficientData(
                ruleId = SKIN_TEMP_DELTA_BASELINE_ID,
                reason = InsufficientDataReason.FEATURE_UNAVAILABLE,
                detail = "Skin temperature feature is unavailable on this device.",
                citationIds = SKIN_TEMP_CITATIONS,
                baselineWindow = input.window,
            )
        }
        val valid = input.samples.filter { it.deltaC.isFinite() }
        val latest = valid.filter { !it.date.isAfter(input.referenceDate) }.maxByOrNull { it.date }
            ?: return InsightEvaluation.InsufficientData(
                ruleId = SKIN_TEMP_DELTA_BASELINE_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No skin temperature delta readings available.",
                citationIds = SKIN_TEMP_CITATIONS,
                baselineWindow = input.window,
            )

        // Strictly stratify by measurementLocation — never mix FINGER and WRIST.
        val sameSiteSeries = valid
            .filter { it.location == latest.location }
            .map { it.date to it.deltaC }

        val stats = BaselineCalculators.computeRollingStats(sameSiteSeries, input.referenceDate, input.window)
        if (stats == null) {
            val partial = SkinTempBaselinePayload(
                deltaC = latest.deltaC,
                baselineMeanC = null,
                zScore = null,
                location = latest.location,
                position = null,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = SKIN_TEMP_DELTA_BASELINE_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Insufficient same-site (${latest.location.name}) skin temperature baseline nights (minimum ${input.window.minimumSamples}).",
                citationIds = SKIN_TEMP_CITATIONS,
                baselineWindow = input.window,
                partialPayload = partial,
            )
        }

        val z = computeSymmetricZScore(latest.deltaC, stats.mean, stats.sampleSd)
        val position = classifySymmetricZ(z, latest.deltaC, stats.mean, threshold = 1.5)
        val payload = SkinTempBaselinePayload(
            deltaC = latest.deltaC,
            baselineMeanC = stats.mean,
            zScore = z,
            location = latest.location,
            position = position,
        )
        val summary = "Skin temp (${latest.location.name}): ${DisplayFormat.signedDec2(latest.deltaC)}°C " +
            "vs 30d mean ${DisplayFormat.signedDec2(stats.mean)}°C (z=${DisplayFormat.optDec2(z)}) — ${position.label}. " +
            "Personal baseline shift only; not fever or illness detection."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = SKIN_TEMP_DELTA_BASELINE_ID,
                summaryText = summary,
                citationIds = SKIN_TEMP_CITATIONS,
                baselineWindow = input.window,
            ),
            payload = payload,
        )
    }

    // --- Rule #13: recovery.resp_rate_baseline_delta ---

    data class RespRateBaselineInput(
        val dailyRate: List<Pair<LocalDate, Double>>,
        val referenceDate: LocalDate,
        val window: BaselineWindow = BaselineWindows.W30_MIN14,
    )

    @Serializable
    data class RespRateBaselinePayload(
        val latestRate: Double,
        val baselineMean: Double?,
        val zScore: Double?,
        val position: BaselinePosition?,
    )

    fun evaluateRespRateBaselineDelta(input: RespRateBaselineInput): InsightEvaluation<RespRateBaselinePayload> {
        val valid = input.dailyRate.filter { it.second.isFinite() && it.second > 0.0 }
        val latest = valid.filter { !it.first.isAfter(input.referenceDate) }.maxByOrNull { it.first }
            ?: return InsightEvaluation.InsufficientData(
                ruleId = RESP_RATE_BASELINE_DELTA_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No respiratory rate readings available.",
                citationIds = RESP_RATE_CITATIONS,
                baselineWindow = input.window,
            )

        val stats = BaselineCalculators.computeRollingStats(valid, input.referenceDate, input.window)
        if (stats == null) {
            val partial = RespRateBaselinePayload(
                latestRate = latest.second,
                baselineMean = null,
                zScore = null,
                position = null,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = RESP_RATE_BASELINE_DELTA_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Respiratory rate: ${DisplayFormat.dec1(latest.second)} breaths/min (insufficient 30d baseline history).",
                citationIds = RESP_RATE_CITATIONS,
                baselineWindow = input.window,
                partialPayload = partial,
            )
        }

        val z = computeSymmetricZScore(latest.second, stats.mean, stats.sampleSd)
        val position = classifySymmetricZ(z, latest.second, stats.mean, threshold = 1.5)
        val payload = RespRateBaselinePayload(
            latestRate = latest.second,
            baselineMean = stats.mean,
            zScore = z,
            position = position,
        )
        val summary = "Respiratory rate: ${DisplayFormat.dec1(latest.second)} breaths/min " +
            "vs 30d mean ${DisplayFormat.dec1(stats.mean)} (z=${DisplayFormat.optDec2(z)}) — ${position.label}. " +
            "Personal baseline shift only; not a diagnosis."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = RESP_RATE_BASELINE_DELTA_ID,
                summaryText = summary,
                citationIds = RESP_RATE_CITATIONS,
                baselineWindow = input.window,
            ),
            payload = payload,
        )
    }

    // --- Rule #14: recovery.signal_summary_unweighted ---

    data class RecoverySignalSummaryInput(
        val hrv: InsightEvaluation<HrvBaselinePayload>? = null,
        val rhr: InsightEvaluation<RhrBaselinePayload>? = null,
        val skinTemp: InsightEvaluation<SkinTempBaselinePayload>? = null,
        val respRate: InsightEvaluation<RespRateBaselinePayload>? = null,
    )

    @Serializable
    data class RecoverySignalSummaryPayload(
        val inRangeCount: Int,
        val availableCount: Int,
        val signals: List<String>,
    )

    fun evaluateSignalSummaryUnweighted(input: RecoverySignalSummaryInput): InsightEvaluation<RecoverySignalSummaryPayload> {
        val available = mutableListOf<Pair<String, BaselinePosition>>()
        (input.hrv as? InsightEvaluation.Computed<HrvBaselinePayload>)?.payload?.position?.let { available.add("HRV" to it) }
        (input.rhr as? InsightEvaluation.Computed<RhrBaselinePayload>)?.payload?.position?.let { available.add("RHR" to it) }
        (input.skinTemp as? InsightEvaluation.Computed<SkinTempBaselinePayload>)?.payload?.position?.let { available.add("SkinTemp" to it) }
        (input.respRate as? InsightEvaluation.Computed<RespRateBaselinePayload>)?.payload?.position?.let { available.add("RespRate" to it) }

        if (available.size < 2) {
            return InsightEvaluation.InsufficientData(
                ruleId = SIGNAL_SUMMARY_UNWEIGHTED_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "At least 2 recovery signals with established 30d baselines are required for an unweighted summary.",
                citationIds = SIGNAL_SUMMARY_CITATIONS,
                baselineWindow = BaselineWindows.W30_MIN14,
            )
        }

        val inRangeCount = available.count { it.second == BaselinePosition.WITHIN_USUAL }
        val names = available.map { it.first }
        val payload = RecoverySignalSummaryPayload(
            inRangeCount = inRangeCount,
            availableCount = available.size,
            signals = names,
        )
        val summary = "$inRangeCount of ${available.size} tracked recovery signals (${names.joinToString(", ")}) " +
            "are within your usual 30d range. Unweighted summary; variations reflect normal stressors, not a diagnosis."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = SIGNAL_SUMMARY_UNWEIGHTED_ID,
                summaryText = summary,
                citationIds = SIGNAL_SUMMARY_CITATIONS,
                baselineWindow = BaselineWindows.W30_MIN14,
            ),
            payload = payload,
        )
    }

    private fun computeSymmetricZScore(value: Double, mean: Double, sd: Double): Double? =
        when {
            !value.isFinite() || !mean.isFinite() || !sd.isFinite() -> null
            sd == 0.0 && value == mean -> 0.0
            sd <= 0.0 -> null
            else -> (value - mean) / sd
        }

    private fun classifySymmetricZ(
        zScore: Double?,
        value: Double,
        mean: Double,
        threshold: Double,
    ): BaselinePosition = when {
        zScore != null && abs(zScore) < threshold -> BaselinePosition.WITHIN_USUAL
        zScore != null && zScore <= -threshold -> BaselinePosition.BELOW_USUAL
        zScore != null -> BaselinePosition.ABOVE_USUAL
        value < mean -> BaselinePosition.BELOW_USUAL
        value > mean -> BaselinePosition.ABOVE_USUAL
        else -> BaselinePosition.WITHIN_USUAL
    }
}
