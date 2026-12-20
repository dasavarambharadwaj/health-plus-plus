package io.github.dasavarambharadwaj.healthplusplus.healthdata.sync

import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ActivityIntensityRecord
import androidx.health.connect.client.records.BasalBodyTemperatureRecord
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.BloodGlucoseRecord
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.BodyTemperatureRecord
import androidx.health.connect.client.records.BodyWaterMassRecord
import androidx.health.connect.client.records.BoneMassRecord
import androidx.health.connect.client.records.CervicalMucusRecord
import androidx.health.connect.client.records.CyclingPedalingCadenceRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.ExerciseCompletionGoal
import androidx.health.connect.client.records.ExercisePerformanceTarget
import androidx.health.connect.client.records.ExerciseRouteResult
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.FloorsClimbedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.IntermenstrualBleedingRecord
import androidx.health.connect.client.records.LeanBodyMassRecord
import androidx.health.connect.client.records.MenstruationFlowRecord
import androidx.health.connect.client.records.MenstruationPeriodRecord
import androidx.health.connect.client.records.MindfulnessSessionRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.OvulationTestRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.PlannedExerciseSessionRecord
import androidx.health.connect.client.records.PowerRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SexualActivityRecord
import androidx.health.connect.client.records.SkinTemperatureRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsCadenceRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.Vo2MaxRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.WheelchairPushesRecord
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ActivityIntensityPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BasalMetabolicRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BloodGlucosePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BloodPressurePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BodyFatPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BodyTemperaturePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.CURRENT_PAYLOAD_VERSION
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.CervicalMucusPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.CompletionGoalPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.CyclingCadenceSamplePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.CyclingPedalingCadencePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.DistancePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ElevationGainedPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.EmptyRecordPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.EnergyPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseLapPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseRouteStatus
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSegmentPayload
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
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PerformanceTargetPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PlannedExerciseBlockPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PlannedExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PlannedExerciseStepPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PowerPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PowerSamplePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordEntryEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RespiratoryRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RestingHeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RoutePointPayload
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
import kotlin.reflect.KClass

/**
 * Clean-room public-getter mapper for all 42 non-FHIR Health Connect `*Record` classes (`AD-6`).
 * Uses zero reflection and zero internal constructors.
 */
internal object HealthRecordMapper {

