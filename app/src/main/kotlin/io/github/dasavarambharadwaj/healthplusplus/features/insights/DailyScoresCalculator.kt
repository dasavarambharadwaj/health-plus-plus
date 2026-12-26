package io.github.dasavarambharadwaj.healthplusplus.features.insights

import kotlin.math.abs
import kotlin.math.roundToInt

data class DailyScoreItem(
    val title: String,
    val scoreText: String,
    val numericScore: Int?,
    val scaleLabel: String,
    val statusLabel: String,
    val breakdown: String,
)

data class DailyScoresSnapshot(
    val sleepScore: DailyScoreItem,
    val readinessScore: DailyScoreItem,
    val cardioLoad: DailyScoreItem,
    val biologicalAge: DailyScoreItem,
)

/**
 * Transparent, deterministic on-device scores computed strictly from cached Health Connect signals
 * (Health Connect does NOT provide pre-computed Sleep Score, Readiness, or Cardio Load records).
 */
object DailyScoresCalculator {
    fun compute(snapshot: Epic2InsightSnapshot?): DailyScoresSnapshot {
        val sleep = computeSleepScore(snapshot)
        val readiness = computeReadinessScore(snapshot, sleep.numericScore)
        val cardio = computeCardioLoad(snapshot)
        val bioAge = computeBiologicalAge(snapshot)
        return DailyScoresSnapshot(
            sleepScore = sleep,
            readinessScore = readiness,
            cardioLoad = cardio,
            biologicalAge = bioAge,
        )
    }

    private fun computeBiologicalAge(snapshot: Epic2InsightSnapshot?): DailyScoreItem {
        val hunt = snapshot?.huntFitnessAge?.payload
        if (hunt != null) {
            val deltaText = when {
                hunt.ageDeltaYears < 0 -> "${hunt.ageDeltaYears} yrs vs age ${hunt.chronologicalAgeYears}"
                hunt.ageDeltaYears > 0 -> "+${hunt.ageDeltaYears} yrs vs age ${hunt.chronologicalAgeYears}"
                else -> "Matches age ${hunt.chronologicalAgeYears}"
            }
            return DailyScoreItem(
                title = "Biological age",
                scoreText = "${hunt.fitnessAgeYears}",
                numericScore = hunt.fitnessAgeYears,
                scaleLabel = "yrs",
                statusLabel = deltaText,
                breakdown = "HUNT Fitness Age formula (Nes et al., 2011): estimates VO₂peak (~${String.format(java.util.Locale.US, "%.1f", hunt.estimatedVo2Peak)} mL/kg/min) from age, sex, waist, resting HR, and activity index, then maps it to equivalent cohort age. Rough estimate (±5–6 mL/kg/min margin).",
            )
        }
        return DailyScoreItem(
            title = "Biological age",
            scoreText = "—",
            numericScore = null,
            scaleLabel = "yrs",
            statusLabel = "Enable in You",
            breakdown = "Opt-in HUNT Fitness Age estimate (Nes et al., 2011). Turn on 'Rough estimates' and enter age, sex, waist, and activity index in You to calculate.",
        )
    }

