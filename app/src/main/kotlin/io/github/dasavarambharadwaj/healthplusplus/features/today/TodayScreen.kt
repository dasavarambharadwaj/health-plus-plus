package io.github.dasavarambharadwaj.healthplusplus.features.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthRadii
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthColors
import kotlinx.coroutines.launch

/**
 * Calm, text-first `Today` screen locked to `DESIGN.md` (`E03-REQ-03`, `E03-REQ-05b`,
 * `E03-REQ-06`, `E03-REQ-07`, `INV-3`, `INV-4`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    state: TodayUiState,
    onToggleEdit: () -> Unit,
    onTogglePinned: (String) -> Unit,
    onOpenWorkoutDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    trackFocusToken: Int = 0,
    onTrackFocusHandled: (Int) -> Unit = {},
) {
    val colors = LocalHealthColors.current
    val listState = rememberLazyListState()
    val trackFocusRequester = remember { FocusRequester() }
    var selectedMetricKey by remember { mutableStateOf<String?>(null) }
    var selectedTrackRowId by remember { mutableStateOf<String?>(null) }
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val allMetrics = state.pages.flatten()
    val selectedMetric = selectedMetricKey?.let { key -> allMetrics.firstOrNull { it.key == key } }
    val selectedTrackRow = selectedTrackRowId?.let { id -> state.trackRows.firstOrNull { it.id == id } }

    LaunchedEffect(trackFocusToken) {
        if (trackFocusToken > 0) {
            listState.animateScrollToItem(index = 1)
            try {
                trackFocusRequester.requestFocus()
            } catch (_: IllegalStateException) {
                // Track node can be temporarily detached while scrolling; focus is best-effort.
            }
            onTrackFocusHandled(trackFocusToken)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("today_screen"),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("today_list"),
            contentPadding = PaddingValues(
                start = HealthSpacing.CompactHorizontalMargin,
                end = HealthSpacing.CompactHorizontalMargin,
                top = HealthSpacing.Space5,
                bottom = HealthSpacing.Space5,
            ),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space5),
        ) {
            item(key = "today_top") {
                Column(verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space5)) {
                    TodayHeader(
                        state = state,
                        onToggleEdit = onToggleEdit,
                    )
                    if (state.isEditing) {
                        EditMetricsPanel(
                            state = state,
                            onTogglePinned = onTogglePinned,
                        )
                    }
                    CarouselSection(
                        state = state,
                        onMetricClick = { metric -> selectedMetricKey = metric.key },
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.borderSubtle),
                    )
                }
            }
            item(key = "today_track") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(trackFocusRequester)
                        .focusable()
                        .testTag("today_track"),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "TODAY'S TRACK",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("today_track_header"),
                    )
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
                                    onClick = { selectedTrackRowId = row.id },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedMetric != null || selectedTrackRow != null) {
        ModalBottomSheet(
            onDismissRequest = {
                selectedMetricKey = null
                selectedTrackRowId = null
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            if (selectedMetric != null) {
                MetricDetailSheet(
                    metric = selectedMetric,
                )
            } else if (selectedTrackRow != null) {
                TrackDetailSheet(
                    row = selectedTrackRow,
                    onOpenWorkoutDetail = { recordId ->
                        selectedTrackRowId = null
                        onOpenWorkoutDetail(recordId)
                    },
                )
            }
        }
    }
}

@Composable
private fun TodayHeader(
    state: TodayUiState,
    onToggleEdit: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            if (state.dateLabel.isNotBlank()) {
                Text(
                    text = state.dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalHealthColors.current.inkSecondary,
                    modifier = Modifier.testTag("today_date_label"),
                )
            }
            Text(
                text = "Today",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("today_title"),
            )
        }
        val editLabel = if (state.isEditing) "Done" else "Edit (${state.allPinnedCount})"
        Box(
            modifier = Modifier
                .testTag("today_edit_button")
                .clip(RoundedCornerShape(percent = 50))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .clickable(role = Role.Button, onClick = onToggleEdit)
                .padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
            Text(
                text = editLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditMetricsPanel(
    state: TodayUiState,
    onTogglePinned: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(HealthRadii.Medium),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_edit_panel"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Top Metrics (3 per page)",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.pickerPool.forEach { definition ->
                    val selected = definition.key in state.pinnedKeys
                    val locked = selected && state.pinnedKeys.size <= state.minPinnedCount
                    Row(
                        modifier = Modifier
                            .testTag("today_picker_${definition.key}")
                            .clip(RoundedCornerShape(percent = 50))
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                            )
                            .clickable(
                                enabled = !locked,
                                role = Role.Checkbox,
                                onClick = { onTogglePinned(definition.key) },
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (selected) {
                            Text(
                                text = "✓",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = definition.label,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }
            }
            if (state.pinnedKeys.size <= state.minPinnedCount) {
                Text(
                    text = "Keep at least ${state.minPinnedCount} pinned metrics.",
                    fontSize = 10.5.sp,
                    color = LocalHealthColors.current.inkSecondary,
                    modifier = Modifier.testTag("today_min_pinned_note"),
                )
            }
        }
    }
}

@Composable
private fun CarouselSection(
    state: TodayUiState,
    onMetricClick: (TodayMetricValue) -> Unit,
) {
    if (state.pages.isEmpty()) return
    val colors = LocalHealthColors.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { state.pages.size })
    val pageCount = state.pages.size

    LaunchedEffect(pageCount) {
        if (pageCount > 0 && pagerState.currentPage >= pageCount) {
            pagerState.scrollToPage(pageCount - 1)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PagerArrowButton(
                symbol = "‹",
                description = "Previous",
                tag = "today_pager_prev",
                enabled = pageCount > 1,
                onClick = {
                    if (pageCount > 1) {
                        scope.launch {
                            pagerState.animateScrollToPage((pagerState.currentPage - 1 + pageCount) % pageCount)
                        }
                    }
                },
            )
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .testTag("today_pager"),
                pageSpacing = 10.dp,
            ) { pageIndex ->
                val page = state.pages.getOrNull(pageIndex).orEmpty()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    repeat(TodayMetricCatalog.SLOTS_PER_PAGE) { slotIndex ->
                        val metric = page.getOrNull(slotIndex)
                        Box(modifier = Modifier.weight(1f)) {
                            if (metric != null) {
                                MetricSlot(
                                    metric = metric,
                                    onClick = { onMetricClick(metric) },
                                )
                            }
                        }
                    }
                }
            }
            PagerArrowButton(
                symbol = "›",
                description = "Next",
                tag = "today_pager_next",
                enabled = pageCount > 1,
                onClick = {
                    if (pageCount > 1) {
                        scope.launch {
                            pagerState.animateScrollToPage((pagerState.currentPage + 1) % pageCount)
                        }
                    }
                },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.pages.indices.forEach { index ->
                val active = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .testTag("today_page_dot_$index")
                        .semantics { contentDescription = "Page ${index + 1}" }
                        .size(width = if (active) 18.dp else 6.dp, height = 6.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(if (active) MaterialTheme.colorScheme.primary else colors.borderSubtle)
                        .clickable {
                            scope.launch { pagerState.scrollToPage(index) }
                        },
                )
            }
        }
    }
}

@Composable
private fun PagerArrowButton(
    symbol: String,
    description: String,
    tag: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .testTag(tag)
            .semantics { contentDescription = description }
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = LocalHealthColors.current.inkSecondary.copy(alpha = if (enabled) 1f else 0.25f),
        )
    }
}

@Composable
private fun MetricSlot(
    metric: TodayMetricValue,
    onClick: () -> Unit,
) {
    val colors = LocalHealthColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("today_slot_${metric.key}")
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .height(58.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            when (metric.kind) {
                TodayMetricKind.GOAL_RING -> GoalRing(metric = metric)

                TodayMetricKind.PAIR -> Text(
                    text = metric.displayPrimaryText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = if (metric.displayPrimaryText.length > 6) 18.sp else 21.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = if (metric.isAvailable) MaterialTheme.colorScheme.primary else colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )

                TodayMetricKind.PURE_NUMBER -> Text(
                    text = metric.displayPrimaryText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = if (metric.displayPrimaryText.length > 5) 18.sp else 22.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = if (metric.isAvailable) MaterialTheme.colorScheme.primary else colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        when (metric.kind) {
            TodayMetricKind.GOAL_RING -> {
                Text(
                    text = metric.displayPrimaryText,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = metric.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }

            TodayMetricKind.PAIR,
            TodayMetricKind.PURE_NUMBER,
            -> {
                Text(
                    text = metric.secondaryText.orEmpty(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = metric.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun GoalRing(metric: TodayMetricValue) {
    val colors = LocalHealthColors.current
    val primary = MaterialTheme.colorScheme.primary
    val track = colors.trackBg
    Box(
        modifier = Modifier.size(56.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(56.dp)) {
            val strokeWidth = 5.dp.toPx()
            val radius = (size.minDimension - strokeWidth) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = track,
                radius = radius,
                center = center,
                style = Stroke(width = strokeWidth),
            )
            val fraction = metric.goalFraction ?: 0f
            if (fraction > 0f) {
                drawArc(
                    color = primary,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }
        Text(
            text = metric.goalPercentText ?: TodayMetricValue.MISSING_VALUE,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            color = if (metric.goalPercentText != null) primary else colors.inkSecondary,
        )
    }
}

@Composable
private fun TrackRowView(
    row: TodayTrackRow,
    previous: TodayTrackRow?,
    next: TodayTrackRow?,
    onClick: () -> Unit,
) {
    val colors = LocalHealthColors.current
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = colors.primarySoft
    val borderSubtle = colors.borderSubtle
    val inkSecondary = colors.inkSecondary
    val surfaceBase = colors.surfaceBase
    val planned = row.style == TodayTrackRowStyle.PLANNED
    val rowAlpha = if (planned) 0.48f else 1f
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
    val nodeDashEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f), 0f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .testTag("today_track_row_${row.style.name.lowercase()}_${row.id}")
            .alpha(rowAlpha)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .width(24.dp)
                .fillMaxHeight()
                .drawBehind {
                    val cx = size.width / 2f
                    val nodeY = 14.dp.toPx()
                    val stroke = 2.dp.toPx()
                    if (previous != null) {
                        val topSolid = !planned && previous.style == TodayTrackRowStyle.RECORDED
                        drawLine(
                            color = if (topSolid) primarySoft else borderSubtle,
                            start = Offset(cx, 0f),
                            end = Offset(cx, nodeY),
                            strokeWidth = stroke,
                            pathEffect = if (topSolid) null else dashEffect,
                        )
                    }
                    if (next != null) {
                        val bottomSolid = !planned && next.style == TodayTrackRowStyle.RECORDED
                        drawLine(
                            color = if (bottomSolid) primarySoft else borderSubtle,
                            start = Offset(cx, nodeY),
                            end = Offset(cx, size.height),
                            strokeWidth = stroke,
                            pathEffect = if (bottomSolid) null else dashEffect,
                        )
                    }
                    if (planned) {
                        drawCircle(
                            color = surfaceBase,
                            radius = 5.dp.toPx(),
                            center = Offset(cx, nodeY),
                        )
                        drawCircle(
                            color = inkSecondary,
                            radius = 5.dp.toPx(),
                            center = Offset(cx, nodeY),
                            style = Stroke(width = 1.5.dp.toPx(), pathEffect = nodeDashEffect),
                        )
                    } else {
                        drawCircle(
                            color = surfaceBase,
                            radius = 6.dp.toPx(),
                            center = Offset(cx, nodeY),
                        )
                        drawCircle(
                            color = primary,
                            radius = 4.dp.toPx(),
                            center = Offset(cx, nodeY),
                        )
                    }
                },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp, bottom = 16.dp),
        ) {
            Text(
                text = "${row.timeLabel} · ${row.title}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = if (planned) 12.5.sp else 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = if (planned) FontWeight.SemiBold else FontWeight.Bold,
                ),
                color = colors.inkPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = row.detailLine,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = if (planned) 11.sp else 11.5.sp,
                    lineHeight = 15.sp,
                ),
                color = colors.inkSecondary,
            )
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
                        color = colors.inkPrimary,
                    )
                }
            }
            Text(
                text = "Raw Health Connect value",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary,
            )
            metric.detailLines.forEach { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkPrimary,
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
            color = colors.inkPrimary,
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
                color = colors.inkPrimary,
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
