package io.github.dasavarambharadwaj.healthplusplus.healthdata.client

/**
 * Pure Kotlin read-only permission catalog for Health Connect (`INV-2`, `E01-REQ-02`, `E01-REQ-04`).
 * Contains zero `HealthConnectClient` imports so JVM tests can verify every permission string,
 * group mapping, and capability-probe omission rule directly.
 */
object HealthPermissionCatalog {
    const val PERMISSION_PREFIX = "android.permission.health."
    const val READ_PREFIX = "android.permission.health.READ_"

    const val PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND =
        "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND"
    const val PERMISSION_READ_HEALTH_DATA_HISTORY =
        "android.permission.health.READ_HEALTH_DATA_HISTORY"
    const val PERMISSION_READ_EXERCISE_ROUTES =
        "android.permission.health.READ_EXERCISE_ROUTES"

    val definitions: List<PermissionDefinition> = listOf(
        // Activity, Workouts & Movement (12 unique covering 14 record classes)
        PermissionDefinition("android.permission.health.READ_STEPS", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS, "Steps & Cadence"),
        PermissionDefinition("android.permission.health.READ_DISTANCE", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS, "Distance"),
        PermissionDefinition("android.permission.health.READ_ACTIVE_CALORIES_BURNED", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS, "Active Calories"),
        PermissionDefinition("android.permission.health.READ_TOTAL_CALORIES_BURNED", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS, "Total Calories"),
        PermissionDefinition("android.permission.health.READ_ELEVATION_GAINED", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS, "Elevation Gained"),
        PermissionDefinition("android.permission.health.READ_FLOORS_CLIMBED", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS, "Floors Climbed"),
        PermissionDefinition("android.permission.health.READ_SPEED", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS, "Speed"),
        PermissionDefinition("android.permission.health.READ_POWER", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS, "Power"),
        PermissionDefinition("android.permission.health.READ_WHEELCHAIR_PUSHES", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS, "Wheelchair Pushes"),
        PermissionDefinition("android.permission.health.READ_EXERCISE", HealthPermissionGroup.ACTIVITY_AND_WORKOUTS, "Workouts & Cycling Cadence"),
        PermissionDefinition(
            "android.permission.health.READ_PLANNED_EXERCISE",
            HealthPermissionGroup.ACTIVITY_AND_WORKOUTS,
            "Planned Workouts",
            featureFlag = HealthFeatureFlag.PLANNED_EXERCISE,
        ),
        PermissionDefinition(
            "android.permission.health.READ_ACTIVITY_INTENSITY",
            HealthPermissionGroup.ACTIVITY_AND_WORKOUTS,
            "Activity Intensity",
            featureFlag = HealthFeatureFlag.ACTIVITY_INTENSITY,
        ),

        // Heart, Cardio & Respiratory (5)
        PermissionDefinition("android.permission.health.READ_HEART_RATE", HealthPermissionGroup.HEART_AND_RESPIRATORY, "Heart Rate"),
        PermissionDefinition("android.permission.health.READ_RESTING_HEART_RATE", HealthPermissionGroup.HEART_AND_RESPIRATORY, "Resting Heart Rate"),
        PermissionDefinition("android.permission.health.READ_HEART_RATE_VARIABILITY", HealthPermissionGroup.HEART_AND_RESPIRATORY, "Heart Rate Variability"),
        PermissionDefinition("android.permission.health.READ_VO2_MAX", HealthPermissionGroup.HEART_AND_RESPIRATORY, "VO2 Max"),
        PermissionDefinition("android.permission.health.READ_RESPIRATORY_RATE", HealthPermissionGroup.HEART_AND_RESPIRATORY, "Respiratory Rate"),

        // Sleep & Mindfulness (2)
        PermissionDefinition("android.permission.health.READ_SLEEP", HealthPermissionGroup.SLEEP_AND_MINDFULNESS, "Sleep"),
        PermissionDefinition(
            "android.permission.health.READ_MINDFULNESS",
            HealthPermissionGroup.SLEEP_AND_MINDFULNESS,
            "Mindfulness",
            featureFlag = HealthFeatureFlag.MINDFULNESS_SESSION,
        ),

        // Body Measurements & Composition (7)
        PermissionDefinition("android.permission.health.READ_WEIGHT", HealthPermissionGroup.BODY_COMPOSITION, "Weight"),
        PermissionDefinition("android.permission.health.READ_HEIGHT", HealthPermissionGroup.BODY_COMPOSITION, "Height"),
        PermissionDefinition("android.permission.health.READ_BODY_FAT", HealthPermissionGroup.BODY_COMPOSITION, "Body Fat"),
        PermissionDefinition("android.permission.health.READ_LEAN_BODY_MASS", HealthPermissionGroup.BODY_COMPOSITION, "Lean Body Mass"),
        PermissionDefinition("android.permission.health.READ_BONE_MASS", HealthPermissionGroup.BODY_COMPOSITION, "Bone Mass"),
        PermissionDefinition("android.permission.health.READ_BODY_WATER_MASS", HealthPermissionGroup.BODY_COMPOSITION, "Body Water Mass"),
        PermissionDefinition("android.permission.health.READ_BASAL_METABOLIC_RATE", HealthPermissionGroup.BODY_COMPOSITION, "Basal Metabolic Rate"),

        // Vitals & Clinical Biometrics (5)
        PermissionDefinition("android.permission.health.READ_BLOOD_PRESSURE", HealthPermissionGroup.VITALS, "Blood Pressure"),
        PermissionDefinition("android.permission.health.READ_OXYGEN_SATURATION", HealthPermissionGroup.VITALS, "Blood Oxygen"),
        PermissionDefinition("android.permission.health.READ_BLOOD_GLUCOSE", HealthPermissionGroup.VITALS, "Blood Glucose"),
        PermissionDefinition("android.permission.health.READ_BODY_TEMPERATURE", HealthPermissionGroup.VITALS, "Body Temperature"),
        PermissionDefinition(
            "android.permission.health.READ_SKIN_TEMPERATURE",
            HealthPermissionGroup.VITALS,
            "Skin Temperature",
            featureFlag = HealthFeatureFlag.SKIN_TEMPERATURE,
        ),

        // Nutrition & Hydration (2)
        PermissionDefinition("android.permission.health.READ_HYDRATION", HealthPermissionGroup.NUTRITION_AND_HYDRATION, "Hydration"),
        PermissionDefinition("android.permission.health.READ_NUTRITION", HealthPermissionGroup.NUTRITION_AND_HYDRATION, "Nutrition"),

        // Cycle & Reproductive Health (6 unique covering 7 record classes)
        PermissionDefinition("android.permission.health.READ_MENSTRUATION", HealthPermissionGroup.CYCLE_TRACKING, "Menstruation & Flow"),
        PermissionDefinition("android.permission.health.READ_BASAL_BODY_TEMPERATURE", HealthPermissionGroup.CYCLE_TRACKING, "Basal Body Temperature"),
        PermissionDefinition("android.permission.health.READ_OVULATION_TEST", HealthPermissionGroup.CYCLE_TRACKING, "Ovulation Test"),
        PermissionDefinition("android.permission.health.READ_CERVICAL_MUCUS", HealthPermissionGroup.CYCLE_TRACKING, "Cervical Mucus"),
        PermissionDefinition("android.permission.health.READ_INTERMENSTRUAL_BLEEDING", HealthPermissionGroup.CYCLE_TRACKING, "Intermenstrual Bleeding"),
        PermissionDefinition("android.permission.health.READ_SEXUAL_ACTIVITY", HealthPermissionGroup.CYCLE_TRACKING, "Sexual Activity"),

        // Special Access & Routes (3)
        PermissionDefinition(
            permission = PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND,
            group = HealthPermissionGroup.BACKGROUND_ACCESS,
            displayLabel = "Background Reads",
            featureFlag = HealthFeatureFlag.READ_HEALTH_DATA_IN_BACKGROUND,
            isSpecialAccess = true,
        ),
        PermissionDefinition(
            permission = PERMISSION_READ_HEALTH_DATA_HISTORY,
            group = HealthPermissionGroup.HISTORY_ACCESS,
            displayLabel = "History (>30 days)",
            featureFlag = HealthFeatureFlag.READ_HEALTH_DATA_HISTORY,
            isSpecialAccess = true,
        ),
        PermissionDefinition(
            permission = PERMISSION_READ_EXERCISE_ROUTES,
            group = HealthPermissionGroup.EXERCISE_ROUTES,
            displayLabel = "Exercise Routes",
            isSpecialAccess = true,
        ),
    )