    private fun computeSleepScore(snapshot: Epic2InsightSnapshot?): DailyScoreItem {
        val durationMin = snapshot?.latestSleepDurationMinutes
            ?: snapshot?.sleepDuration?.payload?.durationMinutes
        val efficiencyPct = snapshot?.latestSleepEfficiencyPct
            ?: snapshot?.sleepEfficiency?.payload?.efficiencyPct
        val stagesPayload = snapshot?.sleepStages?.payload
        val regSdMin = snapshot?.sleepRegularityMidpointSdMin
            ?: snapshot?.sleepRegularity?.payload?.midpointSdMin

        if (durationMin == null || durationMin <= 0.0) {
            return DailyScoreItem(
                title = "Sleep score",
                scoreText = "—",
                numericScore = null,
                scaleLabel = "/ 100",
                statusLabel = "No sleep data",
                breakdown = "Computed on-device from duration, efficiency, stages, and regularity.",
            )
        }

        // Weighted transparent components (normalized if optional signals missing)
        var weightedSum = 0.0
        var totalWeight = 0.0
        val parts = mutableListOf<String>()

        // Duration: 420-540 min (7-9h) = 100; tapers outside
        val durScore = when {
            durationMin >= 420.0 && durationMin <= 540.0 -> 100.0
            durationMin < 420.0 -> ((durationMin / 420.0) * 100.0).coerceIn(10.0, 99.0)
            else -> (100.0 - ((durationMin - 540.0) / 180.0) * 20.0).coerceIn(70.0, 99.0)
        }
        weightedSum += durScore * 45.0
        totalWeight += 45.0
        val h = (durationMin / 60.0).toInt()
        val m = (durationMin % 60.0).roundToInt()
        parts.add("Duration ${h}h ${m}m (${durScore.roundToInt()})")

        if (efficiencyPct != null && efficiencyPct > 0.0) {
            val effScore = ((efficiencyPct - 60.0) / 35.0 * 100.0).coerceIn(15.0, 100.0)
            weightedSum += effScore * 25.0
            totalWeight += 25.0
            parts.add("Efficiency ${efficiencyPct.roundToInt()}%")
        }

        if (stagesPayload != null) {
            val restorativePct = stagesPayload.deepPct + stagesPayload.remPct
            if (restorativePct > 0.0) {
                // Healthy target ~35-50% combined deep + REM
                val restScore = (restorativePct / 40.0 * 100.0).coerceIn(20.0, 100.0)
                weightedSum += restScore * 20.0
                totalWeight += 20.0
                parts.add("Deep+REM ${restorativePct.roundToInt()}%")
            }
        }

        if (regSdMin != null) {
            val regScore = (100.0 - (regSdMin / 90.0) * 60.0).coerceIn(25.0, 100.0)
            weightedSum += regScore * 10.0
            totalWeight += 10.0
            parts.add("Regularity ±${regSdMin.roundToInt()}m")
        }

        val score = (weightedSum / totalWeight).roundToInt().coerceIn(0, 100)
        val status = when {
            score >= 85 -> "Optimal"
            score >= 70 -> "Good"
            score >= 55 -> "Fair"
            else -> "Low"
        }
        return DailyScoreItem(
            title = "Sleep score",
            scoreText = "$score",
            numericScore = score,
            scaleLabel = "/ 100",
            statusLabel = status,
            breakdown = parts.joinToString(" · "),
        )
    }

    private fun computeReadinessScore(
        snapshot: Epic2InsightSnapshot?,
        sleepScore: Int?,
    ): DailyScoreItem {
        var weightedSum = 0.0
        var totalWeight = 0.0
        val parts = mutableListOf<String>()

        if (sleepScore != null) {
            weightedSum += sleepScore.toDouble() * 35.0
            totalWeight += 35.0
            parts.add("Sleep $sleepScore")
        }

        val hrv = snapshot?.hrvBaseline?.payload
        val hrvBaseMs = hrv?.expAvg7dMs ?: hrv?.baselineMeanLn?.let { kotlin.math.exp(it) }
        if (hrv != null && hrv.latestMs > 0.0 && hrvBaseMs != null && hrvBaseMs > 0.0) {
            val ratio = hrv.latestMs / hrvBaseMs
            // 1.0x baseline = 80, +20% = 100, -30% = 50
            val hrvScore = (80.0 + (ratio - 1.0) * 100.0).coerceIn(20.0, 100.0)
            weightedSum += hrvScore * 30.0
            totalWeight += 30.0
            parts.add("HRV ${hrv.latestMs.roundToInt()} ms")
        }

        val rhr = snapshot?.rhrBaseline?.payload
        val rhrBaseBpm = rhr?.baselineAvgBpm ?: rhr?.avg7dBpm
        if (rhr != null && rhr.latestBpm > 0.0 && rhrBaseBpm != null && rhrBaseBpm > 0.0) {
            // Lower RHR vs baseline is slightly better; +5 bpm = lower readiness
            val delta = rhr.latestBpm - rhrBaseBpm
            val rhrScore = (85.0 - delta * 4.5).coerceIn(20.0, 100.0)
            weightedSum += rhrScore * 25.0
            totalWeight += 25.0
            parts.add("RHR ${rhr.latestBpm.roundToInt()} bpm")
        }

        val resp = snapshot?.respRateBaseline?.payload
        val respBase = resp?.baselineMean
        if (resp != null && resp.latestRate > 0.0 && respBase != null && respBase > 0.0) {
            val absDelta = abs(resp.latestRate - respBase)
            val respScore = (95.0 - absDelta * 12.0).coerceIn(25.0, 100.0)
            weightedSum += respScore * 10.0
            totalWeight += 10.0
            parts.add("BR ${resp.latestRate.roundToInt()} brpm")
        }

        if (totalWeight <= 0.0) {
            return DailyScoreItem(
                title = "Readiness",
                scoreText = "—",
                numericScore = null,
                scaleLabel = "/ 100",
                statusLabel = "Needs data",
                breakdown = "Computed on-device from sleep, HRV, RHR, and breathing rate vs baseline.",
            )
        }

        val score = (weightedSum / totalWeight).roundToInt().coerceIn(0, 100)
        val status = when {
            score >= 82 -> "Ready"
            score >= 65 -> "Balanced"
            else -> "Recover"
        }
        return DailyScoreItem(
            title = "Readiness",
            scoreText = "$score",
            numericScore = score,
            scaleLabel = "/ 100",
            statusLabel = status,
            breakdown = parts.joinToString(" · "),
        )
    }

