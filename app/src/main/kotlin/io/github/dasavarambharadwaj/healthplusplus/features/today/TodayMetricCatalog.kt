package io.github.dasavarambharadwaj.healthplusplus.features.today

import io.github.dasavarambharadwaj.healthplusplus.features.explore.ExploreCatalog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode

enum class TodayMetricKind {
    /** Goal percentage ring for additive daily goals without deriving health scores. */
    GOAL_RING,

    /** Raw text pair (e.g., Sleep duration + raw wake/stage subtitle, Total Burn). */
    PAIR,

    /** Pure raw number + unit + label (no bars, rings, deltas, or interpretations). */
    PURE_NUMBER,
}

data class TodayMetricDefinition(
    val key: String,
    val label: String,
    val kind: TodayMetricKind,
    val recordType: RecordTypeCode,
    val requiredPermission: String,
    val unit: String,
    val defaultGoalTarget: Double? = null,
    val goalUnit: String? = null,
    val isDefaultPinned: Boolean = false,
    val description: String,
)

/**
 * Stage 1 raw metric catalog matching the locked `DESIGN.md` 12-item picker pool and 9-item
 * default carousel (`E03-REQ-03`, `E03-REQ-04`, `E03-REQ-06`).
 */
object TodayMetricCatalog {
    const val KEY_STEPS = "steps"
    const val KEY_SLEEP = "sleep"
    const val KEY_ACTIVE_BURN = "burn"
    const val KEY_HRV = "hrv"
    const val KEY_RESTING_HR = "rhr"
    const val KEY_HEART_RATE = "hr24"
    const val KEY_DISTANCE = "dist"
    const val KEY_INTENSITY = "int"
    const val KEY_SPO2 = "spo2"
    const val KEY_SKIN_TEMP = "skin"
    const val KEY_TOTAL_BURN = "totcal"
    const val KEY_FLOORS = "floors"

    // Configurable derived score boxes (placed inside the upper 4x6 Focus grid).
    const val KEY_READINESS = "readiness"
    const val KEY_SLEEP_SCORE = "sleep_score"
    const val KEY_CARDIO_LOAD = "cardio_load"
    const val KEY_BIO_AGE = "bio_age"

    val scoreKeys: Set<String> = setOf(
        KEY_READINESS,
        KEY_SLEEP_SCORE,
        KEY_CARDIO_LOAD,
        KEY_BIO_AGE,
    )

    const val SLOTS_PER_PAGE = 3
    const val MIN_PINNED_COUNT = 3

    val definitions: List<TodayMetricDefinition> = listOf(
        ring(
            key = KEY_STEPS,
            label = "Steps",
            recordType = RecordTypeCode.STEPS,
            unit = "count",
            target = 10_000.0,
            isDefaultPinned = true,
            description = "Daily step count synced from Health Connect.",
        ),
        pair(
            key = KEY_SLEEP,
            label = "Sleep",
            recordType = RecordTypeCode.SLEEP_SESSION,
            unit = "duration",
            isDefaultPinned = true,
            description = "Raw sleep session duration and wake time/stages.",
        ),
        ring(
            key = KEY_ACTIVE_BURN,
            label = "Active Burn",
            recordType = RecordTypeCode.ACTIVE_CALORIES_BURNED,
            unit = "kcal",
            target = 600.0,
            isDefaultPinned = true,
            description = "Active energy burned today in kilocalories.",
        ),
        pureNumber(
            key = KEY_HRV,
            label = "HRV",
            recordType = RecordTypeCode.HEART_RATE_VARIABILITY_RMSSD,
            unit = "ms",
            isDefaultPinned = true,
            description = "Latest raw heart rate variability (RMSSD) in milliseconds.",
        ),
        pureNumber(
            key = KEY_RESTING_HR,
            label = "Resting HR",
            recordType = RecordTypeCode.RESTING_HEART_RATE,
            unit = "bpm",
            isDefaultPinned = true,
            description = "Latest raw resting heart rate in beats per minute.",
        ),
        pureNumber(
            key = KEY_HEART_RATE,
            label = "Heart Rate",
            recordType = RecordTypeCode.HEART_RATE,
            unit = "bpm",
            isDefaultPinned = true,
            description = "Raw heart rate aggregate for today.",
        ),
        ring(
            key = KEY_DISTANCE,
            label = "Distance",
            recordType = RecordTypeCode.DISTANCE,
            unit = "m",
            target = 8_000.0,
            isDefaultPinned = true,
            description = "Distance covered today in meters.",
        ),
        ring(
            key = KEY_INTENSITY,
            label = "Intensity",
            recordType = RecordTypeCode.ACTIVITY_INTENSITY,
            unit = "min",
            target = 60.0,
            isDefaultPinned = true,
            description = "Activity intensity duration today in minutes.",
        ),
        pureNumber(
            key = KEY_SPO2,
            label = "SpO2",
            recordType = RecordTypeCode.OXYGEN_SATURATION,
            unit = "%",
            isDefaultPinned = true,
            description = "Latest raw blood oxygen saturation percentage.",
        ),
        pureNumber(
            key = KEY_SKIN_TEMP,
            label = "Skin Temp",
            recordType = RecordTypeCode.SKIN_TEMPERATURE,
            unit = "°C",
            description = "Latest raw skin temperature baseline or delta.",
        ),
        pair(
            key = KEY_TOTAL_BURN,
            label = "Total Burn",
            recordType = RecordTypeCode.TOTAL_CALORIES_BURNED,
            unit = "kcal",
            description = "Total energy burned today in kilocalories.",
        ),
        ring(
            key = KEY_FLOORS,
            label = "Floors",
            recordType = RecordTypeCode.FLOORS_CLIMBED,
            unit = "floors",
            target = 20.0,
            description = "Floors climbed today.",
        ),
    )

