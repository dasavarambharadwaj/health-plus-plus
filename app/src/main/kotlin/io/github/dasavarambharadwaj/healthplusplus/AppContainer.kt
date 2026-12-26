package io.github.dasavarambharadwaj.healthplusplus

import android.content.Context
import android.util.Log
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HealthCacheDatabase
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.asTransactionRunner
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.buildHealthCacheDatabase
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthConnectGuard
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionGateway
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.createHealthPermissionGateway
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DefaultDispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.AppStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.AppStateSyncStore
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.MutableSyncChangeNotifier
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoomAppStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoomHealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoomPermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoomRuSatedCheckInRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RuSatedCheckInRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncChangeNotifier
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncTrigger
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.AppStateDatabase
import io.github.dasavarambharadwaj.healthplusplus.healthdata.state.buildAppStateDatabase
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.AggregateCacheCoordinator
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.DeltaSyncEngine
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.HeartRateMinuteRollup
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncConfig
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncDataSource
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.createHealthConnectSyncDataSource
import io.github.dasavarambharadwaj.healthplusplus.sync.WorkManagerSyncTrigger
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

/**
 * Manual dependency container (`AD-4`) keeping separate `health_cache.db` and `app_state.db`
 * instances, one process-wide [HealthConnectGuard] (`AD-7`), the read-only [DeltaSyncEngine],
 * and [WorkManagerSyncTrigger] (`E01-REQ-16`).
 */
class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext
    private val startedActivityCount = AtomicInteger(0)

    val dispatchers: DispatcherProvider = DefaultDispatcherProvider()

    val syncConfig: SyncConfig = SyncConfig()

    val healthCacheDatabase: HealthCacheDatabase by lazy {
        buildHealthCacheDatabase(appContext)
    }

    val appStateDatabase: AppStateDatabase by lazy {
        buildAppStateDatabase(appContext)
    }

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

    val ruSatedCheckInRepository: RuSatedCheckInRepository by lazy {
        RoomRuSatedCheckInRepository(
            dao = appStateDatabase.ruSatedCheckInDao(),
            dispatchers = dispatchers,
        )
    }

    val appStateSyncStore: AppStateSyncStore by lazy {
        AppStateSyncStore(appStateRepository = appStateRepository)
    }

    private val privacySafeLogger: (String) -> Unit = { message ->
        Log.i(LOG_TAG, message)
    }

    val healthConnectGuard: HealthConnectGuard by lazy {
        HealthConnectGuard(
            maxConcurrency = syncConfig.maxConcurrency,
            minCallSpacingMs = syncConfig.minCallSpacingMs,
            backoffScheduleMs = syncConfig.backoffScheduleMs,
            stateStore = appStateSyncStore,
            logger = privacySafeLogger,
        )
    }

    val healthPermissionGateway: HealthPermissionGateway by lazy {
        createHealthPermissionGateway(
            context = appContext,
            dispatchers = dispatchers,
            guard = healthConnectGuard,
        )
    }

    private val syncDataSource: SyncDataSource by lazy {
        createHealthConnectSyncDataSource(
            context = appContext,
            permissionGateway = healthPermissionGateway,
            guard = healthConnectGuard,
            dispatchers = dispatchers,
        )
    }

    private val mutableSyncChangeNotifier = MutableSyncChangeNotifier()
    val syncChangeNotifier: SyncChangeNotifier = mutableSyncChangeNotifier

    val deltaSyncEngine: DeltaSyncEngine by lazy {
        DeltaSyncEngine(
            dataSource = syncDataSource,
            recordEntryDao = healthCacheDatabase.recordEntryDao(),
            typeStateDao = healthCacheDatabase.typeStateDao(),
            changeTokenDao = healthCacheDatabase.changeTokenDao(),
            transactionRunner = healthCacheDatabase.asTransactionRunner(),
            heartRateMinuteRollup = HeartRateMinuteRollup(
                recordEntryDao = healthCacheDatabase.recordEntryDao(),
                heartRateMinuteDao = healthCacheDatabase.heartRateMinuteDao(),
            ),
            aggregateCacheCoordinator = AggregateCacheCoordinator(
                aggregateBucketDao = healthCacheDatabase.aggregateBucketDao(),
                dataSource = syncDataSource,
                config = syncConfig,
            ),
            syncStateStore = appStateSyncStore,
            guardSnapshotProvider = { healthConnectGuard.snapshot.value },
            permissionStateRepository = permissionStateRepository,
            changeNotifier = mutableSyncChangeNotifier,
            config = syncConfig,
            logger = privacySafeLogger,
        )
    }

    val workManagerSyncTrigger: WorkManagerSyncTrigger by lazy {
        WorkManagerSyncTrigger(
            context = appContext,
            config = syncConfig,
        )
    }

    val syncTrigger: SyncTrigger
        get() = workManagerSyncTrigger

    fun onActivityStarted() {
        startedActivityCount.incrementAndGet()
    }

    fun onActivityStopped() {
        startedActivityCount.updateAndGet { current -> (current - 1).coerceAtLeast(0) }
    }

    fun isAppInForeground(): Boolean = startedActivityCount.get() > 0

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

    companion object {
        const val LOG_TAG = "healthplusplus"
    }
}
