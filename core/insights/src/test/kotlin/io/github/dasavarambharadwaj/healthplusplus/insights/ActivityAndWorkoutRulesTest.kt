package io.github.dasavarambharadwaj.healthplusplus.insights

import io.github.dasavarambharadwaj.healthplusplus.insights.rules.ActivityRules
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsightEvaluation
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsufficientDataReason
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.UserProfileContext
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.WorkoutRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ActivityAndWorkoutRulesTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 25)

    // --- Activity #1 ---
    @Test
    fun mvpaWeeklyBandsAndPartialWeekFlag() {
        val meets = ActivityRules.evaluateMvpaWeekly(
            ActivityRules.MvpaWeeklyInput(
                dailyRecords = listOf(
                    ActivityRules.DailyIntensityMinutes(today, moderateMinutes = 100.0, vigorousMinutes = 25.0),
                ),
                referenceDate = today,
            ),
        )
        assertTrue(meets is InsightEvaluation.Computed)
        val p = meets.requireComputed().payload
        assertEquals(150.0, p.equivalentMinutes, 1e-9)
        assertEquals(ActivityRules.MvpaBand.MEETS_GUIDELINE, p.band)
        assertTrue(p.partialWeek)
        assertEquals(1, p.coveredDays)

        val above = ActivityRules.evaluateMvpaWeekly(
            ActivityRules.MvpaWeeklyInput(
                dailyRecords = (0L..6L).map {
                    ActivityRules.DailyIntensityMinutes(today.minusDays(it), moderateMinutes = 30.0, vigorousMinutes = 10.0)
                },
                referenceDate = today,
            ),
        ).requireComputed()
        assertEquals(350.0, above.payload.equivalentMinutes, 1e-9)
        assertEquals(ActivityRules.MvpaBand.ABOVE_GUIDELINE, above.payload.band)
        assertFalse(above.payload.partialWeek)

        val below = ActivityRules.evaluateMvpaWeekly(
            ActivityRules.MvpaWeeklyInput(
                dailyRecords = listOf(ActivityRules.DailyIntensityMinutes(today, 100.0, 24.9)),
                referenceDate = today,
            ),
        ).requireComputed()
        assertEquals(ActivityRules.MvpaBand.BELOW_GUIDELINE, below.payload.band)

        val zero = ActivityRules.evaluateMvpaWeekly(
            ActivityRules.MvpaWeeklyInput(
                dailyRecords = listOf(ActivityRules.DailyIntensityMinutes(today, 0.0, 0.0)),
                referenceDate = today,
            ),
        ).requireComputed()
        assertEquals(ActivityRules.MvpaBand.NONE, zero.payload.band)

        val denied = ActivityRules.evaluateMvpaWeekly(
            ActivityRules.MvpaWeeklyInput(emptyList(), today, permissionGranted = false),
        ).requireInsufficient()
        assertEquals(InsufficientDataReason.PERMISSION_DENIED, denied.reason)
    }

    // --- Activity #2 ---
    @Test
    fun stepsDailyUses7000DefaultAgeBandsAndNeverMergesWheelchairPushes() {
        val series = (0L until 20L).map { ActivityRules.DailySteps(today.minusDays(it), 7_000L) }
        val defaultEval = ActivityRules.evaluateStepsDaily(
            ActivityRules.StepsDailyInput(series, today, wheelchairPushesToday = 2_500L),
        ).requireComputed()
        assertEquals(7_000L, defaultEval.payload.todaySteps)
        assertEquals(7_000, defaultEval.payload.effectiveTargetSteps)
        assertEquals(2_500L, defaultEval.payload.wheelchairPushesToday)
        assertFalse(defaultEval.payload.ageStratified)
        assertTrue(defaultEval.payload.referenceBand.contains("7,000"))

        val older = ActivityRules.evaluateStepsDaily(
            ActivityRules.StepsDailyInput(
                dailySteps = series,
                referenceDate = today,
                profile = UserProfileContext(ageYears = 65),
            ),
        ).requireComputed()
        assertTrue(older.payload.ageStratified)
        assertTrue(older.payload.referenceBand.contains("6,000–8,000"))

        val custom = ActivityRules.evaluateStepsDaily(
            ActivityRules.StepsDailyInput(
                dailySteps = series,
                referenceDate = today,
                profile = UserProfileContext(customDailyStepTarget = 8_500),
            ),
        ).requireComputed()
        assertEquals(8_500, custom.payload.effectiveTargetSteps)

        val insufficient = ActivityRules.evaluateStepsDaily(
            ActivityRules.StepsDailyInput(listOf(ActivityRules.DailySteps(today, 4_200L)), today),
        ).requireInsufficient()
        assertEquals(InsufficientDataReason.INSUFFICIENT_BASELINE, insufficient.reason)
        assertEquals(4_200L, insufficient.partialPayload!!.todaySteps)
    }

    // --- Activity #3 ---
    @Test
    fun cadenceIntensityUsesHalfOpenIntervals() {
        val samples = listOf(
            ActivityRules.CadenceSample(today, 99.9, 10.0),
            ActivityRules.CadenceSample(today, 100.0, 15.0),
            ActivityRules.CadenceSample(today.minusDays(1), 129.9, 10.0),
            ActivityRules.CadenceSample(today.minusDays(2), 130.0, 12.0),
        )
        val eval = ActivityRules.evaluateCadenceIntensity(
            ActivityRules.CadenceIntensityInput(samples, today),
        ).requireComputed()
        assertEquals(25.0, eval.payload.estModerateMin, 1e-9)
        assertEquals(12.0, eval.payload.estVigorousMin, 1e-9)
        assertEquals("cadence_heuristic", eval.payload.methodTag)

        val sparse = ActivityRules.evaluateCadenceIntensity(
            ActivityRules.CadenceIntensityInput(
                listOf(ActivityRules.CadenceSample(today, 110.0, 10.0)),
                today,
            ),
        ).requireInsufficient()
        assertEquals(InsufficientDataReason.INSUFFICIENT_BASELINE, sparse.reason)
    }

    // --- Activity #4 ---
    @Test
    fun activeEnergyBaselineComputesDeltaAndFallback() {
        val data = (0L until 14L).map { today.minusDays(it) to if (it == 0L) 600.0 else 400.0 }
        val eval = ActivityRules.evaluateActiveEnergyBaseline(
            ActivityRules.ActiveEnergyInput(data, today),
        ).requireComputed()
        assertEquals(600.0, eval.payload.todayKcal, 1e-9)
        assertNotNull(eval.payload.baselineAvgKcal)
        assertTrue(eval.payload.pctDelta!! > 0.0)

        val shortHistory = ActivityRules.evaluateActiveEnergyBaseline(
            ActivityRules.ActiveEnergyInput(listOf(today to 500.0), today),
        ).requireInsufficient()
        assertEquals(InsufficientDataReason.INSUFFICIENT_BASELINE, shortHistory.reason)
        assertEquals(500.0, shortHistory.partialPayload!!.todayKcal, 1e-9)
    }

    // --- Workouts #18 ---
    @Test
    fun hrrZoneMinutesUsesKarvonenAndNonOverlappingHrMaxFallback() {
        // age 40 => Tanaka HRmax = 208 - 28 = 180; RHR = 60 => HRR = 120
        val rhr = (0L until 5L).map { today.minusDays(it) to 60.0 }
        val samples = listOf(
            WorkoutRules.HrZoneSample(107.0, 10.0), // (107-60)/120 = 0.3917 => light
            WorkoutRules.HrZoneSample(108.0, 10.0), // 0.40 => mod
            WorkoutRules.HrZoneSample(132.0, 10.0), // 0.60 => vig
            WorkoutRules.HrZoneSample(168.0, 10.0), // 0.90 => near-max
        )
        val hrr = WorkoutRules.evaluateHrrZoneMinutes(
            WorkoutRules.HrrZoneInput(samples, rhr, today, UserProfileContext(ageYears = 40)),
        ).requireComputed()
        assertEquals(WorkoutRules.HrZoneMethod.HRR_KARVONEN, hrr.payload.method)
        assertEquals(10.0, hrr.payload.lightMin, 1e-9)
        assertEquals(10.0, hrr.payload.moderateMin, 1e-9)
        assertEquals(10.0, hrr.payload.vigorousMin, 1e-9)
        assertEquals(10.0, hrr.payload.nearMaxMin, 1e-9)

        // Fallback %HRmax (HRmax = 200 measured, no RHR): <50%, [50%, 70%), [70%, 85%], >85%
        val fbSamples = listOf(
            WorkoutRules.HrZoneSample(99.9, 5.0),  // light
            WorkoutRules.HrZoneSample(100.0, 5.0), // mod
            WorkoutRules.HrZoneSample(139.9, 5.0), // mod
            WorkoutRules.HrZoneSample(140.0, 5.0), // vig (70% belongs to vig, no overlap!)
            WorkoutRules.HrZoneSample(170.0, 5.0), // vig (85% inclusive)
            WorkoutRules.HrZoneSample(170.1, 5.0), // near-max
        )
        val fb = WorkoutRules.evaluateHrrZoneMinutes(
            WorkoutRules.HrrZoneInput(fbSamples, emptyList(), today, UserProfileContext(measuredHrMaxBpm = 200.0)),
        ).requireComputed()
        assertEquals(WorkoutRules.HrZoneMethod.HRMAX_FALLBACK, fb.payload.method)
        assertEquals(5.0, fb.payload.lightMin, 1e-9)
        assertEquals(10.0, fb.payload.moderateMin, 1e-9)
        assertEquals(10.0, fb.payload.vigorousMin, 1e-9)
        assertEquals(5.0, fb.payload.nearMaxMin, 1e-9)

        val missingDemo = WorkoutRules.evaluateHrrZoneMinutes(
            WorkoutRules.HrrZoneInput(fbSamples, emptyList(), today, UserProfileContext()),
        ).requireInsufficient()
        assertEquals(InsufficientDataReason.MISSING_DEMOGRAPHICS, missingDemo.reason)
    }

    // --- Workouts #19 ---
    @Test
    fun srpeSessionLoadValidatesCr10Bounds() {
        val latest = WorkoutRules.ExerciseSessionEntry(today, durationMinutes = 60.0, rateOfPerceivedExertion = 7.0)
        val history = listOf(
            latest,
            WorkoutRules.ExerciseSessionEntry(today.minusDays(10), 40.0, 5.0),
        )
        val eval = WorkoutRules.evaluateSrpeSessionLoad(
            WorkoutRules.SrpeSessionInput(latest, history, today),
        ).requireComputed()
        assertEquals(420.0, eval.payload.sessionLoadAu, 1e-9)
        assertEquals(420.0, eval.payload.weeklyLoadAu, 1e-9)
        assertEquals(310.0, eval.payload.baselineAvgAu!!, 1e-9)

        val outOfRange = WorkoutRules.evaluateSrpeSessionLoad(
            WorkoutRules.SrpeSessionInput(
                WorkoutRules.ExerciseSessionEntry(today, 30.0, rateOfPerceivedExertion = 12.0),
                emptyList(),
                today,
            ),
        ).requireInsufficient()
        assertEquals(InsufficientDataReason.OUT_OF_RANGE_SCALE, outOfRange.reason)

        val missing = WorkoutRules.evaluateSrpeSessionLoad(
            WorkoutRules.SrpeSessionInput(
                WorkoutRules.ExerciseSessionEntry(today, 30.0, rateOfPerceivedExertion = null),
                emptyList(),
                today,
            ),
        ).requireInsufficient()
        assertEquals(InsufficientDataReason.NO_DATA, missing.reason)
    }

    // --- Workouts #20 ---
    @Test
    fun weeklyVolumeTrendUsesUncoupled35dAndEmitsSrpeFields() {
        val sessions = listOf(
            WorkoutRules.ExerciseSessionEntry(today, 60.0, rateOfPerceivedExertion = 5.0),
            WorkoutRules.ExerciseSessionEntry(today.minusDays(10), 100.0, rateOfPerceivedExertion = 4.0),
            WorkoutRules.ExerciseSessionEntry(today.minusDays(17), 100.0, rateOfPerceivedExertion = 4.0),
            WorkoutRules.ExerciseSessionEntry(today.minusDays(24), 100.0, rateOfPerceivedExertion = 4.0),
        )
        val eval = WorkoutRules.evaluateWeeklyVolumeTrend(
            WorkoutRules.WeeklyVolumeInput(sessions, today),
        ).requireComputed()
        assertEquals(60.0, eval.payload.current7dMin, 1e-9)
        assertEquals(100.0, eval.payload.prior4wAvgMin!!, 1e-9)
        assertEquals(-40.0, eval.payload.pctDelta!!, 1e-9)
        assertEquals(300.0, eval.payload.current7dLoadAu!!, 1e-9)
        assertEquals(400.0, eval.payload.prior4wAvgLoadAu!!, 1e-9)
        assertEquals(-25.0, eval.payload.loadPctDelta!!, 1e-9)
        assertEquals("weeks", eval.payload.unit)
        assertFalse(eval.result.summaryText.contains("ACWR"))
    }

    // --- Workouts #21 ---
    @Test
    fun strengthDaysCountsDistinctCalendarDaysAndHandlesZeroNeutrally() {
        val zero = WorkoutRules.evaluateStrengthDaysWeekly(
            WorkoutRules.StrengthDaysInput(emptyList(), today),
        ).requireComputed()
        assertEquals(0, zero.payload.strengthDays)
        assertFalse(zero.payload.meetsGuideline)

        val twoOnSameDay = listOf(
            WorkoutRules.ExerciseSessionEntry(today, 30.0, isStrength = true),
            WorkoutRules.ExerciseSessionEntry(today, 25.0, isStrength = true),
            WorkoutRules.ExerciseSessionEntry(today.minusDays(2), 45.0, isStrength = true),
        )
        val eval = WorkoutRules.evaluateStrengthDaysWeekly(
            WorkoutRules.StrengthDaysInput(twoOnSameDay, today),
        ).requireComputed()
        assertEquals(2, eval.payload.strengthDays)
        assertTrue(eval.payload.meetsGuideline)
    }
}
