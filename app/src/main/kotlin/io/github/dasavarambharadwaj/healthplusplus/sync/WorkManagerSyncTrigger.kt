package io.github.dasavarambharadwaj.healthplusplus.sync

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncReason
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncTrigger
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncConfig
import java.util.concurrent.TimeUnit

/**
 * `WorkManager`-backed [SyncTrigger] scheduling plain one-shot and periodic local syncs with
 * zero network constraints (`INV-1`, `AD-7`, `E01-REQ-16`).
 */
class WorkManagerSyncTrigger(
    context: Context,
    private val config: SyncConfig = SyncConfig(),
) : SyncTrigger {
    private val appContext: Context = context.applicationContext

    fun schedulePeriodicSync() {
        val request = PeriodicWorkRequestBuilder<HealthSyncWorker>(
            repeatInterval = config.periodicIntervalMinutes,
            repeatIntervalTimeUnit = TimeUnit.MINUTES,
        )
            .setInputData(workDataOf(HealthSyncWorker.KEY_SYNC_REASON to SyncReason.PERIODIC_BACKGROUND.name))
            .build()

        WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    override suspend fun requestSync(reason: SyncReason) {
        val policy = if (reason == SyncReason.MANUAL_REFRESH) {
            ExistingWorkPolicy.REPLACE
        } else {
            ExistingWorkPolicy.KEEP
        }
        val request = OneTimeWorkRequestBuilder<HealthSyncWorker>()
            .setInputData(workDataOf(HealthSyncWorker.KEY_SYNC_REASON to reason.name))
            .build()

        WorkManager.getInstance(appContext).enqueueUniqueWork(
            ONE_SHOT_WORK_NAME,
            policy,
            request,
        )
    }

    companion object {
        const val PERIODIC_WORK_NAME = "health_periodic_sync"
        const val ONE_SHOT_WORK_NAME = "health_one_shot_sync"
    }
}
