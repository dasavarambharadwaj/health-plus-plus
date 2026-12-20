package io.github.dasavarambharadwaj.healthplusplus

import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract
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
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.AppStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionSnapshot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PinnedSlot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoutineTarget
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemePreference
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredInsightOutput
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncReason
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncTrigger
import io.github.dasavarambharadwaj.healthplusplus.onboarding.OnboardingViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun partialDenialAndUnavailableFeaturesPersistAndAllowAppEntry() = runTest(testDispatcher) {
        val gateway = FakePermissionGateway(
            availability = HealthConnectAvailability.AVAILABLE,
            features = mapOf(
                HealthFeatureFlag.ACTIVITY_INTENSITY to false,
                HealthFeatureFlag.READ_HEALTH_DATA_IN_BACKGROUND to false,
                HealthFeatureFlag.READ_HEALTH_DATA_HISTORY to true,
                HealthFeatureFlag.PLANNED_EXERCISE to true,
                HealthFeatureFlag.MINDFULNESS_SESSION to true,
                HealthFeatureFlag.SKIN_TEMPERATURE to true,
            ),
            grantedResult = HealthDataResult.Success(setOf("android.permission.health.READ_STEPS")),
        )
        val permissionRepo = FakePermissionStateRepository()
        val appStateRepo = FakeAppStateRepository()
        val syncTrigger = RecordingSyncTrigger()
        val vm = createViewModel(gateway, permissionRepo, appStateRepo, syncTrigger)

        vm.refreshState(isIgnoringBatteryOptimizations = false)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(HealthConnectAvailability.AVAILABLE, state.availability)
        assertEquals(1, state.grantedCount)
        assertEquals(2, state.unavailableCount)
        assertEquals(39, state.deniedCount)
        assertTrue(state.canEnterApp)
        assertFalse(
            "android.permission.health.READ_ACTIVITY_INTENSITY" in
                vm.requestablePermissionsForGroup(HealthPermissionGroup.ACTIVITY_AND_WORKOUTS),
        )
        assertTrue(
            vm.requestablePermissionsForGroup(HealthPermissionGroup.BACKGROUND_ACCESS).isEmpty(),
        )
        assertEquals(42, permissionRepo.savedEntries.size)

        val activityGroup = state.groups.first { it.group == HealthPermissionGroup.ACTIVITY_AND_WORKOUTS }
        assertEquals("PARTIAL", activityGroup.summaryLabel)
        assertEquals(HealthPermissionState.DENIED, activityGroup.summaryState)

        vm.enterApp()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.hasCompletedOnboarding)
        assertTrue(appStateRepo.hasCompletedOnboarding())
        assertEquals(listOf(SyncReason.ONBOARDING_COMPLETE), syncTrigger.reasons)
    }

    @Test
    fun onPermissionResultUsesRefreshedGrantsAuthoritativelySoRevocationsClear() = runTest(testDispatcher) {
        val gateway = FakePermissionGateway(
            availability = HealthConnectAvailability.AVAILABLE,
            features = HealthFeatureFlag.entries.associateWith { true },
            grantedResult = HealthDataResult.Success(setOf("android.permission.health.READ_HEART_RATE")),
        )
        val permissionRepo = FakePermissionStateRepository()
        val vm = createViewModel(gateway, permissionRepo, FakeAppStateRepository(), RecordingSyncTrigger())

        vm.onPermissionResult(
            grantedFromLauncher = setOf(
                "android.permission.health.READ_STEPS",
                "android.permission.health.READ_HEART_RATE",
            ),
        )
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(1, state.grantedCount)
        val statesByPermission = permissionRepo.savedEntries.associate { it.definition.permission to it.state }
        assertEquals(HealthPermissionState.DENIED, statesByPermission["android.permission.health.READ_STEPS"])
        assertEquals(HealthPermissionState.GRANTED, statesByPermission["android.permission.health.READ_HEART_RATE"])
    }

    @Test
    fun enterAppDuringInFlightRefreshIsNotOverwrittenByStaleOnboardingFlag() = runTest(testDispatcher) {
        val appStateRepo = FakeAppStateRepository()
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        val gateway = FakePermissionGateway(
            availability = HealthConnectAvailability.AVAILABLE,
            features = HealthFeatureFlag.entries.associateWith { true },
            grantedResult = HealthDataResult.Success(setOf("android.permission.health.READ_STEPS")),
            grantedGate = gate,
        )
        val vm = createViewModel(gateway, FakePermissionStateRepository(), appStateRepo, RecordingSyncTrigger())

        vm.refreshState()
        testScheduler.runCurrent()
        vm.enterApp()
        gate.complete(Unit)
        advanceUntilIdle()

        assertTrue(appStateRepo.hasCompletedOnboarding())
        assertTrue(vm.uiState.value.hasCompletedOnboarding)
    }

    @Test
    fun sdkUnavailableAndUpdateRequiredDegradeCleanly() = runTest(testDispatcher) {
        val gateway = FakePermissionGateway(
            availability = HealthConnectAvailability.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED,
            features = emptyMap(),
            grantedResult = HealthDataResult.Success(emptySet()),
        )
        val permissionRepo = FakePermissionStateRepository()
        val vm = createViewModel(gateway, permissionRepo, FakeAppStateRepository(), RecordingSyncTrigger())

        vm.refreshState()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(HealthConnectAvailability.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED, state.availability)
        assertEquals(HealthDataError.UpdateRequired, state.lastError)
        assertEquals(42, state.unavailableCount)
        assertTrue(state.canEnterApp)
        assertTrue(permissionRepo.savedEntries.all { it.state == HealthPermissionState.UNAVAILABLE })
    }

    @Test
    fun securityExceptionFailureSetsTypedErrorWithoutCrash() = runTest(testDispatcher) {
        val gateway = FakePermissionGateway(
            availability = HealthConnectAvailability.AVAILABLE,
            features = HealthFeatureFlag.entries.associateWith { true },
            grantedResult = HealthDataResult.Failure(HealthDataError.PermissionDenied("SecurityException")),
        )
        val vm = createViewModel(gateway, FakePermissionStateRepository(), FakeAppStateRepository(), RecordingSyncTrigger())

        vm.refreshState()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.lastError is HealthDataError.PermissionDenied)
        assertTrue(state.canEnterApp)
        assertEquals(42, state.deniedCount)
    }

    @Test
    fun onPermissionResultTriggersManualRefreshOnlyWhenCompletedAndNewGrantAdded() = runTest(testDispatcher) {
        val granted = mutableSetOf("android.permission.health.READ_STEPS")
        val gateway = object : HealthPermissionGateway {
            override fun checkAvailability(): HealthConnectAvailability = HealthConnectAvailability.AVAILABLE
            override suspend fun probeFeatures(): Map<HealthFeatureFlag, Boolean> =
                HealthFeatureFlag.entries.associateWith { true }
            override suspend fun getGrantedPermissions(): HealthDataResult<Set<String>> =
                HealthDataResult.Success(granted.toSet())
            override suspend fun loadPermissionEntries(): HealthDataResult<List<PermissionEntry>> =
                HealthDataResult.Success(
                    HealthPermissionCatalog.resolveAllStates(granted.toSet(), probeFeatures()),
                )
            override fun createPermissionRequestContract(): ActivityResultContract<Set<String>, Set<String>> =
                error("Not used")
            override fun createHealthConnectSettingsIntent(): Intent = error("Not used")
        }
        val permissionRepo = FakePermissionStateRepository()
        val appStateRepo = FakeAppStateRepository()
        val syncTrigger = RecordingSyncTrigger()
        val vm = createViewModel(gateway, permissionRepo, appStateRepo, syncTrigger)

        // Before enterApp(), newly granted permissions must not trigger MANUAL_REFRESH.
        vm.onPermissionResult(granted.toSet())
        advanceUntilIdle()
        assertTrue(syncTrigger.reasons.isEmpty())

        // Entering the app fires ONBOARDING_COMPLETE once.
        vm.enterApp()
        advanceUntilIdle()
        assertEquals(listOf(SyncReason.ONBOARDING_COMPLETE), syncTrigger.reasons)

        // Re-reporting the same already-granted permission must not trigger redundant sync.
        vm.onPermissionResult(granted.toSet())
        advanceUntilIdle()
        assertEquals(listOf(SyncReason.ONBOARDING_COMPLETE), syncTrigger.reasons)

        // Revoking a permission must not trigger MANUAL_REFRESH.
        granted.clear()
        vm.onPermissionResult(emptySet())
        advanceUntilIdle()
        assertEquals(listOf(SyncReason.ONBOARDING_COMPLETE), syncTrigger.reasons)

        // Granting a new permission after onboarding completes triggers MANUAL_REFRESH.
        granted.add("android.permission.health.READ_HEART_RATE")
        vm.onPermissionResult(granted.toSet())
        advanceUntilIdle()
        assertEquals(
            listOf(SyncReason.ONBOARDING_COMPLETE, SyncReason.MANUAL_REFRESH),
            syncTrigger.reasons,
        )
    }

    private fun createViewModel(
        gateway: HealthPermissionGateway,
        permissionRepo: PermissionStateRepository,
        appStateRepo: AppStateRepository,
        syncTrigger: SyncTrigger,
    ) = OnboardingViewModel(
        permissionGateway = gateway,
        permissionStateRepository = permissionRepo,
        appStateRepository = appStateRepo,
        syncTrigger = syncTrigger,
        dispatchers = object : DispatcherProvider {
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val main: CoroutineDispatcher = testDispatcher
        },
        clockEpochMs = { 123456L },
    )

    private class FakePermissionGateway(
        private val availability: HealthConnectAvailability,
        private val features: Map<HealthFeatureFlag, Boolean>,
        private val grantedResult: HealthDataResult<Set<String>>,
        private val grantedGate: kotlinx.coroutines.CompletableDeferred<Unit>? = null,
    ) : HealthPermissionGateway {
        override fun checkAvailability(): HealthConnectAvailability = availability
        override suspend fun probeFeatures(): Map<HealthFeatureFlag, Boolean> = features
        override suspend fun getGrantedPermissions(): HealthDataResult<Set<String>> {
            grantedGate?.await()
            return grantedResult
        }
        override suspend fun loadPermissionEntries(): HealthDataResult<List<PermissionEntry>> =
            when (grantedResult) {
                is HealthDataResult.Failure -> grantedResult
                is HealthDataResult.Success -> HealthDataResult.Success(
                    HealthPermissionCatalog.resolveAllStates(grantedResult.value, features),
                )
            }
        override fun createPermissionRequestContract(): ActivityResultContract<Set<String>, Set<String>> =
            error("Not used in JVM ViewModel test")
        override fun createHealthConnectSettingsIntent(): Intent =
            error("Not used in JVM ViewModel test")
    }

    private class FakePermissionStateRepository : PermissionStateRepository {
        val savedEntries = mutableListOf<PermissionEntry>()
        private val flow = MutableStateFlow<List<PermissionSnapshot>>(emptyList())

        override fun observeSnapshots(): Flow<List<PermissionSnapshot>> = flow
        override suspend fun getSnapshots(): List<PermissionSnapshot> = flow.value
        override suspend fun saveEntries(entries: List<PermissionEntry>, updatedEpochMs: Long) {
            savedEntries.clear()
            savedEntries.addAll(entries)
            flow.value = entries.map {
                PermissionSnapshot(
                    permissionName = it.definition.permission,
                    permissionGroup = it.definition.group.name,
                    state = it.state,
                    isSpecialAccess = it.definition.isSpecialAccess,
                    updatedEpochMs = updatedEpochMs,
                )
            }
        }
    }

    private class FakeAppStateRepository : AppStateRepository {
        private val settings = MutableStateFlow<Map<String, String>>(emptyMap())
        private val slots = MutableStateFlow<List<PinnedSlot>>(emptyList())
        private val targets = MutableStateFlow<List<RoutineTarget>>(emptyList())
        private val insights = MutableStateFlow<List<StoredInsightOutput>>(emptyList())
        private val theme = MutableStateFlow(StoredThemePreference())

        override fun observeSetting(key: String): Flow<String?> = settings.map { it[key] }
        override suspend fun getSetting(key: String): String? = settings.value[key]
        override suspend fun setSetting(key: String, value: String, updatedEpochMs: Long) {
            settings.value = settings.value + (key to value)
        }
        override fun observeHasCompletedOnboarding(): Flow<Boolean> =
            observeSetting(AppStateRepository.KEY_ONBOARDING_COMPLETED).map { it == "true" }
        override suspend fun hasCompletedOnboarding(): Boolean =
            getSetting(AppStateRepository.KEY_ONBOARDING_COMPLETED) == "true"
        override suspend fun setOnboardingCompleted(completed: Boolean, updatedEpochMs: Long) =
            setSetting(AppStateRepository.KEY_ONBOARDING_COMPLETED, completed.toString(), updatedEpochMs)
        override fun observePinnedSlots(): Flow<List<PinnedSlot>> = slots
        override suspend fun replacePinnedSlots(slots: List<PinnedSlot>, updatedEpochMs: Long) {
            this.slots.value = slots
        }
        override fun observeRoutineTargets(): Flow<List<RoutineTarget>> = targets
        override suspend fun upsertRoutineTarget(target: RoutineTarget, updatedEpochMs: Long) {
            targets.value = targets.value + target
        }
        override fun observeInsightOutputs(ruleId: String): Flow<List<StoredInsightOutput>> =
            insights.map { list -> list.filter { it.ruleId == ruleId } }
        override suspend fun saveInsightOutput(output: StoredInsightOutput) {
            insights.value = insights.value + output
        }
        override fun observeThemePreference(): Flow<StoredThemePreference> = theme
        override suspend fun setThemePreference(
            preference: StoredThemePreference,
            updatedEpochMs: Long,
        ) {
            theme.value = preference
        }
    }

    private class RecordingSyncTrigger : SyncTrigger {
        val reasons = mutableListOf<SyncReason>()
        override suspend fun requestSync(reason: SyncReason) {
            reasons += reason
        }
    }
}
