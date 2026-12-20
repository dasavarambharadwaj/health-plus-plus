package io.github.dasavarambharadwaj.healthplusplus.healthdata.sync

import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordEntryEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.GuardSnapshot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthConnectAvailability
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthFeatureFlag
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataError
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataResult
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncReason
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import java.time.ZoneId

/**
 * Sync engine tunables matching `AD-7` and the S2 design spec.
 */
data class SyncConfig(
    val periodicIntervalMinutes: Long = 30L,
    val minCallSpacingMs: Long = 150L,
    val maxConcurrency: Int = 2,
    val defaultBackfillDays: Int = 30,
    val historyBackfillDays: Int = 90,
    val aggregateTtlMs: Long = 7L * 24L * 60L * 60L * 1000L,
    val withheldRouteRetryLimit: Int = 20,
    val unloggedSweepIntervalMs: Long = 24L * 60L * 60L * 1000L,
    val unloggedSweepLookbackDays: Int = 7,
    val expiredTokenOverlapMs: Long = 2L * 24L * 60L * 60L * 1000L,
    val changesPageSize: Int = 500,
    val readPageSize: Int = 1000,
    val backoffScheduleMs: List<Long> = listOf(60_000L, 120_000L, 300_000L, 900_000L),
)

/**
 * Visibility gate preventing silent background reads from wiping other apps' cached records
 * (`E01-REQ-10`, `AD-7`).
 */
fun readsOtherAppsDataNow(
    isForeground: Boolean,
    hasBackgroundReadPermission: Boolean,
    backgroundFeatureAvailable: Boolean,
): Boolean = isForeground || (hasBackgroundReadPermission && backgroundFeatureAvailable)

/**
 * Whole-day `aggregate()` metrics cached in `aggregate_buckets` (`E01-REQ-12`, `AD-3`).
 */
enum class AggregateMetricKey(
    val storageKey: String,
    val requiredType: RecordTypeCode,
    val unit: String,
) {
    STEPS_COUNT("STEPS_COUNT", RecordTypeCode.STEPS, "count"),
    DISTANCE_METERS("DISTANCE_METERS", RecordTypeCode.DISTANCE, "m"),
    ACTIVE_CALORIES_KCAL("ACTIVE_CALORIES_KCAL", RecordTypeCode.ACTIVE_CALORIES_BURNED, "kcal"),
    TOTAL_CALORIES_KCAL("TOTAL_CALORIES_KCAL", RecordTypeCode.TOTAL_CALORIES_BURNED, "kcal"),
    BASAL_CALORIES_KCAL("BASAL_CALORIES_KCAL", RecordTypeCode.BASAL_METABOLIC_RATE, "kcal"),
    EXERCISE_DURATION_SECONDS("EXERCISE_DURATION_SECONDS", RecordTypeCode.EXERCISE_SESSION, "s"),
    SLEEP_DURATION_SECONDS("SLEEP_DURATION_SECONDS", RecordTypeCode.SLEEP_SESSION, "s"),
    HYDRATION_LITERS("HYDRATION_LITERS", RecordTypeCode.HYDRATION, "L"),
    FLOORS_CLIMBED("FLOORS_CLIMBED", RecordTypeCode.FLOORS_CLIMBED, "floors"),
    ELEVATION_GAINED_METERS("ELEVATION_GAINED_METERS", RecordTypeCode.ELEVATION_GAINED, "m"),
    WHEELCHAIR_PUSHES("WHEELCHAIR_PUSHES", RecordTypeCode.WHEELCHAIR_PUSHES, "count"),
    HEART_RATE_AVG_BPM("HEART_RATE_AVG_BPM", RecordTypeCode.HEART_RATE, "bpm"),
    HEART_RATE_MIN_BPM("HEART_RATE_MIN_BPM", RecordTypeCode.HEART_RATE, "bpm"),
    HEART_RATE_MAX_BPM("HEART_RATE_MAX_BPM", RecordTypeCode.HEART_RATE, "bpm"),
    RESTING_HEART_RATE_AVG_BPM("RESTING_HEART_RATE_AVG_BPM", RecordTypeCode.RESTING_HEART_RATE, "bpm"),
    ACTIVITY_INTENSITY_MODERATE_SECONDS("ACTIVITY_INTENSITY_MODERATE_SECONDS", RecordTypeCode.ACTIVITY_INTENSITY, "s"),
    ACTIVITY_INTENSITY_VIGOROUS_SECONDS("ACTIVITY_INTENSITY_VIGOROUS_SECONDS", RecordTypeCode.ACTIVITY_INTENSITY, "s"),
    ACTIVITY_INTENSITY_MINUTES("ACTIVITY_INTENSITY_MINUTES", RecordTypeCode.ACTIVITY_INTENSITY, "min"),
    MINDFULNESS_DURATION_SECONDS("MINDFULNESS_DURATION_SECONDS", RecordTypeCode.MINDFULNESS_SESSION, "s"),
    ;

    companion object {
        fun fromStorageKey(key: String): AggregateMetricKey? =
            entries.firstOrNull { it.storageKey == key }

        fun metricsForType(type: RecordTypeCode): List<AggregateMetricKey> =
            entries.filter { it.requiredType == type }
    }
}

