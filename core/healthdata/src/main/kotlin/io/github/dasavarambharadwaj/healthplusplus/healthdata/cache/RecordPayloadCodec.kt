package io.github.dasavarambharadwaj.healthplusplus.healthdata.cache

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val CURRENT_PAYLOAD_VERSION: Int = 1

@Serializable
enum class ExerciseRouteStatus {
    DATA,
    CONSENT_REQUIRED,
    NO_DATA,
}

@Serializable
data class RoutePointPayload(
    val timeEpochMs: Long,
    val latitude: Double,
    val longitude: Double,
    val horizontalAccuracyMeters: Double? = null,
    val verticalAccuracyMeters: Double? = null,
    val altitudeMeters: Double? = null,
)

@Serializable
data class ExerciseSegmentPayload(
    val startTimeEpochMs: Long,
    val endTimeEpochMs: Long,
    val segmentType: Int,
    val repetitions: Int,
    val weightKilograms: Double? = null,
    val setIndex: Int? = null,
    val rateOfPerceivedExertion: Float? = null,
)

@Serializable
data class ExerciseLapPayload(
    val startTimeEpochMs: Long,
    val endTimeEpochMs: Long,
    val lengthMeters: Double? = null,
)

@Serializable
data class CompletionGoalPayload(
    val kind: String,
    val distanceMeters: Double? = null,
    val durationSeconds: Long? = null,
    val steps: Int? = null,
    val repetitions: Int? = null,
    val energyKilocalories: Double? = null,
)

@Serializable
data class PerformanceTargetPayload(
    val kind: String,
    val minValue: Double? = null,
    val maxValue: Double? = null,
    val massKilograms: Double? = null,
    val rpe: Int? = null,
)

@Serializable
data class PlannedExerciseStepPayload(
    val exerciseType: Int,
    val exercisePhase: Int,
    val completionGoal: CompletionGoalPayload,
    val performanceTargets: List<PerformanceTargetPayload> = emptyList(),
    val description: String? = null,
)

@Serializable
data class PlannedExerciseBlockPayload(
    val repetitions: Int,
    val description: String? = null,
    val steps: List<PlannedExerciseStepPayload> = emptyList(),
)

@Serializable
data class StepsPayload(
    val count: Long,
)

@Serializable
data class StepsCadenceSamplePayload(
    val timeEpochMs: Long,
    val rate: Double,
)

@Serializable
data class StepsCadencePayload(
    val samples: List<StepsCadenceSamplePayload> = emptyList(),
)

@Serializable
data class DistancePayload(
    val meters: Double,
)

@Serializable
data class EnergyPayload(
    val kilocalories: Double,
)

@Serializable
data class ElevationGainedPayload(
    val meters: Double,
)

@Serializable
data class FloorsClimbedPayload(
    val floors: Double,
)

@Serializable
data class SpeedSamplePayload(
    val timeEpochMs: Long,
    val metersPerSecond: Double,
)

@Serializable
data class SpeedPayload(
    val samples: List<SpeedSamplePayload> = emptyList(),
)

@Serializable
data class PowerSamplePayload(
    val timeEpochMs: Long,
    val watts: Double,
)

@Serializable
data class PowerPayload(
    val samples: List<PowerSamplePayload> = emptyList(),
)

@Serializable
data class CyclingCadenceSamplePayload(
    val timeEpochMs: Long,
    val revolutionsPerMinute: Double,
)

@Serializable
data class CyclingPedalingCadencePayload(
    val samples: List<CyclingCadenceSamplePayload> = emptyList(),
)

@Serializable
data class WheelchairPushesPayload(
    val count: Long,
)

@Serializable
data class ExerciseSessionPayload(
    val exerciseType: Int,
    val title: String? = null,
    val notes: String? = null,
    val rateOfPerceivedExertion: Float? = null,
    val plannedExerciseSessionId: String? = null,
    val segments: List<ExerciseSegmentPayload> = emptyList(),
    val laps: List<ExerciseLapPayload> = emptyList(),
    val routeStatus: ExerciseRouteStatus = ExerciseRouteStatus.NO_DATA,
    val routePoints: List<RoutePointPayload> = emptyList(),
)

@Serializable
data class PlannedExerciseSessionPayload(
    val hasExplicitTime: Boolean,
    val exerciseType: Int,
    val completedExerciseSessionId: String? = null,
    val title: String? = null,
    val notes: String? = null,
    val blocks: List<PlannedExerciseBlockPayload> = emptyList(),
)

@Serializable
data class ActivityIntensityPayload(
    val activityIntensityType: Int,
)

@Serializable
data class HeartRateSamplePayload(
    val timeEpochMs: Long,
    val beatsPerMinute: Long,
)

@Serializable
data class HeartRatePayload(
    val samples: List<HeartRateSamplePayload> = emptyList(),
)

@Serializable
data class RestingHeartRatePayload(
    val beatsPerMinute: Long,
)

@Serializable
data class HeartRateVariabilityPayload(
    val rmssdMillis: Double,
)

@Serializable
data class Vo2MaxPayload(
    val vo2MlPerMinKg: Double,
    val measurementMethod: Int,
)

@Serializable
data class RespiratoryRatePayload(
    val breathsPerMinute: Double,
)

@Serializable
data class SleepStagePayload(
    val startTimeEpochMs: Long,
    val endTimeEpochMs: Long,
    val stage: Int,
)

@Serializable
data class SleepSessionPayload(
    val title: String? = null,
    val notes: String? = null,
    val stages: List<SleepStagePayload> = emptyList(),
)

