package io.github.dasavarambharadwaj.healthplusplus.features.today

import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.RoutineTarget

/**
 * Consumer contract for local routine targets rendered as muted/dashed planned items on
 * `Today's Track` (`E03-REQ-05b`). `E10` can extend the producer without coupling this UI
 * feature to settings storage details.
 */
fun interface TodayTrackRoutineConsumer {
    fun onRoutineTargets(targets: List<TodayTrackRoutineTarget>)
}

data class TodayTrackRoutineTarget(
    val targetId: String,
    val metricKey: String,
    val label: String,
    val targetValue: Double,
    val unit: String,
    val scheduledMinuteOfDay: Int? = null,
)

fun RoutineTarget.toTodayTrackRoutineTarget(): TodayTrackRoutineTarget =
    TodayTrackRoutineTarget(
        targetId = targetId,
        metricKey = metricKey,
        label = label,
        targetValue = targetValue,
        unit = unit,
        scheduledMinuteOfDay = scheduledMinuteOfDay,
    )

fun TodayTrackRoutineTarget.toRoutineTarget(): RoutineTarget =
    RoutineTarget(
        targetId = targetId,
        metricKey = metricKey,
        label = label,
        targetValue = targetValue,
        unit = unit,
        enabled = true,
        scheduledMinuteOfDay = scheduledMinuteOfDay,
    )

fun TodayTrackRoutineTarget.scheduleLabel(): String =
    scheduledMinuteOfDay?.let { formatMinuteOfDay(it) } ?: "Anytime"

fun TodayTrackRoutineTarget.goalText(): String {
    val valueText = formatRawNumber(targetValue)
    val unitText = unit.trim()
    return if (unitText.isEmpty()) valueText else "$valueText $unitText"
}

fun formatMinuteOfDay(minuteOfDay: Int): String {
    val normalized = ((minuteOfDay % 1440) + 1440) % 1440
    val hours = normalized / 60
    val minutes = normalized % 60
    return "%02d:%02d".format(java.util.Locale.US, hours, minutes)
}
