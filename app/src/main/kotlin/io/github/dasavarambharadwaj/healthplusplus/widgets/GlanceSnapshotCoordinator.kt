package io.github.dasavarambharadwaj.healthplusplus.widgets

import io.github.dasavarambharadwaj.healthplusplus.features.insights.DailyScoresCalculator
import io.github.dasavarambharadwaj.healthplusplus.features.insights.InsightEvaluationCoordinator
import io.github.dasavarambharadwaj.healthplusplus.features.insights.LocalUserProfile
import io.github.dasavarambharadwaj.healthplusplus.features.insights.observeLocalUserProfile
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayDataLoader
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayMetricCatalog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.AppStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.HealthCacheRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PermissionStateRepository
import kotlinx.coroutines.flow.first
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt

enum class WidgetVisualStyle {
    PROGRESS_BAR,
    SCORE_RING,
    STRAIN_BARS,
    SLEEP_BAR,
    PULSE_WAVE,
    PLAIN_ACCENT,
}

enum class WidgetAccentFamily {
    TEAL,
    AMBER,
    PURPLE,
    ROSE,
    BLUE,
}

data class WidgetMetricTile(
    val key: String,
    val label: String,
    val valueText: String,
    val subtitleText: String,
    val progressFraction: Float? = null,
    val hasData: Boolean = false,
    val visualStyle: WidgetVisualStyle = WidgetVisualStyle.PLAIN_ACCENT,
    val accentFamily: WidgetAccentFamily = WidgetAccentFamily.TEAL,
    val unitSuffix: String? = null,
)

/**
 * Resolves any requested metric keys (raw Health Connect metrics + 4 transparent daily scores)
 * into rich, visual-ready immutable display tiles for `WidgetBitmapRenderer` (`INV-1`–`INV-4`).
 */
