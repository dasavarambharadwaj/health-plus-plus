package io.github.dasavarambharadwaj.healthplusplus.healthdata

import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordEntryEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoomHealthCacheRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies SQLite <=3.22-safe `findLatestPerType` and `findRecentByType` queries against real
 * `BundledSQLiteDriver` SQLite with the exported `health_cache.db` schema.
 */
class HealthCacheLatestQueryTest {

    private val testDispatchers = object : DispatcherProvider {
        override val io: CoroutineDispatcher = Dispatchers.Unconfined
        override val default: CoroutineDispatcher = Dispatchers.Unconfined
        override val main: CoroutineDispatcher = Dispatchers.Unconfined
    }

    @Test
    fun emptyTableReturnsEmptyLists() = runTest {
        SqliteTestCache().use { cache ->
            val repo = createRepository(cache)
            assertTrue(cache.recordEntryDao.findLatestPerType().isEmpty())
            assertTrue(repo.getLatestRecordPerType().isEmpty())
            assertTrue(cache.recordEntryDao.findRecentByType(RecordTypeCode.STEPS.code, 15).isEmpty())
            assertTrue(repo.getRecentRecords(RecordTypeCode.STEPS, 15).isEmpty())
        }
    }

    @Test
    fun findLatestPerTypeReturnsOneDeterministicRowPerTypeWithRecordIdTieBreak() = runTest {
        SqliteTestCache().use { cache ->
            cache.recordEntryDao.replaceAll(
                listOf(
                    entry("steps-old", RecordTypeCode.STEPS, startMs = 1_000L),
                    entry("steps-tie-a", RecordTypeCode.STEPS, startMs = 5_000L),
                    entry("steps-tie-z", RecordTypeCode.STEPS, startMs = 5_000L),
                    entry("steps-mid", RecordTypeCode.STEPS, startMs = 3_000L),
                    entry("hr-1", RecordTypeCode.HEART_RATE, startMs = 2_000L),
                    entry("hr-2", RecordTypeCode.HEART_RATE, startMs = 9_000L),
                    entry("weight-1", RecordTypeCode.WEIGHT, startMs = 4_000L),
                ),
            )

            val repo = createRepository(cache)
            val latest = repo.getLatestRecordPerType()

            assertEquals(3, latest.size)
            assertEquals(
                listOf(
                    RecordTypeCode.STEPS.code to "steps-tie-z",
                    RecordTypeCode.HEART_RATE.code to "hr-2",
                    RecordTypeCode.WEIGHT.code to "weight-1",
                ),
                latest.map { it.typeCode to it.recordId },
            )
        }
    }

    @Test
    fun findRecentByTypeOrdersDescWithTieBreakAndAppliesLimit() = runTest {
        SqliteTestCache().use { cache ->
            cache.recordEntryDao.replaceAll(
                listOf(
                    entry("s-1", RecordTypeCode.STEPS, startMs = 1_000L),
                    entry("s-2a", RecordTypeCode.STEPS, startMs = 3_000L),
                    entry("s-2b", RecordTypeCode.STEPS, startMs = 3_000L),
                    entry("s-3", RecordTypeCode.STEPS, startMs = 5_000L),
                    entry("hr-1", RecordTypeCode.HEART_RATE, startMs = 99_000L),
                ),
            )

            val repo = createRepository(cache)
            val topThree = repo.getRecentRecords(RecordTypeCode.STEPS, limit = 3)
            assertEquals(listOf("s-3", "s-2b", "s-2a"), topThree.map { it.recordId })

            val allSteps = repo.getRecentRecords(RecordTypeCode.STEPS, limit = 15)
            assertEquals(listOf("s-3", "s-2b", "s-2a", "s-1"), allSteps.map { it.recordId })

            assertTrue(repo.getRecentRecords(RecordTypeCode.STEPS, limit = 0).isEmpty())
            assertTrue(repo.getRecentRecords(RecordTypeCode.STEPS, limit = -5).isEmpty())
        }
    }

    private fun createRepository(cache: SqliteTestCache) = RoomHealthCacheRepository(
        recordEntryDao = cache.recordEntryDao,
        typeStateDao = cache.typeStateDao,
        aggregateBucketDao = cache.aggregateBucketDao,
        heartRateMinuteDao = cache.heartRateMinuteDao,
        dispatchers = testDispatchers,
    )

    private fun entry(
        recordId: String,
        typeCode: RecordTypeCode,
        startMs: Long,
    ): RecordEntryEntity = RecordEntryEntity(
        recordId = recordId,
        typeCode = typeCode.code,
        dataOriginPackage = "com.example.fit",
        recordingMethod = 2,
        deviceManufacturer = "Example",
        deviceModel = "Watch",
        deviceType = 1,
        startTimeEpochMs = startMs,
        endTimeEpochMs = startMs + 60_000L,
        startZoneOffsetSeconds = 0,
        endZoneOffsetSeconds = 0,
        lastModifiedEpochMs = startMs + 60_000L,
        payloadVersion = 1,
        payloadJson = "{}",
    )
}
