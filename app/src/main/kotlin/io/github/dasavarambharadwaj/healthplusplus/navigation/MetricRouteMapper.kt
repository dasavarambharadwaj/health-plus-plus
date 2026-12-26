package io.github.dasavarambharadwaj.healthplusplus.navigation

import io.github.dasavarambharadwaj.healthplusplus.features.charts.SeriesKind
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode

/**
 * Single source of truth mapping any Health Connect [RecordTypeCode] to its rich visual screen
 * route so tapping a tile on `Today` or a row on `Explore` always opens the same full interactive
 * screen (`Heart rate`, `Sleep`, `Exercise`, `Body & clinical`, or `D/W/M/3M/Y` trend detail).
 */
fun richRouteForRecordType(type: RecordTypeCode): String? = when (type) {
    RecordTypeCode.HEART_RATE -> HealthRoutes.EXPLORE_HEART_RATE
    RecordTypeCode.SLEEP_SESSION -> HealthRoutes.EXPLORE_SLEEP
    RecordTypeCode.EXERCISE_SESSION,
    RecordTypeCode.PLANNED_EXERCISE_SESSION,
    -> HealthRoutes.EXPLORE_WORKOUTS

    RecordTypeCode.BLOOD_PRESSURE,
    RecordTypeCode.BLOOD_GLUCOSE,
    -> HealthRoutes.EXPLORE_BODY_CLINICAL

    RecordTypeCode.NUTRITION -> HealthRoutes.metricTrend(SeriesKind.NUTRITION.name)
    RecordTypeCode.HEIGHT -> HealthRoutes.metricTrend(SeriesKind.HEIGHT.name)
    RecordTypeCode.BASAL_BODY_TEMPERATURE -> HealthRoutes.metricTrend(SeriesKind.BASAL_BODY_TEMP.name)
    RecordTypeCode.STEPS_CADENCE -> HealthRoutes.metricTrend(SeriesKind.STEPS_CADENCE.name)
    RecordTypeCode.ACTIVITY_INTENSITY -> HealthRoutes.metricTrend(SeriesKind.ACTIVITY_INTENSITY.name)
    RecordTypeCode.SPEED -> HealthRoutes.metricTrend(SeriesKind.SPEED.name)
    RecordTypeCode.POWER -> HealthRoutes.metricTrend(SeriesKind.POWER.name)
    RecordTypeCode.CYCLING_PEDALING_CADENCE -> HealthRoutes.metricTrend(SeriesKind.CYCLING_CADENCE.name)
    RecordTypeCode.WHEELCHAIR_PUSHES -> HealthRoutes.metricTrend(SeriesKind.WHEELCHAIR_PUSHES.name)

    RecordTypeCode.RESPIRATORY_RATE -> HealthRoutes.metricTrend(SeriesKind.RESPIRATORY_RATE.name)
    RecordTypeCode.OXYGEN_SATURATION -> HealthRoutes.metricTrend(SeriesKind.SPO2.name)
    RecordTypeCode.RESTING_HEART_RATE -> HealthRoutes.metricTrend(SeriesKind.RESTING_HR.name)
    RecordTypeCode.HEART_RATE_VARIABILITY_RMSSD -> HealthRoutes.metricTrend(SeriesKind.HRV.name)
    RecordTypeCode.SKIN_TEMPERATURE -> HealthRoutes.metricTrend(SeriesKind.SKIN_TEMP.name)
    RecordTypeCode.STEPS -> HealthRoutes.metricTrend(SeriesKind.STEPS.name)
    RecordTypeCode.DISTANCE -> HealthRoutes.metricTrend(SeriesKind.DISTANCE.name)
    RecordTypeCode.ACTIVE_CALORIES_BURNED -> HealthRoutes.metricTrend(SeriesKind.ACTIVE_CALORIES.name)
    RecordTypeCode.TOTAL_CALORIES_BURNED -> HealthRoutes.metricTrend(SeriesKind.TOTAL_CALORIES.name)
    RecordTypeCode.FLOORS_CLIMBED -> HealthRoutes.metricTrend(SeriesKind.FLOORS.name)
    RecordTypeCode.ELEVATION_GAINED -> HealthRoutes.metricTrend(SeriesKind.ELEVATION.name)
    RecordTypeCode.VO2_MAX -> HealthRoutes.metricTrend(SeriesKind.VO2_MAX.name)
    RecordTypeCode.WEIGHT -> HealthRoutes.metricTrend(SeriesKind.WEIGHT.name)
    RecordTypeCode.BODY_FAT -> HealthRoutes.metricTrend(SeriesKind.BODY_FAT.name)
    RecordTypeCode.LEAN_BODY_MASS -> HealthRoutes.metricTrend(SeriesKind.LEAN_MASS.name)
    RecordTypeCode.BONE_MASS -> HealthRoutes.metricTrend(SeriesKind.BONE_MASS.name)
    RecordTypeCode.BODY_WATER_MASS -> HealthRoutes.metricTrend(SeriesKind.BODY_WATER.name)
    RecordTypeCode.BASAL_METABOLIC_RATE -> HealthRoutes.metricTrend(SeriesKind.BMR.name)
    RecordTypeCode.BODY_TEMPERATURE -> HealthRoutes.metricTrend(SeriesKind.BODY_TEMP.name)
    RecordTypeCode.HYDRATION -> HealthRoutes.metricTrend(SeriesKind.HYDRATION.name)
    RecordTypeCode.MINDFULNESS_SESSION -> HealthRoutes.metricTrend(SeriesKind.MINDFULNESS.name)
    else -> null
}
