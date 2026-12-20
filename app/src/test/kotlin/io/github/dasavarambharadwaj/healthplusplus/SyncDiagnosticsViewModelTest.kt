package io.github.dasavarambharadwaj.healthplusplus

import io.github.dasavarambharadwaj.healthplusplus.diagnostics.SyncDiagnosticsViewModel
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.GuardOperation
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.GuardSnapshot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.PermissionEntry
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedAggregateBucket
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedHeartRateMinute
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedRecordRow
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedTypeState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.MutableSyncChangeNotifier
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionSnapshot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.ProvenanceSummary
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncReason
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncTrigger
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncLastOutcome
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncStateStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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
class SyncDiagnosticsViewModelTest {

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
    fun aggregatesRedactedDiagnosticsAndDispatchesManualRefresh() = runTest(testDispatcher) {
        var nowMs = 1_766_200_000_000L
        val recordTimestamp = 1_766_199_123_456L
        val cacheRepo = FakeHealthCacheRepository(
            typeStates = listOf(
                CachedTypeState(
                    typeCode = RecordTypeCode.STEPS.code,
                    permissionArea = "ACTIVITY_AND_WORKOUTS",
                    backfilledFromEpochMs = recordTimestamp,
                    lastSyncEpochMs = recordTimestamp,
                    recordCount = 12,
                    lastErrorCode = null,
                ),
                CachedTypeState(
                    typeCode = RecordTypeCode.SLEEP_SESSION.code,
                    permissionArea = "SLEEP_AND_MINDFULNESS",
                    backfilledFromEpochMs = null,
                    lastSyncEpochMs = null,
                    recordCount = 0,
                    lastErrorCode = "PERMISSION_DENIED",
                ),
            ),
            provenance = listOf(
                ProvenanceSummary(
                    typeCode = RecordTypeCode.STEPS.code,
                    dataOriginPackage = "com.example.fit",
                    deviceManufacturer = "Google",
                    deviceModel = "Watch",
                    deviceType = 1,
                    recordingMethod = 2,
                    recordCount = 12,
                ),
            ),
        )
        val permRepo = FakePermissionStateRepository(
            listOf(
                PermissionSnapshot(
                    permissionName = "android.permission.health.READ_STEPS",
                    permissionGroup = "ACTIVITY_AND_WORKOUTS",
                    state = HealthPermissionState.GRANTED,
                    isSpecialAccess = false,
                    updatedEpochMs = nowMs,
                ),
                PermissionSnapshot(
                    permissionName = "android.permission.health.READ_SLEEP",
                    permissionGroup = "SLEEP_AND_MINDFULNESS",
                    state = HealthPermissionState.DENIED,
                    isSpecialAccess = false,
                    updatedEpochMs = nowMs,
                ),
            ),
        )
        val syncStore = FakeSyncStateStore(
            SyncLastOutcome(
                reason = SyncReason.APP_OPEN.name,
                status = SyncLastOutcome.STATUS_COMPLETED,
                updatedTypesCount = 1,
                upsertedCount = 12,
                deletedCount = 0,
                skippedTypesCount = 41,
            ),
        )
        val guardFlow = MutableStateFlow(
            GuardSnapshot(
                totalCalls = 7L,
                callCounts = mapOf(
                    GuardOperation.GET_CHANGES_TOKEN to 1L,
                    GuardOperation.READ_RECORDS to 6L,
                ),
                rateLimitHits = 1L,
                backoffStep = 1,
                backoffUntilEpochMs = nowMs + 45_000L,
                lastErrorCode = "RATE_LIMITED",
            ),
        )
        val recordedReasons = mutableListOf<SyncReason>()
        val vm = SyncDiagnosticsViewModel(
            healthCacheRepository = cacheRepo,
            permissionStateRepository = permRepo,
            syncStateStore = syncStore,
            guardSnapshotFlow = guardFlow,
            isSyncingFlow = MutableStateFlow(false),
            syncChangeNotifier = MutableSyncChangeNotifier(),
            syncTrigger = object : SyncTrigger {
                override suspend fun requestSync(reason: SyncReason) {
                    recordedReasons.add(reason)
                }
            },
            dispatchers = object : DispatcherProvider {
                override val io: CoroutineDispatcher = testDispatcher
                override val default: CoroutineDispatcher = testDispatcher
                override val main: CoroutineDispatcher = testDispatcher
            },
            clockEpochMs = { nowMs },
        )

        advanceUntilIdle()
        val state = vm.uiState.value

        assertEquals(SyncLastOutcome.STATUS_COMPLETED, state.lastSyncStatus)
        assertEquals(7L, state.totalGuardCalls)
        assertEquals(1L, state.rateLimitHits)
        assertTrue(state.isBackedOff)
        assertEquals(45L, state.backoffRemainingSeconds)
        assertEquals("RATE_LIMITED", state.lastSyncErrorCode)
        assertEquals(1, state.grantedPermissionsCount)
        assertEquals(1, state.deniedPermissionsCount)
        assertEquals(42, state.typeRows.size)

        val stepsRow = state.typeRows.first { it.typeCode == RecordTypeCode.STEPS.code }
        assertEquals(HealthPermissionState.GRANTED, stepsRow.permissionState)
        assertEquals(12, stepsRow.recordCount)
        assertEquals("com.example.fit", stepsRow.provenanceLines.single().originPackage)
        assertEquals("Google Watch (WATCH)", stepsRow.provenanceLines.single().deviceLabel)
        assertEquals("AUTOMATICALLY_RECORDED", stepsRow.provenanceLines.single().recordingMethodLabel)

        val sleepRow = state.typeRows.first { it.typeCode == RecordTypeCode.SLEEP_SESSION.code }
        assertEquals("PERMISSION_DENIED", sleepRow.lastErrorCode)

        // Privacy guardrail: record timestamps never leak into diagnostics text.
        val rendered = state.toString()
        assertFalse(rendered.contains(recordTimestamp.toString()))
        assertFalse(rendered.contains(nowMs.toString()))

        // Advancing clock past backoff and calling refresh() clears BACKED OFF pill and stale guard error.
        nowMs += 46_000L
        vm.refresh()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isBackedOff)
        assertEquals(0L, vm.uiState.value.backoffRemainingSeconds)
        assertEquals(null, vm.uiState.value.lastSyncErrorCode)

