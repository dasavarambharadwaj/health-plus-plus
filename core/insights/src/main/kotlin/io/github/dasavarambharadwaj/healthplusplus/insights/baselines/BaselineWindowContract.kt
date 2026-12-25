package io.github.dasavarambharadwaj.healthplusplus.insights.baselines

import kotlinx.serialization.Serializable
import java.time.LocalDate
import kotlin.math.sqrt

/**
 * Describes the rolling calendar window used to compute a personal baseline in E02.
 */
@Serializable
data class BaselineWindow(
    val dayCount: Int,
    val minimumSamples: Int,
) {
    init {
        require(dayCount > 0) { "Baseline window dayCount must be positive" }
        require(minimumSamples > 0) { "Baseline window minimumSamples must be positive" }
    }
}

/**
 * Pure deterministic baseline calculator contract implemented by E02.
 */
interface BaselineCalculator<in TInput, out TBaseline> {
    val window: BaselineWindow

    fun compute(samples: List<TInput>): TBaseline?
}

/**
 * Approved rolling baseline window presets (`OQ-2`, `metric-rule-catalog.md`).
 */
object BaselineWindows {
    val W7_MIN1 = BaselineWindow(dayCount = 7, minimumSamples = 1)
    val W7_MIN2 = BaselineWindow(dayCount = 7, minimumSamples = 2)
    val W7_MIN3 = BaselineWindow(dayCount = 7, minimumSamples = 3)
    val W7_MIN5 = BaselineWindow(dayCount = 7, minimumSamples = 5)
    val W7 = W7_MIN5

    /** CGM 14-day window; callers must also enforce `cgmSampleDensity >= 0.70`. */
    val W14_MIN1 = BaselineWindow(dayCount = 14, minimumSamples = 1)
    val W14 = BaselineWindow(dayCount = 14, minimumSamples = 7)

    val W30_MIN2 = BaselineWindow(dayCount = 30, minimumSamples = 2)
    val W30_MIN3 = BaselineWindow(dayCount = 30, minimumSamples = 3)
    val W30_MIN4 = BaselineWindow(dayCount = 30, minimumSamples = 4)
    val W30_MIN5 = BaselineWindow(dayCount = 30, minimumSamples = 5)
    val W30_MIN7 = BaselineWindow(dayCount = 30, minimumSamples = 7)
    val W30_MIN14 = BaselineWindow(dayCount = 30, minimumSamples = 14)
    val W30 = W30_MIN14

    /** Uncoupled prior 4-week baseline span (days `-35..-8`, `unit = "weeks"`). */
    val W35_WEEKS = BaselineWindow(dayCount = 35, minimumSamples = 3)
    const val W35_WEEKS_UNIT: String = "weeks"

    val W90_MIN2 = BaselineWindow(dayCount = 90, minimumSamples = 2)
    val W90_MIN4 = BaselineWindow(dayCount = 90, minimumSamples = 4)
    val W90_MIN6 = BaselineWindow(dayCount = 90, minimumSamples = 6)
    val W90_MIN8 = BaselineWindow(dayCount = 90, minimumSamples = 8)
    val W90_MIN45 = BaselineWindow(dayCount = 90, minimumSamples = 45)
    val W90 = W90_MIN45
}

/**
 * Descriptive summary statistics over valid finite samples in a baseline window.
 * Uses sample standard deviation (`n - 1` denominator) when `count >= 2`, or `0.0` when `count == 1`.
 */
@Serializable
data class BaselineStats(
    val mean: Double,
    val sampleSd: Double,
    val count: Int,
)

/**
 * Result of an uncoupled 7d vs prior 4-week (`-35..-8`) weekly rollup (`workouts.weekly_volume_trend`).
 */
@Serializable
data class UncoupledWeeklyStats(
    val current7dTotal: Double,
    val priorWeekTotals: List<Double>,
    val prior4wAvg: Double?,
    val pctDelta: Double?,
    val priorWeeksWithData: Int,
    val unit: String = BaselineWindows.W35_WEEKS_UNIT,
)

/**
 * Simple [BaselineCalculator] computing mean and sample SD over finite `Double` values.
 */
class DoubleSeriesBaselineCalculator(
    override val window: BaselineWindow,
) : BaselineCalculator<Double, BaselineStats> {
    override fun compute(samples: List<Double>): BaselineStats? =
        BaselineCalculators.computeStats(samples, window.minimumSamples)
}

/**
 * Deterministic pure-JVM rolling baseline math helpers.
 */
object BaselineCalculators {

