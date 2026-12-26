package io.github.dasavarambharadwaj.healthplusplus.features.explore

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthRadii
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthFocusColors
import io.github.dasavarambharadwaj.healthplusplus.features.insights.Epic2InsightSnapshot
import io.github.dasavarambharadwaj.healthplusplus.features.insights.payload
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Upgraded Vibrant **`V1` Editorial Lens Stack** (`E07` Shared Hub) linking directly to
 * Sleep/Recovery/Cardio (`E07`), Adaptive Workouts (`E08`), and Visual Body/Clinical (`E09`).
 */
@Composable
fun ExploreLensStackHeader(
    snapshot: Epic2InsightSnapshot?,
    onOpenSleepRecovery: () -> Unit,
    onOpenWorkouts: () -> Unit,
    onOpenBodyClinical: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalHealthFocusColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("explore_lens_stack"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Sleep Lens (Vibrant Purple Gradient + Live Stage Ribbon)
        val sleepDur = snapshot?.sleepDuration?.payload
        val sleepEff = snapshot?.sleepEfficiency?.payload
        val sleepStages = snapshot?.sleepStages?.payload
        val sleepSri = snapshot?.sleepRegularity?.payload
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("explore_lens_sleep")
                .clip(RoundedCornerShape(HealthRadii.Large))
                .background(Brush.linearGradient(listOf(focus.purple.track, focus.purple.fill)))
                .clickable(role = Role.Button, onClick = onOpenSleepRecovery)
                .padding(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "☾ SLEEP",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                        color = focus.purple.bright,
                    )
                    val badge = buildString {
                        if (sleepEff != null) append("Eff ${sleepEff.efficiencyPct.roundToInt()}%")
                        if (sleepSri != null) {
                            if (isNotEmpty()) append(" · ")
                            append("SRI ${sleepSri.sriScore.roundToInt()}")
                        }
                        if (isEmpty()) append("Open ›")
                    }
                    LensChip(text = badge, color = focus.purple.bright, bg = focus.purple.iconBg)
                }
                Text(
                    text = sleepDur?.let { "${it.durationMinutes.roundToInt() / 60}h ${it.durationMinutes.roundToInt() % 60}m" } ?: "—",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                )
                if (sleepStages != null) {
                    val light = (sleepStages.lightPct / 100.0).toFloat().coerceAtLeast(0.05f)
                    val deep = (sleepStages.deepPct / 100.0).toFloat().coerceAtLeast(0.05f)
                    val rem = (sleepStages.remPct / 100.0).toFloat().coerceAtLeast(0.05f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(Color.White.copy(alpha = 0.14f)),
                    ) {
                        Box(modifier = Modifier.weight(light).fillMaxHeight().background(Color(0xFFD8C1FF)))
                        Box(modifier = Modifier.weight(deep).fillMaxHeight().background(Color(0xFF79B4FF)))
                        Box(modifier = Modifier.weight(rem).fillMaxHeight().background(Color(0xFFFF9DE2)))
                    }
                }
            }
        }

        // 2. Recovery & Cardio Lens (Vibrant Blue Gradient + Unweighted Pills)
        val rec = snapshot?.recoverySummary?.payload
        val hrv = snapshot?.hrvBaseline?.payload
        val rhr = snapshot?.rhrBaseline?.payload
        val vo2 = snapshot?.vo2Max?.payload
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("explore_lens_recovery")
                .clip(RoundedCornerShape(HealthRadii.Large))
                .background(Brush.linearGradient(listOf(focus.blue.track, focus.blue.fill)))
                .clickable(role = Role.Button, onClick = onOpenSleepRecovery)
                .padding(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "♥ RECOVERY & CARDIO",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                        color = focus.blue.bright,
                    )
                    LensChip(
                        text = rec?.let { "${it.inRangeCount}/${it.availableCount} in range" } ?: "Open ›",
                        color = Color(0xFF84DF9D),
                        bg = Color(0xFF163623),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Column {
                        Text(
                            text = hrv?.let { "${String.format(Locale.US, "%.0f", it.latestMs)} ms" } ?: "—",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        Text("HRV", style = MaterialTheme.typography.labelSmall, color = focus.blue.bright)
                    }
                    Column {
                        Text(
                            text = rhr?.let { "${it.latestBpm.roundToInt()} bpm" } ?: "—",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        Text("RHR", style = MaterialTheme.typography.labelSmall, color = focus.blue.bright)
                    }
                    if (vo2 != null) {
                        Column {
                            Text(
                                text = String.format(Locale.US, "%.1f", vo2.latestVo2),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                            )
                            Text("VO2 max", style = MaterialTheme.typography.labelSmall, color = focus.blue.bright)
                        }
                    }
                }
            }
        }

        // 3. Workouts & Activity Lens (Vibrant Teal Gradient + 7d Mini Bars)
        val mvpa = snapshot?.mvpaWeekly?.payload
        val strength = snapshot?.strengthDays?.payload
        val weeklyBars = snapshot?.recentWeeklyWorkoutMinutes.orEmpty()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("explore_lens_workouts")
                .clip(RoundedCornerShape(HealthRadii.Large))
                .background(Brush.linearGradient(listOf(focus.teal.track, focus.teal.fill)))
                .clickable(role = Role.Button, onClick = onOpenWorkouts)
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "▶ WORKOUTS & LOAD",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                        color = focus.teal.bright,
                    )
                    Text(
                        text = mvpa?.let { "${it.equivalentMinutes.roundToInt()} eq. min" } ?: "View sessions ›",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                    )
                    LensChip(
                        text = strength?.let { "${it.strengthDays}/2 strength d" } ?: "WHO ≥2d",
                        color = focus.teal.bright,
                        bg = focus.teal.iconBg,
                    )
                }
                if (weeklyBars.isNotEmpty()) {
                    MiniBarsCanvas(
                        values = weeklyBars,
                        activeColor = focus.teal.bright,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .height(40.dp)
                            .fillMaxWidth(0.42f),
                    )
                }
            }
        }

        // 4. Body & Clinical Vitals Lens (Vibrant Amber Gradient + Mini BP Scale)
        val bp = snapshot?.bpRef?.payload
        val spo2 = snapshot?.spo2Ref?.payload
        val wt = snapshot?.weightTrend?.payload
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("explore_lens_body")
                .clip(RoundedCornerShape(HealthRadii.Large))
                .background(Brush.linearGradient(listOf(focus.amber.track, MaterialTheme.colorScheme.surfaceContainer)))
                .clickable(role = Role.Button, onClick = onOpenBodyClinical)
                .padding(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "◎ BODY & CLINICAL VITALS",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                        color = focus.amber.bright,
                    )
                    LensChip(text = "Gauges ›", color = focus.amber.bright, bg = focus.amber.iconBg)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = bp?.let { "${it.systolic.roundToInt()}/${it.diastolic.roundToInt()}" } ?: "—",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = spo2?.let { "${it.latestPct.roundToInt()}%" } ?: "—",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = wt?.let { "${String.format(Locale.US, "%.1f", it.latestKg)} kg" } ?: "—",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(percent = 50)),
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFF69E693)))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFFCA3A)))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFFA25C)))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFF8A80)))
                }
            }
        }
    }
}

@Composable
private fun LensChip(text: String, color: Color, bg: Color) {
    Surface(
        shape = RoundedCornerShape(percent = 50),
        color = bg,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun MiniBarsCanvas(
    values: List<Double>,
    activeColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (values.isEmpty()) return@Canvas
        val max = values.max().coerceAtLeast(1.0)
        val count = values.size
        val gap = 6f
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4f)
        values.forEachIndexed { idx, v ->
            val h = ((v / max).toFloat().coerceIn(0.12f, 1f)) * size.height
            val color = if (idx == count - 1) activeColor else Color.White.copy(alpha = 0.25f)
            drawRoundRect(
                color = color,
                topLeft = Offset(idx * (barWidth + gap), size.height - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(6f, 6f),
            )
        }
    }
}
