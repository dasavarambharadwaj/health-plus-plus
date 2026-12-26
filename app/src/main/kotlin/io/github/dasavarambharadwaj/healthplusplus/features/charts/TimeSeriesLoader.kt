package io.github.dasavarambharadwaj.healthplusplus.features.charts

import io.github.dasavarambharadwaj.healthplusplus.features.common.SourceFilterPreference
import io.github.dasavarambharadwaj.healthplusplus.features.common.applySourceFilter
import io.github.dasavarambharadwaj.healthplusplus.features.common.matchesSourceKey
import io.github.dasavarambharadwaj.healthplusplus.features.common.preferPrimaryRows
import io.github.dasavarambharadwaj.healthplusplus.features.common.resolveHrMinutes
import io.github.dasavarambharadwaj.healthplusplus.features.insights.LocalUserProfile
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ActivityIntensityPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.AggregateBucketPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BasalMetabolicRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BloodGlucosePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BloodPressurePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BodyFatPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.BodyTemperaturePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.CyclingPedalingCadencePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.DistancePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ElevationGainedPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.EnergyPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseRouteStatus
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.FloorsClimbedPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateVariabilityPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeightPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HydrationPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.MassPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.NutritionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.OxygenSaturationPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PowerPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RespiratoryRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RestingHeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SkinTemperaturePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SleepSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SpeedPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsCadencePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.Vo2MaxPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.WeightPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.WheelchairPushesPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedHeartRateMinute
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedRecordRow
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.AggregateMetricKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.serialization.KSerializer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Pure read-only time-series loader over `health_cache.db` powering every chart (`D/W/M/3M/Y`,
 * personal-range sparklines, scrubbable HR curves, connected Sleep hypnogram, Exercise Week/Month
 * overview, BP paired readings, and CGM curves) (`INV-1`–`INV-4`).
 *
 * Anti-double-counting policy:
 * - Reads Health Connect's deduplicated `aggregate_buckets` FIRST for additive & aggregate metrics.
 * - Falls back to single primary `dataOriginPackage` per day (highest total/count) rather than
 *   summing overlapping records from multiple apps.
 * - Collapses `heart_rate_minutes` by `epochMinute` using sample-count-weighted averaging.
 * - Fails closed on missing/denied permissions (`INV-4`).
 */
