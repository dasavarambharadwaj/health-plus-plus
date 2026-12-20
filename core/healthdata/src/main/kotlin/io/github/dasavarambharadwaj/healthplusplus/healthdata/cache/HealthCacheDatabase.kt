package io.github.dasavarambharadwaj.healthplusplus.healthdata.cache

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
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
    version = 1,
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

fun buildHealthCacheDatabase(context: Context): HealthCacheDatabase =
    Room.databaseBuilder(
        context.applicationContext,
        HealthCacheDatabase::class.java,
        HealthCacheDatabase.DATABASE_NAME,
    ).build()

fun HealthCacheDatabase.asTransactionRunner(): CacheTransactionRunner =
    object : CacheTransactionRunner {
        override suspend fun <T> runInTransaction(block: suspend () -> T): T =
            this@asTransactionRunner.withTransaction(block)
    }
