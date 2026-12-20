package io.github.dasavarambharadwaj.healthplusplus.features.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedRecordRow
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId

data class WorkoutSegmentUi(
    val index: Int,
    val timeRange: String,
    val duration: String,
    val detail: String,
)

data class WorkoutLapUi(
    val index: Int,
    val timeRange: String,
    val duration: String,
    val distance: String?,
)

data class WorkoutDetailUiModel(
    val recordId: String,
    val title: String,
    val startLabel: String,
    val endLabel: String,
    val duration: String,
    val distance: String?,
    val exerciseTypeCode: Int,
    val notes: String?,
    val segments: List<WorkoutSegmentUi>,
    val laps: List<WorkoutLapUi>,
    val provenance: List<TodayProvenance>,
    val rawLines: List<String>,
)

sealed interface WorkoutDetailUiState {
    data object Loading : WorkoutDetailUiState
    data class Loaded(val workout: WorkoutDetailUiModel) : WorkoutDetailUiState
    data class PermissionBlocked(val message: String) : WorkoutDetailUiState
    data object NotFound : WorkoutDetailUiState
}

/**
 * Reads one cached exercise session by ID for the basic `WorkoutDetail` route (`E03-REQ-10`).
 * Gates reads on `PermissionStateRepository` so revoked Exercise permissions do not expose
 * cached rows (`INV-4`), and shows a calm not-found state for invalid/unsynced IDs.
 */
class WorkoutDetailViewModel(
    private val recordId: String,
    private val healthCacheRepository: HealthCacheRepository,
    private val permissionStateRepository: PermissionStateRepository,
    private val dispatchers: DispatcherProvider,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    private val refreshTick = MutableStateFlow(0L)
    private val _uiState = MutableStateFlow<WorkoutDetailUiState>(WorkoutDetailUiState.Loading)
    val uiState: StateFlow<WorkoutDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                refreshTick,
                permissionStateRepository.observeSnapshots(),
            ) { _, snapshots -> snapshots }
                .collectLatest { snapshots ->
                    _uiState.value = WorkoutDetailUiState.Loading
                    _uiState.value = withContext(dispatchers.io) {
                        loadRecord(snapshots)
                    }
                }
        }
    }

    fun retry() {
        refreshTick.value += 1L
    }

    private suspend fun loadRecord(
        snapshots: List<io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionSnapshot>,
    ): WorkoutDetailUiState {
        val exercisePermission = snapshots.firstOrNull {
            it.permissionName == RecordTypeCode.EXERCISE_SESSION.permissionName
        }?.state
        when (exercisePermission) {
            HealthPermissionState.DENIED -> {
                return WorkoutDetailUiState.PermissionBlocked(
                    TodayDataLoader.PERMISSION_DENIED_MESSAGE,
                )
            }

            HealthPermissionState.UNAVAILABLE -> {
                return WorkoutDetailUiState.PermissionBlocked(
                    TodayDataLoader.PERMISSION_UNAVAILABLE_MESSAGE,
                )
            }

            else -> Unit
        }
        val row = runCatching { healthCacheRepository.getRecordById(recordId) }.getOrNull()
            ?: return WorkoutDetailUiState.NotFound
        if (row.typeCode != RecordTypeCode.EXERCISE_SESSION.code) {
            return WorkoutDetailUiState.NotFound
        }
        val payload = try {
            RecordPayloadCodec.decode(ExerciseSessionPayload.serializer(), row.payloadJson)
        } catch (_: Exception) {
            return WorkoutDetailUiState.NotFound
        }
        return WorkoutDetailUiState.Loaded(buildModel(row, payload))
    }

    private fun buildModel(
        row: CachedRecordRow,
        payload: ExerciseSessionPayload,
    ): WorkoutDetailUiModel {
        val durationMs = (row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L)
        val lapsMeters = payload.laps.mapNotNull { it.lengthMeters }.filter { it > 0.0 }.sum()
        val distance = lapsMeters.takeIf { it > 0.0 }?.let(::formatDistanceCompact)
        val title = payload.title?.takeIf { it.isNotBlank() } ?: "Workout"
        val provenance = listOf(
            TodayProvenance(
                dataOriginPackage = row.dataOriginPackage,
                deviceManufacturer = row.deviceManufacturer,
                deviceModel = row.deviceModel,
                recordingMethod = row.recordingMethod,
            ),
        )
        val segments = payload.segments.mapIndexed { index, segment ->
            val segmentMs = (segment.endTimeEpochMs - segment.startTimeEpochMs).coerceAtLeast(0L)
            val details = buildList {
                add("Type code: ${segment.segmentType}")
                if (segment.repetitions > 0) add("Repetitions: ${segment.repetitions}")
                segment.weightKilograms?.let { add("Weight: ${formatQuantity(it, "kg")}") }
                segment.setIndex?.let { add("Set: $it") }
                segment.rateOfPerceivedExertion?.let { add("RPE: ${formatRawNumber(it.toDouble())}") }
            }.joinToString(" · ")
            WorkoutSegmentUi(
                index = index + 1,
                timeRange = "${formatTimeOfDay(segment.startTimeEpochMs, zoneId)}–" +
                    formatTimeOfDay(segment.endTimeEpochMs, zoneId),
                duration = formatExerciseDuration(segmentMs),
                detail = details,
            )
        }
        val laps = payload.laps.mapIndexed { index, lap ->
            val lapMs = (lap.endTimeEpochMs - lap.startTimeEpochMs).coerceAtLeast(0L)
            WorkoutLapUi(
                index = index + 1,
                timeRange = "${formatTimeOfDay(lap.startTimeEpochMs, zoneId)}–" +
                    formatTimeOfDay(lap.endTimeEpochMs, zoneId),
                duration = formatExerciseDuration(lapMs),
                distance = lap.lengthMeters?.takeIf { it > 0.0 }?.let(::formatDistanceCompact),
            )
        }
        val startLabel = formatDateTime(row.startTimeEpochMs, zoneId)
        val endLabel = formatDateTime(row.endTimeEpochMs, zoneId)
        val duration = formatExerciseDuration(durationMs)
        val rawLines = buildList {
            add("Start: $startLabel")
            add("End: $endLabel")
            add("Duration: $duration")
            add("Exercise type code: ${payload.exerciseType}")
            if (distance != null) add("Lap distance: $distance")
            add("Segments: ${segments.size}")
            add("Laps: ${laps.size}")
            payload.notes?.takeIf { it.isNotBlank() }?.let { add("Notes: $it") }
            provenance.forEach { add("Source: ${it.summary}") }
        }
        return WorkoutDetailUiModel(
            recordId = row.recordId,
            title = title,
            startLabel = startLabel,
            endLabel = endLabel,
            duration = duration,
            distance = distance,
            exerciseTypeCode = payload.exerciseType,
            notes = payload.notes?.takeIf { it.isNotBlank() },
            segments = segments,
            laps = laps,
            provenance = provenance,
            rawLines = rawLines,
        )
    }

    companion object {
        fun factory(
            recordId: String,
            healthCacheRepository: HealthCacheRepository,
            permissionStateRepository: PermissionStateRepository,
            dispatchers: DispatcherProvider,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                WorkoutDetailViewModel(
                    recordId = recordId,
                    healthCacheRepository = healthCacheRepository,
                    permissionStateRepository = permissionStateRepository,
                    dispatchers = dispatchers,
                    zoneId = zoneId,
                ) as T
        }
    }
}
