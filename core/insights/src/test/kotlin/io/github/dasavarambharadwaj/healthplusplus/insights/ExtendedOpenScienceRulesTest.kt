package io.github.dasavarambharadwaj.healthplusplus.insights

import io.github.dasavarambharadwaj.healthplusplus.insights.rules.BiologicalSex
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.ExtendedOpenScienceRules
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsightEvaluation
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsufficientDataReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.exp

class ExtendedOpenScienceRulesTest {

    @Test
    fun nocturnalHrDipComputesExactDeltaPercentAndBaseline() {
        val samples = (1..8).map { day ->
            ExtendedOpenScienceRules.DailyHrDipSample(
                dateIso = "2026-12-${day.toString().padStart(2, '0')}",
                sleepAvgBpm = 52.0,
                awakeAvgBpm = 65.0,
                sleepSampleMinutes = 420,
                awakeSampleMinutes = 800,
            )
        }
        val eval = ExtendedOpenScienceRules.evaluateNocturnalHrDip(
            ExtendedOpenScienceRules.NocturnalHrDipInput(samples),
        )
        assertTrue(eval is InsightEvaluation.Computed)
        val computed = eval as InsightEvaluation.Computed
        assertEquals(13.0, computed.payload.latest.dipBpm, 1e-6)
        assertEquals(20.0, computed.payload.latest.dipPct, 1e-6)
        assertEquals(20.0, computed.payload.baseline30dDipPct!!, 1e-6)
        assertEquals(8, computed.payload.baselineSampleCount)
        assertTrue(computed.result.summaryText.contains("Not a diagnosis"))
    }

    @Test
    fun nocturnalHrDipReturnsInsufficientDataWhenSparse() {
        val eval = ExtendedOpenScienceRules.evaluateNocturnalHrDip(
            ExtendedOpenScienceRules.NocturnalHrDipInput(
                listOf(
                    ExtendedOpenScienceRules.DailyHrDipSample("2026-12-26", 52.0, 65.0, 30, 500),
                ),
            ),
        )
        assertTrue(eval is InsightEvaluation.InsufficientData)
        assertEquals(InsufficientDataReason.NO_DATA, (eval as InsightEvaluation.InsufficientData).reason)
    }

    @Test
    fun hrRecovery1MinSelectsClosestSampleWithoutPassFailLabel() {
        val endMs = 1_000_000L
        val eval = ExtendedOpenScienceRules.evaluateHrRecovery1Min(
            ExtendedOpenScienceRules.HrRecoveryInput(
                workoutId = "wk-1",
                endEpochMs = endMs,
                peakBpm = 162.0,
                postWorkoutSamples = listOf(
                    ExtendedOpenScienceRules.HrSamplePoint(endMs + 48_000L, 140.0),
                    ExtendedOpenScienceRules.HrSamplePoint(endMs + 61_000L, 134.0),
                    ExtendedOpenScienceRules.HrSamplePoint(endMs + 74_000L, 128.0),
                ),
                priorDropBpms = listOf(22.0, 24.0, 26.0),
            ),
        )
        assertTrue(eval is InsightEvaluation.Computed)
        val computed = eval as InsightEvaluation.Computed
        assertEquals(28.0, computed.payload.dropBpm, 1e-6)
        assertEquals(134.0, computed.payload.post1MinBpm, 1e-6)
        assertEquals(1, computed.payload.sampleGapSeconds)
        assertEquals(24.0, computed.payload.personalBaselineDropBpm!!, 1e-6)
        assertFalse(computed.result.summaryText.contains("abnormal", ignoreCase = true))
        assertTrue(computed.result.summaryText.contains("No diagnostic pass/fail"))
    }

    @Test
    fun hrRecovery1MinReturnsInsufficientDataWhenWindowMissed() {
        val endMs = 1_000_000L
        val eval = ExtendedOpenScienceRules.evaluateHrRecovery1Min(
            ExtendedOpenScienceRules.HrRecoveryInput(
                workoutId = "wk-2",
                endEpochMs = endMs,
                peakBpm = 160.0,
                postWorkoutSamples = listOf(
                    ExtendedOpenScienceRules.HrSamplePoint(endMs + 10_000L, 150.0),
                    ExtendedOpenScienceRules.HrSamplePoint(endMs + 120_000L, 110.0),
                ),
            ),
        )
        assertTrue(eval is InsightEvaluation.InsufficientData)
    }

