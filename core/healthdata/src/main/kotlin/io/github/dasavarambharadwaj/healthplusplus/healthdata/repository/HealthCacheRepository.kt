package io.github.dasavarambharadwaj.healthplusplus.healthdata.repository

import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.AggregateBucketDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateMinuteDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordEntryDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.TypeStateDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class CachedRecordRow(
    val recordId: String,
    val typeCode: Int,
    val dataOriginPackage: String,
    val recordingMethod: Int,
    val deviceManufacturer: String?,
    val deviceModel: String?,
    val deviceType: Int?,
    val startTimeEpochMs: Long,
    val endTimeEpochMs: Long,
    val startZoneOffsetSeconds: Int?,
    val endZoneOffsetSeconds: Int?,
    val lastModifiedEpochMs: Long,
    val payloadVersion: Int,
    val payloadJson: String,
)

data class CachedTypeState(
    val typeCode: Int,
    val permissionArea: String,
    val backfilledFromEpochMs: Long?,
    val lastSyncEpochMs: Long?,
    val recordCount: Int,
    val lastErrorCode: String?,
)

data class CachedAggregateBucket(
    val bucketKey: String,
    val metricType: String,
    val localDate: String,
    val valueJson: String,
    val computedEpochMs: Long,
    val expiresEpochMs: Long,
)

data class CachedHeartRateMinute(
    val epochMinute: Long,
    val dataOriginPackage: String,
    val minBpm: Int,
    val maxBpm: Int,
    val avgBpm: Double,
    val sampleCount: Int,
)

/**
 * Privacy-safe provenance rollup (counts and source/device metadata only — zero health values,
 * record timestamps, names, or IDs).
 */
data class ProvenanceSummary(
    val typeCode: Int,
    val dataOriginPackage: String,
    val deviceManufacturer: String?,
    val deviceModel: String?,
    val deviceType: Int?,
    val recordingMethod: Int,
    val recordCount: Int,
)

/**
 * Strict read-only repository over `health_cache.db` for UI, widgets, and downstream epics
 * (`INV-2`, `E01-REQ-16`). Cache writes belong exclusively to the sync engine.
 */
interface HealthCacheRepository {
    fun observeRecordCount(typeCode: RecordTypeCode): Flow<Int>

    suspend fun getRecordCount(typeCode: RecordTypeCode): Int

    suspend fun getRecordsInRange(
        typeCode: RecordTypeCode,
        startEpochMs: Long,
        endEpochMs: Long,
    ): List<CachedRecordRow>

    suspend fun getOverlappingRecords(
        typeCode: RecordTypeCode,
        startEpochMs: Long,
        endEpochMs: Long,
    ): List<CachedRecordRow>

    suspend fun getRecordById(recordId: String): CachedRecordRow?

    suspend fun getLatestRecordPerType(): List<CachedRecordRow>

    suspend fun getRecentRecords(typeCode: RecordTypeCode, limit: Int): List<CachedRecordRow>

    suspend fun getTypeStates(): List<CachedTypeState>

    fun observeTypeStates(): Flow<List<CachedTypeState>>

    suspend fun getProvenanceSummaries(): List<ProvenanceSummary>

    suspend fun getAggregateBucket(metricType: String, localDate: String): CachedAggregateBucket?

    suspend fun getAggregateBucketsInRange(
        metricType: String,
        startDate: String,
        endDate: String,
    ): List<CachedAggregateBucket> {
        val start = runCatching { LocalDate.parse(startDate) }.getOrNull() ?: return emptyList()
        val end = runCatching { LocalDate.parse(endDate) }.getOrNull() ?: return emptyList()
        if (end.isBefore(start)) return emptyList()
        val out = mutableListOf<CachedAggregateBucket>()
        var current = start
        while (!current.isAfter(end)) {
            getAggregateBucket(metricType, current.toString())?.let(out::add)
            current = current.plusDays(1)
        }
        return out
    }

    suspend fun getHeartRateMinutes(startMinute: Long, endMinute: Long): List<CachedHeartRateMinute>
}

