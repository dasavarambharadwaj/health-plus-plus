package io.github.dasavarambharadwaj.healthplusplus.features.today

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthCategoryPalette
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthFocusColors
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthRadii
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthColors
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthFocusColors
import io.github.dasavarambharadwaj.healthplusplus.features.charts.PeriodNavRow
import io.github.dasavarambharadwaj.healthplusplus.features.common.SourceFilterBar
import io.github.dasavarambharadwaj.healthplusplus.features.common.SourceFilterPreference
import io.github.dasavarambharadwaj.healthplusplus.features.insights.DailyScoreItem
import io.github.dasavarambharadwaj.healthplusplus.features.insights.DailyScoresCalculator
import io.github.dasavarambharadwaj.healthplusplus.features.insights.Epic2InsightSnapshot
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Exact pixel-matched 4x6 grid geometry:
//   - metric box small: 1x2 (62dp tall, half width)
//   - metric box large: 3x2 (204dp tall == 62 * 3 + 9 * 2, half width)
//   - page height:      417dp (62 * 6 + 9 * 5, identical across all pages)
private val SMALL_TILE_HEIGHT = 62.dp
private val FOCUS_GRID_GAP = 9.dp
private val LARGE_TILE_HEIGHT = 204.dp
private val FOCUS_PAGE_HEIGHT = 417.dp

private fun categoryFor(key: String): FocusTileCategory = when (key) {
    TodayMetricCatalog.KEY_SLEEP,
    TodayMetricCatalog.KEY_SLEEP_SCORE,
    TodayMetricCatalog.KEY_READINESS,
    -> FocusTileCategory.PURPLE
    TodayMetricCatalog.KEY_INTENSITY,
    TodayMetricCatalog.KEY_CARDIO_LOAD,
    -> FocusTileCategory.AMBER
    TodayMetricCatalog.KEY_STEPS,
    TodayMetricCatalog.KEY_ACTIVE_BURN,
    TodayMetricCatalog.KEY_TOTAL_BURN,
    TodayMetricCatalog.KEY_DISTANCE,
    TodayMetricCatalog.KEY_FLOORS,
    -> FocusTileCategory.TEAL
    TodayMetricCatalog.KEY_HEART_RATE,
    TodayMetricCatalog.KEY_RESTING_HR,
    TodayMetricCatalog.KEY_HRV,
    TodayMetricCatalog.KEY_SPO2,
    TodayMetricCatalog.KEY_SKIN_TEMP,
    -> FocusTileCategory.NEUTRAL
    TodayMetricCatalog.KEY_BIO_AGE -> FocusTileCategory.BLUE
    else -> FocusTileCategory.BLUE
}

private fun HealthFocusColors.paletteFor(category: FocusTileCategory): HealthCategoryPalette? = when (category) {
    FocusTileCategory.TEAL -> teal
    FocusTileCategory.AMBER -> amber
    FocusTileCategory.PURPLE -> purple
    FocusTileCategory.BLUE -> blue
    FocusTileCategory.NEUTRAL -> null
}

