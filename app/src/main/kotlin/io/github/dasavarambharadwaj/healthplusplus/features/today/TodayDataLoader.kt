package io.github.dasavarambharadwaj.healthplusplus.features.today

import io.github.dasavarambharadwaj.healthplusplus.features.common.FriendlyLabels
import io.github.dasavarambharadwaj.healthplusplus.features.common.SourceFilterPreference
import io.github.dasavarambharadwaj.healthplusplus.features.common.applySourceFilter
import io.github.dasavarambharadwaj.healthplusplus.features.common.preferPrimaryRows
import io.github.dasavarambharadwaj.healthplusplus.features.explore.ExploreRecordFormatter
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.AggregateBucketPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.DistancePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.EnergyPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.FloorsClimbedPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateVariabilityPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.OxygenSaturationPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PlannedExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RestingHeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SkinTemperaturePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SleepSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedAggregateBucket
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedRecordRow
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoutineTarget
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.AggregateMetricKey
import kotlinx.serialization.KSerializer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Strictly read-only raw loader for the `Today` carousel and `Today's Track` (`E03-REQ-03`,
 * `E03-REQ-05`, `E03-REQ-06`, `INV-3`, `INV-4`).
 *
 * Reads only `health_cache.db` through [HealthCacheRepository] plus permission snapshots.
 * Never computes sleep/readiness/recovery scores or interpretations.
 */
