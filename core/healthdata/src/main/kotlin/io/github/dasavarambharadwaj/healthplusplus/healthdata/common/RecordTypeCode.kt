package io.github.dasavarambharadwaj.healthplusplus.healthdata.common

import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthFeatureFlag
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionGroup

/**
 * Permanent non-reused integer type codes for all 42 non-FHIR Health Connect `*Record` classes
 * in `connect-client:1.2.0-alpha06`.
 *
 * INVARIANT: Never renumber or reuse any assigned code; retired types remain reserved.
 */
enum class RecordTypeCode(
    val code: Int,
    val recordClassName: String,
    val permissionName: String,
    val group: HealthPermissionGroup,
    val requiredFeature: HealthFeatureFlag? = null,
) {
    // 1. Activity, Workouts & Movement (14 record classes)
    STEPS(1, "StepsRecord", "android.permission.health.READ_STEPS", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS),
    STEPS_CADENCE(2, "StepsCadenceRecord", "android.permission.health.READ_STEPS", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS),
    DISTANCE(3, "DistanceRecord", "android.permission.health.READ_DISTANCE", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS),
    ACTIVE_CALORIES_BURNED(4, "ActiveCaloriesBurnedRecord", "android.permission.health.READ_ACTIVE_CALORIES_BURNED", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS),
    TOTAL_CALORIES_BURNED(5, "TotalCaloriesBurnedRecord", "android.permission.health.READ_TOTAL_CALORIES_BURNED", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS),
    ELEVATION_GAINED(6, "ElevationGainedRecord", "android.permission.health.READ_ELEVATION_GAINED", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS),
    FLOORS_CLIMBED(7, "FloorsClimbedRecord", "android.permission.health.READ_FLOORS_CLIMBED", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS),
    SPEED(8, "SpeedRecord", "android.permission.health.READ_SPEED", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS),
    POWER(9, "PowerRecord", "android.permission.health.READ_POWER", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS),
    CYCLING_PEDALING_CADENCE(10, "CyclingPedalingCadenceRecord", "android.permission.health.READ_EXERCISE", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS),
    WHEELCHAIR_PUSHES(11, "WheelchairPushesRecord", "android.permission.health.READ_WHEELCHAIR_PUSHES", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS),
    EXERCISE_SESSION(12, "ExerciseSessionRecord", "android.permission.health.READ_EXERCISE", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS),
    PLANNED_EXERCISE_SESSION(13, "PlannedExerciseSessionRecord", "android.permission.health.READ_PLANNED_EXERCISE", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS, HealthFeatureFlag.PLANNED_EXERCISE),
    ACTIVITY_INTENSITY(14, "ActivityIntensityRecord", "android.permission.health.READ_ACTIVITY_INTENSITY", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS, HealthFeatureFlag.ACTIVITY_INTENSITY),

    // 2. Heart, Cardio & Respiratory (5)
    HEART_RATE(15, "HeartRateRecord", "android.permission.health.READ_HEART_RATE", HealthPermissionGroup.HEART_AND_RESPIRATORY),
    RESTING_HEART_RATE(16, "RestingHeartRateRecord", "android.permission.health.READ_RESTING_HEART_RATE", HealthPermissionGroup.HEART_AND_RESPIRATORY),
    HEART_RATE_VARIABILITY_RMSSD(17, "HeartRateVariabilityRmssdRecord", "android.permission.health.READ_HEART_RATE_VARIABILITY", HealthPermissionGroup.HEART_AND_RESPIRATORY),
    VO2_MAX(18, "Vo2MaxRecord", "android.permission.health.READ_VO2_MAX", HealthPermissionGroup.HEART_AND_RESPIRATORY),
    RESPIRATORY_RATE(19, "RespiratoryRateRecord", "android.permission.health.READ_RESPIRATORY_RATE", HealthPermissionGroup.HEART_AND_RESPIRATORY),

    // 3. Sleep & Mindfulness (2)
    SLEEP_SESSION(20, "SleepSessionRecord", "android.permission.health.READ_SLEEP", HealthPermissionGroup.SLEEP_AND_MINDFULNESS),
    MINDFULNESS_SESSION(21, "MindfulnessSessionRecord", "android.permission.health.READ_MINDFULNESS", HealthPermissionGroup.SLEEP_AND_MINDFULNESS, HealthFeatureFlag.MINDFULNESS_SESSION),

    // 4. Body Measurements & Composition (7)
    WEIGHT(22, "WeightRecord", "android.permission.health.READ_WEIGHT", HealthPermissionGroup.BODY_COMPOSITION),
    HEIGHT(23, "HeightRecord", "android.permission.health.READ_HEIGHT", HealthPermissionGroup.BODY_COMPOSITION),
    BODY_FAT(24, "BodyFatRecord", "android.permission.health.READ_BODY_FAT", HealthPermissionGroup.BODY_COMPOSITION),
    LEAN_BODY_MASS(25, "LeanBodyMassRecord", "android.permission.health.READ_LEAN_BODY_MASS", HealthPermissionGroup.BODY_COMPOSITION),
    BONE_MASS(26, "BoneMassRecord", "android.permission.health.READ_BONE_MASS", HealthPermissionGroup.BODY_COMPOSITION),
    BODY_WATER_MASS(27, "BodyWaterMassRecord", "android.permission.health.READ_BODY_WATER_MASS", HealthPermissionGroup.BODY_COMPOSITION),
    BASAL_METABOLIC_RATE(28, "BasalMetabolicRateRecord", "android.permission.health.READ_BASAL_METABOLIC_RATE", HealthPermissionGroup.BODY_COMPOSITION),

    // 5. Vitals & Clinical Biometrics (5)
    BLOOD_PRESSURE(29, "BloodPressureRecord", "android.permission.health.READ_BLOOD_PRESSURE", HealthPermissionGroup.VITALS),
    OXYGEN_SATURATION(30, "OxygenSaturationRecord", "android.permission.health.READ_OXYGEN_SATURATION", HealthPermissionGroup.VITALS),
    BLOOD_GLUCOSE(31, "BloodGlucoseRecord", "android.permission.health.READ_BLOOD_GLUCOSE", HealthPermissionGroup.VITALS),
    BODY_TEMPERATURE(32, "BodyTemperatureRecord", "android.permission.health.READ_BODY_TEMPERATURE", HealthPermissionGroup.VITALS),
    SKIN_TEMPERATURE(33, "SkinTemperatureRecord", "android.permission.health.READ_SKIN_TEMPERATURE", HealthPermissionGroup.VITALS, HealthFeatureFlag.SKIN_TEMPERATURE),

    // 6. Nutrition & Hydration (2)
    HYDRATION(34, "HydrationRecord", "android.permission.health.READ_HYDRATION", HealthPermissionGroup.NUTRITION_AND_HYDRATION),
    NUTRITION(35, "NutritionRecord", "android.permission.health.READ_NUTRITION", HealthPermissionGroup.NUTRITION_AND_HYDRATION),

    // 7. Cycle & Reproductive Health (7)
    MENSTRUATION_PERIOD(36, "MenstruationPeriodRecord", "android.permission.health.READ_MENSTRUATION", HealthPermissionGroup.CYCLE_TRACKING),
    MENSTRUATION_FLOW(37, "MenstruationFlowRecord", "android.permission.health.READ_MENSTRUATION", HealthPermissionGroup.CYCLE_TRACKING),
    BASAL_BODY_TEMPERATURE(38, "BasalBodyTemperatureRecord", "android.permission.health.READ_BASAL_BODY_TEMPERATURE", HealthPermissionGroup.CYCLE_TRACKING),
    OVULATION_TEST(39, "OvulationTestRecord", "android.permission.health.READ_OVULATION_TEST", HealthPermissionGroup.CYCLE_TRACKING),
    CERVICAL_MUCUS(40, "CervicalMucusRecord", "android.permission.health.READ_CERVICAL_MUCUS", HealthPermissionGroup.CYCLE_TRACKING),
    INTERMENSTRUAL_BLEEDING(41, "IntermenstrualBleedingRecord", "android.permission.health.READ_INTERMENSTRUAL_BLEEDING", HealthPermissionGroup.CYCLE_TRACKING),
    SEXUAL_ACTIVITY(42, "SexualActivityRecord", "android.permission.health.READ_SEXUAL_ACTIVITY", HealthPermissionGroup.CYCLE_TRACKING),
    ;

    val permissionArea: String
        get() = group.name

    companion object {
        private val byCode: Map<Int, RecordTypeCode> = entries.associateBy(RecordTypeCode::code)

        fun fromCode(code: Int): RecordTypeCode? = byCode[code]
    }
}