/**
 * Approved Google Health M3E `Today` screen (`INV-1`–`INV-4`):
 * - Fixed **4x6 grid** (`417dp` height) on every page — Page 1, Page 2, Page 3+
 * - Unlimited **`metric box large`** (`3x2`) and **`metric box small`** (`1x2`) placements
 * - Full-screen **drag-and-drop `Edit focus`** editor across the 4x6 grid and between pages
 * - **Pull-to-refresh** (drag top-to-bottom) replaces the old `Sync` button
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    state: TodayUiState,
    onToggleEdit: () -> Unit,
    onTogglePinned: (String) -> Unit,
    onOpenWorkoutDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    onToggleFocusBox: (id: String, kind: FocusBoxKind, metricKey: String, preferredPage: Int) -> Unit = { _, kind, key, _ ->
        if (kind == FocusBoxKind.SMALL) onTogglePinned(key)
    },
    onRemoveFocusBox: (id: String) -> Unit = {},
    onMoveFocusBox: (id: String, targetPage: Int, targetRow: Int, targetCol: Int) -> Unit = { _, _, _, _ -> },
    onReplaceFocusLayout: (List<FocusBoxPlacement>) -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onSelectDate: (String) -> Unit = {},
    onBackToToday: () -> Unit = {},
    onOpenExplore: () -> Unit = {},
    onOpenSources: () -> Unit = {},
    onOpenMetricRoute: ((TodayMetricValue) -> Boolean)? = null,
    onOpenTrackRow: ((TodayTrackRow) -> Unit)? = null,
    insightSnapshot: Epic2InsightSnapshot? = null,
    onOpenSleep: () -> Unit = {},
    onOpenSleepRecovery: () -> Unit = {},
    onOpenWorkouts: () -> Unit = {},
    availableSources: List<String> = emptyList(),
    sourceFilter: SourceFilterPreference = SourceFilterPreference(),
    onSelectSourceFilter: (SourceFilterPreference) -> Unit = {},
    trackFocusToken: Int = 0,
    onTrackFocusHandled: (Int) -> Unit = {},
) {
    val focusColors = LocalHealthFocusColors.current
    val colors = LocalHealthColors.current
    val listState = rememberLazyListState()
    val trackFocusRequester = remember { FocusRequester() }
    var selectedMetricKey by remember { mutableStateOf<String?>(null) }
    var selectedScoreItem by remember { mutableStateOf<DailyScoreItem?>(null) }
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    val layout = state.focusLayout
    val metricsByKey = remember(state.metricsByKey, state.pages) {
        if (state.metricsByKey.isNotEmpty()) state.metricsByKey else state.pages.flatten().associateBy { it.key }
    }
    val totalPages = remember(layout) { FocusGridCatalog.pageCount(layout) }
    val dailyScores = remember(insightSnapshot) { DailyScoresCalculator.compute(insightSnapshot) }
    val scoreItemsByKey = remember(dailyScores) {
        mapOf(
            TodayMetricCatalog.KEY_READINESS to dailyScores.readinessScore,
            TodayMetricCatalog.KEY_SLEEP_SCORE to dailyScores.sleepScore,
            TodayMetricCatalog.KEY_CARDIO_LOAD to dailyScores.cardioLoad,
            TodayMetricCatalog.KEY_BIO_AGE to dailyScores.biologicalAge,
        )
    }
    val enrichedMetricsByKey = remember(metricsByKey, dailyScores, scoreItemsByKey) {
        val base = metricsByKey.toMutableMap()
        val sleepBase = base[TodayMetricCatalog.KEY_SLEEP]
        if (sleepBase != null && dailyScores.sleepScore.numericScore != null) {
            val scorePrefix = "Score ${dailyScores.sleepScore.scoreText}"
            val nextSub = if (!sleepBase.secondaryText.isNullOrBlank()) {
                "$scorePrefix · ${sleepBase.secondaryText}"
            } else {
                scorePrefix
            }
            base[TodayMetricCatalog.KEY_SLEEP] = sleepBase.copy(secondaryText = nextSub)
        }
        TodayMetricCatalog.scoreDefinitions.forEach { def ->
            val item = scoreItemsByKey[def.key] ?: return@forEach
            val available = item.numericScore != null
            base[def.key] = TodayMetricValue(
                definition = def,
                primaryText = if (available) item.scoreText else null,
                secondaryText = if (available) item.scaleLabel else null,
                dataState = if (available) TodayMetricDataState.AVAILABLE else TodayMetricDataState.MISSING_DATA,
                statusMessage = item.statusLabel,
                detailLines = listOf(item.breakdown),
            )
        }
        base.toMap()
    }
    val selectedMetric = selectedMetricKey?.let { enrichedMetricsByKey[it] }
    var expandedTrackRowId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(trackFocusToken) {
        if (trackFocusToken > 0) {
            listState.animateScrollToItem(index = 1)
            try {
                trackFocusRequester.requestFocus()
            } catch (_: IllegalStateException) {
                // Best-effort focus only.
            }
            onTrackFocusHandled(trackFocusToken)
        }
    }

    if (state.isEditing) {
        EditFocusScreen(
            state = state,
            layout = layout,
            metricsByKey = enrichedMetricsByKey,
            onToggleFocusBox = onToggleFocusBox,
            onRemoveFocusBox = onRemoveFocusBox,
            onReplaceFocusLayout = onReplaceFocusLayout,
            onClose = onToggleEdit,
            modifier = modifier,
        )
        return
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(focusColors.background)
            .testTag("today_pull_refresh"),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("today_screen"),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 10.dp,
                bottom = HealthSpacing.Space5,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "today_top") {
                Column(
                    modifier = Modifier.testTag("today_list_top"),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatusSyncRow(dateLabel = state.dateLabel, focusColors = focusColors)
                    TodayHeader(
                        boxCount = layout.size,
                        focusColors = focusColors,
                        onToggleEdit = onToggleEdit,
                    )
                    PeriodNavRow(
                        periodLabel = if (state.isViewingToday) "Today · ${state.dateLabel}" else state.dateLabel,
                        canAdvanceNext = !state.isViewingToday,
                        onPrev = {
                            val prev = runCatching { java.time.LocalDate.parse(state.selectedDateIso).minusDays(1).toString() }.getOrNull()
                            if (prev != null) onSelectDate(prev)
                        },
                        onNext = {
                            val next = runCatching { java.time.LocalDate.parse(state.selectedDateIso).plusDays(1).toString() }.getOrNull()
                            if (next != null) onSelectDate(next)
                        },
                        onReset = onBackToToday,
                    )
                    FixedFocusPager(
                        layout = layout,
                        totalPages = totalPages,
                        metricsByKey = enrichedMetricsByKey,
                        focusColors = focusColors,
                        onMetricClick = { metric ->
                            val scoreItem = scoreItemsByKey[metric.key]
                            if (scoreItem != null) {
                                selectedScoreItem = scoreItem
                            } else {
                                val handled = onOpenMetricRoute?.invoke(metric) == true
                                if (!handled) selectedMetricKey = metric.key
                            }
                        },
                    )
                    ReadOnlyQuickRow(
                        focusColors = focusColors,
                        onExplore = onOpenExplore,
                        onSources = onOpenSources,
                    )
                }
            }
            item(key = "today_track") {
                val loggedCount = state.trackRows.count { it.style == TodayTrackRowStyle.RECORDED }
                val upcomingCount = state.trackRows.count { it.style == TodayTrackRowStyle.PLANNED }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(trackFocusRequester)
                        .focusable()
                        .testTag("today_track"),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "TODAY'S TRACK",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                            ),
                            color = colors.inkSecondary,
                            modifier = Modifier.testTag("today_track_header"),
                        )
                        if (state.trackRows.isNotEmpty()) {
                            Text(
                                text = "$loggedCount logged · $upcomingCount upcoming",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = colors.inkSecondary,
                                modifier = Modifier.testTag("today_track_tally"),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(HealthRadii.Large),
                        color = focusColors.surface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (state.errorMessage != null) {
                                Text(
                                    text = state.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary,
                                )
                            }
                            if (state.trackRows.isEmpty()) {
                                Text(
                                    text = "No records yet today. Synced Health Connect records and local routine targets will appear here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary,
                                    modifier = Modifier.testTag("today_track_empty"),
                                )
                            } else {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    state.trackRows.forEachIndexed { index, row ->
                                        TrackRowView(
                                            row = row,
                                            previous = state.trackRows.getOrNull(index - 1),
                                            next = state.trackRows.getOrNull(index + 1),
                                            isExpanded = expandedTrackRowId == row.id,
                                            focusColors = focusColors,
                                            onClick = {
                                                if (onOpenTrackRow != null) {
                                                    onOpenTrackRow(row)
                                                } else if (row.canOpenWorkoutDetail && row.recordId != null) {
                                                    onOpenWorkoutDetail(row.recordId)
                                                } else {
                                                    expandedTrackRowId = if (expandedTrackRowId == row.id) null else row.id
                                                }
                                            },
                                            onOpenWorkoutDetail = { recordId ->
                                                expandedTrackRowId = null
                                                onOpenWorkoutDetail(recordId)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedMetric != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedMetricKey = null },
            sheetState = sheetState,
            containerColor = focusColors.surface,
            shape = RoundedCornerShape(topStart = HealthRadii.Large, topEnd = HealthRadii.Large),
        ) {
            MetricDetailSheet(metric = selectedMetric)
        }
    }

    val scoreForSheet = selectedScoreItem
    if (scoreForSheet != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedScoreItem = null },
            containerColor = focusColors.surface,
            shape = RoundedCornerShape(topStart = HealthRadii.Large, topEnd = HealthRadii.Large),
        ) {
            ScoreAlgorithmSheet(
                item = scoreForSheet,
                onOpenDetail = {
                    selectedScoreItem = null
                    when (scoreForSheet.title) {
                        "Sleep score" -> onOpenSleep()
                        "Readiness" -> onOpenSleepRecovery()
                        "Cardio load" -> onOpenWorkouts()
                        "Biological age" -> onOpenSources()
                    }
                },
            )
        }
    }
}

@Composable
private fun OverviewScoreBoxesGrid(
    scores: io.github.dasavarambharadwaj.healthplusplus.features.insights.DailyScoresSnapshot,
    focusColors: HealthFocusColors,
    onScoreClick: (DailyScoreItem) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_scores_strip"),
        verticalArrangement = Arrangement.spacedBy(FOCUS_GRID_GAP),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FOCUS_GRID_GAP),
        ) {
            OverviewScoreBox(
                item = scores.readinessScore,
                focusColors = focusColors,
                testTag = "today_score_readiness",
                onClick = { onScoreClick(scores.readinessScore) },
                modifier = Modifier.weight(1f),
            )
            OverviewScoreBox(
                item = scores.cardioLoad,
                focusColors = focusColors,
                testTag = "today_score_cardio",
                onClick = { onScoreClick(scores.cardioLoad) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(FOCUS_GRID_GAP),
        ) {
            OverviewScoreBox(
                item = scores.biologicalAge,
                focusColors = focusColors,
                testTag = "today_score_bio_age",
                onClick = { onScoreClick(scores.biologicalAge) },
                modifier = Modifier.weight(1f),
            )
            OverviewScoreBox(
                item = scores.sleepScore,
                focusColors = focusColors,
                testTag = "today_score_sleep",
                onClick = { onScoreClick(scores.sleepScore) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun OverviewScoreBox(
    item: DailyScoreItem,
    focusColors: HealthFocusColors,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHealthColors.current
    val hasValue = item.numericScore != null
    Surface(
        modifier = modifier
            .height(SMALL_TILE_HEIGHT)
            .clip(RoundedCornerShape(HealthRadii.Large))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(HealthRadii.Large),
        color = if (hasValue) focusColors.surface else focusColors.surfaceEmpty,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(focusColors.purple.iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = when (item.title) {
                        "Readiness" -> "⚡"
                        "Cardio load" -> "♡"
                        "Biological age" -> "◎"
                        else -> "☾"
                    },
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = item.scoreText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = item.scaleLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = colors.inkSecondary,
                        modifier = Modifier.padding(bottom = 1.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreAlgorithmSheet(
    item: DailyScoreItem,
    onOpenDetail: () -> Unit,
) {
    val colors = LocalHealthColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .testTag("score_algorithm_sheet"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = item.scoreText,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "${item.scaleLabel} · ${item.statusLabel}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "HOW IT IS CALCULATED",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = item.breakdown,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = when (item.title) {
                        "Sleep score" -> "Formula weights: 45% duration (7–9h target), 25% efficiency, 20% deep+REM share, 10% timing regularity. Weights re-normalize automatically when optional inputs are missing."
                        "Readiness" -> "Formula weights: 35% sleep score, 30% HRV vs. baseline, 25% resting HR vs. baseline, 10% breathing rate vs. baseline. Calculated purely on-device."
                        "Cardio load" -> "0–21 daily strain index: active kcal ÷ 120 (max 9) + steps ÷ 2,500 (max 6) + daily avg MVPA min ÷ 10 (max 6)."
                        "Biological age" -> "Uses the published HUNT Fitness Age equation (Nes et al., 2011) from your on-device profile + Health Connect resting HR. Rough population estimate, not clinical/cellular age."
                        else -> ""
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
            }
        }
        Button(
            onClick = onOpenDetail,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = when (item.title) {
                    "Biological age" -> "Configure profile in You"
                    else -> "Open full view"
                },
            )
        }
    }
}

@Composable
private fun TodayScoresStrip(
    sleepScore: DailyScoreItem,
    readinessScore: DailyScoreItem,
    cardioLoad: DailyScoreItem,
    focusColors: HealthFocusColors,
    onOpenSleep: () -> Unit,
    onOpenReadiness: () -> Unit,
    onOpenCardio: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_scores_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ScoreCardTile(
            item = sleepScore,
            focusColors = focusColors,
            onClick = onOpenSleep,
            testTag = "today_score_sleep",
            modifier = Modifier.weight(1f),
        )
        ScoreCardTile(
            item = readinessScore,
            focusColors = focusColors,
            onClick = onOpenReadiness,
            testTag = "today_score_readiness",
            modifier = Modifier.weight(1f),
        )
        ScoreCardTile(
            item = cardioLoad,
            focusColors = focusColors,
            onClick = onOpenCardio,
            testTag = "today_score_cardio",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ScoreCardTile(
    item: DailyScoreItem,
    focusColors: HealthFocusColors,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHealthColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(HealthRadii.Large))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(HealthRadii.Large),
        color = focusColors.surface,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.scoreText,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = item.scaleLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
            Text(
                text = item.statusLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DateRibbonStrip(
    items: List<TodayDateRibbonItem>,
    focusColors: HealthFocusColors,
    onSelectDate: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_date_ribbon"),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        items.forEach { item ->
            val bg = if (item.isSelected) focusColors.editPillBg else focusColors.surface
            val fg = if (item.isSelected) focusColors.editPillInk else LocalHealthColors.current.inkSecondary
            Box(
                modifier = Modifier
                    .weight(1f)
                    .testTag("today_date_pill_${item.localDateIso}")
                    .clip(RoundedCornerShape(percent = 50))
                    .background(bg)
                    .clickable(role = Role.Button) { onSelectDate(item.localDateIso) }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${item.dayInitial} ${item.dayOfMonth}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (item.isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        ),
                        color = fg,
                        maxLines = 1,
                    )
                    if (item.hasCachedData && !item.isSelected) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoricalDayBanner(
    dateLabel: String,
    focusColors: HealthFocusColors,
    onBackToToday: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_historical_banner")
            .clip(RoundedCornerShape(14.dp))
            .background(focusColors.surface)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Viewing $dateLabel",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(percent = 50))
                .background(focusColors.editPillBg)
                .clickable(role = Role.Button, onClick = onBackToToday)
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .testTag("today_back_to_today"),
        ) {
            Text(
                text = "Back to Today",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = focusColors.editPillInk,
            )
        }
    }
}

@Composable
private fun StatusSyncRow(
    dateLabel: String,
    focusColors: HealthFocusColors,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(percent = 50))
                .background(focusColors.surface)
                .padding(horizontal = 11.dp, vertical = 5.dp),
        ) {
            Text(
                text = "On device",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        if (dateLabel.isNotBlank()) {
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = LocalHealthColors.current.inkSecondary,
                modifier = Modifier.testTag("today_date_label"),
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(focusColors.editPillBg)
                .border(2.dp, focusColors.addBadgeBg, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "H+",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = focusColors.editPillInk,
            )
        }
    }
}

@Composable
private fun TodayHeader(
    boxCount: Int,
    focusColors: HealthFocusColors,
    onToggleEdit: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Overview",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 24.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag("today_title"),
        )
        Box(
            modifier = Modifier
                .testTag("today_edit_button")
                .clip(RoundedCornerShape(percent = 50))
                .background(focusColors.editPillBg)
                .clickable(role = Role.Button, onClick = onToggleEdit)
                .padding(horizontal = 14.dp, vertical = 7.dp),
        ) {
            Text(
                text = "Edit ($boxCount)",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = focusColors.editPillInk,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FixedFocusPager(
    layout: List<FocusBoxPlacement>,
    totalPages: Int,
    metricsByKey: Map<String, TodayMetricValue>,
    focusColors: HealthFocusColors,
    onMetricClick: (TodayMetricValue) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { totalPages })

    LaunchedEffect(totalPages) {
        if (totalPages > 0 && pagerState.currentPage >= totalPages) {
            pagerState.scrollToPage(totalPages - 1)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(FOCUS_PAGE_HEIGHT)
                .testTag("today_pager"),
            pageSpacing = FOCUS_GRID_GAP,
        ) { pageIndex ->
            val pageBoxes = remember(layout, pageIndex) {
                layout.filter { it.page == pageIndex }
            }
            FixedFocusGridPage(
                pageIndex = pageIndex,
                boxes = pageBoxes,
                metricsByKey = metricsByKey,
                focusColors = focusColors,
                onMetricClick = onMetricClick,
            )
        }

        // Animated M3 Expressive pill dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(totalPages) { index ->
                val active = pagerState.currentPage == index
                val dotWidth by animateDpAsState(
                    targetValue = if (active) 20.dp else 7.dp,
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                    label = "focus_dot_width",
                )
                Box(
                    modifier = Modifier
                        .testTag("today_page_dot_$index")
                        .semantics { contentDescription = "Page ${index + 1}" }
                        .clip(RoundedCornerShape(percent = 50))
                        .clickable(role = Role.Button) {
                            scope.launch { pagerState.scrollToPage(index) }
                        }
                        .padding(horizontal = 3.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = dotWidth, height = 7.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(
                                if (active) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    LocalHealthColors.current.inkSecondary.copy(alpha = 0.5f)
                                },
                            ),
                    )
                }
            }
        }
    }
}

/**
 * Renders one fixed 4x6 grid page (`417dp` exact height) placing every `metric box small` (1x2)
 * and `metric box large` (3x2) at its exact `(row, col)` coordinate, with empty placeholders
 * filling every unoccupied cell.
 */