data class AggregateMetricValue(
    val metric: AggregateMetricKey,
    val doubleValue: Double? = null,
    val longValue: Long? = null,
    val dataOrigins: List<String> = emptyList(),
)

data class ChangesPageData(
    val upserted: List<RecordEntryEntity>,
    val deletedIds: List<String>,
    val nextChangesToken: String,
    val hasMore: Boolean,
    val changesTokenExpired: Boolean,
)

data class RecordsPageData(
    val records: List<RecordEntryEntity>,
    val nextPageToken: String?,
)

/**
 * Abstraction over `HealthConnectClient` keeping sync logic JVM-testable without Android runtime
 * (`AD-2`, `INV-2`). Exposes strictly read-only operations.
 */
interface SyncDataSource {
    fun checkAvailability(): HealthConnectAvailability

    suspend fun probeFeatures(): Map<HealthFeatureFlag, Boolean>

    suspend fun getGrantedPermissions(): HealthDataResult<Set<String>>

    suspend fun getChangesToken(types: Set<RecordTypeCode>): HealthDataResult<String>

    suspend fun getChanges(token: String, pageSize: Int): HealthDataResult<ChangesPageData>

    suspend fun readRecordsPage(
        type: RecordTypeCode,
        startEpochMs: Long,
        endEpochMs: Long,
        pageSize: Int,
        pageToken: String?,
    ): HealthDataResult<RecordsPageData>

    suspend fun readSingleRecord(
        type: RecordTypeCode,
        recordId: String,
    ): HealthDataResult<RecordEntryEntity?>

    suspend fun aggregateDay(
        localDateIso: String,
        startEpochMs: Long,
        endEpochMs: Long,
        zoneId: ZoneId,
        metrics: Set<AggregateMetricKey>,
    ): HealthDataResult<List<AggregateMetricValue>>
}

/**
 * Persistence seam over `app_state.db` (`user_settings`) for sync metadata (`AD-3`).
 */
interface SyncStateStore {
    suspend fun getTokenTypes(permissionArea: String): Set<RecordTypeCode>?

    suspend fun setTokenTypes(
        permissionArea: String,
        types: Set<RecordTypeCode>,
        updatedEpochMs: Long,
    )

    suspend fun getLastSweepEpochMs(): Long?

    suspend fun setLastSweepEpochMs(epochMs: Long)

    suspend fun getLastOutcome(): SyncLastOutcome?

    suspend fun setLastOutcome(outcome: SyncLastOutcome, updatedEpochMs: Long)

    fun observeLastOutcome(): Flow<SyncLastOutcome?>
}

interface CacheTransactionRunner {
    suspend fun <T> runInTransaction(block: suspend () -> T): T
}

/**
 * Privacy-safe persisted sync outcome shown in Diagnostics (counts, statuses, codes only —
 * zero health values, record timestamps, names, or IDs).
 */
@Serializable
data class SyncLastOutcome(
    val reason: String = SyncReason.APP_OPEN.name,
    val status: String = STATUS_NEVER,
    val updatedTypesCount: Int = 0,
    val upsertedCount: Int = 0,
    val deletedCount: Int = 0,
    val skippedTypesCount: Int = 0,
    val routesRefreshedCount: Int = 0,
    val sweepInsertedCount: Int = 0,
    val aggregatesUpdatedCount: Int = 0,
    val hrMinutesUpdatedCount: Int = 0,
    val errorCode: String? = null,
) {
    companion object {
        const val STATUS_NEVER = "NEVER"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_SKIPPED_BACKGROUND_RESTRICTED = "SKIPPED_BACKGROUND_RESTRICTED"
        const val STATUS_SKIPPED_UNAVAILABLE = "SKIPPED_UNAVAILABLE"
        const val STATUS_RATE_LIMITED = "RATE_LIMITED"
    }
}

sealed interface SyncRunResult {
    data class Completed(
        val updatedTypesCount: Int,
        val upsertedCount: Int,
        val deletedCount: Int,
        val skippedTypesCount: Int,
        val routesRefreshedCount: Int,
        val sweepInsertedCount: Int,
        val aggregatesUpdatedCount: Int,
        val hrMinutesUpdatedCount: Int,
        val errorCode: String? = null,
    ) : SyncRunResult

    data class SkippedBackgroundRestricted(val reason: SyncReason) : SyncRunResult

    data class SkippedUnavailable(val error: HealthDataError) : SyncRunResult

    data class RateLimited(val backoffUntilEpochMs: Long) : SyncRunResult
}

data class SyncStatusSnapshot(
    val isSyncing: Boolean = false,
    val lastOutcome: SyncLastOutcome = SyncLastOutcome(),
    val guardSnapshot: GuardSnapshot = GuardSnapshot(),
)
