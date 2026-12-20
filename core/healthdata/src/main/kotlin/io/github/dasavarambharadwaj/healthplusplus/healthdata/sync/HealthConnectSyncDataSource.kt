package io.github.dasavarambharadwaj.healthplusplus.healthdata.sync

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.changes.DeletionChange
import androidx.health.connect.client.changes.UpsertionChange
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ActivityIntensityRecord
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.FloorsClimbedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.MindfulnessSessionRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WheelchairPushesRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ChangesTokenRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordEntryEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.GuardOperation
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthConnectAvailability
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthConnectGuard
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthFeatureFlag
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionGateway
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataError
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataResult
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

/**
 * Factory creating the internal read-only [SyncDataSource] backed by `HealthConnectClient` and
 * the single process-wide [HealthConnectGuard] (`INV-2`, `AD-2`, `AD-7`).
 */
fun createHealthConnectSyncDataSource(
    context: Context,
    permissionGateway: HealthPermissionGateway,
    guard: HealthConnectGuard,
    dispatchers: DispatcherProvider,
): SyncDataSource = HealthConnectSyncDataSource(
    context = context.applicationContext,
    permissionGateway = permissionGateway,
    guard = guard,
    dispatchers = dispatchers,
)

/**
 * Read-only `HealthConnectClient` wrapper strictly internal to `:core:healthdata`.
 * Every SDK call routes through the shared [HealthConnectGuard].
 */