class TodayDataLoader(
    private val healthCacheRepository: HealthCacheRepository,
    private val permissionStateRepository: PermissionStateRepository,
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
    private val defaultZoneId: ZoneId = ZoneId.systemDefault(),
) {

    suspend fun loadToday(
        pinnedKeys: List<String> = TodayMetricCatalog.defaultPinnedKeys,
        routineTargets: List<RoutineTarget> = emptyList(),
        nowEpochMs: Long = clockEpochMs(),
        zoneId: ZoneId = defaultZoneId,
        selectedDate: LocalDate? = null,
        sourceFilter: SourceFilterPreference = SourceFilterPreference(),
    ): TodaySnapshot {
        val todayDate = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
        val effectiveDate = selectedDate ?: todayDate
        val effectiveEpochMs = if (effectiveDate == todayDate) {
            nowEpochMs
        } else {
            effectiveDate.atTime(23, 59).atZone(zoneId).toInstant().toEpochMilli()
        }
        val ctx = DayContext(
            nowEpochMs = effectiveEpochMs,
            zoneId = zoneId,
            routineTargets = routineTargets.filter { it.enabled },
            isViewingToday = effectiveDate == todayDate,
            sourceFilter = sourceFilter,
        )
        ctx.ensurePermissions()
        ctx.ensureLatestPerType()
        val normalizedKeys = TodayMetricCatalog.normalizedPinnedKeys(pinnedKeys)
        val metrics = normalizedKeys.mapNotNull { key ->
            runCatching { ctx.metricValue(key) }.getOrElse { ctx.failedMetric(key) }
        }
        val trackRows = runCatching {
            ctx.buildTrackRows()
        }.getOrElse { emptyList() }
        val ribbonStartDate = todayDate.minusDays(6)
        val ribbonStepsDates = runCatching {
            healthCacheRepository.getAggregateBucketsInRange(
                AggregateMetricKey.STEPS_COUNT.storageKey,
                ribbonStartDate.toString(),
                todayDate.toString(),
            ).mapTo(mutableSetOf()) { it.localDate }
        }.getOrDefault(emptySet())
        val ribbonKcalDates = runCatching {
            healthCacheRepository.getAggregateBucketsInRange(
                AggregateMetricKey.ACTIVE_CALORIES_KCAL.storageKey,
                ribbonStartDate.toString(),
                todayDate.toString(),
            ).mapTo(mutableSetOf()) { it.localDate }
        }.getOrDefault(emptySet())
        val latestLocalDates = ctx.latestByTypeCode.values.mapTo(mutableSetOf()) { row ->
            Instant.ofEpochMilli(row.startTimeEpochMs).atZone(zoneId).toLocalDate()
        }
        val ribbon = (6 downTo 0).map { offset ->
            val d = todayDate.minusDays(offset.toLong())
            val dIso = d.toString()
            TodayDateRibbonItem(
                localDateIso = dIso,
                dayInitial = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.US),
                dayOfMonth = d.dayOfMonth,
                isSelected = d == effectiveDate,
                isToday = d == todayDate,
                hasCachedData = dIso in ribbonStepsDates || dIso in ribbonKcalDates || d in latestLocalDates,
            )
        }
        return TodaySnapshot(
            dateLabel = formatDateLabel(effectiveEpochMs, zoneId),
            localDateIso = ctx.localDateIso,
            metrics = metrics,
            trackRows = trackRows,
            generatedAtEpochMs = nowEpochMs,
            isViewingToday = effectiveDate == todayDate,
            dateRibbon = ribbon,
        )
    }

    suspend fun loadMetricValues(
        pinnedKeys: List<String> = TodayMetricCatalog.defaultPinnedKeys,
        routineTargets: List<RoutineTarget> = emptyList(),
        nowEpochMs: Long = clockEpochMs(),
        zoneId: ZoneId = defaultZoneId,
    ): List<TodayMetricValue> = loadToday(
        pinnedKeys = pinnedKeys,
        routineTargets = routineTargets,
        nowEpochMs = nowEpochMs,
        zoneId = zoneId,
    ).metrics

    suspend fun loadTrackRows(
        routineTargets: List<RoutineTarget> = emptyList(),
        nowEpochMs: Long = clockEpochMs(),
        zoneId: ZoneId = defaultZoneId,
    ): List<TodayTrackRow> = loadToday(
        pinnedKeys = emptyList(),
        routineTargets = routineTargets,
        nowEpochMs = nowEpochMs,
        zoneId = zoneId,
    ).trackRows

    private data class AggregateObservation(
        val value: Double,
        val origins: List<String>,
    )

    private data class ResolvedTarget(
        val value: Double,
        val source: TodayTargetSource,
        val label: String?,
    )

    private inner class DayContext(
        val nowEpochMs: Long,
        val zoneId: ZoneId,
        val routineTargets: List<RoutineTarget>,
        val isViewingToday: Boolean,
        val sourceFilter: SourceFilterPreference,
    ) {
        val localDate = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
        val localDateIso: String = localDate.toString()
        val dayStart: Long = localDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val dayEndExclusive: Long = localDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val queryEnd: Long = dayEndExclusive - 1L

        private var permissionsLoaded = false
        private var permissions: Map<String, HealthPermissionState> = emptyMap()
        private var latestLoaded = false
        var latestByTypeCode: Map<Int, CachedRecordRow> = emptyMap()
        private val rangeRecords = mutableMapOf<RecordTypeCode, List<CachedRecordRow>>()
        private val overlapRecords = mutableMapOf<RecordTypeCode, List<CachedRecordRow>>()
        private val failedTypes = mutableSetOf<RecordTypeCode>()
        private val aggregateCache = mutableMapOf<String, AggregateObservation?>()
        private val metricCache = mutableMapOf<String, TodayMetricValue>()

        suspend fun ensureLatestPerType() {
            if (latestLoaded) return
            latestLoaded = true
            latestByTypeCode = runCatching {
                healthCacheRepository.getLatestRecordPerType()
                    .applySourceFilter(sourceFilter)
                    .associateBy { it.typeCode }
            }.getOrDefault(emptyMap())
        }

        suspend fun ensurePermissions() {
            if (permissionsLoaded) return
            permissionsLoaded = true
            permissions = runCatching {
                permissionStateRepository.getSnapshots().associate { it.permissionName to it.state }
            }.getOrDefault(emptyMap())
        }

        private suspend fun recordsInRange(type: RecordTypeCode): List<CachedRecordRow> {
            rangeRecords[type]?.let { return it }
            val loaded = runCatching {
                healthCacheRepository.getRecordsInRange(type, dayStart, queryEnd)
                    .preferPrimaryRows(sourceFilter)
            }.onFailure { failedTypes += type }.getOrDefault(emptyList())
            rangeRecords[type] = loaded
            return loaded
        }

        private suspend fun recordsOverlapping(type: RecordTypeCode): List<CachedRecordRow> {
            overlapRecords[type]?.let { return it }
            val loaded = runCatching {
                healthCacheRepository.getOverlappingRecords(type, dayStart, queryEnd)
                    .preferPrimaryRows(sourceFilter)
            }.onFailure { failedTypes += type }.getOrDefault(emptyList())
            overlapRecords[type] = loaded
            return loaded
        }

        private suspend fun aggregate(metric: AggregateMetricKey): AggregateObservation? {
            if (sourceFilter.isSingleSourceActive || sourceFilter.isPriorityActive) {
                // Combined aggregate buckets do not preserve per-source provenance; compute
                // directly from filtered/prioritized raw records so You source selection updates live.
                return null
            }
            val cacheKey = metric.storageKey
            if (aggregateCache.containsKey(cacheKey)) return aggregateCache[cacheKey]
            val observation = runCatching {
                val bucket: CachedAggregateBucket? =
                    healthCacheRepository.getAggregateBucket(metric.storageKey, localDateIso)
                if (bucket == null) {
                    null
                } else {
                    val payload = decodeOrNull(AggregateBucketPayload.serializer(), bucket.valueJson)
                    val value = payload?.doubleValue ?: payload?.longValue?.toDouble()
                    if (payload == null || value == null) {
                        null
                    } else {
                        AggregateObservation(
                            value = value,
                            origins = payload.dataOrigins,
                        )
                    }
                }
            }.getOrNull()
            aggregateCache[cacheKey] = observation
            return observation
        }

        fun failedMetric(key: String): TodayMetricValue? =
            TodayMetricCatalog.definition(key)?.let {
                missingMetric(it, TodayMetricDataState.ERROR, ERROR_MESSAGE)
            }

        suspend fun metricValue(key: String): TodayMetricValue? {
            metricCache[key]?.let { return it }
            val definition = TodayMetricCatalog.definition(key) ?: return null
            val value = runCatching { buildMetricValue(definition) }.getOrElse { _, -> null }
                ?: missingMetric(definition, TodayMetricDataState.ERROR, ERROR_MESSAGE)
            metricCache[key] = value
            return value
        }

        private suspend fun buildMetricValue(definition: TodayMetricDefinition): TodayMetricValue? {
            ensurePermissions()
            when (permissions[definition.requiredPermission]) {
                HealthPermissionState.DENIED -> return missingMetric(
                    definition = definition,
                    state = TodayMetricDataState.PERMISSION_DENIED,
                    message = PERMISSION_DENIED_MESSAGE,
                )

                HealthPermissionState.UNAVAILABLE -> return missingMetric(
                    definition = definition,
                    state = TodayMetricDataState.PERMISSION_UNAVAILABLE,
                    message = PERMISSION_UNAVAILABLE_MESSAGE,
                )

                else -> Unit
            }
            val direct = when (definition.key) {
                TodayMetricCatalog.KEY_STEPS -> buildSteps(definition)
                TodayMetricCatalog.KEY_SLEEP -> buildSleep(definition)
                TodayMetricCatalog.KEY_ACTIVE_BURN -> buildActiveBurn(definition)
                TodayMetricCatalog.KEY_HRV -> buildHrv(definition)
                TodayMetricCatalog.KEY_RESTING_HR -> buildRestingHeartRate(definition)
                TodayMetricCatalog.KEY_HEART_RATE -> buildHeartRate(definition)
                TodayMetricCatalog.KEY_DISTANCE -> buildDistance(definition)
                TodayMetricCatalog.KEY_INTENSITY -> buildIntensity(definition)
                TodayMetricCatalog.KEY_SPO2 -> buildSpo2(definition)
                TodayMetricCatalog.KEY_SKIN_TEMP -> buildSkinTemperature(definition)
                TodayMetricCatalog.KEY_TOTAL_BURN -> buildTotalBurn(definition)
                TodayMetricCatalog.KEY_FLOORS -> buildFloors(definition)
                else -> buildGenericRecordMetric(definition, recordsInRange(definition.recordType).maxByOrNull { it.startTimeEpochMs }, isFallback = false)
            }
            if (direct != null) return direct

            // Story 3.3 (E03-REQ-13): Only fall back to the latest cached reading when viewing TODAY
            // so historical dates never display future/wrong-day values.
            val latestCached = if (isViewingToday && definition.recordType !in failedTypes) {
                latestByTypeCode[definition.recordType.code]
            } else {
                null
            }
            if (latestCached != null) {
                val fallback = buildGenericRecordMetric(definition, latestCached, isFallback = true)
                if (fallback != null) return fallback
            }

            return missingMetric(
                definition = definition,
                state = TodayMetricDataState.MISSING_DATA,
                message = missingDataMessage(definition),
            )
        }

        private fun buildGenericRecordMetric(
            definition: TodayMetricDefinition,
            row: CachedRecordRow?,
            isFallback: Boolean,
        ): TodayMetricValue? {
            row ?: return null
            val formatted = ExploreRecordFormatter.formatRecord(row, definition.recordType, zoneId)
            val dateBadge = formatShortDate(row.startTimeEpochMs, zoneId)
            val provenance = recordProvenance(listOf(row))
            val baseDetails = buildList {
                add(if (isFallback) "Latest available (from $dateBadge): ${formatted.primary}" else "Raw value: ${formatted.primary}")
                add("Recorded: ${formatDateTime(row.startTimeEpochMs, zoneId)}")
                addAll(formatted.detailLines)
            }
            return TodayMetricValue(
                definition = definition,
                primaryText = formatted.primary,
                secondaryText = if (isFallback) "From $dateBadge" else null,
                rawValueText = formatted.primary,
                dataState = TodayMetricDataState.AVAILABLE,
                provenance = provenance,
                detailLines = detailLinesWithProvenance(baseDetails, provenance),
                isLatestFallback = isFallback,
                fallbackDateLabel = if (isFallback) "From $dateBadge" else null,
            )
        }

        private val shortDateFmt = DateTimeFormatter.ofPattern("MMM d", Locale.US)

        private fun formatShortDate(epochMs: Long, zoneId: ZoneId): String =
            Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate().format(shortDateFmt)

        private fun singleOriginAdditiveSum(
            records: List<CachedRecordRow>,
            extractor: (CachedRecordRow) -> Double,
        ): Double? {
            if (records.isEmpty()) return null
            return records.groupBy { it.dataOriginPackage }
                .values
                .maxOfOrNull { originRows -> originRows.sumOf(extractor) }
        }

        private fun missingDataMessage(definition: TodayMetricDefinition): String =
            if (permissions[definition.requiredPermission] == HealthPermissionState.GRANTED) {
                "Permission is granted, but no synced ${definition.label} data exists for today yet."
            } else {
                "No cached ${definition.label} data for today yet. Permission may not be granted or sync has not run."
            }

        private fun resolveTarget(definition: TodayMetricDefinition): ResolvedTarget? {
            val localTarget = routineTargets.firstOrNull {
                it.metricKey == definition.key && it.targetValue > 0.0
            }
            if (localTarget != null) {
                return ResolvedTarget(
                    value = localTarget.targetValue,
                    source = TodayTargetSource.LOCAL_ROUTINE_TARGET,
                    label = localTarget.label,
                )
            }
            val defaultTarget = definition.defaultGoalTarget ?: return null
            if (defaultTarget <= 0.0) return null
            return ResolvedTarget(
                value = defaultTarget,
                source = TodayTargetSource.DEFAULT_GOAL,
                label = null,
            )
        }

        private fun missingMetric(
            definition: TodayMetricDefinition,
            state: TodayMetricDataState,
            message: String,
        ): TodayMetricValue {
            val target = resolveTarget(definition)
            return TodayMetricValue(
                definition = definition,
                primaryText = null,
                dataState = state,
                statusMessage = message,
                detailLines = listOf(message),
                targetValue = target?.value,
                targetSource = target?.source,
            )
        }

        private fun recordProvenance(rows: List<CachedRecordRow>): List<TodayProvenance> =
            rows.map { row ->
                TodayProvenance(
                    dataOriginPackage = row.dataOriginPackage,
                    deviceManufacturer = row.deviceManufacturer,
                    deviceModel = row.deviceModel,
                    recordingMethod = row.recordingMethod,
                )
            }.distinctBy { it.summary }

        private fun aggregateProvenance(observation: AggregateObservation): List<TodayProvenance> =
            observation.origins
                .filter { it.isNotBlank() }
                .map { TodayProvenance(dataOriginPackage = it) }
                .distinctBy { it.dataOriginPackage }

        private fun combineProvenance(
            records: List<CachedRecordRow>,
            aggregate: AggregateObservation?,
        ): List<TodayProvenance> {
            val fromRecords = recordProvenance(records)
            if (fromRecords.isNotEmpty()) return fromRecords
            return aggregate?.let(::aggregateProvenance).orEmpty()
        }

        private fun detailLinesWithProvenance(
            baseLines: List<String>,
            provenance: List<TodayProvenance>,
        ): List<String> = buildList {
            addAll(baseLines)
            if (provenance.isEmpty()) {
                add("Source: No source metadata cached")
            } else {
                provenance.forEach { add("Source: ${it.summary}") }
            }
        }

        private fun goalDetailLine(definition: TodayMetricDefinition, target: ResolvedTarget): String {
            val targetText = formatQuantity(target.value, definition.goalUnit ?: definition.unit)
            val sourceText = when (target.source) {
                TodayTargetSource.DEFAULT_GOAL -> "default daily goal"
                TodayTargetSource.LOCAL_ROUTINE_TARGET -> "local routine target${target.label?.let { " ($it)" }.orEmpty()}"
            }
            return "Goal: $targetText ($sourceText)"
        }

        private fun buildRingMetric(
            definition: TodayMetricDefinition,
            rawValue: Double,
            valueText: String,
            provenance: List<TodayProvenance>,
            extraDetails: List<String> = emptyList(),
        ): TodayMetricValue {
            val target = resolveTarget(definition)
            val goalFraction: Float?
            val goalPercentText: String?
            if (target != null && target.value > 0.0) {
                val ratio = rawValue / target.value
                goalFraction = ratio.coerceIn(0.0, 1.0).toFloat()
                goalPercentText = "${(ratio * 100.0).coerceIn(0.0, 100.0).roundToInt()}%"
            } else {
                goalFraction = null
                goalPercentText = null
            }
            val baseDetails = buildList {
                add("Today raw value: ${formatQuantity(rawValue, definition.unit)}")
                if (target != null) add(goalDetailLine(definition, target))
                addAll(extraDetails)
            }
            return TodayMetricValue(
                definition = definition,
                primaryText = valueText,
                goalPercentText = goalPercentText,
                goalFraction = goalFraction,
                rawValue = rawValue,
                rawValueText = formatQuantity(rawValue, definition.unit),
                dataState = TodayMetricDataState.AVAILABLE,
                provenance = provenance,
                detailLines = detailLinesWithProvenance(baseDetails, provenance),
                targetValue = target?.value,
                targetSource = target?.source,
            )
        }

        private fun buildPureNumberMetric(
            definition: TodayMetricDefinition,
            rawValue: Double,
            unitText: String,
            provenance: List<TodayProvenance>,
            extraDetails: List<String> = emptyList(),
            rawValueTextOverride: String? = null,
        ): TodayMetricValue {
            val baseDetails = buildList {
                add("Raw value: ${rawValueTextOverride ?: formatQuantity(rawValue, definition.unit)}")
                addAll(extraDetails)
            }
            return TodayMetricValue(
                definition = definition,
                primaryText = formatRawNumber(rawValue),
                secondaryText = unitText,
                rawValue = rawValue,
                rawValueText = rawValueTextOverride ?: formatQuantity(rawValue, definition.unit),
                dataState = TodayMetricDataState.AVAILABLE,
                provenance = provenance,
                detailLines = detailLinesWithProvenance(baseDetails, provenance),
            )
        }

        private suspend fun buildSteps(definition: TodayMetricDefinition): TodayMetricValue? {
            val aggregate = aggregate(AggregateMetricKey.STEPS_COUNT)
            val records = recordsInRange(RecordTypeCode.STEPS)
            val recordsTotal = singleOriginAdditiveSum(records) { row ->
                decodeOrNull(StepsPayload.serializer(), row.payloadJson)?.count?.toDouble() ?: 0.0
            }
            val value = aggregate?.value ?: recordsTotal
            if (value == null || value < 0.0) return null
            return buildRingMetric(
                definition = definition,
                rawValue = value,
                valueText = formatRawNumber(value),
                provenance = combineProvenance(records, aggregate),
                extraDetails = recordsCountLine(records),
            )
        }

        private suspend fun buildDistance(definition: TodayMetricDefinition): TodayMetricValue? {
            val aggregate = aggregate(AggregateMetricKey.DISTANCE_METERS)
            val records = recordsInRange(RecordTypeCode.DISTANCE)
            val recordsTotal = singleOriginAdditiveSum(records) { row ->
                decodeOrNull(DistancePayload.serializer(), row.payloadJson)?.meters ?: 0.0
            }
            val value = aggregate?.value ?: recordsTotal
            if (value == null || value < 0.0) return null
            return buildRingMetric(
                definition = definition,
                rawValue = value,
                valueText = formatDistanceCompact(value),
                provenance = combineProvenance(records, aggregate),
                extraDetails = recordsCountLine(records),
            )
        }

        private suspend fun buildActiveBurn(definition: TodayMetricDefinition): TodayMetricValue? {
            val aggregate = aggregate(AggregateMetricKey.ACTIVE_CALORIES_KCAL)
            val records = recordsInRange(RecordTypeCode.ACTIVE_CALORIES_BURNED)
            val recordsTotal = singleOriginAdditiveSum(records) { row ->
                decodeOrNull(EnergyPayload.serializer(), row.payloadJson)?.kilocalories ?: 0.0
            }
            val value = aggregate?.value ?: recordsTotal
            if (value == null || value < 0.0) return null
            return buildRingMetric(
                definition = definition,
                rawValue = value,
                valueText = formatQuantity(value, "kcal"),
                provenance = combineProvenance(records, aggregate),
                extraDetails = recordsCountLine(records),
            )
        }

        private suspend fun buildFloors(definition: TodayMetricDefinition): TodayMetricValue? {
            val aggregate = aggregate(AggregateMetricKey.FLOORS_CLIMBED)
            val records = recordsInRange(RecordTypeCode.FLOORS_CLIMBED)
            val recordsTotal = singleOriginAdditiveSum(records) { row ->
                decodeOrNull(FloorsClimbedPayload.serializer(), row.payloadJson)?.floors ?: 0.0
            }
            val value = aggregate?.value ?: recordsTotal
            if (value == null || value < 0.0) return null
            return buildRingMetric(
                definition = definition,
                rawValue = value,
                valueText = formatRawNumber(value),
                provenance = combineProvenance(records, aggregate),
                extraDetails = recordsCountLine(records),
            )
        }

        private suspend fun buildIntensity(definition: TodayMetricDefinition): TodayMetricValue? {
            val minutesAggregate = aggregate(AggregateMetricKey.ACTIVITY_INTENSITY_MINUTES)
            val records = recordsInRange(RecordTypeCode.ACTIVITY_INTENSITY)
            val moderate = aggregate(AggregateMetricKey.ACTIVITY_INTENSITY_MODERATE_SECONDS)
            val vigorous = aggregate(AggregateMetricKey.ACTIVITY_INTENSITY_VIGOROUS_SECONDS)
            val recordMinutes = records.sumOf { row ->
                ((row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L)) / 60_000.0
            }
            val extraLines = mutableListOf<String>()
            val value = when {
                minutesAggregate != null -> {
                    moderate?.let { extraLines.add("Moderate: ${formatDurationSeconds(it.value.roundToLong())}") }
                    vigorous?.let { extraLines.add("Vigorous: ${formatDurationSeconds(it.value.roundToLong())}") }
                    minutesAggregate.value
                }

                moderate != null || vigorous != null -> {
                    val seconds = (moderate?.value ?: 0.0) + (vigorous?.value ?: 0.0)
                    moderate?.let { extraLines.add("Moderate: ${formatDurationSeconds(it.value.roundToLong())}") }
                    vigorous?.let { extraLines.add("Vigorous: ${formatDurationSeconds(it.value.roundToLong())}") }
                    seconds / 60.0
                }

                records.isNotEmpty() -> recordMinutes
                else -> null
            }
            if (value == null || value < 0.0) return null
            return buildRingMetric(
                definition = definition,
                rawValue = value,
                valueText = formatQuantity(value, "min"),
                provenance = combineProvenance(records, minutesAggregate ?: moderate ?: vigorous),
                extraDetails = recordsCountLine(records) + extraLines,
            )
        }

        private suspend fun buildSleep(definition: TodayMetricDefinition): TodayMetricValue? {
            val aggregate = aggregate(AggregateMetricKey.SLEEP_DURATION_SECONDS)
            val records = recordsOverlapping(RecordTypeCode.SLEEP_SESSION)
            val recordsSeconds = records.sumOf { row ->
                ((row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L)) / 1000.0
            }
            val valueSeconds = aggregate?.value ?: recordsSeconds.takeIf { records.isNotEmpty() }
            if (valueSeconds == null || valueSeconds <= 0.0) return null

            val latestRecord = records.maxByOrNull { it.endTimeEpochMs }
            val wakeLabel = latestRecord?.let {
                "Wake ${formatTimeOfDay(it.endTimeEpochMs, zoneId)}"
            }
            val secondaryText = wakeLabel ?: "${(valueSeconds / 60.0).roundToLong()} min"

            val extraDetails = mutableListOf<String>()
            records.forEach { row ->
                val durationSeconds = ((row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L)) / 1000L
                extraDetails.add(
                    "Sleep session: ${formatDateTime(row.startTimeEpochMs, zoneId)} – " +
                        "${formatDateTime(row.endTimeEpochMs, zoneId)} (${formatDurationSeconds(durationSeconds)})",
                )
                val payload = decodeOrNull(SleepSessionPayload.serializer(), row.payloadJson)
                payload?.stages?.forEach { stage ->
                    val stageSeconds = ((stage.endTimeEpochMs - stage.startTimeEpochMs).coerceAtLeast(0L)) / 1000L
                    extraDetails.add(
                        "${sleepStageLabel(stage.stage)}: " +
                            "${formatTimeOfDay(stage.startTimeEpochMs, zoneId)}–" +
                            "${formatTimeOfDay(stage.endTimeEpochMs, zoneId)} " +
                            "(${formatDurationSeconds(stageSeconds)})",
                    )
                }
            }
            val provenance = combineProvenance(records, aggregate)
            val baseDetails = buildList {
                add("Raw duration: ${formatQuantity(valueSeconds, "s")}")
                add("Sleep duration: ${formatDurationSeconds(valueSeconds.roundToLong())}")
                extraDetails.forEach { add(it) }
            }
            return TodayMetricValue(
                definition = definition,
                primaryText = formatDurationSeconds(valueSeconds.roundToLong()),
                secondaryText = secondaryText,
                rawValue = valueSeconds,
                rawValueText = formatDurationSeconds(valueSeconds.roundToLong()),
                dataState = TodayMetricDataState.AVAILABLE,
                provenance = provenance,
                detailLines = detailLinesWithProvenance(baseDetails, provenance),
            )
        }

        private suspend fun buildHrv(definition: TodayMetricDefinition): TodayMetricValue? {
            val records = recordsInRange(RecordTypeCode.HEART_RATE_VARIABILITY_RMSSD)
            val decoded = records.mapNotNull { row ->
                decodeOrNull(HeartRateVariabilityPayload.serializer(), row.payloadJson)?.let { row to it }
            }
            val latest = decoded.maxByOrNull { it.first.startTimeEpochMs } ?: return null
            val value = latest.second.rmssdMillis
            if (value <= 0.0) return null
            val extra = mutableListOf(
                "RMSSD: ${formatQuantity(value, "ms")}",
                "Recorded: ${formatDateTime(latest.first.startTimeEpochMs, zoneId)}",
            )
            return buildPureNumberMetric(
                definition = definition,
                rawValue = value,
                unitText = "ms",
                provenance = recordProvenance(records),
                extraDetails = extra,
            )
        }

        private suspend fun buildRestingHeartRate(definition: TodayMetricDefinition): TodayMetricValue? {
            val aggregate = aggregate(AggregateMetricKey.RESTING_HEART_RATE_AVG_BPM)
            val records = recordsInRange(RecordTypeCode.RESTING_HEART_RATE)
            val latest = records.mapNotNull { row ->
                decodeOrNull(RestingHeartRatePayload.serializer(), row.payloadJson)?.let { row to it }
            }.maxByOrNull { it.first.startTimeEpochMs }
            val value = aggregate?.value ?: latest?.second?.beatsPerMinute?.toDouble()
            if (value == null || value <= 0.0) return null
            val extra = mutableListOf<String>()
            latest?.let {
                extra.add("Recorded: ${formatDateTime(it.first.startTimeEpochMs, zoneId)}")
            }
            return buildPureNumberMetric(
                definition = definition,
                rawValue = value,
                unitText = "bpm",
                provenance = combineProvenance(records, aggregate),
                extraDetails = extra,
            )
        }

        private suspend fun buildHeartRate(definition: TodayMetricDefinition): TodayMetricValue? {
            val average = aggregate(AggregateMetricKey.HEART_RATE_AVG_BPM)
            val minimum = aggregate(AggregateMetricKey.HEART_RATE_MIN_BPM)
            val maximum = aggregate(AggregateMetricKey.HEART_RATE_MAX_BPM)
            val records = recordsInRange(RecordTypeCode.HEART_RATE)
            val samples = records.flatMap { row ->
                decodeOrNull(HeartRatePayload.serializer(), row.payloadJson)?.samples.orEmpty()
            }
            val fallbackAverage = samples.takeIf { it.isNotEmpty() }?.let { list ->
                list.sumOf { it.beatsPerMinute }.toDouble() / list.size
            }
            val value = average?.value ?: fallbackAverage
            if (value == null || value <= 0.0) return null
            val extra = mutableListOf<String>()
            if (minimum != null && maximum != null) {
                extra.add(
                    "Today range: ${formatRawNumber(minimum.value)}–${formatRawNumber(maximum.value)} bpm",
                )
            }
            if (samples.isNotEmpty()) extra.add("Cached samples: ${samples.size}")
            return buildPureNumberMetric(
                definition = definition,
                rawValue = value,
                unitText = "bpm",
                provenance = combineProvenance(records, average ?: minimum ?: maximum),
                extraDetails = extra,
            )
        }

        private suspend fun buildSpo2(definition: TodayMetricDefinition): TodayMetricValue? {
            val records = recordsInRange(RecordTypeCode.OXYGEN_SATURATION)
            val latest = records.mapNotNull { row ->
                decodeOrNull(OxygenSaturationPayload.serializer(), row.payloadJson)?.let { row to it }
            }.maxByOrNull { it.first.startTimeEpochMs } ?: return null
            val value = latest.second.percentage
            if (value <= 0.0) return null
            return buildPureNumberMetric(
                definition = definition,
                rawValue = value,
                unitText = "%",
                provenance = recordProvenance(records),
                extraDetails = listOf("Recorded: ${formatDateTime(latest.first.startTimeEpochMs, zoneId)}"),
            )
        }

        private fun isPermissionBlocked(permissionName: String): Boolean =
            when (permissions[permissionName]) {
                HealthPermissionState.DENIED,
                HealthPermissionState.UNAVAILABLE,
                -> true

                else -> false
            }

        private suspend fun buildSkinTemperature(definition: TodayMetricDefinition): TodayMetricValue? {
            val records = recordsOverlapping(RecordTypeCode.SKIN_TEMPERATURE)
            val latest = records.mapNotNull { row ->
                decodeOrNull(SkinTemperaturePayload.serializer(), row.payloadJson)?.let { row to it }
            }.maxByOrNull { it.first.startTimeEpochMs } ?: return null
            val payload = latest.second
            val baseline = payload.baselineCelsius
            val latestDelta = payload.deltas.maxByOrNull { it.timeEpochMs }
            val value = baseline ?: latestDelta?.deltaCelsius ?: return null
            val extra = mutableListOf<String>()
            if (baseline != null) {
                extra.add("Baseline: ${formatQuantity(baseline, "°C")}")
            } else {
                extra.add("Baseline: not provided")
            }
            latestDelta?.let {
                extra.add("Latest delta: ${formatQuantity(it.deltaCelsius, "°C")} at ${formatDateTime(it.timeEpochMs, zoneId)}")
            }
            extra.add("Sensor: ${FriendlyLabels.skinTempLocation(payload.measurementLocation)}")
            extra.add("Recorded: ${formatDateTime(latest.first.startTimeEpochMs, zoneId)}")
            return buildPureNumberMetric(
                definition = definition,
                rawValue = value,
                unitText = if (baseline != null) "°C" else "°C delta",
                provenance = recordProvenance(records),
                extraDetails = extra,
            )
        }

        private suspend fun buildTotalBurn(definition: TodayMetricDefinition): TodayMetricValue? {
            val aggregate = aggregate(AggregateMetricKey.TOTAL_CALORIES_KCAL)
            val records = recordsInRange(RecordTypeCode.TOTAL_CALORIES_BURNED)
            val recordsTotal = singleOriginAdditiveSum(records) { row ->
                decodeOrNull(EnergyPayload.serializer(), row.payloadJson)?.kilocalories ?: 0.0
            }
            val value = aggregate?.value ?: recordsTotal
            if (value == null || value < 0.0) return null
            val provenance = combineProvenance(records, aggregate)
            val baseDetails = buildList {
                add("Today raw total: ${formatQuantity(value, "kcal")}")
                addAll(recordsCountLine(records))
            }
            return TodayMetricValue(
                definition = definition,
                primaryText = formatRawNumber(value),
                secondaryText = "kcal total",
                rawValue = value,
                rawValueText = formatQuantity(value, "kcal"),
                dataState = TodayMetricDataState.AVAILABLE,
                provenance = provenance,
                detailLines = detailLinesWithProvenance(baseDetails, provenance),
            )
        }

        private fun recordsCountLine(records: List<CachedRecordRow>): List<String> =
            if (records.size <= 1) emptyList() else listOf("${records.size} readings")

        suspend fun buildTrackRows(): List<TodayTrackRow> {
            ensurePermissions()
            val rows = mutableListOf<TodayTrackRow>()
            rows.addAll(buildSleepTrackRows())
            rows.addAll(buildWorkoutTrackRows())
            buildSummaryTrackRow()?.let { rows.add(it) }
            rows.addAll(buildPlannedWorkoutTrackRows())
            rows.addAll(buildRoutineTrackRows())
            return rows.sortedWith(
                compareBy<TodayTrackRow> { it.sortEpochMs }
                    .thenBy { it.style.ordinal }
                    .thenBy { it.id },
            )
        }

        private suspend fun buildSleepTrackRows(): List<TodayTrackRow> {
            if (isPermissionBlocked(RecordTypeCode.SLEEP_SESSION.permissionName)) {
                return emptyList()
            }
            val records = recordsOverlapping(RecordTypeCode.SLEEP_SESSION)
            return records.mapNotNull { row ->
                val durationMs = row.endTimeEpochMs - row.startTimeEpochMs
                if (durationMs <= 0L) return@mapNotNull null
                val payload = decodeOrNull(SleepSessionPayload.serializer(), row.payloadJson)
                val stageDurations = payload?.stages
                    ?.groupBy { sleepStageLabel(it.stage) }
                    ?.mapValues { (_, stages) ->
                        stages.sumOf { ((it.endTimeEpochMs - it.startTimeEpochMs).coerceAtLeast(0L)) / 1000L }
                    }
                    ?.entries
                    ?.sortedByDescending { it.value }
                    .orEmpty()
                val detailLine = if (stageDurations.isNotEmpty()) {
                    stageDurations.joinToString(" · ") { (label, seconds) ->
                        "$label ${formatDurationSeconds(seconds)}"
                    }
                } else {
                    "Wake ${formatTimeOfDay(row.endTimeEpochMs, zoneId)}"
                }
                val details = buildList {
                    add("Start: ${formatDateTime(row.startTimeEpochMs, zoneId)}")
                    add("End: ${formatDateTime(row.endTimeEpochMs, zoneId)}")
                    add("Duration: ${formatDurationSeconds(durationMs / 1000L)}")
                    payload?.stages?.forEach { stage ->
                        val seconds = ((stage.endTimeEpochMs - stage.startTimeEpochMs).coerceAtLeast(0L)) / 1000L
                        add(
                            "${sleepStageLabel(stage.stage)}: " +
                                "${formatTimeOfDay(stage.startTimeEpochMs, zoneId)}–" +
                                "${formatTimeOfDay(stage.endTimeEpochMs, zoneId)} " +
                                "(${formatDurationSeconds(seconds)})",
                        )
                    }
                    recordProvenance(listOf(row)).forEach { add("Source: ${it.summary}") }
                }
                TodayTrackRow(
                    id = "sleep_${row.recordId}",
                    kind = TodayTrackKind.SLEEP,
                    style = TodayTrackRowStyle.RECORDED,
                    sortEpochMs = row.endTimeEpochMs,
                    timeLabel = formatTimeOfDay(row.endTimeEpochMs, zoneId),
                    title = "Sleep ${formatDurationSeconds(durationMs / 1000L)}",
                    detailLine = detailLine,
                    recordId = row.recordId,
                    canOpenWorkoutDetail = false,
                    provenance = recordProvenance(listOf(row)),
                    detailLines = details,
                )
            }
        }

        private suspend fun buildWorkoutTrackRows(): List<TodayTrackRow> {
            if (isPermissionBlocked(RecordTypeCode.EXERCISE_SESSION.permissionName)) {
                return emptyList()
            }
            val records = recordsInRange(RecordTypeCode.EXERCISE_SESSION)
            return records.map { row ->
                val payload = decodeOrNull(ExerciseSessionPayload.serializer(), row.payloadJson)
                val baseTitle = payload?.title?.takeIf { it.isNotBlank() } ?: "Workout"
                val distanceMeters = payload?.laps
                    ?.mapNotNull { it.lengthMeters }
                    ?.filter { it > 0.0 }
                    ?.sum()
                    ?: 0.0
                val distanceSuffix = if (distanceMeters > 0.0) {
                    " · ${formatDistanceCompact(distanceMeters)}"
                } else {
                    ""
                }
                val durationMs = (row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L)
                val details = buildList {
                    add("Title: $baseTitle")
                    add("Start: ${formatDateTime(row.startTimeEpochMs, zoneId)}")
                    add("End: ${formatDateTime(row.endTimeEpochMs, zoneId)}")
                    add("Duration: ${formatExerciseDuration(durationMs)}")
                    payload?.exerciseType?.let { add("Type: ${FriendlyLabels.exerciseType(it)}") }
                    payload?.notes?.takeIf { it.isNotBlank() }?.let { add("Notes: $it") }
                    payload?.segments?.takeIf { it.isNotEmpty() }?.let {
                        add("Segments: ${it.size}")
                    }
                    payload?.laps?.takeIf { it.isNotEmpty() }?.let { laps ->
                        add("Laps: ${laps.size}")
                        laps.mapNotNull { it.lengthMeters }.filter { it > 0.0 }.takeIf { it.isNotEmpty() }?.let { lengths ->
                            add("Lap distances: ${lengths.joinToString(", ") { formatDistanceCompact(it) }}")
                        }
                    }
                    recordProvenance(listOf(row)).forEach { add("Source: ${it.summary}") }
                }
                TodayTrackRow(
                    id = "workout_${row.recordId}",
                    kind = TodayTrackKind.WORKOUT,
                    style = TodayTrackRowStyle.RECORDED,
                    sortEpochMs = row.startTimeEpochMs,
                    timeLabel = formatTimeOfDay(row.startTimeEpochMs, zoneId),
                    title = "$baseTitle$distanceSuffix",
                    detailLine = formatExerciseDuration(durationMs),
                    recordId = row.recordId,
                    canOpenWorkoutDetail = true,
                    provenance = recordProvenance(listOf(row)),
                    detailLines = details,
                )
            }
        }

        private suspend fun buildSummaryTrackRow(): TodayTrackRow? {
            val steps = metricValue(TodayMetricCatalog.KEY_STEPS)
            val burn = metricValue(TodayMetricCatalog.KEY_ACTIVE_BURN)
            val stepsValue = steps?.takeIf { it.isAvailable }?.rawValue
            val burnValue = burn?.takeIf { it.isAvailable }?.rawValue
            if (stepsValue == null && burnValue == null) return null
            val title = if (stepsValue != null) {
                "Now · ${formatRawNumber(stepsValue)} steps"
            } else {
                "Now · ${formatRawNumber(burnValue ?: 0.0)} active kcal"
            }
            val detailLine = if (stepsValue != null && burnValue != null) {
                "${formatRawNumber(burnValue)} active kcal"
            } else if (stepsValue != null) {
                "Steps recorded today"
            } else {
                "Active energy recorded today"
            }
            val details = buildList {
                stepsValue?.let { add("Steps: ${formatRawNumber(it)}") }
                burnValue?.let { add("Active burn: ${formatQuantity(it, "kcal")}") }
                val provenance = (steps?.provenance.orEmpty() + burn?.provenance.orEmpty()).distinctBy { it.summary }
                if (provenance.isEmpty()) {
                    add("Source: No source metadata cached")
                } else {
                    provenance.forEach { add("Source: ${it.summary}") }
                }
            }
            return TodayTrackRow(
                id = "summary_now",
                kind = TodayTrackKind.SUMMARY,
                style = TodayTrackRowStyle.RECORDED,
                sortEpochMs = nowEpochMs,
                timeLabel = "Now",
                title = title.removePrefix("Now · "),
                detailLine = detailLine,
                recordId = null,
                canOpenWorkoutDetail = false,
                provenance = (steps?.provenance.orEmpty() + burn?.provenance.orEmpty()).distinctBy { it.summary },
                detailLines = details,
            )
        }

        private suspend fun buildPlannedWorkoutTrackRows(): List<TodayTrackRow> {
            if (isPermissionBlocked(RecordTypeCode.PLANNED_EXERCISE_SESSION.permissionName)) {
                return emptyList()
            }
            val records = recordsInRange(RecordTypeCode.PLANNED_EXERCISE_SESSION)
            return records.map { row ->
                val payload = decodeOrNull(PlannedExerciseSessionPayload.serializer(), row.payloadJson)
                val title = payload?.title?.takeIf { it.isNotBlank() }
                    ?: payload?.blocks
                        ?.firstOrNull { !it.description.isNullOrBlank() }
                        ?.description
                        ?.takeIf { it.isNotBlank() }
                    ?: payload?.blocks
                        ?.flatMap { it.steps }
                        ?.firstOrNull { !it.description.isNullOrBlank() }
                        ?.description
                        ?.takeIf { it.isNotBlank() }
                    ?: "Planned Workout"
                val durationMs = (row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L)
                val detailLine = if (durationMs > 0L) {
                    "Planned · ${formatExerciseDuration(durationMs)}"
                } else {
                    "Planned"
                }
                val details = buildList {
                    add("Planned workout: $title")
                    add("Start: ${formatDateTime(row.startTimeEpochMs, zoneId)}")
                    add("End: ${formatDateTime(row.endTimeEpochMs, zoneId)}")
                    if (durationMs > 0L) add("Duration: ${formatExerciseDuration(durationMs)}")
                    payload?.let { planned ->
                        add("Explicit time: ${planned.hasExplicitTime}")
                        add("Exercise type code: ${planned.exerciseType}")
                        add("Blocks: ${planned.blocks.size}")
                        planned.notes?.takeIf { it.isNotBlank() }?.let { add("Notes: $it") }
                    }
                    recordProvenance(listOf(row)).forEach { add("Source: ${it.summary}") }
                }
                TodayTrackRow(
                    id = "planned_${row.recordId}",
                    kind = TodayTrackKind.PLANNED_WORKOUT,
                    style = TodayTrackRowStyle.PLANNED,
                    sortEpochMs = row.startTimeEpochMs,
                    timeLabel = formatTimeOfDay(row.startTimeEpochMs, zoneId),
                    title = title,
                    detailLine = detailLine,
                    recordId = row.recordId,
                    canOpenWorkoutDetail = false,
                    provenance = recordProvenance(listOf(row)),
                    detailLines = details,
                )
            }
        }

        private fun buildRoutineTrackRows(): List<TodayTrackRow> =
            routineTargets.map { target ->
                val minute = target.scheduledMinuteOfDay
                val timeLabel = minute?.let { formatMinuteOfDay(it) } ?: "Anytime"
                val sortEpochMs = minute?.let { rawMinute ->
                    val clamped = rawMinute.coerceIn(0, 1439)
                    localDate.atTime(clamped / 60, clamped % 60).atZone(zoneId).toInstant().toEpochMilli()
                } ?: (dayEndExclusive + 1L)
                val targetText = formatQuantity(target.targetValue, target.unit)
                val metricLabel = TodayMetricCatalog.definition(target.metricKey)?.label
                val details = buildList {
                    add("Local routine target · Stored on device")
                    add("Schedule: $timeLabel")
                    add("Goal: $targetText")
                    if (metricLabel != null) add("Metric: $metricLabel")
                    add("Target label: ${target.label}")
                }
                TodayTrackRow(
                    id = "routine_${target.targetId}",
                    kind = TodayTrackKind.ROUTINE_TARGET,
                    style = TodayTrackRowStyle.PLANNED,
                    sortEpochMs = sortEpochMs,
                    timeLabel = timeLabel,
                    title = target.label,
                    detailLine = "Planned · $targetText goal",
                    recordId = null,
                    canOpenWorkoutDetail = false,
                    provenance = emptyList(),
                    detailLines = details,
                    isLocalRoutine = true,
                    metricKey = target.metricKey,
                )
            }

        private fun <T> decodeOrNull(serializer: KSerializer<T>, rawJson: String): T? =
            try {
                RecordPayloadCodec.decode(serializer, rawJson)
            } catch (_: Exception) {
                null
            }
    }

    companion object {
        const val ERROR_MESSAGE = "Could not read this metric from the local cache."
        const val PERMISSION_DENIED_MESSAGE =
            "Permission denied in Health Connect. Only this metric is hidden; other granted metrics still appear."
        const val PERMISSION_UNAVAILABLE_MESSAGE =
            "This permission is unavailable on this device or Health Connect version."
    }
}
