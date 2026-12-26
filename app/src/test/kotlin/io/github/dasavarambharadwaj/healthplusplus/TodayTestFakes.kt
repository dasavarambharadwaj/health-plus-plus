package io.github.dasavarambharadwaj.healthplusplus

import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.PermissionEntry
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.AppStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedAggregateBucket
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedHeartRateMinute
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedRecordRow
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedTypeState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionSnapshot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PinnedSlot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.ProvenanceSummary
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoutineTarget
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredInsightOutput
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemePreference
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class TestDispatcherProvider : DispatcherProvider {
    override val io: CoroutineDispatcher = Dispatchers.Unconfined
    override val default: CoroutineDispatcher = Dispatchers.Unconfined
    override val main: CoroutineDispatcher = Dispatchers.Unconfined
}

internal class FakeHealthCacheRepository(
    initialRecords: List<CachedRecordRow> = emptyList(),
    initialAggregates: List<CachedAggregateBucket> = emptyList(),
) : HealthCacheRepository {
    val records = MutableStateFlow(initialRecords)
    val aggregates = MutableStateFlow(initialAggregates)
    val typeStates = MutableStateFlow<List<CachedTypeState>>(emptyList())
    val provenanceOverride = MutableStateFlow<List<ProvenanceSummary>?>(null)
    val failingTypes = mutableSetOf<Int>()
    var rangeQueryCount = 0
    var overlapQueryCount = 0
    var latestQueryCount = 0
    var recentQueryCount = 0

    override fun observeRecordCount(typeCode: RecordTypeCode): Flow<Int> =
        records.map { list -> list.count { it.typeCode == typeCode.code } }

    override suspend fun getRecordCount(typeCode: RecordTypeCode): Int =
        records.value.count { it.typeCode == typeCode.code }

    override suspend fun getRecordsInRange(
        typeCode: RecordTypeCode,
        startEpochMs: Long,
        endEpochMs: Long,
    ): List<CachedRecordRow> {
        rangeQueryCount += 1
        if (typeCode.code in failingTypes) error("Simulated cache read failure")
        return records.value
            .filter { it.typeCode == typeCode.code && it.startTimeEpochMs in startEpochMs..endEpochMs }
            .sortedBy { it.startTimeEpochMs }
    }

    override suspend fun getOverlappingRecords(
        typeCode: RecordTypeCode,
        startEpochMs: Long,
        endEpochMs: Long,
    ): List<CachedRecordRow> {
        overlapQueryCount += 1
        if (typeCode.code in failingTypes) error("Simulated cache overlap failure")
        return records.value
            .filter {
                it.typeCode == typeCode.code &&
                    it.startTimeEpochMs <= endEpochMs &&
                    it.endTimeEpochMs >= startEpochMs
            }
            .sortedBy { it.startTimeEpochMs }
    }

    override suspend fun getRecordById(recordId: String): CachedRecordRow? =
        records.value.firstOrNull { it.recordId == recordId }

    override suspend fun getLatestRecordPerType(): List<CachedRecordRow> {
        latestQueryCount += 1
        return records.value
            .groupBy { it.typeCode }
            .values
            .mapNotNull { rows ->
                rows.maxWithOrNull(compareBy<CachedRecordRow> { it.startTimeEpochMs }.thenBy { it.recordId })
            }
            .sortedBy { it.typeCode }
    }

    override suspend fun getRecentRecords(
        typeCode: RecordTypeCode,
        limit: Int,
    ): List<CachedRecordRow> {
        recentQueryCount += 1
        if (typeCode.code in failingTypes) error("Simulated cache read failure")
        if (limit <= 0) return emptyList()
        return records.value
            .filter { it.typeCode == typeCode.code }
            .sortedWith(
                compareByDescending<CachedRecordRow> { it.startTimeEpochMs }
                    .thenByDescending { it.recordId },
            )
            .take(limit)
    }

    override suspend fun getTypeStates(): List<CachedTypeState> = typeStates.value

    override fun observeTypeStates(): Flow<List<CachedTypeState>> = typeStates

    override suspend fun getProvenanceSummaries(): List<ProvenanceSummary> {
        provenanceOverride.value?.let { return it }
        return records.value
            .groupBy { row ->
                listOf(
                    row.typeCode,
                    row.dataOriginPackage,
                    row.deviceManufacturer,
                    row.deviceModel,
                    row.deviceType,
                    row.recordingMethod,
                )
            }
            .values
            .map { group ->
                val sample = group.first()
                ProvenanceSummary(
                    typeCode = sample.typeCode,
                    dataOriginPackage = sample.dataOriginPackage,
                    deviceManufacturer = sample.deviceManufacturer,
                    deviceModel = sample.deviceModel,
                    deviceType = sample.deviceType,
                    recordingMethod = sample.recordingMethod,
                    recordCount = group.size,
                )
            }
            .sortedWith(compareBy<ProvenanceSummary> { it.typeCode }.thenByDescending { it.recordCount })
    }

    override suspend fun getAggregateBucket(
        metricType: String,
        localDate: String,
    ): CachedAggregateBucket? = aggregates.value.firstOrNull {
        it.metricType == metricType && it.localDate == localDate
    }

    var heartRateMinutes: List<CachedHeartRateMinute> = emptyList()

    override suspend fun getHeartRateMinutes(
        startMinute: Long,
        endMinute: Long,
    ): List<CachedHeartRateMinute> = heartRateMinutes.filter { it.epochMinute in startMinute..endMinute }
}

