package io.github.dasavarambharadwaj.healthplusplus.insights.rules

import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineCalculators
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindow
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.CitationId
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitationCatalog
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Epic 12 (`E12`) extended open-science recovery, workload bookkeeping, sleep health, and
 * opt-in rough estimate rules (`INV-1`–`INV-4`). Pure Kotlin/JVM with zero Android imports.
 */
object ExtendedOpenScienceRules {

    // Rule IDs (8 new rules -> 41 total registered in InsightCatalogRegistry)
    val NOCTURNAL_HR_DIP_ID = InsightRuleId("recovery.nocturnal_hr_dip")
    val HR_RECOVERY_1MIN_TREND_ID = InsightRuleId("workouts.hr_recovery_1min_trend")
    val RU_SATED_CHECK_ID = InsightRuleId("sleep.ru_sated_check")
    val BANISTER_TRIMP_LOAD_ID = InsightRuleId("workouts.banister_trimp_load")
    val FITNESS_FATIGUE_FORM_ID = InsightRuleId("workouts.fitness_fatigue_form")
    val FOSTER_MONOTONY_STRAIN_ID = InsightRuleId("workouts.foster_monotony_strain")
    val HUNT_FITNESS_AGE_ESTIMATE_ID = InsightRuleId("cardio.hunt_fitness_age_estimate")
    val UTH_VO2MAX_RATIO_ESTIMATE_ID = InsightRuleId("cardio.uth_vo2max_ratio_estimate")

