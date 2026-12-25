package io.github.dasavarambharadwaj.healthplusplus.insights

import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineCalculators
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindow
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindows
import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.DoubleSeriesBaselineCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.sqrt

class BaselineCalculatorsTest {

    private val refDate: LocalDate = LocalDate.of(2026, 12, 25)

    @Test
    fun sampleStatsComputeExactMeanAndSampleSd() {
        val calc = DoubleSeriesBaselineCalculator(BaselineWindow(dayCount = 7, minimumSamples = 3))
        val stats = calc.compute(listOf(2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0))
        assertNotNull(stats)
        // Mean = 5.0, variance (n-1=7) = 32/7, SD = sqrt(32/7)
        assertEquals(5.0, stats!!.mean, 1e-9)
        assertEquals(sqrt(32.0 / 7.0), stats.sampleSd, 1e-9)
        assertEquals(8, stats.count)
    }

    @Test
    fun sampleStatsFilterNonFiniteAndEnforceMinimumSamples() {
        val values = listOf(10.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 20.0)
        assertNull(BaselineCalculators.computeStats(values, minimumSamples = 3))
        val stats = BaselineCalculators.computeStats(values, minimumSamples = 2)
        assertNotNull(stats)
        assertEquals(15.0, stats!!.mean, 1e-9)
        assertEquals(2, stats.count)
    }

    @Test
    fun singleSampleYieldsZeroSampleSd() {
        val stats = BaselineCalculators.computeStats(listOf(42.5), minimumSamples = 1)
        assertNotNull(stats)
        assertEquals(42.5, stats!!.mean, 1e-9)
        assertEquals(0.0, stats.sampleSd, 1e-9)
    }

    @Test
    fun rollingWindows7d14d30d90dEnforceExactCalendarBounds() {
        val series = (0L until 100L).map { daysAgo ->
            refDate.minusDays(daysAgo) to (daysAgo + 1).toDouble()
        }

        // 7d: days 0..6 => values 1..7 => mean = 4.0
        val s7 = BaselineCalculators.computeRollingStats(series, refDate, BaselineWindows.W7)
        assertNotNull(s7)
        assertEquals(7, s7!!.count)
        assertEquals(4.0, s7.mean, 1e-9)

        // 14d: days 0..13 => values 1..14 => mean = 7.5
        val s14 = BaselineCalculators.computeRollingStats(series, refDate, BaselineWindows.W14)
        assertNotNull(s14)
        assertEquals(14, s14!!.count)
        assertEquals(7.5, s14.mean, 1e-9)

        // 30d: days 0..29 => values 1..30 => mean = 15.5
        val s30 = BaselineCalculators.computeRollingStats(series, refDate, BaselineWindows.W30)
        assertNotNull(s30)
        assertEquals(30, s30!!.count)
        assertEquals(15.5, s30.mean, 1e-9)

        // 90d: days 0..89 => values 1..90 => mean = 45.5
        val s90 = BaselineCalculators.computeRollingStats(series, refDate, BaselineWindows.W90)
        assertNotNull(s90)
        assertEquals(90, s90!!.count)
        assertEquals(45.5, s90.mean, 1e-9)
    }

    @Test
    fun uncoupled35dWeeklyStatsExcludeActive7dAndDayMinus7() {
        val samples = mutableListOf<Pair<LocalDate, Double>>()
        // Active 7d (-6..0): huge spike 1000 min total (must NOT pollute prior 4w avg!)
        samples.add(refDate to 1000.0)
        // Day -7: excluded boundary day (must NOT enter either bucket)
        samples.add(refDate.minusDays(7) to 9999.0)
        // Prior 4 uncoupled weeks (-35..-8): week totals 100, 200, 300, 400 => avg 250
        samples.add(refDate.minusDays(10) to 100.0) // -14..-8
        samples.add(refDate.minusDays(17) to 200.0) // -21..-15
        samples.add(refDate.minusDays(24) to 300.0) // -28..-22
        samples.add(refDate.minusDays(31) to 400.0) // -35..-29
        // Day -36: too old, must be ignored
        samples.add(refDate.minusDays(36) to 5000.0)

        val stats = BaselineCalculators.computeWeeklyUncoupledStats(samples, refDate, BaselineWindows.W35_WEEKS)
        assertEquals(1000.0, stats.current7dTotal, 1e-9)
        assertEquals(4, stats.priorWeeksWithData)
        assertEquals(250.0, stats.prior4wAvg!!, 1e-9)
        assertEquals(300.0, stats.pctDelta!!, 1e-9)
        assertEquals("weeks", stats.unit)
    }

    @Test
    fun uncoupled35dRequiresAtLeast3PriorWeeks() {
        val samples = listOf(
            refDate to 120.0,
            refDate.minusDays(10) to 100.0,
            refDate.minusDays(17) to 100.0,
        )
        val stats = BaselineCalculators.computeWeeklyUncoupledStats(samples, refDate, BaselineWindows.W35_WEEKS)
        assertEquals(2, stats.priorWeeksWithData)
        assertNull(stats.prior4wAvg)
        assertNull(stats.pctDelta)
    }

    @Test
    fun zScoreAndPctDeltaHandleEdgeCases() {
        val stats = BaselineCalculators.computeStats(listOf(10.0, 20.0, 30.0), 3)!!
        assertEquals(0.0, BaselineCalculators.zScore(20.0, stats)!!, 1e-9)
        assertEquals(1.0, BaselineCalculators.zScore(30.0, stats)!!, 1e-9)

        val flat = BaselineCalculators.computeStats(listOf(5.0, 5.0, 5.0), 3)!!
        assertNull(BaselineCalculators.zScore(5.0, flat))
        assertNull(BaselineCalculators.zScore(Double.NaN, stats))

        assertEquals(25.0, BaselineCalculators.pctDelta(125.0, 100.0)!!, 1e-9)
        assertNull(BaselineCalculators.pctDelta(10.0, 0.0))
        assertTrue(BaselineCalculators.pctDelta(50.0, 100.0)!! < 0.0)
    }
}
