package io.github.dasavarambharadwaj.healthplusplus.healthdata.cache

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class ProvenanceCountTuple(
    val typeCode: Int,
    val dataOriginPackage: String,
    val deviceManufacturer: String?,
    val deviceModel: String?,
    val deviceType: Int?,
    val recordingMethod: Int,
    val recordCount: Int,
)

/**
 * Room DAOs for `health_cache.db`.
 * Uses SQLite <=3.22 safe SQL only (`INSERT OR REPLACE`, `INSERT OR IGNORE`, plain `SELECT`,
 * `GROUP BY`, `UPDATE`, `DELETE`).
 */
@Dao
interface RecordEntryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(entries: List<RecordEntryEntity>)

    /**
     * Add-only insert used by the periodic unlogged import sweep (`E01-REQ-13b`).
     * Returns `-1L` for rows that already exist and were left untouched.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entries: List<RecordEntryEntity>): List<Long>

    @Query("SELECT COUNT(*) FROM record_entries WHERE type_code = :typeCode")
    fun observeCountByType(typeCode: Int): Flow<Int>

    @Query("SELECT COUNT(*) FROM record_entries WHERE type_code = :typeCode")
    suspend fun countByType(typeCode: Int): Int

    @Query("SELECT * FROM record_entries WHERE record_id IN (:recordIds)")
    suspend fun findByIds(recordIds: List<String>): List<RecordEntryEntity>

    @Query(
        "SELECT * FROM record_entries " +
            "WHERE type_code = :typeCode " +
            "AND start_time_epoch_ms >= :startEpochMs " +
            "AND start_time_epoch_ms <= :endEpochMs " +
            "ORDER BY start_time_epoch_ms ASC",
    )
    suspend fun findByTypeInRange(
        typeCode: Int,
        startEpochMs: Long,
        endEpochMs: Long,
    ): List<RecordEntryEntity>

    @Query(
        "SELECT * FROM record_entries " +
            "WHERE type_code = :typeCode " +
            "AND start_time_epoch_ms <= :endEpochMs " +
            "AND end_time_epoch_ms >= :startEpochMs " +
            "ORDER BY start_time_epoch_ms ASC",
    )
    suspend fun findOverlappingByType(
        typeCode: Int,
        startEpochMs: Long,
        endEpochMs: Long,
    ): List<RecordEntryEntity>

    @Query(
        "SELECT * FROM record_entries " +
            "WHERE type_code = :typeCode " +
            "ORDER BY start_time_epoch_ms DESC",
    )
    suspend fun findByTypeOrderedDesc(typeCode: Int): List<RecordEntryEntity>

    /**
     * Returns strictly one latest row per `type_code` deterministically (`MAX(start_time_epoch_ms)`
     * with `MAX(record_id)` tie-breaker) using SQLite <=3.22-safe nested subqueries.
     */
    @Query(
        "SELECT r.* FROM record_entries r " +
            "INNER JOIN (" +
            "SELECT t.type_code, t.max_start, MAX(r2.record_id) AS max_record_id " +
            "FROM (" +
            "SELECT type_code, MAX(start_time_epoch_ms) AS max_start " +
            "FROM record_entries " +
            "GROUP BY type_code" +
            ") t " +
            "INNER JOIN record_entries r2 " +
            "ON r2.type_code = t.type_code " +
            "AND r2.start_time_epoch_ms = t.max_start " +
            "GROUP BY t.type_code, t.max_start" +
            ") latest " +
            "ON r.type_code = latest.type_code " +
            "AND r.start_time_epoch_ms = latest.max_start " +
            "AND r.record_id = latest.max_record_id " +
            "ORDER BY r.type_code ASC",
    )
    suspend fun findLatestPerType(): List<RecordEntryEntity>

    @Query(
        "SELECT * FROM record_entries " +
            "WHERE type_code = :typeCode " +
            "ORDER BY start_time_epoch_ms DESC, record_id DESC " +
            "LIMIT :limit",
    )
    suspend fun findRecentByType(typeCode: Int, limit: Int): List<RecordEntryEntity>

    @Query(
        "SELECT " +
            "type_code AS typeCode, " +
            "data_origin_package AS dataOriginPackage, " +
            "device_manufacturer AS deviceManufacturer, " +
            "device_model AS deviceModel, " +
            "device_type AS deviceType, " +
            "recording_method AS recordingMethod, " +
            "COUNT(*) AS recordCount " +
            "FROM record_entries " +
            "GROUP BY type_code, data_origin_package, device_manufacturer, device_model, device_type, recording_method " +
            "ORDER BY type_code ASC, recordCount DESC",
    )
    suspend fun getProvenanceCounts(): List<ProvenanceCountTuple>

    @Query("DELETE FROM record_entries WHERE record_id = :recordId")
    suspend fun deleteById(recordId: String): Int

    @Query("DELETE FROM record_entries WHERE record_id IN (:recordIds)")
    suspend fun deleteByIds(recordIds: List<String>): Int
}

