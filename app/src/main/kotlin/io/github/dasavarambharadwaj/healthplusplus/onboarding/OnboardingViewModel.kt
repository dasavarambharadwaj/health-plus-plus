package io.github.dasavarambharadwaj.healthplusplus.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthConnectAvailability
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthFeatureFlag
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionCatalog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionGateway
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionGroup
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.PermissionEntry
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataError
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataResult
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthLog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.AppStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncReason
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncTrigger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class PermissionGroupUiState(
    val group: HealthPermissionGroup,
    val entries: List<PermissionEntry>,
    val requestablePermissions: Set<String>,
    val grantedCount: Int,
    val deniedCount: Int,
    val unavailableCount: Int,
) {
    val summaryState: HealthPermissionState
        get() = when {
            entries.isNotEmpty() && unavailableCount == entries.size ->
                HealthPermissionState.UNAVAILABLE
            entries.isNotEmpty() && grantedCount == (entries.size - unavailableCount) && grantedCount > 0 ->
                HealthPermissionState.GRANTED
            else -> HealthPermissionState.DENIED
        }

    val summaryLabel: String
        get() = if (grantedCount > 0 && deniedCount > 0) "PARTIAL" else summaryState.name
}

data class OnboardingUiState(
    val isLoading: Boolean = true,
    val availability: HealthConnectAvailability = HealthConnectAvailability.SDK_UNAVAILABLE,
    val featureAvailability: Map<HealthFeatureFlag, Boolean> = emptyMap(),
    val groups: List<PermissionGroupUiState> = emptyList(),
    val grantedCount: Int = 0,
    val deniedCount: Int = 0,
    val unavailableCount: Int = 0,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val batteryStatusNote: String? = null,
    val lastError: HealthDataError? = null,
    val diagnosticSummary: String? = null,
    val hasCompletedOnboarding: Boolean = false,
) {
    val canEnterApp: Boolean = true
}

