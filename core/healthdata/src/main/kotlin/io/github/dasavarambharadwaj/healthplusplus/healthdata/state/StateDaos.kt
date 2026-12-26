package io.github.dasavarambharadwaj.healthplusplus.healthdata.state

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Minimal Room DAOs for `app_state.db`.
 * Uses SQLite <=3.22 safe SQL only (`INSERT OR REPLACE`, plain `SELECT`, `DELETE`).
 */
@Dao
interface UserSettingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replace(setting: UserSettingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(settings: List<UserSettingEntity>)

    @Query("SELECT * FROM user_settings WHERE setting_key = :key LIMIT 1")
    fun observeByKey(key: String): Flow<UserSettingEntity?>

    @Query("SELECT * FROM user_settings WHERE setting_key IN (:keys)")
    fun observeByKeys(keys: List<String>): Flow<List<UserSettingEntity>>

    @Query("SELECT * FROM user_settings WHERE setting_key = :key LIMIT 1")
    suspend fun findByKey(key: String): UserSettingEntity?
}

@Dao
interface PinnedSlotDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(slots: List<PinnedSlotEntity>)

    @Query("DELETE FROM pinned_slots")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(slots: List<PinnedSlotEntity>) {
        deleteAll()
        if (slots.isNotEmpty()) {
            insertAll(slots)
        }
    }

    @Query("SELECT * FROM pinned_slots ORDER BY page_index ASC, slot_index ASC")
    fun observeAll(): Flow<List<PinnedSlotEntity>>
}

@Dao
interface RoutineTargetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replace(target: RoutineTargetEntity)

    @Query(
        "SELECT * FROM routine_targets WHERE enabled = 1 " +
            "ORDER BY CASE WHEN scheduled_minute_of_day IS NULL THEN 1 ELSE 0 END, " +
            "scheduled_minute_of_day ASC, target_id ASC",
    )
    fun observeEnabled(): Flow<List<RoutineTargetEntity>>
}

@Dao
interface InsightOutputDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replace(output: InsightOutputEntity)

    @Query("SELECT * FROM insight_outputs WHERE rule_id = :ruleId ORDER BY period_date DESC")
    fun observeByRule(ruleId: String): Flow<List<InsightOutputEntity>>
}

@Dao
interface PermissionSnapshotDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(snapshots: List<PermissionSnapshotEntity>)

    @Query("DELETE FROM permission_snapshot")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(snapshots: List<PermissionSnapshotEntity>) {
        deleteAll()
        if (snapshots.isNotEmpty()) {
            insertAll(snapshots)
        }
    }

    @Query("SELECT * FROM permission_snapshot ORDER BY permission_group ASC, permission_name ASC")
    fun observeAll(): Flow<List<PermissionSnapshotEntity>>

    @Query("SELECT * FROM permission_snapshot ORDER BY permission_group ASC, permission_name ASC")
    suspend fun getAll(): List<PermissionSnapshotEntity>
}

@Dao
interface RuSatedCheckInDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replace(checkIn: RuSatedCheckInEntity)

    @Query("SELECT * FROM ru_sated_checkins WHERE local_date_iso = :dateIso LIMIT 1")
    fun observeByDate(dateIso: String): Flow<RuSatedCheckInEntity?>

    @Query("SELECT * FROM ru_sated_checkins WHERE local_date_iso = :dateIso LIMIT 1")
    suspend fun findByDate(dateIso: String): RuSatedCheckInEntity?

    @Query("SELECT * FROM ru_sated_checkins ORDER BY local_date_iso DESC LIMIT :limit")
    fun observeRecent(limit: Int = 30): Flow<List<RuSatedCheckInEntity>>
}
