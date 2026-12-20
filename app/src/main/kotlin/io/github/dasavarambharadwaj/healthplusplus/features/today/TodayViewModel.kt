package io.github.dasavarambharadwaj.healthplusplus.features.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.AppStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PinnedSlot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncChangeNotifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId

/**
 * State holder for `Today` (`E03-REQ-03`, `E03-REQ-04`, `E03-REQ-05b`, `E03-REQ-06`).
 * Persists pin ordering in `app_state.db` (`pinned_slots`) and consumes routine targets through
 * [TodayTrackRoutineConsumer]. Never computes derived readiness or sleep scores (`INV-3`).
 */
class TodayViewModel(
    private val healthCacheRepository: HealthCacheRepository,
    private val permissionStateRepository: PermissionStateRepository,
    private val appStateRepository: AppStateRepository,
    private val dispatchers: DispatcherProvider,
    private val syncChangeNotifier: SyncChangeNotifier? = null,
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) : ViewModel(), TodayTrackRoutineConsumer {

    private data class PersistRequest(
        val id: Long,
        val keys: List<String>,
    )

    private val loader = TodayDataLoader(
        healthCacheRepository = healthCacheRepository,
        permissionStateRepository = permissionStateRepository,
        clockEpochMs = clockEpochMs,
        defaultZoneId = zoneId,
    )

    private val pinnedKeys = MutableStateFlow(TodayMetricCatalog.defaultPinnedKeys)
    private val routineTargets = MutableStateFlow<List<TodayTrackRoutineTarget>>(emptyList())
    private val isEditing = MutableStateFlow(false)
    private val refreshTick = MutableStateFlow(0L)
    private val loadedSnapshot = MutableStateFlow<TodaySnapshot?>(null)
    private val loading = MutableStateFlow(true)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val persistChannel = Channel<PersistRequest>(capacity = Channel.CONFLATED)
    private val persistLock = Any()
    private var latestWriteId = 0L
    private var completedWriteId = 0L
    private var latestWrittenKeys: List<String>? = null
    private val staleWriteSnapshots = mutableSetOf<List<String>>()

    private data class BaseUiState(
        val pinnedKeys: List<String>,
        val routineTargets: List<TodayTrackRoutineTarget>,
        val snapshot: TodaySnapshot?,
        val isLoading: Boolean,
        val errorMessage: String?,
    )

    private val baseUiState = combine(
        pinnedKeys,
        routineTargets,
        loadedSnapshot,
        loading,
        errorMessage,
    ) { keys, routines, snapshot, isLoading, error ->
        BaseUiState(
            pinnedKeys = keys,
            routineTargets = routines,
            snapshot = snapshot,
            isLoading = isLoading,
            errorMessage = error,
        )
    }

    val uiState: StateFlow<TodayUiState> = combine(baseUiState, isEditing) { base, editing ->
        val metricsByKey = base.snapshot?.metrics?.associateBy { it.key }.orEmpty()
        val pages = base.pinnedKeys.chunked(TodayMetricCatalog.SLOTS_PER_PAGE).map { pageKeys ->
            pageKeys.mapNotNull { key ->
                metricsByKey[key] ?: loadingMetricValue(key)
            }
        }
        TodayUiState(
            dateLabel = base.snapshot?.dateLabel.orEmpty(),
            pages = pages,
            pinnedKeys = base.pinnedKeys,
            allPinnedCount = base.pinnedKeys.size,
            isEditing = editing,
            pickerPool = TodayMetricCatalog.definitions,
            trackRows = base.snapshot?.trackRows.orEmpty(),
            isLoading = base.isLoading && base.snapshot == null,
            errorMessage = base.errorMessage,
            minPinnedCount = TodayMetricCatalog.MIN_PINNED_COUNT,
            routineTargets = base.routineTargets,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = TodayUiState(),
    )

    init {
        viewModelScope.launch {
            for (request in persistChannel) {
                val slots = request.keys.mapIndexed { index, key ->
                    PinnedSlot(
                        slotIndex = index,
                        metricKey = key,
                        pageIndex = TodayMetricCatalog.pageIndexForSlot(index),
                    )
                }
                try {
                    withContext(dispatchers.io) {
                        appStateRepository.replacePinnedSlots(slots, clockEpochMs())
                    }
                } finally {
                    synchronized(persistLock) {
                        if (request.id >= completedWriteId) {
                            completedWriteId = request.id
                        }
                        if (request.id == latestWriteId) {
                            latestWrittenKeys = request.keys
                        } else {
                            staleWriteSnapshots.add(request.keys)
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            appStateRepository.observePinnedSlots().collect { slots ->
                if (slots.isEmpty()) return@collect
                val orderedKeys = slots
                    .sortedWith(compareBy<PinnedSlot> { it.pageIndex }.thenBy { it.slotIndex })
                    .map { it.metricKey }
                val normalized = TodayMetricCatalog.normalizedPinnedKeys(orderedKeys)
                val shouldApply = synchronized(persistLock) {
                    when {
                        completedWriteId < latestWriteId -> false
                        normalized == latestWrittenKeys -> {
                            staleWriteSnapshots.clear()
                            latestWrittenKeys = null
                            false
                        }
                        normalized in staleWriteSnapshots -> {
                            staleWriteSnapshots.remove(normalized)
                            false
                        }
                        else -> {
                            staleWriteSnapshots.clear()
                            latestWrittenKeys = null
                            true
                        }
                    }
                }
                if (shouldApply && pinnedKeys.value != normalized) {
                    pinnedKeys.value = normalized
                }
            }
        }
        viewModelScope.launch {
            appStateRepository.observeRoutineTargets().collect { targets ->
                onRoutineTargets(targets.map { it.toTodayTrackRoutineTarget() })
            }
        }
        syncChangeNotifier?.let { notifier ->
            viewModelScope.launch {
                notifier.changes.collect {
                    refresh()
                }
            }
        }
        viewModelScope.launch {
            combine(
                pinnedKeys,
                routineTargets,
                refreshTick,
                permissionStateRepository.observeSnapshots(),
            ) { keys, routines, _, _ -> keys to routines }
                .collectLatest { (keys, routines) ->
                    loadSnapshot(keys, routines)
                }
        }
    }

    fun toggleEditMode() {
        isEditing.value = !isEditing.value
    }

    fun setEditMode(enabled: Boolean) {
        isEditing.value = enabled
    }

    fun togglePinned(metricKey: String) {
        if (TodayMetricCatalog.definition(metricKey) == null) return
        val current = pinnedKeys.value
        val next = if (metricKey in current) {
            if (current.size <= TodayMetricCatalog.MIN_PINNED_COUNT) return
            current.filterNot { it == metricKey }
        } else {
            current + metricKey
        }
        if (next == current) return
        val writeId = synchronized(persistLock) {
            staleWriteSnapshots.add(current)
            staleWriteSnapshots.remove(next)
            latestWriteId += 1L
            latestWriteId
        }
        pinnedKeys.value = next
        persistChannel.trySend(PersistRequest(id = writeId, keys = next))
    }

    fun refresh() {
        refreshTick.value += 1L
    }

    override fun onRoutineTargets(targets: List<TodayTrackRoutineTarget>) {
        if (routineTargets.value != targets) {
            routineTargets.value = targets
        }
    }

    private suspend fun loadSnapshot(
        keys: List<String>,
        routines: List<TodayTrackRoutineTarget>,
    ) {
        loading.value = true
        try {
            val snapshot = withContext(dispatchers.default) {
                loader.loadToday(
                    pinnedKeys = keys,
                    routineTargets = routines.map { it.toRoutineTarget() },
                    nowEpochMs = clockEpochMs(),
                    zoneId = zoneId,
                )
            }
            loadedSnapshot.value = snapshot
            errorMessage.value = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            errorMessage.value = "Could not load Today data from the local cache."
        } finally {
            loading.value = false
        }
    }

    private fun loadingMetricValue(key: String): TodayMetricValue? {
        val definition = TodayMetricCatalog.definition(key) ?: return null
        return TodayMetricValue(
            definition = definition,
            primaryText = null,
            dataState = TodayMetricDataState.MISSING_DATA,
            statusMessage = "Loading cached data…",
        )
    }

    companion object {
        fun factory(
            healthCacheRepository: HealthCacheRepository,
            permissionStateRepository: PermissionStateRepository,
            appStateRepository: AppStateRepository,
            dispatchers: DispatcherProvider,
            syncChangeNotifier: SyncChangeNotifier? = null,
            clockEpochMs: () -> Long = System::currentTimeMillis,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                TodayViewModel(
                    healthCacheRepository = healthCacheRepository,
                    permissionStateRepository = permissionStateRepository,
                    appStateRepository = appStateRepository,
                    dispatchers = dispatchers,
                    syncChangeNotifier = syncChangeNotifier,
                    clockEpochMs = clockEpochMs,
                    zoneId = zoneId,
                ) as T
        }
    }
}
