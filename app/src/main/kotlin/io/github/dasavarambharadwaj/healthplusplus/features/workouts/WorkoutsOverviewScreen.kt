package io.github.dasavarambharadwaj.healthplusplus.features.workouts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthRadii
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthColors
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthFocusColors
import io.github.dasavarambharadwaj.healthplusplus.features.explore.MiniBarsCanvas
import io.github.dasavarambharadwaj.healthplusplus.features.insights.CitationFootnotePill
import io.github.dasavarambharadwaj.healthplusplus.features.insights.Epic2InsightSnapshot
import io.github.dasavarambharadwaj.healthplusplus.features.insights.EvidenceBottomSheetHost
import io.github.dasavarambharadwaj.healthplusplus.features.insights.EvidenceDisclosureUi
import io.github.dasavarambharadwaj.healthplusplus.features.insights.payload
import io.github.dasavarambharadwaj.healthplusplus.features.insights.summaryText
import kotlin.math.roundToInt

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
 * `E08` — Workouts, Uncoupled 4-Week Load & Planned Training overview.
 * Zero coupled ACWR injury-risk labels (`INV-3`).
 */
@Composable
fun WorkoutsOverviewScreen(
    snapshot: Epic2InsightSnapshot?,
    recentWorkouts: List<WorkoutListItemUi>,
    plannedWorkouts: List<PlannedWorkoutItemUi>,
    onBack: () -> Unit,
    onOpenWorkout: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHealthColors.current
    val focus = LocalHealthFocusColors.current
    var activeEvidence by remember { mutableStateOf<EvidenceDisclosureUi?>(null) }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("workouts_overview_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = HealthSpacing.CompactHorizontalMargin,
                end = HealthSpacing.CompactHorizontalMargin,
                top = HealthSpacing.Space4,
                bottom = HealthSpacing.Space6,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "wk_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onBack, modifier = Modifier.testTag("workouts_back")) {
                        Text("‹ Explore")
                    }
                    Text(
                        text = "Workouts & Training",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            // Uncoupled 7d vs prior 4w trend card
            item(key = "wk_load_trend") {
                val vol = snapshot?.weeklyVolume
                val payload = vol?.payload
                val bars = snapshot?.recentWeeklyWorkoutMinutes.orEmpty()
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = focus.teal.track,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "WEEKLY VOLUME · UNCOUPLED 4W",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = focus.teal.bright,
                            )
                            if (vol != null) {
                                CitationFootnotePill(
                                    label = "Impellizzeri 2020",
                                    onClick = {
                                        activeEvidence = EvidenceDisclosureUi.fromCitationIds(
                                            title = "Uncoupled Weekly Volume Trend",
                                            ruleId = vol.ruleId.value,
                                            summaryText = vol.summaryText,
                                            citationIds = vol.citationIds,
                                            caveatText = "Descriptive 7d vs prior 4-week avg only. No coupled ACWR injury-risk zone.",
                                        )
                                    },
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column {
                                Text(
                                    text = payload?.let { "${it.current7dMin.roundToInt()} min" } ?: "—",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                )
                                Text(
                                    text = payload?.prior4wAvgMin?.let { "Prior 4w avg: ${it.roundToInt()} min/wk" }
                                        ?: "Building 4-week baseline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = focus.teal.bright,
                                )
                            }
                            if (bars.isNotEmpty()) {
                                MiniBarsCanvas(
                                    values = bars,
                                    activeColor = focus.teal.bright,
                                    modifier = Modifier
                                        .height(44.dp)
                                        .fillMaxWidth(0.45f),
                                )
                            }
                        }
                    }
                }
            }

            // WHO Strength Days (>=2/wk)
            item(key = "wk_strength") {
                val strength = snapshot?.strengthDays
                val days = strength?.payload?.strengthDays ?: 0
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = focus.amber.track,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "STRENGTH DAYS (PAST 7D)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = focus.amber.bright,
                            )
                            Text(
                                text = "$days / 2 target",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (strength != null) {
                            CitationFootnotePill(
                                label = "WHO 2020",
                                onClick = {
                                    activeEvidence = EvidenceDisclosureUi.fromCitationIds(
                                        title = "Strength Training Frequency",
                                        ruleId = strength.ruleId.value,
                                        summaryText = strength.summaryText,
                                        citationIds = strength.citationIds,
                                    )
                                },
                            )
                        }
                    }
                }
            }

            if (plannedWorkouts.isNotEmpty()) {
                item(key = "wk_planned_hdr") {
                    Text(
                        text = "PLANNED SESSIONS (HEALTH CONNECT)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = colors.inkSecondary,
                    )
                }
                items(plannedWorkouts, key = { "planned_${it.recordId}" }) { planned ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(HealthRadii.Medium))
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(HealthRadii.Medium))
                            .padding(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = planned.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                )
                                Text(
                                    text = "${planned.scheduleLabel} · ${planned.blockCount} blocks",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary,
                                )
                            }
                            Text(
                                text = "Planned",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                            )
                        }
                    }
                }
            }

            item(key = "wk_recent_hdr") {
                Text(
                    text = "RECENT WORKOUTS (${recentWorkouts.size})",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = colors.inkSecondary,
                )
            }
            if (recentWorkouts.isEmpty()) {
                item(key = "wk_empty") {
                    Text(
                        text = "No workouts cached yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                    )
                }
            } else {
                items(recentWorkouts, key = { "wk_${it.recordId}" }) { item ->
                    Surface(
                        shape = RoundedCornerShape(HealthRadii.Medium),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onOpenWorkout(item.recordId) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = listOfNotNull(
                                        item.subtitle,
                                        item.srpeLabel,
                                        if (item.hasRoute) "GPS route" else null,
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary,
                                )
                            }
                            Text(
                                text = item.durationLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = focus.teal.bright,
                            )
                        }
                    }
                }
            }
        }
    }

    EvidenceBottomSheetHost(disclosure = activeEvidence, onDismiss = { activeEvidence = null })
}