class OnboardingViewModel(
    private val permissionGateway: HealthPermissionGateway,
    private val permissionStateRepository: PermissionStateRepository,
    private val appStateRepository: AppStateRepository,
    private val syncTrigger: SyncTrigger,
    private val dispatchers: DispatcherProvider,
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val stateMutex = Mutex()
    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun refreshState(isIgnoringBatteryOptimizations: Boolean? = null) {
        viewModelScope.launch(dispatchers.io) {
            stateMutex.withLock {
                _uiState.update { current ->
                    current.copy(
                        isLoading = true,
                        isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations
                            ?: current.isIgnoringBatteryOptimizations,
                    )
                }

                val completed = appStateRepository.hasCompletedOnboarding()
                val availability = permissionGateway.checkAvailability()
                if (availability != HealthConnectAvailability.AVAILABLE) {
                    val unavailableFeatures = HealthFeatureFlag.entries.associateWith { false }
                    val entries = HealthPermissionCatalog.definitions.map { definition ->
                        PermissionEntry(definition, HealthPermissionState.UNAVAILABLE)
                    }
                    permissionStateRepository.saveEntries(entries, clockEpochMs())
                    val error = if (availability == HealthConnectAvailability.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED) {
                        HealthDataError.UpdateRequired
                    } else {
                        HealthDataError.SdkUnavailable
                    }
                    _uiState.update { current ->
                        buildState(
                            current = current,
                            availability = availability,
                            features = unavailableFeatures,
                            entries = entries,
                            error = error,
                            completed = completed,
                        )
                    }
                    return@withLock
                }

                val features = permissionGateway.probeFeatures()
                when (val grantedResult = permissionGateway.getGrantedPermissions()) {
                    is HealthDataResult.Success -> {
                        val entries = HealthPermissionCatalog.resolveAllStates(
                            grantedPermissions = grantedResult.value,
                            featureAvailability = features,
                        )
                        permissionStateRepository.saveEntries(entries, clockEpochMs())
                        _uiState.update { current ->
                            buildState(
                                current = current,
                                availability = availability,
                                features = features,
                                entries = entries,
                                error = null,
                                completed = completed,
                            )
                        }
                    }
                    is HealthDataResult.Failure -> {
                        val fallbackEntries = HealthPermissionCatalog.resolveAllStates(
                            grantedPermissions = emptySet(),
                            featureAvailability = features,
                        )
                        permissionStateRepository.saveEntries(fallbackEntries, clockEpochMs())
                        _uiState.update { current ->
                            buildState(
                                current = current,
                                availability = availability,
                                features = features,
                                entries = fallbackEntries,
                                error = grantedResult.error,
                                completed = completed,
                            )
                        }
                    }
                }
            }
        }
    }

    fun onPermissionResult(grantedFromLauncher: Set<String>) {
        viewModelScope.launch(dispatchers.io) {
            stateMutex.withLock {
                val completed = appStateRepository.hasCompletedOnboarding()
                val previousGranted = permissionStateRepository.getSnapshots()
                    .filter { it.state == HealthPermissionState.GRANTED }
                    .mapTo(mutableSetOf()) { it.permissionName }
                val availability = permissionGateway.checkAvailability()
                val features = if (availability == HealthConnectAvailability.AVAILABLE) {
                    permissionGateway.probeFeatures()
                } else {
                    HealthFeatureFlag.entries.associateWith { false }
                }
                val refreshed = permissionGateway.getGrantedPermissions()
                val effectiveGranted = when (refreshed) {
                    is HealthDataResult.Success -> refreshed.value
                    is HealthDataResult.Failure -> grantedFromLauncher
                }
                val refreshError = (refreshed as? HealthDataResult.Failure)?.error
                val entries = HealthPermissionCatalog.resolveAllStates(
                    grantedPermissions = effectiveGranted,
                    featureAvailability = features,
                )
                val resolvedGranted = entries
                    .filter { it.state == HealthPermissionState.GRANTED }
                    .mapTo(mutableSetOf()) { it.definition.permission }
                val newlyGranted = resolvedGranted - previousGranted
                permissionStateRepository.saveEntries(entries, clockEpochMs())
                _uiState.update { current ->
                    buildState(
                        current = current,
                        availability = availability,
                        features = features,
                        entries = entries,
                        error = refreshError,
                        completed = completed,
                    )
                }
                if (completed && newlyGranted.isNotEmpty()) {
                    syncTrigger.requestSync(SyncReason.MANUAL_REFRESH)
                }
            }
        }
    }

    fun requestablePermissionsForGroup(group: HealthPermissionGroup): Set<String> =
        HealthPermissionCatalog.requestablePermissionsFor(
            group = group,
            featureAvailability = _uiState.value.featureAvailability,
        )

    fun allRequestableRecordPermissions(): Set<String> =
        HealthPermissionCatalog.allRequestableRecordPermissions(
            featureAvailability = _uiState.value.featureAvailability,
        )

    fun onBatterySettingsResult(
        result: BatteryLaunchResult,
        isIgnoringBatteryOptimizations: Boolean,
    ) {
        val note = when (result) {
            BatteryLaunchResult.LAUNCHED_DIRECT_REQUEST ->
                "Opened battery optimization prompt."
            BatteryLaunchResult.LAUNCHED_BATTERY_SETTINGS ->
                "Direct prompt unavailable on this device; opened battery settings."
            BatteryLaunchResult.LAUNCHED_APP_DETAILS ->
                "Opened app settings; select Battery > Unrestricted."
            BatteryLaunchResult.UNAVAILABLE ->
                "Battery settings intent unavailable on this device."
        }
        _uiState.update { current ->
            current.copy(
                isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations,
                batteryStatusNote = note,
            )
        }
    }

    fun enterApp() {
        viewModelScope.launch(dispatchers.io) {
            stateMutex.withLock {
                appStateRepository.setOnboardingCompleted(
                    completed = true,
                    updatedEpochMs = clockEpochMs(),
                )
                syncTrigger.requestSync(SyncReason.ONBOARDING_COMPLETE)
                _uiState.update { current -> current.copy(hasCompletedOnboarding = true) }
            }
        }
    }

    fun reopenOnboarding() {
        viewModelScope.launch(dispatchers.io) {
            stateMutex.withLock {
                appStateRepository.setOnboardingCompleted(
                    completed = false,
                    updatedEpochMs = clockEpochMs(),
                )
                _uiState.update { current -> current.copy(hasCompletedOnboarding = false) }
            }
        }
    }

    private fun buildState(
        current: OnboardingUiState,
        availability: HealthConnectAvailability,
        features: Map<HealthFeatureFlag, Boolean>,
        entries: List<PermissionEntry>,
        error: HealthDataError?,
        completed: Boolean,
    ): OnboardingUiState {
        val byGroup = entries.groupBy { it.definition.group }
        val groups = HealthPermissionGroup.entries.map { group ->
            val groupEntries = byGroup[group].orEmpty()
            val granted = groupEntries.count { it.state == HealthPermissionState.GRANTED }
            val denied = groupEntries.count { it.state == HealthPermissionState.DENIED }
            val unavailable = groupEntries.count { it.state == HealthPermissionState.UNAVAILABLE }
            val requestable = if (availability == HealthConnectAvailability.AVAILABLE) {
                HealthPermissionCatalog.requestablePermissionsFor(group, features)
            } else {
                emptySet()
            }
            PermissionGroupUiState(
                group = group,
                entries = groupEntries,
                requestablePermissions = requestable,
                grantedCount = granted,
                deniedCount = denied,
                unavailableCount = unavailable,
            )
        }
        val grantedTotal = entries.count { it.state == HealthPermissionState.GRANTED }
        val deniedTotal = entries.count { it.state == HealthPermissionState.DENIED }
        val unavailableTotal = entries.count { it.state == HealthPermissionState.UNAVAILABLE }
        return current.copy(
            isLoading = false,
            availability = availability,
            featureAvailability = features,
            groups = groups,
            grantedCount = grantedTotal,
            deniedCount = deniedTotal,
            unavailableCount = unavailableTotal,
            lastError = error,
            diagnosticSummary = HealthLog.permissionSummary(
                grantedCount = grantedTotal,
                deniedCount = deniedTotal,
                unavailableCount = unavailableTotal,
            ),
            hasCompletedOnboarding = completed,
        )
    }
}
