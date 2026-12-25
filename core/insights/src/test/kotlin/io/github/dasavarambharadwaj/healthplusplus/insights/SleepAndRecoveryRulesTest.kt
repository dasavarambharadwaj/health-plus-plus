package io.github.dasavarambharadwaj.healthplusplus.insights

import io.github.dasavarambharadwaj.healthplusplus.insights.rules.BaselinePosition
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsightEvaluation
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsufficientDataReason
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.RecoveryRules
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.SleepRules
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.UserProfileContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class SleepAndRecoveryRulesTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 25)

    // --- Sleep #5 ---
    @Test
    fun sleepDurationGuardsUnder13AndStratifiesAges() {
        val nights = (0L until 14L).map { today.minusDays(it) to 450.0 }
        val under13 = SleepRules.evaluateDurationBand(
            SleepRules.SleepDurationInput(nights, today, UserProfileContext(ageYears = 10)),
        ).requireInsufficient()
        assertEquals(InsufficientDataReason.UNSUPPORTED_AGE, under13.reason)
        assertEquals(450.0, under13.partialPayload!!.durationMinutes, 1e-9)

        val senior = SleepRules.evaluateDurationBand(
            SleepRules.SleepDurationInput(nights, today, UserProfileContext(ageYears = 70)),
        ).requireComputed()
        assertTrue(senior.payload.recommendedRange.contains("7–8h"))
        assertEquals(true, senior.payload.meetsLowerBound)
        assertEquals(true, senior.payload.withinUpperBound)
    }

    // --- Sleep #6 ---
    @Test
    fun sleepEfficiencyExcludesUnknownAndRejectsOver20PercentUnknown() {
        val goodSession = SleepRules.SleepSessionData(
            date = today,
            startTime = Instant.parse("2026-12-24T23:00:00Z"),
            endTime = Instant.parse("2026-12-25T07:00:00Z"),
            stages = listOf(
                SleepRules.SleepStageSegment(SleepRules.SleepStageType.LIGHT, 240.0),
                SleepRules.SleepStageSegment(SleepRules.SleepStageType.DEEP, 90.0),
                SleepRules.SleepStageSegment(SleepRules.SleepStageType.REM, 90.0),
                SleepRules.SleepStageSegment(SleepRules.SleepStageType.AWAKE, 40.0),
                SleepRules.SleepStageSegment(SleepRules.SleepStageType.OUT_OF_BED, 20.0),
                SleepRules.SleepStageSegment(SleepRules.SleepStageType.UNKNOWN, 20.0),
            ),
        )
        // TST = 420, TIB = 460 (excludes OUT_OF_BED & UNKNOWN) => 91.304%
        val good = SleepRules.evaluateEfficiencyRatio(SleepRules.SleepEfficiencyInput(goodSession)).requireComputed()
        assertEquals(420.0, good.payload.totalSleepMin, 1e-9)
        assertEquals(460.0, good.payload.timeInBedMin, 1e-9)
        assertEquals(SleepRules.SleepEfficiencyBand.GOOD_CONTINUITY, good.payload.band)

        val excessiveUnknown = goodSession.copy(
            stages = listOf(
                SleepRules.SleepStageSegment(SleepRules.SleepStageType.LIGHT, 79.0),
                SleepRules.SleepStageSegment(SleepRules.SleepStageType.UNKNOWN, 21.0),
            ),
        )
        val rejected = SleepRules.evaluateEfficiencyRatio(SleepRules.SleepEfficiencyInput(excessiveUnknown)).requireInsufficient()
        assertEquals(InsufficientDataReason.EXCESSIVE_UNKNOWN_STAGES, rejected.reason)
    }

    // --- Sleep #7 ---
    @Test
    fun sleepStagesPersonalBaselineRequiresStagedBreakdownAnd14Nights() {
        fun makeSession(d: LocalDate, light: Double, deep: Double, rem: Double) = SleepRules.SleepSessionData(
            date = d,
            startTime = d.minusDays(1).atTime(23, 0).toInstant(ZoneOffset.UTC),
            endTime = d.atTime(7, 0).toInstant(ZoneOffset.UTC),
            stages = listOf(
                SleepRules.SleepStageSegment(SleepRules.SleepStageType.LIGHT, light),
                SleepRules.SleepStageSegment(SleepRules.SleepStageType.DEEP, deep),
                SleepRules.SleepStageSegment(SleepRules.SleepStageType.REM, rem),
            ),
        )

        val history = (0L until 14L).map { makeSession(today.minusDays(it), 240.0, 90.0, 90.0) }
        val eval = SleepRules.evaluateStagesPersonalBaseline(
            SleepRules.SleepStagesInput(history.first(), history),
        ).requireComputed()
        assertEquals(0.0, eval.payload.baselineDeltas!!.deepDeltaMin, 1e-9)
        assertTrue(eval.result.summaryText.contains(SleepRules.WEARABLE_STAGE_CAVEAT))

        val noStages = SleepRules.SleepSessionData(
            date = today,
            startTime = Instant.parse("2026-12-24T23:00:00Z"),
            endTime = Instant.parse("2026-12-25T07:00:00Z"),
            stages = listOf(SleepRules.SleepStageSegment(SleepRules.SleepStageType.SLEEPING, 480.0)),
        )
        val missing = SleepRules.evaluateStagesPersonalBaseline(
            SleepRules.SleepStagesInput(noStages, history),
        ).requireInsufficient()
        assertEquals(InsufficientDataReason.MISSING_STAGES, missing.reason)
    }

    // --- Sleep #8 ---
    @Test
    fun sleepRegularityIndexReturns100ForIdenticalScheduleAndNegative100ForInverted() {
        // Complete calendar days (01:00–09:00 UTC) so no trailing midnight edge truncates the last day.
        val identical = (0L..6L).map { daysAgo ->
            val d = today.minusDays(daysAgo)
            SleepRules.SleepSessionData(
                date = d,
                startTime = d.atTime(1, 0).toInstant(ZoneOffset.UTC),
                endTime = d.atTime(9, 0).toInstant(ZoneOffset.UTC),
            )
        }
        val eval = SleepRules.evaluateRegularityIndex(
            SleepRules.SleepRegularityInput(identical, today, ZoneOffset.UTC),
        ).requireComputed()
        assertEquals(100.0, eval.payload.sriScore, 1e-9)
        assertEquals(100.0, eval.payload.sriClamped, 1e-9)
        assertEquals(0.0, eval.payload.midpointSdMin, 1e-9)
        assertEquals(0.0, eval.payload.bedtimeSdMin, 1e-9)
        assertEquals(0.0, eval.payload.wakeSdMin, 1e-9)

        // Overnight schedule (23:00–07:00 UTC) evaluated on complete 6-day window [today-6..today-1]
        val overnight = (0L..7L).map { daysAgo ->
            val d = today.minusDays(daysAgo)
            SleepRules.SleepSessionData(
                date = d,
                startTime = d.minusDays(1).atTime(23, 0).toInstant(ZoneOffset.UTC),
                endTime = d.atTime(7, 0).toInstant(ZoneOffset.UTC),
            )
        }
        val overnightEval = SleepRules.evaluateRegularityIndex(
            SleepRules.SleepRegularityInput(overnight, today.minusDays(1), ZoneOffset.UTC),
        ).requireComputed()
        assertEquals(100.0, overnightEval.payload.sriScore, 1e-9)
        assertEquals(0.0, overnightEval.payload.bedtimeSdMin, 1e-9)
        assertEquals(0.0, overnightEval.payload.wakeSdMin, 1e-9)
        assertEquals(0.0, overnightEval.payload.midpointSdMin, 1e-9)

        // Alternating fully inverted 12h blocks => SRI = -100.0, clamped = 0.0
        val inverted = (0L..6L).map { daysAgo ->
            val d = today.minusDays(daysAgo)
            if (daysAgo % 2L == 0L) {
                SleepRules.SleepSessionData(
                    date = d,
                    startTime = d.atTime(0, 0).toInstant(ZoneOffset.UTC),
                    endTime = d.atTime(12, 0).toInstant(ZoneOffset.UTC),
                )
            } else {
                SleepRules.SleepSessionData(
                    date = d,
                    startTime = d.atTime(12, 0).toInstant(ZoneOffset.UTC),
                    endTime = d.plusDays(1).atTime(0, 0).toInstant(ZoneOffset.UTC),
                )
            }
        }
        val invEval = SleepRules.evaluateRegularityIndex(
            SleepRules.SleepRegularityInput(inverted, today, ZoneOffset.UTC),
        ).requireComputed()
        assertEquals(-100.0, invEval.payload.sriScore, 1e-9)
        assertEquals(0.0, invEval.payload.sriClamped, 1e-9)
    }

    // --- Sleep #9 ---
    @Test
    fun mindfulnessZeroSessionsEmitsComputedNeutrally() {
        val zero = SleepRules.evaluateMindfulnessWeekly(
            SleepRules.MindfulnessWeeklyInput(emptyList(), today),
        ).requireComputed()
        assertEquals(0, zero.payload.sessionCount)
        assertEquals(0.0, zero.payload.totalMinutes, 1e-9)

        val unavailable = SleepRules.evaluateMindfulnessWeekly(
            SleepRules.MindfulnessWeeklyInput(emptyList(), today, featureAvailable = false),
        ).requireInsufficient()
        assertEquals(InsufficientDataReason.FEATURE_UNAVAILABLE, unavailable.reason)
    }

    // --- Recovery #10 ---
    @Test
    fun hrvGuardsNonPositiveAndComputesLnRmssdSwc() {
        val invalidOnly = listOf(
            RecoveryRules.HrvSample(today, 0.0),
            RecoveryRules.HrvSample(today.minusDays(1), -10.0),
            RecoveryRules.HrvSample(today.minusDays(2), Double.NaN),
        )
        val rejected = RecoveryRules.evaluateHrvBaseline(
            RecoveryRules.HrvBaselineInput(invalidOnly, today),
        ).requireInsufficient()
        assertEquals(InsufficientDataReason.INVALID_INPUT, rejected.reason)

        // Mix valid with NaN/<=0; valid series steady at 50ms => lnRMSSD within ±0.5 SD
        val samples = (0L until 14L).map {
            RecoveryRules.HrvSample(today.minusDays(it), if (it % 2L == 0L) 55.0 else 45.0)
        } + listOf(RecoveryRules.HrvSample(today.minusDays(15), -5.0))
        val computed = RecoveryRules.evaluateHrvBaseline(
            RecoveryRules.HrvBaselineInput(samples, today),
        ).requireComputed()
        assertEquals(BaselinePosition.WITHIN_USUAL, computed.payload.position)
        assertNotNull(computed.payload.expAvg7dMs)
        assertTrue(computed.payload.swcLowLn!! < computed.payload.swcHighLn!!)
    }

    // --- Recovery #11, #12, #13, #14 ---
    @Test
    fun recoveryBaselinesAndUnweightedSummaryStratifyLocations() {
        val rhrSeries = (0L until 14L).map { today.minusDays(it) to (58.0 + (it % 3L)) }
        val rhrEval = RecoveryRules.evaluateRhrBaselineDelta(
            RecoveryRules.RhrBaselineInput(rhrSeries, today),
        ).requireComputed()
        assertEquals(BaselinePosition.BELOW_USUAL, rhrEval.payload.position)

        // 14 WRIST nights + 1 latest FINGER night => MUST NOT mix FINGER with WRIST!
        val mixedSkin = (1L..14L).map {
            RecoveryRules.SkinTempSample(today.minusDays(it), 0.1, RecoveryRules.SkinTempLocation.WRIST)
        } + RecoveryRules.SkinTempSample(today, 0.2, RecoveryRules.SkinTempLocation.FINGER)
        val skinInsufficient = RecoveryRules.evaluateSkinTempDeltaBaseline(
            RecoveryRules.SkinTempBaselineInput(mixedSkin, today),
        ).requireInsufficient()
        assertEquals(InsufficientDataReason.INSUFFICIENT_BASELINE, skinInsufficient.reason)
        assertEquals(RecoveryRules.SkinTempLocation.FINGER, skinInsufficient.partialPayload!!.location)

        val rrSeries = (0L until 14L).map { today.minusDays(it) to (14.0 + if (it % 2L == 0L) 0.2 else -0.2) }
        val rrEval = RecoveryRules.evaluateRespRateBaselineDelta(
            RecoveryRules.RespRateBaselineInput(rrSeries, today),
        ).requireComputed()
        assertEquals(BaselinePosition.WITHIN_USUAL, rrEval.payload.position)

        val summary = RecoveryRules.evaluateSignalSummaryUnweighted(
            RecoveryRules.RecoverySignalSummaryInput(
                rhr = rhrEval,
                skinTemp = skinInsufficient,
                respRate = rrEval,
            ),
        ).requireComputed()
        assertEquals(1, summary.payload.inRangeCount)
        assertEquals(2, summary.payload.availableCount)
        assertEquals(listOf("RHR", "RespRate"), summary.payload.signals)
    }
}