    val defaultPinnedKeys: List<String> = definitions.filter { it.isDefaultPinned }.map { it.key }

    private val coreRecordTypes: Set<RecordTypeCode> = definitions.map { it.recordType }.toSet()

    val scoreDefinitions: List<TodayMetricDefinition> = listOf(
        pureNumber(
            key = KEY_READINESS,
            label = "Readiness",
            recordType = RecordTypeCode.HEART_RATE_VARIABILITY_RMSSD,
            unit = "/ 100",
            description = "Transparent on-device readiness index combining sleep score, HRV, resting HR, and breathing rate vs baseline.",
        ),
        pureNumber(
            key = KEY_SLEEP_SCORE,
            label = "Sleep score",
            recordType = RecordTypeCode.SLEEP_SESSION,
            unit = "/ 100",
            description = "Transparent on-device sleep quality score from duration, efficiency, restorative stages, and regularity.",
        ),
        pureNumber(
            key = KEY_CARDIO_LOAD,
            label = "Cardio load",
            recordType = RecordTypeCode.ACTIVE_CALORIES_BURNED,
            unit = "/ 21",
            description = "0–21 daily strain index from active calories, steps, and weekly MVPA minutes.",
        ),
        pureNumber(
            key = KEY_BIO_AGE,
            label = "Biological age",
            recordType = RecordTypeCode.RESTING_HEART_RATE,
            unit = "yrs",
            description = "Opt-in HUNT aerobic Fitness Age estimate (Nes et al., 2011). Rough population estimate, not clinical age.",
        ),
    )

    /**
     * All 42 Health Connect record types plus the 4 configurable score boxes selectable on
     * `Today` (`E03-REQ-12`, `E13-REQ-01`), reusing `ExploreCatalog.displayTitle()` so zero
     * Kotlin `*Record` class names appear in UI.
     */
    val allDefinitions: List<TodayMetricDefinition> = definitions +
        scoreDefinitions +
        ExploreCatalog.allRecordTypes
            .filterNot { it in coreRecordTypes }
            .map { typeCode ->
                pureNumber(
                    key = keyForRecordType(typeCode),
                    label = ExploreCatalog.displayTitle(typeCode),
                    recordType = typeCode,
                    unit = "",
                    description = "Latest cached ${ExploreCatalog.displayTitle(typeCode).lowercase()} reading from Health Connect.",
                )
            }

    private val byKey: Map<String, TodayMetricDefinition> = definitions.associateBy { it.key }
    private val allByKey: Map<String, TodayMetricDefinition> = allDefinitions.associateBy { it.key }

    fun keyForRecordType(typeCode: RecordTypeCode): String =
        definitions.firstOrNull { it.recordType == typeCode }?.key ?: "hc_${typeCode.name.lowercase()}"

    fun definition(key: String): TodayMetricDefinition? = allByKey[key]

    fun normalizedPinnedKeys(keys: List<String>): List<String> {
        val filtered = keys.filter { key -> allByKey.containsKey(key) }.distinct()
        if (filtered.isEmpty()) return defaultPinnedKeys
        if (filtered.size >= MIN_PINNED_COUNT) return filtered
        val padded = filtered.toMutableList()
        for (key in defaultPinnedKeys) {
            if (padded.size >= MIN_PINNED_COUNT) break
            if (key !in padded) padded.add(key)
        }
        return padded
    }

    fun pageCount(pinnedCount: Int): Int {
        if (pinnedCount <= 0) return 0
        return (pinnedCount + SLOTS_PER_PAGE - 1) / SLOTS_PER_PAGE
    }

    fun pageIndexForSlot(slotIndex: Int): Int = slotIndex / SLOTS_PER_PAGE

    private fun ring(
        key: String,
        label: String,
        recordType: RecordTypeCode,
        unit: String,
        target: Double,
        isDefaultPinned: Boolean = false,
        description: String,
    ) = TodayMetricDefinition(
        key = key,
        label = label,
        kind = TodayMetricKind.GOAL_RING,
        recordType = recordType,
        requiredPermission = recordType.permissionName,
        unit = unit,
        defaultGoalTarget = target,
        goalUnit = unit,
        isDefaultPinned = isDefaultPinned,
        description = description,
    )

    private fun pair(
        key: String,
        label: String,
        recordType: RecordTypeCode,
        unit: String,
        isDefaultPinned: Boolean = false,
        description: String,
    ) = TodayMetricDefinition(
        key = key,
        label = label,
        kind = TodayMetricKind.PAIR,
        recordType = recordType,
        requiredPermission = recordType.permissionName,
        unit = unit,
        isDefaultPinned = isDefaultPinned,
        description = description,
    )

    private fun pureNumber(
        key: String,
        label: String,
        recordType: RecordTypeCode,
        unit: String,
        isDefaultPinned: Boolean = false,
        description: String,
    ) = TodayMetricDefinition(
        key = key,
        label = label,
        kind = TodayMetricKind.PURE_NUMBER,
        recordType = recordType,
        requiredPermission = recordType.permissionName,
        unit = unit,
        isDefaultPinned = isDefaultPinned,
        description = description,
    )
}