@Dao
interface TypeStateDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replace(state: TypeStateEntity)

    @Query("SELECT * FROM type_state ORDER BY type_code ASC")
    suspend fun getAll(): List<TypeStateEntity>

    @Query("SELECT * FROM type_state ORDER BY type_code ASC")
    fun observeAll(): Flow<List<TypeStateEntity>>

    @Query("SELECT * FROM type_state WHERE type_code = :typeCode LIMIT 1")
    suspend fun findByType(typeCode: Int): TypeStateEntity?
}

@Dao
interface ChangeTokenDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replace(token: ChangeTokenEntity)

    @Query("SELECT * FROM change_tokens WHERE permission_area = :permissionArea LIMIT 1")
    suspend fun findByArea(permissionArea: String): ChangeTokenEntity?

    @Query("DELETE FROM change_tokens WHERE permission_area = :permissionArea")
    suspend fun deleteByArea(permissionArea: String): Int
}

@Dao
interface AggregateBucketDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replace(bucket: AggregateBucketEntity)

    @Query(
        "SELECT * FROM aggregate_buckets " +
            "WHERE metric_type = :metricType AND local_date = :localDate " +
            "LIMIT 1",
    )
    suspend fun find(metricType: String, localDate: String): AggregateBucketEntity?

    @Query(
        "SELECT * FROM aggregate_buckets " +
            "WHERE metric_type = :metricType " +
            "AND local_date >= :startDate " +
            "AND local_date <= :endDate " +
            "ORDER BY local_date ASC",
    )
    suspend fun findInDateRange(
        metricType: String,
        startDate: String,
        endDate: String,
    ): List<AggregateBucketEntity>

    @Query("SELECT * FROM aggregate_buckets ORDER BY metric_type ASC, local_date ASC")
    suspend fun getAll(): List<AggregateBucketEntity>

    @Query("DELETE FROM aggregate_buckets WHERE local_date = :localDate AND metric_type = :metricType")
    suspend fun delete(metricType: String, localDate: String): Int

    @Query(
        "UPDATE aggregate_buckets SET expires_epoch_ms = 0 " +
            "WHERE metric_type = :metricType AND local_date = :localDate",
    )
    suspend fun markExpired(metricType: String, localDate: String): Int

    @Query(
        "UPDATE aggregate_buckets SET expires_epoch_ms = 0 " +
            "WHERE metric_type = :metricType AND local_date >= :fromLocalDate",
    )
    suspend fun markExpiredFromDate(metricType: String, fromLocalDate: String): Int

    @Query("UPDATE aggregate_buckets SET expires_epoch_ms = 0 WHERE metric_type = :metricType")
    suspend fun markExpiredByMetric(metricType: String): Int
}

@Dao
interface HeartRateMinuteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(minutes: List<HeartRateMinuteEntity>)

    @Query(
        "SELECT * FROM heart_rate_minutes " +
            "WHERE epoch_minute >= :startMinute AND epoch_minute <= :endMinute " +
            "ORDER BY epoch_minute ASC",
    )
    suspend fun findInRange(startMinute: Long, endMinute: Long): List<HeartRateMinuteEntity>

    @Query(
        "DELETE FROM heart_rate_minutes " +
            "WHERE epoch_minute >= :startMinute AND epoch_minute <= :endMinute",
    )
    suspend fun deleteInRange(startMinute: Long, endMinute: Long): Int
}