internal class FakePermissionStateRepository(
    initial: List<PermissionSnapshot> = emptyList(),
) : PermissionStateRepository {
    val snapshots = MutableStateFlow(initial)

    override fun observeSnapshots(): Flow<List<PermissionSnapshot>> = snapshots

    override suspend fun getSnapshots(): List<PermissionSnapshot> = snapshots.value

    override suspend fun saveEntries(entries: List<PermissionEntry>, updatedEpochMs: Long) {
        snapshots.value = entries.map {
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

internal class FakeAppStateRepository(
    initialSlots: List<PinnedSlot> = emptyList(),
    initialRoutines: List<RoutineTarget> = emptyList(),
    initialTheme: StoredThemePreference = StoredThemePreference(),
    onboardingCompleted: Boolean = true,
) : AppStateRepository {
    private val settings = MutableStateFlow(
        buildMap {
            if (onboardingCompleted) {
                put(AppStateRepository.KEY_ONBOARDING_COMPLETED, "true")
            }
        },
    )
    val slots = MutableStateFlow(initialSlots)
    val routines = MutableStateFlow(initialRoutines)
    val insights = MutableStateFlow<List<StoredInsightOutput>>(emptyList())
    val theme = MutableStateFlow(initialTheme)
    val persistedSlotHistory = mutableListOf<List<PinnedSlot>>()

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
        val snapshot = slots.toList()
        persistedSlotHistory += snapshot
        this.slots.value = snapshot
    }

    override fun observeRoutineTargets(): Flow<List<RoutineTarget>> = routines

    override suspend fun upsertRoutineTarget(target: RoutineTarget, updatedEpochMs: Long) {
        routines.value = routines.value.filterNot { it.targetId == target.targetId } + target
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

internal fun permissionSnapshot(
    permissionName: String,
    state: HealthPermissionState,
    updatedEpochMs: Long = 1_000L,
): PermissionSnapshot = PermissionSnapshot(
    permissionName = permissionName,
    permissionGroup = "TEST",
    state = state,
    isSpecialAccess = false,
    updatedEpochMs = updatedEpochMs,
)

internal fun cachedRecord(
    recordId: String,
    typeCode: RecordTypeCode,
    startTimeEpochMs: Long,
    endTimeEpochMs: Long,
    payloadJson: String,
    originPackage: String = "com.example.fit",
    manufacturer: String? = "Example",
    model: String? = "Band",
    deviceType: Int? = 6,
    recordingMethod: Int = 2,
): CachedRecordRow = CachedRecordRow(
    recordId = recordId,
    typeCode = typeCode.code,
    dataOriginPackage = originPackage,
    recordingMethod = recordingMethod,
    deviceManufacturer = manufacturer,
    deviceModel = model,
    deviceType = deviceType,
    startTimeEpochMs = startTimeEpochMs,
    endTimeEpochMs = endTimeEpochMs,
    startZoneOffsetSeconds = 0,
    endZoneOffsetSeconds = 0,
    lastModifiedEpochMs = endTimeEpochMs,
    payloadVersion = 1,
    payloadJson = payloadJson,
)

internal fun aggregateBucket(
    metricType: String,
    localDate: String,
    doubleValue: Double? = null,
    longValue: Long? = null,
    unit: String = "raw",
    dataOrigins: List<String> = listOf("com.example.fit"),
): CachedAggregateBucket = CachedAggregateBucket(
    bucketKey = "$metricType:$localDate",
    metricType = metricType,
    localDate = localDate,
    valueJson = buildString {
        append("{")
        append("\"metricType\":\"$metricType\",")
        if (doubleValue != null) append("\"doubleValue\":$doubleValue,")
        if (longValue != null) append("\"longValue\":$longValue,")
        append("\"unit\":\"$unit\",")
        append("\"dataOrigins\":[")
        append(dataOrigins.joinToString(",") { "\"$it\"" })
        append("]}")
    },
    computedEpochMs = 1_000L,
    expiresEpochMs = Long.MAX_VALUE,
)
