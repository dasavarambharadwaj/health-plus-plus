package io.github.dasavarambharadwaj.healthplusplus.healthdata

import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ChangeTokenEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseRouteStatus
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRatePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.HeartRateSamplePayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordEntryEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RoutePointPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.StepsPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.TypeStateEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.GuardSnapshot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthConnectAvailability
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthFeatureFlag
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionCatalog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionGroup
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataError
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataResult
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncReason
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.AggregateCacheCoordinator
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.AggregateMetricKey
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.AggregateMetricValue
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.ChangesPageData
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.DeltaSyncEngine
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.HeartRateMinuteRollup
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.RecordsPageData
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncConfig
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncDataSource
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncLastOutcome
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncRunResult
import io.github.dasavarambharadwaj.healthplusplus.healthdata.sync.SyncStateStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DeltaSyncEngineTest {

    private val utc: ZoneId = ZoneId.of("UTC")
    private val dayMs: Long = 86_400_000L
    private val baseNowMs: Long = LocalDate.of(2026, 12, 20).atStartOfDay(utc).toInstant().toEpochMilli() + 3_600_000L

    @Test
    fun partialPermissionsSyncGrantedTypesAndRecordDeniedTypesWithoutCrash() = runTest {
        SqliteTestCache().use { cache ->
            val store = InMemorySyncStateStore()
            val logs = mutableListOf<String>()
            val source = FakeSyncDataSource(
                grantedPermissions = setOf("android.permission.health.READ_STEPS"),
                readPages = mapOf(
                    RecordTypeCode.STEPS to listOf(
                        RecordsPageData(
                            records = listOf(stepsEntry("secret-rec-id-steps-1", 4321L, baseNowMs - 10_000L)),
                            nextPageToken = null,
                        ),
                    ),
                ),
            )
            val engine = createEngine(cache, source, store, logs = logs)

            val result = engine.runSync(SyncReason.APP_OPEN, isForeground = true)
            assertTrue(result is SyncRunResult.Completed)
            assertEquals(1, cache.recordEntryDao.countByType(RecordTypeCode.STEPS.code))
            assertEquals(0, cache.recordEntryDao.countByType(RecordTypeCode.SLEEP_SESSION.code))
            assertEquals(
                "PERMISSION_DENIED",
                cache.typeStateDao.findByType(RecordTypeCode.SLEEP_SESSION.code)?.lastErrorCode,
            )
            assertEquals(null, cache.typeStateDao.findByType(RecordTypeCode.STEPS.code)?.lastErrorCode)
            // Token requested ONLY for granted types (STEPS + STEPS_CADENCE share READ_STEPS).
            assertEquals(
                listOf(setOf(RecordTypeCode.STEPS, RecordTypeCode.STEPS_CADENCE)),
                source.tokenRequests,
            )
            // Logs must omit health values, record timestamps, names, and IDs.
            assertTrue(logs.none { it.contains("4321") || it.contains("secret-rec-id") })
            assertTrue(logs.none { it.contains((baseNowMs - 10_000L).toString()) })
        }
    }

    @Test
    fun partialGroupPermissionRevocationFallsBackPerType() = runTest {
        SqliteTestCache().use { cache ->
            val store = InMemorySyncStateStore()
            val source = FakeSyncDataSource(
                grantedPermissions = setOf(
                    "android.permission.health.READ_STEPS",
                    "android.permission.health.READ_DISTANCE",
                ),
                tokenErrorByArea = mapOf(
                    HealthPermissionGroup.ACTIVITY_AND_WORKOUTS.name to
                        HealthDataError.PermissionDenied("SecurityException"),
                ),
                readErrorByType = mapOf(
                    RecordTypeCode.DISTANCE to HealthDataError.PermissionDenied("SecurityException"),
                ),
                readPages = mapOf(
                    RecordTypeCode.STEPS to listOf(
                        RecordsPageData(listOf(stepsEntry("s-1", 100L, baseNowMs - 5_000L)), null),
                    ),
                ),
            )
            val engine = createEngine(cache, source, store)
            val result = engine.runSync(SyncReason.APP_OPEN, isForeground = true)
            assertTrue(result is SyncRunResult.Completed)
            assertEquals(1, cache.recordEntryDao.countByType(RecordTypeCode.STEPS.code))
            assertEquals(
                "PERMISSION_DENIED",
                cache.typeStateDao.findByType(RecordTypeCode.DISTANCE.code)?.lastErrorCode,
            )
            // Narrowed token acquired and persisted for succeededTypes only.
            assertEquals(
                "fresh-token",
                cache.changeTokenDao.findByArea(HealthPermissionGroup.ACTIVITY_AND_WORKOUTS.name)?.token,
            )
            assertEquals(
                setOf(RecordTypeCode.STEPS, RecordTypeCode.STEPS_CADENCE),
                store.getTokenTypes(HealthPermissionGroup.ACTIVITY_AND_WORKOUTS.name),
            )
        }
    }

    @Test
    fun fetchesFreshTokenBeforeDrainAndKeepsPreviousTokenOnFailure() = runTest {
        SqliteTestCache().use { cache ->
            val store = InMemorySyncStateStore()
            val area = HealthPermissionGroup.ACTIVITY_AND_WORKOUTS.name
            cache.changeTokenDao.replace(ChangeTokenEntity(area, "old-token", 100L, 100L))
            store.setTokenTypes(area, setOf(RecordTypeCode.STEPS, RecordTypeCode.STEPS_CADENCE), 100L)

            val source = FakeSyncDataSource(
                grantedPermissions = setOf("android.permission.health.READ_STEPS"),
                nextToken = "fresh-token-1",
                changesByToken = mapOf(
                    "old-token" to listOf(HealthDataResult.Failure(HealthDataError.RateLimited)),
                ),
            )
            val engine = createEngine(cache, source, store)
            engine.runSync(SyncReason.APP_OPEN, isForeground = true)

            assertEquals("GET_CHANGES_TOKEN", source.callOrder.first())
            assertEquals("GET_CHANGES:old-token", source.callOrder[1])
            assertEquals("old-token", cache.changeTokenDao.findByArea(area)?.token)

            // Retry once rate limit clears: fresh token saved AFTER drain completes.
            source.callOrder.clear()
            source.resetChangeCursors()
            source.nextToken = "fresh-token-2"
            source.changesByToken = mapOf(
                "old-token" to listOf(
                    HealthDataResult.Success(
                        ChangesPageData(
                            upserted = listOf(stepsEntry("s-new", 500L, baseNowMs - 1_000L)),
                            deletedIds = emptyList(),
                            nextChangesToken = "mid-token",
                            hasMore = false,
                            changesTokenExpired = false,
                        ),
                    ),
                ),
            )
            engine.runSync(SyncReason.APP_OPEN, isForeground = true)
            assertEquals("GET_CHANGES_TOKEN", source.callOrder.first())
            assertEquals("GET_CHANGES:old-token", source.callOrder[1])
            assertEquals("fresh-token-2", cache.changeTokenDao.findByArea(area)?.token)
        }
    }

    @Test
    fun samePageUpsertAndDeleteRetainsUpsertedRecordAndDeletesOthers() = runTest {
        SqliteTestCache().use { cache ->
            val store = InMemorySyncStateStore()
            val area = HealthPermissionGroup.ACTIVITY_AND_WORKOUTS.name
            cache.recordEntryDao.replaceAll(
                listOf(
                    stepsEntry("x", 10L, baseNowMs - 20_000L),
                    stepsEntry("y", 20L, baseNowMs - 15_000L),
                ),
            )
            cache.changeTokenDao.replace(ChangeTokenEntity(area, "tok-1", 100L, 100L))
            store.setTokenTypes(area, setOf(RecordTypeCode.STEPS, RecordTypeCode.STEPS_CADENCE), 100L)

            val source = FakeSyncDataSource(
                grantedPermissions = setOf("android.permission.health.READ_STEPS"),
                nextToken = "tok-2",
                changesByToken = mapOf(
                    "tok-1" to listOf(
                        HealthDataResult.Success(
                            ChangesPageData(
                                upserted = listOf(stepsEntry("x", 99L, baseNowMs - 20_000L)),
                                deletedIds = listOf("x", "y"),
                                nextChangesToken = "tok-page-2",
                                hasMore = false,
                                changesTokenExpired = false,
                            ),
                        ),
                    ),
                ),
            )
            val engine = createEngine(cache, source, store)
            engine.runSync(SyncReason.APP_OPEN, isForeground = true)

            val remaining = cache.recordEntryDao.findByIds(listOf("x", "y"))
            assertEquals(1, remaining.size)
            assertEquals("x", remaining.single().recordId)
            assertEquals(99L, RecordPayloadCodec.decode(StepsPayload.serializer(), remaining.single().payloadJson).count)
            assertEquals("tok-2", cache.changeTokenDao.findByArea(area)?.token)
        }
    }

    @Test
    fun expiredCursorFallsBackToTimeRangeReadFromLastSyncMinusOverlapThenSavesFreshToken() = runTest {
        SqliteTestCache().use { cache ->
            val store = InMemorySyncStateStore()
            val area = HealthPermissionGroup.ACTIVITY_AND_WORKOUTS.name
            val lastSync = baseNowMs - 5L * dayMs
            cache.typeStateDao.replace(
                TypeStateEntity(
                    typeCode = RecordTypeCode.STEPS.code,
                    permissionArea = area,
                    backfilledFromEpochMs = baseNowMs - 20L * dayMs,
                    lastSyncEpochMs = lastSync,
                    recordCount = 0,
                ),
            )
            cache.changeTokenDao.replace(ChangeTokenEntity(area, "expired-tok", 100L, 100L))
            store.setTokenTypes(area, setOf(RecordTypeCode.STEPS, RecordTypeCode.STEPS_CADENCE), 100L)

            val source = FakeSyncDataSource(
                grantedPermissions = setOf("android.permission.health.READ_STEPS"),
                nextToken = "brand-new-tok",
                changesByToken = mapOf(
                    "expired-tok" to listOf(
                        HealthDataResult.Success(
                            ChangesPageData(
                                upserted = emptyList(),
                                deletedIds = emptyList(),
                                nextChangesToken = "unused",
                                hasMore = false,
                                changesTokenExpired = true,
                            ),
                        ),
                    ),
                ),
                readPages = mapOf(
                    RecordTypeCode.STEPS to listOf(
                        RecordsPageData(listOf(stepsEntry("backfill-1", 321L, baseNowMs - 2L * dayMs)), null),
                    ),
                ),
            )
            val engine = createEngine(cache, source, store)
            engine.runSync(SyncReason.APP_OPEN, isForeground = true)

            val expectedStart = lastSync - 2L * dayMs
            assertTrue(
                source.readRequests.any { it.first == RecordTypeCode.STEPS && it.second == expectedStart },
            )
            assertEquals(1, cache.recordEntryDao.countByType(RecordTypeCode.STEPS.code))
            assertEquals("brand-new-tok", cache.changeTokenDao.findByArea(area)?.token)
        }
    }

    @Test
    fun changesTokenExpiredErrorAndClockRollbackFallbackUseValidNonEmptyRange() = runTest {
        SqliteTestCache().use { cache ->
            val store = InMemorySyncStateStore()
            val area = HealthPermissionGroup.ACTIVITY_AND_WORKOUTS.name
            val futureLastSync = baseNowMs + 2L * dayMs // simulates clock rollback
            cache.typeStateDao.replace(
                TypeStateEntity(
                    typeCode = RecordTypeCode.STEPS.code,
                    permissionArea = area,
                    backfilledFromEpochMs = baseNowMs - 20L * dayMs,
                    lastSyncEpochMs = futureLastSync,
                    recordCount = 0,
                ),
            )
            cache.changeTokenDao.replace(ChangeTokenEntity(area, "expired-err-tok", 100L, 100L))
            store.setTokenTypes(area, setOf(RecordTypeCode.STEPS, RecordTypeCode.STEPS_CADENCE), 100L)

            val source = FakeSyncDataSource(
                grantedPermissions = setOf("android.permission.health.READ_STEPS"),
                nextToken = "recovered-tok",
                changesByToken = mapOf(
                    "expired-err-tok" to listOf(
                        HealthDataResult.Failure(HealthDataError.ChangesTokenExpired),
                    ),
                ),
                readPages = mapOf(
                    RecordTypeCode.STEPS to listOf(
                        RecordsPageData(listOf(stepsEntry("rb-1", 123L, baseNowMs - 1_000L)), null),
                    ),
                ),
            )
            val engine = createEngine(cache, source, store)
            engine.runSync(SyncReason.APP_OPEN, isForeground = true)

            val stepsRead = source.readRequests.first { it.first == RecordTypeCode.STEPS }
            assertTrue("Expected start < end, got $stepsRead", stepsRead.second < stepsRead.third)
            assertEquals(1, cache.recordEntryDao.countByType(RecordTypeCode.STEPS.code))
            assertEquals("recovered-tok", cache.changeTokenDao.findByArea(area)?.token)
        }
    }

    @Test
    fun backgroundVisibilityGateSkipsAllPullsWhenRestricted() = runTest {
        SqliteTestCache().use { cache ->
            val store = InMemorySyncStateStore()
            val area = HealthPermissionGroup.ACTIVITY_AND_WORKOUTS.name
            cache.recordEntryDao.replaceAll(listOf(stepsEntry("keep-me", 444L, baseNowMs - 1_000L)))
            cache.changeTokenDao.replace(ChangeTokenEntity(area, "keep-tok", 100L, 100L))

            val source = FakeSyncDataSource(
                grantedPermissions = setOf("android.permission.health.READ_STEPS"),
                features = HealthFeatureFlag.entries.associateWith { false },
            )
            val engine = createEngine(cache, source, store)

            val res = engine.runSync(SyncReason.PERIODIC_BACKGROUND, isForeground = false)
            assertTrue(res is SyncRunResult.SkippedBackgroundRestricted)
            assertTrue(source.tokenRequests.isEmpty())
            assertTrue(source.readRequests.isEmpty())
            assertTrue(source.aggregateCalls.isEmpty())
            assertEquals(1, cache.recordEntryDao.countByType(RecordTypeCode.STEPS.code))
            assertEquals("keep-tok", cache.changeTokenDao.findByArea(area)?.token)
            assertEquals(SyncLastOutcome.STATUS_SKIPPED_BACKGROUND_RESTRICTED, store.getLastOutcome()?.status)
        }
    }

    @Test
    fun withheldExerciseRoutesReReadOnForegroundCappedAndLeaveRowIntactOnDenied() = runTest {
        SqliteTestCache().use { cache ->
            val store = InMemorySyncStateStore()
            val area = HealthPermissionGroup.ACTIVITY_AND_WORKOUTS.name
            cache.changeTokenDao.replace(ChangeTokenEntity(area, "tok-ex", 100L, 100L))
            store.setTokenTypes(
                area,
                setOf(RecordTypeCode.EXERCISE_SESSION, RecordTypeCode.CYCLING_PEDALING_CADENCE),
                100L,
            )
            store.setLastSweepEpochMs(baseNowMs)

            cache.recordEntryDao.replaceAll(
                listOf(
                    exerciseEntry("w-1", ExerciseRouteStatus.CONSENT_REQUIRED, baseNowMs - 1_000L),
                    exerciseEntry("w-2", ExerciseRouteStatus.CONSENT_REQUIRED, baseNowMs - 2_000L),
                    exerciseEntry("w-3", ExerciseRouteStatus.CONSENT_REQUIRED, baseNowMs - 3_000L),
                ),
            )

            val source = FakeSyncDataSource(
                grantedPermissions = setOf("android.permission.health.READ_EXERCISE"),
                nextToken = "tok-ex-2",
                singleRecords = mapOf(
                    "w-1" to HealthDataResult.Success(
                        exerciseEntry(
                            "w-1",
                            ExerciseRouteStatus.DATA,
                            baseNowMs - 1_000L,
                            routePoints = listOf(RoutePointPayload(baseNowMs - 900L, 12.97, 77.59)),
                        ),
                    ),
                    "w-2" to HealthDataResult.Failure(HealthDataError.PermissionDenied("SecurityException")),
                    "w-3" to HealthDataResult.Success(
                        exerciseEntry("w-3", ExerciseRouteStatus.DATA, baseNowMs - 3_000L),
                    ),
                ),
            )

            val engine = createEngine(
                cache,
                source,
                store,
                config = SyncConfig(withheldRouteRetryLimit = 2),
            )
            val result = engine.runSync(SyncReason.APP_OPEN, isForeground = true) as SyncRunResult.Completed

            assertEquals(1, result.routesRefreshedCount)
            assertEquals(listOf("w-1", "w-2"), source.singleRecordRequests)
            val w1 = cache.recordEntryDao.findByIds(listOf("w-1")).single()
            assertEquals(
                ExerciseRouteStatus.DATA,
                RecordPayloadCodec.decodeExerciseSession(w1.payloadJson).routeStatus,
            )
            val w2 = cache.recordEntryDao.findByIds(listOf("w-2")).single()
            assertEquals(
                ExerciseRouteStatus.CONSENT_REQUIRED,
                RecordPayloadCodec.decodeExerciseSession(w2.payloadJson).routeStatus,
            )
            // w-3 was skipped because withheldRouteRetryLimit = 2.
            val w3 = cache.recordEntryDao.findByIds(listOf("w-3")).single()
            assertEquals(
                ExerciseRouteStatus.CONSENT_REQUIRED,
                RecordPayloadCodec.decodeExerciseSession(w3.payloadJson).routeStatus,
            )
        }
    }

    @Test
    fun periodicAddOnlySweepInsertsMissingRecordsWithoutOverwritingOrDeleting() = runTest {
        SqliteTestCache().use { cache ->
            val store = InMemorySyncStateStore()
            val area = HealthPermissionGroup.ACTIVITY_AND_WORKOUTS.name
            val hrArea = HealthPermissionGroup.HEART_AND_RESPIRATORY.name
            cache.changeTokenDao.replace(ChangeTokenEntity(area, "tok-s", 100L, 100L))
            cache.changeTokenDao.replace(ChangeTokenEntity(hrArea, "tok-hr", 100L, 100L))
            store.setTokenTypes(area, setOf(RecordTypeCode.STEPS, RecordTypeCode.STEPS_CADENCE), 100L)
            store.setTokenTypes(hrArea, setOf(RecordTypeCode.HEART_RATE), 100L)
            store.setLastSweepEpochMs(baseNowMs - 25L * 3_600_000L) // > 24h elapsed

            cache.recordEntryDao.replaceAll(
                listOf(stepsEntry("existing-1", 111L, baseNowMs - 10_000L)),
            )

            val minuteBase = (baseNowMs - 600_000L) / 60_000L * 60_000L
            val source = FakeSyncDataSource(
                grantedPermissions = setOf(
                    "android.permission.health.READ_STEPS",
                    "android.permission.health.READ_HEART_RATE",
                ),
                nextToken = "tok-after",
                readPages = mapOf(
                    RecordTypeCode.STEPS to listOf(
                        RecordsPageData(
                            records = listOf(
                                stepsEntry("existing-1", 999L, baseNowMs - 10_000L), // must NOT overwrite
                                stepsEntry("missed-import", 222L, baseNowMs - 20_000L), // must insert
                            ),
                            nextPageToken = null,
                        ),
                    ),
                    RecordTypeCode.HEART_RATE to listOf(
                        RecordsPageData(
                            records = listOf(
                                heartRateEntry("hr-sweep-1", "com.example.watch", minuteBase, listOf(60L, 80L)),
                            ),
                            nextPageToken = null,
                        ),
                    ),
                ),
                aggregateValuesByDate = mapOf(
                    LocalDate.of(2026, 12, 20).toString() to listOf(
                        AggregateMetricValue(AggregateMetricKey.STEPS_COUNT, longValue = 333L),
                    ),
                ),
            )
            val engine = createEngine(cache, source, store)
            val result = engine.runSync(SyncReason.APP_OPEN, isForeground = true) as SyncRunResult.Completed

            assertEquals(2, result.sweepInsertedCount)
            assertEquals(2, cache.recordEntryDao.countByType(RecordTypeCode.STEPS.code))
            val existing = cache.recordEntryDao.findByIds(listOf("existing-1")).single()
            assertEquals(111L, RecordPayloadCodec.decode(StepsPayload.serializer(), existing.payloadJson).count)
            val inserted = cache.recordEntryDao.findByIds(listOf("missed-import")).single()
            assertEquals(222L, RecordPayloadCodec.decode(StepsPayload.serializer(), inserted.payloadJson).count)
            assertEquals(baseNowMs, store.getLastSweepEpochMs())
            assertEquals(1, cache.heartRateMinuteDao.findInRange(minuteBase / 60_000L, minuteBase / 60_000L).size)
            assertNotNull(cache.aggregateBucketDao.find(AggregateMetricKey.STEPS_COUNT.storageKey, "2026-12-20"))
        }
    }

    @Test
    fun backgroundSyncAllowedWhenBackgroundPermissionAndFeatureAvailable() = runTest {
        SqliteTestCache().use { cache ->
            val store = InMemorySyncStateStore()
            val source = FakeSyncDataSource(
                grantedPermissions = setOf(
                    "android.permission.health.READ_STEPS",
                    HealthPermissionCatalog.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND,
                ),
                features = mapOf(HealthFeatureFlag.READ_HEALTH_DATA_IN_BACKGROUND to true),
                readPages = mapOf(
                    RecordTypeCode.STEPS to listOf(
                        RecordsPageData(listOf(stepsEntry("bg-1", 50L, baseNowMs - 1_000L)), null),
                    ),
                ),
            )
            val engine = createEngine(cache, source, store)
            val res = engine.runSync(SyncReason.PERIODIC_BACKGROUND, isForeground = false)
            assertTrue(res is SyncRunResult.Completed)
            assertFalse(source.tokenRequests.isEmpty())
            assertEquals(1, cache.recordEntryDao.countByType(RecordTypeCode.STEPS.code))
        }
    }

    private fun createEngine(
        cache: SqliteTestCache,
        source: FakeSyncDataSource,
        store: InMemorySyncStateStore,
        config: SyncConfig = SyncConfig(),
        logs: MutableList<String> = mutableListOf(),
    ) = DeltaSyncEngine(
        dataSource = source,
        recordEntryDao = cache.recordEntryDao,
        typeStateDao = cache.typeStateDao,
        changeTokenDao = cache.changeTokenDao,
        transactionRunner = cache.transactionRunner,
        heartRateMinuteRollup = HeartRateMinuteRollup(cache.recordEntryDao, cache.heartRateMinuteDao),
        aggregateCacheCoordinator = AggregateCacheCoordinator(cache.aggregateBucketDao, source, config),
        syncStateStore = store,
        guardSnapshotProvider = { GuardSnapshot() },
        config = config,
        clockEpochMs = { baseNowMs },
        zoneIdProvider = { utc },
        logger = logs::add,
    )

    private fun stepsEntry(id: String, count: Long, startMs: Long) = RecordEntryEntity(
        recordId = id,
        typeCode = RecordTypeCode.STEPS.code,
        dataOriginPackage = "com.example.phone",
        recordingMethod = 2,
        startTimeEpochMs = startMs,
        endTimeEpochMs = startMs + 60_000L,
        lastModifiedEpochMs = startMs + 60_000L,
        payloadVersion = 1,
        payloadJson = RecordPayloadCodec.encode(StepsPayload.serializer(), StepsPayload(count)),
    )

    private fun exerciseEntry(
        id: String,
        routeStatus: ExerciseRouteStatus,
        startMs: Long,
        routePoints: List<RoutePointPayload> = emptyList(),
    ) = RecordEntryEntity(
        recordId = id,
        typeCode = RecordTypeCode.EXERCISE_SESSION.code,
        dataOriginPackage = "com.example.watch",
        recordingMethod = 1,
        startTimeEpochMs = startMs,
        endTimeEpochMs = startMs + 1_800_000L,
        lastModifiedEpochMs = startMs + 1_800_000L,
        payloadVersion = 1,
        payloadJson = RecordPayloadCodec.encodeExerciseSession(
            ExerciseSessionPayload(
                exerciseType = 56,
                title = "Secret Morning Run",
                routeStatus = routeStatus,
                routePoints = routePoints,
            ),
        ),
    )

    private fun heartRateEntry(
        id: String,
        origin: String,
        minuteStartMs: Long,
        bpms: List<Long>,
    ) = RecordEntryEntity(
        recordId = id,
        typeCode = RecordTypeCode.HEART_RATE.code,
        dataOriginPackage = origin,
        recordingMethod = 2,
        startTimeEpochMs = minuteStartMs,
        endTimeEpochMs = minuteStartMs + bpms.size * 1_000L,
        lastModifiedEpochMs = minuteStartMs + bpms.size * 1_000L,
        payloadVersion = 1,
        payloadJson = RecordPayloadCodec.encodeHeartRate(
            HeartRatePayload(
                samples = bpms.mapIndexed { idx, bpm ->
                    HeartRateSamplePayload(minuteStartMs + idx * 1_000L, bpm)
                },
            ),
        ),
    )

    private class InMemorySyncStateStore : SyncStateStore {
        private val tokenTypes = mutableMapOf<String, Set<RecordTypeCode>>()
        private var lastSweep: Long? = null
        private val lastOutcome = MutableStateFlow<SyncLastOutcome?>(null)

        override suspend fun getTokenTypes(permissionArea: String): Set<RecordTypeCode>? =
            tokenTypes[permissionArea]

        override suspend fun setTokenTypes(
            permissionArea: String,
            types: Set<RecordTypeCode>,
            updatedEpochMs: Long,
        ) {
            tokenTypes[permissionArea] = types
        }

        override suspend fun getLastSweepEpochMs(): Long? = lastSweep
        override suspend fun setLastSweepEpochMs(epochMs: Long) {
            lastSweep = epochMs
        }
        override suspend fun getLastOutcome(): SyncLastOutcome? = lastOutcome.value
        override suspend fun setLastOutcome(outcome: SyncLastOutcome, updatedEpochMs: Long) {
            lastOutcome.value = outcome
        }
        override fun observeLastOutcome(): Flow<SyncLastOutcome?> = lastOutcome
    }

    private class FakeSyncDataSource(
        private val grantedPermissions: Set<String>,
        private val features: Map<HealthFeatureFlag, Boolean> = HealthFeatureFlag.entries.associateWith { true },
        var nextToken: String = "fresh-token",
        var tokenErrorByArea: Map<String, HealthDataError> = emptyMap(),
        var changesByToken: Map<String, List<HealthDataResult<ChangesPageData>>> = emptyMap(),
        var readPages: Map<RecordTypeCode, List<RecordsPageData>> = emptyMap(),
        var readErrorByType: Map<RecordTypeCode, HealthDataError> = emptyMap(),
        var singleRecords: Map<String, HealthDataResult<RecordEntryEntity?>> = emptyMap(),
        var aggregateValuesByDate: Map<String, List<AggregateMetricValue>> = emptyMap(),
    ) : SyncDataSource {
        val callOrder = mutableListOf<String>()
        val tokenRequests = mutableListOf<Set<RecordTypeCode>>()
        val readRequests = mutableListOf<Triple<RecordTypeCode, Long, Long>>()
        val singleRecordRequests = mutableListOf<String>()
        val aggregateCalls = mutableListOf<Pair<String, Set<AggregateMetricKey>>>()
        private val changeCursor = mutableMapOf<String, Int>()

        fun resetChangeCursors() {
            changeCursor.clear()
        }

        override fun checkAvailability(): HealthConnectAvailability = HealthConnectAvailability.AVAILABLE
        override suspend fun probeFeatures(): Map<HealthFeatureFlag, Boolean> = features
        override suspend fun getGrantedPermissions(): HealthDataResult<Set<String>> =
            HealthDataResult.Success(grantedPermissions)

        override suspend fun getChangesToken(types: Set<RecordTypeCode>): HealthDataResult<String> {
            callOrder.add("GET_CHANGES_TOKEN")
            tokenRequests.add(types)
            val area = types.first().permissionArea
            // Only return group-wide error when requesting the full group; allow narrowed fallback token.
            val groupError = tokenErrorByArea[area]
            if (groupError != null && types.size > 2) {
                return HealthDataResult.Failure(groupError)
            }
            return HealthDataResult.Success(nextToken)
        }

        override suspend fun getChanges(token: String, pageSize: Int): HealthDataResult<ChangesPageData> {
            callOrder.add("GET_CHANGES:$token")
            val pages = changesByToken[token]
                ?: return HealthDataResult.Success(
                    ChangesPageData(emptyList(), emptyList(), token, hasMore = false, changesTokenExpired = false),
                )
            val idx = changeCursor.getOrDefault(token, 0)
            changeCursor[token] = idx + 1
            return pages[idx]
        }

        override suspend fun readRecordsPage(
            type: RecordTypeCode,
            startEpochMs: Long,
            endEpochMs: Long,
            pageSize: Int,
            pageToken: String?,
        ): HealthDataResult<RecordsPageData> {
            readRequests.add(Triple(type, startEpochMs, endEpochMs))
            readErrorByType[type]?.let { return HealthDataResult.Failure(it) }
            val pages = readPages[type].orEmpty()
            val idx = pageToken?.toIntOrNull() ?: 0
            return HealthDataResult.Success(pages.getOrNull(idx) ?: RecordsPageData(emptyList(), null))
        }

        override suspend fun readSingleRecord(
            type: RecordTypeCode,
            recordId: String,
        ): HealthDataResult<RecordEntryEntity?> {
            singleRecordRequests.add(recordId)
            return singleRecords[recordId] ?: HealthDataResult.Success(null)
        }

        override suspend fun aggregateDay(
            localDateIso: String,
            startEpochMs: Long,
            endEpochMs: Long,
            zoneId: ZoneId,
            metrics: Set<AggregateMetricKey>,
        ): HealthDataResult<List<AggregateMetricValue>> {
            aggregateCalls.add(localDateIso to metrics)
            val available = aggregateValuesByDate[localDateIso].orEmpty()
            return HealthDataResult.Success(available.filter { it.metric in metrics })
        }
    }
}
