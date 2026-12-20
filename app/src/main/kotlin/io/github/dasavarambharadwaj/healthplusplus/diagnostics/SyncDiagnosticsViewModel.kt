package io.github.dasavarambharadwaj.healthplusplus.diagnostics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.GuardOperation
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.GuardSnapshot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedTypeState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionSnapshot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.ProvenanceSummary
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncChangeNotifier
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncReason
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncTrigger
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncLastOutcome
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncStateStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class OperationCountUi(
    val operationName: String,
    val count: Long,
)

data class ProvenanceLineUi(
    val originPackage: String,
    val deviceLabel: String,
    val recordingMethodLabel: String,
    val count: Int,
)

data class TypeDiagnosticUi(
    val typeCode: Int,
    val recordClassName: String,
    val permissionState: HealthPermissionState,
    val recordCount: Int,
    val lastErrorCode: String?,
    val provenanceLines: List<ProvenanceLineUi>,
)

/**
 * Strictly privacy-safe UI state for local Diagnostics (`E01-REQ-14`, `INV-1`).
 * Contains counts, statuses, codes, permission states, operation counters, and source/device
 * provenance ONLY — zero health values, record timestamps, names, or record IDs.
 */
data class SyncDiagnosticsUiState(
    val isSyncing: Boolean = false,
    val lastSyncStatus: String = SyncLastOutcome.STATUS_NEVER,
    val lastSyncReason: String = SyncReason.APP_OPEN.name,
    val lastSyncSummary: String = "No sync run recorded yet.",
    val lastSyncErrorCode: String? = null,
    val totalGuardCalls: Long = 0L,
    val rateLimitHits: Long = 0L,
    val backoffStep: Int = 0,
    val isBackedOff: Boolean = false,
    val backoffRemainingSeconds: Long = 0L,
    val operationCounts: List<OperationCountUi> = emptyList(),
    val grantedPermissionsCount: Int = 0,
    val deniedPermissionsCount: Int = 0,
    val unavailablePermissionsCount: Int = 0,
    val typeRows: List<TypeDiagnosticUi> = emptyList(),
)

private data class DiagnosticInputs(
    val isSyncing: Boolean,
    val outcome: SyncLastOutcome?,
    val guard: GuardSnapshot,
    val permissions: List<PermissionSnapshot>,
    val typeStates: List<CachedTypeState>,
)

