package io.github.dasavarambharadwaj.healthplusplus.features.workouts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthChartTokens
import io.github.dasavarambharadwaj.healthplusplus.features.charts.ExerciseDayPillsRow
import io.github.dasavarambharadwaj.healthplusplus.features.charts.ExercisePeriodData
import io.github.dasavarambharadwaj.healthplusplus.features.charts.ExerciseSessionCardData
import io.github.dasavarambharadwaj.healthplusplus.features.charts.FilterChipRow
import io.github.dasavarambharadwaj.healthplusplus.features.charts.LearnMoreLink
import io.github.dasavarambharadwaj.healthplusplus.features.charts.PeriodNavRow
import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeRangePills
import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeRangePreset
import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeSeriesLoader
import io.github.dasavarambharadwaj.healthplusplus.features.insights.Epic2InsightSnapshot
import io.github.dasavarambharadwaj.healthplusplus.features.insights.EvidenceBottomSheetHost
import io.github.dasavarambharadwaj.healthplusplus.features.insights.EvidenceDisclosureUi
import io.github.dasavarambharadwaj.healthplusplus.features.insights.payload
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitationCatalog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import kotlinx.coroutines.withContext
import java.util.Locale

data class WorkoutListItemUi(
    val recordId: String,
    val title: String,
    val subtitle: String,
    val durationLabel: String,
    val hasRoute: Boolean = false,
    val srpeLabel: String? = null,
)

data class PlannedWorkoutItemUi(
    val recordId: String,
    val title: String,
    val scheduleLabel: String,
    val blockCount: Int,
)

/**
 * Exact Google Health **`Exercise` Overview Screen** (`E11.5`):
 * `Week | Month` pills, `< > ↺`, `X of Y exercise days` hero, 7 vertical stadium-pill checkmarks,
 * filter chips (`Exercise days | Duration | Distance | Energy`), and grouped `Today / Yesterday`
 * workout rows showing open cited metrics (ZERO black-box Cardio Load per `INV-3`).
 */
