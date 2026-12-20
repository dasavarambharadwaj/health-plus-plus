package io.github.dasavarambharadwaj.healthplusplus.healthdata.sync

import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateMinuteDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateMinuteEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordEntryDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordEntryEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode

data class HeartRateRollupResult(
    val minutesWritten: Int,
    val minutesDeleted: Int,
)

/**
 * Pure local per-minute heart rate rollup calculator (`E01-REQ-12b`, `AD-3`).
 * Reads strictly from cached `record_entries` and makes zero Health Connect calls.
 */
class HeartRateMinuteRollup(
    private val recordEntryDao: RecordEntryDao,
    private val heartRateMinuteDao: HeartRateMinuteDao,
) {
    /**
     * Recomputes `heart_rate_minutes` for every merged minute range affected by inserted,
     * updated, or deleted `HeartRateRecord` rows. Removes stale minute rows cleanly.
     */
    suspend fun recomputeSpans(spansEpochMs: List<LongRange>): HeartRateRollupResult {
        val mergedMinutes = mergeMinuteRanges(spansEpochMs)
        if (mergedMinutes.isEmpty()) {
            return HeartRateRollupResult(minutesWritten = 0, minutesDeleted = 0)
        }
        var totalWritten = 0
        var totalDeleted = 0
        for (minuteRange in mergedMinutes) {
            val queryStartMs = minuteRange.first * MILLIS_PER_MINUTE
            val queryEndMs = (minuteRange.last + 1L) * MILLIS_PER_MINUTE - 1L
            val overlappingRows = recordEntryDao.findOverlappingByType(
                typeCode = RecordTypeCode.HEART_RATE.code,
                startEpochMs = queryStartMs,
                endEpochMs = queryEndMs,
            )
            val computed = computeMinutes(
                entries = overlappingRows,
                startMinute = minuteRange.first,
                endMinute = minuteRange.last,
            )
            totalDeleted += heartRateMinuteDao.deleteInRange(
                startMinute = minuteRange.first,
                endMinute = minuteRange.last,
            )
            if (computed.isNotEmpty()) {
                heartRateMinuteDao.replaceAll(computed)
                totalWritten += computed.size
            }
        }
        return HeartRateRollupResult(
            minutesWritten = totalWritten,
            minutesDeleted = totalDeleted,
        )
    }

    companion object {
        const val MILLIS_PER_MINUTE: Long = 60_000L

        /**
         * Returns the inclusive epoch-ms span covering both the record's start/end bounds and any
         * sample timestamps inside its payload.
         */
        fun spanForEntry(entry: RecordEntryEntity): LongRange {
            var minMs = minOf(entry.startTimeEpochMs, entry.endTimeEpochMs)
            var maxMs = maxOf(entry.startTimeEpochMs, entry.endTimeEpochMs)
            val payload = try {
                RecordPayloadCodec.decodeHeartRate(entry.payloadJson)
            } catch (_: Throwable) {
                null
            }
            if (payload != null) {
                for (sample in payload.samples) {
                    if (sample.timeEpochMs < minMs) minMs = sample.timeEpochMs
                    if (sample.timeEpochMs > maxMs) maxMs = sample.timeEpochMs
                }
            }
            return minMs..maxMs
        }

        internal fun mergeMinuteRanges(spansEpochMs: List<LongRange>): List<LongRange> {
            val minuteRanges = spansEpochMs
                .filter { !it.isEmpty() }
                .map { range ->
                    Math.floorDiv(range.first, MILLIS_PER_MINUTE)..Math.floorDiv(range.last, MILLIS_PER_MINUTE)
                }
                .sortedBy { it.first }
            if (minuteRanges.isEmpty()) return emptyList()
            val merged = mutableListOf<LongRange>()
            var current = minuteRanges.first()
            for (i in 1 until minuteRanges.size) {
                val next = minuteRanges[i]
                if (next.first <= current.last + 1L) {
                    current = current.first..maxOf(current.last, next.last)
                } else {
                    merged.add(current)
                    current = next
                }
            }
            merged.add(current)
            return merged
        }

        fun computeMinutes(
            entries: List<RecordEntryEntity>,
            startMinute: Long,
            endMinute: Long,
        ): List<HeartRateMinuteEntity> {
            data class MinuteKey(val epochMinute: Long, val dataOriginPackage: String)
            class Accumulator(
                var minBpm: Long,
                var maxBpm: Long,
                var sumBpm: Long,
                var count: Int,
            )

            val buckets = linkedMapOf<MinuteKey, Accumulator>()
            for (entry in entries) {
                if (entry.typeCode != RecordTypeCode.HEART_RATE.code) continue
                val payload = try {
                    RecordPayloadCodec.decodeHeartRate(entry.payloadJson)
                } catch (_: Throwable) {
                    continue
                }
                for (sample in payload.samples) {
                    if (sample.beatsPerMinute <= 0L) continue
                    val epochMinute = Math.floorDiv(sample.timeEpochMs, MILLIS_PER_MINUTE)
                    if (epochMinute < startMinute || epochMinute > endMinute) continue
                    val key = MinuteKey(epochMinute, entry.dataOriginPackage)
                    val acc = buckets[key]
                    if (acc == null) {
                        buckets[key] = Accumulator(
                            minBpm = sample.beatsPerMinute,
                            maxBpm = sample.beatsPerMinute,
                            sumBpm = sample.beatsPerMinute,
                            count = 1,
                        )
                    } else {
                        if (sample.beatsPerMinute < acc.minBpm) acc.minBpm = sample.beatsPerMinute
                        if (sample.beatsPerMinute > acc.maxBpm) acc.maxBpm = sample.beatsPerMinute
                        acc.sumBpm += sample.beatsPerMinute
                        acc.count += 1
                    }
                }
            }

            return buckets.entries
                .sortedWith(
                    compareBy<Map.Entry<MinuteKey, Accumulator>>(
                        { it.key.epochMinute },
                        { it.key.dataOriginPackage },
                    ),
                )
                .map { (key, acc) ->
                    HeartRateMinuteEntity(
                        epochMinute = key.epochMinute,
                        dataOriginPackage = key.dataOriginPackage,
                        minBpm = acc.minBpm.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
                        maxBpm = acc.maxBpm.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
                        avgBpm = acc.sumBpm.toDouble() / acc.count.toDouble(),
                        sampleCount = acc.count,
                    )
                }
        }
    }
}