@Composable
private fun FixedFocusGridPage(
    pageIndex: Int,
    boxes: List<FocusBoxPlacement>,
    metricsByKey: Map<String, TodayMetricValue>,
    focusColors: HealthFocusColors,
    onMetricClick: (TodayMetricValue) -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(FOCUS_PAGE_HEIGHT)
            .testTag("today_grid_page_$pageIndex"),
    ) {
        val gap = FOCUS_GRID_GAP
        val colWidth = (maxWidth - gap) / 2f

        // Empty 4x6 placeholders behind placed boxes
        for (r in 0 until FocusGridCatalog.GRID_ROWS) {
            for (c in listOf(0, FocusGridCatalog.COL_STEP)) {
                val occupied = boxes.any { it.occupies(r, c) }
                if (!occupied) {
                    val slotIdx = r * 2 + (c / FocusGridCatalog.COL_STEP)
                    val x = if (c == 0) 0.dp else colWidth + gap
                    val y = (SMALL_TILE_HEIGHT + gap) * r
                    Box(
                        modifier = Modifier
                            .offset(x = x, y = y)
                            .size(width = colWidth, height = SMALL_TILE_HEIGHT)
                            .testTag("today_empty_slot_${pageIndex}_$slotIdx")
                            .clip(RoundedCornerShape(HealthRadii.Small))
                            .background(focusColors.surfaceEmpty),
                    )
                }
            }
        }

        // Placed metric boxes (small 1x2 and large 3x2)
        for (box in boxes) {
            val x = if (box.col == 0) 0.dp else colWidth + gap
            val y = (SMALL_TILE_HEIGHT + gap) * box.row
            val h = if (box.kind == FocusBoxKind.LARGE) LARGE_TILE_HEIGHT else SMALL_TILE_HEIGHT
            val metric = metricsByKey[box.metricKey]
            Box(
                modifier = Modifier
                    .offset(x = x, y = y)
                    .size(width = colWidth, height = h),
            ) {
                if (box.kind == FocusBoxKind.LARGE) {
                    val spec = FocusGridCatalog.largeSpec(box.id)
                    if (spec != null) {
                        LargeFocusCard(
                            spec = spec,
                            metric = metric,
                            focusColors = focusColors,
                            testTag = "today_large_${box.id}",
                            onClick = { metric?.let(onMetricClick) },
                        )
                    }
                } else if (metric != null) {
                    SmallFocusTile(
                        metric = metric,
                        focusColors = focusColors,
                        testTag = "today_slot_${metric.key}",
                        onClick = { onMetricClick(metric) },
                    )
                }
            }
        }
    }
}