@Composable
fun WorkoutsOverviewScreen(
    snapshot: Epic2InsightSnapshot?,
    recentWorkouts: List<WorkoutListItemUi>,
    plannedWorkouts: List<PlannedWorkoutItemUi>,
    onBack: () -> Unit,
    onOpenWorkout: (String) -> Unit,
    modifier: Modifier = Modifier,
    timeSeriesLoader: TimeSeriesLoader? = null,
    dispatchers: DispatcherProvider? = null,
) {
    val ct = LocalHealthChartTokens.current
    var selectedRange by rememberSaveable { mutableStateOf(TimeRangePreset.WEEK) }
    var periodOffset by rememberSaveable(selectedRange) { mutableIntStateOf(0) }
    var selectedFilter by rememberSaveable { mutableIntStateOf(0) } // 0=Days, 1=Duration, 2=Distance, 3=Energy
    var periodData by remember { mutableStateOf<ExercisePeriodData?>(null) }
    var activeEvidence by remember { mutableStateOf<EvidenceDisclosureUi?>(null) }

    if (timeSeriesLoader != null && dispatchers != null) {
        LaunchedEffect(selectedRange, periodOffset) {
            periodData = withContext(dispatchers.io) {
                runCatching { timeSeriesLoader.loadExercisePeriod(selectedRange, periodOffset) }.getOrNull()
            }
        }
    }

    val whoDisclosure = remember {
        EvidenceDisclosureUi(
            title = "Weekly Exercise & Strength Guidance",
            ruleId = "WHO_WEEKLY_EXERCISE",
            summaryText = "WHO recommends ≥150 min moderate (or ≥75 min vigorous) aerobic activity plus ≥2 muscle-strengthening days/week.",
            caveatText = "Non-diagnostic tracking reference.",
            citations = listOfNotNull(
                InstitutionalCitationCatalog.byId(InstitutionalCitationCatalog.WHO_PA_2020),
                InstitutionalCitationCatalog.byId(InstitutionalCitationCatalog.FOSTER_SRPE_2001),
            ),
        )
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("workouts_overview_screen"),
        color = ct.canvas,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "wk_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onBack, modifier = Modifier.testTag("workouts_back")) {
                            Text("←", fontSize = 20.sp, color = ct.textPrimary)
                        }
                        Text("Exercise", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = ct.textPrimary)
                    }
                    LearnMoreLink(onClick = { activeEvidence = whoDisclosure })
                }
            }

            item(key = "wk_range_pills") {
                TimeRangePills(
                    ranges = listOf(TimeRangePreset.WEEK, TimeRangePreset.MONTH),
                    selected = selectedRange,
                    onSelect = {
                        selectedRange = it
                        periodOffset = 0
                    },
                    useLongLabels = true,
                )
            }

            val loaded = periodData
            if (loaded != null) {
                item(key = "wk_period_nav") {
                    PeriodNavRow(
                        periodLabel = loaded.periodLabel,
                        canAdvanceNext = loaded.canAdvanceNext,
                        onPrev = { periodOffset -= 1 },
                        onNext = { if (periodOffset < 0) periodOffset += 1 },
                        onReset = { periodOffset = 0 },
                    )
                }

                item(key = "wk_hero") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val (heroMain, heroSuffix, heroSub) = when (selectedFilter) {
                            1 -> Triple(
                                TimeSeriesLoader.formatDuration(loaded.totalDurationMinutes),
                                "total",
                                "Across ${loaded.totalSessionsCount} sessions in ${loaded.periodLabel.lowercase()}",
                            )
                            2 -> Triple(
                                String.format(Locale.US, "%.1f", loaded.totalDistanceKm),
                                "km",
                                "Total distance across tracked sessions",
                            )
                            3 -> Triple(
                                String.format(Locale.US, "%,d", loaded.totalCaloriesKcal),
                                "kcal",
                                "Active calories burned in this period",
                            )
                            else -> Triple(
                                "${loaded.exerciseDaysCount} of ${loaded.totalDaysInPeriod}",
                                "exercise days",
                                "You exercised ${loaded.totalSessionsCount} time${if (loaded.totalSessionsCount == 1) "" else "s"} on ${loaded.exerciseDaysCount} day${if (loaded.exerciseDaysCount == 1) "" else "s"}",
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = heroMain,
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Normal,
                                color = ct.textPrimary,
                                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                            )
                            Text(
                                text = heroSuffix,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = ct.textSecondary,
                                modifier = Modifier.padding(bottom = 7.dp),
                            )
                        }
                        Text(heroSub, fontSize = 13.sp, color = ct.textSecondary)
                        snapshot?.strengthDays?.payload?.let { st ->
                            Text(
                                text = "Strength: ${st.strengthDays} of ≥2 days/wk (WHO)",
                                fontSize = 12.sp,
                                color = ct.exerciseTeal,
                            )
                        }
                    }
                }

                if (loaded.dayPills.isNotEmpty()) {
                    item(key = "wk_day_pills") {
                        ExerciseDayPillsRow(pills = loaded.dayPills)
                    }
                }

                item(key = "wk_filters") {
                    FilterChipRow(
                        options = listOf("Exercise days", "Duration", "Distance", "Energy"),
                        selectedIndex = selectedFilter,
                        onSelect = { selectedFilter = it },
                    )
                }

                val grouped = loaded.sessions.groupBy { it.groupLabel }
                if (grouped.isEmpty()) {
                    item(key = "wk_empty") {
                        Surface(shape = RoundedCornerShape(20.dp), color = ct.card, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (!loaded.hasPermission) "Grant Exercise permission in Health Connect." else "No workouts in this period.",
                                fontSize = 13.sp,
                                color = ct.textSecondary,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    grouped.forEach { (groupLabel, list) ->
                        item(key = "wk_group_$groupLabel") {
                            Text(
                                text = groupLabel,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ct.textPrimary,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        items(list, key = { it.recordId }) { session ->
                            GoogleExerciseRow(
                                session = session,
                                selectedFilter = selectedFilter,
                                onClick = { onOpenWorkout(session.recordId) },
                            )
                        }
                    }
                }
            } else {
                // Fallback for previews/tests without TimeSeriesLoader wired
                items(recentWorkouts, key = { it.recordId }) { wk ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(role = Role.Button) { onOpenWorkout(wk.recordId) },
                        shape = RoundedCornerShape(20.dp),
                        color = ct.card,
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(wk.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = ct.textPrimary)
                                Text(wk.subtitle, fontSize = 12.sp, color = ct.textSecondary)
                            }
                            Text(wk.durationLabel, fontSize = 18.sp, fontWeight = FontWeight.Medium, color = ct.textPrimary)
                        }
                    }
                }
            }

            if (plannedWorkouts.isNotEmpty()) {
                item(key = "wk_planned_header") {
                    Text(
                        text = "Planned sessions",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ct.textPrimary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                items(plannedWorkouts, key = { it.recordId }) { p ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = ct.cardSubtle,
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = ct.textPrimary)
                                Text("${p.scheduleLabel} • ${p.blockCount} blocks", fontSize = 12.sp, color = ct.textSecondary)
                            }
                            Text("Planned", fontSize = 12.sp, color = ct.textSecondary)
                        }
                    }
                }
            }
        }
    }

    EvidenceBottomSheetHost(disclosure = activeEvidence, onDismiss = { activeEvidence = null })
}

@Composable
private fun GoogleExerciseRow(
    session: ExerciseSessionCardData,
    selectedFilter: Int,
    onClick: () -> Unit,
) {
    val ct = LocalHealthChartTokens.current
    val (rightMain, rightLabel) = when {
        selectedFilter == 2 && session.distanceKm != null -> String.format(Locale.US, "%.2f", session.distanceKm) to "km"
        selectedFilter == 3 && session.caloriesKcal != null -> String.format(Locale.US, "%,d", session.caloriesKcal) to "kcal"
        session.avgHrBpm != null -> "${session.avgHrBpm}" to "avg bpm"
        session.caloriesKcal != null -> String.format(Locale.US, "%,d", session.caloriesKcal) to "kcal"
        session.srpeAu != null -> String.format(Locale.US, "%,d", session.srpeAu) to "sRPE"
        else -> "" to ""
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = ct.card,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ct.exerciseTealTrack),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = session.title.firstOrNull()?.uppercase() ?: "W",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = ct.exerciseTeal,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(session.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = ct.textPrimary)
                val meta = buildString {
                    append(session.timeLabel)
                    append(" • ")
                    append(session.durationLabel)
                    if (session.hasRoute) append(" • GPS")
                }
                Text(meta, fontSize = 12.sp, color = ct.textSecondary)
            }
            if (rightMain.isNotEmpty()) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = rightMain,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = ct.textPrimary,
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                    )
                    Text(rightLabel, fontSize = 11.sp, color = ct.textSecondary)
                }
            } else {
                Text("›", fontSize = 20.sp, color = ct.textSecondary)
            }
        }
    }
}
