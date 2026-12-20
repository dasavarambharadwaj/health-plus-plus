package io.github.dasavarambharadwaj.healthplusplus.healthdata.state

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * App-owned local state database (`app_state.db`, `AD-3`, `E01-REQ-06b`).
 * Kept separate from rebuildable `health_cache.db` and excluded from cloud backup and
 * Android 12+ device-to-device transfer (`E01-REQ-06`).
 * Never uses `fallbackToDestructiveMigration`; explicit migrations are required from v2+.
 */
@Database(
    entities = [
        UserSettingEntity::class,
        PinnedSlotEntity::class,
        RoutineTargetEntity::class,
        InsightOutputEntity::class,
        PermissionSnapshotEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppStateDatabase : RoomDatabase() {
    abstract fun userSettingDao(): UserSettingDao
    abstract fun pinnedSlotDao(): PinnedSlotDao
    abstract fun routineTargetDao(): RoutineTargetDao
    abstract fun insightOutputDao(): InsightOutputDao
    abstract fun permissionSnapshotDao(): PermissionSnapshotDao

    companion object {
        const val DATABASE_NAME = "app_state.db"
    }
}

fun buildAppStateDatabase(context: Context): AppStateDatabase =
    Room.databaseBuilder(
        context.applicationContext,
        AppStateDatabase::class.java,
        AppStateDatabase.DATABASE_NAME,
    ).build()
