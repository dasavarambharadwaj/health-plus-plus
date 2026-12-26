package io.github.dasavarambharadwaj.healthplusplus.healthdata.cache

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Unified indexed Health Connect cache row (`AD-3`, `E01-REQ-06`).
 * Stores only read-only mirrors from Health Connect — never app-owned settings or insights.
 */
@Entity(
    tableName = "record_entries",
    indices = [
        Index(value = ["type_code", "start_time_epoch_ms"], name = "idx_record_entries_type_start"),
        Index(
            value = ["type_code", "end_time_epoch_ms", "start_time_epoch_ms"],
            name = "idx_record_entries_type_end_start",
        ),
        Index(value = ["start_time_epoch_ms", "end_time_epoch_ms"], name = "idx_record_entries_time_span"),
        Index(value = ["data_origin_package"], name = "idx_record_entries_origin"),
    ],
)
data class RecordEntryEntity(
    @PrimaryKey
    @ColumnInfo(name = "record_id")
    val recordId: String,
    @ColumnInfo(name = "type_code")
    val typeCode: Int,
    @ColumnInfo(name = "data_origin_package")
    val dataOriginPackage: String,
    @ColumnInfo(name = "recording_method")
    val recordingMethod: Int,
    @ColumnInfo(name = "device_manufacturer")
    val deviceManufacturer: String? = null,
    @ColumnInfo(name = "device_model")
    val deviceModel: String? = null,
    @ColumnInfo(name = "device_type")
    val deviceType: Int? = null,
    @ColumnInfo(name = "start_time_epoch_ms")
    val startTimeEpochMs: Long,
    @ColumnInfo(name = "end_time_epoch_ms")
    val endTimeEpochMs: Long,
    @ColumnInfo(name = "start_zone_offset_seconds")
    val startZoneOffsetSeconds: Int? = null,
    @ColumnInfo(name = "end_zone_offset_seconds")
    val endZoneOffsetSeconds: Int? = null,
    @ColumnInfo(name = "last_modified_epoch_ms")
    val lastModifiedEpochMs: Long,
    @ColumnInfo(name = "payload_version")
    val payloadVersion: Int,
    @ColumnInfo(name = "payload_json")
    val payloadJson: String,
)

/**
 * Sync coverage metadata per permanent `RecordTypeCode` (sync implementation lands in S2).
 */
@Entity(
    tableName = "type_state",
    indices = [
        Index(value = ["permission_area"], name = "idx_type_state_permission_area"),
    ],
)
data class TypeStateEntity(
    @PrimaryKey
    @ColumnInfo(name = "type_code")
    val typeCode: Int,
    @ColumnInfo(name = "permission_area")
    val permissionArea: String,
    @ColumnInfo(name = "backfilled_from_epoch_ms")
    val backfilledFromEpochMs: Long? = null,
    @ColumnInfo(name = "last_sync_epoch_ms")
    val lastSyncEpochMs: Long? = null,
    @ColumnInfo(name = "record_count")
    val recordCount: Int = 0,
    @ColumnInfo(name = "last_error_code")
    val lastErrorCode: String? = null,
)

/**
 * Stores Health Connect `Changes` tokens grouped by permission area (cursor engine lands in S2).
 */
@Entity(tableName = "change_tokens")
data class ChangeTokenEntity(
    @PrimaryKey
    @ColumnInfo(name = "permission_area")
    val permissionArea: String,
    @ColumnInfo(name = "token")
    val token: String,
    @ColumnInfo(name = "acquired_epoch_ms")
    val acquiredEpochMs: Long,
    @ColumnInfo(name = "last_used_epoch_ms")
    val lastUsedEpochMs: Long,
)

/**
 * Cached whole-day `aggregate()` results with expiry metadata (populated in S2).
 */
@Entity(
    tableName = "aggregate_buckets",
    indices = [
        Index(value = ["metric_type", "local_date"], name = "idx_aggregate_buckets_metric_date"),
    ],
)
data class AggregateBucketEntity(
    @PrimaryKey
    @ColumnInfo(name = "bucket_key")
    val bucketKey: String,
    @ColumnInfo(name = "metric_type")
    val metricType: String,
    @ColumnInfo(name = "local_date")
    val localDate: String,
    @ColumnInfo(name = "value_json")
    val valueJson: String,
    @ColumnInfo(name = "computed_epoch_ms")
    val computedEpochMs: Long,
    @ColumnInfo(name = "expires_epoch_ms")
    val expiresEpochMs: Long,
)

/**
 * Per-minute heart rate rollups derived from cached `HeartRateRecord` samples (populated in S2).
 */
@Entity(
    tableName = "heart_rate_minutes",
    primaryKeys = ["epoch_minute", "data_origin_package"],
    indices = [
        Index(value = ["epoch_minute"], name = "idx_heart_rate_minutes_epoch"),
    ],
)
data class HeartRateMinuteEntity(
    @ColumnInfo(name = "epoch_minute")
    val epochMinute: Long,
    @ColumnInfo(name = "data_origin_package")
    val dataOriginPackage: String,
    @ColumnInfo(name = "min_bpm")
    val minBpm: Int,
    @ColumnInfo(name = "max_bpm")
    val maxBpm: Int,
    @ColumnInfo(name = "avg_bpm")
    val avgBpm: Double,
    @ColumnInfo(name = "sample_count")
    val sampleCount: Int,
)
