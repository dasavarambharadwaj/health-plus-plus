package io.github.dasavarambharadwaj.healthplusplus.healthdata

import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.AggregateBucketEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.AggregateBucketPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateSamplePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordEntryEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthConnectAvailability
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthFeatureFlag
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionGroup
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataError
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataResult
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.AggregateCacheCoordinator
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.AggregateChangeEvent
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.AggregateMetricKey
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.AggregateMetricValue
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.ChangesPageData
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.HeartRateMinuteRollup
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.RecordsPageData
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncConfig
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncDataSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class AggregateAndHeartRateRollupTest {

    private val utc: ZoneId = ZoneId.of("UTC")
    private val today: LocalDate = LocalDate.of(2026, 12, 20)
    private val dayMinus1: LocalDate = today.minusDays(1)
    private val dayMinus2: LocalDate = today.minusDays(2)
    private val nowMs: Long = today.atStartOfDay(utc).toInstant().toEpochMilli() + 12L * 3_600_000L

    @Test
    fun aggregateCacheStoresDedupedTotalsInvalidatesTodayCaloriesBodySpansAndUnknownDeletes() = runTest {
        SqliteTestCache().use { cache ->
            val config = SyncConfig(aggregateTtlMs = 7L * 24L * 60L * 60L * 1000L)
            val source = FakeAggregateDataSource(
                responses = mutableMapOf(
                    dayMinus2.toString() to listOf(
                        AggregateMetricValue(AggregateMetricKey.STEPS_COUNT, longValue = 6_200L, dataOrigins = listOf("com.phone", "com.watch")),
                        AggregateMetricValue(AggregateMetricKey.TOTAL_CALORIES_KCAL, doubleValue = 2_100.0),
                        AggregateMetricValue(AggregateMetricKey.BASAL_CALORIES_KCAL, doubleValue = 1_500.0),
                    ),
                    dayMinus1.toString() to listOf(
                        AggregateMetricValue(AggregateMetricKey.STEPS_COUNT, longValue = 8_000L),
                        AggregateMetricValue(AggregateMetricKey.TOTAL_CALORIES_KCAL, doubleValue = 2_300.0),
                        AggregateMetricValue(AggregateMetricKey.BASAL_CALORIES_KCAL, doubleValue = 1_500.0),
                    ),
                    today.toString() to listOf(
                        AggregateMetricValue(AggregateMetricKey.STEPS_COUNT, longValue = 4_000L),
                        AggregateMetricValue(AggregateMetricKey.TOTAL_CALORIES_KCAL, doubleValue = 1_200.0),
                        AggregateMetricValue(AggregateMetricKey.BASAL_CALORIES_KCAL, doubleValue = 800.0),
                    ),
                ),
            )
            val coordinator = AggregateCacheCoordinator(cache.aggregateBucketDao, source, config)
            val granted = setOf(
                RecordTypeCode.STEPS,
                RecordTypeCode.TOTAL_CALORIES_BURNED,
                RecordTypeCode.BASAL_METABOLIC_RATE,
                RecordTypeCode.WEIGHT,
                RecordTypeCode.HEIGHT,
            )

            // Multi-day phone + wearable overlap: insert overlapping raw rows (4500 + 4500 = 9000);
            // cached aggregate must hold Health Connect's deduped 6200, NOT raw sum 9000.
            val dayMinus2StartMs = dayMinus2.atStartOfDay(utc).toInstant().toEpochMilli() + 3_600_000L
            cache.recordEntryDao.replaceAll(
                listOf(
                    RecordEntryEntity(
                        recordId = "steps-phone-d2",
                        typeCode = RecordTypeCode.STEPS.code,
                        dataOriginPackage = "com.phone",
                        recordingMethod = 2,
                        startTimeEpochMs = dayMinus2StartMs,
                        endTimeEpochMs = dayMinus2StartMs + 600_000L,
                        lastModifiedEpochMs = dayMinus2StartMs + 600_000L,
                        payloadVersion = 1,
                        payloadJson = RecordPayloadCodec.encode(StepsPayload.serializer(), StepsPayload(4_500L)),
                    ),
                    RecordEntryEntity(
                        recordId = "steps-watch-d2",
                        typeCode = RecordTypeCode.STEPS.code,
                        dataOriginPackage = "com.watch",
                        recordingMethod = 2,
                        startTimeEpochMs = dayMinus2StartMs,
                        endTimeEpochMs = dayMinus2StartMs + 600_000L,
                        lastModifiedEpochMs = dayMinus2StartMs + 600_000L,
                        payloadVersion = 1,
                        payloadJson = RecordPayloadCodec.encode(StepsPayload.serializer(), StepsPayload(4_500L)),
                    ),
                ),
            )
            val req = mapOf(
                dayMinus2 to setOf(AggregateMetricKey.STEPS_COUNT, AggregateMetricKey.TOTAL_CALORIES_KCAL, AggregateMetricKey.BASAL_CALORIES_KCAL),
                dayMinus1 to setOf(AggregateMetricKey.STEPS_COUNT, AggregateMetricKey.TOTAL_CALORIES_KCAL, AggregateMetricKey.BASAL_CALORIES_KCAL),
                today to setOf(AggregateMetricKey.STEPS_COUNT, AggregateMetricKey.TOTAL_CALORIES_KCAL, AggregateMetricKey.BASAL_CALORIES_KCAL),
            )
            coordinator.refreshBuckets(granted, req, today, nowMs, utc)
            val d2Steps = RecordPayloadCodec.decodeAggregateBucket(
                cache.aggregateBucketDao.find(AggregateMetricKey.STEPS_COUNT.storageKey, dayMinus2.toString())!!.valueJson,
            )
            assertEquals(6_200L, d2Steps.longValue)
            assertEquals(listOf("com.phone", "com.watch"), d2Steps.dataOrigins)

            // Today's TOTAL_CALORIES_KCAL expired every pull; unexpired past day stays cached.
            source.calls.clear()
            source.responses[today.toString()] = listOf(
                AggregateMetricValue(AggregateMetricKey.TOTAL_CALORIES_KCAL, doubleValue = 1_350.0),
            )
            val nextReq = coordinator.applyInvalidations(granted, emptyList(), emptySet(), today, utc)
            coordinator.refreshBuckets(granted, nextReq, today, nowMs + 60_000L, utc)
            assertEquals(listOf(today.toString() to setOf(AggregateMetricKey.TOTAL_CALORIES_KCAL)), source.calls)
            val todayCal = RecordPayloadCodec.decodeAggregateBucket(
                cache.aggregateBucketDao.find(AggregateMetricKey.TOTAL_CALORIES_KCAL.storageKey, today.toString())!!.valueJson,
            )
            assertEquals(1_350.0, todayCal.doubleValue!!, 0.001)

            // WEIGHT change on dayMinus1 expires (expiresEpochMs == 0) [dayMinus1..today] without deleting rows.
            val weightMs = dayMinus1.atStartOfDay(utc).toInstant().toEpochMilli() + 3_600_000L
            val weightInv = coordinator.applyInvalidations(
                grantedTypes = granted,
                changes = listOf(AggregateChangeEvent(RecordTypeCode.WEIGHT, weightMs, weightMs)),
                unknownDeleteAreas = emptySet(),
                today = today,
                zoneId = utc,
            )
            assertTrue(
                cache.aggregateBucketDao.find(AggregateMetricKey.TOTAL_CALORIES_KCAL.storageKey, dayMinus2.toString())!!.expiresEpochMs > 0L,
            )
            assertEquals(
                0L,
                cache.aggregateBucketDao.find(AggregateMetricKey.TOTAL_CALORIES_KCAL.storageKey, dayMinus1.toString())!!.expiresEpochMs,
            )
            assertEquals(
                0L,
                cache.aggregateBucketDao.find(AggregateMetricKey.BASAL_CALORIES_KCAL.storageKey, dayMinus1.toString())!!.expiresEpochMs,
            )
            assertEquals(
                0L,
                cache.aggregateBucketDao.find(AggregateMetricKey.TOTAL_CALORIES_KCAL.storageKey, today.toString())!!.expiresEpochMs,
            )
            assertTrue(AggregateMetricKey.TOTAL_CALORIES_KCAL in weightInv[dayMinus1].orEmpty())
            assertTrue(AggregateMetricKey.BASAL_CALORIES_KCAL in weightInv[today].orEmpty())

            // Simulated RateLimited keeps expired rows intact so the next sync retries and refreshes them.
            source.failWith = HealthDataError.RateLimited
            val rlRes = coordinator.refreshBuckets(granted, weightInv, today, nowMs, utc)
            assertEquals(HealthDataError.RateLimited, rlRes.error)
            assertEquals(
                0L,
                cache.aggregateBucketDao.find(AggregateMetricKey.TOTAL_CALORIES_KCAL.storageKey, dayMinus1.toString())!!.expiresEpochMs,
            )
            source.failWith = null
            source.calls.clear()
            coordinator.refreshBuckets(granted, emptyMap(), today, nowMs, utc)
            assertTrue(source.calls.any { it.first == dayMinus1.toString() && AggregateMetricKey.TOTAL_CALORIES_KCAL in it.second })
            assertTrue(
                cache.aggregateBucketDao.find(AggregateMetricKey.TOTAL_CALORIES_KCAL.storageKey, dayMinus1.toString())!!.expiresEpochMs > nowMs,
            )

            // Re-populate and expire dayMinus2 beyond 7-day TTL.
            cache.aggregateBucketDao.replace(
                AggregateBucketEntity(
                    bucketKey = AggregateCacheCoordinator.bucketKey(AggregateMetricKey.STEPS_COUNT, dayMinus2.toString()),
                    metricType = AggregateMetricKey.STEPS_COUNT.storageKey,
                    localDate = dayMinus2.toString(),
                    valueJson = RecordPayloadCodec.encodeAggregateBucket(
                        AggregateBucketPayload(AggregateMetricKey.STEPS_COUNT.storageKey, longValue = 1L, unit = "count"),
                    ),
                    computedEpochMs = 0L,
                    expiresEpochMs = nowMs - 1L,
                ),
            )
            source.calls.clear()
            coordinator.refreshBuckets(granted, emptyMap(), today, nowMs, utc)
            assertTrue(source.calls.any { it.first == dayMinus2.toString() && AggregateMetricKey.STEPS_COUNT in it.second })

            // Unknown delete in BODY_COMPOSITION marks all cached TOTAL_CALORIES_KCAL and BASAL_CALORIES_KCAL expired.
            coordinator.applyInvalidations(
                grantedTypes = granted,
                changes = emptyList(),
                unknownDeleteAreas = setOf(HealthPermissionGroup.BODY_COMPOSITION.name),
                today = today,
                zoneId = utc,
            )
            assertTrue(
                cache.aggregateBucketDao.getAll()
                    .filter {
                        it.metricType == AggregateMetricKey.TOTAL_CALORIES_KCAL.storageKey ||
                            it.metricType == AggregateMetricKey.BASAL_CALORIES_KCAL.storageKey
                    }
                    .all { it.expiresEpochMs == 0L },
            )
            // Post-success cleanup removes a previously cached row when aggregateDay returns empty for it.
            source.responses[dayMinus1.toString()] = emptyList()
            coordinator.refreshBuckets(
                granted,
                mapOf(dayMinus1 to setOf(AggregateMetricKey.TOTAL_CALORIES_KCAL)),
                today,
                nowMs,
                utc,
            )
            assertNull(
                cache.aggregateBucketDao.find(AggregateMetricKey.TOTAL_CALORIES_KCAL.storageKey, dayMinus1.toString()),
            )
        }
    }

    @Test
    fun heartRateRollupsHandle1HzInsertUpdateShiftAndDeleteAcrossOrigins() = runTest {
        SqliteTestCache().use { cache ->
            val rollup = HeartRateMinuteRollup(cache.recordEntryDao, cache.heartRateMinuteDao)
            val m0 = 29_000_000L
            val m0Ms = m0 * 60_000L
            val m1Ms = (m0 + 1L) * 60_000L

            // 1 Hz samples across 2 minutes from watch + 1 overlapping minute from phone.
            val watchSamples = (0 until 60).map { s -> HeartRateSamplePayload(m0Ms + s * 1_000L, 60L + s) } +
                (0 until 60).map { s -> HeartRateSamplePayload(m1Ms + s * 1_000L, 120L) }
            val phoneSamples = (0 until 60).map { s -> HeartRateSamplePayload(m0Ms + s * 1_000L, 70L) }

            val watchRec = hrEntity("hr-watch", "com.example.watch", m0Ms, m1Ms + 59_000L, watchSamples)
            val phoneRec = hrEntity("hr-phone", "com.example.phone", m0Ms, m0Ms + 59_000L, phoneSamples)
            cache.recordEntryDao.replaceAll(listOf(watchRec, phoneRec))

            rollup.recomputeSpans(
                listOf(
                    HeartRateMinuteRollup.spanForEntry(watchRec),
                    HeartRateMinuteRollup.spanForEntry(phoneRec),
                ),
            )
            val inserted = cache.heartRateMinuteDao.findInRange(m0, m0 + 2)
            assertEquals(3, inserted.size)
            val phoneM0 = inserted.first { it.epochMinute == m0 && it.dataOriginPackage == "com.example.phone" }
            assertEquals(70, phoneM0.minBpm)
            assertEquals(70, phoneM0.maxBpm)
            assertEquals(70.0, phoneM0.avgBpm, 0.001)
            assertEquals(60, phoneM0.sampleCount)

            val watchM0 = inserted.first { it.epochMinute == m0 && it.dataOriginPackage == "com.example.watch" }
            assertEquals(60, watchM0.minBpm)
            assertEquals(119, watchM0.maxBpm)
            assertEquals(89.5, watchM0.avgBpm, 0.001)
            assertEquals(60, watchM0.sampleCount)

            // Update watch record to drop m1 and move to m2 -> m1 stale minute removed, m2 computed.
            val m2Ms = (m0 + 2L) * 60_000L
            val updatedWatch = hrEntity(
                "hr-watch",
                "com.example.watch",
                m2Ms,
                m2Ms + 59_000L,
                (0 until 60).map { s -> HeartRateSamplePayload(m2Ms + s * 1_000L, 100L) },
            )
            val oldSpan = HeartRateMinuteRollup.spanForEntry(watchRec)
            cache.recordEntryDao.replaceAll(listOf(updatedWatch))
            rollup.recomputeSpans(listOf(oldSpan, HeartRateMinuteRollup.spanForEntry(updatedWatch)))

            val afterUpdate = cache.heartRateMinuteDao.findInRange(m0, m0 + 2)
            assertEquals(2, afterUpdate.size)
            assertEquals(m0, afterUpdate[0].epochMinute)
            assertEquals("com.example.phone", afterUpdate[0].dataOriginPackage)
            assertEquals(m0 + 2L, afterUpdate[1].epochMinute)
            assertEquals("com.example.watch", afterUpdate[1].dataOriginPackage)
            assertEquals(100, afterUpdate[1].minBpm)

            // Delete remaining records -> all minutes cleared cleanly.
            val remainingSpan = HeartRateMinuteRollup.spanForEntry(phoneRec)
            val watchUpdatedSpan = HeartRateMinuteRollup.spanForEntry(updatedWatch)
            cache.recordEntryDao.deleteByIds(listOf("hr-phone", "hr-watch"))
            rollup.recomputeSpans(listOf(remainingSpan, watchUpdatedSpan))
            assertTrue(cache.heartRateMinuteDao.findInRange(m0, m0 + 2).isEmpty())
        }
    }

    private fun hrEntity(
        id: String,
        origin: String,
        startMs: Long,
        endMs: Long,
        samples: List<HeartRateSamplePayload>,
    ) = RecordEntryEntity(
        recordId = id,
        typeCode = RecordTypeCode.HEART_RATE.code,
        dataOriginPackage = origin,
        recordingMethod = 2,
        startTimeEpochMs = startMs,
        endTimeEpochMs = endMs,
        lastModifiedEpochMs = endMs,
        payloadVersion = 1,
        payloadJson = RecordPayloadCodec.encodeHeartRate(HeartRatePayload(samples)),
    )

    private class FakeAggregateDataSource(
        val responses: MutableMap<String, List<AggregateMetricValue>>,
        var failWith: HealthDataError? = null,
    ) : SyncDataSource {
        val calls = mutableListOf<Pair<String, Set<AggregateMetricKey>>>()

        override fun checkAvailability(): HealthConnectAvailability = HealthConnectAvailability.AVAILABLE
        override suspend fun probeFeatures(): Map<HealthFeatureFlag, Boolean> = emptyMap()
        override suspend fun getGrantedPermissions(): HealthDataResult<Set<String>> =
            HealthDataResult.Success(emptySet())
        override suspend fun getChangesToken(types: Set<RecordTypeCode>): HealthDataResult<String> =
            HealthDataResult.Success("t")
        override suspend fun getChanges(token: String, pageSize: Int): HealthDataResult<ChangesPageData> =
            HealthDataResult.Success(ChangesPageData(emptyList(), emptyList(), token, false, false))
        override suspend fun readRecordsPage(
            type: RecordTypeCode,
            startEpochMs: Long,
            endEpochMs: Long,
            pageSize: Int,
            pageToken: String?,
        ): HealthDataResult<RecordsPageData> = HealthDataResult.Success(RecordsPageData(emptyList(), null))
        override suspend fun readSingleRecord(
            type: RecordTypeCode,
            recordId: String,
        ): HealthDataResult<RecordEntryEntity?> = HealthDataResult.Success(null)
        override suspend fun aggregateDay(
            localDateIso: String,
            startEpochMs: Long,
            endEpochMs: Long,
            zoneId: ZoneId,
            metrics: Set<AggregateMetricKey>,
        ): HealthDataResult<List<AggregateMetricValue>> {
            calls.add(localDateIso to metrics)
            failWith?.let { return HealthDataResult.Failure(it) }
            return HealthDataResult.Success(responses[localDateIso].orEmpty().filter { it.metric in metrics })
        }
    }
}
