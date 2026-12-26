package io.github.dasavarambharadwaj.healthplusplus.features.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.components.BackArrowButton
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthRadii
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthChartTokens
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthColors
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthFocusColors
import io.github.dasavarambharadwaj.healthplusplus.features.explore.SparklineCanvas
import java.util.Locale

/**
 * Basic raw workout detail destination resolved by `healthplusplus://workout/{encodedId}`
 * (`E03-REQ-10`). No route maps, analytics, or derived training scores (`INV-3`, no `E08`).
 */
@Composable
fun WorkoutDetailScreen(
    state: WorkoutDetailUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
) {
    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("workout_detail_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = HealthSpacing.CompactHorizontalMargin),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HealthSpacing.Space4),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BackArrowButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("workout_detail_back"),
                )
                Text(
                    text = "Workout",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            when (state) {
                WorkoutDetailUiState.Loading -> {
                    Text(
                        text = "Loading workout…",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalHealthColors.current.inkSecondary,
                        modifier = Modifier.padding(top = HealthSpacing.Space5),
                    )
                }

                is WorkoutDetailUiState.PermissionBlocked -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = HealthSpacing.Space5)
                            .testTag("workout_detail_permission_blocked"),
                        verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space3),
                    ) {
                        Text(
                            text = "Workout access unavailable",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalHealthColors.current.inkSecondary,
                        )
                        OutlinedButton(
                            onClick = onRetry,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Try Again")
                        }
                    }
                }

                WorkoutDetailUiState.NotFound -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = HealthSpacing.Space5)
                            .testTag("workout_detail_not_found"),
                        verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space3),
                    ) {
                        Text(
                            text = "Workout not found",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "This workout is not saved in the local cache yet. It may not have synced from Health Connect.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalHealthColors.current.inkSecondary,
                        )
                        OutlinedButton(
                            onClick = onRetry,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Try Again")
                        }
                    }
                }

                is WorkoutDetailUiState.Loaded -> {
                    WorkoutDetailContent(state.workout)
                }
            }
        }
    }
}