    // Citations (all verified DOIs in InstitutionalCitationCatalog)
    val NOCTURNAL_HR_DIP_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.BEN_DOV_HR_DIP_2007,
        InstitutionalCitationCatalog.QUER_RHR_2020,
    )
    val HR_RECOVERY_1MIN_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.COLE_HRR_1999,
    )
    val RU_SATED_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.BUYSSE_SATED_2014,
        InstitutionalCitationCatalog.NSF_QUALITY_2017,
        InstitutionalCitationCatalog.NSF_REGULARITY_2023,
    )
    val BANISTER_TRIMP_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.MORTON_BANISTER_1990,
        InstitutionalCitationCatalog.HELLARD_BANISTER_2006,
    )
    val FITNESS_FATIGUE_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.MORTON_BANISTER_1990,
        InstitutionalCitationCatalog.HELLARD_BANISTER_2006,
    )
    val FOSTER_MONOTONY_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.FOSTER_MONOTONY_1998,
        InstitutionalCitationCatalog.FOSTER_SRPE_2001,
    )
    val HUNT_FITNESS_AGE_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.NES_HUNT_2011,
        InstitutionalCitationCatalog.FRIEND_2022,
    )
    val UTH_VO2MAX_CITATIONS: List<CitationId> = listOf(
        InstitutionalCitationCatalog.UTH_VO2MAX_2004,
        InstitutionalCitationCatalog.TANAKA_HRMAX_2001,
    )

    // ---------------------------------------------------------------------------------------------
    // 1. Overnight HR Dip (recovery.nocturnal_hr_dip) — E12-REQ-01
    // ---------------------------------------------------------------------------------------------

    data class DailyHrDipSample(
        val dateIso: String,
        val sleepAvgBpm: Double?,
        val awakeAvgBpm: Double?,
        val sleepSampleMinutes: Int,
        val awakeSampleMinutes: Int,
    )

    data class NocturnalHrDipInput(
        val dailySamples: List<DailyHrDipSample>,
        val minSleepMinutes: Int = 60,
        val minAwakeMinutes: Int = 60,
    )

    @Serializable
    data class NocturnalHrDipPoint(
        val dateIso: String,
        val sleepAvgBpm: Double,
        val awakeAvgBpm: Double,
        val dipBpm: Double,
        val dipPct: Double,
    )

    @Serializable
    data class NocturnalHrDipPayload(
        val latest: NocturnalHrDipPoint,
        val avg7dDipPct: Double?,
        val baseline30dDipPct: Double?,
        val baselineSampleCount: Int,
        val points: List<NocturnalHrDipPoint>,
    )

    fun evaluateNocturnalHrDip(
        input: NocturnalHrDipInput,
    ): InsightEvaluation<NocturnalHrDipPayload> {
        val window = BaselineWindow(dayCount = 30, minimumSamples = 7)
        val valid = input.dailySamples
            .sortedBy { it.dateIso }
            .mapNotNull { s ->
                val sleep = s.sleepAvgBpm
                val awake = s.awakeAvgBpm
                if (sleep == null || awake == null || !sleep.isFinite() || !awake.isFinite() ||
                    sleep <= 0.0 || awake <= 0.0 ||
                    s.sleepSampleMinutes < input.minSleepMinutes ||
                    s.awakeSampleMinutes < input.minAwakeMinutes
                ) {
                    null
                } else {
                    val dipBpm = awake - sleep
                    val dipPct = (dipBpm / awake) * 100.0
                    NocturnalHrDipPoint(
                        dateIso = s.dateIso,
                        sleepAvgBpm = sleep,
                        awakeAvgBpm = awake,
                        dipBpm = dipBpm,
                        dipPct = dipPct,
                    )
                }
            }

        if (valid.isEmpty()) {
            return InsightEvaluation.InsufficientData(
                ruleId = NOCTURNAL_HR_DIP_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "Need at least ${input.minSleepMinutes} min of sleeping HR and ${input.minAwakeMinutes} min of awake HR to compute overnight HR dip.",
                citationIds = NOCTURNAL_HR_DIP_CITATIONS,
                baselineWindow = window,
            )
        }

        val latest = valid.last()
        val last7 = valid.takeLast(7).map { it.dipPct }
        val avg7 = if (last7.size >= 3) last7.average() else null
        val stats30 = BaselineCalculators.computeStats(valid.takeLast(30).map { it.dipPct }, window.minimumSamples)

        val payload = NocturnalHrDipPayload(
            latest = latest,
            avg7dDipPct = avg7,
            baseline30dDipPct = stats30?.mean,
            baselineSampleCount = valid.takeLast(30).size,
            points = valid,
        )
        val baselineText = stats30?.let {
            " (30d avg ${DisplayFormat.dec1(it.mean)}%)"
        } ?: " (building 30d baseline: ${valid.size}/7 nights)"
        val summary = "Overnight HR dip: ${DisplayFormat.dec1(latest.dipPct)}% " +
            "(${latest.awakeAvgBpm.roundToInt()} → ${latest.sleepAvgBpm.roundToInt()} bpm, " +
            "${DisplayFormat.dec1(latest.dipBpm)} bpm drop)$baselineText. " +
            "Personal autonomic trend; optical wrist sensors agree closely with ECG while still asleep. Not a diagnosis."

        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = NOCTURNAL_HR_DIP_ID,
                summaryText = summary,
                citationIds = NOCTURNAL_HR_DIP_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 2. Post-workout 1-min HR Recovery trend (workouts.hr_recovery_1min_trend) — E12-REQ-02
    // ---------------------------------------------------------------------------------------------

    data class HrSamplePoint(
        val epochMs: Long,
        val bpm: Double,
    )

    data class HrRecoveryInput(
        val workoutId: String,
        val endEpochMs: Long,
        val peakBpm: Double?,
        val postWorkoutSamples: List<HrSamplePoint>,
        val priorDropBpms: List<Double> = emptyList(),
    )

    @Serializable
    data class HrRecoveryPayload(
        val workoutId: String,
        val peakBpm: Double,
        val post1MinBpm: Double,
        val dropBpm: Double,
        val sampleGapSeconds: Int,
        val personalBaselineDropBpm: Double?,
        val baselineCount: Int,
    )

    fun evaluateHrRecovery1Min(
        input: HrRecoveryInput,
    ): InsightEvaluation<HrRecoveryPayload> {
        val window = BaselineWindow(dayCount = 30, minimumSamples = 3)
        val peak = input.peakBpm
        if (peak == null || !peak.isFinite() || peak <= 0.0) {
            return InsightEvaluation.InsufficientData(
                ruleId = HR_RECOVERY_1MIN_TREND_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No peak heart rate recorded during this workout.",
                citationIds = HR_RECOVERY_1MIN_CITATIONS,
                baselineWindow = window,
            )
        }

        val targetMs = input.endEpochMs + 60_000L
        val minMs = input.endEpochMs + 45_000L
        val maxMs = input.endEpochMs + 75_000L
        val candidate = input.postWorkoutSamples
            .filter { it.bpm.isFinite() && it.bpm > 0.0 && it.epochMs in minMs..maxMs }
            .minByOrNull { abs(it.epochMs - targetMs) }
            ?: return InsightEvaluation.InsufficientData(
                ruleId = HR_RECOVERY_1MIN_TREND_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No HR sample captured 45–75s after workout end. Keep wearing the device and stand still for 1 min post-workout for cleaner readings.",
                citationIds = HR_RECOVERY_1MIN_CITATIONS,
                baselineWindow = window,
            )

        val drop = peak - candidate.bpm
        val gapSec = (abs(candidate.epochMs - targetMs) / 1000L).toInt()
        val validPrior = input.priorDropBpms.filter { it.isFinite() }
        val stats = BaselineCalculators.computeStats(validPrior, window.minimumSamples)

        val payload = HrRecoveryPayload(
            workoutId = input.workoutId,
            peakBpm = peak,
            post1MinBpm = candidate.bpm,
            dropBpm = drop,
            sampleGapSeconds = gapSec,
            personalBaselineDropBpm = stats?.mean,
            baselineCount = validPrior.size,
        )
        val baseNote = stats?.let { " (personal avg ${it.mean.roundToInt()} bpm)" }.orEmpty()
        val summary = "1-min HR recovery: ${drop.roundToInt()} bpm drop " +
            "(${peak.roundToInt()} → ${candidate.bpm.roundToInt()} bpm)$baseNote. " +
            "Personal trend only — wrist PPG lags with sweat/motion (stand still 1 min after finishing). No diagnostic pass/fail threshold is applied."

        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = HR_RECOVERY_1MIN_TREND_ID,
                summaryText = summary,
                citationIds = HR_RECOVERY_1MIN_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 3. Ru-SATED 6-Pillar Sleep Health Check (sleep.ru_sated_check) — E12-REQ-03
    // ---------------------------------------------------------------------------------------------

    @Serializable
    enum class RuSatedPillarKey {
        REGULARITY,
        SATISFACTION,
        ALERTNESS,
        TIMING,
        EFFICIENCY,
        DURATION,
    }

    @Serializable
    data class RuSatedPillarResult(
        val key: RuSatedPillarKey,
        val label: String,
        val score: Int?, // 0 = Rarely/Never, 1 = Sometimes, 2 = Usually/Always
        val detail: String,
        val isSubjective: Boolean,
    )

    data class RuSatedInput(
        val dateIso: String,
        val midpointSdMinutes: Double?,
        val sleepMidpointHourLocal: Double?,
        val efficiencyPct: Double?,
        val durationMinutes: Double?,
        val satisfactionRating: Int? = null,
        val alertnessRating: Int? = null,
    )

    @Serializable
    data class RuSatedPayload(
        val dateIso: String,
        val pillars: List<RuSatedPillarResult>,
        val objectiveScore: Int,
        val objectiveAvailableCount: Int,
        val objectiveMax: Int,
        val subjectiveAvailableCount: Int,
        val totalScore: Int?,
        val totalMax: Int,
    )

    fun evaluateRuSatedCheck(input: RuSatedInput): InsightEvaluation<RuSatedPayload> {
        val regScore = input.midpointSdMinutes?.takeIf { it.isFinite() && it >= 0.0 }?.let {
            when {
                it < 30.0 -> 2
                it <= 60.0 -> 1
                else -> 0
            }
        }
        val timingScore = input.sleepMidpointHourLocal?.takeIf { it.isFinite() }?.let { raw ->
            val h = ((raw % 24.0) + 24.0) % 24.0
            when {
                h in 2.0..4.0 -> 2
                h in 1.0..5.0 -> 1
                else -> 0
            }
        }
        val effScore = input.efficiencyPct?.takeIf { it.isFinite() && it in 0.0..100.0 }?.let {
            when {
                it >= 85.0 -> 2
                it >= 75.0 -> 1
                else -> 0
            }
        }
        val durScore = input.durationMinutes?.takeIf { it.isFinite() && it >= 0.0 }?.let {
            when {
                it in 420.0..540.0 -> 2
                it in 360.0..600.0 -> 1
                else -> 0
            }
        }
        val satScore = input.satisfactionRating?.takeIf { it in 0..2 }
        val alertScore = input.alertnessRating?.takeIf { it in 0..2 }

        val pillars = listOf(
            RuSatedPillarResult(
                key = RuSatedPillarKey.REGULARITY,
                label = "Regularity",
                score = regScore,
                detail = input.midpointSdMinutes?.let { "Midpoint SD ${it.roundToInt()} min" } ?: "Need ≥5 nights",
                isSubjective = false,
            ),
            RuSatedPillarResult(
                key = RuSatedPillarKey.SATISFACTION,
                label = "Satisfaction",
                score = satScore,
                detail = ratingLabel(satScore, "Tap to rate sleep"),
                isSubjective = true,
            ),
            RuSatedPillarResult(
                key = RuSatedPillarKey.ALERTNESS,
                label = "Alertness",
                score = alertScore,
                detail = ratingLabel(alertScore, "Tap to rate alertness"),
                isSubjective = true,
            ),
            RuSatedPillarResult(
                key = RuSatedPillarKey.TIMING,
                label = "Timing",
                score = timingScore,
                detail = input.sleepMidpointHourLocal?.let { formatHourMinute(it) } ?: "No sleep window",
                isSubjective = false,
            ),
            RuSatedPillarResult(
                key = RuSatedPillarKey.EFFICIENCY,
                label = "Efficiency",
                score = effScore,
                detail = input.efficiencyPct?.let { "${it.roundToInt()}% asleep in bed" } ?: "No stages",
                isSubjective = false,
            ),
            RuSatedPillarResult(
                key = RuSatedPillarKey.DURATION,
                label = "Duration",
                score = durScore,
                detail = input.durationMinutes?.let { "${DisplayFormat.dec1(it / 60.0)} h" } ?: "No sleep record",
                isSubjective = false,
            ),
        )

        val objectiveScores = pillars.filter { !it.isSubjective }.mapNotNull { it.score }
        val subjectiveScores = pillars.filter { it.isSubjective }.mapNotNull { it.score }
        if (objectiveScores.isEmpty() && subjectiveScores.isEmpty()) {
            return InsightEvaluation.InsufficientData(
                ruleId = RU_SATED_CHECK_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No sleep sessions or self-ratings recorded for ${input.dateIso}.",
                citationIds = RU_SATED_CITATIONS,
            )
        }

        val objSum = objectiveScores.sum()
        val objMax = objectiveScores.size * 2
        val totalScore = if (objectiveScores.size == 4 && subjectiveScores.size == 2) {
            objSum + subjectiveScores.sum()
        } else {
            null
        }
        val payload = RuSatedPayload(
            dateIso = input.dateIso,
            pillars = pillars,
            objectiveScore = objSum,
            objectiveAvailableCount = objectiveScores.size,
            objectiveMax = objMax,
            subjectiveAvailableCount = subjectiveScores.size,
            totalScore = totalScore,
            totalMax = 12,
        )
        val summary = if (totalScore != null) {
            "Ru-SATED check: $totalScore/12 across 6 pillars (4 objective + 2 local self-ratings). " +
                "Adapted from Buysse (2014) questionnaire with wrist-sensor caveat — not a diagnostic Sleep Score."
        } else {
            "Ru-SATED check: $objSum/$objMax across ${objectiveScores.size} objective pillars " +
                "(${subjectiveScores.size}/2 self-ratings logged). Tap Satisfaction & Alertness locally to complete all 6 pillars."
        }

        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = RU_SATED_CHECK_ID,
                summaryText = summary,
                citationIds = RU_SATED_CITATIONS,
            ),
            payload = payload,
        )
    }

    private fun ratingLabel(score: Int?, empty: String): String = when (score) {
        0 -> "Rarely / Never"
        1 -> "Sometimes"
        2 -> "Usually / Always"
        else -> empty
    }

    private fun formatHourMinute(hourRaw: Double): String {
        val hNorm = ((hourRaw % 24.0) + 24.0) % 24.0
        val totalMin = (hNorm * 60.0).roundToInt() % (24 * 60)
        val h = totalMin / 60
        val m = totalMin % 60
        val ampm = if (h < 12) "AM" else "PM"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return "Midpoint $h12:${m.toString().padStart(2, '0')} $ampm"
    }

    // ---------------------------------------------------------------------------------------------
    // 4. Banister TRIMP Cardio Load (workouts.banister_trimp_load) — E12-REQ-04
    // ---------------------------------------------------------------------------------------------

    data class HrDurationSegment(
        val durationMinutes: Double,
        val bpm: Double,
    )

    data class BanisterTrimpInput(
        val workoutId: String,
        val segments: List<HrDurationSegment>,
        val hrRestBpm: Double?,
        val hrMaxBpm: Double?,
        val biologicalSex: BiologicalSex? = null,
    )

    @Serializable
    data class BanisterTrimpPayload(
        val workoutId: String,
        val trimp: Double,
        val totalMinutes: Double,
        val meanHrrFraction: Double,
        val coefficientA: Double,
        val coefficientB: Double,
        val constantsLabel: String,
    )

    fun evaluateBanisterTrimp(input: BanisterTrimpInput): InsightEvaluation<BanisterTrimpPayload> {
        val hrRest = input.hrRestBpm
        val hrMax = input.hrMaxBpm
        if (hrRest == null || hrMax == null || !hrRest.isFinite() || !hrMax.isFinite() || hrMax <= hrRest) {
            return InsightEvaluation.InsufficientData(
                ruleId = BANISTER_TRIMP_LOAD_ID,
                reason = InsufficientDataReason.MISSING_DEMOGRAPHICS,
                detail = "Need resting HR and HRmax (set age or measured HRmax in You) to compute Banister TRIMP.",
                citationIds = BANISTER_TRIMP_CITATIONS,
            )
        }
        val valid = input.segments.filter {
            it.durationMinutes.isFinite() && it.durationMinutes > 0.0 && it.bpm.isFinite() && it.bpm > 0.0
        }
        if (valid.isEmpty()) {
            return InsightEvaluation.InsufficientData(
                ruleId = BANISTER_TRIMP_LOAD_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No heart-rate samples recorded during this workout.",
                citationIds = BANISTER_TRIMP_CITATIONS,
            )
        }

        val (a, b, label) = when (input.biologicalSex) {
            BiologicalSex.FEMALE -> Triple(0.86, 1.67, "female (0.86 / 1.67)")
            BiologicalSex.MALE -> Triple(0.64, 1.92, "male (0.64 / 1.92)")
            null -> Triple(0.64, 1.92, "standard (0.64 / 1.92)")
        }

        var trimp = 0.0
        var totalMin = 0.0
        var weightedHrr = 0.0
        for (seg in valid) {
            val hrr = ((seg.bpm - hrRest) / (hrMax - hrRest)).coerceIn(0.0, 1.0)
            trimp += seg.durationMinutes * hrr * a * exp(b * hrr)
            totalMin += seg.durationMinutes
            weightedHrr += seg.durationMinutes * hrr
        }
        val meanHrr = if (totalMin > 0.0) weightedHrr / totalMin else 0.0
        val payload = BanisterTrimpPayload(
            workoutId = input.workoutId,
            trimp = trimp,
            totalMinutes = totalMin,
            meanHrrFraction = meanHrr,
            coefficientA = a,
            coefficientB = b,
            constantsLabel = label,
        )
        val summary = "Banister TRIMP: ${DisplayFormat.dec1(trimp)} (${DisplayFormat.dec1(totalMin)} min, $label). " +
            "Training load bookkeeping only — equates modalities and excludes life stress/sleep."

        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = BANISTER_TRIMP_LOAD_ID,
                summaryText = summary,
                citationIds = BANISTER_TRIMP_CITATIONS,
            ),
            payload = payload,
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 5. Fitness / Fatigue / Form CTL/ATL/TSB (workouts.fitness_fatigue_form) — E12-REQ-04
    // ---------------------------------------------------------------------------------------------

    data class DailyLoadEntry(
        val dateIso: String,
        val load: Double,
    )

    data class FitnessFatigueInput(
        val dailyLoads: List<DailyLoadEntry>,
        val tauCtlDays: Double = 42.0,
        val tauAtlDays: Double = 7.0,
    )

    @Serializable
    data class FitnessFatiguePoint(
        val dateIso: String,
        val load: Double,
        val ctl: Double,
        val atl: Double,
        val tsb: Double,
    )

    @Serializable
    data class FitnessFatiguePayload(
        val latest: FitnessFatiguePoint,
        val tauCtlDays: Double,
        val tauAtlDays: Double,
        val activeDays: Int,
        val series: List<FitnessFatiguePoint>,
    )

    fun evaluateFitnessFatigueForm(
        input: FitnessFatigueInput,
    ): InsightEvaluation<FitnessFatiguePayload> {
        require(input.tauCtlDays > 0.0 && input.tauAtlDays > 0.0) { "Time constants must be positive" }
        val sorted = input.dailyLoads
            .filter { it.load.isFinite() && it.load >= 0.0 }
            .sortedBy { it.dateIso }
        if (sorted.isEmpty() || sorted.all { it.load == 0.0 }) {
            return InsightEvaluation.InsufficientData(
                ruleId = FITNESS_FATIGUE_FORM_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No workout TRIMP loads available yet for CTL/ATL/TSB bookkeeping.",
                citationIds = FITNESS_FATIGUE_CITATIONS,
                baselineWindow = BaselineWindow(dayCount = input.tauCtlDays.roundToInt(), minimumSamples = 7),
            )
        }

        val kCtl = 1.0 - exp(-1.0 / input.tauCtlDays)
        val kAtl = 1.0 - exp(-1.0 / input.tauAtlDays)
        var ctl = 0.0
        var atl = 0.0
        val points = mutableListOf<FitnessFatiguePoint>()
        for (entry in sorted) {
            val tsb = ctl - atl
            ctl += kCtl * (entry.load - ctl)
            atl += kAtl * (entry.load - atl)
            points.add(
                FitnessFatiguePoint(
                    dateIso = entry.dateIso,
                    load = entry.load,
                    ctl = ctl,
                    atl = atl,
                    tsb = tsb,
                ),
            )
        }
        val latest = points.last()
        val activeDays = sorted.count { it.load > 0.0 }
        val payload = FitnessFatiguePayload(
            latest = latest,
            tauCtlDays = input.tauCtlDays,
            tauAtlDays = input.tauAtlDays,
            activeDays = activeDays,
            series = points,
        )
        val tsbSign = if (latest.tsb >= 0.0) "+" else ""
        val summary = "Training load bookkeeping (${input.tauCtlDays.roundToInt()}d/${input.tauAtlDays.roundToInt()}d): " +
            "CTL ${DisplayFormat.dec1(latest.ctl)}, ATL ${DisplayFormat.dec1(latest.atl)}, " +
            "TSB $tsbSign${DisplayFormat.dec1(latest.tsb)}. " +
            "Tracks workload ramps only — generic constants; does not predict injury or race readiness (Hellard et al., 2006)."

        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = FITNESS_FATIGUE_FORM_ID,
                summaryText = summary,
                citationIds = FITNESS_FATIGUE_CITATIONS,
                baselineWindow = BaselineWindow(dayCount = input.tauCtlDays.roundToInt(), minimumSamples = 7),
            ),
            payload = payload,
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 6. Foster Weekly Monotony & Strain (workouts.foster_monotony_strain) — E12-REQ-05
    // ---------------------------------------------------------------------------------------------

    data class FosterMonotonyInput(
        val dailyLoads7d: List<Double>,
        val sourceTag: String = "sRPE",
    )

    @Serializable
    data class FosterMonotonyPayload(
        val weeklyTotal: Double,
        val dailyMean: Double,
        val sampleSd: Double?,
        val monotony: Double?,
        val strain: Double?,
        val activeDays: Int,
        val sourceTag: String,
    )

    fun evaluateFosterMonotonyStrain(
        input: FosterMonotonyInput,
    ): InsightEvaluation<FosterMonotonyPayload> {
        val window = BaselineWindow(dayCount = 7, minimumSamples = 1)
        if (input.dailyLoads7d.size != 7 || input.dailyLoads7d.any { !it.isFinite() || it < 0.0 }) {
            return InsightEvaluation.InsufficientData(
                ruleId = FOSTER_MONOTONY_STRAIN_ID,
                reason = InsufficientDataReason.INVALID_INPUT,
                detail = "Foster monotony requires exactly 7 non-negative daily load entries.",
                citationIds = FOSTER_MONOTONY_CITATIONS,
                baselineWindow = window,
            )
        }
        val total = input.dailyLoads7d.sum()
        val mean = total / 7.0
        val activeDays = input.dailyLoads7d.count { it > 0.0 }
        if (total == 0.0) {
            return InsightEvaluation.InsufficientData(
                ruleId = FOSTER_MONOTONY_STRAIN_ID,
                reason = InsufficientDataReason.NO_DATA,
                detail = "No ${input.sourceTag} training load recorded in the past 7 days.",
                citationIds = FOSTER_MONOTONY_CITATIONS,
                baselineWindow = window,
                partialPayload = FosterMonotonyPayload(
                    weeklyTotal = 0.0,
                    dailyMean = 0.0,
                    sampleSd = 0.0,
                    monotony = null,
                    strain = null,
                    activeDays = 0,
                    sourceTag = input.sourceTag,
                ),
            )
        }

        val variance = input.dailyLoads7d.sumOf { (it - mean) * (it - mean) } / 6.0
        val sd = sqrt(variance)
        if (sd == 0.0) {
            return InsightEvaluation.InsufficientData(
                ruleId = FOSTER_MONOTONY_STRAIN_ID,
                reason = InsufficientDataReason.INVALID_INPUT,
                detail = "All 7 days had identical load (zero variance); monotony is mathematically undefined.",
                citationIds = FOSTER_MONOTONY_CITATIONS,
                baselineWindow = window,
                partialPayload = FosterMonotonyPayload(
                    weeklyTotal = total,
                    dailyMean = mean,
                    sampleSd = 0.0,
                    monotony = null,
                    strain = null,
                    activeDays = activeDays,
                    sourceTag = input.sourceTag,
                ),
            )
        }

        val monotony = mean / sd
        val strain = total * monotony
        val payload = FosterMonotonyPayload(
            weeklyTotal = total,
            dailyMean = mean,
            sampleSd = sd,
            monotony = monotony,
            strain = strain,
            activeDays = activeDays,
            sourceTag = input.sourceTag,
        )
        val summary = "Weekly variety check (${input.sourceTag}): monotony ${DisplayFormat.dec1(monotony)}, " +
            "strain ${strain.roundToInt()} (7d total ${total.roundToInt()}). " +
            "Descriptive load-distribution heuristic only — rest days skew variance and studies show mixed injury links."

        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = FOSTER_MONOTONY_STRAIN_ID,
                summaryText = summary,
                citationIds = FOSTER_MONOTONY_CITATIONS,
                baselineWindow = window,
            ),
            payload = payload,
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 7. HUNT Fitness Age rough estimate (cardio.hunt_fitness_age_estimate) — E12-REQ-07
    // ---------------------------------------------------------------------------------------------

    data class HuntFitnessAgeInput(
        val ageYears: Int?,
        val biologicalSex: BiologicalSex?,
        val waistCircumferenceCm: Double?,
        val rhrBpm: Double?,
        val huntActivityIndex: Double?, // 0..45 (freq * duration * intensity)
    )

    @Serializable
    data class HuntFitnessAgePayload(
        val estimatedVo2Peak: Double,
        val fitnessAgeYears: Int,
        val chronologicalAgeYears: Int,
        val ageDeltaYears: Int,
    )

    fun evaluateHuntFitnessAge(
        input: HuntFitnessAgeInput,
    ): InsightEvaluation<HuntFitnessAgePayload> {
        val age = input.ageYears
        val sex = input.biologicalSex
        val waist = input.waistCircumferenceCm
        val rhr = input.rhrBpm
        val pa = input.huntActivityIndex
        if (age == null || sex == null || waist == null || rhr == null || pa == null) {
            return InsightEvaluation.InsufficientData(
                ruleId = HUNT_FITNESS_AGE_ESTIMATE_ID,
                reason = InsufficientDataReason.MISSING_DEMOGRAPHICS,
                detail = "Needs age, sex, waist circumference (cm), resting HR, and HUNT activity score in You → Rough Estimates.",
                citationIds = HUNT_FITNESS_AGE_CITATIONS,
            )
        }
        if (age !in 20..79) {
            return InsightEvaluation.InsufficientData(
                ruleId = HUNT_FITNESS_AGE_ESTIMATE_ID,
                reason = InsufficientDataReason.UNSUPPORTED_AGE,
                detail = "HUNT / FRIEND peer lookup covers ages 20–79.",
                citationIds = HUNT_FITNESS_AGE_CITATIONS,
            )
        }
        if (!waist.isFinite() || waist !in 40.0..200.0 ||
            !rhr.isFinite() || rhr !in 30.0..150.0 ||
            !pa.isFinite() || pa !in 0.0..45.0
        ) {
            return InsightEvaluation.InsufficientData(
                ruleId = HUNT_FITNESS_AGE_ESTIMATE_ID,
                reason = InsufficientDataReason.OUT_OF_RANGE_SCALE,
                detail = "Waist must be 40–200 cm, RHR 30–150 bpm, and HUNT activity index 0–45.",
                citationIds = HUNT_FITNESS_AGE_CITATIONS,
            )
        }

        // Exact Nes et al. (2011) MSSE DOI 10.1249/MSS.0b013e31821d3f6f regression equations
        val vo2 = when (sex) {
            BiologicalSex.MALE ->
                100.27 + (0.226 * pa) - (0.296 * age) - (0.369 * waist) - (0.155 * rhr)
            BiologicalSex.FEMALE ->
                74.736 + (0.198 * pa) - (0.247 * age) - (0.259 * waist) - (0.114 * rhr)
        }.coerceIn(10.0, 90.0)

        val fitnessAge = interpolateFriendFitnessAge(vo2, sex).roundToInt().coerceIn(20, 79)
        val delta = fitnessAge - age
        val deltaLabel = if (delta >= 0) "+$delta yrs" else "$delta yrs"
        val payload = HuntFitnessAgePayload(
            estimatedVo2Peak = vo2,
            fitnessAgeYears = fitnessAge,
            chronologicalAgeYears = age,
            ageDeltaYears = delta,
        )
        val summary = "Rough aerobic estimate (HUNT, opt-in): ~${DisplayFormat.dec1(vo2)} mL/kg/min " +
            "(≈ age $fitnessAge vs $age, $deltaLabel). Norwegian-cohort basis with ±5–6 mL/kg/min (~10+ yr) error margin; " +
            "NOT cellular or biological age."

        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = HUNT_FITNESS_AGE_ESTIMATE_ID,
                summaryText = summary,
                citationIds = HUNT_FITNESS_AGE_CITATIONS,
            ),
            payload = payload,
        )
    }

    private fun interpolateFriendFitnessAge(vo2: Double, sex: BiologicalSex): Double {
        val anchors = listOf(25, 35, 45, 55, 65, 75).mapNotNull { a ->
            CardioRules.friend2022TreadmillMedian(a, sex)?.let { a.toDouble() to it }
        }
        if (anchors.isEmpty()) return 50.0
        if (vo2 >= anchors.first().second) return anchors.first().first
        if (vo2 <= anchors.last().second) return anchors.last().first
        for (i in 0 until anchors.lastIndex) {
            val (a1, v1) = anchors[i]
            val (a2, v2) = anchors[i + 1]
            if (vo2 <= v1 && vo2 >= v2 && v1 != v2) {
                val t = (v1 - vo2) / (v1 - v2)
                return a1 + t * (a2 - a1)
            }
        }
        return anchors.last().first
    }

    // ---------------------------------------------------------------------------------------------
    // 8. Uth HR-ratio VO2max rough fallback (cardio.uth_vo2max_ratio_estimate) — E12-REQ-08
    // ---------------------------------------------------------------------------------------------

    data class UthVo2MaxInput(
        val hrMaxBpm: Double?,
        val hrRestBpm: Double?,
        val hrMaxIsEstimated: Boolean,
        val hasSyncedVo2Max: Boolean,
    )

    @Serializable
    data class UthVo2MaxPayload(
        val estimatedVo2Max: Double,
        val hrMaxBpm: Double,
        val hrRestBpm: Double,
        val hrMaxIsEstimated: Boolean,
    )

    fun evaluateUthVo2MaxRatio(
        input: UthVo2MaxInput,
    ): InsightEvaluation<UthVo2MaxPayload> {
        if (input.hasSyncedVo2Max) {
            return InsightEvaluation.InsufficientData(
                ruleId = UTH_VO2MAX_RATIO_ESTIMATE_ID,
                reason = InsufficientDataReason.UNMAPPED_CONTEXT,
                detail = "Real synced VO2max record is present — Uth HR-ratio fallback suppressed.",
                citationIds = UTH_VO2MAX_CITATIONS,
            )
        }
        val hrMax = input.hrMaxBpm
        val hrRest = input.hrRestBpm
        if (hrMax == null || hrRest == null || !hrMax.isFinite() || !hrRest.isFinite() ||
            hrRest <= 0.0 || hrMax <= hrRest
        ) {
            return InsightEvaluation.InsufficientData(
                ruleId = UTH_VO2MAX_RATIO_ESTIMATE_ID,
                reason = InsufficientDataReason.MISSING_DEMOGRAPHICS,
                detail = "Need HRmax (or age) and resting HR to compute the rough Uth ratio.",
                citationIds = UTH_VO2MAX_CITATIONS,
            )
        }

        val vo2 = 15.3 * (hrMax / hrRest)
        val payload = UthVo2MaxPayload(
            estimatedVo2Max = vo2,
            hrMaxBpm = hrMax,
            hrRestBpm = hrRest,
            hrMaxIsEstimated = input.hrMaxIsEstimated,
        )
        val seeNote = if (input.hrMaxIsEstimated) "~±8% SEE with age-predicted HRmax" else "~±4.5% SEE with measured HRmax"
        val summary = "Rough VO2max ratio (Uth, opt-in): ~${DisplayFormat.dec1(vo2)} mL/kg/min " +
            "(15.3 × ${hrMax.roundToInt()}/${hrRest.roundToInt()}). Built on n=10/n=36 fit men ($seeNote); " +
            "caffeine, stress, sleep, heat, or meds skew RHR."

        return InsightEvaluation.Computed(
            result = InsightResult(
                ruleId = UTH_VO2MAX_RATIO_ESTIMATE_ID,
                summaryText = summary,
                citationIds = UTH_VO2MAX_CITATIONS,
            ),
            payload = payload,
        )
    }
}
