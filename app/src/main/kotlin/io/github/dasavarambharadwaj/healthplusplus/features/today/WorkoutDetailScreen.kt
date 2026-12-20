package io.github.dasavarambharadwaj.healthplusplus.features.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthColors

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
                TextButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("workout_detail_back"),
                ) {
                    Text("‹ Back")
                }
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
                        text = "Raw session details",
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
