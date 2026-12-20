package io.github.dasavarambharadwaj.healthplusplus.healthdata

import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataError
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthLog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.classifyHealthDataError
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.isRateLimitThrowable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthDataErrorTest {

    @Test
    fun walksCauseChainToClassifySecurityException() {
        val root = SecurityException("sensitive-record-id-12345")
        val wrapped = IllegalStateException("outer", RuntimeException("middle", root))

        val error = classifyHealthDataError(wrapped)
        assertTrue(error is HealthDataError.PermissionDenied)
        assertEquals("PERMISSION_DENIED", error.code)
        // Privacy guardrail: log summary must never leak exception messages or IDs.
        assertFalse(error.toLogSummary().contains("12345"))
    }

    @Test
    fun neverMatchesExceptionMessageStringsForPermissionErrors() {
        val error = classifyHealthDataError(
            IllegalStateException("SecurityException: permission denied by user"),
        )
        assertTrue(error is HealthDataError.Unexpected)
        assertEquals("UNEXPECTED", error.code)
    }

    @Test
    fun securityExceptionInChainWinsOverQuotaText() {
        val wrapped = IllegalStateException(
            "API call quota exceeded",
            SecurityException("permission revoked"),
        )
        val error = classifyHealthDataError(wrapped)
        assertTrue(error is HealthDataError.PermissionDenied)
        assertFalse(isRateLimitThrowable(wrapped))
        assertFalse(isRateLimitThrowable(SecurityException("rate limit exceeded")))
    }

    @Test
    fun detectsRateLimitViaWrappedQuotaTextAndInjectedPlatformCheck() {
        val quotaError = RuntimeException(
            "wrapper",
            IllegalStateException("Health Connect daily quota exceeded"),
        )
        assertTrue(isRateLimitThrowable(quotaError))
        assertEquals(HealthDataError.RateLimited, classifyHealthDataError(quotaError))

        class FakeApi34RateLimitException : RuntimeException("opaque")
        val wrappedApi34 = IllegalStateException("outer", FakeApi34RateLimitException())
        assertFalse(isRateLimitThrowable(wrappedApi34))
        assertTrue(
            isRateLimitThrowable(wrappedApi34) { t -> t is FakeApi34RateLimitException },
        )
        assertEquals(
            HealthDataError.RateLimited,
            classifyHealthDataError(wrappedApi34) { t -> t is FakeApi34RateLimitException },
        )
    }

    @Test
    fun handlesCircularCauseChainsSafely() {
        val first = IllegalStateException("a")
        val second = RuntimeException("b", first)
        first.initCause(second)

        val error = classifyHealthDataError(first)
        assertTrue(error is HealthDataError.Unexpected)
        assertFalse(isRateLimitThrowable(first))
    }

    @Test
    fun changesTokenExpiredFormatsCodeOnly() {
        assertEquals("CHANGES_TOKEN_EXPIRED", HealthDataError.ChangesTokenExpired.code)
        assertEquals("code=CHANGES_TOKEN_EXPIRED", HealthDataError.ChangesTokenExpired.toLogSummary())
    }

    @Test
    fun healthLogFormatsCountsAndTypesOnly() {
        assertEquals(
            "permissions(granted=3, denied=2, unavailable=1)",
            HealthLog.permissionSummary(grantedCount = 3, deniedCount = 2, unavailableCount = 1),
        )
        assertEquals(
            "records(type=StepsRecord, code=1, count=42)",
            HealthLog.recordBatchSummary(RecordTypeCode.STEPS, count = 42),
        )
        val syncSummary = HealthLog.syncRunSummary(
            reason = "APP_OPEN",
            status = "COMPLETED",
            updatedTypesCount = 2,
            upsertedCount = 10,
            deletedCount = 1,
            skippedTypesCount = 40,
            errorCode = "PERMISSION_DENIED",
        )
        assertEquals(
            "sync(reason=APP_OPEN, status=COMPLETED, updatedTypes=2, upserted=10, deleted=1, skippedTypes=40, errorCode=PERMISSION_DENIED)",
            syncSummary,
        )
        assertEquals(
            "sync_skip(reason=PERIODIC_BACKGROUND, code=BACKGROUND_RESTRICTED)",
            HealthLog.syncSkipSummary("PERIODIC_BACKGROUND", "BACKGROUND_RESTRICTED"),
        )
        assertEquals(
            "guard(op=READ_RECORDS, totalCalls=5, rateLimitHits=1, backoffStep=0)",
            HealthLog.guardCallSummary("READ_RECORDS", totalCalls = 5, rateLimitHits = 1, backoffStep = 0),
        )
        assertEquals(
            "guard_backoff(op=GET_CHANGES, step=2, durationMs=120000)",
            HealthLog.guardBackoffSummary("GET_CHANGES", backoffStep = 2, backoffMs = 120_000L),
        )
        assertEquals(
            "route_refresh(retried=3, updated=2, denied=1)",
            HealthLog.routeRefreshSummary(retriedCount = 3, updatedCount = 2, deniedCount = 1),
        )
        assertEquals(
            "import_sweep(typesChecked=4, inserted=1)",
            HealthLog.importSweepSummary(typesChecked = 4, insertedCount = 1),
        )
        assertEquals(
            "aggregate_refresh(metrics=5, days=2)",
            HealthLog.aggregateRefreshSummary(metricsUpdated = 5, daysUpdated = 2),
        )
        assertEquals(
            "hr_rollup(written=3, deleted=2)",
            HealthLog.hrRollupSummary(minutesWritten = 3, minutesDeleted = 2),
        )
    }
}
