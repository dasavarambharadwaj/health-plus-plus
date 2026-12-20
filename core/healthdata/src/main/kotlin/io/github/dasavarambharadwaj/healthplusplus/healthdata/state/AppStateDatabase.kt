package io.github.dasavarambharadwaj.healthplusplus.healthdata.state

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.execSQL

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
    version = 2,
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

const val MIGRATION_1_2_SQL: String =
    "ALTER TABLE routine_targets ADD COLUMN scheduled_minute_of_day INTEGER"

/**
 * Explicit non-destructive `app_state.db` v1 -> v2 migration adding nullable
 * `routine_targets.scheduled_minute_of_day` using SQLite <=3.22-safe DDL.
 */
val MIGRATION_1_2: Migration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(MIGRATION_1_2_SQL)
    }

    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(MIGRATION_1_2_SQL)
    }
}

fun buildAppStateDatabase(context: Context): AppStateDatabase =
    Room.databaseBuilder(
        context.applicationContext,
        AppStateDatabase::class.java,
        AppStateDatabase.DATABASE_NAME,
    ).addMigrations(MIGRATION_1_2).build()
