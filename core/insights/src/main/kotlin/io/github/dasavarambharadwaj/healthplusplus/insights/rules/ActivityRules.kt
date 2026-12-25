package io.github.dasavarambharadwaj.healthplusplus.insights.rules

import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineCalculators
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindow
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindows
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.CitationId
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitationCatalog
import kotlinx.serialization.Serializable
import java.time.LocalDate

/**
 * Rules #1–#4 (`activity.*`) per `metric-rule-catalog.md`.
 */
object ActivityRules {

    val MVPA_WEEKLY_MINUTES_ID = InsightRuleId("activity.mvpa_weekly_minutes")
    val STEPS_DAILY_REFERENCE_ID = InsightRuleId("activity.steps_daily_reference")
    val CADENCE_INTENSITY_MINUTES_ID = InsightRuleId("activity.cadence_intensity_minutes")
    val ACTIVE_ENERGY_BASELINE_ID = InsightRuleId("activity.active_energy_baseline")

    const val DEFAULT_STEP_MILESTONE: Int = 7_000

    val MVPA_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.WHO_PA_2020,
        InstitutionalCitationCatalog.WHO_PA_BJSM_2020,
        InstitutionalCitationCatalog.HHS_PAG_2018,
        InstitutionalCitationCatalog.PIERCY_PAG_2018,
        InstitutionalCitationCatalog.CDC_PA_OVERVIEW,
    )

    val STEPS_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.PALUCH_STEPS_2022,
        InstitutionalCitationCatalog.DING_STEPS_2025,
    )

    val CADENCE_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.TUDOR_LOCKE_2018,
        InstitutionalCitationCatalog.TUDOR_LOCKE_2019,
    )

    val ACTIVE_ENERGY_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.CDC_PA_OVERVIEW,
    )

    // --- Rule #1: activity.mvpa_weekly_minutes ---

    data class DailyIntensityMinutes(
        val date: LocalDate,
        val moderateMinutes: Double,
        val vigorousMinutes: Double,
    )

    data class MvpaWeeklyInput(
        val dailyRecords: List<DailyIntensityMinutes>,
        val referenceDate: LocalDate,
        val permissionGranted: Boolean = true,
        val featureAvailable: Boolean = true,
    )

    @Serializable
    enum class MvpaBand(val label: String) {
        NONE("none"),
        BELOW_GUIDELINE("below"),
        MEETS_GUIDELINE("meets"),
        ABOVE_GUIDELINE("above"),
    }

    @Serializable
    data class MvpaWeeklyPayload(
        val moderateMinutes: Double,
        val vigorousMinutes: Double,
        val equivalentMinutes: Double,
        val band: MvpaBand,
        val coveredDays: Int,
        val partialWeek: Boolean,
    )

    fun evaluateMvpaWeekly(input: MvpaWeeklyInput): InsightEvaluation<MvpaWeeklyPayload> {
        val window = BaselineWindows.W7_MIN1
        if (!input.permissionGranted) {
            return InsightEvaluation.InsufficientData(
                ruleId = MVPA_WEEKLY_MINUTES_ID,
                reason = InsufficientDataReason.PERMISSION_DENIED,
                detail = "Activity intensity permission is not granted.",
                citationIds = MVPA_CITATIONS,
                baselineWindow = window,
            )
        }
        if (!input.featureAvailable) {
            return InsightEvaluation.InsufficientData(
                ruleId = MVPA_WEEKLY_MINUTES_ID,
                reason = InsufficientDataReason.FEATURE_UNAVAILABLE,
                detail = "Activity intensity feature is unavailable on this device.",
                citationIds = MVPA_CITATIONS,
                baselineWindow = window,
            )
        }
        val start = input.referenceDate.minusDays(6)
        val inWindow = input.dailyRecords.filter {
            !it.date.isBefore(start) && !it.date.isAfter(input.referenceDate) &&
                it.moderateMinutes.isFinite() && it.moderateMinutes >= 0.0 &&
                it.vigorousMinutes.isFinite() && it.vigorousMinutes >= 0.0
        }
        if (inWindow.isEmpty()) {
            return InsightEvaluation.InsufficientData(
                ruleId = MVPA_WEEKLY_MINUTES_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No activity intensity records in the past 7 days (defer to cadence heuristic if available).",
                citationIds = MVPA_CITATIONS,
                baselineWindow = window,
            )
        }
        val mod = inWindow.sumOf { it.moderateMinutes }
        val vig = inWindow.sumOf { it.vigorousMinutes }
        val eq = mod + 2.0 * vig
        val band = when {
            eq == 0.0 -> MvpaBand.NONE
            eq < 150.0 -> MvpaBand.BELOW_GUIDELINE
            eq <= 300.0 -> MvpaBand.MEETS_GUIDELINE
            else -> MvpaBand.ABOVE_GUIDELINE
        }
        val coveredDays = inWindow.map { it.date }.distinct().size
        val payload = MvpaWeeklyPayload(
            moderateMinutes = mod,
            vigorousMinutes = vig,
            equivalentMinutes = eq,
            band = band,
            coveredDays = coveredDays,
            partialWeek = coveredDays < 7,
        )
        val summary = "Rolling 7d ($coveredDays/7 days): ${DisplayFormat.int(eq)} eq. min " +
            "(${DisplayFormat.int(mod)} mod, ${DisplayFormat.int(vig)} vig) — ${band.label}. " +
            "WHO/HHS suggest 150–300 eq. min/week for adults 18–64 (65+ adds balance/strength). Educational only."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = MVPA_WEEKLY_MINUTES_ID,
                summaryText = summary,
                citationIds = MVPA_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }

    // --- Rule #2: activity.steps_daily_reference ---

    data class DailySteps(
        val date: LocalDate,
        val count: Long,
    )

    data class StepsDailyInput(
        val dailySteps: List<DailySteps>,
        val referenceDate: LocalDate,
        val profile: UserProfileContext = UserProfileContext(),
        val window: BaselineWindow = BaselineWindows.W30_MIN14,
        /** Displayed separately; never merged into step totals. */
        val wheelchairPushesToday: Long? = null,
    )

    @Serializable
    data class StepsDailyPayload(
        val todaySteps: Long,
        val baselineAvg: Double?,
        val delta: Double?,
        val referenceBand: String,
        val ageStratified: Boolean,
        val effectiveTargetSteps: Int,
        val baseline7dAvg: Double? = null,
        val baseline90dAvg: Double? = null,
        val wheelchairPushesToday: Long? = null,
    )

    fun evaluateStepsDaily(input: StepsDailyInput): InsightEvaluation<StepsDailyPayload> {
        val valid = input.dailySteps.filter { it.count >= 0L }
        val todayEntries = valid.filter { it.date == input.referenceDate }
        if (todayEntries.isEmpty()) {
            return InsightEvaluation.InsufficientData(
                ruleId = STEPS_DAILY_REFERENCE_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No step count recorded for ${input.referenceDate}.",
                citationIds = STEPS_CITATIONS,
                baselineWindow = input.window,
            )
        }
        val todaySteps = todayEntries.sumOf { it.count }

        val dailyTotals = valid
            .groupBy { it.date }
            .map { (date, rows) -> date to rows.sumOf { it.count }.toDouble() }

        val stats = BaselineCalculators.computeRollingStats(dailyTotals, input.referenceDate, input.window)
        val stats7d = BaselineCalculators.computeRollingStats(dailyTotals, input.referenceDate, BaselineWindows.W7_MIN5)
        val stats90d = BaselineCalculators.computeRollingStats(dailyTotals, input.referenceDate, BaselineWindows.W90_MIN45)

        val age = input.profile.ageYears
        val customTarget = input.profile.customDailyStepTarget?.takeIf { it > 0 }
        val ageStratified = age != null && age >= 18
        val referenceBand = when {
            age != null && age >= 60 -> "6,000–8,000 steps/day (ages 60+)"
            age != null && age >= 18 -> "8,000–10,000 steps/day (under 60)"
            customTarget != null -> "custom target $customTarget steps/day (default ref 5,000–7,000)"
            else -> "5,000–7,000 steps/day (7,000 milestone)"
        }
        val effectiveTarget = customTarget ?: DEFAULT_STEP_MILESTONE

        if (stats == null) {
            val partial = StepsDailyPayload(
                todaySteps = todaySteps,
                baselineAvg = null,
                delta = null,
                referenceBand = referenceBand,
                ageStratified = ageStratified,
                effectiveTargetSteps = effectiveTarget,
                baseline7dAvg = stats7d?.mean,
                baseline90dAvg = stats90d?.mean,
                wheelchairPushesToday = input.wheelchairPushesToday?.takeIf { it >= 0L },
            )
            return InsightEvaluation.InsufficientData(
                ruleId = STEPS_DAILY_REFERENCE_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Today: $todaySteps steps (baseline avg: N/A, delta: N/A). " +
                    "Reference band: $referenceBand (age-stratified: $ageStratified). " +
                    "Observational association; educational only.",
                citationIds = STEPS_CITATIONS,
                baselineWindow = input.window,
                partialPayload = partial,
            )
        }

        val delta = todaySteps.toDouble() - stats.mean
        val payload = StepsDailyPayload(
            todaySteps = todaySteps,
            baselineAvg = stats.mean,
            delta = delta,
            referenceBand = referenceBand,
            ageStratified = ageStratified,
            effectiveTargetSteps = effectiveTarget,
            baseline7dAvg = stats7d?.mean,
            baseline90dAvg = stats90d?.mean,
            wheelchairPushesToday = input.wheelchairPushesToday?.takeIf { it >= 0L },
        )
        val summary = "Today: $todaySteps steps (baseline avg: ${DisplayFormat.int(stats.mean)}, " +
            "delta: ${DisplayFormat.signedInt(delta)}). Reference band: $referenceBand " +
            "(age-stratified: $ageStratified). Observational association; educational only."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = STEPS_DAILY_REFERENCE_ID,
                summaryText = summary,
                citationIds = STEPS_CITATIONS,
                baselineWindow = input.window,
            ),
            payload = payload,
        )
    }

    // --- Rule #3: activity.cadence_intensity_minutes ---

    data class CadenceSample(
        val date: LocalDate,
        val stepsPerMinute: Double,
        val durationMinutes: Double = 1.0,
    )

    data class CadenceIntensityInput(
        val samples: List<CadenceSample>,
        val referenceDate: LocalDate,
    )

    @Serializable
    data class CadenceIntensityPayload(
        val estModerateMin: Double,
        val estVigorousMin: Double,
        val methodTag: String = "cadence_heuristic",
        val coveredDays: Int,
    )

    fun evaluateCadenceIntensity(input: CadenceIntensityInput): InsightEvaluation<CadenceIntensityPayload> {
        val window = BaselineWindows.W7_MIN3
        val start = input.referenceDate.minusDays(6)
        val valid = input.samples.filter {
            !it.date.isBefore(start) && !it.date.isAfter(input.referenceDate) &&
                it.stepsPerMinute.isFinite() && it.stepsPerMinute >= 0.0 &&
                it.durationMinutes.isFinite() && it.durationMinutes > 0.0
        }
        if (valid.isEmpty()) {
            return InsightEvaluation.InsufficientData(
                ruleId = CADENCE_INTENSITY_MINUTES_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No walking/running cadence samples in the past 7 days.",
                citationIds = CADENCE_CITATIONS,
                baselineWindow = window,
            )
        }
        val coveredDays = valid.map { it.date }.distinct().size
        if (coveredDays < window.minimumSamples) {
            return InsightEvaluation.InsufficientData(
                ruleId = CADENCE_INTENSITY_MINUTES_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Only $coveredDays day(s) of cadence samples (minimum ${window.minimumSamples} required).",
                citationIds = CADENCE_CITATIONS,
                baselineWindow = window,
            )
        }
        var modMin = 0.0
        var vigMin = 0.0
        for (sample in valid) {
            when {
                sample.stepsPerMinute >= 130.0 -> vigMin += sample.durationMinutes
                sample.stepsPerMinute >= 100.0 -> modMin += sample.durationMinutes
            }
        }
        val payload = CadenceIntensityPayload(
            estModerateMin = modMin,
            estVigorousMin = vigMin,
            methodTag = "cadence_heuristic",
            coveredDays = coveredDays,
        )
        val summary = "Cadence estimate (cadence_heuristic): ${DisplayFormat.int(modMin)} min moderate, " +
            "${DisplayFormat.int(vigMin)} min vigorous. Walking/running heuristic calibrated mainly on ages 21–40; educational only."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = CADENCE_INTENSITY_MINUTES_ID,
                summaryText = summary,
                citationIds = CADENCE_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }

    // --- Rule #4: activity.active_energy_baseline ---

    data class ActiveEnergyInput(
        val dailyKcal: List<Pair<LocalDate, Double>>,
        val referenceDate: LocalDate,
        val window: BaselineWindow = BaselineWindows.W30_MIN14,
    )

    @Serializable
    data class ActiveEnergyPayload(
        val todayKcal: Double,
        val baselineAvgKcal: Double?,
        val pctDelta: Double?,
    )

    fun evaluateActiveEnergyBaseline(input: ActiveEnergyInput): InsightEvaluation<ActiveEnergyPayload> {
        val valid = input.dailyKcal.filter { it.second.isFinite() && it.second >= 0.0 }
        val todayEntries = valid.filter { it.first == input.referenceDate }
        if (todayEntries.isEmpty()) {
            return InsightEvaluation.InsufficientData(
                ruleId = ACTIVE_ENERGY_BASELINE_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No active energy reading recorded for ${input.referenceDate}.",
                citationIds = ACTIVE_ENERGY_CITATIONS,
                baselineWindow = input.window,
            )
        }
        val todayKcal = todayEntries.sumOf { it.second }
        val dailyTotals = valid
            .groupBy { it.first }
            .map { (date, rows) -> date to rows.sumOf { it.second } }
        val stats = BaselineCalculators.computeRollingStats(dailyTotals, input.referenceDate, input.window)
        if (stats == null) {
            val partial = ActiveEnergyPayload(
                todayKcal = todayKcal,
                baselineAvgKcal = null,
                pctDelta = null,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = ACTIVE_ENERGY_BASELINE_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Today: ${DisplayFormat.int(todayKcal)} active kcal (baseline avg: N/A, N/A%). " +
                    "No universal kcal target; wearable estimates vary across devices.",
                citationIds = ACTIVE_ENERGY_CITATIONS,
                baselineWindow = input.window,
                partialPayload = partial,
            )
        }
        val pct = BaselineCalculators.pctDelta(todayKcal, stats.mean)
        val payload = ActiveEnergyPayload(
            todayKcal = todayKcal,
            baselineAvgKcal = stats.mean,
            pctDelta = pct,
        )
        val summary = "Today: ${DisplayFormat.int(todayKcal)} active kcal " +
            "(baseline avg: ${DisplayFormat.int(stats.mean)}, ${DisplayFormat.optSignedDec1(pct)}%). " +
            "No universal kcal target; wearable estimates vary across devices."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = ACTIVE_ENERGY_BASELINE_ID,
                summaryText = summary,
                citationIds = ACTIVE_ENERGY_CITATIONS,
                baselineWindow = input.window,
            ),
            payload = payload,
        )
    }
}