internal class HealthConnectSyncDataSource(
    private val context: Context,
    private val permissionGateway: HealthPermissionGateway,
    private val guard: HealthConnectGuard,
    private val dispatchers: DispatcherProvider,
) : SyncDataSource {

    override fun checkAvailability(): HealthConnectAvailability =
        permissionGateway.checkAvailability()

    override suspend fun probeFeatures(): Map<HealthFeatureFlag, Boolean> =
        permissionGateway.probeFeatures()

    override suspend fun getGrantedPermissions(): HealthDataResult<Set<String>> =
        permissionGateway.getGrantedPermissions()

    override suspend fun getChangesToken(types: Set<RecordTypeCode>): HealthDataResult<String> =
        withContext(dispatchers.io) {
            guard.execute(GuardOperation.GET_CHANGES_TOKEN) {
                val client = HealthConnectClient.getOrCreate(context)
                val recordClasses = types.mapTo(linkedSetOf(), HealthRecordMapper::recordClassFor)
                client.getChangesToken(ChangesTokenRequest(recordTypes = recordClasses))
            }
        }

    override suspend fun getChanges(
        token: String,
        pageSize: Int,
    ): HealthDataResult<ChangesPageData> = withContext(dispatchers.io) {
        guard.execute(GuardOperation.GET_CHANGES) {
            val client = HealthConnectClient.getOrCreate(context)
            val response = client.getChanges(changesToken = token, pageSize = pageSize)
            val upserted = mutableListOf<RecordEntryEntity>()
            val deletedIds = mutableListOf<String>()
            for (change in response.changes) {
                when (change) {
                    is UpsertionChange -> {
                        HealthRecordMapper.toEntity(change.record)?.let(upserted::add)
                    }
                    is DeletionChange -> {
                        deletedIds.add(change.recordId)
                    }
                }
            }
            ChangesPageData(
                upserted = upserted,
                deletedIds = deletedIds,
                nextChangesToken = response.nextChangesToken,
                hasMore = response.hasMore,
                changesTokenExpired = response.changesTokenExpired,
            )
        }
    }

    override suspend fun readRecordsPage(
        type: RecordTypeCode,
        startEpochMs: Long,
        endEpochMs: Long,
        pageSize: Int,
        pageToken: String?,
    ): HealthDataResult<RecordsPageData> = withContext(dispatchers.io) {
        guard.execute(GuardOperation.READ_RECORDS) {
            val client = HealthConnectClient.getOrCreate(context)
            val request = ReadRecordsRequest(
                recordType = HealthRecordMapper.recordClassFor(type),
                timeRangeFilter = TimeRangeFilter.between(
                    startTime = Instant.ofEpochMilli(startEpochMs),
                    endTime = Instant.ofEpochMilli(endEpochMs),
                ),
                ascendingOrder = true,
                pageSize = pageSize,
                pageToken = pageToken,
            )
            val response = client.readRecords(request)
            RecordsPageData(
                records = response.records.mapNotNull(HealthRecordMapper::toEntity),
                nextPageToken = response.pageToken,
            )
        }
    }

    override suspend fun readSingleRecord(
        type: RecordTypeCode,
        recordId: String,
    ): HealthDataResult<RecordEntryEntity?> = withContext(dispatchers.io) {
        guard.execute(GuardOperation.READ_RECORD) {
            val client = HealthConnectClient.getOrCreate(context)
            val response = client.readRecord(
                recordType = HealthRecordMapper.recordClassFor(type),
                recordId = recordId,
            )
            HealthRecordMapper.toEntity(response.record)
        }
    }

    override suspend fun aggregateDay(
        localDateIso: String,
        startEpochMs: Long,
        endEpochMs: Long,
        zoneId: ZoneId,
        metrics: Set<AggregateMetricKey>,
    ): HealthDataResult<List<AggregateMetricValue>> = withContext(dispatchers.io) {
        if (metrics.isEmpty()) {
            return@withContext HealthDataResult.Success(emptyList())
        }
        val timeRange = TimeRangeFilter.between(
            startTime = Instant.ofEpochMilli(startEpochMs),
            endTime = Instant.ofEpochMilli(endEpochMs),
        )
        // Happy path: single batched aggregate() call per day; dataOrigins reflects the day's
        // contributing aggregate sources.
        val batchResult = guard.execute(GuardOperation.AGGREGATE) {
            val client = HealthConnectClient.getOrCreate(context)
            val sdkMetrics = metrics.mapTo(linkedSetOf(), ::toSdkMetric)
            val result = client.aggregate(
                AggregateRequest(
                    metrics = sdkMetrics,
                    timeRangeFilter = timeRange,
                ),
            )
            val origins = result.dataOrigins.map { it.packageName }.sorted()
            metrics.mapNotNull { key -> extractAggregateValue(key, result, origins) }
        }
        if (batchResult is HealthDataResult.Success ||
            (batchResult is HealthDataResult.Failure && batchResult.error is HealthDataError.RateLimited) ||
            metrics.size == 1
        ) {
            return@withContext batchResult
        }

        // Batch failed due to a non-rate-limit error (e.g., one revoked or unsupported metric):
        // retry each metric individually so healthy metrics still succeed.
        val collected = mutableListOf<AggregateMetricValue>()
        var anySucceeded = false
        var firstError: HealthDataError? = null
        for (metric in metrics) {
            when (
                val singleResult = guard.execute(GuardOperation.AGGREGATE) {
                    val client = HealthConnectClient.getOrCreate(context)
                    val result = client.aggregate(
                        AggregateRequest(
                            metrics = setOf(toSdkMetric(metric)),
                            timeRangeFilter = timeRange,
                        ),
                    )
                    val origins = result.dataOrigins.map { it.packageName }.sorted()
                    extractAggregateValue(metric, result, origins)
                }
            ) {
                is HealthDataResult.Success -> {
                    anySucceeded = true
                    singleResult.value?.let(collected::add)
                }
                is HealthDataResult.Failure -> {
                    if (singleResult.error is HealthDataError.RateLimited) {
                        return@withContext singleResult
                    }
                    if (firstError == null) {
                        firstError = singleResult.error
                    }
                }
            }
        }
        if (anySucceeded) {
            HealthDataResult.Success(collected)
        } else {
            HealthDataResult.Failure(
                firstError ?: (batchResult as HealthDataResult.Failure).error,
            )
        }
    }

    private fun toSdkMetric(key: AggregateMetricKey): AggregateMetric<*> = when (key) {
        AggregateMetricKey.STEPS_COUNT -> StepsRecord.COUNT_TOTAL
        AggregateMetricKey.DISTANCE_METERS -> DistanceRecord.DISTANCE_TOTAL
        AggregateMetricKey.ACTIVE_CALORIES_KCAL -> ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL
        AggregateMetricKey.TOTAL_CALORIES_KCAL -> TotalCaloriesBurnedRecord.ENERGY_TOTAL
        AggregateMetricKey.BASAL_CALORIES_KCAL -> BasalMetabolicRateRecord.BASAL_CALORIES_TOTAL
        AggregateMetricKey.EXERCISE_DURATION_SECONDS -> ExerciseSessionRecord.EXERCISE_DURATION_TOTAL
        AggregateMetricKey.SLEEP_DURATION_SECONDS -> SleepSessionRecord.SLEEP_DURATION_TOTAL
        AggregateMetricKey.HYDRATION_LITERS -> HydrationRecord.VOLUME_TOTAL
        AggregateMetricKey.FLOORS_CLIMBED -> FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL
        AggregateMetricKey.ELEVATION_GAINED_METERS -> ElevationGainedRecord.ELEVATION_GAINED_TOTAL
        AggregateMetricKey.WHEELCHAIR_PUSHES -> WheelchairPushesRecord.COUNT_TOTAL
        AggregateMetricKey.HEART_RATE_AVG_BPM -> HeartRateRecord.BPM_AVG
        AggregateMetricKey.HEART_RATE_MIN_BPM -> HeartRateRecord.BPM_MIN
        AggregateMetricKey.HEART_RATE_MAX_BPM -> HeartRateRecord.BPM_MAX
        AggregateMetricKey.RESTING_HEART_RATE_AVG_BPM -> RestingHeartRateRecord.BPM_AVG
        AggregateMetricKey.ACTIVITY_INTENSITY_MODERATE_SECONDS -> ActivityIntensityRecord.MODERATE_DURATION_TOTAL
        AggregateMetricKey.ACTIVITY_INTENSITY_VIGOROUS_SECONDS -> ActivityIntensityRecord.VIGOROUS_DURATION_TOTAL
        AggregateMetricKey.ACTIVITY_INTENSITY_MINUTES -> ActivityIntensityRecord.INTENSITY_MINUTES_TOTAL
        AggregateMetricKey.MINDFULNESS_DURATION_SECONDS -> MindfulnessSessionRecord.MINDFULNESS_DURATION_TOTAL
    }

    private fun extractAggregateValue(
        key: AggregateMetricKey,
        result: AggregationResult,
        origins: List<String>,
    ): AggregateMetricValue? = when (key) {
        AggregateMetricKey.STEPS_COUNT ->
            result[StepsRecord.COUNT_TOTAL]?.let {
                AggregateMetricValue(key, longValue = it, dataOrigins = origins)
            }
        AggregateMetricKey.DISTANCE_METERS ->
            result[DistanceRecord.DISTANCE_TOTAL]?.let {
                AggregateMetricValue(key, doubleValue = it.inMeters, dataOrigins = origins)
            }
        AggregateMetricKey.ACTIVE_CALORIES_KCAL ->
            result[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.let {
                AggregateMetricValue(key, doubleValue = it.inKilocalories, dataOrigins = origins)
            }
        AggregateMetricKey.TOTAL_CALORIES_KCAL ->
            result[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.let {
                AggregateMetricValue(key, doubleValue = it.inKilocalories, dataOrigins = origins)
            }
        AggregateMetricKey.BASAL_CALORIES_KCAL ->
            result[BasalMetabolicRateRecord.BASAL_CALORIES_TOTAL]?.let {
                AggregateMetricValue(key, doubleValue = it.inKilocalories, dataOrigins = origins)
            }
        AggregateMetricKey.EXERCISE_DURATION_SECONDS ->
            result[ExerciseSessionRecord.EXERCISE_DURATION_TOTAL]?.let {
                AggregateMetricValue(key, longValue = it.seconds, dataOrigins = origins)
            }
        AggregateMetricKey.SLEEP_DURATION_SECONDS ->
            result[SleepSessionRecord.SLEEP_DURATION_TOTAL]?.let {
                AggregateMetricValue(key, longValue = it.seconds, dataOrigins = origins)
            }
        AggregateMetricKey.HYDRATION_LITERS ->
            result[HydrationRecord.VOLUME_TOTAL]?.let {
                AggregateMetricValue(key, doubleValue = it.inLiters, dataOrigins = origins)
            }
        AggregateMetricKey.FLOORS_CLIMBED ->
            result[FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL]?.let {
                AggregateMetricValue(key, doubleValue = it, dataOrigins = origins)
            }
        AggregateMetricKey.ELEVATION_GAINED_METERS ->
            result[ElevationGainedRecord.ELEVATION_GAINED_TOTAL]?.let {
                AggregateMetricValue(key, doubleValue = it.inMeters, dataOrigins = origins)
            }
        AggregateMetricKey.WHEELCHAIR_PUSHES ->
            result[WheelchairPushesRecord.COUNT_TOTAL]?.let {
                AggregateMetricValue(key, longValue = it, dataOrigins = origins)
            }
        AggregateMetricKey.HEART_RATE_AVG_BPM ->
            result[HeartRateRecord.BPM_AVG]?.let {
                AggregateMetricValue(key, longValue = it, dataOrigins = origins)
            }
        AggregateMetricKey.HEART_RATE_MIN_BPM ->
            result[HeartRateRecord.BPM_MIN]?.let {
                AggregateMetricValue(key, longValue = it, dataOrigins = origins)
            }
        AggregateMetricKey.HEART_RATE_MAX_BPM ->
            result[HeartRateRecord.BPM_MAX]?.let {
                AggregateMetricValue(key, longValue = it, dataOrigins = origins)
            }
        AggregateMetricKey.RESTING_HEART_RATE_AVG_BPM ->
            result[RestingHeartRateRecord.BPM_AVG]?.let {
                AggregateMetricValue(key, longValue = it, dataOrigins = origins)
            }
        AggregateMetricKey.ACTIVITY_INTENSITY_MODERATE_SECONDS ->
            result[ActivityIntensityRecord.MODERATE_DURATION_TOTAL]?.let {
                AggregateMetricValue(key, longValue = it.seconds, dataOrigins = origins)
            }
        AggregateMetricKey.ACTIVITY_INTENSITY_VIGOROUS_SECONDS ->
            result[ActivityIntensityRecord.VIGOROUS_DURATION_TOTAL]?.let {
                AggregateMetricValue(key, longValue = it.seconds, dataOrigins = origins)
            }
        AggregateMetricKey.ACTIVITY_INTENSITY_MINUTES ->
            result[ActivityIntensityRecord.INTENSITY_MINUTES_TOTAL]?.let {
                AggregateMetricValue(key, longValue = it, dataOrigins = origins)
            }
        AggregateMetricKey.MINDFULNESS_DURATION_SECONDS ->
            result[MindfulnessSessionRecord.MINDFULNESS_DURATION_TOTAL]?.let {
                AggregateMetricValue(key, longValue = it.seconds, dataOrigins = origins)
            }
    }
}
