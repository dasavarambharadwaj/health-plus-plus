package io.github.dasavarambharadwaj.healthplusplus.healthdata

import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthDataError
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.HealthLog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.classifyHealthDataError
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
    fun handlesCircularCauseChainsSafely() {
        val first = IllegalStateException("a")
        val second = RuntimeException("b", first)
        first.initCause(second)

        val error = classifyHealthDataError(first)
        assertTrue(error is HealthDataError.Unexpected)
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
    }
}
