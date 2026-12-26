package io.github.dasavarambharadwaj.healthplusplus.features.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeSeriesLoader
import io.github.dasavarambharadwaj.healthplusplus.features.common.FriendlyLabels
import io.github.dasavarambharadwaj.healthplusplus.features.insights.LocalUserProfile
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.CyclingPedalingCadencePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseRouteStatus
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PowerPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsCadencePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedRecordRow
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionSnapshot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.ExtendedOpenScienceRules
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsightEvaluation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId
import kotlin.math.roundToInt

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

data class WorkoutRoutePointUi(
    val latitude: Double,
    val longitude: Double,
)

data class WorkoutHrZoneSummaryUi(
    val lightMin: Int,
    val moderateMin: Int,
    val vigorousMin: Int,
    val nearMaxMin: Int,
    val methodLabel: String,
    val avgBpm: Int,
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
    // Adaptive E08 sensor fields (rendered only when recorded!)
    val routePoints: List<WorkoutRoutePointUi> = emptyList(),
    val routeConsentRequired: Boolean = false,
    val srpeAu: Int? = null,
    val hrZoneSummary: WorkoutHrZoneSummaryUi? = null,
    val hrSeriesBpm: List<Double> = emptyList(),
    val avgPowerWatts: Int? = null,
    val avgCadence: Int? = null,
    val cadenceUnit: String = "spm",
    val cadenceSeries: List<Double> = emptyList(),
    // Epic 12: Banister TRIMP & 1-min post-workout HR recovery trend
    val banisterTrimp: Double? = null,
    val banisterTrimpLabel: String? = null,
    val hrRecovery1MinDropBpm: Int? = null,
    val hrRecoverySummary: String? = null,
)

sealed interface WorkoutDetailUiState {
    data object Loading : WorkoutDetailUiState
    data class Loaded(val workout: WorkoutDetailUiModel) : WorkoutDetailUiState
    data class PermissionBlocked(val message: String) : WorkoutDetailUiState
    data object NotFound : WorkoutDetailUiState
}

/**
 * Adaptive workout detail loader (`E03-REQ-10` + `E08`). Automatically detects which sensors
 * exist for each workout (GPS route, HR zones, power, cadence, strength segments, sRPE) so
 * every exercise type renders only relevant data (`INV-1` offline vector route, `INV-3`, `INV-4`).
 */
