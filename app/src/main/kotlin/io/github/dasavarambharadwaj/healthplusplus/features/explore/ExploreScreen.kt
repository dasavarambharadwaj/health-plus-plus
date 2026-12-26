package io.github.dasavarambharadwaj.healthplusplus.features.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.components.StatusPill
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthCategoryPalette
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthRadii
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthColors
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthFocusColors
import io.github.dasavarambharadwaj.healthplusplus.features.charts.SeriesKind
import io.github.dasavarambharadwaj.healthplusplus.features.common.SourceFilterPreference
import io.github.dasavarambharadwaj.healthplusplus.features.insights.DailyScoreItem
import io.github.dasavarambharadwaj.healthplusplus.features.insights.DailyScoresCalculator
import io.github.dasavarambharadwaj.healthplusplus.features.insights.Epic2InsightSnapshot
import io.github.dasavarambharadwaj.healthplusplus.features.insights.payload
import io.github.dasavarambharadwaj.healthplusplus.features.insights.summaryText
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionGroup
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsightEvaluation
import java.util.Locale

private val UNIFORM_METRIC_CARD_HEIGHT = 96.dp

@Composable
private fun paletteForGroup(group: HealthPermissionGroup): HealthCategoryPalette {
    val focus = LocalHealthFocusColors.current
    return when (group) {
        HealthPermissionGroup.ACTIVITY_AND_WORKOUTS -> focus.teal
        HealthPermissionGroup.HEART_AND_RESPIRATORY -> focus.amber
        HealthPermissionGroup.SLEEP_AND_MINDFULNESS -> focus.purple
        HealthPermissionGroup.BODY_COMPOSITION -> focus.blue
        HealthPermissionGroup.VITALS -> focus.blue
        HealthPermissionGroup.NUTRITION_AND_HYDRATION -> focus.teal
        HealthPermissionGroup.CYCLE_TRACKING -> focus.purple
        else -> focus.teal
    }
}