    fun recordClassFor(code: RecordTypeCode): KClass<out Record> = when (code) {
        RecordTypeCode.STEPS -> StepsRecord::class
        RecordTypeCode.STEPS_CADENCE -> StepsCadenceRecord::class
        RecordTypeCode.DISTANCE -> DistanceRecord::class
        RecordTypeCode.ACTIVE_CALORIES_BURNED -> ActiveCaloriesBurnedRecord::class
        RecordTypeCode.TOTAL_CALORIES_BURNED -> TotalCaloriesBurnedRecord::class
        RecordTypeCode.ELEVATION_GAINED -> ElevationGainedRecord::class
        RecordTypeCode.FLOORS_CLIMBED -> FloorsClimbedRecord::class
        RecordTypeCode.SPEED -> SpeedRecord::class
        RecordTypeCode.POWER -> PowerRecord::class
        RecordTypeCode.CYCLING_PEDALING_CADENCE -> CyclingPedalingCadenceRecord::class
        RecordTypeCode.WHEELCHAIR_PUSHES -> WheelchairPushesRecord::class
        RecordTypeCode.EXERCISE_SESSION -> ExerciseSessionRecord::class
        RecordTypeCode.PLANNED_EXERCISE_SESSION -> PlannedExerciseSessionRecord::class
        RecordTypeCode.ACTIVITY_INTENSITY -> ActivityIntensityRecord::class
        RecordTypeCode.HEART_RATE -> HeartRateRecord::class
        RecordTypeCode.RESTING_HEART_RATE -> RestingHeartRateRecord::class
        RecordTypeCode.HEART_RATE_VARIABILITY_RMSSD -> HeartRateVariabilityRmssdRecord::class
        RecordTypeCode.VO2_MAX -> Vo2MaxRecord::class
        RecordTypeCode.RESPIRATORY_RATE -> RespiratoryRateRecord::class
        RecordTypeCode.SLEEP_SESSION -> SleepSessionRecord::class
        RecordTypeCode.MINDFULNESS_SESSION -> MindfulnessSessionRecord::class
        RecordTypeCode.WEIGHT -> WeightRecord::class
        RecordTypeCode.HEIGHT -> HeightRecord::class
        RecordTypeCode.BODY_FAT -> BodyFatRecord::class
        RecordTypeCode.LEAN_BODY_MASS -> LeanBodyMassRecord::class
        RecordTypeCode.BONE_MASS -> BoneMassRecord::class
        RecordTypeCode.BODY_WATER_MASS -> BodyWaterMassRecord::class
        RecordTypeCode.BASAL_METABOLIC_RATE -> BasalMetabolicRateRecord::class
        RecordTypeCode.BLOOD_PRESSURE -> BloodPressureRecord::class
        RecordTypeCode.OXYGEN_SATURATION -> OxygenSaturationRecord::class
        RecordTypeCode.BLOOD_GLUCOSE -> BloodGlucoseRecord::class
        RecordTypeCode.BODY_TEMPERATURE -> BodyTemperatureRecord::class
        RecordTypeCode.SKIN_TEMPERATURE -> SkinTemperatureRecord::class
        RecordTypeCode.HYDRATION -> HydrationRecord::class
        RecordTypeCode.NUTRITION -> NutritionRecord::class
        RecordTypeCode.MENSTRUATION_PERIOD -> MenstruationPeriodRecord::class
        RecordTypeCode.MENSTRUATION_FLOW -> MenstruationFlowRecord::class
        RecordTypeCode.BASAL_BODY_TEMPERATURE -> BasalBodyTemperatureRecord::class
        RecordTypeCode.OVULATION_TEST -> OvulationTestRecord::class
        RecordTypeCode.CERVICAL_MUCUS -> CervicalMucusRecord::class
        RecordTypeCode.INTERMENSTRUAL_BLEEDING -> IntermenstrualBleedingRecord::class
        RecordTypeCode.SEXUAL_ACTIVITY -> SexualActivityRecord::class
    }