    fun computeStats(values: List<Double>, minimumSamples: Int): BaselineStats? {
        require(minimumSamples > 0) { "minimumSamples must be positive" }
        val valid = values.filter { it.isFinite() }
        if (valid.size < minimumSamples) return null
        val n = valid.size
        val mean = valid.sum() / n.toDouble()
        val sampleSd = if (n < 2) {
            0.0
        } else {
            val sumSq = valid.sumOf { v ->
                val d = v - mean
                d * d
            }
            sqrt(sumSq / (n - 1).toDouble())
        }
        return BaselineStats(mean = mean, sampleSd = sampleSd, count = n)
    }

    /**
     * Computes [BaselineStats] across calendar dates in `[referenceDate - (dayCount - 1), referenceDate]`
     * when [includeReferenceDate] is `true`, or `[referenceDate - dayCount, referenceDate - 1]` otherwise.
     */
    fun computeRollingStats(
        samples: List<Pair<LocalDate, Double>>,
        referenceDate: LocalDate,
        window: BaselineWindow,
        includeReferenceDate: Boolean = true,
    ): BaselineStats? {
        val end = if (includeReferenceDate) referenceDate else referenceDate.minusDays(1)
        val start = end.minusDays((window.dayCount - 1).toLong())
        val inWindow = samples
            .asSequence()
            .filter { (date, value) -> !date.isBefore(start) && !date.isAfter(end) && value.isFinite() }
            .map { it.second }
            .toList()
        return computeStats(inWindow, window.minimumSamples)
    }

    /**
     * Aggregates finite values into an uncoupled current 7-day window (`-6..0`) and four strictly
     * prior 7-day weeks spanning days `-35..-8` relative to [referenceDate].
     * Day `-7` and the current 7-day window are never coupled into the prior baseline denominator.
     */
    fun computeWeeklyUncoupledStats(
        samples: List<Pair<LocalDate, Double>>,
        referenceDate: LocalDate,
        window: BaselineWindow = BaselineWindows.W35_WEEKS,
    ): UncoupledWeeklyStats {
        val currentStart = referenceDate.minusDays(6)
        val finiteSamples = samples.filter { it.second.isFinite() }
        val current7dTotal = finiteSamples
            .filter { (d, _) -> !d.isBefore(currentStart) && !d.isAfter(referenceDate) }
            .sumOf { it.second }

        // 4 prior non-overlapping 7-day weeks covering days -35..-8 inclusive:
        // [-35..-29], [-28..-22], [-21..-15], [-14..-8]
        val weekRanges = listOf(
            referenceDate.minusDays(35) to referenceDate.minusDays(29),
            referenceDate.minusDays(28) to referenceDate.minusDays(22),
            referenceDate.minusDays(21) to referenceDate.minusDays(15),
            referenceDate.minusDays(14) to referenceDate.minusDays(8),
        )
        val activeWeekTotals = mutableListOf<Double>()
        for ((weekStart, weekEnd) in weekRanges) {
            val entries = finiteSamples.filter { (d, _) -> !d.isBefore(weekStart) && !d.isAfter(weekEnd) }
            if (entries.isNotEmpty()) {
                activeWeekTotals.add(entries.sumOf { it.second })
            }
        }
        val priorCount = activeWeekTotals.size
        val priorAvg = if (priorCount >= window.minimumSamples) {
            activeWeekTotals.sum() / priorCount.toDouble()
        } else {
            null
        }
        val delta = priorAvg?.let { pctDelta(current7dTotal, it) }
        return UncoupledWeeklyStats(
            current7dTotal = current7dTotal,
            priorWeekTotals = activeWeekTotals,
            prior4wAvg = priorAvg,
            pctDelta = delta,
            priorWeeksWithData = priorCount,
            unit = BaselineWindows.W35_WEEKS_UNIT,
        )
    }

    /**
     * Returns `(value - stats.mean) / stats.sampleSd`, or `null` if inputs are non-finite or `sampleSd <= 0`.
     */
    fun zScore(value: Double, stats: BaselineStats): Double? {
        if (!value.isFinite() || !stats.mean.isFinite() || !stats.sampleSd.isFinite()) return null
        if (stats.sampleSd <= 0.0) return null
        return (value - stats.mean) / stats.sampleSd
    }

    /**
     * Returns `((current - baseline) / baseline) * 100.0`, or `null` if non-finite or `baseline == 0`.
     */
    fun pctDelta(current: Double, baseline: Double): Double? {
        if (!current.isFinite() || !baseline.isFinite() || baseline == 0.0) return null
        return ((current - baseline) / baseline) * 100.0
    }
}
