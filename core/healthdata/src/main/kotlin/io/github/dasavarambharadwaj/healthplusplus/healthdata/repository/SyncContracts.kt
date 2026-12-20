package io.github.dasavarambharadwaj.healthplusplus.healthdata.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class SyncReason {
    ONBOARDING_COMPLETE,
    APP_OPEN,
    MANUAL_REFRESH,
    PERIODIC_BACKGROUND,
    WIDGET_REFRESH,
}

/**
 * Privacy-safe sync completion signal containing counts and metadata only (never health values,
 * timestamps, names, or record IDs).
 */
data class SyncChangeEvent(
    val reason: SyncReason,
    val updatedTypesCount: Int,
    val completedEpochMs: Long,
)

/**
 * Downstream sync trigger contract (`E01-REQ-16`).
 * Wired to [NoOpSyncTrigger] in S1; S2 swaps in the WorkManager delta sync engine without
 * changing `:app` boundaries.
 */
interface SyncTrigger {
    suspend fun requestSync(reason: SyncReason)
}

/**
 * Downstream change-notification stream (`E01-REQ-16`).
 */
interface SyncChangeNotifier {
    val changes: Flow<SyncChangeEvent>
}

class NoOpSyncTrigger : SyncTrigger {
    override suspend fun requestSync(reason: SyncReason) = Unit
}

class MutableSyncChangeNotifier : SyncChangeNotifier {
    private val _changes = MutableSharedFlow<SyncChangeEvent>(extraBufferCapacity = 16)
    override val changes: Flow<SyncChangeEvent> = _changes.asSharedFlow()

    fun emit(event: SyncChangeEvent) {
        _changes.tryEmit(event)
    }
}
