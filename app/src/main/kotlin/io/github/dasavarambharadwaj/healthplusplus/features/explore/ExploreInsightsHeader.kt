package io.github.dasavarambharadwaj.healthplusplus.features.explore

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthChartTokens
import io.github.dasavarambharadwaj.healthplusplus.features.charts.SeriesKind
import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeSeriesLoader
import io.github.dasavarambharadwaj.healthplusplus.features.insights.DailyScoreItem
import io.github.dasavarambharadwaj.healthplusplus.features.insights.DailyScoresCalculator
import io.github.dasavarambharadwaj.healthplusplus.features.insights.Epic2InsightSnapshot
import io.github.dasavarambharadwaj.healthplusplus.features.insights.payload
import kotlin.math.roundToInt

/**
 * Calm matte Google Health-style category hub (`E11.6`), 100% derived from the active theme.
 * Shows computed on-device daily scores (Sleep Score, Readiness, Cardio Load) plus clean
 * category cards routing directly to `Vitals`, `Heart rate`, `Sleep`, `Exercise`, `Activity`,
 * and `Body & Clinical`.
 */
@Composable
fun ExploreLensStackHeader(
    snapshot: Epic2InsightSnapshot?,
    onOpenSleepRecovery: () -> Unit,
    onOpenWorkouts: () -> Unit,
    onOpenBodyClinical: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenVitals: () -> Unit = onOpenSleepRecovery,
    onOpenHeartRate: () -> Unit = onOpenSleepRecovery,
    onOpenSleep: () -> Unit = onOpenSleepRecovery,
    onOpenSeries: (SeriesKind) -> Unit = {},
) {
    val ct = LocalHealthChartTokens.current
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val dailyScores = DailyScoresCalculator.compute(snapshot)

    val rhr = snapshot?.rhrBaseline?.payload?.latestBpm
    val hrv = snapshot?.hrvBaseline?.payload?.latestMs
    val sleepDur = snapshot?.sleepDuration?.payload?.durationMinutes
    val sleepEff = snapshot?.sleepEfficiency?.payload?.efficiencyPct
    val mvpa = snapshot?.mvpaWeekly?.payload?.equivalentMinutes
    val steps = snapshot?.stepsDaily?.payload?.todaySteps
    val weightKg = snapshot?.weightTrend?.payload?.latestKg
    val bp = snapshot?.bpRef?.payload

    val vitalsValue = buildString {
        if (hrv != null) append("HRV ${hrv.roundToInt()} ms")
        if (rhr != null) {
            if (isNotEmpty()) append(" · ")
            append("RHR ${rhr.roundToInt()} bpm")
        }
        if (isEmpty()) append("BR · SpO2 · RHR · HRV · Skin temp")
    }
    val sleepValue = if (sleepDur != null) {
        val eff = sleepEff?.let { " · ${it.roundToInt()}% eff" }.orEmpty()
        "${TimeSeriesLoader.formatDuration(sleepDur.roundToInt())}$eff"
    } else {
        "Multi-lane hypnogram"
    }
    val activityValue = when {
        steps != null -> "${TimeSeriesLoader.formatValue(steps.toDouble(), 0)} steps today"
        mvpa != null -> "${mvpa.roundToInt()} MVPA min/wk"
        else -> "Steps · Distance · Active burn"
    }
    val bodyValue = when {
        bp != null -> "${bp.systolic.roundToInt()}/${bp.diastolic.roundToInt()} mmHg"
        weightKg != null -> "${TimeSeriesLoader.formatValue(weightKg, 1)} kg"
        else -> "Weight · BP · Glucose · Temp"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("explore_lens_stack"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CompactScorePill(
                item = dailyScores.sleepScore,
                onClick = onOpenSleep,
                modifier = Modifier.weight(1f),
            )
            CompactScorePill(
                item = dailyScores.readinessScore,
                onClick = onOpenSleepRecovery,
                modifier = Modifier.weight(1f),
            )
            CompactScorePill(
                item = dailyScores.cardioLoad,
                onClick = onOpenWorkouts,
                modifier = Modifier.weight(1f),
            )
        }
        ExploreCategoryCard(
            badge = "♥",
            badgeBg = primaryContainer,
            badgeTint = onPrimaryContainer,
            title = "Vitals",
            subtitle = vitalsValue,
            onClick = onOpenVitals,
            testTag = "explore_lens_vitals",
        )
        ExploreCategoryCard(
            badge = "♡",
            badgeBg = primaryContainer,
            badgeTint = onPrimaryContainer,
            title = "Heart rate",
            subtitle = "Intraday curve · Zones · Scrub",
            onClick = onOpenHeartRate,
            testTag = "explore_lens_heart_rate",
        )
        ExploreCategoryCard(
            badge = "☾",
            badgeBg = primaryContainer,
            badgeTint = onPrimaryContainer,
            title = "Sleep",
            subtitle = sleepValue,
            onClick = onOpenSleep,
            testTag = "explore_lens_sleep",
        )
        ExploreCategoryCard(
            badge = "↗",
            badgeBg = primaryContainer,
            badgeTint = onPrimaryContainer,
            title = "Exercise",
            subtitle = "Week & Month · Checkmarks · Routes",
            onClick = onOpenWorkouts,
            testTag = "explore_lens_workouts",
        )
        ExploreCategoryCard(
            badge = "◌",
            badgeBg = primaryContainer,
            badgeTint = onPrimaryContainer,
            title = "Activity trends",
            subtitle = activityValue,
            onClick = { onOpenSeries(SeriesKind.STEPS) },
            testTag = "explore_lens_activity",
        )
        ExploreCategoryCard(
            badge = "⊞",
            badgeBg = primaryContainer,
            badgeTint = onPrimaryContainer,
            title = "Body & clinical",
            subtitle = bodyValue,
            onClick = onOpenBodyClinical,
            testTag = "explore_lens_body",
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickTrendChip("Steps", Modifier.weight(1f)) { onOpenSeries(SeriesKind.STEPS) }
            QuickTrendChip("VO₂ max", Modifier.weight(1f)) { onOpenSeries(SeriesKind.VO2_MAX) }
            QuickTrendChip("Weight", Modifier.weight(1f)) { onOpenSeries(SeriesKind.WEIGHT) }
            QuickTrendChip("Burn", Modifier.weight(1f)) { onOpenSeries(SeriesKind.ACTIVE_CALORIES) }
        }
        Text(
            text = "Scores are computed on-device from your cached Health Connect signals.",
            fontSize = 11.sp,
            color = primary.copy(alpha = 0.72f),
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

@Composable
private fun CompactScorePill(
    item: DailyScoreItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ct = LocalHealthChartTokens.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = ct.card,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = ct.textSecondary,
                maxLines = 1,
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.scoreText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = item.scaleLabel,
                    fontSize = 10.sp,
                    color = ct.textSecondary,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
            Text(
                text = item.statusLabel,
                fontSize = 10.5.sp,
                color = ct.textSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ExploreCategoryCard(
    badge: String,
    badgeBg: Color,
    badgeTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val ct = LocalHealthChartTokens.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        color = ct.card,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(badge, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = badgeTint)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = ct.textPrimary)
                Text(subtitle, fontSize = 12.sp, color = ct.textSecondary)
            }
            Text("›", fontSize = 20.sp, color = ct.textSecondary)
        }
    }
}

@Composable
private fun QuickTrendChip(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val ct = LocalHealthChartTokens.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(percent = 50),
        color = ct.pillSurface,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = ct.textPrimary, maxLines = 1)
        }
    }
}

@Composable
fun MiniBarsCanvas(
    values: List<Float>,
    barColor: Color,
    mutedColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.height(34.dp)) {
        if (values.isEmpty()) return@Canvas
        val maxVal = values.maxOrNull()?.takeIf { it > 0f } ?: 1f
        val slotW = size.width / values.size
        val barW = (slotW * 0.6f).coerceAtLeast(3f)
        values.forEachIndexed { idx, value ->
            val h = ((value / maxVal).coerceIn(0.08f, 1f)) * size.height
            drawRoundRect(
                color = if (idx == values.lastIndex) barColor else mutedColor,
                topLeft = Offset(slotW * idx + (slotW - barW) / 2f, size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(4f, 4f),
            )
        }
    }
}
