package io.github.dasavarambharadwaj.healthplusplus

import io.github.dasavarambharadwaj.healthplusplus.features.today.FocusBoxKind
import io.github.dasavarambharadwaj.healthplusplus.features.today.FocusGridCatalog
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayDataLoader
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayMetricCatalog
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayMetricDataState
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayMetricKind
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayTargetSource
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayTrackKind
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayTrackRow
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayTrackRowStyle
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayViewModel
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.DistancePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.EnergyPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseLapPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSegmentPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.FloorsClimbedPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateSamplePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateVariabilityPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.OxygenSaturationPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.PlannedExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RestingHeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SkinTempDeltaPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SkinTemperaturePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SleepSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.SleepStagePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.AppStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedRecordRow
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PinnedSlot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoutineTarget
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredInsightOutput
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemePreference
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class TodayDataLoaderTest {

    private val zone: ZoneId = ZoneId.of("UTC")
    private val dateIso = "2026-12-19"
    private val now = at(19, 12, 0)

    private fun at(day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(2026, 12, day, hour, minute, 0)
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()

    private fun grantedPermissions() = TodayMetricCatalog.definitions
        .map { it.requiredPermission }
        .distinct()
        .map { permissionSnapshot(it, HealthPermissionState.GRANTED) }

    private fun <T> encode(serializer: kotlinx.serialization.KSerializer<T>, value: T): String =
        RecordPayloadCodec.encode(serializer, value)

    private fun fullRecords(): List<CachedRecordRow> = listOf(
        cachedRecord(
            recordId = "sleep-1",
            typeCode = RecordTypeCode.SLEEP_SESSION,
            startTimeEpochMs = at(18, 23, 0),
            endTimeEpochMs = at(19, 6, 55),
            payloadJson = encode(
                SleepSessionPayload.serializer(),
                SleepSessionPayload(
                    title = "Overnight Sleep",
                    stages = listOf(
                        SleepStagePayload(at(18, 23, 0), at(19, 3, 0), 4),
                        SleepStagePayload(at(19, 3, 0), at(19, 5, 0), 5),
                        SleepStagePayload(at(19, 5, 0), at(19, 6, 55), 6),
                    ),
                ),
            ),
        ),
        cachedRecord(
            recordId = "workout-1",
            typeCode = RecordTypeCode.EXERCISE_SESSION,
            startTimeEpochMs = at(19, 7, 30),
            endTimeEpochMs = at(19, 8, 0),
            payloadJson = encode(
                ExerciseSessionPayload.serializer(),
                ExerciseSessionPayload(
                    exerciseType = 56,
                    title = "Morning Run",
                    notes = "Easy loop",
                    segments = listOf(
                        ExerciseSegmentPayload(
                            startTimeEpochMs = at(19, 7, 30),
                            endTimeEpochMs = at(19, 7, 45),
                            segmentType = 1,
                            repetitions = 1,
                        ),
                    ),
                    laps = listOf(
                        ExerciseLapPayload(at(19, 7, 30), at(19, 8, 0), 5000.0),
                    ),
                ),
            ),
            originPackage = "com.example.run",
            manufacturer = "RunCo",
            model = "Runner",
            recordingMethod = 1,
        ),
        cachedRecord(
            recordId = "planned-1",
            typeCode = RecordTypeCode.PLANNED_EXERCISE_SESSION,
            startTimeEpochMs = at(19, 18, 0),
            endTimeEpochMs = at(19, 18, 45),
            payloadJson = encode(
                PlannedExerciseSessionPayload.serializer(),
                PlannedExerciseSessionPayload(
                    hasExplicitTime = true,
                    exerciseType = 57,
                    title = "Evening Yoga",
                    notes = "Wind down",
                ),
            ),
            originPackage = "com.example.planner",
        ),
        cachedRecord(
            recordId = "steps-raw",
            typeCode = RecordTypeCode.STEPS,
            startTimeEpochMs = at(19, 9, 0),
            endTimeEpochMs = at(19, 9, 30),
            payloadJson = encode(StepsPayload.serializer(), StepsPayload(1000)),
        ),
        cachedRecord(
            recordId = "burn-raw",
            typeCode = RecordTypeCode.ACTIVE_CALORIES_BURNED,
            startTimeEpochMs = at(19, 9, 0),
            endTimeEpochMs = at(19, 9, 30),
            payloadJson = encode(EnergyPayload.serializer(), EnergyPayload(400.0)),
        ),
        cachedRecord(
            recordId = "hrv-1",
            typeCode = RecordTypeCode.HEART_RATE_VARIABILITY_RMSSD,
            startTimeEpochMs = at(19, 7, 0),
            endTimeEpochMs = at(19, 7, 5),
            payloadJson = encode(
                HeartRateVariabilityPayload.serializer(),
                HeartRateVariabilityPayload(rmssdMillis = 68.0),
            ),
            originPackage = "com.example.health",
        ),
        cachedRecord(
            recordId = "rhr-1",
            typeCode = RecordTypeCode.RESTING_HEART_RATE,
            startTimeEpochMs = at(19, 6, 0),
            endTimeEpochMs = at(19, 6, 1),
            payloadJson = encode(
                RestingHeartRatePayload.serializer(),
                RestingHeartRatePayload(beatsPerMinute = 58),
            ),
        ),
        cachedRecord(
            recordId = "spo2-1",
            typeCode = RecordTypeCode.OXYGEN_SATURATION,
            startTimeEpochMs = at(19, 6, 30),
            endTimeEpochMs = at(19, 6, 31),
            payloadJson = encode(
                OxygenSaturationPayload.serializer(),
                OxygenSaturationPayload(percentage = 98.0),
            ),
        ),
        cachedRecord(
            recordId = "skin-1",
            typeCode = RecordTypeCode.SKIN_TEMPERATURE,
            startTimeEpochMs = at(19, 6, 40),
            endTimeEpochMs = at(19, 6, 41),
            payloadJson = encode(
                SkinTemperaturePayload.serializer(),
                SkinTemperaturePayload(
                    baselineCelsius = 33.8,
                    measurementLocation = 3,
                    deltas = listOf(SkinTempDeltaPayload(at(19, 6, 45), 0.2)),
                ),
            ),
        ),
    )

    private fun fullAggregates() = listOf(
        aggregateBucket("STEPS_COUNT", dateIso, longValue = 8420, unit = "count"),
        aggregateBucket("SLEEP_DURATION_SECONDS", dateIso, doubleValue = 27_480.0, unit = "s"),
        aggregateBucket("ACTIVE_CALORIES_KCAL", dateIso, doubleValue = 462.0, unit = "kcal"),
        aggregateBucket("TOTAL_CALORIES_KCAL", dateIso, doubleValue = 2140.0, unit = "kcal"),
        aggregateBucket("DISTANCE_METERS", dateIso, doubleValue = 6100.0, unit = "m"),
        aggregateBucket("ACTIVITY_INTENSITY_MINUTES", dateIso, doubleValue = 48.0, unit = "min"),
        aggregateBucket("ACTIVITY_INTENSITY_MODERATE_SECONDS", dateIso, doubleValue = 1800.0, unit = "s"),
        aggregateBucket("ACTIVITY_INTENSITY_VIGOROUS_SECONDS", dateIso, doubleValue = 1080.0, unit = "s"),
        aggregateBucket("FLOORS_CLIMBED", dateIso, doubleValue = 14.0, unit = "floors"),
        aggregateBucket("HEART_RATE_AVG_BPM", dateIso, doubleValue = 72.0, unit = "bpm"),
        aggregateBucket("HEART_RATE_MIN_BPM", dateIso, doubleValue = 58.0, unit = "bpm"),
        aggregateBucket("HEART_RATE_MAX_BPM", dateIso, doubleValue = 120.0, unit = "bpm"),
    )

    private fun loaderFor(
        records: List<CachedRecordRow> = fullRecords(),
        aggregates: List<io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedAggregateBucket> = fullAggregates(),
        permissions: List<io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionSnapshot> = grantedPermissions(),
    ): Pair<TodayDataLoader, FakeHealthCacheRepository> {
        val cache = FakeHealthCacheRepository(records, aggregates)
        val permissionRepo = FakePermissionStateRepository(permissions)
        return TodayDataLoader(
            healthCacheRepository = cache,
            permissionStateRepository = permissionRepo,
            clockEpochMs = { now },
            defaultZoneId = zone,
        ) to cache
    }

    @Test
    fun defaultCatalogMatchesLockedNinePinsTwelvePoolMinThreeAndSlotMath() {
        assertEquals(12, TodayMetricCatalog.definitions.size)
        assertEquals(12, TodayMetricCatalog.definitions.map { it.key }.distinct().size)
        assertEquals(
            listOf("steps", "sleep", "burn", "hrv", "rhr", "hr24", "dist", "int", "spo2"),
            TodayMetricCatalog.defaultPinnedKeys,
        )
        assertEquals(3, TodayMetricCatalog.MIN_PINNED_COUNT)
        assertEquals(3, TodayMetricCatalog.SLOTS_PER_PAGE)
        assertEquals(3, TodayMetricCatalog.pageCount(9))
        assertEquals(4, TodayMetricCatalog.pageCount(10))
        assertEquals(0, TodayMetricCatalog.pageCount(0))
        assertEquals(TodayMetricCatalog.defaultPinnedKeys, TodayMetricCatalog.normalizedPinnedKeys(emptyList()))
        assertEquals(TodayMetricCatalog.defaultPinnedKeys, TodayMetricCatalog.normalizedPinnedKeys(listOf("unknown", "bogus")))
        assertEquals(
            listOf("steps", "sleep", "burn"),
            TodayMetricCatalog.normalizedPinnedKeys(listOf("steps", "sleep")),
        )
        assertEquals(
            listOf("floors", "skin", "totcal"),
            TodayMetricCatalog.normalizedPinnedKeys(listOf("floors", "skin", "totcal")),
        )
        assertEquals(0, TodayMetricCatalog.pageIndexForSlot(0))
        assertEquals(0, TodayMetricCatalog.pageIndexForSlot(2))
        assertEquals(1, TodayMetricCatalog.pageIndexForSlot(3))
        assertEquals(2, TodayMetricCatalog.pageIndexForSlot(8))
        assertEquals(3, TodayMetricCatalog.pageIndexForSlot(9))

        assertEquals(TodayMetricKind.GOAL_RING, TodayMetricCatalog.definition("steps")?.kind)
        assertEquals(TodayMetricKind.GOAL_RING, TodayMetricCatalog.definition("burn")?.kind)
        assertEquals(TodayMetricKind.GOAL_RING, TodayMetricCatalog.definition("dist")?.kind)
        assertEquals(TodayMetricKind.GOAL_RING, TodayMetricCatalog.definition("int")?.kind)
        assertEquals(TodayMetricKind.GOAL_RING, TodayMetricCatalog.definition("floors")?.kind)
        assertEquals(TodayMetricKind.PAIR, TodayMetricCatalog.definition("sleep")?.kind)
        assertEquals(TodayMetricKind.PAIR, TodayMetricCatalog.definition("totcal")?.kind)
        assertEquals(TodayMetricKind.PURE_NUMBER, TodayMetricCatalog.definition("hrv")?.kind)
        assertEquals(TodayMetricKind.PURE_NUMBER, TodayMetricCatalog.definition("rhr")?.kind)
        assertEquals(TodayMetricKind.PURE_NUMBER, TodayMetricCatalog.definition("hr24")?.kind)
        assertEquals(TodayMetricKind.PURE_NUMBER, TodayMetricCatalog.definition("spo2")?.kind)
        assertEquals(TodayMetricKind.PURE_NUMBER, TodayMetricCatalog.definition("skin")?.kind)
        assertEquals(10_000.0, TodayMetricCatalog.definition("steps")?.defaultGoalTarget)
        assertEquals(600.0, TodayMetricCatalog.definition("burn")?.defaultGoalTarget)
        assertEquals(8000.0, TodayMetricCatalog.definition("dist")?.defaultGoalTarget)
        assertEquals(60.0, TodayMetricCatalog.definition("int")?.defaultGoalTarget)
        assertEquals(20.0, TodayMetricCatalog.definition("floors")?.defaultGoalTarget)
    }

    @Test
    fun loadsRawMetricMatrixWithAggregatePrecedenceAndGoalRings() = runTest {
        val (loader, _) = loaderFor()
        val allKeys = TodayMetricCatalog.definitions.map { it.key }
        val snapshot = loader.loadToday(pinnedKeys = allKeys, nowEpochMs = now, zoneId = zone)
        assertEquals("Sat, Dec 19", snapshot.dateLabel)
        assertEquals(dateIso, snapshot.localDateIso)
        assertEquals(12, snapshot.metrics.size)

        val metrics = snapshot.metrics.associateBy { it.key }
        val steps = metrics.getValue("steps")
        assertEquals(TodayMetricDataState.AVAILABLE, steps.dataState)
        assertEquals("8,420", steps.primaryText)
        assertEquals("84%", steps.goalPercentText)
        assertEquals(0.842f, steps.goalFraction!!, 0.0005f)
        assertEquals("8,420", steps.displayPrimaryText)
        assertEquals(10_000.0, steps.targetValue)
        assertEquals(TodayTargetSource.DEFAULT_GOAL, steps.targetSource)
        assertTrue(steps.detailLines.any { it == "Today raw value: 8,420 count" })
        assertTrue(steps.detailLines.any { it.startsWith("Goal: 10,000 count (default daily goal)") })
        assertTrue(steps.detailLines.any { it.startsWith("Source: ") })

        val sleep = metrics.getValue("sleep")
        assertEquals("7h 38m", sleep.primaryText)
        assertEquals("Wake 06:55", sleep.secondaryText)
        assertEquals("Sleep", sleep.label)
        assertTrue(sleep.detailLines.any { it.startsWith("Sleep session: ") })
        assertTrue(sleep.detailLines.any { it.startsWith("Light: ") })
        assertTrue(sleep.detailLines.any { it.startsWith("Deep: ") })
        assertTrue(sleep.detailLines.any { it.startsWith("REM: ") })

        val burn = metrics.getValue("burn")
        assertEquals("462 kcal", burn.primaryText)
        assertEquals("77%", burn.goalPercentText)
        assertEquals(600.0, burn.targetValue)

        val hrv = metrics.getValue("hrv")
        assertEquals("68", hrv.primaryText)
        assertEquals("ms", hrv.secondaryText)
        assertEquals("HRV", hrv.label)
        assertTrue(hrv.detailLines.any { it.startsWith("RMSSD: 68 ms") })
        assertTrue(hrv.detailLines.any { it.startsWith("Recorded: Dec 19, 07:00") })

        val rhr = metrics.getValue("rhr")
        assertEquals("58", rhr.primaryText)
        assertEquals("bpm", rhr.secondaryText)
        assertEquals("Resting HR", rhr.label)

        val hr = metrics.getValue("hr24")
        assertEquals("72", hr.primaryText)
        assertEquals("bpm", hr.secondaryText)
        assertTrue(hr.detailLines.any { it == "Today range: 58–120 bpm" })

        val distance = metrics.getValue("dist")
        assertEquals("6.1 km", distance.primaryText)
        assertEquals("76%", distance.goalPercentText)
        assertEquals(8000.0, distance.targetValue)
        assertTrue(distance.detailLines.any { it == "Today raw value: 6,100 m" })

        val intensity = metrics.getValue("int")
        assertEquals("48 min", intensity.primaryText)
        assertEquals("80%", intensity.goalPercentText)
        assertTrue(intensity.detailLines.any { it == "Moderate: 30m" })
        assertTrue(intensity.detailLines.any { it == "Vigorous: 18m" })

        val spo2 = metrics.getValue("spo2")
        assertEquals("98", spo2.primaryText)
        assertEquals("%", spo2.secondaryText)
        assertEquals("SpO2", spo2.label)

        val skin = metrics.getValue("skin")
        assertEquals("33.8", skin.primaryText)
        assertEquals("°C", skin.secondaryText)
        assertTrue(skin.detailLines.any { it == "Baseline: 33.8°C" })
        assertTrue(skin.detailLines.any { it.startsWith("Latest delta: 0.2°C at ") })
        assertTrue(skin.detailLines.any { it == "Measurement location code: 3" })

        val totalBurn = metrics.getValue("totcal")
        assertEquals("2,140", totalBurn.primaryText)
        assertEquals("kcal total", totalBurn.secondaryText)

        val floors = metrics.getValue("floors")
        assertEquals("14", floors.primaryText)
        assertEquals("70%", floors.goalPercentText)
        assertEquals(20.0, floors.targetValue)

        val zeroScoreText = buildString {
            snapshot.metrics.forEach { metric ->
                append(metric.label).append(' ')
                append(metric.primaryText).append(' ')
                append(metric.secondaryText).append(' ')
                metric.detailLines.forEach { append(it).append(' ') }
            }
            snapshot.trackRows.forEach { row ->
                append(row.title).append(' ')
                append(row.detailLine).append(' ')
                row.detailLines.forEach { append(it).append(' ') }
            }
        }
        assertFalse("Derived score copy must not appear: $zeroScoreText", zeroScoreText.contains("score", ignoreCase = true))
        assertFalse(zeroScoreText.contains("*Record"))
        assertFalse(zeroScoreText.contains("Vitals"))
        assertFalse(zeroScoreText.contains("Workouts"))
    }

    @Test
    fun rawRecordsFallbackWhenAggregatesAbsentIncludingMinutesSleepSubtitle() = runTest {
        val records = listOf(
            cachedRecord("steps-1", RecordTypeCode.STEPS, at(19, 8, 0), at(19, 8, 5), encode(StepsPayload.serializer(), StepsPayload(3000))),
            cachedRecord("steps-2", RecordTypeCode.STEPS, at(19, 9, 0), at(19, 9, 5), encode(StepsPayload.serializer(), StepsPayload(2000))),
            cachedRecord("burn-1", RecordTypeCode.ACTIVE_CALORIES_BURNED, at(19, 8, 0), at(19, 8, 5), encode(EnergyPayload.serializer(), EnergyPayload(150.0))),
            cachedRecord("burn-2", RecordTypeCode.ACTIVE_CALORIES_BURNED, at(19, 9, 0), at(19, 9, 5), encode(EnergyPayload.serializer(), EnergyPayload(50.0))),
            cachedRecord("total-1", RecordTypeCode.TOTAL_CALORIES_BURNED, at(19, 8, 0), at(19, 8, 5), encode(EnergyPayload.serializer(), EnergyPayload(800.0))),
            cachedRecord("total-2", RecordTypeCode.TOTAL_CALORIES_BURNED, at(19, 9, 0), at(19, 9, 5), encode(EnergyPayload.serializer(), EnergyPayload(300.0))),
            cachedRecord("dist-1", RecordTypeCode.DISTANCE, at(19, 8, 0), at(19, 8, 5), encode(DistancePayload.serializer(), DistancePayload(1000.0))),
            cachedRecord("dist-2", RecordTypeCode.DISTANCE, at(19, 9, 0), at(19, 9, 5), encode(DistancePayload.serializer(), DistancePayload(500.0))),
            cachedRecord("floors-1", RecordTypeCode.FLOORS_CLIMBED, at(19, 8, 0), at(19, 8, 5), encode(FloorsClimbedPayload.serializer(), FloorsClimbedPayload(3.0))),
            cachedRecord("floors-2", RecordTypeCode.FLOORS_CLIMBED, at(19, 9, 0), at(19, 9, 5), encode(FloorsClimbedPayload.serializer(), FloorsClimbedPayload(2.0))),
            cachedRecord("int-1", RecordTypeCode.ACTIVITY_INTENSITY, at(19, 8, 0), at(19, 8, 30), "{}"),
            cachedRecord("hrv-old", RecordTypeCode.HEART_RATE_VARIABILITY_RMSSD, at(19, 7, 0), at(19, 7, 1), encode(HeartRateVariabilityPayload.serializer(), HeartRateVariabilityPayload(70.0))),
            cachedRecord("hrv-new", RecordTypeCode.HEART_RATE_VARIABILITY_RMSSD, at(19, 8, 0), at(19, 8, 1), encode(HeartRateVariabilityPayload.serializer(), HeartRateVariabilityPayload(62.0))),
            cachedRecord("rhr-old", RecordTypeCode.RESTING_HEART_RATE, at(19, 5, 0), at(19, 5, 1), encode(RestingHeartRatePayload.serializer(), RestingHeartRatePayload(60))),
            cachedRecord("rhr-new", RecordTypeCode.RESTING_HEART_RATE, at(19, 6, 0), at(19, 6, 1), encode(RestingHeartRatePayload.serializer(), RestingHeartRatePayload(55))),
            cachedRecord(
                "hr-1",
                RecordTypeCode.HEART_RATE,
                at(19, 7, 0),
                at(19, 7, 10),
                encode(
                    HeartRatePayload.serializer(),
                    HeartRatePayload(
                        samples = listOf(
                            HeartRateSamplePayload(at(19, 7, 0), 60),
                            HeartRateSamplePayload(at(19, 7, 5), 80),
                        ),
                    ),
                ),
            ),
            cachedRecord("spo2-old", RecordTypeCode.OXYGEN_SATURATION, at(19, 5, 0), at(19, 5, 1), encode(OxygenSaturationPayload.serializer(), OxygenSaturationPayload(96.0))),
            cachedRecord("spo2-new", RecordTypeCode.OXYGEN_SATURATION, at(19, 6, 0), at(19, 6, 1), encode(OxygenSaturationPayload.serializer(), OxygenSaturationPayload(97.0))),
            cachedRecord(
                "skin-delta",
                RecordTypeCode.SKIN_TEMPERATURE,
                at(19, 6, 40),
                at(19, 6, 41),
                encode(
                    SkinTemperaturePayload.serializer(),
                    SkinTemperaturePayload(
                        baselineCelsius = null,
                        measurementLocation = 1,
                        deltas = listOf(SkinTempDeltaPayload(at(19, 6, 45), 0.4)),
                    ),
                ),
            ),
        )
        val aggregates = listOf(
            aggregateBucket("SLEEP_DURATION_SECONDS", dateIso, doubleValue = 27_480.0, unit = "s"),
        )
        val (loader, _) = loaderFor(records = records, aggregates = aggregates)
        val metrics = loader.loadToday(
            pinnedKeys = TodayMetricCatalog.definitions.map { it.key },
            nowEpochMs = now,
            zoneId = zone,
        ).metrics.associateBy { it.key }

        assertEquals("5,000", metrics.getValue("steps").primaryText)
        assertEquals("50%", metrics.getValue("steps").goalPercentText)
        assertEquals("200 kcal", metrics.getValue("burn").primaryText)
        assertEquals("33%", metrics.getValue("burn").goalPercentText)
        assertEquals("19%", metrics.getValue("dist").goalPercentText)
        assertEquals("1.5 km", metrics.getValue("dist").primaryText)
        assertEquals("5", metrics.getValue("floors").primaryText)
        assertEquals("25%", metrics.getValue("floors").goalPercentText)
        assertEquals("30 min", metrics.getValue("int").primaryText)
        assertEquals("50%", metrics.getValue("int").goalPercentText)
        assertEquals("1,100", metrics.getValue("totcal").primaryText)
        assertEquals("kcal total", metrics.getValue("totcal").secondaryText)
        assertEquals("62", metrics.getValue("hrv").primaryText)
        assertEquals("55", metrics.getValue("rhr").primaryText)
        assertEquals("70", metrics.getValue("hr24").primaryText)
        assertEquals("97", metrics.getValue("spo2").primaryText)
        assertEquals("0.4", metrics.getValue("skin").primaryText)
        assertEquals("°C delta", metrics.getValue("skin").secondaryText)

        val sleep = metrics.getValue("sleep")
        assertEquals("7h 38m", sleep.primaryText)
        assertEquals("458 min", sleep.secondaryText)
    }

    @Test
    fun deniedUnavailableMissingAndNoSnapshotPermissionsKeepGrantedMetricsCalm() = runTest {
        val records = fullRecords()
        val permissions = listOf(
            permissionSnapshot(TodayMetricCatalog.definition("steps")!!.requiredPermission, HealthPermissionState.DENIED),
            permissionSnapshot(TodayMetricCatalog.definition("sleep")!!.requiredPermission, HealthPermissionState.UNAVAILABLE),
            permissionSnapshot(TodayMetricCatalog.definition("burn")!!.requiredPermission, HealthPermissionState.GRANTED),
            permissionSnapshot(TodayMetricCatalog.definition("dist")!!.requiredPermission, HealthPermissionState.GRANTED),
        )
        val (loader, _) = loaderFor(
            records = records,
            aggregates = fullAggregates().filterNot { it.metricType == "DISTANCE_METERS" },
            permissions = permissions,
        )
        val snapshot = loader.loadToday(
            pinnedKeys = TodayMetricCatalog.defaultPinnedKeys,
            nowEpochMs = now,
            zoneId = zone,
        )
        val metrics = snapshot.metrics.associateBy { it.key }

        val steps = metrics.getValue("steps")
        assertEquals(TodayMetricDataState.PERMISSION_DENIED, steps.dataState)
        assertNull(steps.primaryText)
        assertEquals("—", steps.displayPrimaryText)
        assertFalse(steps.isAvailable)
        assertNotNull(steps.statusMessage)
        assertTrue(steps.statusMessage!!.contains("Permission denied"))
        assertTrue(steps.detailLines.any { it.contains("Permission denied") })

        val sleep = metrics.getValue("sleep")
        assertEquals(TodayMetricDataState.PERMISSION_UNAVAILABLE, sleep.dataState)
        assertEquals("—", sleep.displayPrimaryText)
        assertTrue(sleep.detailLines.any { it.contains("unavailable") })

        val burn = metrics.getValue("burn")
        assertEquals(TodayMetricDataState.AVAILABLE, burn.dataState)
        assertEquals("462 kcal", burn.primaryText)

        val distance = metrics.getValue("dist")
        assertEquals(TodayMetricDataState.MISSING_DATA, distance.dataState)
        assertNull(distance.primaryText)
        assertEquals("—", distance.displayPrimaryText)
        assertTrue(distance.statusMessage!!.contains("Permission is granted"))

        // No permission snapshot but cached HRV data exists: never hide raw data just because a snapshot is absent.
        val hrv = metrics.getValue("hrv")
        assertEquals(TodayMetricDataState.AVAILABLE, hrv.dataState)
        assertEquals("68", hrv.primaryText)
        assertNull(metrics["skin"])
        assertEquals(9, snapshot.metrics.size)
    }

    @Test
    fun cacheReadFailureForOneMetricDoesNotBlankOthers() = runTest {
        val (loader, cache) = loaderFor()
        cache.failingTypes += RecordTypeCode.HEART_RATE_VARIABILITY_RMSSD.code
        val snapshot = loader.loadToday(
            pinnedKeys = TodayMetricCatalog.defaultPinnedKeys,
            nowEpochMs = now,
            zoneId = zone,
        )
        val metrics = snapshot.metrics.associateBy { it.key }
        val hrv = metrics.getValue("hrv")
        assertFalse(hrv.isAvailable)
        assertEquals("—", hrv.displayPrimaryText)
        assertEquals("8,420", metrics.getValue("steps").primaryText)
        assertEquals("462 kcal", metrics.getValue("burn").primaryText)
        assertEquals(9, snapshot.metrics.size)
        assertTrue(metrics.getValue("sleep").isAvailable)
        assertTrue(metrics.getValue("spo2").isAvailable)
    }

    @Test
    fun routineTargetsOverrideGoalDenominatorsAndRenderMutedLocalPlannedRows() = runTest {
        val routines = listOf(
            RoutineTarget(
                targetId = "rt-steps",
                metricKey = "steps",
                label = "Step Goal",
                targetValue = 12_000.0,
                unit = "count",
                enabled = true,
                scheduledMinuteOfDay = 420,
            ),
            RoutineTarget(
                targetId = "rt-int",
                metricKey = "int",
                label = "Move More",
                targetValue = 80.0,
                unit = "min",
                enabled = true,
                scheduledMinuteOfDay = null,
            ),
            RoutineTarget(
                targetId = "rt-burn-disabled",
                metricKey = "burn",
                label = "Disabled Burn Goal",
                targetValue = 999.0,
                unit = "kcal",
                enabled = false,
                scheduledMinuteOfDay = 300,
            ),
        )
        val (loader, _) = loaderFor()
        val snapshot = loader.loadToday(
            pinnedKeys = TodayMetricCatalog.defaultPinnedKeys,
            routineTargets = routines,
            nowEpochMs = now,
            zoneId = zone,
        )
        val metrics = snapshot.metrics.associateBy { it.key }
        val steps = metrics.getValue("steps")
        assertEquals("70%", steps.goalPercentText)
        assertEquals(12_000.0, steps.targetValue)
        assertEquals(TodayTargetSource.LOCAL_ROUTINE_TARGET, steps.targetSource)
        assertTrue(
            steps.detailLines.any {
                it == "Goal: 12,000 count (local routine target (Step Goal))"
            },
        )
        val burn = metrics.getValue("burn")
        assertEquals("77%", burn.goalPercentText)
        assertEquals(TodayTargetSource.DEFAULT_GOAL, burn.targetSource)
        val intensity = metrics.getValue("int")
        assertEquals("60%", intensity.goalPercentText)
        assertEquals(80.0, intensity.targetValue)
        assertEquals(TodayTargetSource.LOCAL_ROUTINE_TARGET, intensity.targetSource)

        val routinesInTrack = snapshot.trackRows.filter { it.kind == TodayTrackKind.ROUTINE_TARGET }
        assertEquals(2, routinesInTrack.size)
        val stepRow = routinesInTrack.first { it.id == "routine_rt-steps" }
        assertEquals(TodayTrackRowStyle.PLANNED, stepRow.style)
        assertTrue(stepRow.isLocalRoutine)
        assertEquals("07:00", stepRow.timeLabel)
        assertEquals("Step Goal", stepRow.title)
        assertEquals("Planned · 12,000 count goal", stepRow.detailLine)
        assertNotNull(stepRow.detailLines.firstOrNull { it == "Local routine target · Stored on device" })
        assertNotNull(stepRow.detailLines.firstOrNull { it == "Schedule: 07:00" })
        assertNotNull(stepRow.detailLines.firstOrNull { it == "Goal: 12,000 count" })
        assertNotNull(stepRow.detailLines.firstOrNull { it == "Metric: Steps" })
        assertNotNull(stepRow.detailLines.firstOrNull { it == "Target label: Step Goal" })
        assertFalse(stepRow.detailLines.any { it.contains("Health Connect") })

        val anytimeRow = routinesInTrack.first { it.id == "routine_rt-int" }
        assertEquals("Anytime", anytimeRow.timeLabel)
        assertEquals("Move More", anytimeRow.title)
        assertEquals("Planned · 80 min goal", anytimeRow.detailLine)
        assertNull(snapshot.trackRows.firstOrNull { it.id == "routine_rt-burn-disabled" })
    }

    @Test
    fun trackRowsListOvernightSleepWorkoutSummaryPlannedHcAndRoutineChronologically() = runTest {
        val routine = RoutineTarget(
            targetId = "rt-1",
            metricKey = "steps",
            label = "Morning Walk",
            targetValue = 7500.0,
            unit = "count",
            enabled = true,
            scheduledMinuteOfDay = 420,
        )
        val (loader, cache) = loaderFor()
        val snapshot = loader.loadToday(
            pinnedKeys = TodayMetricCatalog.defaultPinnedKeys,
            routineTargets = listOf(routine),
            nowEpochMs = now,
            zoneId = zone,
        )
        assertTrue(cache.overlapQueryCount > 0)

        val rows = snapshot.trackRows
        assertEquals(
            listOf(
                "sleep_sleep-1",
                "routine_rt-1",
                "workout_workout-1",
                "summary_now",
                "planned_planned-1",
            ),
            rows.map { it.id },
        )
        assertEquals(
            listOf(
                TodayTrackRowStyle.RECORDED,
                TodayTrackRowStyle.PLANNED,
                TodayTrackRowStyle.RECORDED,
                TodayTrackRowStyle.RECORDED,
                TodayTrackRowStyle.PLANNED,
            ),
            rows.map { it.style },
        )
        assertEquals(
            listOf(
                TodayTrackKind.SLEEP,
                TodayTrackKind.ROUTINE_TARGET,
                TodayTrackKind.WORKOUT,
                TodayTrackKind.SUMMARY,
                TodayTrackKind.PLANNED_WORKOUT,
            ),
            rows.map { it.kind },
        )
        assertEquals(rows.map { it.sortEpochMs }.sorted(), rows.map { it.sortEpochMs })
        assertTrue("Only recorded sleep/workout/summary rows; never planned sleep", rows.none { it.title.contains("Sleep") && it.style == TodayTrackRowStyle.PLANNED })

        val sleep = rows[0]
        assertEquals("06:55", sleep.timeLabel)
        assertEquals("Sleep 7h 55m", sleep.title)
        assertTrue(sleep.detailLine.contains("Light 4h"))
        assertTrue(sleep.detailLine.contains("Deep 2h"))
        assertTrue(sleep.detailLine.contains("REM 1h 55m"))
        assertTrue(sleep.detailLines.any { it.startsWith("Start: Dec 18, 23:00") })
        assertTrue(sleep.detailLines.any { it.startsWith("End: Dec 19, 06:55") })
        assertTrue(sleep.detailLines.any { it == "Duration: 7h 55m" })
        assertTrue(sleep.detailLines.any { it.startsWith("Awake") || it.startsWith("Light:") })
        assertFalse(sleep.canOpenWorkoutDetail)

        val workout = rows[2]
        assertEquals("07:30", workout.timeLabel)
        assertEquals("Morning Run · 5 km", workout.title)
        assertEquals("30 min", workout.detailLine)
        assertEquals("workout-1", workout.recordId)
        assertTrue(workout.canOpenWorkoutDetail)
        assertTrue(workout.detailLines.any { it == "Title: Morning Run" })
        assertTrue(workout.detailLines.any { it == "Duration: 30 min" })
        assertTrue(workout.detailLines.any { it == "Notes: Easy loop" })
        assertTrue(workout.detailLines.any { it == "Lap distances: 5 km" })
        assertTrue(workout.detailLines.any { it.startsWith("Source: com.example.run · RunCo Runner · Method: Active recording") })

        val summary = rows[3]
        assertEquals("Now", summary.timeLabel)
        assertEquals("8,420 steps", summary.title)
        assertEquals("Now · 8,420 steps", "${summary.timeLabel} · ${summary.title}")
        assertEquals("462 active kcal", summary.detailLine)
        assertFalse(summary.canOpenWorkoutDetail)

        val planned = rows[4]
        assertEquals("18:00", planned.timeLabel)
        assertEquals("Evening Yoga", planned.title)
        assertEquals("Planned · 45 min", planned.detailLine)
        assertFalse(planned.canOpenWorkoutDetail)
        assertTrue(planned.detailLines.any { it == "Planned workout: Evening Yoga" })
        assertTrue(planned.detailLines.any { it == "Duration: 45 min" })
        assertTrue(planned.detailLines.any { it == "Notes: Wind down" })
        assertTrue(planned.detailLines.any { it.startsWith("Source: com.example.planner") })
    }

    @Test
    fun emptyDayShowsCalmMissingMetricsAndNeverFabricatesTrackRows() = runTest {
        val cache = FakeHealthCacheRepository(emptyList(), emptyList())
        val loader = TodayDataLoader(
            healthCacheRepository = cache,
            permissionStateRepository = FakePermissionStateRepository(emptyList()),
            clockEpochMs = { now },
            defaultZoneId = zone,
        )
        val snapshot = loader.loadToday(nowEpochMs = now, zoneId = zone)
        assertEquals("Sat, Dec 19", snapshot.dateLabel)
        assertEquals(9, snapshot.metrics.size)
        for (metric in snapshot.metrics) {
            assertEquals(TodayMetricDataState.MISSING_DATA, metric.dataState)
            assertNull(metric.primaryText)
            assertEquals("—", metric.displayPrimaryText)
            assertFalse(metric.isAvailable)
            assertTrue(metric.detailLines.isNotEmpty())
        }
        assertTrue(snapshot.trackRows.isEmpty())
    }

    @Test
    fun trackRowSummaryFallsBackToActiveKcalWhenStepsMissing() = runTest {
        val records = listOf(
            cachedRecord(
                "burn-1",
                RecordTypeCode.ACTIVE_CALORIES_BURNED,
                at(19, 8, 0),
                at(19, 8, 5),
                encode(EnergyPayload.serializer(), EnergyPayload(200.0)),
            ),
        )
        val (loader, _) = loaderFor(records = records, aggregates = emptyList())
        val snapshot = loader.loadToday(
            pinnedKeys = TodayMetricCatalog.defaultPinnedKeys,
            nowEpochMs = now,
            zoneId = zone,
        )
        val summary = snapshot.trackRows.single { it.id == "summary_now" }
        assertEquals("Now", summary.timeLabel)
        assertEquals("200 active kcal", summary.title)
        assertEquals("Active energy recorded today", summary.detailLine)
    }

    @Test
    fun revokedSleepWorkoutAndPlannedPermissionsHideCachedTrackRows() = runTest {
        val permissions = grantedPermissions()
            .filterNot {
                it.permissionName in setOf(
                    RecordTypeCode.SLEEP_SESSION.permissionName,
                    RecordTypeCode.EXERCISE_SESSION.permissionName,
                    RecordTypeCode.PLANNED_EXERCISE_SESSION.permissionName,
                )
            } + listOf(
            permissionSnapshot(RecordTypeCode.SLEEP_SESSION.permissionName, HealthPermissionState.DENIED),
            permissionSnapshot(RecordTypeCode.EXERCISE_SESSION.permissionName, HealthPermissionState.UNAVAILABLE),
            permissionSnapshot(RecordTypeCode.PLANNED_EXERCISE_SESSION.permissionName, HealthPermissionState.DENIED),
        )
        val (loader, _) = loaderFor(permissions = permissions)
        val snapshot = loader.loadToday(
            pinnedKeys = TodayMetricCatalog.defaultPinnedKeys,
            nowEpochMs = now,
            zoneId = zone,
        )
        assertTrue(snapshot.trackRows.none { it.kind == TodayTrackKind.SLEEP })
        assertTrue(snapshot.trackRows.none { it.kind == TodayTrackKind.WORKOUT })
        assertTrue(snapshot.trackRows.none { it.kind == TodayTrackKind.PLANNED_WORKOUT })
        assertNotNull(snapshot.trackRows.singleOrNull { it.id == "summary_now" })
    }

    @Test
    fun overnightSkinTemperatureStartingBeforeMidnightLoadsViaOverlap() = runTest {
        val records = listOf(
            cachedRecord(
                recordId = "skin-overnight",
                typeCode = RecordTypeCode.SKIN_TEMPERATURE,
                startTimeEpochMs = at(18, 23, 0),
                endTimeEpochMs = at(19, 6, 45),
                payloadJson = encode(
                    SkinTemperaturePayload.serializer(),
                    SkinTemperaturePayload(
                        baselineCelsius = 33.4,
                        measurementLocation = 3,
                        deltas = listOf(SkinTempDeltaPayload(at(19, 4, 0), -0.3)),
                    ),
                ),
            ),
        )
        val (loader, cache) = loaderFor(records = records, aggregates = emptyList())
        val snapshot = loader.loadToday(
            pinnedKeys = listOf(TodayMetricCatalog.KEY_SKIN_TEMP, TodayMetricCatalog.KEY_STEPS, TodayMetricCatalog.KEY_SLEEP),
            nowEpochMs = now,
            zoneId = zone,
        )
        assertTrue(cache.overlapQueryCount >= 2)
        val skin = snapshot.metrics.first { it.key == TodayMetricCatalog.KEY_SKIN_TEMP }
        assertEquals(TodayMetricDataState.AVAILABLE, skin.dataState)
        assertEquals("33.4", skin.primaryText)
        assertEquals("°C", skin.secondaryText)
    }

    @Test
    fun routineTargetsSortByLocalWallClockTimeOnDstTransitionDays() = runTest {
        val nyZone = ZoneId.of("America/New_York")
        for ((month, day) in listOf(3 to 8, 11 to 1)) {
            val workoutStart = java.time.LocalDateTime.of(2026, month, day, 7, 30)
                .atZone(nyZone).toInstant().toEpochMilli()
            val workoutEnd = java.time.LocalDateTime.of(2026, month, day, 8, 0)
                .atZone(nyZone).toInstant().toEpochMilli()
            val midday = java.time.LocalDateTime.of(2026, month, day, 12, 0)
                .atZone(nyZone).toInstant().toEpochMilli()
            val workoutRecord = cachedRecord(
                recordId = "workout-dst-$month-$day",
                typeCode = RecordTypeCode.EXERCISE_SESSION,
                startTimeEpochMs = workoutStart,
                endTimeEpochMs = workoutEnd,
                payloadJson = encode(
                    ExerciseSessionPayload.serializer(),
                    ExerciseSessionPayload(exerciseType = 56, title = "DST Run"),
                ),
            )
            val routine = RoutineTarget(
                targetId = "rt-dst-$month-$day",
                metricKey = "steps",
                label = "Morning Walk",
                targetValue = 7500.0,
                unit = "count",
                enabled = true,
                scheduledMinuteOfDay = 7 * 60,
            )
            val (loader, _) = loaderFor(records = listOf(workoutRecord), aggregates = emptyList())
            val rows = loader.loadTrackRows(
                routineTargets = listOf(routine),
                nowEpochMs = midday,
                zoneId = nyZone,
            )
            assertEquals(
                "07:00 routine must precede 07:30 workout on 2026-$month-$day DST transition",
                listOf("routine_rt-dst-$month-$day", "workout_workout-dst-$month-$day"),
                rows.map { it.id },
            )
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun rapidTogglePinnedSerializesWritesAndIgnoresStaleRoomEmissions() = runTest {
        val mainDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(mainDispatcher)
        try {
            val firstWriteGate = CompletableDeferred<Unit>()
            val firstWriteStarted = CompletableDeferred<Unit>()
            val delegate = FakeAppStateRepository()
            var activeWrites = 0
            var maxConcurrentWrites = 0
            val writtenHistory = mutableListOf<List<String>>()
            val writtenSlotsHistory = mutableListOf<List<PinnedSlot>>()
            val slotsFlow = MutableStateFlow<List<PinnedSlot>>(emptyList())

            val gatedRepo = object : AppStateRepository by delegate {
                override fun observePinnedSlots(): Flow<List<PinnedSlot>> = slotsFlow

                override suspend fun replacePinnedSlots(slots: List<PinnedSlot>, updatedEpochMs: Long) {
                    activeWrites += 1
                    if (activeWrites > maxConcurrentWrites) maxConcurrentWrites = activeWrites
                    val keys = slots.sortedBy { it.slotIndex }.map { it.metricKey }
                    writtenHistory += keys
                    writtenSlotsHistory += slots
                    try {
                        if (writtenHistory.size == 1) {
                            firstWriteStarted.complete(Unit)
                            firstWriteGate.await()
                        }
                        delegate.replacePinnedSlots(slots, updatedEpochMs)
                    } finally {
                        activeWrites -= 1
                    }
                }
            }

            val viewModel = TodayViewModel(
                healthCacheRepository = FakeHealthCacheRepository(emptyList(), emptyList()),
                permissionStateRepository = FakePermissionStateRepository(emptyList()),
                appStateRepository = gatedRepo,
                dispatchers = TestDispatcherProvider(),
                clockEpochMs = { now },
                zoneId = zone,
            )
            advanceUntilIdle()

            viewModel.togglePinned(TodayMetricCatalog.KEY_SKIN_TEMP)
            testScheduler.runCurrent()
            firstWriteStarted.await()

            // Rapid taps while write 1 is still in flight must conflate and serialize.
            viewModel.togglePinned(TodayMetricCatalog.KEY_FLOORS)
            viewModel.togglePinned(TodayMetricCatalog.KEY_TOTAL_BURN)
            testScheduler.runCurrent()

            firstWriteGate.complete(Unit)
            advanceUntilIdle()

            assertEquals("Writes must be strictly serialized", 1, maxConcurrentWrites)
            val expectedFinal = FocusGridCatalog.defaultLayout()
                .filter { it.kind == FocusBoxKind.SMALL }
                .map { it.metricKey } +
                listOf(
                    TodayMetricCatalog.KEY_SKIN_TEMP,
                    TodayMetricCatalog.KEY_FLOORS,
                    TodayMetricCatalog.KEY_TOTAL_BURN,
                )
            val decodedWrittenKeys = FocusGridCatalog.decodeFromPinnedSlots(
                writtenHistory.last().mapIndexed { index, key ->
                    PinnedSlot(slotIndex = index, metricKey = key, pageIndex = index / 3)
                },
            ).filter { it.kind == FocusBoxKind.SMALL }.map { it.metricKey }
            assertEquals(expectedFinal.toSet(), decodedWrittenKeys.toSet())
            assertEquals(expectedFinal.toSet(), viewModel.uiState.value.pinnedKeys.toSet())

            // Delayed stale Room emission from write 1 must not revert pinnedKeys.
            slotsFlow.value = writtenSlotsHistory.first()
            advanceUntilIdle()
            assertEquals(expectedFinal.toSet(), viewModel.uiState.value.pinnedKeys.toSet())
        } finally {
            Dispatchers.resetMain()
        }
    }
}
