package io.github.dasavarambharadwaj.healthplusplus.healthdata.common

/**
 * Privacy-safe diagnostic formatter: logs record types, operation names, codes, and counts only —
 * never health values, record timestamps, names, or record IDs.
 */
object HealthLog {
    fun permissionSummary(grantedCount: Int, deniedCount: Int, unavailableCount: Int): String =
        "permissions(granted=$grantedCount, denied=$deniedCount, unavailable=$unavailableCount)"

    fun recordBatchSummary(typeCode: RecordTypeCode, count: Int): String =
        "records(type=${typeCode.recordClassName}, code=${typeCode.code}, count=$count)"

    fun syncRunSummary(
        reason: String,
        status: String,
        updatedTypesCount: Int,
        upsertedCount: Int,
        deletedCount: Int,
        skippedTypesCount: Int,
        errorCode: String? = null,
    ): String = buildString {
        append("sync(reason=").append(reason)
        append(", status=").append(status)
        append(", updatedTypes=").append(updatedTypesCount)
        append(", upserted=").append(upsertedCount)
        append(", deleted=").append(deletedCount)
        append(", skippedTypes=").append(skippedTypesCount)
        if (errorCode != null) {
            append(", errorCode=").append(errorCode)
        }
        append(')')
    }

    fun syncSkipSummary(reason: String, skipCode: String): String =
        "sync_skip(reason=$reason, code=$skipCode)"

    fun guardCallSummary(
        operation: String,
        totalCalls: Long,
        rateLimitHits: Long,
        backoffStep: Int,
    ): String =
        "guard(op=$operation, totalCalls=$totalCalls, rateLimitHits=$rateLimitHits, backoffStep=$backoffStep)"

    fun guardBackoffSummary(
        operation: String,
        backoffStep: Int,
        backoffMs: Long,
    ): String =
        "guard_backoff(op=$operation, step=$backoffStep, durationMs=$backoffMs)"

    fun routeRefreshSummary(retriedCount: Int, updatedCount: Int, deniedCount: Int): String =
        "route_refresh(retried=$retriedCount, updated=$updatedCount, denied=$deniedCount)"

    fun importSweepSummary(typesChecked: Int, insertedCount: Int): String =
        "import_sweep(typesChecked=$typesChecked, inserted=$insertedCount)"

    fun aggregateRefreshSummary(metricsUpdated: Int, daysUpdated: Int): String =
        "aggregate_refresh(metrics=$metricsUpdated, days=$daysUpdated)"

    fun hrRollupSummary(minutesWritten: Int, minutesDeleted: Int): String =
        "hr_rollup(written=$minutesWritten, deleted=$minutesDeleted)"
}
