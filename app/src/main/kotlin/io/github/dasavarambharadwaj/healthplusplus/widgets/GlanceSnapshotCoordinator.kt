package io.github.dasavarambharadwaj.healthplusplus.widgets

import io.github.dasavarambharadwaj.healthplusplus.features.insights.InsightEvaluationCoordinator
import io.github.dasavarambharadwaj.healthplusplus.features.insights.LocalUserProfile
import io.github.dasavarambharadwaj.healthplusplus.features.insights.payload
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayDataLoader
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayMetricCatalog
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayTrackRowStyle
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.ExerciseSessionPayload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.cache.RecordPayloadCodec
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Immutable one-shot snapshot read by all `E04`–`E06` Jetpack Glance widgets (`provideContent`
 * never collects continuous Room Flows).
 */
data class GlanceDashboardSnapshot(
    val stepsText: String = "—",
    val mvpaText: String = "—",
    val activeKcalText: String = "—",
    val sleepDurationText: String = "—",
    val sleepEffText: String = "—",
    val recoveryCountText: String = "—",
    val hrvText: String = "—",
    val rhrText: String = "—",
    val latestWorkoutTitle: String = "No workout cached",
    val latestWorkoutSubtitle: String = "Tap to open Today's Track",
    val latestWorkoutId: String? = null,
    val nextPlannedLabel: String? = null,
    val trackLines: List<String> = emptyList(),
)

class GlanceSnapshotCoordinator(
    private val healthCacheRepository: HealthCacheRepository,
    private val permissionStateRepository: PermissionStateRepository,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
) {
    suspend fun readSnapshot(profile: LocalUserProfile = LocalUserProfile()): GlanceDashboardSnapshot {
        val loader = TodayDataLoader(
            healthCacheRepository = healthCacheRepository,
            permissionStateRepository = permissionStateRepository,
            clockEpochMs = clockEpochMs,
            defaultZoneId = zoneId,
        )
        val today = runCatching {
            loader.loadToday(
                pinnedKeys = listOf(
                    TodayMetricCatalog.KEY_STEPS,
                    TodayMetricCatalog.KEY_ACTIVE_BURN,
                    TodayMetricCatalog.KEY_SLEEP,
                    TodayMetricCatalog.KEY_HRV,
                    TodayMetricCatalog.KEY_RESTING_HR,
                ),
            )
        }.getOrNull()

        val insights = runCatching {
            InsightEvaluationCoordinator(
                healthCacheRepository = healthCacheRepository,
                permissionStateRepository = permissionStateRepository,
                zoneId = zoneId,
                clockEpochMs = clockEpochMs,
            ).evaluate(profile)
        }.getOrNull()

        fun metricText(key: String): String =
            today?.metrics?.firstOrNull { it.key == key }?.takeIf { it.isAvailable }?.displayPrimaryText ?: "—"

        val recentWorkout = runCatching {
            healthCacheRepository.getRecentRecords(RecordTypeCode.EXERCISE_SESSION, 1).firstOrNull()
        }.getOrNull()
        val workoutTitle = recentWorkout?.let { row ->
            runCatching {
                RecordPayloadCodec.decode(ExerciseSessionPayload.serializer(), row.payloadJson).title
            }.getOrNull()?.takeIf(String::isNotBlank) ?: "Workout"
        } ?: "No workouts yet"
        val workoutDuration = recentWorkout?.let { row ->
            val min = ((row.endTimeEpochMs - row.startTimeEpochMs).coerceAtLeast(0L) / 60_000L).toInt()
            val h = min / 60
            val m = min % 60
            when {
                h > 0 && m > 0 -> "${h}h ${m}m"
                h > 0 -> "${h}h"
                else -> "${m}m"
            }
        } ?: ""

        val nextPlanned = today?.trackRows?.firstOrNull { it.style == TodayTrackRowStyle.PLANNED }
        val trackLines = today?.trackRows?.take(3)?.map { "${it.timeLabel} · ${it.title}" }.orEmpty()

        return GlanceDashboardSnapshot(
            stepsText = metricText(TodayMetricCatalog.KEY_STEPS),
            mvpaText = insights?.mvpaWeekly?.payload?.let { "${it.equivalentMinutes.roundToInt()} min/wk" } ?: "—",
            activeKcalText = metricText(TodayMetricCatalog.KEY_ACTIVE_BURN),
            sleepDurationText = metricText(TodayMetricCatalog.KEY_SLEEP),
            sleepEffText = insights?.sleepEfficiency?.payload?.let { "${it.efficiencyPct.roundToInt()}% efficiency" } ?: "—",
            recoveryCountText = insights?.recoverySummary?.payload?.let { "${it.inRangeCount}/${it.availableCount} in range" } ?: "—",
            hrvText = metricText(TodayMetricCatalog.KEY_HRV),
            rhrText = metricText(TodayMetricCatalog.KEY_RESTING_HR),
            latestWorkoutTitle = workoutTitle,
            latestWorkoutSubtitle = if (workoutDuration.isNotBlank()) "$workoutDuration · tap to open" else "Tap to open",
            latestWorkoutId = recentWorkout?.recordId,
            nextPlannedLabel = nextPlanned?.let { "${it.timeLabel} · ${it.title}" },
            trackLines = trackLines,
        )
    }
}
