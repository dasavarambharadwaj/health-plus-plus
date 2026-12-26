package io.github.dasavarambharadwaj.healthplusplus

import io.github.dasavarambharadwaj.healthplusplus.features.explore.ExploreViewModel
import io.github.dasavarambharadwaj.healthplusplus.features.insights.InsightEvaluationCoordinator
import io.github.dasavarambharadwaj.healthplusplus.features.insights.LocalUserProfile
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayDataLoader
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RestingHeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SleepSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.Vo2MaxPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedAggregateBucket
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedHeartRateMinute
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedRecordRow
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedTypeState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.ProvenanceSummary
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.AggregateMetricKey
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.BiologicalSex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class PerformanceOptimizationTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 26)
    private val nowMs = today.atTime(12, 0).toInstant(zone).toEpochMilli()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class CountingCacheRepository(
        val delegate: FakeHealthCacheRepository,
    ) : HealthCacheRepository by delegate {
        var singleBucketCalls = 0
        val singleBucketDates = mutableListOf<String>()
        var rangeBucketCalls = 0
        var hrMinuteCalls = 0
        var latestCalls = 0
        var provenanceCalls = 0

        fun resetCounters() {
            singleBucketCalls = 0
            singleBucketDates.clear()
            rangeBucketCalls = 0
            hrMinuteCalls = 0
            latestCalls = 0
            provenanceCalls = 0
            delegate.rangeQueryCount = 0
            delegate.overlapQueryCount = 0
            delegate.latestQueryCount = 0
            delegate.recentQueryCount = 0
        }

        override suspend fun getAggregateBucket(metricType: String, localDate: String): CachedAggregateBucket? {
            singleBucketCalls += 1
            singleBucketDates += localDate
            return delegate.getAggregateBucket(metricType, localDate)
        }

        override suspend fun getAggregateBucketsInRange(
            metricType: String,
            startDate: String,
            endDate: String,
        ): List<CachedAggregateBucket> {
            rangeBucketCalls += 1
            return delegate.aggregates.value
                .filter { it.metricType == metricType && it.localDate >= startDate && it.localDate <= endDate }
                .sortedBy { it.localDate }
        }

        override suspend fun getHeartRateMinutes(startMinute: Long, endMinute: Long): List<CachedHeartRateMinute> {
            hrMinuteCalls += 1
            return delegate.getHeartRateMinutes(startMinute, endMinute)
        }

        override suspend fun getLatestRecordPerType(): List<CachedRecordRow> {
            latestCalls += 1
            return delegate.getLatestRecordPerType()
        }

        override suspend fun getProvenanceSummaries(): List<ProvenanceSummary> {
            provenanceCalls += 1
            return delegate.getProvenanceSummaries()
        }
    }

    @Test
    fun insightCoordinatorFetchesHrMinutesOnceAndBatchesBuckets() = runTest {
        val records = mutableListOf<CachedRecordRow>()
        val hrMinutes = mutableListOf<CachedHeartRateMinute>()
        val buckets = mutableListOf<CachedAggregateBucket>()

        // 32 sleep nights
        for (daysAgo in 0L..31L) {
            val endDate = today.minusDays(daysAgo)
            val sleepStartMs = endDate.minusDays(1).atTime(23, 0).toInstant(zone).toEpochMilli()
            val sleepEndMs = endDate.atTime(6, 30).toInstant(zone).toEpochMilli()
            records += cachedRecord(
                recordId = "sleep-$daysAgo",
                typeCode = RecordTypeCode.SLEEP_SESSION,
                startTimeEpochMs = sleepStartMs,
                endTimeEpochMs = sleepEndMs,
                payloadJson = RecordPayloadCodec.encode(SleepSessionPayload.serializer(), SleepSessionPayload()),
            )
            val sleepStartMin = sleepStartMs / 60_000L
            for (m in 0L..5L) {
                hrMinutes += CachedHeartRateMinute(sleepStartMin + m, "watch", 54, 58, 56.0, 2)
                hrMinutes += CachedHeartRateMinute(sleepStartMin + m, "phone", 58, 62, 60.0, 2)
            }
            val awakeStartMin = endDate.atTime(10, 0).toInstant(zone).toEpochMilli() / 60_000L
            for (m in 0L..5L) {
                hrMinutes += CachedHeartRateMinute(awakeStartMin + m, "watch", 70, 74, 72.0, 2)
            }
        }

        // 10 workouts over 42 days
        for (i in 0..9) {
            val d = today.minusDays((i * 3).toLong())
            val startMs = d.atTime(7, 30).toInstant(zone).toEpochMilli()
            val endMs = startMs + 45 * 60_000L
            records += cachedRecord(
                recordId = "ex-$i",
                typeCode = RecordTypeCode.EXERCISE_SESSION,
                startTimeEpochMs = startMs,
                endTimeEpochMs = endMs,
                payloadJson = RecordPayloadCodec.encode(
                    ExerciseSessionPayload.serializer(),
                    ExerciseSessionPayload(exerciseType = 56, title = "Run $i"),
                ),
            )
            val startMin = startMs / 60_000L
            for (m in 0L..10L) {
                hrMinutes += CachedHeartRateMinute(startMin + m, "watch", 140, 150, 145.0, 3)
            }
        }

        // RHR + steps/kcal buckets
        records += cachedRecord(
            recordId = "rhr-1",
            typeCode = RecordTypeCode.RESTING_HEART_RATE,
            startTimeEpochMs = today.atTime(6, 35).toInstant(zone).toEpochMilli(),
            endTimeEpochMs = today.atTime(6, 35).toInstant(zone).toEpochMilli(),
            payloadJson = RecordPayloadCodec.encode(RestingHeartRatePayload.serializer(), RestingHeartRatePayload(58L)),
        )
        for (daysAgo in 0L..35L) {
            val d = today.minusDays(daysAgo)
            buckets += aggregateBucket(AggregateMetricKey.STEPS_COUNT.storageKey, d.toString(), longValue = 8000L)
            buckets += aggregateBucket(AggregateMetricKey.ACTIVE_CALORIES_KCAL.storageKey, d.toString(), doubleValue = 420.0)
        }

        val fake = FakeHealthCacheRepository(initialRecords = records, initialAggregates = buckets).apply {
            heartRateMinutes = hrMinutes
        }
        val counting = CountingCacheRepository(fake)
        val perms = FakePermissionStateRepository(
            listOf(
                RecordTypeCode.HEART_RATE,
                RecordTypeCode.SLEEP_SESSION,
                RecordTypeCode.EXERCISE_SESSION,
                RecordTypeCode.RESTING_HEART_RATE,
                RecordTypeCode.STEPS,
                RecordTypeCode.ACTIVE_CALORIES_BURNED,
            ).map { permissionSnapshot(it.permissionName, HealthPermissionState.GRANTED) },
        )
        val coordinator = InsightEvaluationCoordinator(counting, perms, zone) { nowMs }
        val profile = LocalUserProfile(ageYears = 34, biologicalSex = BiologicalSex.MALE)

        val snapshot = coordinator.evaluate(profile)
        assertEquals(1, counting.hrMinuteCalls)
        assertEquals(0, counting.singleBucketCalls)
        assertEquals(2, counting.rangeBucketCalls)
        assertNotNull(snapshot.nocturnalHrDip)
        assertNotNull(snapshot.fitnessFatigue)
        assertTrue(snapshot.latestSleepHrPoints.isNotEmpty())
        assertEquals(58, snapshot.latestSleepHrPoints.first()) // Weighted merge of 56 (2) and 60 (2)
        assertEquals(58.0, snapshot.latestRhrBpm ?: -1.0, 0.001)
    }

    @Test
    fun insightCoordinatorSkipsHrMinutesWhenHrPermissionDenied() = runTest {
        val sleepStartMs = today.minusDays(1).atTime(23, 0).toInstant(zone).toEpochMilli()
        val sleepEndMs = today.atTime(6, 30).toInstant(zone).toEpochMilli()
        val fake = FakeHealthCacheRepository(
            initialRecords = listOf(
                cachedRecord(
                    recordId = "sleep-0",
                    typeCode = RecordTypeCode.SLEEP_SESSION,
                    startTimeEpochMs = sleepStartMs,
                    endTimeEpochMs = sleepEndMs,
                    payloadJson = RecordPayloadCodec.encode(SleepSessionPayload.serializer(), SleepSessionPayload()),
                ),
            ),
        ).apply {
            heartRateMinutes = listOf(CachedHeartRateMinute(sleepStartMs / 60_000L, "watch", 55, 59, 57.0, 2))
        }
        val counting = CountingCacheRepository(fake)
        val perms = FakePermissionStateRepository(
            listOf(
                permissionSnapshot(RecordTypeCode.SLEEP_SESSION.permissionName, HealthPermissionState.GRANTED),
                permissionSnapshot(RecordTypeCode.HEART_RATE.permissionName, HealthPermissionState.DENIED),
            ),
        )
        val coordinator = InsightEvaluationCoordinator(counting, perms, zone) { nowMs }
        val snapshot = coordinator.evaluate(LocalUserProfile())
        assertEquals(0, counting.hrMinuteCalls)
        assertTrue(snapshot.latestSleepHrPoints.isEmpty())
        assertNull(snapshot.nocturnalHrDip)
        assertNull(snapshot.fitnessFatigue)
    }

    @Test
    fun recomputeRoughEstimatesOnlyReusesSnapshotWithZeroDbQueries() = runTest {
        val fake = FakeHealthCacheRepository(
            initialRecords = listOf(
                cachedRecord(
                    recordId = "rhr-1",
                    typeCode = RecordTypeCode.RESTING_HEART_RATE,
                    startTimeEpochMs = today.atTime(6, 30).toInstant(zone).toEpochMilli(),
                    endTimeEpochMs = today.atTime(6, 30).toInstant(zone).toEpochMilli(),
                    payloadJson = RecordPayloadCodec.encode(RestingHeartRatePayload.serializer(), RestingHeartRatePayload(60L)),
                ),
                cachedRecord(
                    recordId = "vo2-1",
                    typeCode = RecordTypeCode.VO2_MAX,
                    startTimeEpochMs = today.minusDays(2).atTime(8, 0).toInstant(zone).toEpochMilli(),
                    endTimeEpochMs = today.minusDays(2).atTime(8, 0).toInstant(zone).toEpochMilli(),
                    payloadJson = RecordPayloadCodec.encode(Vo2MaxPayload.serializer(), Vo2MaxPayload(46.0, 1)),
                ),
            ),
        )
        val counting = CountingCacheRepository(fake)
        val perms = FakePermissionStateRepository(
            listOf(
                permissionSnapshot(RecordTypeCode.RESTING_HEART_RATE.permissionName, HealthPermissionState.GRANTED),
                permissionSnapshot(RecordTypeCode.VO2_MAX.permissionName, HealthPermissionState.GRANTED),
            ),
        )
        val coordinator = InsightEvaluationCoordinator(counting, perms, zone) { nowMs }
        val baseProfile = LocalUserProfile(
            ageYears = 35,
            biologicalSex = BiologicalSex.MALE,
            showRoughEstimates = false,
        )
        val baseSnapshot = coordinator.evaluate(baseProfile)
        assertNull(baseSnapshot.huntFitnessAge)
        assertNull(baseSnapshot.uthVo2MaxRatio)
        assertEquals(60.0, baseSnapshot.latestRhrBpm ?: -1.0, 0.001)
        assertTrue(baseSnapshot.hasSyncedVo2Max)

        counting.resetCounters()
        val roughProfile = baseProfile.copy(
            showRoughEstimates = true,
            waistCircumferenceCm = 82.0,
            huntActivityIndex = 12.0,
        )
        val recomputed = coordinator.recomputeRoughEstimatesOnly(baseSnapshot, roughProfile)
        assertEquals(0, counting.singleBucketCalls)
        assertEquals(0, counting.rangeBucketCalls)
        assertEquals(0, counting.hrMinuteCalls)
        assertEquals(0, counting.delegate.rangeQueryCount)
        assertEquals(0, counting.delegate.overlapQueryCount)

        val fullEval = coordinator.evaluate(roughProfile)
        assertEquals(fullEval.huntFitnessAge, recomputed.huntFitnessAge)
        assertEquals(fullEval.uthVo2MaxRatio, recomputed.uthVo2MaxRatio)
    }

    @Test
    fun todayDateRibbonBatchesBucketChecksIntoTwoRangeQueries() = runTest {
        val buckets = listOf(
            aggregateBucket(AggregateMetricKey.STEPS_COUNT.storageKey, today.minusDays(1).toString(), longValue = 7000L),
            aggregateBucket(AggregateMetricKey.ACTIVE_CALORIES_KCAL.storageKey, today.minusDays(3).toString(), doubleValue = 300.0),
        )
        val fake = FakeHealthCacheRepository(initialAggregates = buckets)
        val counting = CountingCacheRepository(fake)
        val perms = FakePermissionStateRepository(emptyList())
        val loader = TodayDataLoader(counting, perms, clockEpochMs = { nowMs }, defaultZoneId = zone)

        val snapshot = loader.loadToday(pinnedKeys = emptyList(), nowEpochMs = nowMs, zoneId = zone)
        assertEquals(2, counting.rangeBucketCalls)
        // Only today's pinned metric cards use single-day lookups; the 7-day ribbon uses 0 per-day queries.
        assertTrue(
            "Expected zero historical per-day bucket queries, got ${counting.singleBucketDates}",
            counting.singleBucketDates.all { it == today.toString() },
        )
        assertEquals(7, snapshot.dateRibbon.size)
        assertTrue(snapshot.dateRibbon.first { it.localDateIso == today.minusDays(1).toString() }.hasCachedData)
        assertTrue(snapshot.dateRibbon.first { it.localDateIso == today.minusDays(3).toString() }.hasCachedData)
    }

    @Test
    fun exploreViewModelSkipsRedundantScansWhenTypeStateFingerprintUnchanged() = runTest {
        val fake = FakeHealthCacheRepository(
            initialRecords = listOf(
                cachedRecord(
                    recordId = "steps-1",
                    typeCode = RecordTypeCode.STEPS,
                    startTimeEpochMs = today.atTime(9, 0).toInstant(zone).toEpochMilli(),
                    endTimeEpochMs = today.atTime(9, 10).toInstant(zone).toEpochMilli(),
                    payloadJson = RecordPayloadCodec.encode(StepsPayload.serializer(), StepsPayload(1234L)),
                ),
            ),
        )
        fake.typeStates.value = listOf(
            CachedTypeState(
                typeCode = RecordTypeCode.STEPS.code,
                permissionArea = "ACTIVITY",
                backfilledFromEpochMs = 100L,
                lastSyncEpochMs = 2_000L,
                recordCount = 1,
                lastErrorCode = null,
            ),
        )
        val counting = CountingCacheRepository(fake)
        val perms = FakePermissionStateRepository(
            listOf(
                permissionSnapshot(RecordTypeCode.STEPS.permissionName, HealthPermissionState.GRANTED),
                permissionSnapshot(RecordTypeCode.HEART_RATE.permissionName, HealthPermissionState.DENIED),
            ),
        )
        val viewModel = ExploreViewModel(
            healthCacheRepository = counting,
            permissionStateRepository = perms,
            dispatchers = TestDispatcherProvider(),
            zoneId = zone,
        )
        assertEquals(1, counting.latestCalls)
        assertEquals(1, counting.provenanceCalls)

        // Emit identical (typeCode, recordCount, lastSyncEpochMs) with only lastErrorCode changed.
        fake.typeStates.value = listOf(
            CachedTypeState(
                typeCode = RecordTypeCode.STEPS.code,
                permissionArea = "ACTIVITY",
                backfilledFromEpochMs = 50L,
                lastSyncEpochMs = 2_000L,
                recordCount = 1,
                lastErrorCode = "TRANSIENT",
            ),
        )
        assertEquals(1, counting.latestCalls)
        assertEquals(1, counting.provenanceCalls)

        // Non-granted permission changes from DENIED -> UNKNOWN while grantedTypes stay identical.
        perms.snapshots.value = listOf(
            permissionSnapshot(RecordTypeCode.STEPS.permissionName, HealthPermissionState.GRANTED),
            permissionSnapshot(RecordTypeCode.HEART_RATE.permissionName, HealthPermissionState.UNKNOWN),
        )
        assertEquals(1, counting.latestCalls)
        assertEquals(1, counting.provenanceCalls)

        // Record count changes -> forces fresh read.
        fake.typeStates.value = listOf(
            CachedTypeState(
                typeCode = RecordTypeCode.STEPS.code,
                permissionArea = "ACTIVITY",
                backfilledFromEpochMs = 50L,
                lastSyncEpochMs = 2_000L,
                recordCount = 2,
                lastErrorCode = null,
            ),
        )
        assertEquals(2, counting.latestCalls)
        assertEquals(2, counting.provenanceCalls)

        // Explicit refresh -> forces fresh read even with unchanged typeStates.
        viewModel.refresh()
        assertEquals(3, counting.latestCalls)
        assertEquals(3, counting.provenanceCalls)
    }
}
