package io.github.dasavarambharadwaj.healthplusplus

import io.github.dasavarambharadwaj.healthplusplus.features.explore.ExploreCatalog
import io.github.dasavarambharadwaj.healthplusplus.features.explore.ExploreRecordFormatter
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ActivityIntensityPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BasalMetabolicRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BloodGlucosePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BloodPressurePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BodyFatPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BodyTemperaturePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.CervicalMucusPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.CyclingCadenceSamplePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.CyclingPedalingCadencePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.DistancePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ElevationGainedPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.EmptyRecordPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.EnergyPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.FloorsClimbedPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateSamplePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateVariabilityPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeightPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HydrationPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.MassPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.MenstruationFlowPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.MindfulnessSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.NutritionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.OvulationTestPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.OxygenSaturationPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PlannedExerciseBlockPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PlannedExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PowerPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PowerSamplePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RespiratoryRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RestingHeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SexualActivityPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SkinTempDeltaPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SkinTemperaturePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SleepSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SleepStagePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SpeedPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SpeedSamplePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsCadencePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsCadenceSamplePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.Vo2MaxPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.WeightPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.WheelchairPushesPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class ExploreRecordFormatterTest {

    private val startMs = 1_735_000_000_000L
    private val endMs = startMs + 30 * 60_000L

    @Test
    fun catalogCoversAll42RecordTypesAcrossSevenNonSpecialCategoriesWithoutRecordNames() {
        assertEquals(7, ExploreCatalog.categories.size)
        assertTrue(ExploreCatalog.categories.none { it.isSpecialAccess })

        val flattened = ExploreCatalog.categories.flatMap(ExploreCatalog::typesForGroup)
        assertEquals(42, flattened.size)
        assertEquals(RecordTypeCode.entries.toSet(), flattened.toSet())

        for (type in RecordTypeCode.entries) {
            val title = ExploreCatalog.displayTitle(type)
            assertTrue("Title must be non-blank for $type", title.isNotBlank())
            assertFalse(
                "Primary title '$title' for $type must not contain Kotlin *Record class name",
                title.contains("Record", ignoreCase = true),
            )
        }
    }

    @Test
    fun formatsAll42PayloadTypesToHumanReadableRawValues() {
        val samplePayloads: Map<RecordTypeCode, Pair<String, String>> = mapOf(
            RecordTypeCode.STEPS to (
                RecordPayloadCodec.encode(StepsPayload.serializer(), StepsPayload(8420L)) to "8,420 steps"
                ),
            RecordTypeCode.STEPS_CADENCE to (
                RecordPayloadCodec.encode(
                    StepsCadencePayload.serializer(),
                    StepsCadencePayload(listOf(StepsCadenceSamplePayload(startMs, 170.0), StepsCadenceSamplePayload(endMs, 180.0))),
                ) to "175 steps/min"
                ),
            RecordTypeCode.DISTANCE to (
                RecordPayloadCodec.encode(DistancePayload.serializer(), DistancePayload(5432.0)) to "5.43 km"
                ),
            RecordTypeCode.ACTIVE_CALORIES_BURNED to (
                RecordPayloadCodec.encode(EnergyPayload.serializer(), EnergyPayload(412.4)) to "412 kcal"
                ),
            RecordTypeCode.TOTAL_CALORIES_BURNED to (
                RecordPayloadCodec.encode(EnergyPayload.serializer(), EnergyPayload(2140.0)) to "2,140 kcal"
                ),
            RecordTypeCode.ELEVATION_GAINED to (
                RecordPayloadCodec.encode(ElevationGainedPayload.serializer(), ElevationGainedPayload(124.5)) to "124.5 m"
                ),
            RecordTypeCode.FLOORS_CLIMBED to (
                RecordPayloadCodec.encode(FloorsClimbedPayload.serializer(), FloorsClimbedPayload(12.0)) to "12 floors"
                ),
            RecordTypeCode.SPEED to (
                RecordPayloadCodec.encode(
                    SpeedPayload.serializer(),
                    SpeedPayload(listOf(SpeedSamplePayload(startMs, 3.25))),
                ) to "3.25 m/s"
                ),
            RecordTypeCode.POWER to (
                RecordPayloadCodec.encode(
                    PowerPayload.serializer(),
                    PowerPayload(listOf(PowerSamplePayload(startMs, 240.0))),
                ) to "240 W"
                ),
            RecordTypeCode.CYCLING_PEDALING_CADENCE to (
                RecordPayloadCodec.encode(
                    CyclingPedalingCadencePayload.serializer(),
                    CyclingPedalingCadencePayload(listOf(CyclingCadenceSamplePayload(startMs, 88.0))),
                ) to "88 rpm"
                ),
            RecordTypeCode.WHEELCHAIR_PUSHES to (
                RecordPayloadCodec.encode(WheelchairPushesPayload.serializer(), WheelchairPushesPayload(1200L)) to "1,200 pushes"
                ),
            RecordTypeCode.EXERCISE_SESSION to (
                RecordPayloadCodec.encodeExerciseSession(
                    ExerciseSessionPayload(exerciseType = 56, title = "Morning Run"),
                ) to "Morning Run · 30 min"
                ),
            RecordTypeCode.PLANNED_EXERCISE_SESSION to (
                RecordPayloadCodec.encode(
                    PlannedExerciseSessionPayload.serializer(),
                    PlannedExerciseSessionPayload(
                        hasExplicitTime = true,
                        exerciseType = 56,
                        title = "Tempo Run",
                        blocks = listOf(PlannedExerciseBlockPayload(repetitions = 1)),
                    ),
                ) to "Tempo Run · 1 block"
                ),
            RecordTypeCode.ACTIVITY_INTENSITY to (
                RecordPayloadCodec.encode(
                    ActivityIntensityPayload.serializer(),
                    ActivityIntensityPayload(activityIntensityType = 1),
                ) to "Vigorous · 30 min"
                ),
            RecordTypeCode.HEART_RATE to (
                RecordPayloadCodec.encodeHeartRate(
                    HeartRatePayload(
                        listOf(
                            HeartRateSamplePayload(startMs, 58L),
                            HeartRateSamplePayload(endMs, 142L),
                        ),
                    ),
                ) to "58–142 bpm"
                ),
            RecordTypeCode.RESTING_HEART_RATE to (
                RecordPayloadCodec.encode(RestingHeartRatePayload.serializer(), RestingHeartRatePayload(52L)) to "52 bpm"
                ),
            RecordTypeCode.HEART_RATE_VARIABILITY_RMSSD to (
                RecordPayloadCodec.encode(HeartRateVariabilityPayload.serializer(), HeartRateVariabilityPayload(68.4)) to "68.4 ms"
                ),
            RecordTypeCode.VO2_MAX to (
                RecordPayloadCodec.encode(Vo2MaxPayload.serializer(), Vo2MaxPayload(49.2, measurementMethod = 2)) to "49.2 mL/kg/min"
                ),
            RecordTypeCode.RESPIRATORY_RATE to (
                RecordPayloadCodec.encode(RespiratoryRatePayload.serializer(), RespiratoryRatePayload(14.5)) to "14.5 br/min"
                ),
            RecordTypeCode.SLEEP_SESSION to (
                RecordPayloadCodec.encode(
                    SleepSessionPayload.serializer(),
                    SleepSessionPayload(stages = listOf(SleepStagePayload(startMs, endMs, stage = 5))),
                ) to "30m"
                ),
            RecordTypeCode.MINDFULNESS_SESSION to (
                RecordPayloadCodec.encode(
                    MindfulnessSessionPayload.serializer(),
                    MindfulnessSessionPayload(mindfulnessSessionType = 2),
                ) to "Breathing · 30 min"
                ),
            RecordTypeCode.WEIGHT to (
                RecordPayloadCodec.encode(WeightPayload.serializer(), WeightPayload(72.3)) to "72.3 kg"
                ),
            RecordTypeCode.HEIGHT to (
                RecordPayloadCodec.encode(HeightPayload.serializer(), HeightPayload(1.78)) to "1.78 m"
                ),
            RecordTypeCode.BODY_FAT to (
                RecordPayloadCodec.encode(BodyFatPayload.serializer(), BodyFatPayload(18.5)) to "18.5%"
                ),
            RecordTypeCode.LEAN_BODY_MASS to (
                RecordPayloadCodec.encode(MassPayload.serializer(), MassPayload(58.9)) to "58.9 kg"
                ),
            RecordTypeCode.BONE_MASS to (
                RecordPayloadCodec.encode(MassPayload.serializer(), MassPayload(3.12)) to "3.12 kg"
                ),
            RecordTypeCode.BODY_WATER_MASS to (
                RecordPayloadCodec.encode(MassPayload.serializer(), MassPayload(41.2)) to "41.2 kg"
                ),
            RecordTypeCode.BASAL_METABOLIC_RATE to (
                RecordPayloadCodec.encode(BasalMetabolicRatePayload.serializer(), BasalMetabolicRatePayload(1680.0, 81.3)) to "1,680 kcal/day"
                ),
            RecordTypeCode.BLOOD_PRESSURE to (
                RecordPayloadCodec.encode(
                    BloodPressurePayload.serializer(),
                    BloodPressurePayload(116.0, 74.0, bodyPosition = 2, measurementLocation = 3),
                ) to "116/74 mmHg"
                ),
            RecordTypeCode.OXYGEN_SATURATION to (
                RecordPayloadCodec.encode(OxygenSaturationPayload.serializer(), OxygenSaturationPayload(98.0)) to "98%"
                ),
            RecordTypeCode.BLOOD_GLUCOSE to (
                RecordPayloadCodec.encode(
                    BloodGlucosePayload.serializer(),
                    BloodGlucosePayload(5.2, specimenSource = 2, mealType = 1, relationToMeal = 2),
                ) to "5.2 mmol/L"
                ),
            RecordTypeCode.BODY_TEMPERATURE to (
                RecordPayloadCodec.encode(
                    BodyTemperaturePayload.serializer(),
                    BodyTemperaturePayload(36.7, measurementLocation = 4),
                ) to "36.7°C"
                ),
            RecordTypeCode.SKIN_TEMPERATURE to (
                RecordPayloadCodec.encode(
                    SkinTemperaturePayload.serializer(),
                    SkinTemperaturePayload(
                        baselineCelsius = 33.4,
                        measurementLocation = 3,
                        deltas = listOf(SkinTempDeltaPayload(startMs, 0.3)),
                    ),
                ) to "+0.3°C"
                ),
            RecordTypeCode.HYDRATION to (
                RecordPayloadCodec.encode(HydrationPayload.serializer(), HydrationPayload(0.5)) to "500 mL"
                ),
            RecordTypeCode.NUTRITION to (
                RecordPayloadCodec.encode(
                    NutritionPayload.serializer(),
                    NutritionPayload(name = "Oatmeal", mealType = 1, energyKilocalories = 350.0, proteinGrams = 14.0, ironGrams = 0.004),
                ) to "Oatmeal · 350 kcal · 14 g protein"
                ),
            RecordTypeCode.MENSTRUATION_PERIOD to (
                RecordPayloadCodec.encode(EmptyRecordPayload.serializer(), EmptyRecordPayload()) to "30m"
                ),
            RecordTypeCode.MENSTRUATION_FLOW to (
                RecordPayloadCodec.encode(MenstruationFlowPayload.serializer(), MenstruationFlowPayload(flow = 2)) to "Medium"
                ),
            RecordTypeCode.BASAL_BODY_TEMPERATURE to (
                RecordPayloadCodec.encode(
                    BodyTemperaturePayload.serializer(),
                    BodyTemperaturePayload(36.45, measurementLocation = 4),
                ) to "36.45°C"
                ),
            RecordTypeCode.OVULATION_TEST to (
                RecordPayloadCodec.encode(OvulationTestPayload.serializer(), OvulationTestPayload(result = 1)) to "Positive"
                ),
            RecordTypeCode.CERVICAL_MUCUS to (
                RecordPayloadCodec.encode(
                    CervicalMucusPayload.serializer(),
                    CervicalMucusPayload(appearance = 5, sensation = 1),
                ) to "Egg white · Light"
                ),
            RecordTypeCode.INTERMENSTRUAL_BLEEDING to (
                RecordPayloadCodec.encode(EmptyRecordPayload.serializer(), EmptyRecordPayload()) to "Logged"
                ),
            RecordTypeCode.SEXUAL_ACTIVITY to (
                RecordPayloadCodec.encode(SexualActivityPayload.serializer(), SexualActivityPayload(protectionUsed = 1)) to "Protected"
                ),
        )

        assertEquals(RecordTypeCode.entries.toSet(), samplePayloads.keys)
        for ((type, pair) in samplePayloads) {
            val (payloadJson, expectedPrimary) = pair
            val row = cachedRecord(
                recordId = "rec-${type.code}",
                typeCode = type,
                startTimeEpochMs = startMs,
                endTimeEpochMs = endMs,
                payloadJson = payloadJson,
            )
            val formatted = ExploreRecordFormatter.formatRecord(row, type, ZoneOffset.UTC)
            assertNotEquals(
                "Formatter must decode $type cleanly",
                ExploreRecordFormatter.RAW_VALUE_UNAVAILABLE,
                formatted.primary,
            )
            assertEquals("Unexpected formatted value for $type", expectedPrimary, formatted.primary)
            if (type == RecordTypeCode.NUTRITION) {
                assertTrue(formatted.detailLines.any { it == "Iron: 4 mg" })
            }
        }
    }

    @Test
    fun malformedJsonReturnsUnavailableWithoutCrashing() {
        val types = listOf(
            RecordTypeCode.STEPS,
            RecordTypeCode.HEART_RATE,
            RecordTypeCode.BLOOD_PRESSURE,
            RecordTypeCode.NUTRITION,
            RecordTypeCode.MENSTRUATION_PERIOD,
        )
        for (type in types) {
            val row = cachedRecord(
                recordId = "bad-${type.code}",
                typeCode = type,
                startTimeEpochMs = startMs,
                endTimeEpochMs = endMs,
                payloadJson = "{not-valid-json",
            )
            val formatted = ExploreRecordFormatter.formatRecord(row, type, ZoneOffset.UTC)
            assertEquals(ExploreRecordFormatter.RAW_VALUE_UNAVAILABLE, formatted.primary)
        }
    }

    @Test
    fun deviceLabelsAndProvenanceFallbackCleanlyAndOmitMissingMetadata() {
        assertEquals(
            "Samsung Galaxy Watch7",
            ExploreRecordFormatter.formatDeviceLabel("Samsung", "Galaxy Watch7", deviceType = 1),
        )
        assertEquals(
            "Watch",
            ExploreRecordFormatter.formatDeviceLabel(null, null, deviceType = 1),
        )
        assertEquals(
            "Phone",
            ExploreRecordFormatter.formatDeviceLabel("", " ", deviceType = 2),
        )
        assertEquals(
            "Fitness band",
            ExploreRecordFormatter.formatDeviceLabel(null, null, deviceType = 6),
        )
        assertNull(ExploreRecordFormatter.formatDeviceLabel(null, null, deviceType = 0))
        assertNull(ExploreRecordFormatter.formatDeviceLabel(null, null, deviceType = null))

        assertEquals(
            "com.example.fit · Automatic recording",
            ExploreRecordFormatter.formatProvenanceSummary(
                originPackage = "com.example.fit",
                manufacturer = null,
                model = null,
                deviceType = 0,
                recordingMethod = 2,
            ),
        )
        assertEquals(
            "com.example.watch · Watch · Active recording",
            ExploreRecordFormatter.formatProvenanceSummary(
                originPackage = "com.example.watch",
                manufacturer = null,
                model = null,
                deviceType = 1,
                recordingMethod = 1,
            ),
        )
    }
}