class SyncDiagnosticsViewModel(
    private val healthCacheRepository: HealthCacheRepository,
    private val permissionStateRepository: PermissionStateRepository,
    private val syncStateStore: SyncStateStore,
    private val guardSnapshotFlow: StateFlow<GuardSnapshot>,
    private val isSyncingFlow: StateFlow<Boolean>,
    private val syncChangeNotifier: SyncChangeNotifier,
    private val syncTrigger: SyncTrigger,
    private val dispatchers: DispatcherProvider,
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val provenanceSummaries = MutableStateFlow<List<ProvenanceSummary>>(emptyList())
    private val refreshTick = MutableStateFlow(0L)

    private val baseInputs = combine(
        isSyncingFlow,
        syncStateStore.observeLastOutcome(),
        guardSnapshotFlow,
        permissionStateRepository.observeSnapshots(),
        healthCacheRepository.observeTypeStates(),
    ) { isSyncing, outcome, guard, permissions, typeStates ->
        DiagnosticInputs(
            isSyncing = isSyncing,
            outcome = outcome,
            guard = guard,
            permissions = permissions,
            typeStates = typeStates,
        )
    }

    val uiState: StateFlow<SyncDiagnosticsUiState> = combine(
        baseInputs,
        provenanceSummaries,
        refreshTick,
    ) { inputs, provenance, _ ->
        buildUiState(inputs, provenance)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SyncDiagnosticsUiState(),
    )

    init {
        viewModelScope.launch {
            loadProvenance()
        }
        viewModelScope.launch {
            syncChangeNotifier.changes.collect {
                loadProvenance()
            }
        }
        viewModelScope.launch {
            guardSnapshotFlow.collectLatest { guard ->
                val remainingMs = guard.remainingBackoffMs(clockEpochMs())
                if (remainingMs > 0L) {
                    delay(remainingMs)
                    refreshTick.value += 1L
                }
            }
        }
    }

    fun refresh() {
        refreshTick.value += 1L
        viewModelScope.launch {
            loadProvenance()
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            withContext(dispatchers.io) {
                syncTrigger.requestSync(SyncReason.MANUAL_REFRESH)
            }
            loadProvenance()
        }
    }

    private suspend fun loadProvenance() {
        val summaries = withContext(dispatchers.io) {
            healthCacheRepository.getProvenanceSummaries()
        }
        provenanceSummaries.value = summaries
    }

    private fun buildUiState(
        inputs: DiagnosticInputs,
        provenance: List<ProvenanceSummary>,
    ): SyncDiagnosticsUiState {
        val now = clockEpochMs()
        val outcome = inputs.outcome ?: SyncLastOutcome()
        val guard = inputs.guard
        val permissionByName = inputs.permissions.associateBy(PermissionSnapshot::permissionName)
        val typeStateByCode = inputs.typeStates.associateBy(CachedTypeState::typeCode)
        val provenanceByCode = provenance.groupBy(ProvenanceSummary::typeCode)

        val granted = inputs.permissions.count { it.state == HealthPermissionState.GRANTED }
        val denied = inputs.permissions.count { it.state == HealthPermissionState.DENIED }
        val unavailable = inputs.permissions.count { it.state == HealthPermissionState.UNAVAILABLE }

        val typeRows = RecordTypeCode.entries.map { type ->
            val state = typeStateByCode[type.code]
            val permissionState = permissionByName[type.permissionName]?.state
                ?: HealthPermissionState.UNKNOWN
            val provLines = provenanceByCode[type.code].orEmpty().map { summary ->
                ProvenanceLineUi(
                    originPackage = summary.dataOriginPackage,
                    deviceLabel = formatDeviceLabel(summary),
                    recordingMethodLabel = formatRecordingMethod(summary.recordingMethod),
                    count = summary.recordCount,
                )
            }
            TypeDiagnosticUi(
                typeCode = type.code,
                recordClassName = type.recordClassName,
                permissionState = permissionState,
                recordCount = state?.recordCount ?: provLines.sumOf(ProvenanceLineUi::count),
                lastErrorCode = state?.lastErrorCode,
                provenanceLines = provLines,
            )
        }

        val summaryText = if (outcome.status == SyncLastOutcome.STATUS_NEVER) {
            "No sync run recorded yet."
        } else {
            buildString {
                append("Types updated: ").append(outcome.updatedTypesCount)
                append(" · Upserted: ").append(outcome.upsertedCount)
                append(" · Deleted: ").append(outcome.deletedCount)
                append(" · Skipped: ").append(outcome.skippedTypesCount)
                if (outcome.routesRefreshedCount > 0) {
                    append(" · Routes: ").append(outcome.routesRefreshedCount)
                }
                if (outcome.sweepInsertedCount > 0) {
                    append(" · Sweep inserts: ").append(outcome.sweepInsertedCount)
                }
                if (outcome.aggregatesUpdatedCount > 0) {
                    append(" · Aggregates: ").append(outcome.aggregatesUpdatedCount)
                }
                if (outcome.hrMinutesUpdatedCount > 0) {
                    append(" · HR min: ").append(outcome.hrMinutesUpdatedCount)
                }
            }
        }

        val remainingMs = guard.remainingBackoffMs(now)
        val remainingSeconds = if (remainingMs > 0L) (remainingMs + 999L) / 1000L else 0L

        val opCounts = GuardOperation.entries.map { op ->
            OperationCountUi(
                operationName = op.name,
                count = guard.callCounts[op] ?: 0L,
            )
        }

        return SyncDiagnosticsUiState(
            isSyncing = inputs.isSyncing,
            lastSyncStatus = outcome.status,
            lastSyncReason = outcome.reason,
            lastSyncSummary = summaryText,
            lastSyncErrorCode = outcome.errorCode ?: if (
                guard.isBackedOffAt(now) || outcome.status == SyncLastOutcome.STATUS_NEVER
            ) {
                guard.lastErrorCode
            } else {
                null
            },
            totalGuardCalls = guard.totalCalls,
            rateLimitHits = guard.rateLimitHits,
            backoffStep = guard.backoffStep,
            isBackedOff = guard.isBackedOffAt(now),
            backoffRemainingSeconds = remainingSeconds,
            operationCounts = opCounts,
            grantedPermissionsCount = granted,
            deniedPermissionsCount = denied,
            unavailablePermissionsCount = unavailable,
            typeRows = typeRows,
        )
    }

    private fun formatDeviceLabel(summary: ProvenanceSummary): String {
        val parts = listOfNotNull(
            summary.deviceManufacturer?.takeIf(String::isNotBlank),
            summary.deviceModel?.takeIf(String::isNotBlank),
        )
        val typeLabel = formatDeviceType(summary.deviceType)
        return if (parts.isNotEmpty()) {
            "${parts.joinToString(" ")} ($typeLabel)"
        } else {
            typeLabel
        }
    }

    private fun formatDeviceType(deviceType: Int?): String = when (deviceType) {
        1 -> "WATCH"
        2 -> "PHONE"
        3 -> "SCALE"
        4 -> "RING"
        5 -> "HEAD_MOUNTED"
        6 -> "FITNESS_BAND"
        7 -> "CHEST_STRAP"
        8 -> "SMART_DISPLAY"
        9 -> "MEDICAL_DEVICE"
        10 -> "GLASSES"
        11 -> "HEARABLE"
        12 -> "FITNESS_MACHINE"
        13 -> "FITNESS_EQUIPMENT"
        14 -> "PORTABLE_COMPUTER"
        15 -> "METER"
        else -> "UNKNOWN"
    }

    private fun formatRecordingMethod(method: Int): String = when (method) {
        1 -> "ACTIVELY_RECORDED"
        2 -> "AUTOMATICALLY_RECORDED"
        3 -> "MANUAL_ENTRY"
        else -> "UNKNOWN"
    }
}