class RoomHealthCacheRepository(
    private val recordEntryDao: RecordEntryDao,
    private val typeStateDao: TypeStateDao,
    private val aggregateBucketDao: AggregateBucketDao,
    private val heartRateMinuteDao: HeartRateMinuteDao,
    private val dispatchers: DispatcherProvider,
) : HealthCacheRepository {

    override fun observeRecordCount(typeCode: RecordTypeCode): Flow<Int> =
        recordEntryDao.observeCountByType(typeCode.code)

    override suspend fun getRecordCount(typeCode: RecordTypeCode): Int =
        withContext(dispatchers.io) {
            recordEntryDao.countByType(typeCode.code)
        }

    override suspend fun getRecordsInRange(
        typeCode: RecordTypeCode,
        startEpochMs: Long,
        endEpochMs: Long,
    ): List<CachedRecordRow> = withContext(dispatchers.io) {
        recordEntryDao.findByTypeInRange(
            typeCode = typeCode.code,
            startEpochMs = startEpochMs,
            endEpochMs = endEpochMs,
        ).map { entity -> entity.toCachedRecordRow() }
    }

    override suspend fun getOverlappingRecords(
        typeCode: RecordTypeCode,
        startEpochMs: Long,
        endEpochMs: Long,
    ): List<CachedRecordRow> = withContext(dispatchers.io) {
        recordEntryDao.findOverlappingByType(
            typeCode = typeCode.code,
            startEpochMs = startEpochMs,
            endEpochMs = endEpochMs,
        ).map { entity -> entity.toCachedRecordRow() }
    }

    override suspend fun getRecordById(recordId: String): CachedRecordRow? =
        withContext(dispatchers.io) {
            recordEntryDao.findByIds(listOf(recordId)).firstOrNull()?.toCachedRecordRow()
        }

    override suspend fun getLatestRecordPerType(): List<CachedRecordRow> =
        withContext(dispatchers.io) {
            recordEntryDao.findLatestPerType().map { entity -> entity.toCachedRecordRow() }
        }

    override suspend fun getRecentRecords(
        typeCode: RecordTypeCode,
        limit: Int,
    ): List<CachedRecordRow> = withContext(dispatchers.io) {
        if (limit <= 0) return@withContext emptyList()
        recordEntryDao.findRecentByType(
            typeCode = typeCode.code,
            limit = limit,
        ).map { entity -> entity.toCachedRecordRow() }
    }

    override suspend fun getTypeStates(): List<CachedTypeState> = withContext(dispatchers.io) {
        typeStateDao.getAll().map { entity ->
            CachedTypeState(
                typeCode = entity.typeCode,
                permissionArea = entity.permissionArea,
                backfilledFromEpochMs = entity.backfilledFromEpochMs,
                lastSyncEpochMs = entity.lastSyncEpochMs,
                recordCount = entity.recordCount,
                lastErrorCode = entity.lastErrorCode,
            )
        }
    }

    override fun observeTypeStates(): Flow<List<CachedTypeState>> =
        typeStateDao.observeAll().map { rows ->
            rows.map { entity ->
                CachedTypeState(
                    typeCode = entity.typeCode,
                    permissionArea = entity.permissionArea,
                    backfilledFromEpochMs = entity.backfilledFromEpochMs,
                    lastSyncEpochMs = entity.lastSyncEpochMs,
                    recordCount = entity.recordCount,
                    lastErrorCode = entity.lastErrorCode,
                )
            }
        }

    override suspend fun getProvenanceSummaries(): List<ProvenanceSummary> =
        withContext(dispatchers.io) {
            recordEntryDao.getProvenanceCounts().map { tuple ->
                ProvenanceSummary(
                    typeCode = tuple.typeCode,
                    dataOriginPackage = tuple.dataOriginPackage,
                    deviceManufacturer = tuple.deviceManufacturer,
                    deviceModel = tuple.deviceModel,
                    deviceType = tuple.deviceType,
                    recordingMethod = tuple.recordingMethod,
                    recordCount = tuple.recordCount,
                )
            }
        }

    override suspend fun getAggregateBucket(
        metricType: String,
        localDate: String,
    ): CachedAggregateBucket? = withContext(dispatchers.io) {
        aggregateBucketDao.find(metricType, localDate)?.let { entity ->
            CachedAggregateBucket(
                bucketKey = entity.bucketKey,
                metricType = entity.metricType,
                localDate = entity.localDate,
                valueJson = entity.valueJson,
                computedEpochMs = entity.computedEpochMs,
                expiresEpochMs = entity.expiresEpochMs,
            )
        }
    }

    override suspend fun getAggregateBucketsInRange(
        metricType: String,
        startDate: String,
        endDate: String,
    ): List<CachedAggregateBucket> = withContext(dispatchers.io) {
        if (endDate < startDate) return@withContext emptyList()
        aggregateBucketDao.findInDateRange(metricType, startDate, endDate).map { entity ->
            CachedAggregateBucket(
                bucketKey = entity.bucketKey,
                metricType = entity.metricType,
                localDate = entity.localDate,
                valueJson = entity.valueJson,
                computedEpochMs = entity.computedEpochMs,
                expiresEpochMs = entity.expiresEpochMs,
            )
        }
    }

    override suspend fun getHeartRateMinutes(
        startMinute: Long,
        endMinute: Long,
    ): List<CachedHeartRateMinute> = withContext(dispatchers.io) {
        heartRateMinuteDao.findInRange(startMinute, endMinute).map { entity ->
            CachedHeartRateMinute(
                epochMinute = entity.epochMinute,
                dataOriginPackage = entity.dataOriginPackage,
                minBpm = entity.minBpm,
                maxBpm = entity.maxBpm,
                avgBpm = entity.avgBpm,
                sampleCount = entity.sampleCount,
            )
        }
    }
}

private fun io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordEntryEntity.toCachedRecordRow(): CachedRecordRow =
    CachedRecordRow(
        recordId = recordId,
        typeCode = typeCode,
        dataOriginPackage = dataOriginPackage,
        recordingMethod = recordingMethod,
        deviceManufacturer = deviceManufacturer,
        deviceModel = deviceModel,
        deviceType = deviceType,
        startTimeEpochMs = startTimeEpochMs,
        endTimeEpochMs = endTimeEpochMs,
        startZoneOffsetSeconds = startZoneOffsetSeconds,
        endZoneOffsetSeconds = endZoneOffsetSeconds,
        lastModifiedEpochMs = lastModifiedEpochMs,
        payloadVersion = payloadVersion,
        payloadJson = payloadJson,
    )
