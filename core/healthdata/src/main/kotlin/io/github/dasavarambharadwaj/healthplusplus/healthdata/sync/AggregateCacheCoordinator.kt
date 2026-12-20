package io.github.dasavarambharadwaj.healthplusplus.healthdata.sync

import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.AggregateBucketDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.AggregateBucketEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.AggregateBucketPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionGroup
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataError
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataResult
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class AggregateRefreshResult(
    val metricsUpdated: Int,
    val daysUpdated: Int,
    val error: HealthDataError? = null,
)

data class AggregateChangeEvent(
    val typeCode: RecordTypeCode,
    val startEpochMs: Long,
    val endEpochMs: Long,
)

/**
 * Coordinates whole-day `aggregate()` caching (`E01-REQ-12`, `AD-3`):
 * - 7-day bucket TTL
 * - Today's `TOTAL_CALORIES_KCAL` invalidated every pull
 * - `WEIGHT`, `HEIGHT`, and `BASAL_METABOLIC_RATE` changes invalidate `[affectedDate..today]`
 * - Unknown deletions invalidate the affected cached metric range cleanly
 */
class AggregateCacheCoordinator(
    private val aggregateBucketDao: AggregateBucketDao,
    private val dataSource: SyncDataSource,
    private val config: SyncConfig = SyncConfig(),
) {
    /**
     * Applies invalidations for today's total calories, changed record spans, and unknown
     * deletions, returning the map of dates -> metrics that should be re-aggregated.
     */
    suspend fun applyInvalidations(
        grantedTypes: Set<RecordTypeCode>,
        changes: List<AggregateChangeEvent>,
        unknownDeleteAreas: Set<String>,
        today: LocalDate,
        zoneId: ZoneId,
        invalidateTodayTotalCalories: Boolean = true,
    ): Map<LocalDate, Set<AggregateMetricKey>> {
        val refreshByDate = mutableMapOf<LocalDate, MutableSet<AggregateMetricKey>>()

        fun schedule(date: LocalDate, metric: AggregateMetricKey) {
            if (metric.requiredType in grantedTypes) {
                refreshByDate.getOrPut(date) { linkedSetOf() }.add(metric)
            }
        }

        // Always expire today's TOTAL_CALORIES_KCAL on every active pull (rows stay until refreshed).
        if (invalidateTodayTotalCalories && RecordTypeCode.TOTAL_CALORIES_BURNED in grantedTypes) {
            aggregateBucketDao.markExpired(
                metricType = AggregateMetricKey.TOTAL_CALORIES_KCAL.storageKey,
                localDate = today.toString(),
            )
            schedule(today, AggregateMetricKey.TOTAL_CALORIES_KCAL)
        }

        val oldestRefreshDate = today.minusDays((config.historyBackfillDays - 1).coerceAtLeast(0).toLong())

        for (change in changes) {
            val startRaw = Instant.ofEpochMilli(minOf(change.startEpochMs, change.endEpochMs))
                .atZone(zoneId)
                .toLocalDate()
            val endRaw = Instant.ofEpochMilli(maxOf(change.startEpochMs, change.endEpochMs))
                .atZone(zoneId)
                .toLocalDate()

            val directMetrics = AggregateMetricKey.metricsForType(change.typeCode)
            if (directMetrics.isNotEmpty()) {
                val clampedStart = if (startRaw.isBefore(oldestRefreshDate)) oldestRefreshDate else startRaw
                val clampedEnd = if (endRaw.isAfter(today)) today else endRaw
                var cursor = clampedStart
                while (!cursor.isAfter(clampedEnd)) {
                    for (metric in directMetrics) {
                        aggregateBucketDao.markExpired(metric.storageKey, cursor.toString())
                        schedule(cursor, metric)
                    }
                    cursor = cursor.plusDays(1)
                }
            }

            if (change.typeCode in BODY_TYPES_INVALIDATING_CALORIES) {
                val affectedStartIso = startRaw.toString()
                for (calorieMetric in CALORIE_DEPENDENTS) {
                    aggregateBucketDao.markExpiredFromDate(calorieMetric.storageKey, affectedStartIso)
                }
                val refreshStart = if (startRaw.isBefore(oldestRefreshDate)) oldestRefreshDate else startRaw
                if (!refreshStart.isAfter(today)) {
                    var cursor = refreshStart
                    while (!cursor.isAfter(today)) {
                        for (calorieMetric in CALORIE_DEPENDENTS) {
                            schedule(cursor, calorieMetric)
                        }
                        cursor = cursor.plusDays(1)
                    }
                }
            }
        }

        if (unknownDeleteAreas.isNotEmpty()) {
            val existingBuckets = aggregateBucketDao.getAll()
            val metricsToWipe = linkedSetOf<AggregateMetricKey>()
            for (area in unknownDeleteAreas) {
                if (area == HealthPermissionGroup.BODY_COMPOSITION.name) {
                    metricsToWipe.addAll(CALORIE_DEPENDENTS)
                }
                for (metric in AggregateMetricKey.entries) {
                    if (metric.requiredType.permissionArea == area) {
                        metricsToWipe.add(metric)
                    }
                }
            }
            for (metric in metricsToWipe) {
                val cachedDates = existingBuckets
                    .asSequence()
                    .filter { it.metricType == metric.storageKey }
                    .mapNotNull { runCatching { LocalDate.parse(it.localDate) }.getOrNull() }
                    .toList()
                aggregateBucketDao.markExpiredByMetric(metric.storageKey)
                for (date in cachedDates) {
                    schedule(date, metric)
                }
            }
        }

        return refreshByDate
    }

    suspend fun refreshBuckets(
        grantedTypes: Set<RecordTypeCode>,
        requestedByDate: Map<LocalDate, Set<AggregateMetricKey>>,
        today: LocalDate,
        nowEpochMs: Long,
        zoneId: ZoneId,
    ): AggregateRefreshResult {
        val existingBuckets = aggregateBucketDao.getAll()
            .associateBy { it.metricType to it.localDate }

        val neededByDate = mutableMapOf<LocalDate, MutableSet<AggregateMetricKey>>()

        fun enqueue(date: LocalDate, metric: AggregateMetricKey) {
            if (metric.requiredType in grantedTypes) {
                neededByDate.getOrPut(date) { linkedSetOf() }.add(metric)
            }
        }

        // Ensure today's granted metrics are populated if missing or expired.
        val todayIso = today.toString()
        for (metric in AggregateMetricKey.entries) {
            if (metric.requiredType !in grantedTypes) continue
            val existing = existingBuckets[metric.storageKey to todayIso]
            if (existing == null || existing.expiresEpochMs <= nowEpochMs) {
                enqueue(today, metric)
            }
        }

        // Re-fetch expired buckets (weekly TTL) for granted types.
        for (bucket in existingBuckets.values) {
            if (bucket.expiresEpochMs <= nowEpochMs) {
                val metric = AggregateMetricKey.fromStorageKey(bucket.metricType) ?: continue
                val date = runCatching { LocalDate.parse(bucket.localDate) }.getOrNull() ?: continue
                enqueue(date, metric)
            }
        }

        // Re-fetch invalidated / changed dates.
        for ((date, metrics) in requestedByDate) {
            for (metric in metrics) {
                enqueue(date, metric)
            }
        }

        if (neededByDate.isEmpty()) {
            return AggregateRefreshResult(metricsUpdated = 0, daysUpdated = 0)
        }

        var metricsUpdated = 0
        var daysUpdated = 0
        var lastError: HealthDataError? = null

        val sortedDates = neededByDate.keys.sortedDescending()
        for (date in sortedDates) {
            val metrics = neededByDate[date] ?: continue
            val startEpochMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val endEpochMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
            val result = dataSource.aggregateDay(
                localDateIso = date.toString(),
                startEpochMs = startEpochMs,
                endEpochMs = endEpochMs,
                zoneId = zoneId,
                metrics = metrics,
            )
            when (result) {
                is HealthDataResult.Success -> {
                    val values = result.value
                    val returnedMetrics = values.mapTo(mutableSetOf()) { it.metric }
                    if (values.isNotEmpty()) {
                        daysUpdated += 1
                    }
                    for (value in values) {
                        val payload = AggregateBucketPayload(
                            metricType = value.metric.storageKey,
                            doubleValue = value.doubleValue,
                            longValue = value.longValue,
                            unit = value.metric.unit,
                            dataOrigins = value.dataOrigins,
                        )
                        aggregateBucketDao.replace(
                            AggregateBucketEntity(
                                bucketKey = bucketKey(value.metric, date.toString()),
                                metricType = value.metric.storageKey,
                                localDate = date.toString(),
                                valueJson = RecordPayloadCodec.encodeAggregateBucket(payload),
                                computedEpochMs = nowEpochMs,
                                expiresEpochMs = nowEpochMs + config.aggregateTtlMs,
                            ),
                        )
                        metricsUpdated += 1
                    }
                    // Post-success cleanup: remove any previously cached row for a requested
                    // metric that Health Connect returned empty (e.g., deleted records).
                    for (requestedMetric in metrics) {
                        if (requestedMetric !in returnedMetrics) {
                            aggregateBucketDao.delete(requestedMetric.storageKey, date.toString())
                        }
                    }
                }
                is HealthDataResult.Failure -> {
                    when (result.error) {
                        is HealthDataError.RateLimited,
                        is HealthDataError.PermissionDenied,
                        -> {
                            return AggregateRefreshResult(
                                metricsUpdated = metricsUpdated,
                                daysUpdated = daysUpdated,
                                error = result.error,
                            )
                        }
                        else -> {
                            lastError = result.error
                        }
                    }
                }
            }
        }

        return AggregateRefreshResult(
            metricsUpdated = metricsUpdated,
            daysUpdated = daysUpdated,
            error = lastError,
        )
    }

    companion object {
        val BODY_TYPES_INVALIDATING_CALORIES: Set<RecordTypeCode> = setOf(
            RecordTypeCode.WEIGHT,
            RecordTypeCode.HEIGHT,
            RecordTypeCode.BASAL_METABOLIC_RATE,
        )

        val CALORIE_DEPENDENTS: List<AggregateMetricKey> = listOf(
            AggregateMetricKey.TOTAL_CALORIES_KCAL,
            AggregateMetricKey.BASAL_CALORIES_KCAL,
        )

        fun bucketKey(metric: AggregateMetricKey, localDateIso: String): String =
            "${metric.storageKey}:$localDateIso"
    }
}
