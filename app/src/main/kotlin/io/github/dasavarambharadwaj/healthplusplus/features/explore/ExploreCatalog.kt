package io.github.dasavarambharadwaj.healthplusplus.features.explore

import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionGroup
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode

/**
 * Human-readable catalog covering all 42 `RecordTypeCode`s grouped across the 7 non-special
 * `HealthPermissionGroup` categories (`E03-REQ-08`, `DESIGN.md`).
 *
 * Special access permissions (`BACKGROUND_ACCESS`, `HISTORY_ACCESS`, `EXERCISE_ROUTES`) have no
 * `RecordTypeCode` rows and remain managed inside Onboarding.
 */
object ExploreCatalog {
    val categories: List<HealthPermissionGroup> =
        HealthPermissionGroup.entries.filterNot(HealthPermissionGroup::isSpecialAccess)

    private val typesByGroup: Map<HealthPermissionGroup, List<RecordTypeCode>> =
        RecordTypeCode.entries.groupBy(RecordTypeCode::group)

    val allRecordTypes: List<RecordTypeCode> =
        categories.flatMap { group -> typesByGroup[group].orEmpty() }

    fun typesForGroup(group: HealthPermissionGroup): List<RecordTypeCode> =
        typesByGroup[group].orEmpty()

    fun displayTitle(typeCode: RecordTypeCode): String = when (typeCode) {
        // Activity, Workouts & Movement (14)
        RecordTypeCode.STEPS -> "Steps"
        RecordTypeCode.STEPS_CADENCE -> "Step cadence"
        RecordTypeCode.DISTANCE -> "Distance"
        RecordTypeCode.ACTIVE_CALORIES_BURNED -> "Active calories"
        RecordTypeCode.TOTAL_CALORIES_BURNED -> "Total calories"
        RecordTypeCode.ELEVATION_GAINED -> "Elevation gained"
        RecordTypeCode.FLOORS_CLIMBED -> "Floors climbed"
        RecordTypeCode.SPEED -> "Speed"
        RecordTypeCode.POWER -> "Power"
        RecordTypeCode.CYCLING_PEDALING_CADENCE -> "Cycling cadence"
        RecordTypeCode.WHEELCHAIR_PUSHES -> "Wheelchair pushes"
        RecordTypeCode.EXERCISE_SESSION -> "Workouts"
        RecordTypeCode.PLANNED_EXERCISE_SESSION -> "Planned workouts"
        RecordTypeCode.ACTIVITY_INTENSITY -> "Activity intensity"

        // Heart, Cardio & Respiratory (5)
        RecordTypeCode.HEART_RATE -> "Heart rate"
        RecordTypeCode.RESTING_HEART_RATE -> "Resting heart rate"
        RecordTypeCode.HEART_RATE_VARIABILITY_RMSSD -> "Heart rate variability"
        RecordTypeCode.VO2_MAX -> "VO2 max"
        RecordTypeCode.RESPIRATORY_RATE -> "Respiratory rate"

        // Sleep & Mindfulness (2)
        RecordTypeCode.SLEEP_SESSION -> "Sleep"
        RecordTypeCode.MINDFULNESS_SESSION -> "Mindfulness"

        // Body Measurements & Composition (7)
        RecordTypeCode.WEIGHT -> "Weight"
        RecordTypeCode.HEIGHT -> "Height"
        RecordTypeCode.BODY_FAT -> "Body fat"
        RecordTypeCode.LEAN_BODY_MASS -> "Lean body mass"
        RecordTypeCode.BONE_MASS -> "Bone mass"
        RecordTypeCode.BODY_WATER_MASS -> "Body water mass"
        RecordTypeCode.BASAL_METABOLIC_RATE -> "Basal metabolic rate"

        // Vitals & Clinical Biometrics (5)
        RecordTypeCode.BLOOD_PRESSURE -> "Blood pressure"
        RecordTypeCode.OXYGEN_SATURATION -> "Blood oxygen"
        RecordTypeCode.BLOOD_GLUCOSE -> "Blood glucose"
        RecordTypeCode.BODY_TEMPERATURE -> "Body temperature"
        RecordTypeCode.SKIN_TEMPERATURE -> "Skin temperature"

        // Nutrition & Hydration (2)
        RecordTypeCode.HYDRATION -> "Hydration"
        RecordTypeCode.NUTRITION -> "Nutrition"

        // Cycle & Reproductive Health (7)
        RecordTypeCode.MENSTRUATION_PERIOD -> "Menstruation periods"
        RecordTypeCode.MENSTRUATION_FLOW -> "Menstruation flow"
        RecordTypeCode.BASAL_BODY_TEMPERATURE -> "Basal body temperature"
        RecordTypeCode.OVULATION_TEST -> "Ovulation tests"
        RecordTypeCode.CERVICAL_MUCUS -> "Cervical mucus"
        RecordTypeCode.INTERMENSTRUAL_BLEEDING -> "Intermenstrual bleeding"
        RecordTypeCode.SEXUAL_ACTIVITY -> "Sexual activity"
    }
}