    @Test
    fun ruSatedCheckHandles4ObjectiveAnd6CompletePillars() {
        val partial = ExtendedOpenScienceRules.evaluateRuSatedCheck(
            ExtendedOpenScienceRules.RuSatedInput(
                dateIso = "2026-12-26",
                midpointSdMinutes = 20.0, // 2
                sleepMidpointHourLocal = 3.0, // 2
                efficiencyPct = 90.0, // 2
                durationMinutes = 480.0, // 2
            ),
        ) as InsightEvaluation.Computed
        assertEquals(8, partial.payload.objectiveScore)
        assertEquals(4, partial.payload.objectiveAvailableCount)
        assertEquals(0, partial.payload.subjectiveAvailableCount)
        assertNull(partial.payload.totalScore)

        val full = ExtendedOpenScienceRules.evaluateRuSatedCheck(
            ExtendedOpenScienceRules.RuSatedInput(
                dateIso = "2026-12-26",
                midpointSdMinutes = 20.0, // 2
                sleepMidpointHourLocal = 3.0, // 2
                efficiencyPct = 90.0, // 2
                durationMinutes = 480.0, // 2
                satisfactionRating = 2,
                alertnessRating = 1,
            ),
        ) as InsightEvaluation.Computed
        assertEquals(11, full.payload.totalScore)
        assertEquals(12, full.payload.totalMax)
    }

    @Test
    fun banisterTrimpMatchesSexSpecificFormulaAndExactDecay() {
        val male = ExtendedOpenScienceRules.evaluateBanisterTrimp(
            ExtendedOpenScienceRules.BanisterTrimpInput(
                workoutId = "w1",
                segments = listOf(ExtendedOpenScienceRules.HrDurationSegment(30.0, 150.0)),
                hrRestBpm = 50.0,
                hrMaxBpm = 190.0,
                biologicalSex = BiologicalSex.MALE,
            ),
        ) as InsightEvaluation.Computed
        val hrr = (150.0 - 50.0) / (190.0 - 50.0)
        val expectedMale = 30.0 * hrr * 0.64 * exp(1.92 * hrr)
        assertEquals(expectedMale, male.payload.trimp, 1e-6)
        assertTrue(male.result.summaryText.contains("bookkeeping", ignoreCase = true))

        val female = ExtendedOpenScienceRules.evaluateBanisterTrimp(
            ExtendedOpenScienceRules.BanisterTrimpInput(
                workoutId = "w2",
                segments = listOf(ExtendedOpenScienceRules.HrDurationSegment(30.0, 150.0)),
                hrRestBpm = 50.0,
                hrMaxBpm = 190.0,
                biologicalSex = BiologicalSex.FEMALE,
            ),
        ) as InsightEvaluation.Computed
        val expectedFemale = 30.0 * hrr * 0.86 * exp(1.67 * hrr)
        assertEquals(expectedFemale, female.payload.trimp, 1e-6)

        // Exact decay recurrence check
        val daily = (1..60).map { d ->
            ExtendedOpenScienceRules.DailyLoadEntry(
                dateIso = "2026-11-${d.toString().padStart(2, '0')}",
                load = if (d % 2 == 0) 60.0 else 0.0,
            )
        }
        val ff = ExtendedOpenScienceRules.evaluateFitnessFatigueForm(
            ExtendedOpenScienceRules.FitnessFatigueInput(daily, tauCtlDays = 42.0, tauAtlDays = 7.0),
        ) as InsightEvaluation.Computed
        assertEquals(60, ff.payload.series.size)
        val kCtl = 1.0 - exp(-1.0 / 42.0)
        val kAtl = 1.0 - exp(-1.0 / 7.0)
        var ctl = 0.0
        var atl = 0.0
        var lastTsb = 0.0
        for (e in daily) {
            lastTsb = ctl - atl
            ctl += kCtl * (e.load - ctl)
            atl += kAtl * (e.load - atl)
        }
        assertEquals(ctl, ff.payload.latest.ctl, 1e-6)
        assertEquals(atl, ff.payload.latest.atl, 1e-6)
        assertEquals(lastTsb, ff.payload.latest.tsb, 1e-6)
        assertTrue(ff.result.summaryText.contains("Training load bookkeeping"))
    }