    val allPermissions: Set<String> = definitions.mapTo(linkedSetOf(), PermissionDefinition::permission)

    val recordPermissions: Set<String> = definitions
        .filterNot(PermissionDefinition::isSpecialAccess)
        .mapTo(linkedSetOf(), PermissionDefinition::permission)

    val specialAccessPermissions: Set<String> = definitions
        .filter(PermissionDefinition::isSpecialAccess)
        .mapTo(linkedSetOf(), PermissionDefinition::permission)

    fun groupedDefinitions(): Map<HealthPermissionGroup, List<PermissionDefinition>> =
        definitions.groupBy(PermissionDefinition::group)

    /**
     * Returns only permissions supported on the current device (omits `UNAVAILABLE` feature-gated
     * permissions so permission requests never ask for unsupported capabilities).
     */
    fun requestablePermissionsFor(
        group: HealthPermissionGroup,
        featureAvailability: Map<HealthFeatureFlag, Boolean>,
    ): Set<String> {
        if (group == HealthPermissionGroup.EXERCISE_ROUTES) {
            // READ_EXERCISE_ROUTES is granted manually inside Android Health Connect settings.
            return emptySet()
        }
        return definitions
            .asSequence()
            .filter { it.group == group }
            .filter { def -> def.featureFlag == null || featureAvailability[def.featureFlag] == true }
            .mapTo(linkedSetOf(), PermissionDefinition::permission)
    }

    /**
     * Returns all non-special read permissions supported on the current device.
     */
    fun allRequestableRecordPermissions(
        featureAvailability: Map<HealthFeatureFlag, Boolean>,
    ): Set<String> = definitions
        .asSequence()
        .filterNot(PermissionDefinition::isSpecialAccess)
        .filter { def -> def.featureFlag == null || featureAvailability[def.featureFlag] == true }
        .mapTo(linkedSetOf(), PermissionDefinition::permission)

    fun resolvePermissionState(
        definition: PermissionDefinition,
        grantedPermissions: Set<String>,
        featureAvailability: Map<HealthFeatureFlag, Boolean>,
    ): HealthPermissionState {
        val flag = definition.featureFlag
        if (flag != null && featureAvailability[flag] != true) {
            return HealthPermissionState.UNAVAILABLE
        }
        return if (definition.permission in grantedPermissions) {
            HealthPermissionState.GRANTED
        } else {
            HealthPermissionState.DENIED
        }
    }

    fun resolveAllStates(
        grantedPermissions: Set<String>,
        featureAvailability: Map<HealthFeatureFlag, Boolean>,
    ): List<PermissionEntry> = definitions.map { definition ->
        PermissionEntry(
            definition = definition,
            state = resolvePermissionState(
                definition = definition,
                grantedPermissions = grantedPermissions,
                featureAvailability = featureAvailability,
            ),
        )
    }
}