class GlanceSnapshotCoordinator(
    private val healthCacheRepository: HealthCacheRepository,
    private val permissionStateRepository: PermissionStateRepository,
    private val appStateRepository: AppStateRepository? = null,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
) {
    suspend fun loadTiles(metricKeys: List<String>): List<WidgetMetricTile> {
        val rawKeys = metricKeys.filterNot { it in TodayMetricCatalog.scoreKeys }
        val needsScores = metricKeys.any { it in TodayMetricCatalog.scoreKeys }
        val needsSleepHours = TodayMetricCatalog.KEY_SLEEP in metricKeys

        val todayMetrics = if (rawKeys.isNotEmpty()) {
            val targets = runCatching { appStateRepository?.observeRoutineTargets()?.first() }.getOrNull().orEmpty()
            val loader = TodayDataLoader(
                healthCacheRepository = healthCacheRepository,
                permissionStateRepository = permissionStateRepository,
                clockEpochMs = clockEpochMs,
                defaultZoneId = zoneId,
            )
            runCatching {
                loader.loadToday(
                    pinnedKeys = rawKeys,
                    routineTargets = targets,
                ).metrics.associateBy { it.key }
            }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }

        val insightSnapshot = if (needsScores || needsSleepHours) {
            val profile = runCatching { appStateRepository?.observeLocalUserProfile()?.first() }.getOrNull()
                ?: LocalUserProfile()
            runCatching {
                InsightEvaluationCoordinator(
                    healthCacheRepository = healthCacheRepository,
                    permissionStateRepository = permissionStateRepository,
                    zoneId = zoneId,
                    clockEpochMs = clockEpochMs,
                ).evaluate(profile)
            }.getOrNull()
        } else {
            null
        }

        val computed = if (needsScores) DailyScoresCalculator.compute(insightSnapshot) else null
        val scoreItems = if (computed != null) {
            mapOf(
                TodayMetricCatalog.KEY_READINESS to computed.readinessScore,
                TodayMetricCatalog.KEY_SLEEP_SCORE to computed.sleepScore,
                TodayMetricCatalog.KEY_CARDIO_LOAD to computed.cardioLoad,
                TodayMetricCatalog.KEY_BIO_AGE to computed.biologicalAge,
            )
        } else {
            emptyMap()
        }

        return metricKeys.mapNotNull { key ->
            val def = TodayMetricCatalog.definition(key) ?: return@mapNotNull null
            val family = accentForKey(key)
            val scoreItem = scoreItems[key]
            if (scoreItem != null) {
                val hasVal = scoreItem.numericScore != null
                val progress = when (key) {
                    TodayMetricCatalog.KEY_READINESS,
                    TodayMetricCatalog.KEY_SLEEP_SCORE,
                    -> scoreItem.numericScore?.let { (it / 100f).coerceIn(0f, 1f) }
                    TodayMetricCatalog.KEY_CARDIO_LOAD -> scoreItem.scoreText.toFloatOrNull()?.let { (it / 21f).coerceIn(0f, 1f) }
                    else -> null
                }
                val style = when (key) {
                    TodayMetricCatalog.KEY_READINESS,
                    TodayMetricCatalog.KEY_SLEEP_SCORE,
                    -> WidgetVisualStyle.SCORE_RING
                    TodayMetricCatalog.KEY_CARDIO_LOAD -> WidgetVisualStyle.STRAIN_BARS
                    else -> WidgetVisualStyle.PLAIN_ACCENT
                }
                WidgetMetricTile(
                    key = key,
                    label = def.label,
                    valueText = if (hasVal) scoreItem.scoreText else "—",
                    subtitleText = if (hasVal) scoreItem.statusLabel else "No data",
                    progressFraction = progress,
                    hasData = hasVal,
                    visualStyle = style,
                    accentFamily = family,
                    unitSuffix = if (hasVal) scoreItem.scaleLabel else null,
                )
            } else {
                val metric = todayMetrics[key]
                val hasVal = metric != null && metric.isAvailable
                val sleepMin = if (key == TodayMetricCatalog.KEY_SLEEP) {
                    insightSnapshot?.latestSleepDurationMinutes
                } else {
                    null
                }
                val goalFrac = when {
                    key == TodayMetricCatalog.KEY_SLEEP && sleepMin != null -> (sleepMin.toFloat() / 480f).coerceIn(0f, 1f)
                    metric?.goalFraction != null -> metric.goalFraction.coerceIn(0f, 1f)
                    else -> null
                }
                val style = when (key) {
                    TodayMetricCatalog.KEY_STEPS,
                    TodayMetricCatalog.KEY_DISTANCE,
                    TodayMetricCatalog.KEY_ACTIVE_BURN,
                    TodayMetricCatalog.KEY_TOTAL_BURN,
                    TodayMetricCatalog.KEY_INTENSITY,
                    TodayMetricCatalog.KEY_FLOORS,
                    -> WidgetVisualStyle.PROGRESS_BAR
                    TodayMetricCatalog.KEY_SLEEP -> WidgetVisualStyle.SLEEP_BAR
                    TodayMetricCatalog.KEY_HEART_RATE,
                    TodayMetricCatalog.KEY_RESTING_HR,
                    TodayMetricCatalog.KEY_HRV,
                    -> WidgetVisualStyle.PULSE_WAVE
                    else -> WidgetVisualStyle.PLAIN_ACCENT
                }
                val targetLabel = metric?.targetValue?.let { target ->
                    val tStr = if (target >= 1000) String.format(Locale.US, "%,.0f", target) else target.roundToInt().toString()
                    val pct = metric.goalFraction?.let { "${(it * 100f).roundToInt()}%" }
                    if (pct != null) "$pct of $tStr" else "of $tStr"
                }
                val subtitle = when {
                    !hasVal -> "No data"
                    targetLabel != null -> targetLabel
                    key == TodayMetricCatalog.KEY_SLEEP -> metric.secondaryText?.takeIf { it.isNotBlank() } ?: "of 8h target"
                    metric.isLatestFallback && !metric.fallbackDateLabel.isNullOrBlank() -> metric.fallbackDateLabel
                    else -> "Today"
                }
                val value = if (!hasVal) "—" else metric.displayPrimaryText
                val unit = when {
                    !hasVal -> null
                    key == TodayMetricCatalog.KEY_SLEEP -> null
                    !metric.secondaryText.isNullOrBlank() && metric.secondaryText.length <= 6 -> metric.secondaryText
                    else -> null
                }
                WidgetMetricTile(
                    key = key,
                    label = def.label,
                    valueText = value,
                    subtitleText = subtitle,
                    progressFraction = if (hasVal) goalFrac else null,
                    hasData = hasVal,
                    visualStyle = style,
                    accentFamily = family,
                    unitSuffix = unit,
                )
            }
        }
    }

    private fun accentForKey(key: String): WidgetAccentFamily = when (key) {
        TodayMetricCatalog.KEY_STEPS,
        TodayMetricCatalog.KEY_DISTANCE,
        TodayMetricCatalog.KEY_ACTIVE_BURN,
        TodayMetricCatalog.KEY_TOTAL_BURN,
        TodayMetricCatalog.KEY_FLOORS,
        -> WidgetAccentFamily.TEAL
        TodayMetricCatalog.KEY_INTENSITY,
        TodayMetricCatalog.KEY_CARDIO_LOAD,
        -> WidgetAccentFamily.AMBER
        TodayMetricCatalog.KEY_SLEEP,
        TodayMetricCatalog.KEY_SLEEP_SCORE,
        TodayMetricCatalog.KEY_READINESS,
        -> WidgetAccentFamily.PURPLE
        TodayMetricCatalog.KEY_HEART_RATE,
        TodayMetricCatalog.KEY_RESTING_HR,
        TodayMetricCatalog.KEY_HRV,
        -> WidgetAccentFamily.ROSE
        else -> WidgetAccentFamily.BLUE
    }
}
