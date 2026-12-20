package io.github.dasavarambharadwaj.healthplusplus.healthdata.sync

import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ChangeTokenDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ChangeTokenEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordEntryDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordEntryEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.TypeStateDao
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.TypeStateEntity
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseRouteStatus
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.GuardSnapshot
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthConnectAvailability
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthFeatureFlag
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionCatalog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataError
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataResult
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthLog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.MutableSyncChangeNotifier
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncChangeEvent
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.SyncReason
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId

/**
 * Single read-only Health Connect delta sync coordinator (`INV-1`, `INV-2`, `INV-4`, `AD-3`,
 * `AD-7`, `E01-REQ-05`, `E01-REQ-07`–`E01-REQ-13b`).
 */
class DeltaSyncEngine(
    private val dataSource: SyncDataSource,
    private val recordEntryDao: RecordEntryDao,
    private val typeStateDao: TypeStateDao,
    private val changeTokenDao: ChangeTokenDao,
    private val transactionRunner: CacheTransactionRunner,
    private val heartRateMinuteRollup: HeartRateMinuteRollup,
    private val aggregateCacheCoordinator: AggregateCacheCoordinator,
    private val syncStateStore: SyncStateStore,
    private val guardSnapshotProvider: () -> GuardSnapshot,
    private val permissionStateRepository: PermissionStateRepository? = null,
    private val changeNotifier: MutableSyncChangeNotifier? = null,
    private val config: SyncConfig = SyncConfig(),
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
    private val zoneIdProvider: () -> ZoneId = ZoneId::systemDefault,
    private val logger: (String) -> Unit = {},
) {
    private val syncMutex = Mutex()
    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    suspend fun runSync(
        reason: SyncReason,
        isForeground: Boolean,
    ): SyncRunResult = syncMutex.withLock {
        _isSyncing.value = true
        try {
            executeSyncLocked(reason = reason, isForeground = isForeground)
        } finally {
            _isSyncing.value = false
        }
    }

    private suspend fun executeSyncLocked(
        reason: SyncReason,
        isForeground: Boolean,
    ): SyncRunResult {
        val now = clockEpochMs()
        val zoneId = zoneIdProvider()
        val today = Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate()

        when (dataSource.checkAvailability()) {
            HealthConnectAvailability.SDK_UNAVAILABLE -> {
                val error = HealthDataError.SdkUnavailable
                recordOutcome(
                    SyncLastOutcome(
                        reason = reason.name,
                        status = SyncLastOutcome.STATUS_SKIPPED_UNAVAILABLE,
                        errorCode = error.code,
                    ),
                    now,
                )
                logger(HealthLog.syncSkipSummary(reason.name, error.code))
                return SyncRunResult.SkippedUnavailable(error)
            }
            HealthConnectAvailability.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> {
                val error = HealthDataError.UpdateRequired
                recordOutcome(
                    SyncLastOutcome(
                        reason = reason.name,
                        status = SyncLastOutcome.STATUS_SKIPPED_UNAVAILABLE,
                        errorCode = error.code,
                    ),
                    now,
                )
                logger(HealthLog.syncSkipSummary(reason.name, error.code))
                return SyncRunResult.SkippedUnavailable(error)
            }
            HealthConnectAvailability.AVAILABLE -> Unit
        }

        val features = dataSource.probeFeatures()
        val grantedResult = dataSource.getGrantedPermissions()
        val grantedPermissions = when (grantedResult) {
            is HealthDataResult.Success -> grantedResult.value
            is HealthDataResult.Failure -> {
                val error = grantedResult.error
                if (error is HealthDataError.RateLimited) {
                    val backoffUntil = guardSnapshotProvider().backoffUntilEpochMs
                    recordOutcome(
                        SyncLastOutcome(
                            reason = reason.name,
                            status = SyncLastOutcome.STATUS_RATE_LIMITED,
                            errorCode = error.code,
                        ),
                        now,
                    )
                    logger(HealthLog.syncSkipSummary(reason.name, error.code))
                    return SyncRunResult.RateLimited(backoffUntil)
                }
                recordOutcome(
                    SyncLastOutcome(
                        reason = reason.name,
                        status = SyncLastOutcome.STATUS_SKIPPED_UNAVAILABLE,
                        errorCode = error.code,
                    ),
                    now,
                )
                logger(HealthLog.syncSkipSummary(reason.name, error.code))
                return SyncRunResult.SkippedUnavailable(error)
            }
        }

        permissionStateRepository?.saveEntries(
            entries = HealthPermissionCatalog.resolveAllStates(
                grantedPermissions = grantedPermissions,
                featureAvailability = features,
            ),
            updatedEpochMs = now,
        )

        val hasBackgroundPermission =
            HealthPermissionCatalog.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND in grantedPermissions
        val backgroundFeatureAvailable =
            features[HealthFeatureFlag.READ_HEALTH_DATA_IN_BACKGROUND] == true

        if (!readsOtherAppsDataNow(isForeground, hasBackgroundPermission, backgroundFeatureAvailable)) {
            recordOutcome(
                SyncLastOutcome(
                    reason = reason.name,
                    status = SyncLastOutcome.STATUS_SKIPPED_BACKGROUND_RESTRICTED,
                ),
                now,
            )
            logger(HealthLog.syncSkipSummary(reason.name, "BACKGROUND_RESTRICTED"))
            return SyncRunResult.SkippedBackgroundRestricted(reason)
        }

        val activeTypes = linkedSetOf<RecordTypeCode>()
        var skippedTypesCount = 0
        for (type in RecordTypeCode.entries) {
            val featureMissing = type.requiredFeature != null && features[type.requiredFeature] != true
            val granted = type.permissionName in grantedPermissions
            if (!featureMissing && granted) {
                activeTypes.add(type)
            } else {
                skippedTypesCount += 1
                val existingState = typeStateDao.findByType(type.code)
                val count = recordEntryDao.countByType(type.code)
                typeStateDao.replace(
                    TypeStateEntity(
                        typeCode = type.code,
                        permissionArea = type.permissionArea,
                        backfilledFromEpochMs = existingState?.backfilledFromEpochMs,
                        lastSyncEpochMs = existingState?.lastSyncEpochMs,
                        recordCount = count,
                        lastErrorCode = if (featureMissing) "UNAVAILABLE" else "PERMISSION_DENIED",
                    ),
                )
            }
        }

        val hasHistory =
            HealthPermissionCatalog.PERMISSION_READ_HEALTH_DATA_HISTORY in grantedPermissions &&
                features[HealthFeatureFlag.READ_HEALTH_DATA_HISTORY] == true
        val backfillDays = if (hasHistory) config.historyBackfillDays else config.defaultBackfillDays
        val backfillStartEpochMs = today
            .minusDays((backfillDays - 1).coerceAtLeast(0).toLong())
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()

        val accumulator = SyncAccumulator()
        val activeByArea = activeTypes.groupBy(RecordTypeCode::permissionArea)
        var initialBackfilledAllAreas = activeByArea.isNotEmpty()
        var hadAnyExistingToken = false
        var hitRateLimit = false
        var firstErrorCode: String? = null

        for ((area, areaTypesList) in activeByArea) {
            if (hitRateLimit) break
            val areaTypes = areaTypesList.toSet()
            val previousToken = changeTokenDao.findByArea(area)
            val previousTokenTypes = syncStateStore.getTokenTypes(area)
            if (previousToken != null) {
                hadAnyExistingToken = true
                initialBackfilledAllAreas = false
            }

            // E01-REQ-07: Fetch fresh Changes token BEFORE draining the previous token.
            val freshTokenResult = dataSource.getChangesToken(areaTypes)
            val freshToken = when (freshTokenResult) {
                is HealthDataResult.Success -> freshTokenResult.value
                is HealthDataResult.Failure -> {
                    val error = freshTokenResult.error
                    if (firstErrorCode == null) firstErrorCode = error.code
                    if (error is HealthDataError.RateLimited) {
                        hitRateLimit = true
                        updateAreaErrorStates(areaTypes, error.code)
                        break
                    }
                    if (error is HealthDataError.PermissionDenied && areaTypes.size > 1) {
                        // Partial grant revocation within one permission group: read each type
                        // independently so remaining granted types still sync (INV-4, E01-REQ-05).
                        val fallbackOutcome = backfillTypes(
                            types = areaTypes,
                            startEpochMs = backfillStartEpochMs,
                            endEpochMs = now,
                            accumulator = accumulator,
                            now = now,
                        )
                        if (fallbackOutcome.rateLimited) {
                            hitRateLimit = true
                        }
                        if (fallbackOutcome.succeededTypes.isNotEmpty() && !hitRateLimit) {
                            when (val narrowedToken = dataSource.getChangesToken(fallbackOutcome.succeededTypes)) {
                                is HealthDataResult.Success -> {
                                    changeTokenDao.replace(
                                        ChangeTokenEntity(
                                            permissionArea = area,
                                            token = narrowedToken.value,
                                            acquiredEpochMs = now,
                                            lastUsedEpochMs = now,
                                        ),
                                    )
                                    syncStateStore.setTokenTypes(
                                        permissionArea = area,
                                        types = fallbackOutcome.succeededTypes,
                                        updatedEpochMs = now,
                                    )
                                }
                                is HealthDataResult.Failure -> {
                                    if (narrowedToken.error is HealthDataError.RateLimited) {
                                        hitRateLimit = true
                                    }
                                }
                            }
                        }
                    } else {
                        updateAreaErrorStates(areaTypes, error.code)
                    }
                    initialBackfilledAllAreas = false
                    continue
                }
            }

            val areaDrainSucceeded: Boolean
            if (previousToken == null) {
                val backfillOutcome = backfillTypes(
                    types = areaTypes,
                    startEpochMs = backfillStartEpochMs,
                    endEpochMs = now,
                    accumulator = accumulator,
                    now = now,
                )
                hitRateLimit = hitRateLimit || backfillOutcome.rateLimited
                if (backfillOutcome.firstErrorCode != null && firstErrorCode == null) {
                    firstErrorCode = backfillOutcome.firstErrorCode
                }
                areaDrainSucceeded = backfillOutcome.succeededTypes == areaTypes
                if (!areaDrainSucceeded) initialBackfilledAllAreas = false
            } else {
                when (val drainResult = drainChanges(previousToken.token, area, accumulator)) {
                    is DrainResult.Succeeded -> {
                        val newlyGranted = if (previousTokenTypes == null) {
                            areaTypes.filter { typeStateDao.findByType(it.code)?.backfilledFromEpochMs == null }.toSet()
                        } else {
                            areaTypes - previousTokenTypes
                        }
                        for (type in areaTypes) {
                            if (type !in newlyGranted) {
                                markTypeSynced(type, now, backfilledFromEpochMs = null)
                            }
                        }
                        if (newlyGranted.isNotEmpty() && !hitRateLimit) {
                            val backfillOutcome = backfillTypes(
                                types = newlyGranted,
                                startEpochMs = backfillStartEpochMs,
                                endEpochMs = now,
                                accumulator = accumulator,
                                now = now,
                            )
                            hitRateLimit = hitRateLimit || backfillOutcome.rateLimited
                            if (backfillOutcome.firstErrorCode != null && firstErrorCode == null) {
                                firstErrorCode = backfillOutcome.firstErrorCode
                            }
                            areaDrainSucceeded = backfillOutcome.succeededTypes == newlyGranted
                        } else {
                            areaDrainSucceeded = true
                        }
                    }
                    is DrainResult.Expired -> {
                        val earliestLastSync = areaTypes
                            .mapNotNull { typeStateDao.findByType(it.code)?.lastSyncEpochMs }
                            .minOrNull()
                        val rawFallbackStart = if (earliestLastSync != null) {
                            earliestLastSync - config.expiredTokenOverlapMs
                        } else {
                            backfillStartEpochMs
                        }
                        val fallbackEnd = maxOf(now, 1L)
                        val fallbackStart = maxOf(rawFallbackStart, backfillStartEpochMs)
                            .coerceAtMost(fallbackEnd - 1L)
                        val backfillOutcome = backfillTypes(
                            types = areaTypes,
                            startEpochMs = fallbackStart,
                            endEpochMs = fallbackEnd,
                            accumulator = accumulator,
                            now = now,
                        )
                        hitRateLimit = hitRateLimit || backfillOutcome.rateLimited
                        if (backfillOutcome.firstErrorCode != null && firstErrorCode == null) {
                            firstErrorCode = backfillOutcome.firstErrorCode
                        }
                        areaDrainSucceeded = backfillOutcome.succeededTypes == areaTypes
                    }
                    is DrainResult.Failed -> {
                        val error = drainResult.error
                        if (firstErrorCode == null) firstErrorCode = error.code
                        if (error is HealthDataError.RateLimited) {
                            hitRateLimit = true
                        }
                        updateAreaErrorStates(areaTypes, error.code)
                        areaDrainSucceeded = false
                    }
                }
            }

            if (areaDrainSucceeded) {
                changeTokenDao.replace(
                    ChangeTokenEntity(
                        permissionArea = area,
                        token = freshToken,
                        acquiredEpochMs = now,
                        lastUsedEpochMs = now,
                    ),
                )
                syncStateStore.setTokenTypes(
                    permissionArea = area,
                    types = areaTypes,
                    updatedEpochMs = now,
                )
            }
        }

        // E01-REQ-13: Re-read withheld ExerciseRoute sessions on foreground visits (capped).
        var routesRefreshedCount = 0
        if (isForeground && !hitRateLimit && RecordTypeCode.EXERCISE_SESSION in activeTypes) {
            val routeResult = refreshWithheldRoutes(accumulator)
            routesRefreshedCount = routeResult.updatedCount
            if (routeResult.rateLimited) {
                hitRateLimit = true
                if (firstErrorCode == null) firstErrorCode = HealthDataError.RateLimited.code
            }
        }

        // E01-REQ-13b: Periodic add-only unlogged import sweep (never deletes or overwrites).
        var sweepInsertedCount = 0
        if (!hitRateLimit && activeTypes.isNotEmpty()) {
            val lastSweepEpochMs = syncStateStore.getLastSweepEpochMs()
            val shouldRecordBaselineOnly =
                lastSweepEpochMs == null && initialBackfilledAllAreas && !hadAnyExistingToken
            if (shouldRecordBaselineOnly) {
                syncStateStore.setLastSweepEpochMs(now)
            } else {
                val sweepDue = lastSweepEpochMs == null ||
                    now - lastSweepEpochMs >= config.unloggedSweepIntervalMs
                if (sweepDue) {
                    val sweepStartEpochMs = today
                        .minusDays((config.unloggedSweepLookbackDays - 1).coerceAtLeast(0).toLong())
                        .atStartOfDay(zoneId)
                        .toInstant()
                        .toEpochMilli()
                    val sweepResult = runAddOnlyImportSweep(
                        types = activeTypes,
                        startEpochMs = sweepStartEpochMs,
                        endEpochMs = now,
                        accumulator = accumulator,
                    )
                    sweepInsertedCount = sweepResult.insertedCount
                    if (sweepResult.rateLimited) {
                        hitRateLimit = true
                        if (firstErrorCode == null) firstErrorCode = HealthDataError.RateLimited.code
                    }
                    if (sweepResult.completedCleanly) {
                        syncStateStore.setLastSweepEpochMs(now)
                    }
                }
            }
        }

        // E01-REQ-12b: Recompute local per-minute heart rate rollups from cached rows only.
        val hrRollupResult = transactionRunner.runInTransaction {
            heartRateMinuteRollup.recomputeSpans(accumulator.hrSpans)
        }
        if (hrRollupResult.minutesWritten > 0 || hrRollupResult.minutesDeleted > 0) {
            logger(
                HealthLog.hrRollupSummary(
                    minutesWritten = hrRollupResult.minutesWritten,
                    minutesDeleted = hrRollupResult.minutesDeleted,
                ),
            )
        }

        // E01-REQ-12: Invalidate and refresh whole-day aggregate() cache buckets.
        val requestedAggregates = aggregateCacheCoordinator.applyInvalidations(
            grantedTypes = activeTypes,
            changes = accumulator.aggregateChanges,
            unknownDeleteAreas = accumulator.unknownDeleteAreas,
            today = today,
            zoneId = zoneId,
            invalidateTodayTotalCalories = !hitRateLimit,
        )
        val aggregateResult = if (!hitRateLimit && activeTypes.isNotEmpty()) {
            val result = aggregateCacheCoordinator.refreshBuckets(
                grantedTypes = activeTypes,
                requestedByDate = requestedAggregates,
                today = today,
                nowEpochMs = now,
                zoneId = zoneId,
            )
            if (result.error is HealthDataError.RateLimited) {
                hitRateLimit = true
                if (firstErrorCode == null) firstErrorCode = result.error.code
            } else if (result.error != null && firstErrorCode == null) {
                firstErrorCode = result.error.code
            }
            if (result.metricsUpdated > 0) {
                logger(
                    HealthLog.aggregateRefreshSummary(
                        metricsUpdated = result.metricsUpdated,
                        daysUpdated = result.daysUpdated,
                    ),
                )
            }
            result
        } else {
            AggregateRefreshResult(metricsUpdated = 0, daysUpdated = 0)
        }

        val updatedTypesCount = accumulator.updatedTypes.size
        val outcomeStatus = if (
            hitRateLimit &&
            updatedTypesCount == 0 &&
            routesRefreshedCount == 0 &&
            sweepInsertedCount == 0 &&
            aggregateResult.metricsUpdated == 0
        ) {
            SyncLastOutcome.STATUS_RATE_LIMITED
        } else {
            SyncLastOutcome.STATUS_COMPLETED
        }

        recordOutcome(
            SyncLastOutcome(
                reason = reason.name,
                status = outcomeStatus,
                updatedTypesCount = updatedTypesCount,
                upsertedCount = accumulator.upsertedCount,
                deletedCount = accumulator.deletedCount,
                skippedTypesCount = skippedTypesCount,
                routesRefreshedCount = routesRefreshedCount,
                sweepInsertedCount = sweepInsertedCount,
                aggregatesUpdatedCount = aggregateResult.metricsUpdated,
                hrMinutesUpdatedCount = hrRollupResult.minutesWritten,
                errorCode = firstErrorCode,
            ),
            now,
        )
        logger(
            HealthLog.syncRunSummary(
                reason = reason.name,
                status = outcomeStatus,
                updatedTypesCount = updatedTypesCount,
                upsertedCount = accumulator.upsertedCount,
                deletedCount = accumulator.deletedCount,
                skippedTypesCount = skippedTypesCount,
                errorCode = firstErrorCode,
            ),
        )

        changeNotifier?.emit(
            SyncChangeEvent(
                reason = reason,
                updatedTypesCount = updatedTypesCount,
                completedEpochMs = now,
            ),
        )

        return if (outcomeStatus == SyncLastOutcome.STATUS_RATE_LIMITED) {
            SyncRunResult.RateLimited(guardSnapshotProvider().backoffUntilEpochMs)
        } else {
            SyncRunResult.Completed(
                updatedTypesCount = updatedTypesCount,
                upsertedCount = accumulator.upsertedCount,
                deletedCount = accumulator.deletedCount,
                skippedTypesCount = skippedTypesCount,
                routesRefreshedCount = routesRefreshedCount,
                sweepInsertedCount = sweepInsertedCount,
                aggregatesUpdatedCount = aggregateResult.metricsUpdated,
                hrMinutesUpdatedCount = hrRollupResult.minutesWritten,
                errorCode = firstErrorCode,
            )
        }
    }

    private suspend fun drainChanges(
        initialToken: String,
        permissionArea: String,
        accumulator: SyncAccumulator,
    ): DrainResult {
        var currentToken = initialToken
        val seenTokens = mutableSetOf(initialToken)
        while (true) {
            val pageResult = dataSource.getChanges(currentToken, config.changesPageSize)
            val page = when (pageResult) {
                is HealthDataResult.Success -> pageResult.value
                is HealthDataResult.Failure -> when (pageResult.error) {
                    is HealthDataError.ChangesTokenExpired -> return DrainResult.Expired
                    else -> return DrainResult.Failed(pageResult.error)
                }
            }
            if (page.changesTokenExpired) {
                return DrainResult.Expired
            }

            transactionRunner.runInTransaction {
                val upsertedIds = page.upserted.mapTo(mutableSetOf()) { it.recordId }
                // E01-REQ-08: Retain IDs that appear in both upserts and deletions on the same page.
                val idsToDelete = page.deletedIds.filterNot { it in upsertedIds }.distinct()
                val existingById = loadEntriesByIds(upsertedIds + idsToDelete)

                for (id in idsToDelete) {
                    val existing = existingById[id]
                    if (existing == null) {
                        accumulator.unknownDeleteAreas.add(permissionArea)
                    } else {
                        recordAffectedEntry(existing, accumulator)
                    }
                }
                for (incoming in page.upserted) {
                    existingById[incoming.recordId]?.let { existing ->
                        recordAffectedEntry(existing, accumulator)
                    }
                    recordAffectedEntry(incoming, accumulator)
                }

                if (idsToDelete.isNotEmpty()) {
                    for (chunk in idsToDelete.chunked(SQLITE_MAX_ID_CHUNK)) {
                        recordEntryDao.deleteByIds(chunk)
                    }
                    accumulator.deletedCount += idsToDelete.size
                }
                if (page.upserted.isNotEmpty()) {
                    recordEntryDao.replaceAll(page.upserted)
                    accumulator.upsertedCount += page.upserted.size
                }
            }

            if (!page.hasMore) {
                return DrainResult.Succeeded
            }
            if (page.nextChangesToken.isEmpty() || !seenTokens.add(page.nextChangesToken)) {
                return DrainResult.Failed(HealthDataError.Unexpected("InvalidChangesToken"))
            }
            currentToken = page.nextChangesToken
        }
    }

    private suspend fun backfillTypes(
        types: Set<RecordTypeCode>,
        startEpochMs: Long,
        endEpochMs: Long,
        accumulator: SyncAccumulator,
        now: Long,
    ): BackfillOutcome {
        val succeeded = linkedSetOf<RecordTypeCode>()
        var firstErrorCode: String? = null
        for (type in types) {
            var pageToken: String? = null
            var typeFailed = false
            do {
                val pageResult = dataSource.readRecordsPage(
                    type = type,
                    startEpochMs = startEpochMs,
                    endEpochMs = endEpochMs,
                    pageSize = config.readPageSize,
                    pageToken = pageToken,
                )
                val page = when (pageResult) {
                    is HealthDataResult.Success -> pageResult.value
                    is HealthDataResult.Failure -> {
                        val error = pageResult.error
                        if (firstErrorCode == null) firstErrorCode = error.code
                        updateTypeErrorState(type, error.code)
                        if (error is HealthDataError.RateLimited) {
                            return BackfillOutcome(
                                succeededTypes = succeeded,
                                rateLimited = true,
                                firstErrorCode = firstErrorCode,
                            )
                        }
                        typeFailed = true
                        break
                    }
                }

                if (page.records.isNotEmpty()) {
                    transactionRunner.runInTransaction {
                        val ids = page.records.map { it.recordId }.toSet()
                        val existingById = loadEntriesByIds(ids)
                        for (incoming in page.records) {
                            existingById[incoming.recordId]?.let { existing ->
                                recordAffectedEntry(existing, accumulator)
                            }
                            recordAffectedEntry(incoming, accumulator)
                        }
                        recordEntryDao.replaceAll(page.records)
                        accumulator.upsertedCount += page.records.size
                    }
                    logger(HealthLog.recordBatchSummary(type, page.records.size))
                }
                pageToken = page.nextPageToken
            } while (!pageToken.isNullOrEmpty())

            if (!typeFailed) {
                succeeded.add(type)
                markTypeSynced(type, now = now, backfilledFromEpochMs = startEpochMs)
            }
        }
        return BackfillOutcome(
            succeededTypes = succeeded,
            rateLimited = false,
            firstErrorCode = firstErrorCode,
        )
    }

    private suspend fun refreshWithheldRoutes(accumulator: SyncAccumulator): RouteRefreshOutcome {
        val candidates = recordEntryDao.findByTypeOrderedDesc(RecordTypeCode.EXERCISE_SESSION.code)
            .filter { row ->
                try {
                    RecordPayloadCodec.decodeExerciseSession(row.payloadJson).routeStatus ==
                        ExerciseRouteStatus.CONSENT_REQUIRED
                } catch (_: Throwable) {
                    false
                }
            }
            .take(config.withheldRouteRetryLimit)

        if (candidates.isEmpty()) {
            return RouteRefreshOutcome(updatedCount = 0, rateLimited = false)
        }

        var retried = 0
        var updated = 0
        var denied = 0
        for (candidate in candidates) {
            retried += 1
            when (
                val result = dataSource.readSingleRecord(
                    type = RecordTypeCode.EXERCISE_SESSION,
                    recordId = candidate.recordId,
                )
            ) {
                is HealthDataResult.Success -> {
                    val refreshed = result.value ?: continue
                    val status = try {
                        RecordPayloadCodec.decodeExerciseSession(refreshed.payloadJson).routeStatus
                    } catch (_: Throwable) {
                        ExerciseRouteStatus.NO_DATA
                    }
                    if (status != ExerciseRouteStatus.CONSENT_REQUIRED) {
                        recordEntryDao.replaceAll(listOf(refreshed))
                        accumulator.updatedTypes.add(RecordTypeCode.EXERCISE_SESSION)
                        updated += 1
                    }
                }
                is HealthDataResult.Failure -> {
                    when (result.error) {
                        is HealthDataError.PermissionDenied -> {
                            denied += 1
                        }
                        is HealthDataError.RateLimited -> {
                            logger(HealthLog.routeRefreshSummary(retried, updated, denied))
                            return RouteRefreshOutcome(updatedCount = updated, rateLimited = true)
                        }
                        else -> Unit
                    }
                }
            }
        }

        logger(HealthLog.routeRefreshSummary(retried, updated, denied))
        return RouteRefreshOutcome(updatedCount = updated, rateLimited = false)
    }

    private suspend fun runAddOnlyImportSweep(
        types: Set<RecordTypeCode>,
        startEpochMs: Long,
        endEpochMs: Long,
        accumulator: SyncAccumulator,
    ): SweepOutcome {
        var insertedCount = 0
        var completedCleanly = true
        for (type in types) {
            var pageToken: String? = null
            var typeInserted = 0
            do {
                val pageResult = dataSource.readRecordsPage(
                    type = type,
                    startEpochMs = startEpochMs,
                    endEpochMs = endEpochMs,
                    pageSize = config.readPageSize,
                    pageToken = pageToken,
                )
                val page = when (pageResult) {
                    is HealthDataResult.Success -> pageResult.value
                    is HealthDataResult.Failure -> {
                        if (pageResult.error is HealthDataError.RateLimited) {
                            logger(HealthLog.importSweepSummary(types.size, insertedCount))
                            return SweepOutcome(
                                insertedCount = insertedCount,
                                completedCleanly = false,
                                rateLimited = true,
                            )
                        }
                        completedCleanly = false
                        break
                    }
                }
                if (page.records.isNotEmpty()) {
                    transactionRunner.runInTransaction {
                        val rowIds = recordEntryDao.insertIgnore(page.records)
                        rowIds.forEachIndexed { index, rowId ->
                            if (rowId != -1L) {
                                val inserted = page.records[index]
                                recordAffectedEntry(inserted, accumulator)
                                insertedCount += 1
                                typeInserted += 1
                            }
                        }
                    }
                }
                pageToken = page.nextPageToken
            } while (!pageToken.isNullOrEmpty())

            if (typeInserted > 0) {
                val existing = typeStateDao.findByType(type.code)
                typeStateDao.replace(
                    TypeStateEntity(
                        typeCode = type.code,
                        permissionArea = type.permissionArea,
                        backfilledFromEpochMs = existing?.backfilledFromEpochMs,
                        lastSyncEpochMs = existing?.lastSyncEpochMs,
                        recordCount = recordEntryDao.countByType(type.code),
                        lastErrorCode = existing?.lastErrorCode,
                    ),
                )
            }
        }
        logger(HealthLog.importSweepSummary(types.size, insertedCount))
        return SweepOutcome(
            insertedCount = insertedCount,
            completedCleanly = completedCleanly,
            rateLimited = false,
        )
    }

    private suspend fun loadEntriesByIds(ids: Set<String>): Map<String, RecordEntryEntity> {
        if (ids.isEmpty()) return emptyMap()
        val result = mutableMapOf<String, RecordEntryEntity>()
        for (chunk in ids.chunked(SQLITE_MAX_ID_CHUNK)) {
            for (entity in recordEntryDao.findByIds(chunk)) {
                result[entity.recordId] = entity
            }
        }
        return result
    }

    private fun recordAffectedEntry(entry: RecordEntryEntity, accumulator: SyncAccumulator) {
        val type = RecordTypeCode.fromCode(entry.typeCode) ?: return
        accumulator.updatedTypes.add(type)
        accumulator.aggregateChanges.add(
            AggregateChangeEvent(
                typeCode = type,
                startEpochMs = entry.startTimeEpochMs,
                endEpochMs = entry.endTimeEpochMs,
            ),
        )
        if (type == RecordTypeCode.HEART_RATE) {
            accumulator.hrSpans.add(HeartRateMinuteRollup.spanForEntry(entry))
        }
    }

    private suspend fun markTypeSynced(
        type: RecordTypeCode,
        now: Long,
        backfilledFromEpochMs: Long?,
    ) {
        val existing = typeStateDao.findByType(type.code)
        val mergedBackfillFrom = when {
            backfilledFromEpochMs == null -> existing?.backfilledFromEpochMs
            existing?.backfilledFromEpochMs == null -> backfilledFromEpochMs
            else -> minOf(existing.backfilledFromEpochMs, backfilledFromEpochMs)
        }
        typeStateDao.replace(
            TypeStateEntity(
                typeCode = type.code,
                permissionArea = type.permissionArea,
                backfilledFromEpochMs = mergedBackfillFrom,
                lastSyncEpochMs = now,
                recordCount = recordEntryDao.countByType(type.code),
                lastErrorCode = null,
            ),
        )
    }

    private suspend fun updateAreaErrorStates(types: Set<RecordTypeCode>, errorCode: String) {
        for (type in types) {
            updateTypeErrorState(type, errorCode)
        }
    }

    private suspend fun updateTypeErrorState(type: RecordTypeCode, errorCode: String) {
        val existing = typeStateDao.findByType(type.code)
        typeStateDao.replace(
            TypeStateEntity(
                typeCode = type.code,
                permissionArea = type.permissionArea,
                backfilledFromEpochMs = existing?.backfilledFromEpochMs,
                lastSyncEpochMs = existing?.lastSyncEpochMs,
                recordCount = recordEntryDao.countByType(type.code),
                lastErrorCode = errorCode,
            ),
        )
    }

    private suspend fun recordOutcome(outcome: SyncLastOutcome, nowEpochMs: Long) {
        syncStateStore.setLastOutcome(outcome, nowEpochMs)
    }

    private class SyncAccumulator {
        val updatedTypes = linkedSetOf<RecordTypeCode>()
        val hrSpans = mutableListOf<LongRange>()
        val aggregateChanges = mutableListOf<AggregateChangeEvent>()
        val unknownDeleteAreas = linkedSetOf<String>()
        var upsertedCount: Int = 0
        var deletedCount: Int = 0
    }

    private sealed interface DrainResult {
        data object Succeeded : DrainResult
        data object Expired : DrainResult
        data class Failed(val error: HealthDataError) : DrainResult
    }

    private data class BackfillOutcome(
        val succeededTypes: Set<RecordTypeCode>,
        val rateLimited: Boolean,
        val firstErrorCode: String?,
    )

    private data class RouteRefreshOutcome(
        val updatedCount: Int,
        val rateLimited: Boolean,
    )

    private data class SweepOutcome(
        val insertedCount: Int,
        val completedCleanly: Boolean,
        val rateLimited: Boolean,
    )

    companion object {
        const val SQLITE_MAX_ID_CHUNK: Int = 500
    }
}
