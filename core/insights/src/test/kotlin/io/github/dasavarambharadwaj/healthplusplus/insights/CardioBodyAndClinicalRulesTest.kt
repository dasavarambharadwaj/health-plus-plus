package io.github.dasavarambharadwaj.healthplusplus.insights

import io.github.dasavarambharadwaj.healthplusplus.insights.rules.BiologicalSex
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.BodyCompositionRules
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.CardioRules
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.ClinicalReferenceRules
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsightEvaluation
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsufficientDataReason
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.UserProfileContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CardioBodyAndClinicalRulesTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 25)

    // --- Cardio #15, #16, #17 ---
    @Test
    fun friend2022LookupMatchesExactTableAndOmitsAge80Plus() {
        assertEquals(46.5, CardioRules.friend2022TreadmillMedian(25, BiologicalSex.MALE)!!, 1e-9)
        assertEquals(36.6, CardioRules.friend2022TreadmillMedian(25, BiologicalSex.FEMALE)!!, 1e-9)
        assertEquals(39.7, CardioRules.friend2022TreadmillMedian(35, BiologicalSex.MALE)!!, 1e-9)
        assertEquals(28.3, CardioRules.friend2022TreadmillMedian(35, BiologicalSex.FEMALE)!!, 1e-9)
        assertEquals(35.3, CardioRules.friend2022TreadmillMedian(45, BiologicalSex.MALE)!!, 1e-9)
        assertEquals(25.7, CardioRules.friend2022TreadmillMedian(45, BiologicalSex.FEMALE)!!, 1e-9)
        assertEquals(29.2, CardioRules.friend2022TreadmillMedian(55, BiologicalSex.MALE)!!, 1e-9)
        assertEquals(22.9, CardioRules.friend2022TreadmillMedian(55, BiologicalSex.FEMALE)!!, 1e-9)
        assertEquals(24.6, CardioRules.friend2022TreadmillMedian(65, BiologicalSex.MALE)!!, 1e-9)
        assertEquals(19.6, CardioRules.friend2022TreadmillMedian(65, BiologicalSex.FEMALE)!!, 1e-9)
        assertEquals(20.6, CardioRules.friend2022TreadmillMedian(75, BiologicalSex.MALE)!!, 1e-9)
        assertEquals(17.2, CardioRules.friend2022TreadmillMedian(75, BiologicalSex.FEMALE)!!, 1e-9)
        assertNull(CardioRules.friend2022TreadmillMedian(82, BiologicalSex.MALE))
        assertNull(CardioRules.friend2022TreadmillMedian(19, BiologicalSex.FEMALE))
        assertNull(CardioRules.friend2022TreadmillMedian(40, null))
    }

    @Test
    fun vo2MaxAndHrMaxFollowTanakaAndOverrideRules() {
        val samples = listOf(
            CardioRules.Vo2MaxSample(today.minusDays(30), 40.0, CardioRules.Vo2MaxMethod.HEART_RATE_RATIO),
            CardioRules.Vo2MaxSample(today, 42.5, CardioRules.Vo2MaxMethod.HEART_RATE_RATIO),
        )
        val eval = CardioRules.evaluateVo2MaxFriendReference(
            CardioRules.Vo2MaxInput(samples, today, UserProfileContext(ageYears = 35, biologicalSex = BiologicalSex.MALE)),
        ).requireComputed()
        assertEquals(2.5, eval.payload.trendDelta!!, 1e-9)
        assertEquals(39.7, eval.payload.friendMedian!!, 1e-9)

        val tanaka = CardioRules.evaluateHrMax(UserProfileContext(ageYears = 40)).requireComputed()
        assertEquals(180.0, tanaka.payload.hrMaxBpm, 1e-9)
        assertEquals("tanaka_2001", tanaka.payload.source)

        val override = CardioRules.evaluateHrMax(
            UserProfileContext(ageYears = 40, measuredHrMaxBpm = 192.0),
        ).requireComputed()
        assertEquals(192.0, override.payload.hrMaxBpm, 1e-9)
        assertEquals("measured", override.payload.source)
    }

    @Test
    fun cardioRhrBandFlagsAthleteCaveatBelow60() {
        val athlete = (0L until 14L).map { today.minusDays(it) to 52.0 }
        val eval = CardioRules.evaluateRhrReferenceBand(
            CardioRules.CardioRhrInput(athlete, today),
        ).requireComputed()
        assertEquals(CardioRules.RhrReferenceBand.BELOW_TYPICAL, eval.payload.band)
        assertTrue(eval.payload.athleteCaveat)
    }

    // --- Body Composition #22–#26 ---
    @Test
    fun bodyCompositionRulesMatchWhoBmiGallagherAndMifflinStJeor() {
        val weights = (0L until 6L).map { today.minusDays(it * 2) to 75.0 }
        val wTrend = BodyCompositionRules.evaluateWeightRollingTrend(
            BodyCompositionRules.WeightTrendInput(weights, today),
        ).requireComputed()
        assertEquals(75.0, wTrend.payload.latestKg, 1e-9)

        val bmi = BodyCompositionRules.evaluateBmiReference(
            BodyCompositionRules.BmiInput(weights, heightMeters = 1.75, referenceDate = today),
        ).requireComputed()
        assertEquals(75.0 / (1.75 * 1.75), bmi.payload.bmi, 1e-9)
        assertEquals("Healthy weight", bmi.payload.category)

        val bmiUnder20 = BodyCompositionRules.evaluateBmiReference(
            BodyCompositionRules.BmiInput(weights, heightMeters = 1.75, referenceDate = today, profile = UserProfileContext(ageYears = 18)),
        ).requireInsufficient()
        assertEquals(InsufficientDataReason.UNSUPPORTED_AGE, bmiUnder20.reason)

        // Gallagher 2000 spot checks
        assertEquals("Healthy-equivalent", BodyCompositionRules.gallagher2000Band(19.9, 30, BiologicalSex.MALE))
        assertEquals("High", BodyCompositionRules.gallagher2000Band(20.0, 30, BiologicalSex.MALE))
        assertEquals("Very high", BodyCompositionRules.gallagher2000Band(39.0, 30, BiologicalSex.FEMALE))
        assertNull(BodyCompositionRules.gallagher2000Band(18.0, 80, BiologicalSex.MALE))
        assertNull(BodyCompositionRules.gallagher2000Band(18.0, 19, BiologicalSex.MALE))

        val bfNoAge = BodyCompositionRules.evaluateBodyFatReference(
            BodyCompositionRules.BodyFatInput((0L until 4L).map { today.minusDays(it) to 18.0 }, today),
        ).requireComputed()
        assertTrue(bfNoAge.payload.gallagherBand.contains("personal trend only"))

        val comp = BodyCompositionRules.evaluateCompositionPersonalTrend(
            BodyCompositionRules.CompositionTrendInput(
                BodyCompositionRules.CompositionMetricType.BONE_MASS,
                (0L until 6L).map { today.minusDays(it * 10) to 3.2 },
                today,
            ),
        ).requireComputed()
        assertEquals(3.2, comp.payload.latestKg, 1e-9)

        // Mifflin-St Jeor: Male 80kg, 180cm, 30y => 800 + 1125 - 150 + 5 = 1780 kcal/day
        val bmrMale = BodyCompositionRules.evaluateBmrMifflinStJeor(
            BodyCompositionRules.BmrInput(
                recordedKcalDay = null,
                dailyWeightsKg = listOf(today to 80.0),
                heightMeters = 1.80,
                referenceDate = today,
                profile = UserProfileContext(ageYears = 30, biologicalSex = BiologicalSex.MALE),
            ),
        ).requireComputed()
        assertEquals(1780.0, bmrMale.payload.estimatedKcalDay!!, 1e-9)
        // Female: 800 + 1125 - 150 - 161 = 1614 kcal/day
        val bmrFemale = BodyCompositionRules.evaluateBmrMifflinStJeor(
            BodyCompositionRules.BmrInput(
                recordedKcalDay = null,
                dailyWeightsKg = listOf(today to 80.0),
                heightMeters = 1.80,
                referenceDate = today,
                profile = UserProfileContext(ageYears = 30, biologicalSex = BiologicalSex.FEMALE),
            ),
        ).requireComputed()
        assertEquals(1614.0, bmrFemale.payload.estimatedKcalDay!!, 1e-9)
    }

    // --- Clinical #27–#33 ---
    @Test
    fun bpAhaAcc2025CategoriesMatchBoundaries() {
        assertEquals(ClinicalReferenceRules.BpCategory.NORMAL, ClinicalReferenceRules.classifyBp(119.0, 79.0))
        assertEquals(ClinicalReferenceRules.BpCategory.ELEVATED, ClinicalReferenceRules.classifyBp(120.0, 79.0))
        assertEquals(ClinicalReferenceRules.BpCategory.STAGE_1, ClinicalReferenceRules.classifyBp(120.0, 80.0))
        assertEquals(ClinicalReferenceRules.BpCategory.STAGE_1, ClinicalReferenceRules.classifyBp(139.0, 89.0))
        assertEquals(ClinicalReferenceRules.BpCategory.STAGE_2, ClinicalReferenceRules.classifyBp(140.0, 75.0))
        assertEquals(ClinicalReferenceRules.BpCategory.STAGE_2, ClinicalReferenceRules.classifyBp(180.0, 120.0))
        assertEquals(ClinicalReferenceRules.BpCategory.SEVERE_CRISIS, ClinicalReferenceRules.classifyBp(181.0, 110.0))
        assertEquals(ClinicalReferenceRules.BpCategory.SEVERE_CRISIS, ClinicalReferenceRules.classifyBp(170.0, 121.0))

        val readings = listOf(
            ClinicalReferenceRules.BpReading(today.minusDays(2), 182.0, 115.0, "sitting"),
            ClinicalReferenceRules.BpReading(today.minusDays(1), 181.0, 112.0, "sitting"),
            ClinicalReferenceRules.BpReading(today, 185.0, 118.0, "sitting"),
        )
        val eval = ClinicalReferenceRules.evaluateBpReference(
            ClinicalReferenceRules.BpReferenceInput(readings, today),
        ).requireComputed()
        assertEquals(ClinicalReferenceRules.BpCategory.SEVERE_CRISIS, eval.payload.category)
        assertTrue(eval.payload.urgentNotice.isNotBlank())
    }

    @Test
    fun spo2AndGlucoseReferenceHandleBoundariesAndContexts() {
        assertEquals(ClinicalReferenceRules.Spo2Band.TYPICAL, ClinicalReferenceRules.classifySpo2(95.0))
        assertEquals(ClinicalReferenceRules.Spo2Band.LOWER_THAN_TYPICAL, ClinicalReferenceRules.classifySpo2(94.9))
        assertEquals(ClinicalReferenceRules.Spo2Band.LOWER_THAN_TYPICAL, ClinicalReferenceRules.classifySpo2(90.0))
        assertEquals(ClinicalReferenceRules.Spo2Band.SEVERELY_LOW, ClinicalReferenceRules.classifySpo2(89.9))

        val fastingCapillary = ClinicalReferenceRules.evaluateGlucoseReference(
            ClinicalReferenceRules.GlucoseReferenceInput(
                ClinicalReferenceRules.GlucoseReading(
                    date = today,
                    valueMgDl = 108.0,
                    relationToMeal = ClinicalReferenceRules.GlucoseRelationToMeal.FASTING,
                    specimenSource = ClinicalReferenceRules.GlucoseSpecimenSource.CAPILLARY_BLOOD,
                ),
            ),
        ).requireComputed()
        assertTrue(fastingCapillary.payload.band.contains("100–125"))
        assertTrue(fastingCapillary.payload.specimenNote.contains("Non-plasma"))

        val unknownCtx = ClinicalReferenceRules.evaluateGlucoseReference(
            ClinicalReferenceRules.GlucoseReferenceInput(
                ClinicalReferenceRules.GlucoseReading(
                    date = today,
                    valueMgDl = 108.0,
                    relationToMeal = ClinicalReferenceRules.GlucoseRelationToMeal.UNKNOWN,
                ),
            ),
        ).requireInsufficient()
        assertEquals(InsufficientDataReason.UNMAPPED_CONTEXT, unknownCtx.reason)
    }

    @Test
    fun cgmTirEnforcesDensityGateSpecimenTypeAndNestedSubsets() {
        // 10 readings: 1 <54, 1 60 (<70), 6 in [70, 180], 1 200 (>180), 1 280 (>250)
        val cgmReadings = listOf(50.0, 60.0, 90.0, 100.0, 110.0, 120.0, 140.0, 180.0, 200.0, 280.0).map { v ->
            ClinicalReferenceRules.GlucoseReading(
                date = today,
                valueMgDl = v,
                specimenSource = ClinicalReferenceRules.GlucoseSpecimenSource.INTERSTITIAL_FLUID,
            )
        }
        val eval = ClinicalReferenceRules.evaluateCgmTir(
            ClinicalReferenceRules.CgmTirInput(cgmReadings, today, cgmSampleDensity = 0.70),
        ).requireComputed()
        assertEquals(20.0, eval.payload.tbr70Pct, 1e-9)
        assertEquals(10.0, eval.payload.tbr54SubsetPct, 1e-9)
        assertEquals(60.0, eval.payload.tirPct, 1e-9)
        assertEquals(20.0, eval.payload.tar180Pct, 1e-9)
        assertEquals(10.0, eval.payload.tar250SubsetPct, 1e-9)
        // Disjoint primary buckets sum strictly to 100%
        assertEquals(100.0, eval.payload.tbr70Pct + eval.payload.tirPct + eval.payload.tar180Pct, 1e-9)

        val lowDensity = ClinicalReferenceRules.evaluateCgmTir(
            ClinicalReferenceRules.CgmTirInput(cgmReadings, today, cgmSampleDensity = 0.69),
        ).requireInsufficient()
        assertEquals(InsufficientDataReason.LOW_CGM_DENSITY, lowDensity.reason)

        val capillary = listOf(
            ClinicalReferenceRules.GlucoseReading(
                date = today,
                valueMgDl = 100.0,
                specimenSource = ClinicalReferenceRules.GlucoseSpecimenSource.CAPILLARY_BLOOD,
            ),
        )
        val nonCgm = ClinicalReferenceRules.evaluateCgmTir(
            ClinicalReferenceRules.CgmTirInput(capillary, today, cgmSampleDensity = 1.0),
        ).requireInsufficient()
        assertEquals(InsufficientDataReason.NON_CGM_SPECIMEN, nonCgm.reason)
    }

    @Test
    fun bodyTempRespRateAndRhrFlagMatchGenevaAndClinicalRanges() {
        val oral = (0L..2L).map {
            ClinicalReferenceRules.BodyTempSample(today.minusDays(it), 37.0, ClinicalReferenceRules.BodyTempLocation.ORAL)
        }
        val evalOral = ClinicalReferenceRules.evaluateBodyTempReference(
            ClinicalReferenceRules.BodyTempInput(oral, today),
        ).requireComputed()
        assertEquals(true, evalOral.payload.withinSiteRange)
        assertFalse(evalOral.payload.feverRefFlag)
        assertEquals("35.73–37.41°C", evalOral.payload.siteRange)

        val unmapped = (0L..2L).map {
            ClinicalReferenceRules.BodyTempSample(today.minusDays(it), 38.2, ClinicalReferenceRules.BodyTempLocation.FOREHEAD)
        }
        val evalUnmapped = ClinicalReferenceRules.evaluateBodyTempReference(
            ClinicalReferenceRules.BodyTempInput(unmapped, today),
        ).requireComputed()
        assertNull(evalUnmapped.payload.withinSiteRange)
        assertTrue(evalUnmapped.payload.feverRefFlag)

        val rr = (0L until 7L).map { today.minusDays(it) to 16.0 }
        val rrEval = ClinicalReferenceRules.evaluateRespRateReferenceBand(
            ClinicalReferenceRules.ClinicalRespRateInput(rr, today),
        ).requireComputed()
        assertEquals(ClinicalReferenceRules.RespRateBand.TYPICAL_ADULT, rrEval.payload.band)

        val rhr = (0L until 7L).map { today.minusDays(it) to 72.0 }
        val rhrEval = ClinicalReferenceRules.evaluateRhrReferenceFlag(
            ClinicalReferenceRules.ClinicalRhrFlagInput(rhr, today),
        ).requireComputed()
        assertEquals(CardioRules.RhrReferenceBand.TYPICAL_ADULT, rhrEval.payload.band)
    }
}