    private fun computeCardioLoad(snapshot: Epic2InsightSnapshot?): DailyScoreItem {
        val activeKcal = snapshot?.activeEnergy?.payload?.todayKcal ?: 0.0
        val mvpaWeek = snapshot?.mvpaWeekly?.payload?.equivalentMinutes ?: 0.0
        val weeklyMin = snapshot?.weeklyVolume?.payload?.current7dMin ?: 0.0
        val ffLoad = snapshot?.fitnessFatigue?.payload?.latest?.atl
        val stepsToday = snapshot?.stepsDaily?.payload?.todaySteps?.toDouble() ?: 0.0

        val hasAny = activeKcal > 0.0 || mvpaWeek > 0.0 || weeklyMin > 0.0 || stepsToday > 0.0 || ffLoad != null
        if (!hasAny) {
            return DailyScoreItem(
                title = "Cardio load",
                scoreText = "—",
                numericScore = null,
                scaleLabel = "/ 21",
                statusLabel = "No activity",
                breakdown = "Computed on-device from active burn, steps, and workout intensity.",
            )
        }

        // Transparent strain index on 0–21 scale (logarithmic-like tapering)
        val kcalPart = (activeKcal / 120.0).coerceIn(0.0, 9.0)
        val stepPart = (stepsToday / 2500.0).coerceIn(0.0, 6.0)
        val intensityPart = ((mvpaWeek / 7.0) / 10.0).coerceIn(0.0, 6.0)
        val strain = (kcalPart + stepPart + intensityPart).coerceIn(0.0, 21.0)
        val strainText = if (strain < 10.0) {
            String.format(java.util.Locale.US, "%.1f", strain)
        } else {
            "${strain.roundToInt()}"
        }
        val status = when {
            strain >= 14.0 -> "High strain"
            strain >= 8.0 -> "Building"
            strain >= 4.0 -> "Moderate"
            else -> "Light"
        }
        val parts = buildList {
            if (activeKcal > 0.0) add("${activeKcal.roundToInt()} kcal")
            if (stepsToday > 0.0) add("${stepsToday.roundToInt()} steps")
            if (mvpaWeek > 0.0) add("${mvpaWeek.roundToInt()} MVPA min/wk")
        }
        return DailyScoreItem(
            title = "Cardio load",
            scoreText = strainText,
            numericScore = strain.roundToInt(),
            scaleLabel = "/ 21",
            statusLabel = status,
            breakdown = parts.joinToString(" · "),
        )
    }
}