    fun toEntity(record: Record): RecordEntryEntity? {
        val typeCode: RecordTypeCode
        val payloadJson: String
        val startEpochMs: Long
        val endEpochMs: Long
        val startOffset: Int?
        val endOffset: Int?
        when (record) {
            is StepsRecord -> {
                typeCode = RecordTypeCode.STEPS
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    StepsPayload.serializer(),
                    StepsPayload(count = record.count),
                )
            }
            is StepsCadenceRecord -> {
                typeCode = RecordTypeCode.STEPS_CADENCE
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    StepsCadencePayload.serializer(),
                    StepsCadencePayload(
                        samples = record.samples.map { sample ->
                            StepsCadenceSamplePayload(
                                timeEpochMs = sample.time.toEpochMilli(),
                                rate = sample.rate,
                            )
                        },
                    ),
                )
            }
            is DistanceRecord -> {
                typeCode = RecordTypeCode.DISTANCE
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    DistancePayload.serializer(),
                    DistancePayload(meters = record.distance.inMeters),
                )
            }
            is ActiveCaloriesBurnedRecord -> {
                typeCode = RecordTypeCode.ACTIVE_CALORIES_BURNED
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    EnergyPayload.serializer(),
                    EnergyPayload(kilocalories = record.energy.inKilocalories),
                )
            }
            is TotalCaloriesBurnedRecord -> {
                typeCode = RecordTypeCode.TOTAL_CALORIES_BURNED
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    EnergyPayload.serializer(),
                    EnergyPayload(kilocalories = record.energy.inKilocalories),
                )
            }
            is ElevationGainedRecord -> {
                typeCode = RecordTypeCode.ELEVATION_GAINED
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    ElevationGainedPayload.serializer(),
                    ElevationGainedPayload(meters = record.elevation.inMeters),
                )
            }
            is FloorsClimbedRecord -> {
                typeCode = RecordTypeCode.FLOORS_CLIMBED
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    FloorsClimbedPayload.serializer(),
                    FloorsClimbedPayload(floors = record.floors),
                )
            }
            is SpeedRecord -> {
                typeCode = RecordTypeCode.SPEED
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    SpeedPayload.serializer(),
                    SpeedPayload(
                        samples = record.samples.map { sample ->
                            SpeedSamplePayload(
                                timeEpochMs = sample.time.toEpochMilli(),
                                metersPerSecond = sample.speed.inMetersPerSecond,
                            )
                        },
                    ),
                )
            }
            is PowerRecord -> {
                typeCode = RecordTypeCode.POWER
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    PowerPayload.serializer(),
                    PowerPayload(
                        samples = record.samples.map { sample ->
                            PowerSamplePayload(
                                timeEpochMs = sample.time.toEpochMilli(),
                                watts = sample.power.inWatts,
                            )
                        },
                    ),
                )
            }
            is CyclingPedalingCadenceRecord -> {
                typeCode = RecordTypeCode.CYCLING_PEDALING_CADENCE
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    CyclingPedalingCadencePayload.serializer(),
                    CyclingPedalingCadencePayload(
                        samples = record.samples.map { sample ->
                            CyclingCadenceSamplePayload(
                                timeEpochMs = sample.time.toEpochMilli(),
                                revolutionsPerMinute = sample.revolutionsPerMinute,
                            )
                        },
                    ),
                )
            }
            is WheelchairPushesRecord -> {
                typeCode = RecordTypeCode.WHEELCHAIR_PUSHES
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    WheelchairPushesPayload.serializer(),
                    WheelchairPushesPayload(count = record.count),
                )
            }
            is ExerciseSessionRecord -> {
                typeCode = RecordTypeCode.EXERCISE_SESSION
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encodeExerciseSession(mapExerciseSession(record))
            }
            is PlannedExerciseSessionRecord -> {
                typeCode = RecordTypeCode.PLANNED_EXERCISE_SESSION
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    PlannedExerciseSessionPayload.serializer(),
                    mapPlannedExerciseSession(record),
                )
            }
            is ActivityIntensityRecord -> {
                typeCode = RecordTypeCode.ACTIVITY_INTENSITY
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    ActivityIntensityPayload.serializer(),
                    ActivityIntensityPayload(activityIntensityType = record.activityIntensityType),
                )
            }
            is HeartRateRecord -> {
                typeCode = RecordTypeCode.HEART_RATE
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encodeHeartRate(
                    HeartRatePayload(
                        samples = record.samples.map { sample ->
                            HeartRateSamplePayload(
                                timeEpochMs = sample.time.toEpochMilli(),
                                beatsPerMinute = sample.beatsPerMinute,
                            )
                        },
                    ),
                )
            }
            is RestingHeartRateRecord -> {
                typeCode = RecordTypeCode.RESTING_HEART_RATE
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    RestingHeartRatePayload.serializer(),
                    RestingHeartRatePayload(beatsPerMinute = record.beatsPerMinute),
                )
            }
            is HeartRateVariabilityRmssdRecord -> {
                typeCode = RecordTypeCode.HEART_RATE_VARIABILITY_RMSSD
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    HeartRateVariabilityPayload.serializer(),
                    HeartRateVariabilityPayload(rmssdMillis = record.heartRateVariabilityMillis),
                )
            }
            is Vo2MaxRecord -> {
                typeCode = RecordTypeCode.VO2_MAX
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    Vo2MaxPayload.serializer(),
                    Vo2MaxPayload(
                        vo2MlPerMinKg = record.vo2MillilitersPerMinuteKilogram,
                        measurementMethod = record.measurementMethod,
                    ),
                )
            }
            is RespiratoryRateRecord -> {
                typeCode = RecordTypeCode.RESPIRATORY_RATE
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    RespiratoryRatePayload.serializer(),
                    RespiratoryRatePayload(breathsPerMinute = record.rate),
                )
            }
            is SleepSessionRecord -> {
                typeCode = RecordTypeCode.SLEEP_SESSION
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    SleepSessionPayload.serializer(),
                    SleepSessionPayload(
                        title = record.title,
                        notes = record.notes,
                        stages = record.stages.map { stage ->
                            SleepStagePayload(
                                startTimeEpochMs = stage.startTime.toEpochMilli(),
                                endTimeEpochMs = stage.endTime.toEpochMilli(),
                                stage = stage.stage,
                            )
                        },
                    ),
                )
            }
            is MindfulnessSessionRecord -> {
                typeCode = RecordTypeCode.MINDFULNESS_SESSION
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    MindfulnessSessionPayload.serializer(),
                    MindfulnessSessionPayload(
                        mindfulnessSessionType = record.mindfulnessSessionType,
                        title = record.title,
                        notes = record.notes,
                    ),
                )
            }
            is WeightRecord -> {
                typeCode = RecordTypeCode.WEIGHT
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    WeightPayload.serializer(),
                    WeightPayload(kilograms = record.weight.inKilograms),
                )
            }
            is HeightRecord -> {
                typeCode = RecordTypeCode.HEIGHT
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    HeightPayload.serializer(),
                    HeightPayload(meters = record.height.inMeters),
                )
            }
            is BodyFatRecord -> {
                typeCode = RecordTypeCode.BODY_FAT
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    BodyFatPayload.serializer(),
                    BodyFatPayload(percentage = record.percentage.value),
                )
            }
            is LeanBodyMassRecord -> {
                typeCode = RecordTypeCode.LEAN_BODY_MASS
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    MassPayload.serializer(),
                    MassPayload(kilograms = record.mass.inKilograms),
                )
            }
            is BoneMassRecord -> {
                typeCode = RecordTypeCode.BONE_MASS
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    MassPayload.serializer(),
                    MassPayload(kilograms = record.mass.inKilograms),
                )
            }
            is BodyWaterMassRecord -> {
                typeCode = RecordTypeCode.BODY_WATER_MASS
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    MassPayload.serializer(),
                    MassPayload(kilograms = record.mass.inKilograms),
                )
            }
            is BasalMetabolicRateRecord -> {
                typeCode = RecordTypeCode.BASAL_METABOLIC_RATE
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    BasalMetabolicRatePayload.serializer(),
                    BasalMetabolicRatePayload(
                        kilocaloriesPerDay = record.basalMetabolicRate.inKilocaloriesPerDay,
                        watts = record.basalMetabolicRate.inWatts,
                    ),
                )
            }
            is BloodPressureRecord -> {
                typeCode = RecordTypeCode.BLOOD_PRESSURE
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    BloodPressurePayload.serializer(),
                    BloodPressurePayload(
                        systolicMmHg = record.systolic.inMillimetersOfMercury,
                        diastolicMmHg = record.diastolic.inMillimetersOfMercury,
                        bodyPosition = record.bodyPosition,
                        measurementLocation = record.measurementLocation,
                    ),
                )
            }
            is OxygenSaturationRecord -> {
                typeCode = RecordTypeCode.OXYGEN_SATURATION
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    OxygenSaturationPayload.serializer(),
                    OxygenSaturationPayload(percentage = record.percentage.value),
                )
            }
            is BloodGlucoseRecord -> {
                typeCode = RecordTypeCode.BLOOD_GLUCOSE
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    BloodGlucosePayload.serializer(),
                    BloodGlucosePayload(
                        millimolesPerLiter = record.level.inMillimolesPerLiter,
                        specimenSource = record.specimenSource,
                        mealType = record.mealType,
                        relationToMeal = record.relationToMeal,
                    ),
                )
            }
            is BodyTemperatureRecord -> {
                typeCode = RecordTypeCode.BODY_TEMPERATURE
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    BodyTemperaturePayload.serializer(),
                    BodyTemperaturePayload(
                        celsius = record.temperature.inCelsius,
                        measurementLocation = record.measurementLocation,
                    ),
                )
            }
            is SkinTemperatureRecord -> {
                typeCode = RecordTypeCode.SKIN_TEMPERATURE
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    SkinTemperaturePayload.serializer(),
                    SkinTemperaturePayload(
                        baselineCelsius = record.baseline?.inCelsius,
                        measurementLocation = record.measurementLocation,
                        deltas = record.deltas.map { delta ->
                            SkinTempDeltaPayload(
                                timeEpochMs = delta.time.toEpochMilli(),
                                deltaCelsius = delta.delta.inCelsius,
                            )
                        },
                    ),
                )
            }
            is HydrationRecord -> {
                typeCode = RecordTypeCode.HYDRATION
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    HydrationPayload.serializer(),
                    HydrationPayload(liters = record.volume.inLiters),
                )
            }
            is NutritionRecord -> {
                typeCode = RecordTypeCode.NUTRITION
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    NutritionPayload.serializer(),
                    mapNutrition(record),
                )
            }
            is MenstruationPeriodRecord -> {
                typeCode = RecordTypeCode.MENSTRUATION_PERIOD
                startEpochMs = record.startTime.toEpochMilli()
                endEpochMs = record.endTime.toEpochMilli()
                startOffset = record.startZoneOffset?.totalSeconds
                endOffset = record.endZoneOffset?.totalSeconds
                payloadJson = RecordPayloadCodec.encode(
                    EmptyRecordPayload.serializer(),
                    EmptyRecordPayload(),
                )
            }
            is MenstruationFlowRecord -> {
                typeCode = RecordTypeCode.MENSTRUATION_FLOW
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    MenstruationFlowPayload.serializer(),
                    MenstruationFlowPayload(flow = record.flow),
                )
            }
            is BasalBodyTemperatureRecord -> {
                typeCode = RecordTypeCode.BASAL_BODY_TEMPERATURE
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    BodyTemperaturePayload.serializer(),
                    BodyTemperaturePayload(
                        celsius = record.temperature.inCelsius,
                        measurementLocation = record.measurementLocation,
                    ),
                )
            }
            is OvulationTestRecord -> {
                typeCode = RecordTypeCode.OVULATION_TEST
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    OvulationTestPayload.serializer(),
                    OvulationTestPayload(result = record.result),
                )
            }
            is CervicalMucusRecord -> {
                typeCode = RecordTypeCode.CERVICAL_MUCUS
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    CervicalMucusPayload.serializer(),
                    CervicalMucusPayload(
                        appearance = record.appearance,
                        sensation = record.sensation,
                    ),
                )
            }
            is IntermenstrualBleedingRecord -> {
                typeCode = RecordTypeCode.INTERMENSTRUAL_BLEEDING
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    EmptyRecordPayload.serializer(),
                    EmptyRecordPayload(),
                )
            }
            is SexualActivityRecord -> {
                typeCode = RecordTypeCode.SEXUAL_ACTIVITY
                val timeMs = record.time.toEpochMilli()
                startEpochMs = timeMs
                endEpochMs = timeMs
                val offset = record.zoneOffset?.totalSeconds
                startOffset = offset
                endOffset = offset
                payloadJson = RecordPayloadCodec.encode(
                    SexualActivityPayload.serializer(),
                    SexualActivityPayload(protectionUsed = record.protectionUsed),
                )
            }
            else -> return null
        }

        val metadata = record.metadata
        val device = metadata.device
        return RecordEntryEntity(
            recordId = metadata.id,
            typeCode = typeCode.code,
            dataOriginPackage = metadata.dataOrigin.packageName,
            recordingMethod = metadata.recordingMethod,
            deviceManufacturer = device?.manufacturer,
            deviceModel = device?.model,
            deviceType = device?.type,
            startTimeEpochMs = startEpochMs,
            endTimeEpochMs = endEpochMs,
            startZoneOffsetSeconds = startOffset,
            endZoneOffsetSeconds = endOffset,
            lastModifiedEpochMs = metadata.lastModifiedTime.toEpochMilli(),
            payloadVersion = CURRENT_PAYLOAD_VERSION,
            payloadJson = payloadJson,
        )
    }

    private fun mapExerciseSession(record: ExerciseSessionRecord): ExerciseSessionPayload {
        val (routeStatus, routePoints) = when (val routeResult = record.exerciseRouteResult) {
            is ExerciseRouteResult.Data -> ExerciseRouteStatus.DATA to routeResult.exerciseRoute.route.map { loc ->
                RoutePointPayload(
                    timeEpochMs = loc.time.toEpochMilli(),
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    horizontalAccuracyMeters = loc.horizontalAccuracy?.inMeters,
                    verticalAccuracyMeters = loc.verticalAccuracy?.inMeters,
                    altitudeMeters = loc.altitude?.inMeters,
                )
            }
            is ExerciseRouteResult.ConsentRequired -> ExerciseRouteStatus.CONSENT_REQUIRED to emptyList()
            is ExerciseRouteResult.NoData -> ExerciseRouteStatus.NO_DATA to emptyList()
            else -> ExerciseRouteStatus.NO_DATA to emptyList()
        }
        return ExerciseSessionPayload(
            exerciseType = record.exerciseType,
            title = record.title,
            notes = record.notes,
            rateOfPerceivedExertion = record.rateOfPerceivedExertion,
            plannedExerciseSessionId = record.plannedExerciseSessionId,
            segments = record.segments.map { seg ->
                ExerciseSegmentPayload(
                    startTimeEpochMs = seg.startTime.toEpochMilli(),
                    endTimeEpochMs = seg.endTime.toEpochMilli(),
                    segmentType = seg.segmentType,
                    repetitions = seg.repetitions,
                    weightKilograms = seg.weight?.inKilograms,
                    setIndex = seg.setIndex,
                    rateOfPerceivedExertion = seg.rateOfPerceivedExertion,
                )
            },
            laps = record.laps.map { lap ->
                ExerciseLapPayload(
                    startTimeEpochMs = lap.startTime.toEpochMilli(),
                    endTimeEpochMs = lap.endTime.toEpochMilli(),
                    lengthMeters = lap.length?.inMeters,
                )
            },
            routeStatus = routeStatus,
            routePoints = routePoints,
        )
    }

    private fun mapPlannedExerciseSession(record: PlannedExerciseSessionRecord): PlannedExerciseSessionPayload =
        PlannedExerciseSessionPayload(
            hasExplicitTime = record.hasExplicitTime,
            exerciseType = record.exerciseType,
            completedExerciseSessionId = record.completedExerciseSessionId,
            title = record.title,
            notes = record.notes,
            blocks = record.blocks.map { block ->
                PlannedExerciseBlockPayload(
                    repetitions = block.repetitions,
                    description = block.description,
                    steps = block.steps.map { step ->
                        PlannedExerciseStepPayload(
                            exerciseType = step.exerciseType,
                            exercisePhase = step.exercisePhase,
                            completionGoal = mapCompletionGoal(step.completionGoal),
                            performanceTargets = step.performanceTargets.map(::mapPerformanceTarget),
                            description = step.description,
                        )
                    },
                )
            },
        )

    private fun mapCompletionGoal(goal: ExerciseCompletionGoal): CompletionGoalPayload = when (goal) {
        is ExerciseCompletionGoal.DistanceGoal -> CompletionGoalPayload(
            kind = "DISTANCE",
            distanceMeters = goal.distance.inMeters,
        )
        is ExerciseCompletionGoal.DistanceAndDurationGoal -> CompletionGoalPayload(
            kind = "DISTANCE_AND_DURATION",
            distanceMeters = goal.distance.inMeters,
            durationSeconds = goal.duration.seconds,
        )
        is ExerciseCompletionGoal.StepsGoal -> CompletionGoalPayload(
            kind = "STEPS",
            steps = goal.steps,
        )
        is ExerciseCompletionGoal.DurationGoal -> CompletionGoalPayload(
            kind = "DURATION",
            durationSeconds = goal.duration.seconds,
        )
        is ExerciseCompletionGoal.RepetitionsGoal -> CompletionGoalPayload(
            kind = "REPETITIONS",
            repetitions = goal.repetitions,
        )
        is ExerciseCompletionGoal.TotalCaloriesBurnedGoal -> CompletionGoalPayload(
            kind = "TOTAL_CALORIES",
            energyKilocalories = goal.totalCalories.inKilocalories,
        )
        is ExerciseCompletionGoal.ActiveCaloriesBurnedGoal -> CompletionGoalPayload(
            kind = "ACTIVE_CALORIES",
            energyKilocalories = goal.activeCalories.inKilocalories,
        )
        ExerciseCompletionGoal.ManualCompletion -> CompletionGoalPayload(kind = "MANUAL")
        else -> CompletionGoalPayload(kind = "UNKNOWN")
    }

    private fun mapPerformanceTarget(target: ExercisePerformanceTarget): PerformanceTargetPayload = when (target) {
        is ExercisePerformanceTarget.PowerTarget -> PerformanceTargetPayload(
            kind = "POWER",
            minValue = target.minPower.inWatts,
            maxValue = target.maxPower.inWatts,
        )
        is ExercisePerformanceTarget.SpeedTarget -> PerformanceTargetPayload(
            kind = "SPEED",
            minValue = target.minSpeed.inMetersPerSecond,
            maxValue = target.maxSpeed.inMetersPerSecond,
        )
        is ExercisePerformanceTarget.CadenceTarget -> PerformanceTargetPayload(
            kind = "CADENCE",
            minValue = target.minCadence,
            maxValue = target.maxCadence,
        )
        is ExercisePerformanceTarget.HeartRateTarget -> PerformanceTargetPayload(
            kind = "HEART_RATE",
            minValue = target.minHeartRate,
            maxValue = target.maxHeartRate,
        )
        is ExercisePerformanceTarget.WeightTarget -> PerformanceTargetPayload(
            kind = "WEIGHT",
            massKilograms = target.mass.inKilograms,
        )
        is ExercisePerformanceTarget.RateOfPerceivedExertionTarget -> PerformanceTargetPayload(
            kind = "RPE",
            rpe = target.rpe,
        )
        ExercisePerformanceTarget.AmrapTarget -> PerformanceTargetPayload(kind = "AMRAP")
        else -> PerformanceTargetPayload(kind = "UNKNOWN")
    }

    private fun mapNutrition(record: NutritionRecord): NutritionPayload = NutritionPayload(
        name = record.name,
        mealType = record.mealType,
        biotinGrams = record.biotin?.inGrams,
        caffeineGrams = record.caffeine?.inGrams,
        calciumGrams = record.calcium?.inGrams,
        energyKilocalories = record.energy?.inKilocalories,
        energyFromFatKilocalories = record.energyFromFat?.inKilocalories,
        chlorideGrams = record.chloride?.inGrams,
        cholesterolGrams = record.cholesterol?.inGrams,
        chromiumGrams = record.chromium?.inGrams,
        copperGrams = record.copper?.inGrams,
        dietaryFiberGrams = record.dietaryFiber?.inGrams,
        folateGrams = record.folate?.inGrams,
        folicAcidGrams = record.folicAcid?.inGrams,
        iodineGrams = record.iodine?.inGrams,
        ironGrams = record.iron?.inGrams,
        magnesiumGrams = record.magnesium?.inGrams,
        manganeseGrams = record.manganese?.inGrams,
        molybdenumGrams = record.molybdenum?.inGrams,
        monounsaturatedFatGrams = record.monounsaturatedFat?.inGrams,
        niacinGrams = record.niacin?.inGrams,
        pantothenicAcidGrams = record.pantothenicAcid?.inGrams,
        phosphorusGrams = record.phosphorus?.inGrams,
        polyunsaturatedFatGrams = record.polyunsaturatedFat?.inGrams,
        potassiumGrams = record.potassium?.inGrams,
        proteinGrams = record.protein?.inGrams,
        riboflavinGrams = record.riboflavin?.inGrams,
        saturatedFatGrams = record.saturatedFat?.inGrams,
        seleniumGrams = record.selenium?.inGrams,
        sodiumGrams = record.sodium?.inGrams,
        sugarGrams = record.sugar?.inGrams,
        thiaminGrams = record.thiamin?.inGrams,
        totalCarbohydrateGrams = record.totalCarbohydrate?.inGrams,
        totalFatGrams = record.totalFat?.inGrams,
        transFatGrams = record.transFat?.inGrams,
        unsaturatedFatGrams = record.unsaturatedFat?.inGrams,
        vitaminAGrams = record.vitaminA?.inGrams,
        vitaminB12Grams = record.vitaminB12?.inGrams,
        vitaminB6Grams = record.vitaminB6?.inGrams,
        vitaminCGrams = record.vitaminC?.inGrams,
        vitaminDGrams = record.vitaminD?.inGrams,
        vitaminEGrams = record.vitaminE?.inGrams,
        vitaminKGrams = record.vitaminK?.inGrams,
        zincGrams = record.zinc?.inGrams,
    )
}