@Serializable
data class MindfulnessSessionPayload(
    val mindfulnessSessionType: Int,
    val title: String? = null,
    val notes: String? = null,
)

@Serializable
data class WeightPayload(
    val kilograms: Double,
)

@Serializable
data class HeightPayload(
    val meters: Double,
)

@Serializable
data class BodyFatPayload(
    val percentage: Double,
)

@Serializable
data class MassPayload(
    val kilograms: Double,
)

@Serializable
data class BasalMetabolicRatePayload(
    val kilocaloriesPerDay: Double,
    val watts: Double,
)

@Serializable
data class BloodPressurePayload(
    val systolicMmHg: Double,
    val diastolicMmHg: Double,
    val bodyPosition: Int,
    val measurementLocation: Int,
)

@Serializable
data class OxygenSaturationPayload(
    val percentage: Double,
)

@Serializable
data class BloodGlucosePayload(
    val millimolesPerLiter: Double,
    val specimenSource: Int,
    val mealType: Int,
    val relationToMeal: Int,
)

@Serializable
data class BodyTemperaturePayload(
    val celsius: Double,
    val measurementLocation: Int,
)

@Serializable
data class SkinTempDeltaPayload(
    val timeEpochMs: Long,
    val deltaCelsius: Double,
)

@Serializable
data class SkinTemperaturePayload(
    val baselineCelsius: Double? = null,
    val measurementLocation: Int,
    val deltas: List<SkinTempDeltaPayload> = emptyList(),
)

@Serializable
data class HydrationPayload(
    val liters: Double,
)

/**
 * Carries `name`, `mealType`, and all 42 optional `NutritionRecord` nutrient fields
 * (energy fields in kilocalories; mass fields in grams).
 */
@Serializable
data class NutritionPayload(
    val name: String? = null,
    val mealType: Int = 0,
    val biotinGrams: Double? = null,
    val caffeineGrams: Double? = null,
    val calciumGrams: Double? = null,
    val energyKilocalories: Double? = null,
    val energyFromFatKilocalories: Double? = null,
    val chlorideGrams: Double? = null,
    val cholesterolGrams: Double? = null,
    val chromiumGrams: Double? = null,
    val copperGrams: Double? = null,
    val dietaryFiberGrams: Double? = null,
    val folateGrams: Double? = null,
    val folicAcidGrams: Double? = null,
    val iodineGrams: Double? = null,
    val ironGrams: Double? = null,
    val magnesiumGrams: Double? = null,
    val manganeseGrams: Double? = null,
    val molybdenumGrams: Double? = null,
    val monounsaturatedFatGrams: Double? = null,
    val niacinGrams: Double? = null,
    val pantothenicAcidGrams: Double? = null,
    val phosphorusGrams: Double? = null,
    val polyunsaturatedFatGrams: Double? = null,
    val potassiumGrams: Double? = null,
    val proteinGrams: Double? = null,
    val riboflavinGrams: Double? = null,
    val saturatedFatGrams: Double? = null,
    val seleniumGrams: Double? = null,
    val sodiumGrams: Double? = null,
    val sugarGrams: Double? = null,
    val thiaminGrams: Double? = null,
    val totalCarbohydrateGrams: Double? = null,
    val totalFatGrams: Double? = null,
    val transFatGrams: Double? = null,
    val unsaturatedFatGrams: Double? = null,
    val vitaminAGrams: Double? = null,
    val vitaminB12Grams: Double? = null,
    val vitaminB6Grams: Double? = null,
    val vitaminCGrams: Double? = null,
    val vitaminDGrams: Double? = null,
    val vitaminEGrams: Double? = null,
    val vitaminKGrams: Double? = null,
    val zincGrams: Double? = null,
)

@Serializable
data class EmptyRecordPayload(
    val marker: Int = 1,
)

@Serializable
data class MenstruationFlowPayload(
    val flow: Int,
)

@Serializable
data class OvulationTestPayload(
    val result: Int,
)

@Serializable
data class CervicalMucusPayload(
    val appearance: Int,
    val sensation: Int,
)

@Serializable
data class SexualActivityPayload(
    val protectionUsed: Int,
)

@Serializable
data class AggregateBucketPayload(
    val metricType: String,
    val doubleValue: Double? = null,
    val longValue: Long? = null,
    val unit: String,
    val dataOrigins: List<String> = emptyList(),
)

/**
 * Versioned JSON codec (`payload_version = 1`) for `record_entries.payload_json` and
 * `aggregate_buckets.value_json`.
 */
object RecordPayloadCodec {
    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    fun <T> encode(serializer: KSerializer<T>, value: T): String =
        json.encodeToString(serializer, value)

    fun <T> decode(serializer: KSerializer<T>, rawJson: String): T =
        json.decodeFromString(serializer, rawJson)

    fun encodeHeartRate(payload: HeartRatePayload): String =
        encode(HeartRatePayload.serializer(), payload)

    fun decodeHeartRate(rawJson: String): HeartRatePayload =
        decode(HeartRatePayload.serializer(), rawJson)

    fun encodeExerciseSession(payload: ExerciseSessionPayload): String =
        encode(ExerciseSessionPayload.serializer(), payload)

    fun decodeExerciseSession(rawJson: String): ExerciseSessionPayload =
        decode(ExerciseSessionPayload.serializer(), rawJson)

    fun encodeAggregateBucket(payload: AggregateBucketPayload): String =
        encode(AggregateBucketPayload.serializer(), payload)

    fun decodeAggregateBucket(rawJson: String): AggregateBucketPayload =
        decode(AggregateBucketPayload.serializer(), rawJson)
}
