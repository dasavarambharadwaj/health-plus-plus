package io.github.dasavarambharadwaj.healthplusplus.healthdata.client

/**
 * Runtime Health Connect feature flags probed via `getFeatureStatus()` before requesting
 * optional or newer permissions (`INV-4`, `E01-REQ-04`).
 */
enum class HealthFeatureFlag {
    READ_HEALTH_DATA_IN_BACKGROUND,
    READ_HEALTH_DATA_HISTORY,
    SKIN_TEMPERATURE,
    PLANNED_EXERCISE,
    MINDFULNESS_SESSION,
    ACTIVITY_INTENSITY,
}

/**
 * Logical grouping for onboarding permission prompts and `Changes` token areas.
 */
enum class HealthPermissionGroup(
    val displayTitle: String,
    val description: String,
    val isSpecialAccess: Boolean = false,
) {
    ACTIVITY_AND_WORKOUTS(
        displayTitle = "Activity & Workouts",
        description = "Steps, distance, calories, workouts, planned sessions, and intensity.",
    ),
    HEART_AND_RESPIRATORY(
        displayTitle = "Heart & Respiratory",
        description = "Heart rate, resting HR, HRV, VO2 max, and respiratory rate.",
    ),
    SLEEP_AND_MINDFULNESS(
        displayTitle = "Sleep & Mindfulness",
        description = "Sleep sessions, stages, and mindfulness records.",
    ),
    BODY_COMPOSITION(
        displayTitle = "Body Measurements",
        description = "Weight, height, body fat, lean mass, bone/water mass, and BMR.",
    ),
    VITALS(
        displayTitle = "Vitals",
        description = "Blood pressure, blood oxygen, glucose, body and skin temperature.",
    ),
    NUTRITION_AND_HYDRATION(
        displayTitle = "Nutrition & Hydration",
        description = "Water intake and meal nutrition records.",
    ),
    CYCLE_TRACKING(
        displayTitle = "Cycle Tracking",
        description = "Menstruation, basal body temperature, ovulation, and related logs.",
    ),
    BACKGROUND_ACCESS(
        displayTitle = "Background Read Access",
        description = "Allows local syncing when health ++ is not open.",
        isSpecialAccess = true,
    ),
    HISTORY_ACCESS(
        displayTitle = "Historical Data (>30 Days)",
        description = "Allows reading records older than 30 days prior to grant.",
        isSpecialAccess = true,
    ),
    EXERCISE_ROUTES(
        displayTitle = "Workout Routes (Manual)",
        description = "GPS workout paths; toggled manually inside Health Connect settings.",
        isSpecialAccess = true,
    ),
}

enum class HealthPermissionState {
    GRANTED,
    DENIED,
    UNAVAILABLE,
    UNKNOWN,
}

enum class HealthConnectAvailability {
    AVAILABLE,
    SDK_UNAVAILABLE,
    SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED,
}

data class PermissionDefinition(
    val permission: String,
    val group: HealthPermissionGroup,
    val displayLabel: String,
    val featureFlag: HealthFeatureFlag? = null,
    val isSpecialAccess: Boolean = false,
)

data class PermissionEntry(
    val definition: PermissionDefinition,
    val state: HealthPermissionState,
)
