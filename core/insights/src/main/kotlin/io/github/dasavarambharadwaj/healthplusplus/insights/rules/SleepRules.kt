package io.github.dasavarambharadwaj.healthplusplus.insights.rules

import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineCalculators
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindow
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindows
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.CitationId
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitationCatalog
import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Rules #5–#9 (`sleep.*`) per `metric-rule-catalog.md`.
 */
object SleepRules {

    val DURATION_BAND_ID = InsightRuleId("sleep.duration_band")
    val EFFICIENCY_RATIO_ID = InsightRuleId("sleep.efficiency_ratio")
    val STAGES_PERSONAL_BASELINE_ID = InsightRuleId("sleep.stages_personal_baseline")
    val REGULARITY_INDEX_ID = InsightRuleId("sleep.regularity_index")
    val MINDFULNESS_WEEKLY_CONTEXT_ID = InsightRuleId("sleep.mindfulness_weekly_context")

    const val WEARABLE_STAGE_CAVEAT = "~62% multistage agreement vs. lab PSG"
    private const val MINUTES_PER_DAY = 1440
    private const val MAX_UNKNOWN_STAGE_FRACTION = 0.20

    val DURATION_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.AASM_SRS_SLEEP_2015,
        InstitutionalCitationCatalog.CDC_SLEEP_DURATION,
    )

    val EFFICIENCY_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.NSF_QUALITY_2017,
        InstitutionalCitationCatalog.CHINOY_SLEEP_2021,
    )

    val STAGES_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.NSF_QUALITY_2017,
        InstitutionalCitationCatalog.CHINOY_SLEEP_2021,
        InstitutionalCitationCatalog.SCHYVENS_SLEEP_2024,
    )

    val REGULARITY_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.NSF_REGULARITY_2023,
        InstitutionalCitationCatalog.WINDRED_SRI_2024,
    )

    val MINDFULNESS_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.RUSCH_MINDFULNESS_2019,
    )

    @Serializable
    enum class SleepStageType {
        UNKNOWN,
        AWAKE,
        SLEEPING,
        OUT_OF_BED,
        LIGHT,
        DEEP,
        REM,
        AWAKE_IN_BED,
    }

    data class SleepStageSegment(
        val stageType: SleepStageType,
        val durationMinutes: Double,
        val startTime: Instant? = null,
        val endTime: Instant? = null,
    )

    data class SleepSessionData(
        val date: LocalDate,
        val startTime: Instant,
        val endTime: Instant,
        val startZoneOffset: ZoneOffset? = null,
        val endZoneOffset: ZoneOffset? = null,
        val stages: List<SleepStageSegment> = emptyList(),
    )

    // --- Rule #5: sleep.duration_band ---

    data class SleepDurationInput(
        val dailyNightsMinutes: List<Pair<LocalDate, Double>>,
        val referenceDate: LocalDate,
        val profile: UserProfileContext = UserProfileContext(),
        val window: BaselineWindow = BaselineWindows.W30_MIN14,
    )

    @Serializable
    data class SleepDurationPayload(
        val durationMinutes: Double,
        val baselineAvgMinutes: Double?,
        val recommendedRange: String,
        val baseline7dAvgMinutes: Double? = null,
        val baseline90dAvgMinutes: Double? = null,
        val meetsLowerBound: Boolean? = null,
        val withinUpperBound: Boolean? = null,
    )

    fun evaluateDurationBand(input: SleepDurationInput): InsightEvaluation<SleepDurationPayload> {
        val valid = input.dailyNightsMinutes.filter { it.second.isFinite() && it.second > 0.0 }
        val tonight = valid.lastOrNull { it.first == input.referenceDate }
            ?: return InsightEvaluation.InsufficientData(
                ruleId = DURATION_BAND_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No primary night sleep duration recorded for ${input.referenceDate}.",
                citationIds = DURATION_CITATIONS,
                baselineWindow = input.window,
            )

        val age = input.profile.ageYears
        val stats = BaselineCalculators.computeRollingStats(valid, input.referenceDate, input.window)
        val stats7d = BaselineCalculators.computeRollingStats(valid, input.referenceDate, BaselineWindows.W7_MIN5)
        val stats90d = BaselineCalculators.computeRollingStats(valid, input.referenceDate, BaselineWindows.W90_MIN45)

        if (age != null && age < 13) {
            val partial = SleepDurationPayload(
                durationMinutes = tonight.second,
                baselineAvgMinutes = stats?.mean,
                recommendedRange = "unsupported (<13y)",
                baseline7dAvgMinutes = stats7d?.mean,
                baseline90dAvgMinutes = stats90d?.mean,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = DURATION_BAND_ID,
                reason = InsufficientDataReason.UNSUPPORTED_AGE,
                detail = "Age under 13 is outside adult/teen sleep guideline scope. Raw duration: ${DisplayFormat.int(tonight.second)} min.",
                citationIds = DURATION_CITATIONS,
                baselineWindow = input.window,
                partialPayload = partial,
            )
        }

        val (minMin, maxMin, rangeLabel) = when {
            age == null -> Triple(420.0, null, "≥7h (420+ min, adult default)")
            age in 13..17 -> Triple(480.0, 600.0, "8–10h (480–600 min)")
            age in 18..60 -> Triple(420.0, null, "≥7h (420+ min)")
            age in 61..64 -> Triple(420.0, 540.0, "7–9h (420–540 min)")
            else -> Triple(420.0, 480.0, "7–8h (420–480 min)")
        }

        if (stats == null) {
            val partial = SleepDurationPayload(
                durationMinutes = tonight.second,
                baselineAvgMinutes = null,
                recommendedRange = rangeLabel,
                baseline7dAvgMinutes = stats7d?.mean,
                baseline90dAvgMinutes = stats90d?.mean,
                meetsLowerBound = tonight.second >= minMin,
                withinUpperBound = maxMin?.let { tonight.second <= it } ?: true,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = DURATION_BAND_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Last night: ${DisplayFormat.int(tonight.second)} min (baseline avg: N/A min). " +
                    "Reference range: $rangeLabel. Educational reference only; not a sleep disorder screen.",
                citationIds = DURATION_CITATIONS,
                baselineWindow = input.window,
                partialPayload = partial,
            )
        }

        val payload = SleepDurationPayload(
            durationMinutes = tonight.second,
            baselineAvgMinutes = stats.mean,
            recommendedRange = rangeLabel,
            baseline7dAvgMinutes = stats7d?.mean,
            baseline90dAvgMinutes = stats90d?.mean,
            meetsLowerBound = tonight.second >= minMin,
            withinUpperBound = maxMin?.let { tonight.second <= it } ?: true,
        )
        val summary = "Last night: ${DisplayFormat.int(tonight.second)} min " +
            "(baseline avg: ${DisplayFormat.int(stats.mean)} min). Reference range: $rangeLabel. " +
            "Educational reference only; not a sleep disorder screen."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = DURATION_BAND_ID,
                summaryText = summary,
                citationIds = DURATION_CITATIONS,
                baselineWindow = input.window,
            ),
            payload = payload,
        )
    }

    // --- Rule #6: sleep.efficiency_ratio ---

    @Serializable
    enum class SleepEfficiencyBand(val label: String) {
        GOOD_CONTINUITY("good continuity"),
        INTERMEDIATE("intermediate"),
        LOWER_CONTINUITY("lower continuity"),
    }

    data class SleepEfficiencyInput(
        val session: SleepSessionData,
        val historicalSessions: List<SleepSessionData> = emptyList(),
        val profile: UserProfileContext = UserProfileContext(),
        val window: BaselineWindow = BaselineWindows.W30_MIN14,
    )

    @Serializable
    data class SleepEfficiencyPayload(
        val efficiencyPct: Double,
        val totalSleepMin: Double,
        val timeInBedMin: Double,
        val band: SleepEfficiencyBand,
        val youngAdultCaveat: Boolean = false,
        val baselineAvgEfficiencyPct: Double? = null,
    )

    private data class EfficiencyComputation(
        val totalSleepMin: Double,
        val timeInBedMin: Double,
        val efficiencyPct: Double,
    )

    private fun computeEfficiency(session: SleepSessionData): Pair<EfficiencyComputation?, InsufficientDataReason?> {
        val validStages = session.stages.filter { it.durationMinutes.isFinite() && it.durationMinutes >= 0.0 }
        if (validStages.isEmpty()) return null to InsufficientDataReason.MISSING_STAGES

        val unknownMin = validStages.filter { it.stageType == SleepStageType.UNKNOWN }.sumOf { it.durationMinutes }
        val knownStages = validStages.filter { it.stageType != SleepStageType.UNKNOWN }
        val knownTotal = knownStages.sumOf { it.durationMinutes }
        if (knownTotal <= 0.0) return null to InsufficientDataReason.MISSING_STAGES

        val totalSessionMin = unknownMin + knownTotal
        if (totalSessionMin <= 0.0) return null to InsufficientDataReason.INVALID_INPUT
        if ((unknownMin / totalSessionMin) > MAX_UNKNOWN_STAGE_FRACTION) {
            return null to InsufficientDataReason.EXCESSIVE_UNKNOWN_STAGES
        }

        val tst = knownStages
            .filter {
                it.stageType == SleepStageType.LIGHT ||
                    it.stageType == SleepStageType.DEEP ||
                    it.stageType == SleepStageType.REM ||
                    it.stageType == SleepStageType.SLEEPING
            }
            .sumOf { it.durationMinutes }
        val tib = knownStages
            .filter { it.stageType != SleepStageType.OUT_OF_BED }
            .sumOf { it.durationMinutes }
        if (tib <= 0.0) return null to InsufficientDataReason.INVALID_INPUT

        val pct = (tst / tib) * 100.0
        return EfficiencyComputation(tst, tib, pct) to null
    }

    fun evaluateEfficiencyRatio(input: SleepEfficiencyInput): InsightEvaluation<SleepEfficiencyPayload> {
        val (comp, error) = computeEfficiency(input.session)
        if (comp == null) {
            val reason = error ?: InsufficientDataReason.INVALID_INPUT
            val detail = when (reason) {
                InsufficientDataReason.EXCESSIVE_UNKNOWN_STAGES ->
                    "Unknown sleep stages exceed 20% of the session; efficiency cannot be computed reliably."
                InsufficientDataReason.MISSING_STAGES ->
                    "Sleep session lacks known stage intervals required for sleep efficiency."
                else -> "Sleep session timing is invalid for efficiency calculation."
            }
            return InsightEvaluation.InsufficientData(
                ruleId = EFFICIENCY_RATIO_ID,
                reason = reason,
                detail = detail,
                citationIds = EFFICIENCY_CITATIONS,
                baselineWindow = input.window,
            )
        }

        val band = when {
            comp.efficiencyPct >= 85.0 -> SleepEfficiencyBand.GOOD_CONTINUITY
            comp.efficiencyPct >= 75.0 -> SleepEfficiencyBand.INTERMEDIATE
            else -> SleepEfficiencyBand.LOWER_CONTINUITY
        }
        val youngAdultCaveat = input.profile.ageYears != null && input.profile.ageYears in 18..25

        val historicalSeries = input.historicalSessions.mapNotNull { s ->
            computeEfficiency(s).first?.let { s.date to it.efficiencyPct }
        }
        val baselineStats = BaselineCalculators.computeRollingStats(
            samples = historicalSeries,
            referenceDate = input.session.date,
            window = input.window,
        )

        val payload = SleepEfficiencyPayload(
            efficiencyPct = comp.efficiencyPct,
            totalSleepMin = comp.totalSleepMin,
            timeInBedMin = comp.timeInBedMin,
            band = band,
            youngAdultCaveat = youngAdultCaveat,
            baselineAvgEfficiencyPct = baselineStats?.mean,
        )
        val youngAdultSuffix = if (youngAdultCaveat && comp.efficiencyPct <= 64.0) {
            " (young-adult 18–25y reference notes ≤64% lower continuity)"
        } else {
            ""
        }
        val summary = "Sleep efficiency: ${DisplayFormat.int(comp.efficiencyPct)}% " +
            "(${DisplayFormat.int(comp.totalSleepMin)}/${DisplayFormat.int(comp.timeInBedMin)} min) — " +
            "${band.label}$youngAdultSuffix. NSF continuity reference; wearable wake detection differs from lab polysomnography."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = EFFICIENCY_RATIO_ID,
                summaryText = summary,
                citationIds = EFFICIENCY_CITATIONS,
                baselineWindow = input.window,
            ),
            payload = payload,
        )
    }

    // --- Rule #7: sleep.stages_personal_baseline ---

    data class SleepStagesInput(
        val session: SleepSessionData,
        val historicalSessions: List<SleepSessionData>,
        val window: BaselineWindow = BaselineWindows.W30_MIN14,
    )

    @Serializable
    data class StageBaselineDeltas(
        val lightDeltaMin: Double,
        val lightSdMin: Double,
        val deepDeltaMin: Double,
        val deepSdMin: Double,
        val remDeltaMin: Double,
        val remSdMin: Double,
    )

    @Serializable
    data class SleepStagesPayload(
        val lightMin: Double,
        val lightPct: Double,
        val deepMin: Double,
        val deepPct: Double,
        val remMin: Double,
        val remPct: Double,
        val baselineDeltas: StageBaselineDeltas?,
        val wearableCaveat: String = WEARABLE_STAGE_CAVEAT,
    )

    private data class StageBreakdown(val light: Double, val deep: Double, val rem: Double, val tst: Double)

    private fun extractStages(session: SleepSessionData): StageBreakdown? {
        val valid = session.stages.filter { it.durationMinutes.isFinite() && it.durationMinutes >= 0.0 }
        val light = valid.filter { it.stageType == SleepStageType.LIGHT }.sumOf { it.durationMinutes }
        val deep = valid.filter { it.stageType == SleepStageType.DEEP }.sumOf { it.durationMinutes }
        val rem = valid.filter { it.stageType == SleepStageType.REM }.sumOf { it.durationMinutes }
        val sleeping = valid.filter { it.stageType == SleepStageType.SLEEPING }.sumOf { it.durationMinutes }
        if (light == 0.0 && deep == 0.0 && rem == 0.0) return null
        val tst = light + deep + rem + sleeping
        if (tst <= 0.0) return null
        return StageBreakdown(light = light, deep = deep, rem = rem, tst = tst)
    }

    fun evaluateStagesPersonalBaseline(input: SleepStagesInput): InsightEvaluation<SleepStagesPayload> {
        val latest = extractStages(input.session)
            ?: return InsightEvaluation.InsufficientData(
                ruleId = STAGES_PERSONAL_BASELINE_ID,
                reason = InsufficientDataReason.MISSING_STAGES,
                detail = "Sleep session lacks LIGHT/DEEP/REM stage breakdown.",
                citationIds = STAGES_CITATIONS,
                baselineWindow = input.window,
            )

        val lightPct = (latest.light / latest.tst) * 100.0
        val deepPct = (latest.deep / latest.tst) * 100.0
        val remPct = (latest.rem / latest.tst) * 100.0

        val datedBreakdowns = input.historicalSessions.mapNotNull { s ->
            extractStages(s)?.let { s.date to it }
        }
        val lightStats = BaselineCalculators.computeRollingStats(
            datedBreakdowns.map { it.first to it.second.light },
            input.session.date,
            input.window,
        )
        val deepStats = BaselineCalculators.computeRollingStats(
            datedBreakdowns.map { it.first to it.second.deep },
            input.session.date,
            input.window,
        )
        val remStats = BaselineCalculators.computeRollingStats(
            datedBreakdowns.map { it.first to it.second.rem },
            input.session.date,
            input.window,
        )

        if (lightStats == null || deepStats == null || remStats == null) {
            val partial = SleepStagesPayload(
                lightMin = latest.light,
                lightPct = lightPct,
                deepMin = latest.deep,
                deepPct = deepPct,
                remMin = latest.rem,
                remPct = remPct,
                baselineDeltas = null,
                wearableCaveat = WEARABLE_STAGE_CAVEAT,
            )
            return InsightEvaluation.InsufficientData(
                ruleId = STAGES_PERSONAL_BASELINE_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Stages — Light: ${DisplayFormat.int(latest.light)}m (${DisplayFormat.int(lightPct)}%), " +
                    "Deep: ${DisplayFormat.int(latest.deep)}m (${DisplayFormat.int(deepPct)}%), " +
                    "REM: ${DisplayFormat.int(latest.rem)}m (${DisplayFormat.int(remPct)}%). " +
                    "Deltas vs 30d avg: N/A. Wearable estimate caveat ($WEARABLE_STAGE_CAVEAT); no pass/fail cutoff.",
                citationIds = STAGES_CITATIONS,
                baselineWindow = input.window,
                partialPayload = partial,
            )
        }

        val deltas = StageBaselineDeltas(
            lightDeltaMin = latest.light - lightStats.mean,
            lightSdMin = lightStats.sampleSd,
            deepDeltaMin = latest.deep - deepStats.mean,
            deepSdMin = deepStats.sampleSd,
            remDeltaMin = latest.rem - remStats.mean,
            remSdMin = remStats.sampleSd,
        )
        val deltaText = "Light ${DisplayFormat.signedInt(deltas.lightDeltaMin)}m, " +
            "Deep ${DisplayFormat.signedInt(deltas.deepDeltaMin)}m, " +
            "REM ${DisplayFormat.signedInt(deltas.remDeltaMin)}m"
        val payload = SleepStagesPayload(
            lightMin = latest.light,
            lightPct = lightPct,
            deepMin = latest.deep,
            deepPct = deepPct,
            remMin = latest.rem,
            remPct = remPct,
            baselineDeltas = deltas,
            wearableCaveat = WEARABLE_STAGE_CAVEAT,
        )
        val summary = "Stages — Light: ${DisplayFormat.int(latest.light)}m (${DisplayFormat.int(lightPct)}%), " +
            "Deep: ${DisplayFormat.int(latest.deep)}m (${DisplayFormat.int(deepPct)}%), " +
            "REM: ${DisplayFormat.int(latest.rem)}m (${DisplayFormat.int(remPct)}%). " +
            "Deltas vs 30d avg: $deltaText. Wearable estimate caveat ($WEARABLE_STAGE_CAVEAT); no pass/fail cutoff."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = STAGES_PERSONAL_BASELINE_ID,
                summaryText = summary,
                citationIds = STAGES_CITATIONS,
                baselineWindow = input.window,
            ),
            payload = payload,
        )
    }

    // --- Rule #8: sleep.regularity_index ---

    data class SleepRegularityInput(
        val sessions: List<SleepSessionData>,
        val referenceDate: LocalDate,
        val fallbackZoneOffset: ZoneOffset = ZoneOffset.UTC,
        val window: BaselineWindow = BaselineWindows.W7_MIN5,
    )

    @Serializable
    data class SleepRegularityPayload(
        /** Exact Phillips/Windred closed-form SRI in raw `[-100, 100]`. */
        val sriScore: Double,
        /** Optional non-negative UI bar clamp in `[0, 100]`. */
        val sriClamped: Double,
        val midpointSdMin: Double,
        val bedtimeSdMin: Double,
        val wakeSdMin: Double,
        val consecutiveDayPairs: Int,
    )

    /**
     * Exact Phillips/Windred closed-form Sleep Regularity Index over consecutive 24h local-clock days:
     * `SRI = -100 + (200 / (M * P)) * sum_{p=1..P} sum_{j=0..M-1} delta(s_{p,j}, s_{p+1,j})`
     * where `M = 1440` (1-minute epochs) and `P` is the count of consecutive day pairs (`N - 1` when contiguous).
     */
    fun evaluateRegularityIndex(input: SleepRegularityInput): InsightEvaluation<SleepRegularityPayload> {
        val startDay = input.referenceDate.minusDays((input.window.dayCount - 1).toLong())
        val validSessions = input.sessions.filter { it.endTime.isAfter(it.startTime) }
        if (validSessions.isEmpty()) {
            return InsightEvaluation.InsufficientData(
                ruleId = REGULARITY_INDEX_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No sleep sessions available to compute Sleep Regularity Index.",
                citationIds = REGULARITY_CITATIONS,
                baselineWindow = input.window,
            )
        }

        // Build per-local-day 1440-minute sleep bitmaps (false = awake, true = asleep)
        val epochMap = mutableMapOf<LocalDate, BooleanArray>()
        val bedOffsets = mutableListOf<Double>()
        val wakeOffsets = mutableListOf<Double>()
        val midOffsets = mutableListOf<Double>()

        for (session in validSessions) {
            val startOffset = session.startZoneOffset ?: input.fallbackZoneOffset
            val endOffset = session.endZoneOffset ?: input.fallbackZoneOffset
            val localStart = session.startTime.atOffset(startOffset).toLocalDateTime()
            val localEnd = session.endTime.atOffset(endOffset).toLocalDateTime()

            // Record primary session timing SD relative to anchor noon
            val inDateWindow = !session.date.isBefore(startDay) && !session.date.isAfter(input.referenceDate)
            if (inDateWindow) {
                val anchorDate = if (localStart.hour >= 12) localStart.toLocalDate() else localStart.toLocalDate().minusDays(1)
                val anchorNoon = anchorDate.atTime(12, 0)
                val bedMin = Duration.between(anchorNoon, localStart).toMinutes().toDouble()
                val wakeMin = Duration.between(anchorNoon, localEnd).toMinutes().toDouble()
                bedOffsets.add(bedMin)
                wakeOffsets.add(wakeMin)
                midOffsets.add((bedMin + wakeMin) / 2.0)
            }

            // Fill 1-minute epochs from session stages (if timestamped) or full interval
            val timestampedStages = session.stages.filter { it.startTime != null && it.endTime != null && it.endTime.isAfter(it.startTime) }
            if (timestampedStages.isNotEmpty()) {
                for (stage in timestampedStages) {
                    val isSleep = stage.stageType == SleepStageType.LIGHT ||
                        stage.stageType == SleepStageType.DEEP ||
                        stage.stageType == SleepStageType.REM ||
                        stage.stageType == SleepStageType.SLEEPING
                    if (!isSleep) continue
                    val sStart = stage.startTime!!.atOffset(startOffset).toLocalDateTime()
                    val sEnd = stage.endTime!!.atOffset(endOffset).toLocalDateTime()
                    markSleepEpochs(epochMap, sStart, sEnd, startDay, input.referenceDate)
                }
            } else {
                markSleepEpochs(epochMap, localStart, localEnd, startDay, input.referenceDate)
            }
        }

        val activeDates = epochMap.keys.sorted()
        var pairCount = 0
        var matches = 0L
        for (i in 0 until activeDates.size - 1) {
            val d1 = activeDates[i]
            val d2 = activeDates[i + 1]
            if (d1.plusDays(1) == d2) {
                val a1 = epochMap[d1]!!
                val a2 = epochMap[d2]!!
                for (j in 0 until MINUTES_PER_DAY) {
                    if (a1[j] == a2[j]) matches++
                }
                pairCount++
            }
        }

        if (pairCount < input.window.minimumSamples) {
            return InsightEvaluation.InsufficientData(
                ruleId = REGULARITY_INDEX_ID,
                reason = InsufficientDataReason.INSUFFICIENT_BASELINE,
                detail = "Only $pairCount consecutive night pair(s) available (minimum ${input.window.minimumSamples} required).",
                citationIds = REGULARITY_CITATIONS,
                baselineWindow = input.window,
            )
        }

        val sri = -100.0 + (200.0 * matches.toDouble()) / (MINUTES_PER_DAY.toDouble() * pairCount.toDouble())
        val sriClamped = sri.coerceIn(0.0, 100.0)
        val bedSd = BaselineCalculators.computeStats(bedOffsets, 1)?.sampleSd ?: 0.0
        val wakeSd = BaselineCalculators.computeStats(wakeOffsets, 1)?.sampleSd ?: 0.0
        val midSd = BaselineCalculators.computeStats(midOffsets, 1)?.sampleSd ?: 0.0

        val payload = SleepRegularityPayload(
            sriScore = sri,
            sriClamped = sriClamped,
            midpointSdMin = midSd,
            bedtimeSdMin = bedSd,
            wakeSdMin = wakeSd,
            consecutiveDayPairs = pairCount,
        )
        val summary = "Sleep Regularity Index: ${DisplayFormat.dec1(sri)} (raw [-100, 100]); " +
            "SD — midpoint ${DisplayFormat.int(midSd)}m, bedtime ${DisplayFormat.int(bedSd)}m, " +
            "wake ${DisplayFormat.int(wakeSd)}m. Personal consistency trend; not a diagnosis."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = REGULARITY_INDEX_ID,
                summaryText = summary,
                citationIds = REGULARITY_CITATIONS,
                baselineWindow = input.window,
            ),
            payload = payload,
        )
    }

    private fun markSleepEpochs(
        epochMap: MutableMap<LocalDate, BooleanArray>,
        localStart: java.time.LocalDateTime,
        localEnd: java.time.LocalDateTime,
        windowStart: LocalDate,
        windowEnd: LocalDate,
    ) {
        var day = localStart.toLocalDate()
        val endDay = localEnd.toLocalDate()
        while (!day.isAfter(endDay)) {
            if (!day.isBefore(windowStart) && !day.isAfter(windowEnd)) {
                val dayStart = day.atStartOfDay()
                val dayEnd = day.plusDays(1).atStartOfDay()
                val clipStart = if (localStart.isAfter(dayStart)) localStart else dayStart
                val clipEnd = if (localEnd.isBefore(dayEnd)) localEnd else dayEnd
                val startMinute = Duration.between(dayStart, clipStart).toMinutes().toInt().coerceIn(0, MINUTES_PER_DAY)
                val endMinute = Duration.between(dayStart, clipEnd).toMinutes().toInt().coerceIn(0, MINUTES_PER_DAY)
                if (endMinute > startMinute) {
                    val arr = epochMap.getOrPut(day) { BooleanArray(MINUTES_PER_DAY) }
                    for (m in startMinute until endMinute) {
                        arr[m] = true
                    }
                }
            }
            day = day.plusDays(1)
        }
    }

    // --- Rule #9: sleep.mindfulness_weekly_context ---

    data class MindfulnessSessionData(
        val date: LocalDate,
        val durationMinutes: Double,
    )

    data class MindfulnessWeeklyInput(
        val sessions: List<MindfulnessSessionData>,
        val referenceDate: LocalDate,
        val featureAvailable: Boolean = true,
        val permissionGranted: Boolean = true,
    )

    @Serializable
    data class MindfulnessWeeklyPayload(
        val sessionCount: Int,
        val totalMinutes: Double,
    )

    fun evaluateMindfulnessWeekly(input: MindfulnessWeeklyInput): InsightEvaluation<MindfulnessWeeklyPayload> {
        val window = BaselineWindows.W7_MIN1
        if (!input.featureAvailable) {
            return InsightEvaluation.InsufficientData(
                ruleId = MINDFULNESS_WEEKLY_CONTEXT_ID,
                reason = InsufficientDataReason.FEATURE_UNAVAILABLE,
                detail = "Mindfulness sessions feature is unavailable on this device.",
                citationIds = MINDFULNESS_CITATIONS,
                baselineWindow = window,
            )
        }
        if (!input.permissionGranted) {
            return InsightEvaluation.InsufficientData(
                ruleId = MINDFULNESS_WEEKLY_CONTEXT_ID,
                reason = InsufficientDataReason.PERMISSION_DENIED,
                detail = "Mindfulness session permission is not granted.",
                citationIds = MINDFULNESS_CITATIONS,
                baselineWindow = window,
            )
        }
        val start = input.referenceDate.minusDays(6)
        val inWindow = input.sessions.filter {
            !it.date.isBefore(start) && !it.date.isAfter(input.referenceDate) &&
                it.durationMinutes.isFinite() && it.durationMinutes > 0.0
        }
        // Neutral 0-session emission is intentional (never InsufficientData for 0 sessions).
        val count = inWindow.size
        val totalMin = inWindow.sumOf { it.durationMinutes }
        val payload = MindfulnessWeeklyPayload(sessionCount = count, totalMinutes = totalMin)
        val summary = "Past 7 days: $count mindfulness sessions (${DisplayFormat.int(totalMin)} min). " +
            "Descriptive context alongside sleep; not a substitute for clinical sleep care."
        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = MINDFULNESS_WEEKLY_CONTEXT_ID,
                summaryText = summary,
                citationIds = MINDFULNESS_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }
}
