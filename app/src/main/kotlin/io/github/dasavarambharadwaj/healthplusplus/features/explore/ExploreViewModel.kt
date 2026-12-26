package io.github.dasavarambharadwaj.healthplusplus.features.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayMetricValue
import io.github.dasavarambharadwaj.healthplusplus.features.today.formatDateTime
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.AggregateBucketPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.DistancePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ElevationGainedPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.EnergyPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.FloorsClimbedPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HydrationPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.WheelchairPushesPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionCatalog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedAggregateBucket
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedRecordRow
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedTypeState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionSnapshot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.ProvenanceSummary
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncChangeNotifier
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.AggregateMetricKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * State holder for the Stage 1 `Explore` all-metric viewer (`E03-REQ-08`, `E03-REQ-08b`,
 * `E03-REQ-09`, `INV-4`). Strictly gates every cached row and detail query on `GRANTED`
 * permission state, reloads automatically on sync/type-state/permission changes, and keeps
 * recent detail reads bounded to [RECENT_ENTRIES_LIMIT].
 */
class ExploreViewModel(
    private val healthCacheRepository: HealthCacheRepository,
    private val permissionStateRepository: PermissionStateRepository,
    private val dispatchers: DispatcherProvider,
    private val syncChangeNotifier: SyncChangeNotifier? = null,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private data class ExploreQueryFingerprint(
        val refreshTick: Long,
        val grantedTypes: Set<RecordTypeCode>,
        val typeStateFingerprint: List<Triple<Int, Int, Long?>>,
    )

    private val refreshTick = MutableStateFlow(0L)
    private val baseState = MutableStateFlow(ExploreUiState())
    private val selectedType = MutableStateFlow<RecordTypeCode?>(null)
    private val detailState = MutableStateFlow<ExploreMetricDetailUi?>(null)
    private var latestPermissionByName: Map<String, HealthPermissionState> = emptyMap()
    private var latestMetricRowsByType: Map<RecordTypeCode, ExploreMetricRowUi> = emptyMap()
    private var lastQueryFingerprint: ExploreQueryFingerprint? = null
    private var cachedLatestByCode: Map<Int, CachedRecordRow> = emptyMap()
    private var cachedTodayTotalsByType: Map<RecordTypeCode, String> = emptyMap()
    private var cachedProvenanceByCode: Map<Int, List<ExploreProvenanceItemUi>> = emptyMap()
    private var detailJob: Job? = null

    val uiState: StateFlow<ExploreUiState> = combine(baseState, detailState) { base, detail ->
        base.copy(selectedDetail = detail)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ExploreUiState(),
    )

    init {
        syncChangeNotifier?.let { notifier ->
            viewModelScope.launch {
                notifier.changes.collect {
                    refresh()
                }
            }
        }
        viewModelScope.launch {
            combine(
                refreshTick,
                permissionStateRepository.observeSnapshots(),
                healthCacheRepository.observeTypeStates(),
            ) { tick, snapshots, typeStates ->
                Triple(tick, snapshots, typeStates)
            }.collectLatest { (tick, snapshots, typeStates) ->
                loadExplore(tick, snapshots, typeStates)
            }
        }
    }

    fun refresh() {
        refreshTick.value += 1L
    }

    fun openMetricDetail(typeCode: RecordTypeCode) {
        if (latestPermissionByName[typeCode.permissionName] != HealthPermissionState.GRANTED) {
            clearDetail()
            return
        }
        selectedType.value = typeCode
        val summary = latestMetricRowsByType[typeCode]
        detailState.value = ExploreMetricDetailUi(
            typeCode = typeCode,
            title = ExploreCatalog.displayTitle(typeCode),
            recordCount = summary?.recordCount ?: 0,
            latestValueText = summary?.valueText ?: TodayMetricValue.MISSING_VALUE,
            provenance = emptyList(),
            recentEntries = emptyList(),
            isLoading = true,
        )
        loadDetailForType(typeCode)
    }

    fun dismissDetail() {
        clearDetail()
    }

    private fun clearDetail() {
        detailJob?.cancel()
        detailJob = null
        selectedType.value = null
        detailState.value = null
    }

    private suspend fun loadExplore(
        tick: Long,
        snapshots: List<PermissionSnapshot>,
        typeStates: List<CachedTypeState>,
    ) {
        val permissionByName = snapshots.associate { it.permissionName to it.state }
        latestPermissionByName = permissionByName
        val hasSnapshot = snapshots.isNotEmpty()
        val grantedTypes = if (hasSnapshot) {
            ExploreCatalog.allRecordTypes.filterTo(mutableSetOf()) { type ->
                permissionByName[type.permissionName] == HealthPermissionState.GRANTED
            }
        } else {
            emptySet()
        }

        // If an open detail sheet's permission was revoked, hide its data immediately (INV-4).
        val openType = selectedType.value
        if (openType != null && openType !in grantedTypes) {
            clearDetail()
        }

        val typeStateFingerprint = typeStates
            .sortedBy(CachedTypeState::typeCode)
            .map { Triple(it.typeCode, it.recordCount, it.lastSyncEpochMs) }
        val queryFingerprint = ExploreQueryFingerprint(
            refreshTick = tick,
            grantedTypes = grantedTypes,
            typeStateFingerprint = typeStateFingerprint,
        )
        val didReload = queryFingerprint != lastQueryFingerprint

        val latestByCode: Map<Int, CachedRecordRow>
        val todayTotalsByType: Map<RecordTypeCode, String>
        val provenanceByCode: Map<Int, List<ExploreProvenanceItemUi>>
        var errorMessage: String? = null
        if (grantedTypes.isEmpty()) {
            lastQueryFingerprint = queryFingerprint
            cachedLatestByCode = emptyMap()
            cachedTodayTotalsByType = emptyMap()
            cachedProvenanceByCode = emptyMap()
            latestByCode = emptyMap()
            todayTotalsByType = emptyMap()
            provenanceByCode = emptyMap()
        } else if (!didReload) {
            latestByCode = cachedLatestByCode
            todayTotalsByType = cachedTodayTotalsByType
            provenanceByCode = cachedProvenanceByCode
        } else {
            val todayDate = Instant.ofEpochMilli(clockEpochMs()).atZone(zoneId).toLocalDate()
            val todayIso = todayDate.toString()
            val startOfDayMs = todayDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val endOfDayMs = todayDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
            val loaded = try {
                withContext(dispatchers.io) {
                    val latest = healthCacheRepository.getLatestRecordPerType()
                        .associateBy(CachedRecordRow::typeCode)
                    val provenance = healthCacheRepository.getProvenanceSummaries()
                        .groupBy(ProvenanceSummary::typeCode)
                        .mapValues { (_, items) -> mergeProvenanceItems(items) }
                    val todayTotals = mutableMapOf<RecordTypeCode, String>()
                    for ((typeCode, aggregateKey) in TODAY_AGGREGATE_BY_TYPE) {
                        if (typeCode !in grantedTypes) continue
                        val bucket = runCatching {
                            healthCacheRepository.getAggregateBucket(aggregateKey.storageKey, todayIso)
                        }.getOrNull()
                        val formattedFromBucket = bucket?.let { formatTodayBucket(typeCode, it) }
                        if (formattedFromBucket != null) {
                            todayTotals[typeCode] = formattedFromBucket
                        } else if (typeCode in SUMMABLE_RAW_TYPES) {
                            val todayRows = runCatching {
                                healthCacheRepository.getRecordsInRange(typeCode, startOfDayMs, endOfDayMs)
                            }.getOrDefault(emptyList())
                            val summed = sumTodayRawRows(typeCode, todayRows)
                            if (summed != null) {
                                todayTotals[typeCode] = summed
                            }
                        }
                    }
                    Triple(latest, todayTotals.toMap(), provenance)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                errorMessage = "Could not load metrics from the local cache."
                Triple(
                    emptyMap<Int, CachedRecordRow>(),
                    emptyMap<RecordTypeCode, String>(),
                    emptyMap<Int, List<ExploreProvenanceItemUi>>(),
                )
            }
            latestByCode = loaded.first
            todayTotalsByType = loaded.second
            provenanceByCode = loaded.third
            if (errorMessage == null) {
                lastQueryFingerprint = queryFingerprint
                cachedLatestByCode = latestByCode
                cachedTodayTotalsByType = todayTotalsByType
                cachedProvenanceByCode = provenanceByCode
            }
        }

        if (!hasSnapshot) {
            latestMetricRowsByType = emptyMap()
            baseState.value = ExploreUiState(
                isLoading = false,
                categories = emptyList(),
                grantedMetricCount = 0,
                deniedMetricCount = 0,
                unavailableMetricCount = 0,
                hasPermissionSnapshot = false,
                allRequestableDeniedPermissions = HealthPermissionCatalog.allRequestableRecordPermissions(
                    featureAvailability = emptyMap(),
                ),
                errorMessage = errorMessage,
            )
            return
        }

        val typeStateByCode = typeStates.associateBy(CachedTypeState::typeCode)
        val rowsByType = mutableMapOf<RecordTypeCode, ExploreMetricRowUi>()
        var grantedCount = 0
        var deniedCount = 0
        var unavailableCount = 0
        val allRequestableDenied = linkedSetOf<String>()

        val categories = ExploreCatalog.categories.map { group ->
            val grantedMetrics = mutableListOf<ExploreMetricRowUi>()
            val deniedMetrics = mutableListOf<ExploreDeniedMetricUi>()
            val unavailableMetrics = mutableListOf<ExploreDeniedMetricUi>()
            val requestableDenied = linkedSetOf<String>()

            for (type in ExploreCatalog.typesForGroup(group)) {
                val title = ExploreCatalog.displayTitle(type)
                when (val state = permissionByName[type.permissionName] ?: HealthPermissionState.UNKNOWN) {
                    HealthPermissionState.GRANTED -> {
                        val row = buildGrantedRow(
                            typeCode = type,
                            title = title,
                            latestRow = latestByCode[type.code],
                            todayTotalText = todayTotalsByType[type],
                            provenanceItems = provenanceByCode[type.code].orEmpty(),
                            typeState = typeStateByCode[type.code],
                        )
                        grantedMetrics += row
                        rowsByType[type] = row
                        grantedCount += 1
                    }

                    HealthPermissionState.DENIED -> {
                        deniedMetrics += ExploreDeniedMetricUi(
                            typeCode = type,
                            title = title,
                            permissionName = type.permissionName,
                            state = state,
                        )
                        if (type.permissionName in HealthPermissionCatalog.recordPermissions) {
                            requestableDenied += type.permissionName
                            allRequestableDenied += type.permissionName
                        }
                        deniedCount += 1
                    }

                    HealthPermissionState.UNAVAILABLE -> {
                        unavailableMetrics += ExploreDeniedMetricUi(
                            typeCode = type,
                            title = title,
                            permissionName = type.permissionName,
                            state = state,
                        )
                        unavailableCount += 1
                    }

                    HealthPermissionState.UNKNOWN -> {
                        deniedMetrics += ExploreDeniedMetricUi(
                            typeCode = type,
                            title = title,
                            permissionName = type.permissionName,
                            state = state,
                        )
                        if (type.requiredFeature == null &&
                            type.permissionName in HealthPermissionCatalog.recordPermissions
                        ) {
                            requestableDenied += type.permissionName
                            allRequestableDenied += type.permissionName
                        }
                        deniedCount += 1
                    }
                }
            }

            ExploreCategoryUi(
                group = group,
                grantedMetrics = grantedMetrics,
                deniedMetrics = deniedMetrics,
                unavailableMetrics = unavailableMetrics,
                requestableDeniedPermissions = requestableDenied,
            )
        }

        latestMetricRowsByType = rowsByType
        baseState.value = ExploreUiState(
            isLoading = false,
            categories = categories,
            grantedMetricCount = grantedCount,
            deniedMetricCount = deniedCount,
            unavailableMetricCount = unavailableCount,
            hasPermissionSnapshot = true,
            allRequestableDeniedPermissions = allRequestableDenied,
            errorMessage = errorMessage,
        )

        val stillOpenType = selectedType.value
        if (stillOpenType != null && stillOpenType in grantedTypes && didReload) {
            loadDetailForType(stillOpenType)
        }
    }

    private fun loadDetailForType(typeCode: RecordTypeCode) {
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            try {
                val (recentRows, provenanceItems) = withContext(dispatchers.io) {
                    val recent = healthCacheRepository.getRecentRecords(
                        typeCode = typeCode,
                        limit = RECENT_ENTRIES_LIMIT,
                    )
                    val provenance = healthCacheRepository.getProvenanceSummaries()
                        .filter { it.typeCode == typeCode.code }
                        .let(::mergeProvenanceItems)
                    recent to provenance
                }
                if (selectedType.value != typeCode ||
                    latestPermissionByName[typeCode.permissionName] != HealthPermissionState.GRANTED
                ) {
                    return@launch
                }
                val recentEntries = recentRows.map { row ->
                    val formatted = ExploreRecordFormatter.formatRecord(row, typeCode, zoneId)
                    ExploreRecentEntryUi(
                        recordId = row.recordId,
                        valueText = formatted.primary,
                        timestampLabel = formatDateTime(row.startTimeEpochMs, zoneId),
                        sourceSummary = ExploreRecordFormatter.formatProvenanceSummary(
                            originPackage = row.dataOriginPackage,
                            manufacturer = row.deviceManufacturer,
                            model = row.deviceModel,
                            deviceType = row.deviceType,
                            recordingMethod = row.recordingMethod,
                        ),
                        detailLines = formatted.detailLines,
                    )
                }
                val totalCount = provenanceItems.sumOf(ExploreProvenanceItemUi::recordCount)
                    .let { if (it > 0) it else recentEntries.size }
                val latestText = recentEntries.firstOrNull()?.valueText
                    ?: latestMetricRowsByType[typeCode]?.valueText
                    ?: TodayMetricValue.MISSING_VALUE
                detailState.value = ExploreMetricDetailUi(
                    typeCode = typeCode,
                    title = ExploreCatalog.displayTitle(typeCode),
                    recordCount = totalCount,
                    latestValueText = latestText,
                    provenance = provenanceItems,
                    recentEntries = recentEntries,
                    isLoading = false,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (selectedType.value == typeCode) {
                    detailState.value = detailState.value?.copy(
                        isLoading = false,
                        errorMessage = "Could not load recent entries from the local cache.",
                    )
                }
            }
        }
    }

    private fun buildGrantedRow(
        typeCode: RecordTypeCode,
        title: String,
        latestRow: CachedRecordRow?,
        todayTotalText: String?,
        provenanceItems: List<ExploreProvenanceItemUi>,
        typeState: CachedTypeState?,
    ): ExploreMetricRowUi {
        if (todayTotalText != null) {
            val countFromProvenance = provenanceItems.sumOf(ExploreProvenanceItemUi::recordCount)
            val recordCount = if (countFromProvenance > 0) {
                countFromProvenance
            } else {
                maxOf(typeState?.recordCount ?: 0, 1)
            }
            val provenanceSummary = latestRow?.let { row ->
                ExploreRecordFormatter.formatProvenanceSummary(
                    originPackage = row.dataOriginPackage,
                    manufacturer = row.deviceManufacturer,
                    model = row.deviceModel,
                    deviceType = row.deviceType,
                    recordingMethod = row.recordingMethod,
                ).takeIf(String::isNotBlank)
            }
            return ExploreMetricRowUi(
                typeCode = typeCode,
                title = title,
                valueText = todayTotalText,
                recordCount = recordCount,
                latestTimestampLabel = "Today",
                provenanceSummary = provenanceSummary,
                extraSourceCount = (provenanceItems.size - 1).coerceAtLeast(0),
                hasRecords = true,
                isTodayAggregate = true,
            )
        }
        if (latestRow == null) {
            return ExploreMetricRowUi(
                typeCode = typeCode,
                title = title,
                valueText = TodayMetricValue.MISSING_VALUE,
                recordCount = 0,
                latestTimestampLabel = null,
                provenanceSummary = null,
                extraSourceCount = 0,
                hasRecords = false,
            )
        }
        val formatted = ExploreRecordFormatter.formatRecord(latestRow, typeCode, zoneId)
        val countFromProvenance = provenanceItems.sumOf(ExploreProvenanceItemUi::recordCount)
        val recordCount = if (countFromProvenance > 0) {
            countFromProvenance
        } else {
            maxOf(typeState?.recordCount ?: 0, 1)
        }
        val provenanceSummary = ExploreRecordFormatter.formatProvenanceSummary(
            originPackage = latestRow.dataOriginPackage,
            manufacturer = latestRow.deviceManufacturer,
            model = latestRow.deviceModel,
            deviceType = latestRow.deviceType,
            recordingMethod = latestRow.recordingMethod,
        )
        return ExploreMetricRowUi(
            typeCode = typeCode,
            title = title,
            valueText = formatted.primary,
            recordCount = recordCount,
            latestTimestampLabel = formatDateTime(latestRow.startTimeEpochMs, zoneId),
            provenanceSummary = provenanceSummary.takeIf(String::isNotBlank),
            extraSourceCount = (provenanceItems.size - 1).coerceAtLeast(0),
            hasRecords = true,
        )
    }

    private fun formatTodayBucket(typeCode: RecordTypeCode, bucket: CachedAggregateBucket): String? {
        val payload = runCatching {
            RecordPayloadCodec.decode(AggregateBucketPayload.serializer(), bucket.valueJson)
        }.getOrNull() ?: return null
        val longVal = payload.longValue
        val doubleVal = payload.doubleValue
        return when (typeCode) {
            RecordTypeCode.STEPS -> {
                val steps = longVal ?: doubleVal?.roundToLong() ?: return null
                if (steps <= 0L) null else String.format(Locale.US, "%,d steps", steps)
            }
            RecordTypeCode.WHEELCHAIR_PUSHES -> {
                val pushes = longVal ?: doubleVal?.roundToLong() ?: return null
                if (pushes <= 0L) null else String.format(Locale.US, "%,d pushes", pushes)
            }
            RecordTypeCode.DISTANCE -> {
                val meters = doubleVal ?: longVal?.toDouble() ?: return null
                if (meters <= 0.0) null
                else if (meters >= 1000.0) String.format(Locale.US, "%.2f km", meters / 1000.0)
                else String.format(Locale.US, "%.0f m", meters)
            }
            RecordTypeCode.ACTIVE_CALORIES_BURNED,
            RecordTypeCode.TOTAL_CALORIES_BURNED,
            -> {
                val kcal = doubleVal ?: longVal?.toDouble() ?: return null
                if (kcal <= 0.0) null else String.format(Locale.US, "%,.0f kcal", kcal)
            }
            RecordTypeCode.FLOORS_CLIMBED -> {
                val floors = doubleVal ?: longVal?.toDouble() ?: return null
                if (floors <= 0.0) null else String.format(Locale.US, "%.1f floors", floors)
            }
            RecordTypeCode.ELEVATION_GAINED -> {
                val m = doubleVal ?: longVal?.toDouble() ?: return null
                if (m <= 0.0) null else String.format(Locale.US, "%.0f m", m)
            }
            RecordTypeCode.HYDRATION -> {
                val liters = doubleVal ?: longVal?.toDouble() ?: return null
                if (liters <= 0.0) null else String.format(Locale.US, "%.2f L", liters)
            }
            RecordTypeCode.ACTIVITY_INTENSITY -> {
                val mins = doubleVal ?: longVal?.toDouble() ?: return null
                if (mins <= 0.0) null else String.format(Locale.US, "%d min", mins.roundToInt())
            }
            RecordTypeCode.SLEEP_SESSION,
            RecordTypeCode.MINDFULNESS_SESSION,
            -> {
                val sec = doubleVal ?: longVal?.toDouble() ?: return null
                if (sec <= 0.0) null else {
                    val totalMin = (sec / 60.0).roundToInt()
                    val h = totalMin / 60
                    val m = totalMin % 60
                    if (h > 0) "${h}h ${m}m" else "$m min"
                }
            }
            else -> null
        }
    }

    private fun sumTodayRawRows(typeCode: RecordTypeCode, rows: List<CachedRecordRow>): String? {
        if (rows.isEmpty()) return null
        return when (typeCode) {
            RecordTypeCode.STEPS -> {
                val sum = rows.sumOf { row ->
                    runCatching { RecordPayloadCodec.decode(StepsPayload.serializer(), row.payloadJson).count }.getOrDefault(0L)
                }
                if (sum <= 0L) null else String.format(Locale.US, "%,d steps", sum)
            }
            RecordTypeCode.WHEELCHAIR_PUSHES -> {
                val sum = rows.sumOf { row ->
                    runCatching { RecordPayloadCodec.decode(WheelchairPushesPayload.serializer(), row.payloadJson).count }.getOrDefault(0L)
                }
                if (sum <= 0L) null else String.format(Locale.US, "%,d pushes", sum)
            }
            RecordTypeCode.DISTANCE -> {
                val sum = rows.sumOf { row ->
                    runCatching { RecordPayloadCodec.decode(DistancePayload.serializer(), row.payloadJson).meters }.getOrDefault(0.0)
                }
                if (sum <= 0.0) null
                else if (sum >= 1000.0) String.format(Locale.US, "%.2f km", sum / 1000.0)
                else String.format(Locale.US, "%.0f m", sum)
            }
            RecordTypeCode.ACTIVE_CALORIES_BURNED,
            RecordTypeCode.TOTAL_CALORIES_BURNED,
            -> {
                val sum = rows.sumOf { row ->
                    runCatching { RecordPayloadCodec.decode(EnergyPayload.serializer(), row.payloadJson).kilocalories }.getOrDefault(0.0)
                }
                if (sum <= 0.0) null else String.format(Locale.US, "%,.0f kcal", sum)
            }
            RecordTypeCode.FLOORS_CLIMBED -> {
                val sum = rows.sumOf { row ->
                    runCatching { RecordPayloadCodec.decode(FloorsClimbedPayload.serializer(), row.payloadJson).floors }.getOrDefault(0.0)
                }
                if (sum <= 0.0) null else String.format(Locale.US, "%.1f floors", sum)
            }
            RecordTypeCode.ELEVATION_GAINED -> {
                val sum = rows.sumOf { row ->
                    runCatching { RecordPayloadCodec.decode(ElevationGainedPayload.serializer(), row.payloadJson).meters }.getOrDefault(0.0)
                }
                if (sum <= 0.0) null else String.format(Locale.US, "%.0f m", sum)
            }
            RecordTypeCode.HYDRATION -> {
                val sum = rows.sumOf { row ->
                    runCatching { RecordPayloadCodec.decode(HydrationPayload.serializer(), row.payloadJson).liters }.getOrDefault(0.0)
                }
                if (sum <= 0.0) null else String.format(Locale.US, "%.2f L", sum)
            }
            else -> null
        }
    }

    private fun mergeProvenanceItems(summaries: List<ProvenanceSummary>): List<ExploreProvenanceItemUi> =
        summaries
            .map(ExploreRecordFormatter::toProvenanceItem)
            .groupBy { Triple(it.originPackage, it.deviceLabel, it.recordingMethodLabel) }
            .values
            .map { group ->
                val first = group.first()
                first.copy(recordCount = group.sumOf(ExploreProvenanceItemUi::recordCount))
            }
            .sortedByDescending(ExploreProvenanceItemUi::recordCount)

    companion object {
        const val RECENT_ENTRIES_LIMIT = 15

        private val TODAY_AGGREGATE_BY_TYPE: Map<RecordTypeCode, AggregateMetricKey> = mapOf(
            RecordTypeCode.STEPS to AggregateMetricKey.STEPS_COUNT,
            RecordTypeCode.DISTANCE to AggregateMetricKey.DISTANCE_METERS,
            RecordTypeCode.ACTIVE_CALORIES_BURNED to AggregateMetricKey.ACTIVE_CALORIES_KCAL,
            RecordTypeCode.TOTAL_CALORIES_BURNED to AggregateMetricKey.TOTAL_CALORIES_KCAL,
            RecordTypeCode.FLOORS_CLIMBED to AggregateMetricKey.FLOORS_CLIMBED,
            RecordTypeCode.ELEVATION_GAINED to AggregateMetricKey.ELEVATION_GAINED_METERS,
            RecordTypeCode.HYDRATION to AggregateMetricKey.HYDRATION_LITERS,
            RecordTypeCode.WHEELCHAIR_PUSHES to AggregateMetricKey.WHEELCHAIR_PUSHES,
            RecordTypeCode.ACTIVITY_INTENSITY to AggregateMetricKey.ACTIVITY_INTENSITY_MINUTES,
            RecordTypeCode.SLEEP_SESSION to AggregateMetricKey.SLEEP_DURATION_SECONDS,
            RecordTypeCode.MINDFULNESS_SESSION to AggregateMetricKey.MINDFULNESS_DURATION_SECONDS,
        )

        private val SUMMABLE_RAW_TYPES: Set<RecordTypeCode> = setOf(
            RecordTypeCode.STEPS,
            RecordTypeCode.DISTANCE,
            RecordTypeCode.ACTIVE_CALORIES_BURNED,
            RecordTypeCode.TOTAL_CALORIES_BURNED,
            RecordTypeCode.FLOORS_CLIMBED,
            RecordTypeCode.ELEVATION_GAINED,
            RecordTypeCode.HYDRATION,
            RecordTypeCode.WHEELCHAIR_PUSHES,
        )

        fun factory(
            healthCacheRepository: HealthCacheRepository,
            permissionStateRepository: PermissionStateRepository,
            dispatchers: DispatcherProvider,
            syncChangeNotifier: SyncChangeNotifier? = null,
            zoneId: ZoneId = ZoneId.systemDefault(),
            clockEpochMs: () -> Long = System::currentTimeMillis,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ExploreViewModel(
                    healthCacheRepository = healthCacheRepository,
                    permissionStateRepository = permissionStateRepository,
                    dispatchers = dispatchers,
                    syncChangeNotifier = syncChangeNotifier,
                    zoneId = zoneId,
                    clockEpochMs = clockEpochMs,
                ) as T
        }
    }
}