class WorkoutDetailViewModel(
    private val recordId: String,
    private val healthCacheRepository: HealthCacheRepository,
    private val permissionStateRepository: PermissionStateRepository,
    private val dispatchers: DispatcherProvider,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val userProfile: LocalUserProfile = LocalUserProfile(),
) : ViewModel() {

    private val refreshTick = MutableStateFlow(0L)
    private val _uiState = MutableStateFlow<WorkoutDetailUiState>(WorkoutDetailUiState.Loading)
    val uiState: StateFlow<WorkoutDetailUiState> = _uiState.asStateFlow()

    init {
        val relevantPermissions = setOf(
            RecordTypeCode.EXERCISE_SESSION.permissionName,
            RecordTypeCode.HEART_RATE.permissionName,
            RecordTypeCode.POWER.permissionName,
            RecordTypeCode.CYCLING_PEDALING_CADENCE.permissionName,
            RecordTypeCode.STEPS_CADENCE.permissionName,
        )
        viewModelScope.launch {
            combine(
                refreshTick,
                permissionStateRepository.observeSnapshots().distinctUntilChanged { old, new ->
                    old.filter { it.permissionName in relevantPermissions }.map { it.permissionName to it.state } ==
                        new.filter { it.permissionName in relevantPermissions }.map { it.permissionName to it.state }
                },
            ) { _, snapshots -> snapshots }
                .collectLatest { snapshots ->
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
        snapshots: List<PermissionSnapshot>,
    ): WorkoutDetailUiState {
        val exercisePermission = snapshots.firstOrNull {
            it.permissionName == RecordTypeCode.EXERCISE_SESSION.permissionName
        }?.state
        when (exercisePermission) {
            HealthPermissionState.DENIED -> {
                return WorkoutDetailUiState.PermissionBlocked(TodayDataLoader.PERMISSION_DENIED_MESSAGE)
            }
            HealthPermissionState.UNAVAILABLE -> {
                return WorkoutDetailUiState.PermissionBlocked(TodayDataLoader.PERMISSION_UNAVAILABLE_MESSAGE)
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

        // Gate every correlated sensor read on its own GRANTED permission (INV-4).
        val permMap = snapshots.associate { it.permissionName to it.state }
        fun sensorAllowed(type: RecordTypeCode): Boolean =
            permMap[type.permissionName] == HealthPermissionState.GRANTED || permMap.isEmpty()

        val hrRows = if (sensorAllowed(RecordTypeCode.HEART_RATE)) {
            runCatching {
                healthCacheRepository.getRecordsInRange(RecordTypeCode.HEART_RATE, row.startTimeEpochMs, row.endTimeEpochMs)
            }.getOrDefault(emptyList())
        } else emptyList()
        val hrSamples = hrRows.flatMap { r ->
            runCatching { RecordPayloadCodec.decode(HeartRatePayload.serializer(), r.payloadJson).samples }
                .getOrDefault(emptyList())
        }.sortedBy { it.timeEpochMs }
        val hrSeriesBpm = hrSamples.map { it.beatsPerMinute.toDouble() }
        val hrZoneSummary = if (hrSamples.isNotEmpty()) {
            val avg = hrSamples.map { it.beatsPerMinute }.average().roundToInt()
            val (hrMax, hrMaxSource) = TimeSeriesLoader.resolveHrMax(userProfile)
            val counts = IntArray(4)
            hrSamples.forEach { s ->
                counts[TimeSeriesLoader.zoneForBpm(s.beatsPerMinute.toInt(), hrMax)] += 1
            }
            val totalMin = ((row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(60_000L) / 60_000.0)
            val count = hrSamples.size.coerceAtLeast(1).toDouble()
            WorkoutHrZoneSummaryUi(
                lightMin = ((counts[0] / count) * totalMin).roundToInt(),
                moderateMin = ((counts[1] / count) * totalMin).roundToInt(),
                vigorousMin = ((counts[2] / count) * totalMin).roundToInt(),
                nearMaxMin = ((counts[3] / count) * totalMin).roundToInt(),
                methodLabel = hrMaxSource,
                avgBpm = avg,
            )
        } else null

        val powerRows = if (sensorAllowed(RecordTypeCode.POWER)) {
            runCatching {
                healthCacheRepository.getRecordsInRange(RecordTypeCode.POWER, row.startTimeEpochMs, row.endTimeEpochMs)
            }.getOrDefault(emptyList())
        } else emptyList()
        val powerVals = powerRows.flatMap { r ->
            runCatching { RecordPayloadCodec.decode(PowerPayload.serializer(), r.payloadJson).samples.map { it.watts } }
                .getOrDefault(emptyList())
        }
        val avgPower = powerVals.takeIf { it.isNotEmpty() }?.average()?.roundToInt()

        val cycleCadRows = if (sensorAllowed(RecordTypeCode.CYCLING_PEDALING_CADENCE)) {
            runCatching {
                healthCacheRepository.getRecordsInRange(RecordTypeCode.CYCLING_PEDALING_CADENCE, row.startTimeEpochMs, row.endTimeEpochMs)
            }.getOrDefault(emptyList())
        } else emptyList()
        val cycleCad = cycleCadRows.flatMap { r ->
            runCatching { RecordPayloadCodec.decode(CyclingPedalingCadencePayload.serializer(), r.payloadJson).samples.map { it.revolutionsPerMinute } }
                .getOrDefault(emptyList())
        }
        val stepCadRows = if (cycleCad.isEmpty() && sensorAllowed(RecordTypeCode.STEPS_CADENCE)) {
            runCatching {
                healthCacheRepository.getRecordsInRange(RecordTypeCode.STEPS_CADENCE, row.startTimeEpochMs, row.endTimeEpochMs)
            }.getOrDefault(emptyList())
        } else emptyList()
        val stepCad = stepCadRows.flatMap { r ->
            runCatching { RecordPayloadCodec.decode(StepsCadencePayload.serializer(), r.payloadJson).samples.map { it.rate } }
                .getOrDefault(emptyList())
        }
        val cadenceSeries = if (cycleCad.isNotEmpty()) cycleCad else stepCad
        val cadenceUnit = if (cycleCad.isNotEmpty()) "rpm" else "spm"
        val avgCadence = cadenceSeries.takeIf { it.isNotEmpty() }?.average()?.roundToInt()

        // Epic 12: Banister TRIMP (bookkeeping only) & 1-min post-workout HR recovery trend
        val latestRhr = if (sensorAllowed(RecordTypeCode.RESTING_HEART_RATE)) {
            runCatching {
                healthCacheRepository.getRecentRecords(RecordTypeCode.RESTING_HEART_RATE, 1)
                    .firstOrNull()
                    ?.let { r ->
                        RecordPayloadCodec.decode(
                            io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RestingHeartRatePayload.serializer(),
                            r.payloadJson,
                        ).beatsPerMinute.toDouble()
                    }
            }.getOrNull()
        } else null
        val (resolvedHrMax, _) = TimeSeriesLoader.resolveHrMax(userProfile)
        val trimpResult = if (hrSamples.size >= 2 && latestRhr != null && resolvedHrMax > latestRhr) {
            val segments = hrSamples.zipWithNext { a, b ->
                val dtMin = ((b.timeEpochMs - a.timeEpochMs).coerceIn(1_000L, 120_000L)) / 60_000.0
                ExtendedOpenScienceRules.HrDurationSegment(dtMin, a.beatsPerMinute.toDouble())
            }
            ExtendedOpenScienceRules.evaluateBanisterTrimp(
                ExtendedOpenScienceRules.BanisterTrimpInput(
                    workoutId = row.recordId,
                    segments = segments,
                    hrRestBpm = latestRhr,
                    hrMaxBpm = resolvedHrMax.toDouble(),
                    biologicalSex = userProfile.biologicalSex,
                ),
            ) as? InsightEvaluation.Computed
        } else null

        val postHrRows = if (sensorAllowed(RecordTypeCode.HEART_RATE)) {
            runCatching {
                healthCacheRepository.getRecordsInRange(
                    RecordTypeCode.HEART_RATE,
                    row.endTimeEpochMs,
                    row.endTimeEpochMs + 120_000L,
                )
            }.getOrDefault(emptyList())
        } else emptyList()
        val postHrPoints = postHrRows.flatMap { r ->
            runCatching { RecordPayloadCodec.decode(HeartRatePayload.serializer(), r.payloadJson).samples }
                .getOrDefault(emptyList())
        }.map { ExtendedOpenScienceRules.HrSamplePoint(it.timeEpochMs, it.beatsPerMinute.toDouble()) }
        val peakBpm = hrSeriesBpm.maxOrNull()
        val hrrEval = ExtendedOpenScienceRules.evaluateHrRecovery1Min(
            ExtendedOpenScienceRules.HrRecoveryInput(
                workoutId = row.recordId,
                endEpochMs = row.endTimeEpochMs,
                peakBpm = peakBpm,
                postWorkoutSamples = postHrPoints,
            ),
        )
        val hrrDrop = (hrrEval as? InsightEvaluation.Computed)?.payload?.dropBpm?.roundToInt()
        val hrrSummary = when (hrrEval) {
            is InsightEvaluation.Computed -> hrrEval.result.summaryText
            is InsightEvaluation.InsufficientData -> hrrEval.detail
        }

        return WorkoutDetailUiState.Loaded(
            buildModel(
                row = row,
                payload = payload,
                hrZoneSummary = hrZoneSummary,
                hrSeriesBpm = hrSeriesBpm,
                avgPower = avgPower,
                avgCadence = avgCadence,
                cadenceUnit = cadenceUnit,
                cadenceSeries = cadenceSeries,
                banisterTrimp = trimpResult?.payload?.trimp,
                banisterTrimpLabel = trimpResult?.payload?.constantsLabel,
                hrRecovery1MinDropBpm = hrrDrop,
                hrRecoverySummary = hrrSummary,
            ),
        )
    }

    private fun buildModel(
        row: CachedRecordRow,
        payload: ExerciseSessionPayload,
        hrZoneSummary: WorkoutHrZoneSummaryUi?,
        hrSeriesBpm: List<Double>,
        avgPower: Int?,
        avgCadence: Int?,
        cadenceUnit: String,
        cadenceSeries: List<Double>,
        banisterTrimp: Double? = null,
        banisterTrimpLabel: String? = null,
        hrRecovery1MinDropBpm: Int? = null,
        hrRecoverySummary: String? = null,
    ): WorkoutDetailUiModel {
        val durationMs = (row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L)
        val lapsMeters = payload.laps.mapNotNull { it.lengthMeters }.filter { it > 0.0 }.sum()
        val distance = lapsMeters.takeIf { it > 0.0 }?.let(::formatDistanceCompact)
        val title = payload.title?.takeIf { it.isNotBlank() } ?: FriendlyLabels.exerciseType(payload.exerciseType)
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
                add(FriendlyLabels.segmentType(segment.segmentType))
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
        val routePoints = if (payload.routeStatus == ExerciseRouteStatus.DATA) {
            payload.routePoints.map { WorkoutRoutePointUi(it.latitude, it.longitude) }
        } else emptyList()
        val srpeAu = payload.rateOfPerceivedExertion?.takeIf { it in 0f..10f }?.let { rpe ->
            ((durationMs / 60_000.0) * rpe.toDouble()).roundToInt()
        }
        val rawLines = buildList {
            add("Start: $startLabel")
            add("End: $endLabel")
            add("Duration: $duration")
            add("Type: ${FriendlyLabels.exerciseType(payload.exerciseType)}")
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
            routePoints = routePoints,
            routeConsentRequired = payload.routeStatus == ExerciseRouteStatus.CONSENT_REQUIRED,
            srpeAu = srpeAu,
            hrZoneSummary = hrZoneSummary,
            hrSeriesBpm = hrSeriesBpm,
            avgPowerWatts = avgPower,
            avgCadence = avgCadence,
            cadenceUnit = cadenceUnit,
            cadenceSeries = cadenceSeries,
            banisterTrimp = banisterTrimp,
            banisterTrimpLabel = banisterTrimpLabel,
            hrRecovery1MinDropBpm = hrRecovery1MinDropBpm,
            hrRecoverySummary = hrRecoverySummary,
        )
    }

    companion object {
        fun factory(
            recordId: String,
            healthCacheRepository: HealthCacheRepository,
            permissionStateRepository: PermissionStateRepository,
            dispatchers: DispatcherProvider,
            zoneId: ZoneId = ZoneId.systemDefault(),
            userProfile: LocalUserProfile = LocalUserProfile(),
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                WorkoutDetailViewModel(
                    recordId = recordId,
                    healthCacheRepository = healthCacheRepository,
                    permissionStateRepository = permissionStateRepository,
                    dispatchers = dispatchers,
                    zoneId = zoneId,
                    userProfile = userProfile,
                ) as T
        }
    }
}
