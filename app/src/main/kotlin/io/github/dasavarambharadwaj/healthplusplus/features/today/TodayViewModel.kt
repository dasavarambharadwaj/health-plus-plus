package io.github.dasavarambharadwaj.healthplusplus.features.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.dasavarambharadwaj.healthplusplus.features.common.SourceFilterPreference
import io.github.dasavarambharadwaj.healthplusplus.features.common.observeSourceFilterPreference
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.AppStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * State holder for `Today` (`E03-REQ-03`, `E03-REQ-04`, `E03-REQ-05b`, `E03-REQ-06`).
 * Persists the 4x6 `metric box small` / `metric box large` layout in `app_state.db`
 * (`pinned_slots`) via [FocusGridCatalog.encodeToPinnedSlots] without needing a DB migration.
 * Never computes derived readiness or sleep scores (`INV-3`).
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
        val layout: List<FocusBoxPlacement>,
    )

    private val loader = TodayDataLoader(
        healthCacheRepository = healthCacheRepository,
        permissionStateRepository = permissionStateRepository,
        clockEpochMs = clockEpochMs,
        defaultZoneId = zoneId,
    )

    private val allCatalogKeys = TodayMetricCatalog.allDefinitions
        .filterNot { it.key in TodayMetricCatalog.scoreKeys }
        .map { it.key }
    private val selectedDate = MutableStateFlow<LocalDate?>(null)
    private val focusLayout = MutableStateFlow(FocusGridCatalog.defaultLayout())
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
    private var latestWrittenLayout: List<FocusBoxPlacement>? = null
    private val staleWriteSnapshots = mutableSetOf<List<FocusBoxPlacement>>()

    private data class BaseUiState(
        val layout: List<FocusBoxPlacement>,
        val routineTargets: List<TodayTrackRoutineTarget>,
        val snapshot: TodaySnapshot?,
        val isLoading: Boolean,
        val errorMessage: String?,
    )

    private val baseUiState = combine(
        focusLayout,
        routineTargets,
        loadedSnapshot,
        loading,
        errorMessage,
    ) { layout, routines, snapshot, isLoading, error ->
        BaseUiState(
            layout = layout,
            routineTargets = routines,
            snapshot = snapshot,
            isLoading = isLoading,
            errorMessage = error,
        )
    }

    val uiState: StateFlow<TodayUiState> = combine(baseUiState, isEditing) { base, editing ->
        val rawByKey = base.snapshot?.metrics?.associateBy { it.key }.orEmpty()
        val metricsByKey = allCatalogKeys.mapNotNull { key ->
            rawByKey[key] ?: loadingMetricValue(key)
        }.associateBy { it.key }
        val pinnedSmallKeys = base.layout
            .filter { it.kind == FocusBoxKind.SMALL }
            .map { it.metricKey }
            .distinct()
        val pages = base.layout
            .groupBy { it.page }
            .toSortedMap()
            .values
            .map { pageBoxes -> pageBoxes.mapNotNull { metricsByKey[it.metricKey] } }
        TodayUiState(
            dateLabel = base.snapshot?.dateLabel.orEmpty(),
            selectedDateIso = base.snapshot?.localDateIso.orEmpty(),
            isViewingToday = base.snapshot?.isViewingToday ?: true,
            dateRibbon = base.snapshot?.dateRibbon.orEmpty(),
            pages = pages,
            focusLayout = base.layout,
            metricsByKey = metricsByKey,
            pinnedKeys = pinnedSmallKeys,
            allPinnedCount = base.layout.size,
            isEditing = editing,
            pickerPool = TodayMetricCatalog.allDefinitions,
            trackRows = base.snapshot?.trackRows.orEmpty(),
            isLoading = base.isLoading && base.snapshot == null,
            errorMessage = base.errorMessage,
            minPinnedCount = 1,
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
                val slots = FocusGridCatalog.encodeToPinnedSlots(request.layout)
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
                            latestWrittenLayout = request.layout
                        } else {
                            staleWriteSnapshots.add(request.layout)
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            appStateRepository.observePinnedSlots().collect { slots ->
                if (slots.isEmpty()) return@collect
                val decoded = FocusGridCatalog.decodeFromPinnedSlots(slots)
                val shouldApply = synchronized(persistLock) {
                    when {
                        completedWriteId < latestWriteId -> false
                        decoded == latestWrittenLayout -> {
                            staleWriteSnapshots.clear()
                            latestWrittenLayout = null
                            false
                        }
                        decoded in staleWriteSnapshots -> {
                            staleWriteSnapshots.remove(decoded)
                            false
                        }
                        else -> {
                            staleWriteSnapshots.clear()
                            latestWrittenLayout = null
                            true
                        }
                    }
                }
                if (shouldApply && focusLayout.value != decoded) {
                    focusLayout.value = decoded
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
                routineTargets,
                refreshTick,
                permissionStateRepository.observeSnapshots(),
                selectedDate,
                appStateRepository.observeSourceFilterPreference(),
            ) { routines, _, _, date, sourceFilter -> Triple(routines, date, sourceFilter) }
                .collectLatest { (routines, date, sourceFilter) ->
                    loadSnapshot(routines, date, sourceFilter)
                }
        }
    }

    fun selectDate(dateIso: String) {
        val parsed = runCatching { LocalDate.parse(dateIso) }.getOrNull() ?: return
        val today = Instant.ofEpochMilli(clockEpochMs()).atZone(zoneId).toLocalDate()
        selectedDate.value = if (parsed == today) null else parsed
    }

    fun backToToday() {
        selectedDate.value = null
    }

    fun toggleEditMode() {
        isEditing.value = !isEditing.value
    }

    fun setEditMode(enabled: Boolean) {
        isEditing.value = enabled
    }

    /** Toggles a `metric box small` (1x2) inside the 4x6 grid. */
    fun togglePinned(metricKey: String) {
        if (TodayMetricCatalog.definition(metricKey) == null) return
        val id = FocusGridCatalog.smallIdFor(metricKey)
        toggleFocusBox(id = id, kind = FocusBoxKind.SMALL, metricKey = metricKey, preferredPage = 0)
    }

    /** Toggles any `metric box small` (1x2) or `metric box large` (3x2) with NO count limit. */
    fun toggleFocusBox(
        id: String,
        kind: FocusBoxKind,
        metricKey: String,
        preferredPage: Int = 0,
    ) {
        val current = focusLayout.value
        val next = if (current.any { it.id == id }) {
            if (current.size <= 1) return
            FocusGridCatalog.removeBox(current, id)
        } else {
            FocusGridCatalog.addBox(current, id, kind, metricKey, preferredPage = preferredPage)
        }
        applyLayout(next)
    }

    fun removeFocusBox(id: String) {
        val current = focusLayout.value
        if (current.size <= 1) return
        applyLayout(FocusGridCatalog.removeBox(current, id))
    }

    fun moveFocusBox(
        id: String,
        targetPage: Int,
        targetRow: Int,
        targetCol: Int,
    ) {
        applyLayout(FocusGridCatalog.moveBox(focusLayout.value, id, targetPage, targetRow, targetCol))
    }

    fun replaceFocusLayout(placements: List<FocusBoxPlacement>) {
        if (placements.isEmpty()) return
        applyLayout(placements)
    }

    private fun applyLayout(next: List<FocusBoxPlacement>) {
        val current = focusLayout.value
        if (next == current) return
        val writeId = synchronized(persistLock) {
            staleWriteSnapshots.add(current)
            staleWriteSnapshots.remove(next)
            latestWriteId += 1L
            latestWriteId
        }
        focusLayout.value = next
        persistChannel.trySend(PersistRequest(id = writeId, layout = next))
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
        routines: List<TodayTrackRoutineTarget>,
        date: LocalDate?,
        sourceFilter: SourceFilterPreference = SourceFilterPreference(),
    ) {
        loading.value = true
        try {
            val snapshot = withContext(dispatchers.default) {
                loader.loadToday(
                    pinnedKeys = allCatalogKeys,
                    routineTargets = routines.map { it.toRoutineTarget() },
                    nowEpochMs = clockEpochMs(),
                    zoneId = zoneId,
                    selectedDate = date,
                    sourceFilter = sourceFilter,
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
