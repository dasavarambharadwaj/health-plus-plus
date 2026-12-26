package io.github.dasavarambharadwaj.healthplusplus.features.today

import java.math.RoundingMode
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun formatRawNumber(value: Double, maxFractionDigits: Int = 1): String {
    if (!value.isFinite()) return TodayMetricValue.MISSING_VALUE
    val absolute = kotlin.math.abs(value)
    val rounded = java.math.BigDecimal.valueOf(value)
        .setScale(if (absolute >= 1_000_000) 0 else maxFractionDigits, RoundingMode.HALF_UP)
        .stripTrailingZeros()
    val plain = rounded.toPlainString()
    if (!plain.contains('.')) {
        return String.format(Locale.US, "%,d", rounded.toLong())
    }
    val negative = plain.startsWith("-")
    val unsigned = if (negative) plain.substring(1) else plain
    val parts = unsigned.split('.')
    val groupedInteger = String.format(Locale.US, "%,d", parts[0].toLong())
    val fraction = parts.getOrNull(1)?.trimEnd('0').orEmpty()
    val rendered = if (fraction.isEmpty()) groupedInteger else "$groupedInteger.$fraction"
    return if (negative) "-$rendered" else rendered
}

internal fun formatQuantity(value: Double, unit: String, maxFractionDigits: Int = 1): String {
    val number = formatRawNumber(value, maxFractionDigits)
    val cleanUnit = unit.trim()
    return when {
        cleanUnit.isEmpty() -> number
        cleanUnit == "%" || cleanUnit == "°C" -> "$number$cleanUnit"
        cleanUnit in setOf("h", "s") -> "$number$cleanUnit"
        else -> "$number $cleanUnit"
    }
}

internal fun formatDurationSeconds(totalSeconds: Long): String {
    if (totalSeconds <= 0L) return "0m"
    if (totalSeconds < 60L) return "${totalSeconds}s"
    val totalMinutes = totalSeconds / 60L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
        hours > 0L -> "${hours}h"
        else -> "${minutes}m"
    }
}

internal fun formatExerciseDuration(durationMs: Long): String {
    val seconds = (durationMs / 1000L).coerceAtLeast(0L)
    return when {
        seconds < 60L -> "${seconds}s"
        seconds < 3600L -> "${seconds / 60L} min"
        else -> formatDurationSeconds(seconds)
    }
}

private val TIME_OF_DAY_FMT = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
private val DATE_LABEL_FMT = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)
private val DATE_TIME_FMT = DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.US)

internal fun formatTimeOfDay(epochMs: Long, zoneId: ZoneId): String =
    Instant.ofEpochMilli(epochMs)
        .atZone(zoneId)
        .format(TIME_OF_DAY_FMT)

internal fun formatDateLabel(epochMs: Long, zoneId: ZoneId): String =
    Instant.ofEpochMilli(epochMs)
        .atZone(zoneId)
        .format(DATE_LABEL_FMT)

internal fun formatDateTime(epochMs: Long, zoneId: ZoneId): String =
    Instant.ofEpochMilli(epochMs)
        .atZone(zoneId)
        .format(DATE_TIME_FMT)

internal fun formatDistanceCompact(meters: Double): String = when {
    meters <= 0.0 -> ""
    meters >= 1000.0 -> {
        val km = String.format(Locale.US, "%.1f", meters / 1000.0).trimEnd('0').trimEnd('.')
        "$km km"
    }
    else -> "${formatRawNumber(meters, maxFractionDigits = 0)} m"
}

internal fun sleepStageLabel(stage: Int): String = when (stage) {
    0 -> "Unknown"
    1 -> "Awake"
    2 -> "Sleeping"
    3 -> "Out of bed"
    4 -> "Light"
    5 -> "Deep"
    6 -> "REM"
    7 -> "Awake in bed"
    else -> "Stage $stage"
}

internal fun NumberFormat.formatInteger(value: Number): String = format(value)