/**
 * Exact Google Health **`metric box small`** (`1×2`): `62dp` tall, `18dp` radius, inline
 * horizontal progress fill for additive goals, pill/circle/starburst icon badge, raw HC value.
 */
@Composable
private fun SmallFocusTile(
    metric: TodayMetricValue,
    focusColors: HealthFocusColors,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val category = categoryFor(metric.key)
    val palette = focusColors.paletteFor(category)
    val hasFill = palette != null && metric.isAvailable && metric.kind == TodayMetricKind.GOAL_RING
    val fraction = if (hasFill) (metric.goalFraction ?: 0f).coerceIn(0f, 1f) else if (palette != null && metric.isAvailable) 1f else 0f
    val trackBg = when {
        !metric.isAvailable -> focusColors.surface
        palette != null -> palette.track
        else -> focusColors.surface
    }
    val labelColor = if (palette != null && metric.isAvailable) {
        focusColors.labelOnFilled
    } else {
        LocalHealthColors.current.inkSecondary
    }
    val valueColor = if (palette != null && metric.isAvailable) {
        focusColors.valueOnFilled
    } else if (metric.isAvailable) {
        MaterialTheme.colorScheme.onBackground
    } else {
        LocalHealthColors.current.inkSecondary
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(SMALL_TILE_HEIGHT)
            .testTag(testTag)
            .clip(RoundedCornerShape(HealthRadii.Small))
            .background(trackBg)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        if (palette != null && metric.isAvailable && fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .background(palette.fill),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            MetricIconBadge(
                metricKey = metric.key,
                palette = palette,
                isAvailable = metric.isAvailable,
                focusColors = focusColors,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = metric.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val valueText = when {
                    !metric.isAvailable -> TodayMetricValue.MISSING_VALUE
                    metric.kind == TodayMetricKind.PURE_NUMBER && !metric.secondaryText.isNullOrBlank() ->
                        "${metric.displayPrimaryText} ${metric.secondaryText}"
                    else -> metric.displayPrimaryText
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = if (valueText.length > 8) 14.5.sp else 17.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = when {
                    !metric.isAvailable -> "No data"
                    metric.isLatestFallback && !metric.fallbackDateLabel.isNullOrBlank() -> metric.fallbackDateLabel
                    metric.kind == TodayMetricKind.PAIR -> metric.secondaryText?.takeIf { it.isNotBlank() }
                    else -> null
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = labelColor.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricIconBadge(
    metricKey: String,
    palette: HealthCategoryPalette?,
    isAvailable: Boolean,
    focusColors: HealthFocusColors,
) {
    val isSteps = metricKey == TodayMetricCatalog.KEY_STEPS
    val isIntensity = metricKey == TodayMetricCatalog.KEY_INTENSITY
    val bgColor = when {
        !isAvailable -> focusColors.neutralIconBg
        palette != null -> palette.iconBg
        else -> focusColors.neutralIconBg
    }
    val fgColor = when {
        !isAvailable -> LocalHealthColors.current.inkSecondary
        palette != null -> palette.bright
        metricKey == TodayMetricCatalog.KEY_HEART_RATE -> focusColors.blueIcon
        else -> focusColors.greenIcon
    }

    Box(
        modifier = Modifier
            .size(width = if (isSteps) 28.dp else 34.dp, height = if (isSteps) 38.dp else 34.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(if (isIntensity && isAvailable) Color.Transparent else bgColor),
        contentAlignment = Alignment.Center,
    ) {
        val burstFill = MaterialTheme.colorScheme.primary
        val burstIcon = MaterialTheme.colorScheme.onPrimary
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (isIntensity && isAvailable) {
                drawBurstShape(color = burstFill)
                drawMetricGlyph(metricKey, color = burstIcon, cutoutColor = bgColor)
            } else {
                drawMetricGlyph(metricKey, color = fgColor, cutoutColor = bgColor)
            }
        }
    }
}

private fun DrawScope.drawBurstShape(color: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val outer = size.minDimension / 2f
    val inner = outer * 0.78f
    val spikes = 10
    val path = Path()
    for (i in 0 until spikes * 2) {
        val angle = (i * PI / spikes).toFloat() - (PI / 2f).toFloat()
        val r = if (i % 2 == 0) outer else inner
        val x = cx + cos(angle) * r
        val y = cy + sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}

private fun DrawScope.drawMetricGlyph(metricKey: String, color: Color, cutoutColor: Color = Color.Transparent) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val s = size.minDimension
    val stroke = Stroke(width = s * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (metricKey) {
        TodayMetricCatalog.KEY_STEPS -> {
            drawOval(color, topLeft = Offset(cx - s * 0.22f, cy - s * 0.30f), size = Size(s * 0.24f, s * 0.36f))
            drawOval(color, topLeft = Offset(cx + s * 0.02f, cy - s * 0.04f), size = Size(s * 0.22f, s * 0.32f))
        }
        TodayMetricCatalog.KEY_SLEEP -> {
            drawCircle(color = color, radius = s * 0.26f, center = Offset(cx, cy))
            drawCircle(
                color = cutoutColor,
                radius = s * 0.22f,
                center = Offset(cx + s * 0.11f, cy - s * 0.08f),
            )
        }
        TodayMetricCatalog.KEY_INTENSITY,
        TodayMetricCatalog.KEY_READINESS,
        -> {
            val bolt = Path().apply {
                moveTo(cx + s * 0.04f, cy - s * 0.24f)
                lineTo(cx - s * 0.12f, cy + s * 0.02f)
                lineTo(cx + s * 0.02f, cy + s * 0.02f)
                lineTo(cx - s * 0.05f, cy + s * 0.24f)
                lineTo(cx + s * 0.13f, cy - s * 0.03f)
                lineTo(cx - s * 0.01f, cy - s * 0.03f)
                close()
            }
            drawPath(bolt, color = color)
        }
        TodayMetricCatalog.KEY_SLEEP_SCORE -> {
            drawCircle(color = color, radius = s * 0.26f, center = Offset(cx, cy))
            drawCircle(
                color = cutoutColor,
                radius = s * 0.20f,
                center = Offset(cx + s * 0.12f, cy - s * 0.07f),
            )
            drawCircle(color = color, radius = s * 0.06f, center = Offset(cx + s * 0.20f, cy - s * 0.20f))
        }
        TodayMetricCatalog.KEY_CARDIO_LOAD -> {
            val wave = Path().apply {
                moveTo(cx - s * 0.28f, cy + s * 0.02f)
                lineTo(cx - s * 0.12f, cy + s * 0.02f)
                lineTo(cx - s * 0.03f, cy - s * 0.20f)
                lineTo(cx + s * 0.08f, cy + s * 0.20f)
                lineTo(cx + s * 0.16f, cy + s * 0.02f)
                lineTo(cx + s * 0.28f, cy + s * 0.02f)
            }
            drawPath(wave, color = color, style = stroke)
        }
        TodayMetricCatalog.KEY_BIO_AGE -> {
            drawCircle(color = color, radius = s * 0.25f, center = Offset(cx, cy), style = stroke)
            drawCircle(color = color, radius = s * 0.09f, center = Offset(cx, cy))
        }
        TodayMetricCatalog.KEY_ACTIVE_BURN,
        TodayMetricCatalog.KEY_TOTAL_BURN,
        -> {
            val flame = Path().apply {
                moveTo(cx, cy - s * 0.26f)
                quadraticTo(cx + s * 0.26f, cy + s * 0.02f, cx + s * 0.16f, cy + s * 0.22f)
                quadraticTo(cx, cy + s * 0.30f, cx - s * 0.16f, cy + s * 0.22f)
                quadraticTo(cx - s * 0.26f, cy + s * 0.02f, cx, cy - s * 0.26f)
                close()
            }
            drawPath(flame, color = color)
        }
        TodayMetricCatalog.KEY_HEART_RATE,
        TodayMetricCatalog.KEY_RESTING_HR,
        -> {
            val heart = Path().apply {
                moveTo(cx, cy + s * 0.22f)
                cubicTo(cx - s * 0.30f, cy + s * 0.02f, cx - s * 0.24f, cy - s * 0.26f, cx, cy - s * 0.08f)
                cubicTo(cx + s * 0.24f, cy - s * 0.26f, cx + s * 0.30f, cy + s * 0.02f, cx, cy + s * 0.22f)
                close()
            }
            drawPath(heart, color = color)
        }
        TodayMetricCatalog.KEY_HRV -> {
            val wave = Path().apply {
                moveTo(cx - s * 0.28f, cy)
                lineTo(cx - s * 0.12f, cy)
                lineTo(cx - s * 0.04f, cy - s * 0.22f)
                lineTo(cx + s * 0.06f, cy + s * 0.22f)
                lineTo(cx + s * 0.14f, cy)
                lineTo(cx + s * 0.28f, cy)
            }
            drawPath(wave, color = color, style = stroke)
        }
        TodayMetricCatalog.KEY_DISTANCE -> {
            drawCircle(color, radius = s * 0.18f, center = Offset(cx, cy - s * 0.06f), style = stroke)
            drawCircle(color, radius = s * 0.06f, center = Offset(cx, cy - s * 0.06f))
            drawLine(color, Offset(cx, cy + s * 0.12f), Offset(cx, cy + s * 0.26f), strokeWidth = s * 0.09f, cap = StrokeCap.Round)
        }
        TodayMetricCatalog.KEY_FLOORS -> {
            val stairs = Path().apply {
                moveTo(cx - s * 0.24f, cy + s * 0.20f)
                lineTo(cx - s * 0.08f, cy + s * 0.20f)
                lineTo(cx - s * 0.08f, cy + s * 0.04f)
                lineTo(cx + s * 0.08f, cy + s * 0.04f)
                lineTo(cx + s * 0.08f, cy - s * 0.12f)
                lineTo(cx + s * 0.24f, cy - s * 0.12f)
            }
            drawPath(stairs, color = color, style = stroke)
        }
        TodayMetricCatalog.KEY_SPO2 -> {
            val drop = Path().apply {
                moveTo(cx, cy - s * 0.26f)
                quadraticTo(cx + s * 0.26f, cy + s * 0.08f, cx, cy + s * 0.24f)
                quadraticTo(cx - s * 0.26f, cy + s * 0.08f, cx, cy - s * 0.26f)
                close()
            }
            drawPath(drop, color = color)
        }
        else -> {
            drawRoundRect(
                color = color,
                topLeft = Offset(cx - s * 0.09f, cy - s * 0.24f),
                size = Size(s * 0.18f, s * 0.36f),
                cornerRadius = CornerRadius(s * 0.09f),
                style = stroke,
            )
            drawCircle(color, radius = s * 0.13f, center = Offset(cx, cy + s * 0.15f))
        }
    }
}

/**
 * Exact Google Health **`metric box large`** (`3×2`): `204dp` tall (`3 × 62dp + 2 × 9dp`).
 * Supports `BARS` and `RING` variants using strictly raw cached Health Connect data (`INV-3`).
 */
@Composable
private fun LargeFocusCard(
    spec: LargeBoxSpec,
    metric: TodayMetricValue?,
    focusColors: HealthFocusColors,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = focusColors.paletteFor(spec.category) ?: focusColors.teal
    val isAvailable = metric != null && metric.isAvailable
    val fraction = (metric?.goalFraction ?: 0f).coerceAtLeast(0f)

    if (spec.style == LargeBoxStyle.RING) {
        val percentText = metric?.goalPercentText ?: TodayMetricValue.MISSING_VALUE
        val targetLabel = metric?.targetValue?.let { "of ${formatTargetCompact(it)}" } ?: spec.footLabel
        val overflowPct = if (fraction > 1f) "+${((fraction - 1f) * 100f).roundToInt()}%" else null
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(LARGE_TILE_HEIGHT)
                .testTag(testTag)
                .clip(RoundedCornerShape(HealthRadii.Large))
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(182.dp)) {
                val strokeWidth = 22.dp.toPx()
                val radius = (size.minDimension - strokeWidth) / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = palette.track,
                    radius = radius - strokeWidth * 0.15f,
                )
                drawCircle(
                    color = palette.track,
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokeWidth),
                )
                val sweep = 360f * fraction.coerceIn(0f, 1f)
                if (sweep > 0f && isAvailable) {
                    drawArc(
                        color = palette.bright,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2f, radius * 2f),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
            }
            if (overflowPct != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = 4.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(palette.bright)
                        .border(2.dp, focusColors.background, RoundedCornerShape(percent = 50))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = overflowPct,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                )
                val ringValue = if (spec.metricKey == TodayMetricCatalog.KEY_STEPS && isAvailable) {
                    metric.displayPrimaryText
                } else {
                    percentText
                }
                Text(
                    text = ringValue,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 28.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
                Text(
                    text = targetLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = LocalHealthColors.current.inkSecondary,
                    maxLines = 1,
                )
            }
        }
        return
    }

    // Large 3×2 Bar Card
    Surface(
        shape = RoundedCornerShape(HealthRadii.Large),
        color = focusColors.surface,
        modifier = modifier
            .fillMaxWidth()
            .height(LARGE_TILE_HEIGHT)
            .testTag(testTag)
            .clip(RoundedCornerShape(HealthRadii.Large))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
                Text(
                    text = metric?.displayPrimaryText ?: TodayMetricValue.MISSING_VALUE,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 26.sp,
                        lineHeight = 29.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.5).sp,
                    ),
                    color = if (isAvailable) MaterialTheme.colorScheme.onBackground else LocalHealthColors.current.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val goalY = size.height * 0.14f
                        drawLine(
                            color = palette.bright.copy(alpha = 0.45f),
                            start = Offset(0f, goalY),
                            end = Offset(size.width, goalY),
                            strokeWidth = 1.dp.toPx(),
                        )
                        val count = 7
                        val gapPx = 4.dp.toPx()
                        val barW = (size.width - gapPx * (count - 1)) / count
                        for (i in 0 until count) {
                            val isToday = i == count - 1
                            val barH = if (isToday && isAvailable) {
                                size.height * fraction.coerceIn(0.12f, 1f)
                            } else {
                                4.dp.toPx()
                            }
                            val x = i * (barW + gapPx)
                            val y = size.height - barH
                            drawRoundRect(
                                color = if (isToday && isAvailable) palette.bright else palette.bright.copy(alpha = 0.2f),
                                topLeft = Offset(x, y),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(barW / 2f),
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("−6", "−5", "−4", "−3", "−2", "−1", "T").forEachIndexed { idx, label ->
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = if (idx == 6) FontWeight.ExtraBold else FontWeight.Medium,
                            ),
                            color = if (idx == 6) MaterialTheme.colorScheme.onBackground else LocalHealthColors.current.inkSecondary,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(focusColors.chipDarkBg)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                val footText = if (isAvailable && metric.goalPercentText != null) {
                    "${metric.goalPercentText} of goal"
                } else {
                    spec.footLabel
                }
                Text(
                    text = footText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = LocalHealthColors.current.inkSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun formatTargetCompact(value: Double): String {
    val rounded = value.roundToInt()
    return if (rounded >= 1000) "%,d".format(rounded) else rounded.toString()
}

@Composable
private fun ReadOnlyQuickRow(
    focusColors: HealthFocusColors,
    onExplore: () -> Unit,
    onSources: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(FOCUS_GRID_GAP),
    ) {
        QuickPill(
            label = "Explore",
            focusColors = focusColors,
            onClick = onExplore,
            testTag = "today_quick_explore",
            modifier = Modifier.weight(1f),
        )
        QuickPill(
            label = "Sources",
            focusColors = focusColors,
            onClick = onSources,
            testTag = "today_quick_sources",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun QuickPill(
    label: String,
    focusColors: HealthFocusColors,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(percent = 50))
            .background(focusColors.editPillBg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = focusColors.editPillInk,
            maxLines = 1,
        )
    }
}

/**
 * Paged 4×6 `Edit focus` editor:
 * - Every page groups **both columns together as ONE rounded screen card** inside a
 *   `HorizontalPager` (matching the Overview screen 1:1 — zero detached scrolling columns).
 * - Long-press & drag any **`metric box small`** (`1×2`) or **`metric box large`** (`3×2`)
 *   to swap/reposition inside the 4×6 page using [FocusGridCatalog.moveBox].
 * - Tap a box to select it and move it cleanly to the previous/next page in 1 tap.
 * - Picker below is grouped into clean human categories (`Activity`, `Sleep & Recovery`,
 *   `Heart & Vitals`, `Body & More`).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EditFocusScreen(
    state: TodayUiState,
    layout: List<FocusBoxPlacement>,
    metricsByKey: Map<String, TodayMetricValue>,
    onToggleFocusBox: (id: String, kind: FocusBoxKind, metricKey: String, preferredPage: Int) -> Unit,
    onRemoveFocusBox: (id: String) -> Unit,
    onReplaceFocusLayout: (List<FocusBoxPlacement>) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusColors = LocalHealthFocusColors.current
    val colors = LocalHealthColors.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var editLayout by remember(layout) { mutableStateOf(layout) }
    val pageCount = remember(editLayout) { FocusGridCatalog.pageCount(editLayout) }
    val pagerState = rememberPagerState(pageCount = { pageCount })
    var selectedBoxId by remember { mutableStateOf<String?>(null) }
    var draggingBoxId by remember { mutableStateOf<String?>(null) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val placedIds = remember(editLayout) { editLayout.map { it.id }.toSet() }
    val density = androidx.compose.ui.platform.LocalDensity.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(focusColors.background)
            .testTag("today_edit_panel"),
    ) {
        // Top bar: <- Edit focus | Save
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "←", fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Edit focus",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Box(
                modifier = Modifier
                    .testTag("today_edit_button")
                    .clip(RoundedCornerShape(percent = 50))
                    .background(focusColors.editPillBg)
                    .clickable(role = Role.Button) {
                        onReplaceFocusLayout(editLayout)
                        onClose()
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "Save",
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = focusColors.editPillInk,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Page ${pagerState.currentPage + 1} of $pageCount · Hold & drag to reorder",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = colors.inkSecondary,
                )
                val sel = selectedBoxId?.let { id -> editLayout.firstOrNull { it.id == id } }
                if (sel != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (sel.page > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(focusColors.editPillBg)
                                    .clickable(role = Role.Button) {
                                        val next = FocusGridCatalog.moveBox(editLayout, sel.id, sel.page - 1, sel.row, sel.col)
                                        editLayout = next
                                        onReplaceFocusLayout(next)
                                        scope.launch { pagerState.animateScrollToPage((sel.page - 1).coerceAtLeast(0)) }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text("← Page ${sel.page}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = focusColors.editPillInk)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(focusColors.editPillBg)
                                .clickable(role = Role.Button) {
                                    val targetPage = sel.page + 1
                                    val next = FocusGridCatalog.moveBox(editLayout, sel.id, targetPage, sel.row, sel.col)
                                    editLayout = next
                                    onReplaceFocusLayout(next)
                                    scope.launch { pagerState.animateScrollToPage(targetPage) }
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("Page ${sel.page + 2} →", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = focusColors.editPillInk)
                        }
                    }
                }
            }

            // Discrete 4×6 page screens: BOTH columns stay grouped together as ONE screen card.
            HorizontalPager(
                state = pagerState,
                pageSpacing = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_grid_pager"),
            ) { pageIndex ->
                val pageBoxes = remember(editLayout, pageIndex) {
                    editLayout.filter { it.page == pageIndex }
                }
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = focusColors.surfaceEmpty.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, focusColors.surfaceHigh, RoundedCornerShape(HealthRadii.Large))
                        .padding(8.dp)
                        .testTag("edit_grid_page_$pageIndex"),
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(FOCUS_PAGE_HEIGHT),
                    ) {
                        val gap = FOCUS_GRID_GAP
                        val colWidth = (maxWidth - gap) / 2f
                        val colStepPx = with(density) { (colWidth + gap).toPx() }
                        val rowStepPx = with(density) { (SMALL_TILE_HEIGHT + gap).toPx() }

                        // Empty 4×6 placeholders for this page
                        for (r in 0 until FocusGridCatalog.GRID_ROWS) {
                            for (c in listOf(0, FocusGridCatalog.COL_STEP)) {
                                if (pageBoxes.none { it.occupies(r, c) }) {
                                    val x = if (c == 0) 0.dp else colWidth + gap
                                    val y = (SMALL_TILE_HEIGHT + gap) * r
                                    Box(
                                        modifier = Modifier
                                            .offset(x = x, y = y)
                                            .size(width = colWidth, height = SMALL_TILE_HEIGHT)
                                            .clip(RoundedCornerShape(HealthRadii.Small))
                                            .background(focusColors.surfaceEmpty),
                                    )
                                }
                            }
                        }

                        // Placed boxes inside this grouped 4×6 page
                        for (box in pageBoxes) {
                            val isLarge = box.kind == FocusBoxKind.LARGE
                            val isDragging = draggingBoxId == box.id
                            val isSelected = selectedBoxId == box.id
                            val radius = if (isLarge) HealthRadii.Large else HealthRadii.Small
                            val x = if (box.col == 0) 0.dp else colWidth + gap
                            val y = (SMALL_TILE_HEIGHT + gap) * box.row
                            val h = if (isLarge) LARGE_TILE_HEIGHT else SMALL_TILE_HEIGHT
                            val metric = metricsByKey[box.metricKey]

                            Box(
                                modifier = Modifier
                                    .offset(x = x, y = y)
                                    .size(width = colWidth, height = h)
                                    .zIndex(if (isDragging) 10f else if (isSelected) 5f else 1f)
                                    .graphicsLayer {
                                        if (isDragging) {
                                            translationX = dragOffsetX
                                            translationY = dragOffsetY
                                            scaleX = 1.04f
                                            scaleY = 1.04f
                                            shadowElevation = 18f
                                        }
                                    }
                                    .then(
                                        if (isDragging || isSelected) {
                                            Modifier.border(2.dp, focusColors.editPillInk, RoundedCornerShape(radius))
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .pointerInput(box.id, pageIndex, colStepPx, rowStepPx, editLayout) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                selectedBoxId = box.id
                                                draggingBoxId = box.id
                                                dragOffsetX = 0f
                                                dragOffsetY = 0f
                                            },
                                            onDragCancel = {
                                                draggingBoxId = null
                                                dragOffsetX = 0f
                                                dragOffsetY = 0f
                                            },
                                            onDragEnd = {
                                                val targetCol = if (box.col + (dragOffsetX / colStepPx).roundToInt() * FocusGridCatalog.COL_STEP >= FocusGridCatalog.COL_STEP) {
                                                    FocusGridCatalog.COL_STEP
                                                } else {
                                                    0
                                                }
                                                val targetRow = (box.row + (dragOffsetY / rowStepPx).roundToInt())
                                                    .coerceIn(0, FocusGridCatalog.GRID_ROWS - box.rowSpan)
                                                val next = FocusGridCatalog.moveBox(editLayout, box.id, pageIndex, targetRow, targetCol)
                                                editLayout = next
                                                onReplaceFocusLayout(next)
                                                draggingBoxId = null
                                                dragOffsetX = 0f
                                                dragOffsetY = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffsetX += dragAmount.x
                                                dragOffsetY += dragAmount.y
                                            },
                                        )
                                    },
                            ) {
                                if (isLarge) {
                                    val spec = FocusGridCatalog.largeSpec(box.id)
                                    if (spec != null) {
                                        LargeFocusCard(
                                            spec = spec,
                                            metric = metric,
                                            focusColors = focusColors,
                                            testTag = "edit_box_${box.id}",
                                            onClick = { selectedBoxId = if (isSelected) null else box.id },
                                        )
                                    }
                                } else if (metric != null) {
                                    SmallFocusTile(
                                        metric = metric,
                                        focusColors = focusColors,
                                        testTag = "edit_box_${box.id}",
                                        onClick = { selectedBoxId = if (isSelected) null else box.id },
                                    )
                                }

                                if (editLayout.size > 1 && !isDragging) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 3.dp, y = (-3).dp)
                                            .size(22.dp)
                                            .testTag("edit_remove_${box.id}")
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondaryContainer)
                                            .border(1.5.dp, focusColors.background, CircleShape)
                                            .clickable(role = Role.Button) {
                                                if (selectedBoxId == box.id) selectedBoxId = null
                                                onRemoveFocusBox(box.id)
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "×",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Page indicator dots matching Overview
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(pageCount) { idx ->
                    val active = pagerState.currentPage == idx
                    val dotW by animateDpAsState(
                        targetValue = if (active) 20.dp else 7.dp,
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "edit_dot_w",
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(percent = 50))
                            .clickable(role = Role.Button) {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            }
                            .padding(horizontal = 3.dp, vertical = 4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = dotW, height = 7.dp)
                                .clip(RoundedCornerShape(percent = 50))
                                .background(
                                    if (active) MaterialTheme.colorScheme.onBackground
                                    else colors.inkSecondary.copy(alpha = 0.45f),
                                ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Add tiles",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Metric boxes large (3×2) — unlimited",
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                color = MaterialTheme.colorScheme.onBackground,
            )
            FocusGridCatalog.largeBoxes.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(FOCUS_GRID_GAP),
                ) {
                    pair.forEach { spec ->
                        val added = spec.id in placedIds
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("today_large_picker_${spec.id}"),
                        ) {
                            Box(modifier = Modifier.alpha(if (added) 0.42f else 1f)) {
                                LargeFocusCard(
                                    spec = spec,
                                    metric = metricsByKey[spec.metricKey],
                                    focusColors = focusColors,
                                    testTag = "today_large_preview_${spec.id}",
                                    onClick = {
                                        onToggleFocusBox(
                                            spec.id,
                                            FocusBoxKind.LARGE,
                                            spec.metricKey,
                                            pagerState.currentPage,
                                        )
                                    },
                                )
                            }
                            PickerPlusBadge(
                                added = added,
                                focusColors = focusColors,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-4).dp),
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Metric boxes small (1×2) — 6 rows per 4×6 page",
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (editLayout.size <= 1) {
                Text(
                    text = "Keep at least 1 metric box pinned.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    modifier = Modifier.testTag("today_min_pinned_note"),
                )
            }

            val activityKeys = remember {
                setOf(
                    TodayMetricCatalog.KEY_STEPS,
                    TodayMetricCatalog.KEY_DISTANCE,
                    TodayMetricCatalog.KEY_ACTIVE_BURN,
                    TodayMetricCatalog.KEY_TOTAL_BURN,
                    TodayMetricCatalog.KEY_INTENSITY,
                    TodayMetricCatalog.KEY_FLOORS,
                    TodayMetricCatalog.KEY_CARDIO_LOAD,
                )
            }
            val sleepRecoveryKeys = remember {
                setOf(
                    TodayMetricCatalog.KEY_SLEEP,
                    TodayMetricCatalog.KEY_SLEEP_SCORE,
                    TodayMetricCatalog.KEY_READINESS,
                    TodayMetricCatalog.KEY_BIO_AGE,
                )
            }
            val heartVitalsKeys = remember {
                setOf(
                    TodayMetricCatalog.KEY_HEART_RATE,
                    TodayMetricCatalog.KEY_RESTING_HR,
                    TodayMetricCatalog.KEY_HRV,
                    TodayMetricCatalog.KEY_SPO2,
                    TodayMetricCatalog.KEY_SKIN_TEMP,
                )
            }
            val categorizedSmall = remember(state.pickerPool) {
                listOf(
                    "Activity" to state.pickerPool.filter { it.key in activityKeys },
                    "Sleep & Recovery" to state.pickerPool.filter { it.key in sleepRecoveryKeys },
                    "Heart & Vitals" to state.pickerPool.filter { it.key in heartVitalsKeys },
                    "Body & More" to state.pickerPool.filterNot {
                        it.key in activityKeys || it.key in sleepRecoveryKeys || it.key in heartVitalsKeys
                    },
                ).filter { it.second.isNotEmpty() }
            }

            categorizedSmall.forEach { (sectionTitle, defs) ->
                Text(
                    text = sectionTitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                    ),
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(top = 6.dp, start = 2.dp),
                )
                defs.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(FOCUS_GRID_GAP),
                    ) {
                        pair.forEach { definition ->
                            val id = FocusGridCatalog.smallIdFor(definition.key)
                            val selected = id in placedIds
                            val preview = metricsByKey[definition.key] ?: TodayMetricValue(
                                definition = definition,
                                dataState = TodayMetricDataState.MISSING_DATA,
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("today_picker_${definition.key}"),
                            ) {
                                Box(modifier = Modifier.alpha(if (selected) 0.42f else 1f)) {
                                    SmallFocusTile(
                                        metric = preview,
                                        focusColors = focusColors,
                                        testTag = "today_picker_preview_${definition.key}",
                                        onClick = {
                                            onToggleFocusBox(
                                                id,
                                                FocusBoxKind.SMALL,
                                                definition.key,
                                                pagerState.currentPage,
                                            )
                                        },
                                    )
                                }
                                PickerPlusBadge(
                                    added = selected,
                                    focusColors = focusColors,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 2.dp, y = (-5).dp),
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerPlusBadge(
    added: Boolean,
    focusColors: HealthFocusColors,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(if (added) MaterialTheme.colorScheme.surfaceContainerHighest else focusColors.addBadgeBg)
            .border(2.dp, focusColors.background, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (added) "✓" else "+",
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = if (added) 12.sp else 16.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = Color.White,
        )
    }
}

private fun trackNodeColor(row: TodayTrackRow, focusColors: HealthFocusColors): Color = when (row.kind) {
    TodayTrackKind.SLEEP -> focusColors.purple.bright
    TodayTrackKind.WORKOUT -> focusColors.teal.bright
    TodayTrackKind.SUMMARY -> focusColors.blue.bright
    TodayTrackKind.PLANNED_WORKOUT -> focusColors.blue.bright
    TodayTrackKind.ROUTINE_TARGET -> focusColors.amber.bright
}

@Composable
private fun TrackRowView(
    row: TodayTrackRow,
    previous: TodayTrackRow?,
    next: TodayTrackRow?,
    isExpanded: Boolean,
    focusColors: HealthFocusColors,
    onClick: () -> Unit,
    onOpenWorkoutDetail: (String) -> Unit,
) {
    val colors = LocalHealthColors.current
    val surfaceColor = focusColors.surface
    val nodeColor = trackNodeColor(row, focusColors)
    val railColor = colors.borderSubtle
    val inkSecondary = colors.inkSecondary
    val planned = row.style == TodayTrackRowStyle.PLANNED
    val rowAlpha = if (planned && !isExpanded) 0.56f else 1f
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
    val nodeDashEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f), 0f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .animateContentSize()
            .testTag("today_track_row_${row.style.name.lowercase()}_${row.id}")
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .width(20.dp)
                .fillMaxHeight()
                .drawBehind {
                    val cx = size.width / 2f
                    val nodeY = 10.dp.toPx()
                    val stroke = 2.dp.toPx()
                    if (previous != null) {
                        val topSolid = !planned && previous.style == TodayTrackRowStyle.RECORDED
                        drawLine(
                            color = if (topSolid) railColor else inkSecondary.copy(alpha = 0.45f),
                            start = Offset(cx, 0f),
                            end = Offset(cx, nodeY),
                            strokeWidth = stroke,
                            pathEffect = if (topSolid) null else dashEffect,
                        )
                    }
                    if (next != null) {
                        val bottomSolid = !planned && next.style == TodayTrackRowStyle.RECORDED
                        drawLine(
                            color = if (bottomSolid) railColor else inkSecondary.copy(alpha = 0.45f),
                            start = Offset(cx, nodeY),
                            end = Offset(cx, size.height),
                            strokeWidth = stroke,
                            pathEffect = if (bottomSolid) null else dashEffect,
                        )
                    }
                    if (planned) {
                        drawCircle(
                            color = surfaceColor,
                            radius = 5.5.dp.toPx(),
                            center = Offset(cx, nodeY),
                        )
                        drawCircle(
                            color = inkSecondary,
                            radius = 5.dp.toPx(),
                            center = Offset(cx, nodeY),
                            style = Stroke(width = 1.6.dp.toPx(), pathEffect = nodeDashEffect),
                        )
                    } else {
                        drawCircle(
                            color = surfaceColor,
                            radius = 6.dp.toPx(),
                            center = Offset(cx, nodeY),
                        )
                        drawCircle(
                            color = nodeColor,
                            radius = 4.5.dp.toPx(),
                            center = Offset(cx, nodeY),
                        )
                    }
                },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .alpha(rowAlpha)
                .padding(start = 6.dp, bottom = if (next != null) 12.dp else 2.dp),
        ) {
            Text(
                text = "${row.timeLabel} · ${row.title}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = row.detailLine,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 14.5.sp,
                ),
                color = colors.inkSecondary,
            )
            if (isExpanded) {
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("today_detail_sheet")
                        .clip(RoundedCornerShape(12.dp))
                        .background(focusColors.chipDarkBg)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (row.isLocalRoutine) {
                        Text(
                            text = "Local routine target · Stored on device",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = focusColors.amber.bright,
                            modifier = Modifier.testTag("today_detail_local_routine"),
                        )
                    }
                    row.detailLines.forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 10.5.sp,
                                lineHeight = 14.5.sp,
                            ),
                            color = colors.inkSecondary,
                        )
                    }
                    if (row.canOpenWorkoutDetail && row.recordId != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = { onOpenWorkoutDetail(row.recordId) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("today_open_workout_detail"),
                        ) {
                            Text("Open Workout Detail")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricDetailSheet(metric: TodayMetricValue) {
    val colors = LocalHealthColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_detail_sheet")
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HealthSpacing.CompactHorizontalMargin)
            .padding(bottom = HealthSpacing.Space6),
        verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space3),
    ) {
        Text(
            text = metric.label,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (metric.isAvailable) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = metric.displayPrimaryText,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                metric.secondaryText?.takeIf { it.isNotBlank() }?.let { secondary ->
                    Text(
                        text = secondary,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Text(
                text = if (metric.isLatestFallback && !metric.fallbackDateLabel.isNullOrBlank()) {
                    "Latest available Health Connect value · ${metric.fallbackDateLabel}"
                } else {
                    "Raw Health Connect value"
                },
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary,
            )
            metric.detailLines.forEach { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        } else {
            Text(
                text = TodayMetricValue.MISSING_VALUE,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.inkSecondary,
            )
            Text(
                text = metric.statusMessage ?: "No data available for this metric today.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
        }
    }
}

@Composable
private fun TrackDetailSheet(
    row: TodayTrackRow,
    onOpenWorkoutDetail: (String) -> Unit,
) {
    val colors = LocalHealthColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_detail_sheet")
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HealthSpacing.CompactHorizontalMargin)
            .padding(bottom = HealthSpacing.Space6),
        verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space3),
    ) {
        Text(
            text = "${row.timeLabel} · ${row.title}",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = row.detailLine,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (row.isLocalRoutine) {
            Text(
                text = "Local routine target · Stored on device",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("today_detail_local_routine"),
            )
        }
        row.detailLines.forEach { line ->
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (row.canOpenWorkoutDetail && row.recordId != null) {
            Button(
                onClick = { onOpenWorkoutDetail(row.recordId) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("today_open_workout_detail"),
            ) {
                Text("Open Workout Detail")
            }
        }
    }
}
