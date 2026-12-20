package io.github.dasavarambharadwaj.healthplusplus.healthdata.common

/**
 * Privacy-safe diagnostic formatter: logs record types and counts only — never health values,
 * timestamps, names, or record IDs.
 */
object HealthLog {
    fun permissionSummary(grantedCount: Int, deniedCount: Int, unavailableCount: Int): String =
        "permissions(granted=$grantedCount, denied=$deniedCount, unavailable=$unavailableCount)"

    fun recordBatchSummary(typeCode: RecordTypeCode, count: Int): String =
        "records(type=${typeCode.recordClassName}, code=${typeCode.code}, count=$count)"
}