    @Test
    fun fosterMonotonyGuardsZeroVarianceAndAllRestWeek() {
        val varied = ExtendedOpenScienceRules.evaluateFosterMonotonyStrain(
            ExtendedOpenScienceRules.FosterMonotonyInput(listOf(300.0, 0.0, 400.0, 150.0, 500.0, 0.0, 250.0)),
        ) as InsightEvaluation.Computed
        assertEquals(1600.0, varied.payload.weeklyTotal, 1e-6)
        assertNotNull(varied.payload.monotony)
        assertNotNull(varied.payload.strain)
        assertTrue(varied.result.summaryText.contains("Weekly variety check"))

        val zeroVar = ExtendedOpenScienceRules.evaluateFosterMonotonyStrain(
            ExtendedOpenScienceRules.FosterMonotonyInput(List(7) { 100.0 }),
        ) as InsightEvaluation.InsufficientData
        assertEquals(InsufficientDataReason.INVALID_INPUT, zeroVar.reason)
        assertEquals(700.0, zeroVar.partialPayload?.weeklyTotal!!, 1e-6)
        assertNull(zeroVar.partialPayload?.monotony)

        val allRest = ExtendedOpenScienceRules.evaluateFosterMonotonyStrain(
            ExtendedOpenScienceRules.FosterMonotonyInput(List(7) { 0.0 }),
        ) as InsightEvaluation.InsufficientData
        assertEquals(InsufficientDataReason.NO_DATA, allRest.reason)
    }

    @Test
    fun huntAndUthEnforceCaveatsAndRealVo2MaxPrecedence() {
        val hunt = ExtendedOpenScienceRules.evaluateHuntFitnessAge(
            ExtendedOpenScienceRules.HuntFitnessAgeInput(
                ageYears = 35,
                biologicalSex = BiologicalSex.MALE,
                waistCircumferenceCm = 85.0,
                rhrBpm = 58.0,
                huntActivityIndex = 15.0,
            ),
        ) as InsightEvaluation.Computed
        val expectedVo2 = 100.27 + (0.226 * 15.0) - (0.296 * 35) - (0.369 * 85.0) - (0.155 * 58.0)
        assertEquals(expectedVo2, hunt.payload.estimatedVo2Peak, 1e-6)
        assertTrue(hunt.result.summaryText.contains("Norwegian"))
        assertTrue(hunt.result.summaryText.contains("NOT cellular or biological age"))

        val uthSuppressed = ExtendedOpenScienceRules.evaluateUthVo2MaxRatio(
            ExtendedOpenScienceRules.UthVo2MaxInput(
                hrMaxBpm = 184.0,
                hrRestBpm = 58.0,
                hrMaxIsEstimated = true,
                hasSyncedVo2Max = true,
            ),
        )
        assertTrue(uthSuppressed is InsightEvaluation.InsufficientData)

        val uthComputed = ExtendedOpenScienceRules.evaluateUthVo2MaxRatio(
            ExtendedOpenScienceRules.UthVo2MaxInput(
                hrMaxBpm = 184.0,
                hrRestBpm = 58.0,
                hrMaxIsEstimated = true,
                hasSyncedVo2Max = false,
            ),
        ) as InsightEvaluation.Computed
        assertEquals(15.3 * (184.0 / 58.0), uthComputed.payload.estimatedVo2Max, 1e-6)
        assertTrue(uthComputed.result.summaryText.contains("n=10/n=36"))
        assertTrue(uthComputed.result.summaryText.contains("±8% SEE"))
    }
}
