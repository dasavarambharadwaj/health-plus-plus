package io.github.dasavarambharadwaj.healthplusplus.insights.rules

import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineCalculators
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindow
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindows
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.CitationId
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitationCatalog
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Rules #18–#21 (`workouts.*`) per `metric-rule-catalog.md` and `research/05-workouts.md`.
 * Uses `%HRR` (Karvonen), `sRPE`, uncoupled `35d` weekly volume trends (no ACWR risk labels),
 * and weekly strength days.
 */
object WorkoutRules {

    val HRR_ZONE_MINUTES_ID = InsightRuleId("workouts.hrr_zone_minutes")
    val SRPE_SESSION_LOAD_ID = InsightRuleId("workouts.srpe_session_load")
    val WEEKLY_VOLUME_TREND_ID = InsightRuleId("workouts.weekly_volume_trend")
    val STRENGTH_DAYS_WEEKLY_ID = InsightRuleId("workouts.strength_days_weekly")

    val HRR_ZONE_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.ACSM_GARBER_2011,
        InstitutionalCitationCatalog.AHA_THR_RHR,
        InstitutionalCitationCatalog.TANAKA_HRMAX_2001,
    )

    val SRPE_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.FOSTER_SRPE_2001,
    )

    val WEEKLY_VOLUME_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.IMPELLIZZERI_ACWR_2020,
        InstitutionalCitationCatalog.IMPELLIZZERI_JAT_2020,
        InstitutionalCitationCatalog.GABBETT_ACWR_2016,
    )

    val STRENGTH_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.WHO_PA_2020,
        InstitutionalCitationCatalog.HHS_PAG_2018,
    )

    // --- Rule #18: workouts.hrr_zone_minutes ---

    data class HrZoneSample(
        val bpm: Double,
        val durationMinutes: Double = 1.0,
    )

    data class HrrZoneInput(
        val hrSamples: List<HrZoneSample>,
        val restingHrDailyBpm: List<Pair<LocalDate, Double>>,
        val referenceDate: LocalDate,
        val profile: UserProfileContext,
    )

    @Serializable
    enum class HrZoneMethod(val label: String) {
        HRR_KARVONEN("HRR"),
        HRMAX_FALLBACK("HRmax_fallback"),
    }

    @Serializable
    data class HrrZonePayload(
        val lightMin: Double,
        val moderateMin: Double,
        val vigorousMin: Double,
        val nearMaxMin: Double,
        val method: HrZoneMethod,
        val hrMaxUsedBpm: Double,
        val hrRestUsedBpm: Double? = null,
    )

    fun evaluateHrrZoneMinutes(input: HrrZoneInput): InsightEvaluation<HrrZonePayload> {
        val window = BaselineWindows.W7_MIN1
        val hrMaxEval = CardioRules.evaluateHrMax(input.profile)
        if (hrMaxEval !is InsightEvaluation.Computed<CardioRules.HrMaxEstimatePayload>) {
            return InsightEvaluation.InsufficientData(
                ruleId = HRR_ZONE_MINUTES_ID,
                reason = InsufficientDataReason.MISSING_DEMOGRAPHICS,
                detail = "Supply age or measured HRmax to compute heart rate training zones.",
                citationIds = HRR_ZONE_CITATIONS,
                baselineWindow = window,
            )
        }
        val hrMax = hrMaxEval.payload.hrMaxBpm

        val validSamples = input.hrSamples.filter {
            it.bpm.isFinite() && it.bpm > 0.0 &&
                it.durationMinutes.isFinite() && it.durationMinutes > 0.0
        }
        if (validSamples.isEmpty()) {
            return InsightEvaluation.InsufficientData(
                ruleId = HRR_ZONE_MINUTES_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No valid exercise heart rate samples available for zone calculation.",
                citationIds = HRR_ZONE_CITATIONS,
                baselineWindow = window,
            )
        }

        // HRrest baseline uses BaselineWindow(30, 5) — intentionally lower bar for newer users.
        val validRhr = input.restingHrDailyBpm.filter { it.second.isFinite() && it.second > 0.0 }
        val rhrStats = BaselineCalculators.computeRollingStats(
            samples = validRhr,
            referenceDate = input.referenceDate,
            window = BaselineWindows.W30_MIN5,
        )
        val hrRest = rhrStats?.mean?.takeIf { it > 0.0 && it < hrMax }
        val method = if (hrRest != null) HrZoneMethod.HRR_KARVONEN else HrZoneMethod.HRMAX_FALLBACK

        var light = 0.0
        var moderate = 0.0
        var vigorous = 0.0
        var nearMax = 0.0

        for (sample in validSamples) {
            if (hrRest != null) {
                val pctHrr = (sample.bpm - hrRest) / (hrMax - hrRest)
                when {
                    pctHrr < 0.40 -> light += sample.durationMinutes
                    pctHrr < 0.60 -> moderate += sample.durationMinutes
                    pctHrr < 0.90 -> vigorous += sample.durationMinutes
                    else -> nearMax += sample.durationMinutes
                }
            } else {
                // Non-overlapping AHA %HRmax fallback: <50%, [50%, 70%), [70%, 85%], >85%
                val pctHrMax = sample.bpm / hrMax
                when {
                    pctHrMax < 0.50 -> light += sample.durationMinutes
                    pctHrMax < 0.70 -> moderate += sample.durationMinutes
                    pctHrMax <= 0.85 -> vigorous += sample.durationMinutes
                    else -> nearMax += sample.durationMinutes
                }
            }
        }

        val payload = HrrZonePayload(
            lightMin = light,
            moderateMin = moderate,
            vigorousMin = vigorous,
            nearMaxMin = nearMax,
            method = method,
            hrMaxUsedBpm = hrMax,
            hrRestUsedBpm = hrRest,
        )
        val summary = "Zones (${method.label}): light ${DisplayFormat.int(light)}m, " +
            "moderate ${DisplayFormat.int(moderate)}m, vigorous ${DisplayFormat.int(vigorous)}m, " +
            "near-max ${DisplayFormat.int(nearMax)}m. Educational training zones; HR-lowering meds affect accuracy."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = HRR_ZONE_MINUTES_ID,
                summaryText = summary,
                citationIds = HRR_ZONE_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }

    // --- Rule #19: workouts.srpe_session_load ---

    data class ExerciseSessionEntry(
        val date: LocalDate,
        val durationMinutes: Double,
        val rateOfPerceivedExertion: Double? = null,
        val isStrength: Boolean = false,
    )

    data class SrpeSessionInput(
        val latestSession: ExerciseSessionEntry,
        val historicalSessions: List<ExerciseSessionEntry>,
        val referenceDate: LocalDate,
        val baselineWindow: BaselineWindow = BaselineWindows.W30_MIN2,
    )

    @Serializable
    data class SrpeSessionPayload(
        val sessionLoadAu: Double,
        val weeklyLoadAu: Double,
        val baselineAvgAu: Double?,
        val baseline90dAvgAu: Double? = null,
    )

    fun evaluateSrpeSessionLoad(input: SrpeSessionInput): InsightEvaluation<SrpeSessionPayload> {
        val latest = input.latestSession
        val rpe = latest.rateOfPerceivedExertion
        if (rpe == null || !rpe.isFinite()) {
            return InsightEvaluation.InsufficientData(
                ruleId = SRPE_SESSION_LOAD_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "Session RPE (CR-10 scale 0–10) is missing for the session.",
                citationIds = SRPE_CITATIONS,
                baselineWindow = input.baselineWindow,
            )
        }
        if (rpe < 0.0 || rpe > 10.0) {
            return InsightEvaluation.InsufficientData(
                ruleId = SRPE_SESSION_LOAD_ID,
                reason = InsufficientDataReason.OUT_OF_RANGE_SCALE,
                detail = "Session RPE ($rpe) is outside the valid Borg CR-10 range [0, 10].",
                citationIds = SRPE_CITATIONS,
                baselineWindow = input.baselineWindow,
            )
        }
        if (!latest.durationMinutes.isFinite() || latest.durationMinutes <= 0.0) {
            return InsightEvaluation.InsufficientData(
                ruleId = SRPE_SESSION_LOAD_ID,
                reason = InsufficientDataReason.INVALID_INPUT,
                detail = "Session duration must be finite and positive.",
                citationIds = SRPE_CITATIONS,
                baselineWindow = input.baselineWindow,
            )
        }

        val sessionLoad = latest.durationMinutes * rpe
        val validRated = input.historicalSessions.filter { s ->
            val sr = s.rateOfPerceivedExertion
            sr != null && sr.isFinite() && sr in 0.0..10.0 &&
                s.durationMinutes.isFinite() && s.durationMinutes > 0.0
        }

        val w7Start = input.referenceDate.minusDays(6)
        val weeklyLoad = validRated
            .filter { !it.date.isBefore(w7Start) && !it.date.isAfter(input.referenceDate) }
            .sumOf { it.durationMinutes * it.rateOfPerceivedExertion!! }

        val baselineAvg = computeWeeklyRatedAvg(validRated, input.referenceDate, input.baselineWindow)
        val baseline90Avg = computeWeeklyRatedAvg(validRated, input.referenceDate, BaselineWindows.W90_MIN4)

        val payload = SrpeSessionPayload(
            sessionLoadAu = sessionLoad,
            weeklyLoadAu = weeklyLoad,
            baselineAvgAu = baselineAvg,
            baseline90dAvgAu = baseline90Avg,
        )
        val summary = "Session load: ${DisplayFormat.int(sessionLoad)} AU · 7d total: ${DisplayFormat.int(weeklyLoad)} AU " +
            "(baseline avg: ${DisplayFormat.optInt(baselineAvg)} AU). Subjective CR-10 training awareness only."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = SRPE_SESSION_LOAD_ID,
                summaryText = summary,
                citationIds = SRPE_CITATIONS,
                baselineWindow = input.baselineWindow,
            ),
            payload = payload,
        )
    }

    private fun computeWeeklyRatedAvg(
        sessions: List<ExerciseSessionEntry>,
        referenceDate: LocalDate,
        window: BaselineWindow,
    ): Double? {
        val start = referenceDate.minusDays((window.dayCount - 1).toLong())
        val inWindow = sessions.filter { !it.date.isBefore(start) && !it.date.isAfter(referenceDate) }
        if (inWindow.isEmpty()) return null
        val byWeekBucket = inWindow.groupBy { s ->
            val daysAgo = ChronoUnit.DAYS.between(s.date, referenceDate).toInt()
            daysAgo / 7
        }
        if (byWeekBucket.size < window.minimumSamples) return null
        val weekTotals = byWeekBucket.values.map { list ->
            list.sumOf { it.durationMinutes * it.rateOfPerceivedExertion!! }
        }
        return weekTotals.sum() / weekTotals.size.toDouble()
    }

    // --- Rule #20: workouts.weekly_volume_trend ---

    data class WeeklyVolumeInput(
        val sessions: List<ExerciseSessionEntry>,
        val referenceDate: LocalDate,
        val window: BaselineWindow = BaselineWindows.W35_WEEKS,
    )

    @Serializable
    data class WeeklyVolumePayload(
        val current7dMin: Double,
        val prior4wAvgMin: Double?,
        val pctDelta: Double?,
        val current7dLoadAu: Double? = null,
        val prior4wAvgLoadAu: Double? = null,
        val loadPctDelta: Double? = null,
        val priorWeeksWithData: Int,
        val unit: String = BaselineWindows.W35_WEEKS_UNIT,
    )

    fun evaluateWeeklyVolumeTrend(input: WeeklyVolumeInput): InsightEvaluation<WeeklyVolumePayload> {
        val valid = input.sessions.filter { it.durationMinutes.isFinite() && it.durationMinutes >= 0.0 }
        val durationStats = BaselineCalculators.computeWeeklyUncoupledStats(
            samples = valid.map { it.date to it.durationMinutes },
            referenceDate = input.referenceDate,
            window = input.window,
        )

        val ratedSessions = valid.filter { s ->
            val sr = s.rateOfPerceivedExertion
            sr != null && sr.isFinite() && sr in 0.0..10.0
        }
        val loadStats = if (ratedSessions.isNotEmpty()) {
            BaselineCalculators.computeWeeklyUncoupledStats(
                samples = ratedSessions.map { it.date to (it.durationMinutes * it.rateOfPerceivedExertion!!) },
                referenceDate = input.referenceDate,
                window = input.window,
            )
        } else {
            null
        }

        if (durationStats.prior4wAvg == null) {
            val partial = WeeklyVolumePayload(
                current7dMin = durationStats.current7dTotal,
                prior4wAvgMin = null,
                pctDelta = null,
                current7dLoadAu = loadStats?.current7dTotal,
                prior4wAvgLoadAu = loadStats?.prior4wAvg,
                loadPctDelta = loadStats?.pctDelta,
                priorWeeksWithData = durationStats.priorWeeksWithData,
                unit = BaselineWindows.W35_WEEKS_UNIT,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = WEEKLY_VOLUME_TREND_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Past 7d: ${DisplayFormat.int(durationStats.current7dTotal)} min " +
                    "(requires ≥${input.window.minimumSamples} completed prior weeks in days -35..-8; " +
                    "found ${durationStats.priorWeeksWithData}). Descriptive only — does not predict injury.",
                citationIds = WEEKLY_VOLUME_CITATIONS,
                baselineWindow = input.window,
                partialPayload = partial,
            )
        }

        val payload = WeeklyVolumePayload(
            current7dMin = durationStats.current7dTotal,
            prior4wAvgMin = durationStats.prior4wAvg,
            pctDelta = durationStats.pctDelta,
            current7dLoadAu = loadStats?.current7dTotal,
            prior4wAvgLoadAu = loadStats?.prior4wAvg,
            loadPctDelta = loadStats?.pctDelta,
            priorWeeksWithData = durationStats.priorWeeksWithData,
            unit = BaselineWindows.W35_WEEKS_UNIT,
        )
        val summary = "Past 7d: ${DisplayFormat.int(durationStats.current7dTotal)} min " +
            "vs prior 4w avg ${DisplayFormat.int(durationStats.prior4wAvg)} min/wk " +
            "(${DisplayFormat.optSignedDec1(durationStats.pctDelta)}%); " +
            "sRPE ${DisplayFormat.optInt(loadStats?.current7dTotal)} vs ${DisplayFormat.optInt(loadStats?.prior4wAvg)} AU " +
            "(${DisplayFormat.optSignedDec1(loadStats?.pctDelta)}%). " +
            "Descriptive only — does not predict injury."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = WEEKLY_VOLUME_TREND_ID,
                summaryText = summary,
                citationIds = WEEKLY_VOLUME_CITATIONS,
                baselineWindow = input.window,
            ),
            payload = payload,
        )
    }

    // --- Rule #21: workouts.strength_days_weekly ---

    data class StrengthDaysInput(
        val sessions: List<ExerciseSessionEntry>,
        val referenceDate: LocalDate,
        val permissionGranted: Boolean = true,
    )

    @Serializable
    data class StrengthDaysPayload(
        val strengthDays: Int,
        val meetsGuideline: Boolean,
    )

    fun evaluateStrengthDaysWeekly(input: StrengthDaysInput): InsightEvaluation<StrengthDaysPayload> {
        val window = BaselineWindows.W7_MIN1
        if (!input.permissionGranted) {
            return InsightEvaluation.InsufficientData(
                ruleId = STRENGTH_DAYS_WEEKLY_ID,
                reason = InsufficientDataReason.PERMISSION_DENIED,
                detail = "Exercise session permission is not granted.",
                citationIds = STRENGTH_CITATIONS,
                baselineWindow = window,
            )
        }
        val start = input.referenceDate.minusDays(6)
        val distinctDays = input.sessions
            .filter {
                it.isStrength &&
                    !it.date.isBefore(start) &&
                    !it.date.isAfter(input.referenceDate)
            }
            .map { it.date }
            .distinct()
            .size
        val meets = distinctDays >= 2
        val payload = StrengthDaysPayload(strengthDays = distinctDays, meetsGuideline = meets)
        val summary = "Strength days (past 7d): $distinctDays (meets ≥2 days/wk guideline: $meets). " +
            "WHO/HHS general adult reference only."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = STRENGTH_DAYS_WEEKLY_ID,
                summaryText = summary,
                citationIds = STRENGTH_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }
}