/**
 * Redesigned visual-first `Explore` hub (`E13-REQ-04`–`E13-REQ-07`, `INV-1`–`INV-4`):
 * - 2×2 vibrant Quick Lens Hub (1 click to Sleep, Heart & Recovery, Workouts, Body & Vitals)
 * - No horizontal category filter tabs — all categories scroll cleanly one after another
 * - Today-aggregated metric cards in a uniform-height 2-column grid (empty metrics use the
 *   exact same box size with `—` / `No data`)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    state: ExploreUiState,
    onSelectMetric: (RecordTypeCode) -> Unit,
    onDismissDetail: () -> Unit,
    onRequestPermissions: (Set<String>) -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
    modifier: Modifier = Modifier,
    insightSnapshot: Epic2InsightSnapshot? = null,
    onOpenSleepRecovery: () -> Unit = {},
    onOpenWorkouts: () -> Unit = {},
    onOpenBodyClinical: () -> Unit = {},
    onOpenVitals: () -> Unit = onOpenSleepRecovery,
    onOpenHeartRate: () -> Unit = onOpenSleepRecovery,
    onOpenSleep: () -> Unit = onOpenSleepRecovery,
    onOpenSeries: (SeriesKind) -> Unit = {},
    onOpenRichMetric: ((RecordTypeCode) -> Boolean)? = null,
    availableSources: List<String> = emptyList(),
    sourceFilter: SourceFilterPreference = SourceFilterPreference(),
    onSelectSourceFilter: (SourceFilterPreference) -> Unit = {},
) {
    val colors = LocalHealthColors.current
    val focusColors = LocalHealthFocusColors.current
    val locale = LocalLocale.current.platformLocale
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val trimmedQuery = searchQuery.trim().lowercase(locale)

    val filteredCategories = remember(state.categories, trimmedQuery, locale) {
        if (trimmedQuery.isEmpty()) {
            state.categories
        } else {
            state.categories.mapNotNull { cat ->
                val matchesCat = cat.group.displayTitle.lowercase(locale).contains(trimmedQuery)
                val granted = if (matchesCat) cat.grantedMetrics else cat.grantedMetrics.filter {
                    it.title.lowercase(locale).contains(trimmedQuery)
                }
                val denied = if (matchesCat) cat.deniedMetrics else cat.deniedMetrics.filter {
                    it.title.lowercase(locale).contains(trimmedQuery)
                }
                val unavail = if (matchesCat) cat.unavailableMetrics else cat.unavailableMetrics.filter {
                    it.title.lowercase(locale).contains(trimmedQuery)
                }
                if (granted.isEmpty() && denied.isEmpty() && unavail.isEmpty()) null
                else cat.copy(grantedMetrics = granted, deniedMetrics = denied, unavailableMetrics = unavail)
            }
        }
    }

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var selectedScoreItem by remember { mutableStateOf<DailyScoreItem?>(null) }
    val dailyScores = remember(insightSnapshot) { DailyScoresCalculator.compute(insightSnapshot) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("explore_screen"),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("explore_list"),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 14.dp,
                bottom = HealthSpacing.Space6,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "explore_header") {
                ExploreHeader(state = state)
            }

            item(key = "explore_search_and_source") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search metrics, sleep, heart rate…", fontSize = 14.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(percent = 50),
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            TextButton(onClick = { searchQuery = "" }) {
                                Text("Clear", fontSize = 12.sp)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input"),
                )
            }

            // 2x2 Quick Lens Hub — 1 click to every major deep-dive screen
            if (trimmedQuery.isEmpty() && state.hasPermissionSnapshot) {
                item(key = "explore_quick_hub") {
                    QuickLensHub(
                        insightSnapshot = insightSnapshot,
                        onOpenSleep = onOpenSleep,
                        onOpenHeartRecovery = onOpenSleepRecovery,
                        onOpenWorkouts = onOpenWorkouts,
                        onOpenBodyClinical = onOpenBodyClinical,
                    )
                }

                // Daily Scores in the exact same uniform 96.dp 2-column boxes
                item(key = "explore_scores_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("explore_scores_section"),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(focusColors.purple.bright),
                                )
                                Text(
                                    text = "Daily Scores",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
                        val scoreCards = listOf(
                            dailyScores.readinessScore to focusColors.purple.bright,
                            dailyScores.sleepScore to focusColors.purple.bright,
                            dailyScores.cardioLoad to focusColors.amber.bright,
                            dailyScores.biologicalAge to focusColors.blue.bright,
                        )
                        scoreCards.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                pair.forEach { (item, accent) ->
                                    val hasScore = item.numericScore != null
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (hasScore) {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(UNIFORM_METRIC_CARD_HEIGHT)
                                            .testTag("explore_score_${item.title.lowercase().replace(' ', '_')}")
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable(role = Role.Button) { selectedScoreItem = item },
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 13.dp, vertical = 11.dp),
                                            verticalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = item.title,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 12.sp,
                                                    ),
                                                    color = colors.inkSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Text("›", fontSize = 15.sp, color = colors.inkSecondary)
                                            }
                                            Text(
                                                text = if (hasScore) "${item.scoreText} ${item.scaleLabel}" else "—",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                color = if (hasScore) MaterialTheme.colorScheme.onSurface else colors.inkSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = if (hasScore) item.statusLabel else "No data yet",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                color = if (hasScore) accent else colors.inkSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Epic 12: Rough estimates section rendered ONLY when user explicitly opted in (default OFF)
            val huntEval = insightSnapshot?.huntFitnessAge
            val uthEval = insightSnapshot?.uthVo2MaxRatio
            if (trimmedQuery.isEmpty() && (huntEval != null || (uthEval is InsightEvaluation.Computed))) {
                item(key = "explore_rough_estimates") {
                    Surface(
                        shape = RoundedCornerShape(HealthRadii.Large),
                        color = focusColors.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("explore_rough_estimates_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(focusColors.amber.bright),
                                )
                                Text(
                                    text = "OPT-IN ESTIMATES",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.7.sp,
                                    ),
                                    color = colors.inkSecondary,
                                )
                            }
                            huntEval?.let { ev ->
                                val p = ev.payload
                                Text(
                                    text = if (p != null) {
                                        "Fitness Age: ~${p.fitnessAgeYears} yrs · ${String.format(Locale.US, "%.1f", p.estimatedVo2Peak)} mL/kg/min"
                                    } else {
                                        "Fitness Age: add profile inputs in You"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = ev.summaryText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary,
                                )
                            }
                            if (uthEval is InsightEvaluation.Computed) {
                                Text(
                                    text = "Uth VO₂max ratio: ~${String.format(Locale.US, "%.1f", uthEval.payload.estimatedVo2Max)} mL/kg/min",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = uthEval.summaryText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary,
                                )
                            }
                        }
                    }
                }
            }

            state.errorMessage?.let { message ->
                item(key = "explore_error") {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        modifier = Modifier.testTag("explore_error"),
                    )
                }
            }

            if (!state.isLoading && !state.hasPermissionSnapshot) {
                item(key = "explore_empty_permissions") {
                    EmptyPermissionSnapshotCard(
                        onGrantAccess = {
                            onRequestPermissions(state.allRequestableDeniedPermissions)
                        },
                        grantEnabled = state.allRequestableDeniedPermissions.isNotEmpty(),
                        onOpenSettings = onOpenHealthConnectSettings,
                    )
                }
            } else {
                if (trimmedQuery.isNotEmpty() && filteredCategories.isEmpty()) {
                    item(key = "explore_search_empty") {
                        Text(
                            text = "No metrics match \"$searchQuery\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                } else {
                    items(
                        items = filteredCategories,
                        key = { it.group.name },
                    ) { category ->
                        CategorySection(
                            category = category,
                            onSelectMetric = { type ->
                                val handled = onOpenRichMetric?.invoke(type) == true
                                if (!handled) onSelectMetric(type)
                            },
                            onRequestPermissions = onRequestPermissions,
                            onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                        )
                    }
                }
            }
        }
    }

    val selectedDetail = state.selectedDetail
    if (selectedDetail != null) {
        ModalBottomSheet(
            onDismissRequest = onDismissDetail,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            ExploreDetailSheet(detail = selectedDetail)
        }
    }

    val scoreItem = selectedScoreItem
    if (scoreItem != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedScoreItem = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = HealthRadii.Large, topEnd = HealthRadii.Large),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = scoreItem.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${scoreItem.scoreText} ${scoreItem.scaleLabel} · ${scoreItem.statusLabel}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = scoreItem.breakdown,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary,
                )
                Button(
                    onClick = {
                        selectedScoreItem = null
                        when (scoreItem.title) {
                            "Sleep score" -> onOpenSleep()
                            "Readiness" -> onOpenSleepRecovery()
                            "Cardio load" -> onOpenWorkouts()
                            "Biological age" -> onOpenBodyClinical()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open full view")
                }
            }
        }
    }
}

@Composable
private fun ExploreHeader(state: ExploreUiState) {
    val colors = LocalHealthColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Explore",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("explore_title"),
            )
            if (state.hasPermissionSnapshot) {
                val summary = buildString {
                    append("${state.grantedMetricCount} granted")
                    append(" · ${state.deniedMetricCount} denied")
                    if (state.unavailableMetricCount > 0) {
                        append(" · ${state.unavailableMetricCount} unavailable")
                    }
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    modifier = Modifier.testTag("explore_counts"),
                )
            } else if (!state.isLoading) {
                Text(
                    text = "Metrics grouped by category",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
            }
        }
    }
}

@Composable
private fun QuickLensHub(
    insightSnapshot: Epic2InsightSnapshot?,
    onOpenSleep: () -> Unit,
    onOpenHeartRecovery: () -> Unit,
    onOpenWorkouts: () -> Unit,
    onOpenBodyClinical: () -> Unit,
) {
    val focusColors = LocalHealthFocusColors.current
    val sleepDurMin = insightSnapshot?.latestSleepDurationMinutes
        ?: insightSnapshot?.sleepDuration?.payload?.durationMinutes
    val sleepText = sleepDurMin?.takeIf { it > 0 }?.let {
        val h = (it / 60.0).toInt()
        val m = (it % 60.0).toInt()
        "${h}h ${m}m"
    } ?: "Open ›"

    val hrvLatest = insightSnapshot?.hrvBaseline?.payload?.latestMs
    val rhrLatest = insightSnapshot?.rhrBaseline?.payload?.latestBpm
    val recoveryText = when {
        hrvLatest != null && hrvLatest > 0 -> "${hrvLatest.toInt()} ms HRV"
        rhrLatest != null && rhrLatest > 0 -> "${rhrLatest.toInt()} bpm RHR"
        else -> "Open ›"
    }

    val mvpaMin = insightSnapshot?.mvpaWeekly?.payload?.equivalentMinutes
    val workoutsText = mvpaMin?.takeIf { it > 0 }?.let {
        "${it.toInt()} min / wk"
    } ?: "Open ›"

    val spo2 = insightSnapshot?.spo2Ref?.payload?.latestPct
    val bp = insightSnapshot?.bpRef?.payload
    val bodyText = when {
        bp != null -> "${bp.systolic.toInt()}/${bp.diastolic.toInt()}"
        spo2 != null && spo2 > 0 -> "${spo2.toInt()}% SpO₂"
        else -> "Open ›"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("explore_quick_hub"),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            LensHubCard(
                title = "Sleep",
                value = sleepText,
                subtitle = "Stages & regularity",
                palette = focusColors.purple,
                glyph = "☾",
                onClick = onOpenSleep,
                modifier = Modifier
                    .weight(1f)
                    .testTag("explore_hub_sleep"),
            )
            LensHubCard(
                title = "Recovery",
                value = recoveryText,
                subtitle = "Heart & cardio",
                palette = focusColors.amber,
                glyph = "♡",
                onClick = onOpenHeartRecovery,
                modifier = Modifier
                    .weight(1f)
                    .testTag("explore_hub_recovery"),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            LensHubCard(
                title = "Workouts",
                value = workoutsText,
                subtitle = "Routes & load",
                palette = focusColors.teal,
                glyph = "⚡",
                onClick = onOpenWorkouts,
                modifier = Modifier
                    .weight(1f)
                    .testTag("explore_hub_workouts"),
            )
            LensHubCard(
                title = "Body & Vitals",
                value = bodyText,
                subtitle = "BP, SpO₂ & weight",
                palette = focusColors.blue,
                glyph = "◎",
                onClick = onOpenBodyClinical,
                modifier = Modifier
                    .weight(1f)
                    .testTag("explore_hub_body"),
            )
        }
    }
}

@Composable
private fun LensHubCard(
    title: String,
    value: String,
    subtitle: String,
    palette: HealthCategoryPalette,
    glyph: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.track,
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(palette.iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(glyph, fontSize = 14.sp, color = palette.bright)
                }
                Text("›", fontSize = 18.sp, color = LocalHealthColors.current.inkSecondary)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = LocalHealthColors.current.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EmptyPermissionSnapshotCard(
    onGrantAccess: () -> Unit,
    grantEnabled: Boolean,
    onOpenSettings: () -> Unit,
) {
    val colors = LocalHealthColors.current
    Surface(
        shape = RoundedCornerShape(HealthRadii.Large),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("explore_empty_permissions_card"),
    ) {
        Column(
            modifier = Modifier.padding(HealthSpacing.Space4),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space3),
        ) {
            Text(
                text = "No Health Connect permissions yet",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Grant read access to inspect synced metrics here, or open Health Connect settings to review permissions.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(HealthSpacing.Space2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onGrantAccess,
                    enabled = grantEnabled,
                    modifier = Modifier.testTag("explore_empty_grant_button"),
                ) {
                    Text("Grant access")
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("explore_empty_settings_button"),
                ) {
                    Text("Settings")
                }
            }
        }
    }
}

@Composable
private fun CategorySection(
    category: ExploreCategoryUi,
    onSelectMetric: (RecordTypeCode) -> Unit,
    onRequestPermissions: (Set<String>) -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
) {
    val colors = LocalHealthColors.current
    val palette = paletteForGroup(category.group)
    val pillContainer = if (category.statusLabel == "GRANTED") {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val pillContent = if (category.statusLabel == "GRANTED") {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        colors.inkSecondary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("explore_category_${category.group.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(palette.bright),
                )
                Text(
                    text = category.group.displayTitle,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            StatusPill(
                label = category.statusLabel,
                containerColor = pillContainer,
                contentColor = pillContent,
            )
        }

        if (category.grantedMetrics.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                category.grantedMetrics.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        pair.forEach { metric ->
                            MetricDataCard(
                                metric = metric,
                                accentColor = palette.bright,
                                onClick = { onSelectMetric(metric.typeCode) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (category.deniedMetrics.isNotEmpty()) {
            DeniedPermissionsCard(
                category = category,
                onRequestPermissions = onRequestPermissions,
                onOpenHealthConnectSettings = onOpenHealthConnectSettings,
            )
        }

        if (category.unavailableMetrics.isNotEmpty()) {
            val titles = category.unavailableMetrics.joinToString(", ") { it.title }
            Text(
                text = "Unavailable on this device: $titles. Excluded from permission requests.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .testTag("explore_unavailable_${category.group.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun MetricDataCard(
    metric: ExploreMetricRowUi,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHealthColors.current
    val hasData = metric.hasRecords
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (hasData) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f)
        },
        modifier = modifier
            .height(UNIFORM_METRIC_CARD_HEIGHT)
            .testTag("explore_metric_${metric.typeCode.name.lowercase()}")
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = metric.title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                    ),
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text("›", fontSize = 15.sp, color = colors.inkSecondary)
            }
            Text(
                text = if (hasData) metric.valueText else "—",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (hasData && metric.valueText.length > 11) 14.5.sp else 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                ),
                color = if (hasData) MaterialTheme.colorScheme.onSurface else colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (hasData && metric.isTodayAggregate) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(percent = 50))
                            .background(accentColor.copy(alpha = 0.16f))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "Today",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                        )
                    }
                } else {
                    Text(
                        text = if (hasData) (metric.latestTimestampLabel ?: "Synced") else "No data yet",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun DeniedPermissionsCard(
    category: ExploreCategoryUi,
    onRequestPermissions: (Set<String>) -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
) {
    val colors = LocalHealthColors.current
    val deniedTitles = category.deniedMetrics.joinToString(", ") { it.title }
    Surface(
        shape = RoundedCornerShape(HealthRadii.Medium),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("explore_denied_card_${category.group.name.lowercase()}"),
    ) {
        Column(
            modifier = Modifier.padding(HealthSpacing.Space3),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space2),
        ) {
            Text(
                text = "Access needed: $deniedTitles",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkPrimary,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(HealthSpacing.Space2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onRequestPermissions(category.requestableDeniedPermissions) },
                    enabled = category.requestableDeniedPermissions.isNotEmpty(),
                    modifier = Modifier.testTag("explore_grant_${category.group.name.lowercase()}"),
                ) {
                    Text("Grant access")
                }
                TextButton(
                    onClick = onOpenHealthConnectSettings,
                    modifier = Modifier.testTag("explore_settings_${category.group.name.lowercase()}"),
                ) {
                    Text("Settings")
                }
            }
        }
    }
}

@Composable
private fun ExploreDetailSheet(detail: ExploreMetricDetailUi) {
    val colors = LocalHealthColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("explore_detail_sheet")
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HealthSpacing.CompactHorizontalMargin)
            .padding(bottom = HealthSpacing.Space6),
        verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space3),
    ) {
        Text(
            text = detail.title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = detail.latestValueText,
            style = MaterialTheme.typography.headlineSmall,
            color = if (detail.recordCount > 0) MaterialTheme.colorScheme.primary else colors.inkSecondary,
        )
        val recordWord = if (detail.recordCount == 1) "record" else "records"
        Text(
            text = "Raw Health Connect data · ${detail.recordCount} $recordWord cached",
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkSecondary,
        )

        detail.errorMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
        }

        if (detail.isLoading) {
            Text(
                text = "Loading recent entries…",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
        } else {
            if (detail.provenance.isNotEmpty()) {
                Text(
                    text = "SOURCES",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Column(verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space2)) {
                    detail.provenance.forEach { item ->
                        val countWord = if (item.recordCount == 1) "record" else "records"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                text = item.summaryLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkPrimary,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = HealthSpacing.Space2),
                            )
                            Text(
                                text = "${item.recordCount} $countWord",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                            )
                        }
                    }
                }
            }

            Text(
                text = "RECENT ENTRIES",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.primary,
            )
            if (detail.recentEntries.isEmpty()) {
                Text(
                    text = "No synced records yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    detail.recentEntries.forEachIndexed { index, entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("explore_detail_entry_$index")
                                .padding(vertical = HealthSpacing.Space2),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = entry.valueText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.inkPrimary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = HealthSpacing.Space2),
                                )
                                Text(
                                    text = entry.timestampLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary,
                                )
                            }
                            if (entry.sourceSummary.isNotBlank()) {
                                Text(
                                    text = entry.sourceSummary,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = colors.inkSecondary,
                                )
                            }
                            entry.detailLines.forEach { line ->
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = colors.inkSecondary,
                                )
                            }
                        }
                        if (index < detail.recentEntries.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(colors.borderSubtle.copy(alpha = 0.6f)),
                            )
                        }
                    }
                }
            }
        }
    }
}