@Composable
private fun WorkoutDetailContent(workout: WorkoutDetailUiModel) {
    val colors = LocalHealthColors.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("workout_detail_list")
            .padding(top = HealthSpacing.Space2),
        contentPadding = PaddingValues(bottom = HealthSpacing.Space6),
        verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space3),
    ) {
        item {
            Text(
                text = workout.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("workout_detail_title"),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(HealthSpacing.Space3)) {
                Text(
                    text = workout.duration,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                workout.distance?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                workout.srpeAu?.let { au ->
                    Text(
                        text = "sRPE $au AU",
                        style = MaterialTheme.typography.titleMedium,
                        color = LocalHealthFocusColors.current.amber.bright,
                    )
                }
            }
        }
        // Adaptive Offline Vector GPS Route (E08, INV-1 zero map tiles)
        if (workout.routePoints.size >= 2) {
            item(key = "route_map") {
                val teal = LocalHealthFocusColors.current.teal
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = teal.track,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workout_route_map"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OfflineRouteCanvas(
                            points = workout.routePoints,
                            strokeColor = teal.bright,
                        )
                        Text(
                            text = "GPS route · ${workout.routePoints.size} points",
                            style = MaterialTheme.typography.labelSmall,
                            color = teal.bright,
                        )
                    }
                }
            }
        } else if (workout.routeConsentRequired) {
            item(key = "route_consent") {
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Medium),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "GPS route recorded — grant route permission in Health Connect settings to view offline map.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
        // Adaptive HR Zones Ribbon (only when HR samples exist)
        workout.hrZoneSummary?.let { zones ->
            item(key = "hr_zones") {
                val focus = LocalHealthFocusColors.current
                val total = (zones.lightMin + zones.moderateMin + zones.vigorousMin + zones.nearMaxMin).coerceAtLeast(1)
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "HR ZONES · AVG ${zones.avgBpm} BPM",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                color = colors.inkSecondary,
                            )
                            Text(
                                text = zones.methodLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(percent = 50)),
                        ) {
                            if (zones.lightMin > 0) Box(Modifier.weight(zones.lightMin.toFloat() / total).fillMaxHeight().background(colors.inkSecondary.copy(alpha = 0.45f)))
                            if (zones.moderateMin > 0) Box(Modifier.weight(zones.moderateMin.toFloat() / total).fillMaxHeight().background(MaterialTheme.colorScheme.primary.copy(alpha = 0.60f)))
                            if (zones.vigorousMin > 0) Box(Modifier.weight(zones.vigorousMin.toFloat() / total).fillMaxHeight().background(MaterialTheme.colorScheme.primary.copy(alpha = 0.80f)))
                            if (zones.nearMaxMin > 0) Box(Modifier.weight(zones.nearMaxMin.toFloat() / total).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
                        }
                        Text(
                            text = "Light ${zones.lightMin}m · Mod ${zones.moderateMin}m · Vig ${zones.vigorousMin}m · Max ${zones.nearMaxMin}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary,
                        )
                        if (workout.hrSeriesBpm.size >= 2) {
                            SparklineCanvas(values = workout.hrSeriesBpm, lineColor = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        // Adaptive Power & Cadence Strip (only when sensors recorded!)
        if (workout.banisterTrimp != null || workout.hrRecovery1MinDropBpm != null || workout.hrRecoverySummary != null) {
            item(key = "e12_trimp_hrr") {
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().testTag("workout_e12_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            workout.banisterTrimp?.let { trimp ->
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("BANISTER TRIMP", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                    Text(
                                        String.format(Locale.US, "%.1f", trimp),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    )
                                    Text(
                                        "Workload bookkeeping (${workout.banisterTrimpLabel ?: "standard"})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary,
                                    )
                                }
                            }
                            workout.hrRecovery1MinDropBpm?.let { drop ->
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("1-MIN HR RECOVERY", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                    Text(
                                        "$drop bpm",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    )
                                    Text(
                                        "Personal trend · no pass/fail",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary,
                                    )
                                }
                            }
                        }
                        workout.hrRecoverySummary?.let { note ->
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                            )
                        }
                    }
                }
            }
        }
        if (workout.avgPowerWatts != null || workout.avgCadence != null) {
            item(key = "power_cadence") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    workout.avgPowerWatts?.let { watts ->
                        Surface(
                            shape = RoundedCornerShape(HealthRadii.Medium),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("AVG POWER", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                Text("$watts W", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                            }
                        }
                    }
                    workout.avgCadence?.let { cad ->
                        Surface(
                            shape = RoundedCornerShape(HealthRadii.Medium),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("AVG CADENCE", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                Text("$cad ${workout.cadenceUnit}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                            }
                        }
                    }
                }
            }
        }
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(HealthSpacing.Space4),
                    verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space2),
                ) {
                    Text(
                        text = "Session summary",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    workout.rawLines.forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkPrimary,
                        )
                    }
                }
            }
        }
        if (workout.segments.isNotEmpty()) {
            item {
                Text(
                    text = "Segments",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            items(workout.segments.size, key = { "segment_${workout.segments[it].index}" }) { index ->
                val segment = workout.segments[index]
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(HealthSpacing.Space3),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Segment ${segment.index} · ${segment.timeRange}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = segment.duration,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.inkSecondary,
                        )
                        Text(
                            text = segment.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkPrimary,
                        )
                    }
                }
            }
        }
        if (workout.laps.isNotEmpty()) {
            item {
                Text(
                    text = "Laps",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            items(workout.laps.size, key = { "lap_${workout.laps[it].index}" }) { index ->
                val lap = workout.laps[index]
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(HealthSpacing.Space3),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Lap ${lap.index} · ${lap.timeRange}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = listOfNotNull(lap.duration, lap.distance).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineRouteCanvas(
    points: List<WorkoutRoutePointUi>,
    strokeColor: Color,
) {
    val ct = LocalHealthChartTokens.current
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp),
    ) {
        if (points.size < 2) return@Canvas
        val minLat = points.minOf { it.latitude }
        val maxLat = points.maxOf { it.latitude }
        val minLon = points.minOf { it.longitude }
        val maxLon = points.maxOf { it.longitude }
        val latSpan = (maxLat - minLat).takeIf { it > 0.0 } ?: 1.0
        val lonSpan = (maxLon - minLon).takeIf { it > 0.0 } ?: 1.0
        val pad = 18f
        val w = (size.width - pad * 2).coerceAtLeast(1f)
        val h = (size.height - pad * 2).coerceAtLeast(1f)
        val path = Path()
        points.forEachIndexed { idx, pt ->
            val x = pad + (((pt.longitude - minLon) / lonSpan).toFloat() * w)
            val y = pad + ((1.0 - (pt.latitude - minLat) / latSpan).toFloat() * h)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path = path, color = strokeColor, style = Stroke(width = 6f, cap = StrokeCap.Round))
        val first = points.first()
        val last = points.last()
        drawCircle(
            color = ct.inRangeGreen,
            radius = 8f,
            center = Offset(
                pad + (((first.longitude - minLon) / lonSpan).toFloat() * w),
                pad + ((1.0 - (first.latitude - minLat) / latSpan).toFloat() * h),
            ),
        )
        drawCircle(
            color = ct.zonePeak,
            radius = 8f,
            center = Offset(
                pad + (((last.longitude - minLon) / lonSpan).toFloat() * w),
                pad + ((1.0 - (last.latitude - minLat) / latSpan).toFloat() * h),
            ),
        )
    }
}
