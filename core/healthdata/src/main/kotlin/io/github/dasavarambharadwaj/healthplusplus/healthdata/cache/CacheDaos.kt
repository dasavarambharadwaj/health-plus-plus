package io.github.dasavarambharadwaj.healthplusplus.healthdata.cache

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Minimal Room DAOs for `health_cache.db`.
 * Uses SQLite <=3.22 safe SQL only (`INSERT OR REPLACE`, plain `SELECT`, `DELETE`).
 */
@Dao
interface RecordEntryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(entries: List<RecordEntryEntity>)

    @Query("SELECT COUNT(*) FROM record_entries WHERE type_code = :typeCode")
    fun observeCountByType(typeCode: Int): Flow<Int>

    @Query("SELECT COUNT(*) FROM record_entries WHERE type_code = :typeCode")
    suspend fun countByType(typeCode: Int): Int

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

    @Query("DELETE FROM record_entries WHERE record_id = :recordId")
    suspend fun deleteById(recordId: String): Int
}

@Dao
interface TypeStateDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replace(state: TypeStateEntity)

    @Query("SELECT * FROM type_state ORDER BY type_code ASC")
    suspend fun getAll(): List<TypeStateEntity>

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

    @Query("DELETE FROM aggregate_buckets WHERE local_date = :localDate AND metric_type = :metricType")
    suspend fun delete(metricType: String, localDate: String): Int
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
}
