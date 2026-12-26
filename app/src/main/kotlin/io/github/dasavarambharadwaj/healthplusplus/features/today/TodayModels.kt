package io.github.dasavarambharadwaj.healthplusplus.features.today

import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoutineTarget

enum class TodayMetricDataState {
    AVAILABLE,
    MISSING_DATA,
    PERMISSION_DENIED,
    PERMISSION_UNAVAILABLE,
    ERROR,
}

enum class TodayTargetSource {
    DEFAULT_GOAL,
    LOCAL_ROUTINE_TARGET,
}

data class TodayProvenance(
    val dataOriginPackage: String,
    val deviceManufacturer: String? = null,
    val deviceModel: String? = null,
    val recordingMethod: Int? = null,
) {
    val deviceLabel: String?
        get() = listOfNotNull(
            deviceManufacturer?.takeIf { it.isNotBlank() },
            deviceModel?.takeIf { it.isNotBlank() },
        ).joinToString(" ").takeIf { it.isNotBlank() }

    val recordingMethodLabel: String
        get() = when (recordingMethod) {
            0 -> "Unknown method"
            1 -> "Active recording"
            2 -> "Automatic recording"
            3 -> "Confirmed manually"
            null -> "Unknown method"
            else -> "Recording method $recordingMethod"
        }

    val summary: String
        get() = listOfNotNull(
            dataOriginPackage.takeIf { it.isNotBlank() },
            deviceLabel,
            recordingMethod?.let { "Method: $recordingMethodLabel" },
        ).joinToString(" · ")
}

data class TodayDateRibbonItem(
    val localDateIso: String,
    val dayInitial: String,
    val dayOfMonth: Int,
    val isSelected: Boolean,
    val isToday: Boolean,
    val hasCachedData: Boolean = false,
)

data class TodayMetricValue(
    val definition: TodayMetricDefinition,
    val primaryText: String? = null,
    val secondaryText: String? = null,
    val goalPercentText: String? = null,
    val goalFraction: Float? = null,
    val rawValue: Double? = null,
    val rawValueText: String? = null,
    val dataState: TodayMetricDataState = TodayMetricDataState.AVAILABLE,
    val statusMessage: String? = null,
    val provenance: List<TodayProvenance> = emptyList(),
    val detailLines: List<String> = emptyList(),
    val targetValue: Double? = null,
    val targetSource: TodayTargetSource? = null,
    val isLatestFallback: Boolean = false,
    val fallbackDateLabel: String? = null,
) {
    val key: String get() = definition.key
    val label: String get() = definition.label
    val kind: TodayMetricKind get() = definition.kind

    /** Missing/denied metrics render a calm raw em dash while granted metrics still render (`INV-4`). */
    val displayPrimaryText: String
        get() = primaryText ?: MISSING_VALUE

    val isAvailable: Boolean
        get() = dataState == TodayMetricDataState.AVAILABLE && primaryText != null

    companion object {
        const val MISSING_VALUE = "—"
    }
}

enum class TodayTrackRowStyle {
    RECORDED,
    PLANNED,
}

enum class TodayTrackKind {
    SLEEP,
    WORKOUT,
    SUMMARY,
    PLANNED_WORKOUT,
    ROUTINE_TARGET,
}

data class TodayTrackRow(
    val id: String,
    val kind: TodayTrackKind,
    val style: TodayTrackRowStyle,
    val sortEpochMs: Long,
    val timeLabel: String,
    val title: String,
    val detailLine: String,
    val recordId: String? = null,
    val canOpenWorkoutDetail: Boolean = false,
    val provenance: List<TodayProvenance> = emptyList(),
    val detailLines: List<String> = emptyList(),
    val isLocalRoutine: Boolean = false,
)

data class TodaySnapshot(
    val dateLabel: String,
    val localDateIso: String,
    val metrics: List<TodayMetricValue>,
    val trackRows: List<TodayTrackRow>,
    val generatedAtEpochMs: Long,
    val isViewingToday: Boolean = true,
    val dateRibbon: List<TodayDateRibbonItem> = emptyList(),
)

data class TodayUiState(
    val dateLabel: String = "",
    val selectedDateIso: String = "",
    val isViewingToday: Boolean = true,
    val dateRibbon: List<TodayDateRibbonItem> = emptyList(),
    val pages: List<List<TodayMetricValue>> = emptyList(),
    val focusLayout: List<FocusBoxPlacement> = FocusGridCatalog.defaultLayout(),
    val metricsByKey: Map<String, TodayMetricValue> = emptyMap(),
    val pinnedKeys: List<String> = TodayMetricCatalog.defaultPinnedKeys,
    val allPinnedCount: Int = FocusGridCatalog.defaultLayout().size,
    val isEditing: Boolean = false,
    val pickerPool: List<TodayMetricDefinition> = TodayMetricCatalog.definitions,
    val trackRows: List<TodayTrackRow> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val minPinnedCount: Int = 1,
    val routineTargets: List<TodayTrackRoutineTarget> = emptyList(),
) {
    val pageCount: Int get() = FocusGridCatalog.pageCount(focusLayout)
}
