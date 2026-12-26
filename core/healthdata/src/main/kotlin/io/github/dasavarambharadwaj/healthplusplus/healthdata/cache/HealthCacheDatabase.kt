package io.github.dasavarambharadwaj.healthplusplus.healthdata.cache

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.execSQL
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.CacheTransactionRunner

/**
 * Rebuildable local Health Connect cache database (`health_cache.db`, `AD-3`, `E01-REQ-06`).
 * Strictly excluded from cloud backup and Android 12+ device-to-device transfer.
 * Never uses `fallbackToDestructiveMigration`; explicit migrations are required from v2+.
 */
@Database(
    entities = [
        RecordEntryEntity::class,
        TypeStateEntity::class,
        ChangeTokenEntity::class,
        AggregateBucketEntity::class,
        HeartRateMinuteEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class HealthCacheDatabase : RoomDatabase() {
    abstract fun recordEntryDao(): RecordEntryDao
    abstract fun typeStateDao(): TypeStateDao
    abstract fun changeTokenDao(): ChangeTokenDao
    abstract fun aggregateBucketDao(): AggregateBucketDao
    abstract fun heartRateMinuteDao(): HeartRateMinuteDao

    companion object {
        const val DATABASE_NAME = "health_cache.db"
    }
}

const val MIGRATION_1_2_SQL: String =
    "CREATE INDEX IF NOT EXISTS `idx_record_entries_type_end_start` " +
        "ON `record_entries` (`type_code`, `end_time_epoch_ms`, `start_time_epoch_ms`)"

/**
 * Explicit non-destructive `health_cache.db` v1 -> v2 migration adding the composite
 * `(type_code, end_time_epoch_ms, start_time_epoch_ms)` index for `findOverlappingByType`
 * using SQLite <=3.22-safe DDL.
 */
val MIGRATION_1_2: Migration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(MIGRATION_1_2_SQL)
    }

    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(MIGRATION_1_2_SQL)
    }
}

fun buildHealthCacheDatabase(context: Context): HealthCacheDatabase =
    Room.databaseBuilder(
        context.applicationContext,
        HealthCacheDatabase::class.java,
        HealthCacheDatabase.DATABASE_NAME,
    ).addMigrations(MIGRATION_1_2).build()

fun HealthCacheDatabase.asTransactionRunner(): CacheTransactionRunner =
    object : CacheTransactionRunner {
        override suspend fun <T> runInTransaction(block: suspend () -> T): T =
            this@asTransactionRunner.withTransaction(block)
    }
