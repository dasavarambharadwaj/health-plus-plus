package io.github.dasavarambharadwaj.healthplusplus.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.dasavarambharadwaj.healthplusplus.HealthPlusPlusApp
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncReason
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncRunResult
import io.github.dasavarambharadwaj.healthplusplus.widgets.updateAllHealthWidgets

/**
 * Plain `CoroutineWorker` executing read-only Health Connect delta sync (`AD-7`, `E01-REQ-10`).
 * Never uses `setForeground` or expedited flags.
 */
class HealthSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? HealthPlusPlusApp ?: return Result.failure()
        val container = app.container
        container.ensureDatabasesInitialized()
        container.healthConnectGuard.ensureLoaded()

        val rawReason = inputData.getString(KEY_SYNC_REASON)
        val reason = SyncReason.entries.firstOrNull { it.name == rawReason }
            ?: SyncReason.PERIODIC_BACKGROUND

        return when (
            container.deltaSyncEngine.runSync(
                reason = reason,
                isForeground = container.isAppInForeground(),
            )
        ) {
            is SyncRunResult.Completed -> {
                updateAllHealthWidgets(applicationContext)
                Result.success()
            }
            is SyncRunResult.SkippedBackgroundRestricted,
            is SyncRunResult.SkippedUnavailable,
            -> Result.success()
            is SyncRunResult.RateLimited ->
                if (reason == SyncReason.PERIODIC_BACKGROUND) Result.success() else Result.retry()
        }
    }

    companion object {
        const val KEY_SYNC_REASON = "sync_reason"
    }
}