class TimeSeriesLoader(
    private val healthCacheRepository: HealthCacheRepository,
    private val permissionStateRepository: PermissionStateRepository,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
) {
    private val dayLetterFormatter = DateTimeFormatter.ofPattern("EEEEE", Locale.getDefault())
    private val shortDateFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())
    private val monthDayFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
    private val monthFormatter = DateTimeFormatter.ofPattern("MMM", Locale.getDefault())
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())

    private val cacheLock = Any()
    private var cacheEpoch: Long = 0L
    private val cache = object : LinkedHashMap<String, Any>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Any>?): Boolean =
            size > MAX_CACHE_ENTRIES
    }

    @Volatile
    var sourceFilter: SourceFilterPreference = SourceFilterPreference()
        private set

    fun updateSourceFilter(preference: SourceFilterPreference) {
        if (sourceFilter != preference) {
            sourceFilter = preference
            invalidateCache()
        }
    }

    fun invalidateCache() {
        synchronized(cacheLock) {
            cacheEpoch += 1L
            cache.clear()
        }
    }

    private fun currentCacheEpoch(): Long = synchronized(cacheLock) {
        cacheEpoch
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> getCached(key: String): T? = synchronized(cacheLock) {
        cache[key] as? T
    }

    private fun putCached(key: String, value: Any, expectedEpoch: Long) {
        synchronized(cacheLock) {
            if (cacheEpoch == expectedEpoch) {
                cache[key] = value
            }
        }
    }

    private suspend fun <T> safeRepoRead(
        default: T,
        onError: () -> Unit,
        block: suspend () -> T,
    ): T = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        onError()
        default
    }

    private fun permSignatureFor(
        perms: Map<String, HealthPermissionState>,
        types: Iterable<RecordTypeCode>,
    ): String = types.joinToString(",") { type ->
        "${type.code}:${perms[type.permissionName]?.name ?: "NONE"}"
    }

    private suspend fun permissionMap(): Map<String, HealthPermissionState> = try {
        permissionStateRepository.getSnapshots().associate { it.permissionName to it.state }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        emptyMap()
    }

    private fun isGranted(perms: Map<String, HealthPermissionState>, type: RecordTypeCode): Boolean =
        perms[type.permissionName] == HealthPermissionState.GRANTED

    private suspend fun loadAggregateValuesInRange(
        kind: SeriesKind,
        startDate: LocalDate,
        endDate: LocalDate,
        onError: () -> Unit,
    ): Map<LocalDate, Double> {
        val key = aggregateKeyFor(kind) ?: return emptyMap()
        val buckets = safeRepoRead(emptyList(), onError) {
            healthCacheRepository.getAggregateBucketsInRange(
                key.storageKey,
                startDate.toString(),
                endDate.toString(),
            )
        }
        if (buckets.isEmpty()) return emptyMap()
        val out = HashMap<LocalDate, Double>(buckets.size)
        for (bucket in buckets) {
            val date = runCatching { LocalDate.parse(bucket.localDate) }.getOrNull() ?: continue
            val payload = decode(AggregateBucketPayload.serializer(), bucket.valueJson) ?: continue
            val raw = payload.doubleValue ?: payload.longValue?.toDouble() ?: continue
            out[date] = when (kind) {
                SeriesKind.DISTANCE -> raw / 1000.0
                SeriesKind.MINDFULNESS -> raw / 60.0
                else -> raw
            }
        }
        return out
    }

    suspend fun loadVitalsHub(): List<VitalSparkCardData> {
        val expectedEpoch = currentCacheEpoch()
        val today = Instant.ofEpochMilli(clockEpochMs()).atZone(zoneId).toLocalDate()
        val perms = permissionMap()
        val cacheKey = if (perms.isNotEmpty()) {
            "vitals_hub:$today:${permSignatureFor(perms, SeriesKind.vitalsHubKinds.map { it.recordType })}"
        } else {
            null
        }
        if (cacheKey != null) {
            getCached<List<VitalSparkCardData>>(cacheKey)?.let { return it }
        }
        val start30 = today.minusDays(29).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        var hadError = false
        val result = SeriesKind.vitalsHubKinds.map { kind ->
            if (!isGranted(perms, kind.recordType)) {
                VitalSparkCardData(
                    kind = kind,
                    latestValueText = "No access",
                    latestUnitText = "",
                    latestDateLabel = "Grant permission",
                    hasTodayValue = false,
                    personalRange = null,
                    last7Points = emptyList(),
                    hasPermission = false,
                )
            } else {
                val rows = safeRepoRead(emptyList(), { hadError = true }) {
                    if (kind == SeriesKind.SKIN_TEMP) {
                        healthCacheRepository.getOverlappingRecords(kind.recordType, start30, endMs)
                    } else {
                        healthCacheRepository.getRecordsInRange(kind.recordType, start30, endMs)
                    }
                }
                val dailyValues = aggregateByLocalDate(kind, rows, today.minusDays(29), today) { hadError = true }
                val range = computePersonalRange(dailyValues.values.toList())
                val last7 = (6 downTo 0).map { offset ->
                    val d = today.minusDays(offset.toLong())
                    val v = dailyValues[d]
                    SeriesPoint(
                        epochMs = d.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                        axisLabel = d.format(dayLetterFormatter),
                        fullDateLabel = dateLabel(d, today),
                        value = v,
                        isToday = offset == 0,
                        inRange = v != null && (range == null || v in range.low..range.high),
                    )
                }
                val todayVal = dailyValues[today]
                val latestEntry = dailyValues.entries.maxByOrNull { it.key }
                VitalSparkCardData(
                    kind = kind,
                    latestValueText = if (todayVal != null) formatValue(todayVal, kind.decimals) else "No data",
                    latestUnitText = if (todayVal != null) kind.unit else "",
                    latestDateLabel = when {
                        todayVal != null -> "Today"
                        latestEntry != null -> "Last: ${dateLabel(latestEntry.key, today)}"
                        else -> "Today"
                    },
                    hasTodayValue = todayVal != null,
                    personalRange = range,
                    last7Points = last7,
                    hasPermission = true,
                )
            }
        }
        if (cacheKey != null && !hadError && currentCoroutineContext().isActive) {
            putCached(cacheKey, result, expectedEpoch)
        }
        return result
    }

    suspend fun loadMetricSeries(
        kind: SeriesKind,
        range: TimeRangePreset,
        periodOffset: Int = 0,
    ): MetricSeriesData {
        val expectedEpoch = currentCacheEpoch()
        val today = Instant.ofEpochMilli(clockEpochMs()).atZone(zoneId).toLocalDate()
        val safeOffset = periodOffset.coerceAtMost(0)
        val perms = permissionMap()
        val granted = isGranted(perms, kind.recordType)
        val (startDate, endDate, periodLabel) = dateWindow(range, safeOffset, today)
        if (!granted) {
            return MetricSeriesData(
                kind = kind,
                range = range,
                periodOffset = safeOffset,
                periodLabel = periodLabel,
                heroValueText = "—",
                heroUnitText = kind.unit,
                subtitle = "Grant ${kind.title} permission in Health Connect to view trends.",
                personalRange = null,
                points = emptyList(),
                breakdownRows = emptyList(),
                hasPermission = false,
                canAdvanceNext = safeOffset < 0,
            )
        }
        val cacheKey = if (perms.isNotEmpty()) {
            "metric_series:${kind.name}:${range.name}:$safeOffset:$today:${permSignatureFor(perms, listOf(kind.recordType))}"
        } else {
            null
        }
        if (cacheKey != null) {
            getCached<MetricSeriesData>(cacheKey)?.let { return it }
        }
        val queryStart = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val queryEnd = endDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        var hadError = false
        val rows = safeRepoRead(emptyList(), { hadError = true }) {
            if (kind == SeriesKind.SKIN_TEMP) {
                healthCacheRepository.getOverlappingRecords(kind.recordType, queryStart, queryEnd)
            } else {
                healthCacheRepository.getRecordsInRange(kind.recordType, queryStart, queryEnd)
            }
        }
        val dailyValues = aggregateByLocalDate(kind, rows, startDate, endDate) { hadError = true }
        val points = buildBucketedPoints(kind, range, startDate, endDate, today, dailyValues)
        val numericValues = points.mapNotNull { it.value }
        val personalRange = if (!kind.isAdditive) computePersonalRange(numericValues) else null
        val taggedPoints = points.map { pt ->
            val inRng = pt.value != null && (personalRange == null || pt.value in personalRange.low..personalRange.high)
            pt.copy(inRange = inRng)
        }
        val heroNumber = when {
            numericValues.isEmpty() -> null
            kind.isAdditive && range == TimeRangePreset.WEEK -> numericValues.average()
            kind.isAdditive -> numericValues.sum()
            else -> numericValues.average()
        }
        val heroUnit = when {
            kind.isAdditive && range == TimeRangePreset.WEEK -> "${kind.unit} (avg)"
            kind.isAdditive -> "${kind.unit} (total)"
            else -> "${kind.unit} (avg)"
        }
        val subtitle = when {
            numericValues.isEmpty() -> "No cached readings in this period."
            personalRange != null -> "Your personal range was ${formatValue(personalRange.low, kind.decimals)} to ${formatValue(personalRange.high, kind.decimals)} ${kind.unit} this period"
            kind.isAdditive -> "Total ${formatValue(numericValues.sum(), kind.decimals)} ${kind.unit} across ${numericValues.size} days with data"
            else -> "${numericValues.size} reading${if (numericValues.size == 1) "" else "s"} in this period"
        }
        val breakdown = taggedPoints.filter { it.value != null }.reversed().map { pt ->
            SeriesBreakdownRow(
                label = pt.fullDateLabel,
                valueText = "${formatValue(pt.value!!, kind.decimals)} ${kind.unit}",
                epochMs = pt.epochMs,
            )
        }
        val result = MetricSeriesData(
            kind = kind,
            range = range,
            periodOffset = safeOffset,
            periodLabel = periodLabel,
            heroValueText = heroNumber?.let { formatValue(it, kind.decimals) } ?: "No data",
            heroUnitText = if (heroNumber != null) heroUnit else "",
            subtitle = subtitle,
            personalRange = personalRange,
            points = taggedPoints,
            breakdownRows = breakdown,
            hasPermission = true,
            canAdvanceNext = safeOffset < 0,
        )
        if (cacheKey != null && !hadError && currentCoroutineContext().isActive) {
            putCached(cacheKey, result, expectedEpoch)
        }
        return result
    }

    suspend fun loadHeartRateSeries(
        range: TimeRangePreset,
        periodOffset: Int = 0,
        profile: LocalUserProfile = LocalUserProfile(),
    ): HeartRatePeriodData {
        val expectedEpoch = currentCacheEpoch()
        val today = Instant.ofEpochMilli(clockEpochMs()).atZone(zoneId).toLocalDate()
        val safeOffset = periodOffset.coerceAtMost(0)
        val perms = permissionMap()
        val granted = isGranted(perms, RecordTypeCode.HEART_RATE)
        val (hrMax, hrMaxSource) = resolveHrMax(profile)
        val (startDate, endDate, periodLabel) = dateWindow(range, safeOffset, today)
        if (!granted) {
            return HeartRatePeriodData(
                range = range,
                periodOffset = safeOffset,
                periodLabel = periodLabel,
                minBpm = null,
                maxBpm = null,
                avgBpm = null,
                hrMaxUsedBpm = hrMax,
                hrMaxSourceLabel = hrMaxSource,
                daySamples = emptyList(),
                rangeBars = emptyList(),
                zoneBuckets = emptyList(),
                sleepWindowStartMs = null,
                sleepWindowEndMs = null,
                canAdvanceNext = safeOffset < 0,
                hasPermission = false,
                isLatestFallback = false,
            )
        }
        val cacheKey = if (perms.isNotEmpty()) {
            val sig = permSignatureFor(perms, listOf(RecordTypeCode.HEART_RATE, RecordTypeCode.SLEEP_SESSION))
            "hr_series:${range.name}:$safeOffset:$today:${profile.measuredHrMaxBpm}:${profile.ageYears}:$sig"
        } else {
            null
        }
        if (cacheKey != null) {
            getCached<HeartRatePeriodData>(cacheKey)?.let { return it }
        }
        val queryStartMs = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val queryEndMs = endDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        var hadError = false
        val rawMinutes = safeRepoRead(emptyList(), { hadError = true }) {
            healthCacheRepository.getHeartRateMinutes(queryStartMs / 60_000L, queryEndMs / 60_000L)
        }
        // Apply source filter / priority conflict resolution, then collapse to ONE entry per epochMinute.
        val minutes = if (sourceFilter.isSingleSourceActive || sourceFilter.isPriorityActive) {
            rawMinutes.resolveHrMinutes(sourceFilter)
        } else {
            collapseHeartRateMinutes(rawMinutes)
        }

        val daySamples = if (range == TimeRangePreset.DAY) {
            minutes.map { m ->
                val bpm = m.avgBpm.roundToInt()
                val ms = m.epochMinute * 60_000L
                HrSamplePoint(
                    epochMs = ms,
                    bpm = bpm,
                    timeLabel = Instant.ofEpochMilli(ms).atZone(zoneId).format(timeFormatter),
                    zoneIndex = zoneForBpm(bpm, hrMax),
                )
            }
        } else {
            emptyList()
        }

        val zoneCounts = IntArray(4)
        minutes.forEach { m ->
            zoneCounts[zoneForBpm(m.avgBpm.roundToInt(), hrMax)] += 1
        }
        val totalMin = zoneCounts.sum().coerceAtLeast(1)
        val zLightLow = (hrMax * 0.50).roundToInt()
        val zModLow = (hrMax * 0.60).roundToInt()
        val zVigLow = (hrMax * 0.70).roundToInt()
        val zPeakLow = (hrMax * 0.85).roundToInt()
        val zoneBuckets = listOf(
            HrZoneBucket("Peak", 3, zoneCounts[3], if (minutes.isEmpty()) 0 else ((zoneCounts[3] * 100.0) / totalMin).roundToInt(), "≥$zPeakLow bpm"),
            HrZoneBucket("Vigorous", 2, zoneCounts[2], if (minutes.isEmpty()) 0 else ((zoneCounts[2] * 100.0) / totalMin).roundToInt(), "$zVigLow–${zPeakLow - 1} bpm"),
            HrZoneBucket("Moderate", 1, zoneCounts[1], if (minutes.isEmpty()) 0 else ((zoneCounts[1] * 100.0) / totalMin).roundToInt(), "$zModLow–${zVigLow - 1} bpm"),
            HrZoneBucket("Light", 0, zoneCounts[0], if (minutes.isEmpty()) 0 else ((zoneCounts[0] * 100.0) / totalMin).roundToInt(), "$zLightLow–${zModLow - 1} bpm"),
        )

        val rangeBars = if (range != TimeRangePreset.DAY) {
            val grouped = minutes.groupBy { Instant.ofEpochMilli(it.epochMinute * 60_000L).atZone(zoneId).toLocalDate() }
            if (range == TimeRangePreset.YEAR) {
                (0..11).map { mIdx ->
                    val monthDate = startDate.plusMonths(mIdx.toLong())
                    val matching = grouped.filter { it.key.year == monthDate.year && it.key.month == monthDate.month }.values.flatten()
                    HrRangeBar(
                        label = monthDate.format(monthFormatter),
                        fullLabel = monthDate.format(monthYearFormatter),
                        minBpm = matching.minOfOrNull { it.minBpm },
                        maxBpm = matching.maxOfOrNull { it.maxBpm },
                        avgBpm = matching.takeIf { it.isNotEmpty() }?.map { it.avgBpm }?.average(),
                        isToday = monthDate.year == today.year && monthDate.month == today.month,
                    )
                }
            } else {
                val days = generateSequence(startDate) { d -> if (d < endDate) d.plusDays(1) else null }.toList()
                days.map { d ->
                    val matching = grouped[d].orEmpty()
                    HrRangeBar(
                        label = if (range == TimeRangePreset.WEEK) d.format(dayLetterFormatter) else d.dayOfMonth.toString(),
                        fullLabel = dateLabel(d, today),
                        minBpm = matching.minOfOrNull { it.minBpm },
                        maxBpm = matching.maxOfOrNull { it.maxBpm },
                        avgBpm = matching.takeIf { it.isNotEmpty() }?.map { it.avgBpm }?.average(),
                        isToday = d == today,
                    )
                }
            }
        } else {
            emptyList()
        }

        val sleepWindow = if (range == TimeRangePreset.DAY && isGranted(perms, RecordTypeCode.SLEEP_SESSION)) {
            safeRepoRead(null, { hadError = true }) {
                healthCacheRepository.getOverlappingRecords(RecordTypeCode.SLEEP_SESSION, queryStartMs, queryEndMs)
                    .maxByOrNull { it.endTimeEpochMs - it.startTimeEpochMs }
                    ?.let { it.startTimeEpochMs to it.endTimeEpochMs }
            }
        } else null

        val result = HeartRatePeriodData(
            range = range,
            periodOffset = safeOffset,
            periodLabel = periodLabel,
            minBpm = minutes.minOfOrNull { it.minBpm },
            maxBpm = minutes.maxOfOrNull { it.maxBpm },
            avgBpm = minutes.takeIf { it.isNotEmpty() }?.map { it.avgBpm }?.average(),
            hrMaxUsedBpm = hrMax,
            hrMaxSourceLabel = hrMaxSource,
            daySamples = daySamples,
            rangeBars = rangeBars,
            zoneBuckets = zoneBuckets,
            sleepWindowStartMs = sleepWindow?.first,
            sleepWindowEndMs = sleepWindow?.second,
            canAdvanceNext = safeOffset < 0,
            hasPermission = true,
            isLatestFallback = false,
        )
        if (cacheKey != null && !hadError && currentCoroutineContext().isActive) {
            putCached(cacheKey, result, expectedEpoch)
        }
        return result
    }

    suspend fun loadSleepData(
        range: TimeRangePreset,
        periodOffset: Int = 0,
    ): SleepNightData {
        val expectedEpoch = currentCacheEpoch()
        val today = Instant.ofEpochMilli(clockEpochMs()).atZone(zoneId).toLocalDate()
        val safeOffset = periodOffset.coerceAtMost(0)
        val perms = permissionMap()
        val granted = isGranted(perms, RecordTypeCode.SLEEP_SESSION)
        val targetDate = today.plusDays(safeOffset.toLong())
        val periodLabel = dateLabel(targetDate, today)
        if (!granted) {
            return SleepNightData(
                date = targetDate,
                periodLabel = periodLabel,
                startMs = 0L,
                endMs = 0L,
                inBedMinutes = 0,
                asleepMinutes = 0,
                efficiencyPct = 0,
                awakeMinutes = 0,
                remMinutes = 0,
                lightMinutes = 0,
                deepMinutes = 0,
                blocks = emptyList(),
                hasStageDetails = false,
                isLatestFallback = false,
                avg30DayMinutes = null,
                avg30DayEfficiencyPct = null,
                weeklyBars = emptyList(),
                hasPermission = false,
                canAdvanceNext = safeOffset < 0,
            )
        }
        val cacheKey = if (perms.isNotEmpty()) {
            "sleep:${range.name}:$safeOffset:$today:${permSignatureFor(perms, listOf(RecordTypeCode.SLEEP_SESSION))}"
        } else {
            null
        }
        if (cacheKey != null) {
            getCached<SleepNightData>(cacheKey)?.let { return it }
        }
        // Cover the full requested range (3M = 90d, Y = 365d) and use getOverlappingRecords.
        val lookbackDays = maxOf(35L, range.daySpan)
        val queryStart = targetDate.minusDays(lookbackDays).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val queryEnd = targetDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        var hadError = false
        val allRows = safeRepoRead(emptyList(), { hadError = true }) {
            healthCacheRepository.getOverlappingRecords(RecordTypeCode.SLEEP_SESSION, queryStart, queryEnd)
        }.applySourceFilter(sourceFilter)

        // Decode once per row to avoid repeated JSON deserialization.
        val decodedById = allRows.associate { it.recordId to decode(SleepSessionPayload.serializer(), it.payloadJson) }
        val statsById = allRows.associate { it.recordId to computeSleepStats(it, decodedById[it.recordId]) }

        // Deduplicate by end date choosing the single longest session (avoids multi-app 2x sleep duration).
        val primaryByDate = allRows.groupBy { toLocalDate(it.endTimeEpochMs) }
            .mapValuesNotNull { (_, list) -> list.maxByOrNull { it.endTimeEpochMs - it.startTimeEpochMs } }

        val mainRow = primaryByDate[targetDate]
        val resolvedRow = mainRow ?: if (safeOffset == 0) primaryByDate.values.maxByOrNull { it.endTimeEpochMs } else null
        val isFallback = mainRow == null && resolvedRow != null

        val last30Stats = primaryByDate.entries
            .filter { !it.key.isAfter(targetDate) && !it.key.isBefore(targetDate.minusDays(29)) }
            .mapNotNull { (_, r) -> statsById[r.recordId] }
        val avg30Min = last30Stats.takeIf { it.isNotEmpty() }?.map { it.asleepMin }?.average()?.roundToInt()
        val avg30Eff = last30Stats.takeIf { it.isNotEmpty() }?.map { it.efficiencyPct }?.average()?.roundToInt()

        val barSpanStart = targetDate.minusDays((if (range == TimeRangePreset.WEEK) 6L else range.daySpan - 1L))
        val weeklyBars = if (range == TimeRangePreset.YEAR) {
            (0..11).map { mIdx ->
                val monthDate = targetDate.withDayOfMonth(1).minusMonths((11 - mIdx).toLong())
                val mins = primaryByDate.entries
                    .filter { it.key.year == monthDate.year && it.key.month == monthDate.month }
                    .mapNotNull { statsById[it.value.recordId]?.asleepMin?.toDouble() }
                val avgHours = mins.takeIf { it.isNotEmpty() }?.average()?.div(60.0)
                SeriesPoint(
                    epochMs = monthDate.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                    axisLabel = monthDate.format(monthFormatter),
                    fullDateLabel = monthDate.format(monthYearFormatter),
                    value = avgHours,
                    isToday = monthDate.year == today.year && monthDate.month == today.month,
                    inRange = avgHours != null && avgHours in 7.0..9.0,
                )
            }
        } else {
            generateSequence(barSpanStart) { d -> if (d < targetDate) d.plusDays(1) else null }.toList().map { d ->
                val r = primaryByDate[d]
                val min = r?.let { statsById[it.recordId]?.asleepMin?.toDouble() }
                SeriesPoint(
                    epochMs = d.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                    axisLabel = if (range == TimeRangePreset.WEEK) d.format(dayLetterFormatter) else d.dayOfMonth.toString(),
                    fullDateLabel = dateLabel(d, today),
                    value = min?.div(60.0),
                    isToday = d == today,
                    inRange = min != null && min in 420.0..540.0,
                )
            }
        }

        if (resolvedRow == null) {
            val emptyResult = SleepNightData(
                date = targetDate,
                periodLabel = periodLabel,
                startMs = 0L,
                endMs = 0L,
                inBedMinutes = 0,
                asleepMinutes = 0,
                efficiencyPct = 0,
                awakeMinutes = 0,
                remMinutes = 0,
                lightMinutes = 0,
                deepMinutes = 0,
                blocks = emptyList(),
                hasStageDetails = false,
                isLatestFallback = false,
                avg30DayMinutes = avg30Min,
                avg30DayEfficiencyPct = avg30Eff,
                weeklyBars = weeklyBars,
                hasPermission = true,
                canAdvanceNext = safeOffset < 0,
            )
            if (cacheKey != null && !hadError && currentCoroutineContext().isActive) {
                putCached(cacheKey, emptyResult, expectedEpoch)
            }
            return emptyResult
        }
        val payload = decodedById[resolvedRow.recordId]
        val stats = statsById[resolvedRow.recordId]!!
        val blocks = payload?.stages
            .orEmpty()
            .sortedBy { it.startTimeEpochMs }
            .map { SleepStageBlock(it.stage, it.startTimeEpochMs, it.endTimeEpochMs) }
        val result = SleepNightData(
            date = toLocalDate(resolvedRow.endTimeEpochMs),
            periodLabel = if (isFallback) "${dateLabel(toLocalDate(resolvedRow.endTimeEpochMs), today)} (latest)" else periodLabel,
            startMs = resolvedRow.startTimeEpochMs,
            endMs = resolvedRow.endTimeEpochMs,
            inBedMinutes = stats.inBedMin,
            asleepMinutes = stats.asleepMin,
            efficiencyPct = stats.efficiencyPct,
            awakeMinutes = stats.awakeMin,
            remMinutes = stats.remMin,
            lightMinutes = stats.lightMin,
            deepMinutes = stats.deepMin,
            blocks = blocks,
            hasStageDetails = blocks.any { it.stageCode in listOf(4, 5, 6) },
            isLatestFallback = isFallback,
            avg30DayMinutes = avg30Min,
            avg30DayEfficiencyPct = avg30Eff,
            weeklyBars = weeklyBars,
            hasPermission = true,
            canAdvanceNext = safeOffset < 0,
        )
        if (cacheKey != null && !hadError && currentCoroutineContext().isActive) {
            putCached(cacheKey, result, expectedEpoch)
        }
        return result
    }

    suspend fun loadExercisePeriod(
        range: TimeRangePreset,
        periodOffset: Int = 0,
    ): ExercisePeriodData {
        val expectedEpoch = currentCacheEpoch()
        val today = Instant.ofEpochMilli(clockEpochMs()).atZone(zoneId).toLocalDate()
        val safeOffset = periodOffset.coerceAtMost(0)
        val effectiveRange = if (range == TimeRangePreset.MONTH) TimeRangePreset.MONTH else TimeRangePreset.WEEK
        val perms = permissionMap()
        val granted = isGranted(perms, RecordTypeCode.EXERCISE_SESSION)
        val (startDate, endDate, periodLabel) = dateWindow(effectiveRange, safeOffset, today)
        val totalDays = generateSequence(startDate) { d -> if (d < endDate) d.plusDays(1) else null }.count()
        if (!granted) {
            return ExercisePeriodData(
                range = effectiveRange,
                periodOffset = safeOffset,
                periodLabel = periodLabel,
                exerciseDaysCount = 0,
                totalDaysInPeriod = totalDays,
                totalSessionsCount = 0,
                totalDurationMinutes = 0,
                totalDistanceKm = 0.0,
                totalCaloriesKcal = 0,
                dayPills = emptyList(),
                sessions = emptyList(),
                hasPermission = false,
                canAdvanceNext = safeOffset < 0,
            )
        }
        val cacheKey = if (perms.isNotEmpty()) {
            val sig = permSignatureFor(
                perms,
                listOf(
                    RecordTypeCode.EXERCISE_SESSION,
                    RecordTypeCode.DISTANCE,
                    RecordTypeCode.ACTIVE_CALORIES_BURNED,
                    RecordTypeCode.HEART_RATE,
                ),
            )
            "exercise:${effectiveRange.name}:$safeOffset:$today:$sig"
        } else {
            null
        }
        if (cacheKey != null) {
            getCached<ExercisePeriodData>(cacheKey)?.let { return it }
        }
        val queryStart = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val queryEnd = endDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        var hadError = false
        val sessionRows = safeRepoRead(emptyList(), { hadError = true }) {
            healthCacheRepository.getRecordsInRange(RecordTypeCode.EXERCISE_SESSION, queryStart, queryEnd)
        }.applySourceFilter(sourceFilter).sortedByDescending { it.startTimeEpochMs }
        val activeDays = sessionRows.map { toLocalDate(it.startTimeEpochMs) }.toSet()

        // Decode distance/kcal once and fetch HR minutes in ONE batched query (no N+1).
        val distEntries = if (isGranted(perms, RecordTypeCode.DISTANCE)) {
            safeRepoRead(emptyList(), { hadError = true }) {
                healthCacheRepository.getOverlappingRecords(RecordTypeCode.DISTANCE, queryStart, queryEnd)
            }.applySourceFilter(sourceFilter).mapNotNull { r -> decode(DistancePayload.serializer(), r.payloadJson)?.meters?.let { Triple(r, it, r.dataOriginPackage) } }
        } else emptyList()
        val kcalEntries = if (isGranted(perms, RecordTypeCode.ACTIVE_CALORIES_BURNED)) {
            safeRepoRead(emptyList(), { hadError = true }) {
                healthCacheRepository.getOverlappingRecords(RecordTypeCode.ACTIVE_CALORIES_BURNED, queryStart, queryEnd)
            }.applySourceFilter(sourceFilter).mapNotNull { r -> decode(EnergyPayload.serializer(), r.payloadJson)?.kilocalories?.let { Triple(r, it, r.dataOriginPackage) } }
        } else emptyList()
        val hrMinutes = if (isGranted(perms, RecordTypeCode.HEART_RATE)) {
            val raw = safeRepoRead(emptyList(), { hadError = true }) {
                healthCacheRepository.getHeartRateMinutes(queryStart / 60_000L, queryEnd / 60_000L)
            }
            if (sourceFilter.isSingleSourceActive || sourceFilter.isPriorityActive) {
                raw.resolveHrMinutes(sourceFilter)
            } else {
                collapseHeartRateMinutes(raw)
            }
        } else emptyList()

        val weekEnd = if (effectiveRange == TimeRangePreset.WEEK) endDate else minOf(endDate, today)
        val dayPills = (6 downTo 0).map { offset ->
            val d = weekEnd.minusDays(offset.toLong())
            ExerciseDayPill(
                date = d,
                letter = d.format(dayLetterFormatter),
                hasExercise = d in activeDays,
                isToday = d == today,
            )
        }

        val sessions = sessionRows.mapNotNull { row ->
            val p = decode(ExerciseSessionPayload.serializer(), row.payloadJson) ?: return@mapNotNull null
            val durMs = (row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L)
            val durMin = (durMs / 60_000L).toInt()
            val d = toLocalDate(row.startTimeEpochMs)
            val srpe = p.rateOfPerceivedExertion?.takeIf { it in 0f..10f }?.let { (durMin * it).roundToInt() }
            // Clip overlapping records to session bounds & dedupe by primary origin (prefer session's origin).
            val sessionDistKm = clippedSingleOriginSum(distEntries, row.startTimeEpochMs, row.endTimeEpochMs, row.dataOriginPackage)
                ?.takeIf { it > 0.0 }?.div(1000.0)
            val sessionKcal = clippedSingleOriginSum(kcalEntries, row.startTimeEpochMs, row.endTimeEpochMs, row.dataOriginPackage)
                ?.roundToInt()?.takeIf { it > 0 }
            val hrAvg = hrMinutes.filter { it.epochMinute in (row.startTimeEpochMs / 60_000L)..(row.endTimeEpochMs / 60_000L) }
                .takeIf { it.isNotEmpty() }?.map { it.avgBpm }?.average()?.roundToInt()

            ExerciseSessionCardData(
                recordId = row.recordId,
                title = p.title?.takeIf(String::isNotBlank) ?: exerciseTypeLabel(p.exerciseType),
                groupLabel = dateLabel(d, today),
                timeLabel = Instant.ofEpochMilli(row.startTimeEpochMs).atZone(zoneId).format(timeFormatter),
                durationMinutes = durMin,
                durationLabel = formatDuration(durMin),
                distanceKm = sessionDistKm,
                caloriesKcal = sessionKcal,
                srpeAu = srpe,
                avgHrBpm = hrAvg,
                hasRoute = p.routeStatus == ExerciseRouteStatus.DATA && p.routePoints.size >= 2,
                sourcePackage = row.dataOriginPackage,
            )
        }

        // Scope total distance & kcal strictly to the displayed tracked sessions (no double-counting).
        val result = ExercisePeriodData(
            range = effectiveRange,
            periodOffset = safeOffset,
            periodLabel = periodLabel,
            exerciseDaysCount = activeDays.size,
            totalDaysInPeriod = totalDays,
            totalSessionsCount = sessions.size,
            totalDurationMinutes = sessions.sumOf { it.durationMinutes },
            totalDistanceKm = sessions.sumOf { it.distanceKm ?: 0.0 },
            totalCaloriesKcal = sessions.sumOf { it.caloriesKcal ?: 0 },
            dayPills = dayPills,
            sessions = sessions,
            hasPermission = true,
            canAdvanceNext = safeOffset < 0,
        )
        if (cacheKey != null && !hadError && currentCoroutineContext().isActive) {
            putCached(cacheKey, result, expectedEpoch)
        }
        return result
    }

    suspend fun loadBloodPressurePoints(days: Long = 30): List<BloodPressurePoint> {
        val perms = permissionMap()
        if (!isGranted(perms, RecordTypeCode.BLOOD_PRESSURE)) return emptyList()
        val now = clockEpochMs()
        val start = now - days * 86_400_000L
        return runCatching {
            healthCacheRepository.getRecordsInRange(RecordTypeCode.BLOOD_PRESSURE, start, now)
        }.getOrDefault(emptyList()).applySourceFilter(sourceFilter).sortedBy { it.startTimeEpochMs }.mapNotNull { row ->
            val p = decode(BloodPressurePayload.serializer(), row.payloadJson) ?: return@mapNotNull null
            val d = toLocalDate(row.startTimeEpochMs)
            BloodPressurePoint(
                epochMs = row.startTimeEpochMs,
                axisLabel = d.format(monthDayFormatter),
                dateLabel = d.format(shortDateFormatter),
                systolic = p.systolicMmHg,
                diastolic = p.diastolicMmHg,
            )
        }
    }

    suspend fun loadGlucosePoints(days: Long = 1): List<GlucosePoint> {
        val perms = permissionMap()
        if (!isGranted(perms, RecordTypeCode.BLOOD_GLUCOSE)) return emptyList()
        val now = clockEpochMs()
        val start = now - days * 86_400_000L
        return runCatching {
            healthCacheRepository.getRecordsInRange(RecordTypeCode.BLOOD_GLUCOSE, start, now)
        }.getOrDefault(emptyList()).applySourceFilter(sourceFilter).sortedBy { it.startTimeEpochMs }.mapNotNull { row ->
            val p = decode(BloodGlucosePayload.serializer(), row.payloadJson) ?: return@mapNotNull null
            GlucosePoint(
                epochMs = row.startTimeEpochMs,
                timeLabel = Instant.ofEpochMilli(row.startTimeEpochMs).atZone(zoneId).format(timeFormatter),
                mgDl = p.millimolesPerLiter * 18.0182,
            )
        }
    }

    private suspend fun aggregateByLocalDate(
        kind: SeriesKind,
        rows: List<CachedRecordRow>,
        startDate: LocalDate,
        endDate: LocalDate,
        onError: () -> Unit,
    ): Map<LocalDate, Double> {
        val out = LinkedHashMap<LocalDate, Double>()
        val activeFilter = sourceFilter
        val filteredRows = rows.applySourceFilter(activeFilter)
        val grouped = filteredRows.groupBy { toLocalDate(it.startTimeEpochMs) }
        val dates = generateSequence(startDate) { d -> if (d < endDate) d.plusDays(1) else null }.toList()
        val aggValues = if (activeFilter.isSingleSourceActive) {
            emptyMap()
        } else {
            loadAggregateValuesInRange(kind, startDate, endDate, onError)
        }
        for (d in dates) {
            val dayRows = grouped[d].orEmpty()
            // 0. When a primary source is chosen in COMBINED_PRIORITY mode, honor it first on conflicts!
            if (activeFilter.isPriorityActive && dayRows.any { matchesSourceKey(it.dataOriginPackage, activeFilter.primaryPackage) }) {
                val primaryRows = dayRows.filter { matchesSourceKey(it.dataOriginPackage, activeFilter.primaryPackage) }
                val vals = primaryRows.mapNotNull { extractValue(kind, it) }
                val v = if (kind.isAdditive) vals.sum() else vals.takeIf { it.isNotEmpty() }?.average()
                if (v != null && v.isFinite()) {
                    out[d] = v
                    continue
                }
            }
            // 1. Prefer Health Connect's official deduplicated aggregate_bucket next!
            val aggVal = aggValues[d]
            if (aggVal != null) {
                out[d] = aggVal
                continue
            }
            // 2. Fallback: deduplicate by single primary dataOriginPackage (never sum across apps!).
            if (dayRows.isEmpty()) continue
            val byOrigin = dayRows.preferPrimaryRows(activeFilter).groupBy { it.dataOriginPackage }
            val value = if (kind.isAdditive) {
                byOrigin.values
                    .map { list -> list.mapNotNull { extractValue(kind, it) }.sum() }
                    .maxOrNull()
            } else {
                // Prefer the origin with the most readings for that day, then average its values.
                val primaryRows = byOrigin.values.maxByOrNull { it.size }.orEmpty()
                val vals = primaryRows.mapNotNull { extractValue(kind, it) }
                vals.takeIf { it.isNotEmpty() }?.average()
            }
            if (value != null && value.isFinite()) out[d] = value
        }
        return out
    }

    private fun extractValue(kind: SeriesKind, row: CachedRecordRow): Double? = when (kind) {
        SeriesKind.RESPIRATORY_RATE -> decode(RespiratoryRatePayload.serializer(), row.payloadJson)?.breathsPerMinute
        SeriesKind.SPO2 -> decode(OxygenSaturationPayload.serializer(), row.payloadJson)?.percentage
        SeriesKind.RESTING_HR -> decode(RestingHeartRatePayload.serializer(), row.payloadJson)?.beatsPerMinute?.toDouble()
        SeriesKind.HRV -> decode(HeartRateVariabilityPayload.serializer(), row.payloadJson)?.rmssdMillis
        SeriesKind.SKIN_TEMP -> {
            val p = decode(SkinTemperaturePayload.serializer(), row.payloadJson)
            p?.deltas?.takeIf { it.isNotEmpty() }?.map { it.deltaCelsius }?.average()
        }
        SeriesKind.STEPS -> decode(StepsPayload.serializer(), row.payloadJson)?.count?.toDouble()
        SeriesKind.DISTANCE -> decode(DistancePayload.serializer(), row.payloadJson)?.meters?.div(1000.0)
        SeriesKind.ACTIVE_CALORIES, SeriesKind.TOTAL_CALORIES -> decode(EnergyPayload.serializer(), row.payloadJson)?.kilocalories
        SeriesKind.FLOORS -> decode(FloorsClimbedPayload.serializer(), row.payloadJson)?.floors
        SeriesKind.ELEVATION -> decode(ElevationGainedPayload.serializer(), row.payloadJson)?.meters
        SeriesKind.VO2_MAX -> decode(Vo2MaxPayload.serializer(), row.payloadJson)?.vo2MlPerMinKg
        SeriesKind.WEIGHT -> decode(WeightPayload.serializer(), row.payloadJson)?.kilograms
        SeriesKind.BODY_FAT -> decode(BodyFatPayload.serializer(), row.payloadJson)?.percentage
        SeriesKind.LEAN_MASS, SeriesKind.BONE_MASS, SeriesKind.BODY_WATER -> decode(MassPayload.serializer(), row.payloadJson)?.kilograms
        SeriesKind.BMR -> decode(BasalMetabolicRatePayload.serializer(), row.payloadJson)?.kilocaloriesPerDay
        SeriesKind.BODY_TEMP -> decode(BodyTemperaturePayload.serializer(), row.payloadJson)?.celsius
        SeriesKind.HYDRATION -> decode(HydrationPayload.serializer(), row.payloadJson)?.liters
        SeriesKind.MINDFULNESS -> (row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L) / 60_000.0
        SeriesKind.NUTRITION -> decode(NutritionPayload.serializer(), row.payloadJson)?.energyKilocalories
        SeriesKind.HEIGHT -> decode(HeightPayload.serializer(), row.payloadJson)?.meters?.times(100.0)
        SeriesKind.STEPS_CADENCE -> decode(StepsCadencePayload.serializer(), row.payloadJson)?.samples?.takeIf { it.isNotEmpty() }?.map { it.rate }?.average()
        SeriesKind.ACTIVITY_INTENSITY -> {
            val ok = decode(ActivityIntensityPayload.serializer(), row.payloadJson) != null
            if (ok) (row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L) / 60_000.0 else null
        }
        SeriesKind.BASAL_BODY_TEMP -> decode(BodyTemperaturePayload.serializer(), row.payloadJson)?.celsius
        SeriesKind.SPEED -> decode(SpeedPayload.serializer(), row.payloadJson)?.samples?.takeIf { it.isNotEmpty() }?.map { it.metersPerSecond }?.average()
        SeriesKind.POWER -> decode(PowerPayload.serializer(), row.payloadJson)?.samples?.takeIf { it.isNotEmpty() }?.map { it.watts }?.average()
        SeriesKind.CYCLING_CADENCE -> decode(CyclingPedalingCadencePayload.serializer(), row.payloadJson)?.samples?.takeIf { it.isNotEmpty() }?.map { it.revolutionsPerMinute }?.average()
        SeriesKind.WHEELCHAIR_PUSHES -> decode(WheelchairPushesPayload.serializer(), row.payloadJson)?.count?.toDouble()
    }

    private fun buildBucketedPoints(
        kind: SeriesKind,
        range: TimeRangePreset,
        startDate: LocalDate,
        endDate: LocalDate,
        today: LocalDate,
        dailyValues: Map<LocalDate, Double>,
    ): List<SeriesPoint> {
        if (range == TimeRangePreset.YEAR) {
            return (0..11).map { mIdx ->
                val monthDate = startDate.plusMonths(mIdx.toLong())
                val vals = dailyValues.filter { it.key.year == monthDate.year && it.key.month == monthDate.month }.values
                val v = vals.takeIf { it.isNotEmpty() }?.let { if (kind.isAdditive) it.sum() else it.average() }
                SeriesPoint(
                    epochMs = monthDate.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                    axisLabel = monthDate.format(monthFormatter),
                    fullDateLabel = monthDate.format(monthYearFormatter),
                    value = v,
                    isToday = monthDate.year == today.year && monthDate.month == today.month,
                )
            }
        }
        val days = generateSequence(startDate) { d -> if (d < endDate) d.plusDays(1) else null }.toList()
        return days.map { d ->
            SeriesPoint(
                epochMs = d.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                axisLabel = if (range == TimeRangePreset.WEEK) d.format(dayLetterFormatter) else d.format(monthDayFormatter),
                fullDateLabel = dateLabel(d, today),
                value = dailyValues[d],
                isToday = d == today,
            )
        }
    }

    private fun dateWindow(range: TimeRangePreset, offset: Int, today: LocalDate): Triple<LocalDate, LocalDate, String> {
        return when (range) {
            TimeRangePreset.DAY -> {
                val d = today.plusDays(offset.toLong())
                Triple(d, d, dateLabel(d, today))
            }
            TimeRangePreset.WEEK -> {
                val end = today.plusDays(offset * 7L)
                val start = end.minusDays(6)
                val label = if (offset == 0) "This week" else "${start.format(monthDayFormatter)} – ${end.format(monthDayFormatter)}"
                Triple(start, end, label)
            }
            TimeRangePreset.MONTH -> {
                val end = today.plusDays(offset * 30L)
                val start = end.minusDays(29)
                val label = if (offset == 0) "Past 30 days" else "${start.format(monthDayFormatter)} – ${end.format(monthDayFormatter)}"
                Triple(start, end, label)
            }
            TimeRangePreset.THREE_MONTHS -> {
                val end = today.plusDays(offset * 90L)
                val start = end.minusDays(89)
                val label = if (offset == 0) "Past 3 months" else "${start.format(monthDayFormatter)} – ${end.format(monthDayFormatter)}"
                Triple(start, end, label)
            }
            TimeRangePreset.YEAR -> {
                val end = today.plusYears(offset.toLong())
                val start = end.withDayOfMonth(1).minusMonths(11)
                val label = if (offset == 0) "Past 12 months" else "${start.format(monthFormatter)} ${start.year} – ${end.format(monthFormatter)} ${end.year}"
                Triple(start, end, label)
            }
        }
    }

    private data class SleepStats(
        val inBedMin: Int,
        val asleepMin: Int,
        val awakeMin: Int,
        val remMin: Int,
        val lightMin: Int,
        val deepMin: Int,
        val efficiencyPct: Int,
    )

    private fun computeSleepStats(row: CachedRecordRow, payload: SleepSessionPayload?): SleepStats {
        val inBedMin = ((row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L) / 60_000L).toInt()
        var awake = 0
        var rem = 0
        var light = 0
        var deep = 0
        var otherAsleep = 0
        payload?.stages.orEmpty().forEach { s ->
            val min = ((s.endTimeEpochMs - s.startTimeEpochMs).coerceAtLeast(0L) / 60_000L).toInt()
            when (s.stage) {
                1, 7 -> awake += min
                4 -> light += min
                5 -> deep += min
                6 -> rem += min
                2 -> otherAsleep += min
            }
        }
        val asleep = if (rem + light + deep + otherAsleep > 0) rem + light + deep + otherAsleep else (inBedMin - awake).coerceAtLeast(0)
        val eff = if (inBedMin > 0) ((asleep * 100.0) / inBedMin).roundToInt().coerceIn(0, 100) else 0
        return SleepStats(inBedMin, asleep, awake, rem, light, deep, eff)
    }

    private fun clippedSingleOriginSum(
        entries: List<Triple<CachedRecordRow, Double, String>>,
        windowStart: Long,
        windowEnd: Long,
        preferredOrigin: String,
    ): Double? {
        val overlapping = entries.mapNotNull { (row, rawVal, origin) ->
            val overlapStart = maxOf(row.startTimeEpochMs, windowStart)
            val overlapEnd = minOf(row.endTimeEpochMs, windowEnd)
            if (overlapEnd <= overlapStart) return@mapNotNull null
            val totalDur = (row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(1L).toDouble()
            val fraction = ((overlapEnd - overlapStart).toDouble() / totalDur).coerceIn(0.0, 1.0)
            origin to (rawVal * fraction)
        }
        if (overlapping.isEmpty()) return null
        val byOrigin = overlapping.groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }
        return byOrigin[preferredOrigin] ?: byOrigin.values.maxOrNull()
    }

    private fun dateLabel(d: LocalDate, today: LocalDate): String = when (d) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> d.format(shortDateFormatter)
    }

    private fun toLocalDate(epochMs: Long): LocalDate =
        Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate()

    private fun <T> decode(serializer: KSerializer<T>, raw: String): T? =
        runCatching { RecordPayloadCodec.decode(serializer, raw) }.getOrNull()

    companion object {
        const val MAX_CACHE_ENTRIES = 32

        fun aggregateKeyFor(kind: SeriesKind): AggregateMetricKey? = when (kind) {
            SeriesKind.STEPS -> AggregateMetricKey.STEPS_COUNT
            SeriesKind.DISTANCE -> AggregateMetricKey.DISTANCE_METERS
            SeriesKind.ACTIVE_CALORIES -> AggregateMetricKey.ACTIVE_CALORIES_KCAL
            SeriesKind.TOTAL_CALORIES -> AggregateMetricKey.TOTAL_CALORIES_KCAL
            SeriesKind.FLOORS -> AggregateMetricKey.FLOORS_CLIMBED
            SeriesKind.ELEVATION -> AggregateMetricKey.ELEVATION_GAINED_METERS
            SeriesKind.HYDRATION -> AggregateMetricKey.HYDRATION_LITERS
            SeriesKind.MINDFULNESS -> AggregateMetricKey.MINDFULNESS_DURATION_SECONDS
            SeriesKind.RESTING_HR -> AggregateMetricKey.RESTING_HEART_RATE_AVG_BPM
            else -> null
        }

        fun resolveHrMax(profile: LocalUserProfile): Pair<Int, String> {
            profile.measuredHrMaxBpm?.takeIf { it in 120..230 }?.let { return it to "Measured HRmax" }
            profile.ageYears?.takeIf { it in 10..100 }?.let {
                return (208.0 - 0.7 * it).roundToInt() to "Tanaka (208 − 0.7 × age)"
            }
            return 190 to "Default estimate (set age in You)"
        }

        fun zoneForBpm(bpm: Int, hrMax: Int): Int {
            val pct = bpm.toDouble() / hrMax.coerceAtLeast(1)
            return when {
                pct >= 0.85 -> 3
                pct >= 0.70 -> 2
                pct >= 0.60 -> 1
                else -> 0
            }
        }

        /**
         * Collapses per-source `heart_rate_minutes` rows sharing the same `epochMinute` using
         * sample-count-weighted averaging to prevent 2×+ zone inflation and zig-zag spikes.
         */
        fun collapseHeartRateMinutes(rows: List<CachedHeartRateMinute>): List<CachedHeartRateMinute> =
            rows.groupBy { it.epochMinute }
                .entries
                .sortedBy { it.key }
                .map { (minute, list) ->
                    if (list.size == 1) {
                        list.first()
                    } else {
                        val totalSamples = list.sumOf { it.sampleCount.coerceAtLeast(1) }
                        val weightedAvg = list.sumOf { it.avgBpm * it.sampleCount.coerceAtLeast(1) } / totalSamples
                        CachedHeartRateMinute(
                            epochMinute = minute,
                            dataOriginPackage = "merged",
                            minBpm = list.minOf { it.minBpm },
                            maxBpm = list.maxOf { it.maxBpm },
                            avgBpm = weightedAvg,
                            sampleCount = totalSamples,
                        )
                    }
                }

        fun computePersonalRange(values: List<Double>): PersonalRange? {
            val clean = values.filter { it.isFinite() }.sorted()
            if (clean.size < 3) return null
            val lowIdx = floor((clean.size - 1) * 0.15).toInt().coerceIn(0, clean.lastIndex)
            val highIdx = ceil((clean.size - 1) * 0.85).toInt().coerceIn(0, clean.lastIndex)
            return PersonalRange(clean[lowIdx], clean[highIdx])
        }

        fun formatValue(v: Double, decimals: Int): String =
            if (decimals <= 0) String.format(Locale.US, "%,d", v.roundToInt())
            else String.format(Locale.US, "%.${decimals}f", v)

        fun formatDuration(minutes: Int): String {
            val h = minutes / 60
            val m = minutes % 60
            return when {
                h > 0 && m > 0 -> "${h}h ${m}m"
                h > 0 -> "${h}h"
                else -> "${m}m"
            }
        }

        fun exerciseTypeLabel(type: Int): String = when (type) {
            2 -> "Badminton"
            5 -> "Basketball"
            8 -> "Cycling"
            10 -> "Boot camp"
            25 -> "Elliptical"
            29 -> "HIIT"
            37 -> "Hiking"
            53 -> "Rowing"
            56 -> "Run"
            70 -> "Strength training"
            74 -> "Swimming"
            79 -> "Walking"
            83 -> "Yoga"
            else -> "Workout"
        }
    }
}

private inline fun <K, V, R : Any> Map<K, V>.mapValuesNotNull(transform: (Map.Entry<K, V>) -> R?): Map<K, R> {
    val out = LinkedHashMap<K, R>()
    for (entry in entries) {
        val v = transform(entry)
        if (v != null) out[entry.key] = v
    }
    return out
}
