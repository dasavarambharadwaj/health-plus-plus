package io.github.dasavarambharadwaj.healthplusplus.features.explore

import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionGroup
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode

data class ExploreProvenanceItemUi(
    val originPackage: String,
    val deviceLabel: String?,
    val recordingMethodLabel: String,
    val recordCount: Int,
) {
    val summaryLine: String
        get() = listOfNotNull(
            originPackage.takeIf(String::isNotBlank),
            deviceLabel?.takeIf(String::isNotBlank),
            recordingMethodLabel.takeIf(String::isNotBlank),
        ).joinToString(" · ")
}

data class ExploreRecentEntryUi(
    val recordId: String,
    val valueText: String,
    val timestampLabel: String,
    val sourceSummary: String,
    val detailLines: List<String>,
)

data class ExploreMetricRowUi(
    val typeCode: RecordTypeCode,
    val title: String,
    val valueText: String,
    val recordCount: Int,
    val latestTimestampLabel: String?,
    val provenanceSummary: String?,
    val extraSourceCount: Int,
    val hasRecords: Boolean,
    val isTodayAggregate: Boolean = false,
)

data class ExploreDeniedMetricUi(
    val typeCode: RecordTypeCode,
    val title: String,
    val permissionName: String,
    val state: HealthPermissionState,
)

data class ExploreCategoryUi(
    val group: HealthPermissionGroup,
    val grantedMetrics: List<ExploreMetricRowUi>,
    val deniedMetrics: List<ExploreDeniedMetricUi>,
    val unavailableMetrics: List<ExploreDeniedMetricUi>,
    val requestableDeniedPermissions: Set<String>,
) {
    val totalGrantedCount: Int get() = grantedMetrics.size
    val totalDeniedCount: Int get() = deniedMetrics.size
    val totalUnavailableCount: Int get() = unavailableMetrics.size

    val statusLabel: String
        get() = when {
            grantedMetrics.isNotEmpty() && deniedMetrics.isEmpty() -> "GRANTED"
            grantedMetrics.isNotEmpty() && deniedMetrics.isNotEmpty() -> "PARTIAL"
            deniedMetrics.isNotEmpty() -> "DENIED"
            unavailableMetrics.isNotEmpty() -> "UNAVAILABLE"
            else -> "UNKNOWN"
        }
}

data class ExploreMetricDetailUi(
    val typeCode: RecordTypeCode,
    val title: String,
    val recordCount: Int,
    val latestValueText: String,
    val provenance: List<ExploreProvenanceItemUi>,
    val recentEntries: List<ExploreRecentEntryUi>,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

data class ExploreUiState(
    val isLoading: Boolean = true,
    val categories: List<ExploreCategoryUi> = emptyList(),
    val grantedMetricCount: Int = 0,
    val deniedMetricCount: Int = 0,
    val unavailableMetricCount: Int = 0,
    val hasPermissionSnapshot: Boolean = false,
    val allRequestableDeniedPermissions: Set<String> = emptySet(),
    val selectedDetail: ExploreMetricDetailUi? = null,
    val errorMessage: String? = null,
)