        vm.syncNow()
        advanceUntilIdle()
        assertEquals(listOf(SyncReason.MANUAL_REFRESH), recordedReasons)
    }

    private class FakeHealthCacheRepository(
        typeStates: List<CachedTypeState>,
        private val provenance: List<ProvenanceSummary>,
    ) : HealthCacheRepository {
        private val stateFlow = MutableStateFlow(typeStates)
        override fun observeRecordCount(typeCode: RecordTypeCode): Flow<Int> = flowOf(0)
        override suspend fun getRecordCount(typeCode: RecordTypeCode): Int = 0
        override suspend fun getRecordsInRange(
            typeCode: RecordTypeCode,
            startEpochMs: Long,
            endEpochMs: Long,
        ): List<CachedRecordRow> = emptyList()
        override suspend fun getOverlappingRecords(
            typeCode: RecordTypeCode,
            startEpochMs: Long,
            endEpochMs: Long,
        ): List<CachedRecordRow> = emptyList()
        override suspend fun getRecordById(recordId: String): CachedRecordRow? = null
        override suspend fun getLatestRecordPerType(): List<CachedRecordRow> = emptyList()
        override suspend fun getRecentRecords(
            typeCode: RecordTypeCode,
            limit: Int,
        ): List<CachedRecordRow> = emptyList()
        override suspend fun getTypeStates(): List<CachedTypeState> = stateFlow.value
        override fun observeTypeStates(): Flow<List<CachedTypeState>> = stateFlow
        override suspend fun getProvenanceSummaries(): List<ProvenanceSummary> = provenance
        override suspend fun getAggregateBucket(metricType: String, localDate: String): CachedAggregateBucket? = null
        override suspend fun getHeartRateMinutes(startMinute: Long, endMinute: Long): List<CachedHeartRateMinute> = emptyList()
    }

    private class FakePermissionStateRepository(
        snapshots: List<PermissionSnapshot>,
    ) : PermissionStateRepository {
        private val flow = MutableStateFlow(snapshots)
        override fun observeSnapshots(): Flow<List<PermissionSnapshot>> = flow
        override suspend fun getSnapshots(): List<PermissionSnapshot> = flow.value
        override suspend fun saveEntries(entries: List<PermissionEntry>, updatedEpochMs: Long) = Unit
    }

    private class FakeSyncStateStore(initial: SyncLastOutcome?) : SyncStateStore {
        private val outcome = MutableStateFlow(initial)
        override suspend fun getTokenTypes(permissionArea: String): Set<RecordTypeCode>? = null
        override suspend fun setTokenTypes(
            permissionArea: String,
            types: Set<RecordTypeCode>,
            updatedEpochMs: Long,
        ) = Unit
        override suspend fun getLastSweepEpochMs(): Long? = null
        override suspend fun setLastSweepEpochMs(epochMs: Long) = Unit
        override suspend fun getLastOutcome(): SyncLastOutcome? = outcome.value
        override suspend fun setLastOutcome(outcome: SyncLastOutcome, updatedEpochMs: Long) {
            this.outcome.value = outcome
        }
        override fun observeLastOutcome(): Flow<SyncLastOutcome?> = outcome
    }
}
