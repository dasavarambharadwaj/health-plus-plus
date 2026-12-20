package io.github.dasavarambharadwaj.healthplusplus

import android.content.Context
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HealthCacheDatabase
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.buildHealthCacheDatabase
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionGateway
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.createHealthPermissionGateway
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DefaultDispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.AppStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.MutableSyncChangeNotifier
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.NoOpSyncTrigger
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoomAppStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoomHealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoomPermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncChangeNotifier
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncTrigger
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.AppStateDatabase
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.buildAppStateDatabase
import kotlinx.coroutines.withContext

/**
 * Manual dependency container (`AD-4`) keeping separate `health_cache.db` and `app_state.db`
 * instances and wiring the S1 `NoOpSyncTrigger` stub (swapped by S2's WorkManager sync engine).
 */
class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext

    val dispatchers: DispatcherProvider = DefaultDispatcherProvider()

    val healthCacheDatabase: HealthCacheDatabase by lazy {
        buildHealthCacheDatabase(appContext)
    }

    val appStateDatabase: AppStateDatabase by lazy {
        buildAppStateDatabase(appContext)
    }

    val healthPermissionGateway: HealthPermissionGateway by lazy {
        createHealthPermissionGateway(appContext, dispatchers)
    }

    @Suppress("unused") // Wired by downstream sync and feature screens.
    val healthCacheRepository: HealthCacheRepository by lazy {
        RoomHealthCacheRepository(
            recordEntryDao = healthCacheDatabase.recordEntryDao(),
            typeStateDao = healthCacheDatabase.typeStateDao(),
            aggregateBucketDao = healthCacheDatabase.aggregateBucketDao(),
            heartRateMinuteDao = healthCacheDatabase.heartRateMinuteDao(),
            dispatchers = dispatchers,
        )
    }

    val appStateRepository: AppStateRepository by lazy {
        RoomAppStateRepository(
            userSettingDao = appStateDatabase.userSettingDao(),
            pinnedSlotDao = appStateDatabase.pinnedSlotDao(),
            routineTargetDao = appStateDatabase.routineTargetDao(),
            insightOutputDao = appStateDatabase.insightOutputDao(),
            dispatchers = dispatchers,
        )
    }

    val permissionStateRepository: PermissionStateRepository by lazy {
        RoomPermissionStateRepository(
            permissionSnapshotDao = appStateDatabase.permissionSnapshotDao(),
            dispatchers = dispatchers,
        )
    }

    private val mutableSyncChangeNotifier = MutableSyncChangeNotifier()
    @Suppress("unused") // Observed by downstream sync and feature screens.
    val syncChangeNotifier: SyncChangeNotifier = mutableSyncChangeNotifier

    val syncTrigger: SyncTrigger = NoOpSyncTrigger()

    /**
     * Ensures both separate SQLite database files (`health_cache.db` and `app_state.db`) are
     * initialized on the IO dispatcher (`E01-REQ-06b`, zero `runBlocking`).
     */
    suspend fun ensureDatabasesInitialized() {
        withContext(dispatchers.io) {
            healthCacheDatabase.openHelper.writableDatabase
            appStateDatabase.openHelper.writableDatabase
        }
    }
}
