package io.github.dasavarambharadwaj.healthplusplus

import io.github.dasavarambharadwaj.healthplusplus.features.charts.SeriesKind
import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeRangePreset
import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeSeriesLoader
import io.github.dasavarambharadwaj.healthplusplus.features.insights.LocalUserProfile
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RespiratoryRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SleepSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SleepStagePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedHeartRateMinute
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedRecordRow
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionSnapshot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class TimeSeriesLoaderTest {
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 26)
    private val nowMs = today.atTime(10, 0).toInstant(zone).toEpochMilli()

    private fun row(
        id: String,
        type: RecordTypeCode,
        startMs: Long,
        endMs: Long = startMs + 1000L,
        json: String,
    ) = CachedRecordRow(
        recordId = id,
        typeCode = type.code,
        dataOriginPackage = "com.example.watch",
        recordingMethod = 2,
        deviceManufacturer = "Samsung",
        deviceModel = "Watch",
        deviceType = 1,
        startTimeEpochMs = startMs,
        endTimeEpochMs = endMs,
        startZoneOffsetSeconds = 0,
        endZoneOffsetSeconds = 0,
        lastModifiedEpochMs = endMs,
        payloadVersion = 1,
        payloadJson = json,
    )

    @Test
    fun personalRangeRequiresAtLeastThreeSamples() {
        assertNull(TimeSeriesLoader.computePersonalRange(listOf(14.0, 16.0)))
        val r = TimeSeriesLoader.computePersonalRange(listOf(14.0, 15.0, 16.0, 17.0, 18.0))
        assertNotNull(r)
        assertTrue(r!!.low <= r.high)
    }

    private fun grantedPerms(vararg types: RecordTypeCode) = FakePermissionStateRepository(
        types.map {
            PermissionSnapshot(
                permissionName = it.permissionName,
                permissionGroup = it.permissionArea,
                state = HealthPermissionState.GRANTED,
                isSpecialAccess = false,
                updatedEpochMs = nowMs,
            )
        },
    )

    @Test
    fun vitalsHubShowsNoDataTodayWhileKeepingPriorSixDaysSparkline() = runTest {
        val records = (1..6).map { daysAgo ->
            val t = today.minusDays(daysAgo.toLong()).atTime(7, 0).toInstant(zone).toEpochMilli()
            row(
                id = "br-$daysAgo",
                type = RecordTypeCode.RESPIRATORY_RATE,
                startMs = t,
                json = RecordPayloadCodec.encode(RespiratoryRatePayload.serializer(), RespiratoryRatePayload(14.0 + daysAgo % 4)),
            )
        }
        val loader = TimeSeriesLoader(
            healthCacheRepository = FakeHealthCacheRepository(records),
            permissionStateRepository = grantedPerms(RecordTypeCode.RESPIRATORY_RATE),
            zoneId = zone,
            clockEpochMs = { nowMs },
        )
        val cards = loader.loadVitalsHub()
        val br = cards.first { it.kind == SeriesKind.RESPIRATORY_RATE }
        assertEquals("No data", br.latestValueText)
        assertFalse(br.hasTodayValue)
        assertEquals(7, br.last7Points.size)
        assertEquals(6, br.last7Points.count { it.value != null })
        assertNotNull(br.personalRange)
    }

    @Test
    fun metricSeriesIsolatesDeniedPermission() = runTest {
        val perms = FakePermissionStateRepository(
            listOf(
                PermissionSnapshot(
                    permissionName = RecordTypeCode.RESPIRATORY_RATE.permissionName,
                    permissionGroup = "VITALS",
                    state = HealthPermissionState.DENIED,
                    isSpecialAccess = false,
                    updatedEpochMs = nowMs,
                ),
            ),
        )
        val loader = TimeSeriesLoader(
            healthCacheRepository = FakeHealthCacheRepository(),
            permissionStateRepository = perms,
            zoneId = zone,
            clockEpochMs = { nowMs },
        )
        val data = loader.loadMetricSeries(SeriesKind.RESPIRATORY_RATE, TimeRangePreset.WEEK, 0)
        assertFalse(data.hasPermission)
        assertEquals("—", data.heroValueText)
        assertTrue(data.points.isEmpty())
    }

    @Test
    fun heartRateLoadsDaySamplesZonesAndTanakaHrMax() = runTest {
        val baseMin = today.atTime(8, 0).toInstant(zone).toEpochMilli() / 60_000L
        val repo = FakeHealthCacheRepository()
        repo.heartRateMinutes = listOf(
            CachedHeartRateMinute(baseMin, "pkg", 60, 62, 61.0, 2),
            CachedHeartRateMinute(baseMin + 1, "pkg", 130, 136, 133.0, 2),
            CachedHeartRateMinute(baseMin + 2, "pkg", 168, 174, 171.0, 2),
        )
        val loader = TimeSeriesLoader(repo, grantedPerms(RecordTypeCode.HEART_RATE), zone) { nowMs }
        val data = loader.loadHeartRateSeries(TimeRangePreset.DAY, 0, LocalUserProfile(ageYears = 30))
        assertEquals(3, data.daySamples.size)
        assertEquals(60, data.minBpm)
        assertEquals(174, data.maxBpm)
        assertEquals(187, data.hrMaxUsedBpm) // 208 - 0.7 * 30 = 187
        assertEquals(3, data.zoneBuckets.sumOf { it.minutes })
    }

    @Test
    fun sleepLoadsMultiStageBreakdownAndEfficiency() = runTest {
        val startMs = today.minusDays(1).atTime(22, 0).toInstant(zone).toEpochMilli()
        val endMs = today.atTime(6, 0).toInstant(zone).toEpochMilli()
        val stages = listOf(
            SleepStagePayload(startMs, startMs + 30 * 60_000L, 1), // Awake 30m
            SleepStagePayload(startMs + 30 * 60_000L, startMs + 150 * 60_000L, 5), // Deep 120m
            SleepStagePayload(startMs + 150 * 60_000L, startMs + 390 * 60_000L, 4), // Light 240m
            SleepStagePayload(startMs + 390 * 60_000L, endMs, 6), // REM 90m
        )
        val rec = row(
            id = "sl-1",
            type = RecordTypeCode.SLEEP_SESSION,
            startMs = startMs,
            endMs = endMs,
            json = RecordPayloadCodec.encode(SleepSessionPayload.serializer(), SleepSessionPayload(stages = stages)),
        )
        val loader = TimeSeriesLoader(FakeHealthCacheRepository(listOf(rec)), grantedPerms(RecordTypeCode.SLEEP_SESSION), zone) { nowMs }
        val sleep = loader.loadSleepData(TimeRangePreset.DAY, 0)
        assertTrue(sleep.hasStageDetails)
        assertEquals(30, sleep.awakeMinutes)
        assertEquals(120, sleep.deepMinutes)
        assertEquals(240, sleep.lightMinutes)
        assertEquals(90, sleep.remMinutes)
        assertEquals(450, sleep.asleepMinutes)
        assertEquals(94, sleep.efficiencyPct)
    }

    @Test
    fun exercisePeriodCountsActiveDaysAndBuildsSevenDayPills() = runTest {
        val s1Start = today.atTime(6, 0).toInstant(zone).toEpochMilli()
        val s2Start = today.minusDays(2).atTime(7, 0).toInstant(zone).toEpochMilli()
        val records = listOf(
            row("ex-1", RecordTypeCode.EXERCISE_SESSION, s1Start, s1Start + 45 * 60_000L, RecordPayloadCodec.encode(ExerciseSessionPayload.serializer(), ExerciseSessionPayload(exerciseType = 56, title = "Morning Run"))),
            row("ex-2", RecordTypeCode.EXERCISE_SESSION, s2Start, s2Start + 60 * 60_000L, RecordPayloadCodec.encode(ExerciseSessionPayload.serializer(), ExerciseSessionPayload(exerciseType = 70, title = "Strength"))),
        )
        val loader = TimeSeriesLoader(FakeHealthCacheRepository(records), grantedPerms(RecordTypeCode.EXERCISE_SESSION), zone) { nowMs }
        val ex = loader.loadExercisePeriod(TimeRangePreset.WEEK, 0)
        assertEquals(2, ex.exerciseDaysCount)
        assertEquals(2, ex.totalSessionsCount)
        assertEquals(7, ex.dayPills.size)
        assertEquals(2, ex.dayPills.count { it.hasExercise })
        assertEquals(105, ex.totalDurationMinutes)
    }

    @Test
    fun heartRateCollapseMergesDuplicateSourceRowsPerMinute() {
        val merged = TimeSeriesLoader.collapseHeartRateMinutes(
            listOf(
                CachedHeartRateMinute(1000L, "watch", 70, 80, 74.0, 3),
                CachedHeartRateMinute(1000L, "phone", 72, 84, 80.0, 1),
                CachedHeartRateMinute(1001L, "watch", 68, 70, 69.0, 2),
            ),
        )
        assertEquals(2, merged.size)
        assertEquals(70, merged[0].minBpm)
        assertEquals(84, merged[0].maxBpm)
        assertEquals(75.5, merged[0].avgBpm, 0.01)
    }
}
