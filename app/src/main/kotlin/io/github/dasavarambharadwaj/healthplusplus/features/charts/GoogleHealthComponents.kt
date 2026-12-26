package io.github.dasavarambharadwaj.healthplusplus.features.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthChartTokens
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Connected rounded timeframe selector matching the Google Health reference (`D | W | M | 3M | Y`
 * or `Week | Month | 3 months | Year`).
 */
@Composable
fun TimeRangePills(
    ranges: List<TimeRangePreset>,
    selected: TimeRangePreset,
    onSelect: (TimeRangePreset) -> Unit,
    useLongLabels: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val ct = LocalHealthChartTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("time_range_pills"),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        ranges.forEachIndexed { index, preset ->
            val isSelected = preset == selected
            val shape = when {
                isSelected -> RoundedCornerShape(percent = 50)
                index == 0 -> RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                index == ranges.lastIndex -> RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp)
                else -> RoundedCornerShape(6.dp)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(shape)
                    .background(if (isSelected) ct.pillSelectedBg else ct.pillSurface)
                    .clickable(role = Role.Tab) { onSelect(preset) }
                    .testTag("range_pill_${preset.shortLabel}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (useLongLabels) preset.longLabel else preset.shortLabel,
                    fontSize = if (useLongLabels) 12.sp else 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) ct.pillSelectedInk else ct.textPrimary,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Period header row: `"This week"` / `"Today"` left + circular `<` `>` `↺` controls right.
 */
@Composable
fun PeriodNavRow(
    periodLabel: String,
    canAdvanceNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ct = LocalHealthChartTokens.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = periodLabel,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = ct.textPrimary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularNavButton("‹", enabled = true, onClick = onPrev, tag = "period_prev")
            CircularNavButton("›", enabled = canAdvanceNext, onClick = onNext, tag = "period_next")
            CircularNavButton("↺", enabled = canAdvanceNext, onClick = onReset, tag = "period_reset")
        }
    }
}

@Composable
private fun CircularNavButton(
    symbol: String,
    enabled: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    val ct = LocalHealthChartTokens.current
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(ct.pillSurface.copy(alpha = if (enabled) 1f else 0.45f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = if (enabled) ct.textPrimary else ct.textSecondary.copy(alpha = 0.4f),
        )
    }
}

@Composable
fun LearnMoreLink(
    onClick: () -> Unit,
    label: String = "Learn more",
    modifier: Modifier = Modifier,
) {
    val ct = LocalHealthChartTokens.current
    Text(
        text = label,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = ct.linkAccent,
        modifier = modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 2.dp),
    )
}

@Composable
fun FilterChipRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ct = LocalHealthChartTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) ct.chipSelectedBg else Color.Transparent)
                    .border(
                        width = 1.dp,
                        color = if (selected) Color.Transparent else ct.divider,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable(role = Role.Tab) { onSelect(idx) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    text = if (selected) "✓ $label" else label,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) ct.chipSelectedInk else ct.textPrimary,
                )
            }
        }
    }
}

/**
 * Exact Google Health **`Vitals` Tracked Metric Card**: left title + big value/`No data` + date,
 * right 7-day mini sparkline WITH shaded personal-range band and `S M T W T F S` (today circled).
 */
@Composable
fun VitalsSparklineCard(
    data: VitalSparkCardData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ct = LocalHealthChartTokens.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("vitals_card_${data.kind.name.lowercase()}"),
        shape = RoundedCornerShape(20.dp),
        color = ct.card,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = data.kind.shortTitle,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = ct.textPrimary,
                    maxLines = 1,
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = data.latestValueText,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Medium,
                        color = ct.textPrimary,
                        letterSpacing = (-0.5).sp,
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                    )
                    if (data.latestUnitText.isNotEmpty()) {
                        Text(
                            text = data.latestUnitText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = ct.textSecondary,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                }
                Text(
                    text = data.latestDateLabel,
                    fontSize = 12.sp,
                    color = ct.textSecondary,
                )
            }
            Column(
                modifier = Modifier.width(134.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MiniPersonalRangeSparkline(
                    points = data.last7Points,
                    personalRange = data.personalRange,
                    lineColor = ct.inRangeGreen,
                    bandColor = ct.inRangeBand,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    data.last7Points.forEach { pt ->
                        Box(
                            modifier = Modifier
                                .size(17.dp)
                                .clip(CircleShape)
                                .background(if (pt.isToday) ct.pillSurface else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = pt.axisLabel,
                                fontSize = 10.sp,
                                fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal,
                                color = if (pt.isToday) ct.textPrimary else ct.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPersonalRangeSparkline(
    points: List<SeriesPoint>,
    personalRange: PersonalRange?,
    lineColor: Color,
    bandColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val validVals = points.mapNotNull { it.value } +
            listOfNotNull(personalRange?.low, personalRange?.high)
        if (validVals.isEmpty()) return@Canvas
        val minV = validVals.minOrNull()!!
        val maxV = validVals.maxOrNull()!!
        val span = (maxV - minV).takeIf { it > 0.0001 } ?: 1.0
        val padMin = minV - span * 0.25
        val padMax = maxV + span * 0.25
        val padSpan = padMax - padMin
        val padX = 7.dp.toPx()
        val usableW = (size.width - padX * 2).coerceAtLeast(1f)
        fun xFor(i: Int): Float = if (points.size <= 1) size.width / 2f else padX + usableW * i / (points.size - 1)
        fun yFor(v: Double): Float = size.height * (1f - ((v - padMin) / padSpan).toFloat()).coerceIn(0f, 1f)

        if (personalRange != null) {
            val topY = yFor(personalRange.high)
            val botY = yFor(personalRange.low)
            drawRoundRect(
                color = bandColor,
                topLeft = Offset(0f, topY),
                size = Size(size.width, (botY - topY).coerceAtLeast(6f)),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )
        }

        val path = Path()
        var started = false
        val dots = mutableListOf<Offset>()
        points.forEachIndexed { idx, pt ->
            val v = pt.value ?: return@forEachIndexed
            val pos = Offset(xFor(idx), yFor(v))
            dots.add(pos)
            if (!started) {
                path.moveTo(pos.x, pos.y)
                started = true
            } else {
                path.lineTo(pos.x, pos.y)
            }
        }
        if (dots.size >= 2) {
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
        dots.forEach { d ->
            drawCircle(color = lineColor, radius = 3.2.dp.toPx(), center = d)
        }
    }
}

/**
 * Exact Google Health **`Breathing rate` Personal-Range Line Chart** with optional drag-to-scrub!
 */
@Composable
fun PersonalRangeLineChart(
    points: List<SeriesPoint>,
    personalRange: PersonalRange?,
    decimals: Int,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ct = LocalHealthChartTokens.current
    val validVals = points.mapNotNull { it.value } + listOfNotNull(personalRange?.low, personalRange?.high)
    if (validVals.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(210.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("No data for this period", color = ct.textSecondary, fontSize = 14.sp)
        }
        return
    }
    val rawMin = validVals.minOrNull()!!
    val rawMax = validVals.maxOrNull()!!
    val rawSpan = (rawMax - rawMin).takeIf { it > 0.0001 } ?: 2.0
    val yMin = rawMin - rawSpan * 0.45
    val yMax = rawMax + rawSpan * 0.45
    val ySpan = yMax - yMin

    val tickLabels = listOf(
        yMax,
        personalRange?.high ?: (yMin + ySpan * 0.66),
        personalRange?.low ?: (yMin + ySpan * 0.33),
        yMin,
    ).map { TimeSeriesLoader.formatValue(it, decimals) }

    val latestPoints by rememberUpdatedState(points)
    val latestOnSelect by rememberUpdatedState(onSelectIndex)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            if (latestPoints.isNotEmpty()) {
                                val idx = ((offset.x / size.width.coerceAtLeast(1)) * latestPoints.size)
                                    .toInt().coerceIn(0, latestPoints.lastIndex)
                                latestOnSelect(if (latestPoints[idx].value != null) idx else null)
                            }
                        }
                    }
                    .pointerInput(points) {
                        detectHorizontalDragGestures(
                            onDragEnd = {},
                        ) { change, _ ->
                            if (latestPoints.isNotEmpty()) {
                                val idx = ((change.position.x / size.width.coerceAtLeast(1)) * latestPoints.size)
                                    .toInt().coerceIn(0, latestPoints.lastIndex)
                                if (latestPoints[idx].value != null) latestOnSelect(idx)
                            }
                        }
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val padX = 12.dp.toPx()
                    val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                    fun xFor(i: Int): Float = if (points.size <= 1) size.width / 2f else padX + usableW * i / (points.size - 1)
                    fun yFor(v: Double): Float = size.height * (1f - ((v - yMin) / ySpan).toFloat()).coerceIn(0f, 1f)

                    if (personalRange != null) {
                        val topY = yFor(personalRange.high)
                        val botY = yFor(personalRange.low)
                        drawRoundRect(
                            color = ct.inRangeBand,
                            topLeft = Offset(padX, topY),
                            size = Size(usableW, (botY - topY).coerceAtLeast(8f)),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        )
                    }

                    val path = Path()
                    var started = false
                    points.forEachIndexed { idx, pt ->
                        val v = pt.value ?: return@forEachIndexed
                        val pos = Offset(xFor(idx), yFor(v))
                        if (!started) {
                            path.moveTo(pos.x, pos.y)
                            started = true
                        } else {
                            path.lineTo(pos.x, pos.y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = ct.inRangeGreen,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    points.forEachIndexed { idx, pt ->
                        val v = pt.value ?: return@forEachIndexed
                        val pos = Offset(xFor(idx), yFor(v))
                        val dotColor = if (pt.inRange) ct.inRangeGreen else ct.outOfRangeAmber
                        if (selectedIndex == idx) {
                            drawLine(
                                color = ct.scrubLine,
                                start = Offset(pos.x, 0f),
                                end = Offset(pos.x, size.height),
                                strokeWidth = 1.5.dp.toPx(),
                            )
                            drawCircle(color = ct.canvas, radius = 6.dp.toPx(), center = pos)
                            drawCircle(color = ct.scrubLine, radius = 6.dp.toPx(), center = pos, style = Stroke(2.dp.toPx()))
                        } else {
                            drawCircle(color = dotColor, radius = 3.8.dp.toPx(), center = pos)
                        }
                    }
                }
            }
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                tickLabels.forEach { lbl ->
                    Text(lbl, fontSize = 11.sp, color = ct.textSecondary)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        // X-axis labels (sampled evenly when > 7)
        val stride = (points.size / 7).coerceAtLeast(1)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 42.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEachIndexed { idx, pt ->
                if (points.size <= 7 || idx % stride == 0 || idx == points.lastIndex) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (pt.isToday && points.size <= 7) ct.pillSurface else Color.Transparent)
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = pt.axisLabel,
                            fontSize = 11.sp,
                            fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (pt.isToday) ct.textPrimary else ct.textSecondary,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (personalRange != null) {
                Box(
                    modifier = Modifier
                        .size(width = 14.dp, height = 8.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(ct.inRangeBand),
                )
                Spacer(Modifier.width(5.dp))
                Text("Personal range", fontSize = 12.sp, color = ct.textSecondary)
                Spacer(Modifier.width(16.dp))
            }
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(ct.inRangeGreen),
            )
            Spacer(Modifier.width(5.dp))
            Text("In range", fontSize = 12.sp, color = ct.textSecondary)
        }
    }
}

/**
 * Clean rounded vertical bar chart for additive metrics (`Steps`, `Active burn`, `Distance`, etc.).
 */
@Composable
fun MetricBarChart(
    points: List<SeriesPoint>,
    accentColor: Color,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ct = LocalHealthChartTokens.current
    val maxV = points.mapNotNull { it.value }.maxOrNull()?.takeIf { it > 0.0 }
    if (maxV == null) {
        Box(modifier = modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
            Text("No data for this period", color = ct.textSecondary, fontSize = 14.sp)
        }
        return
    }
    val latestPoints by rememberUpdatedState(points)
    val latestOnSelect by rememberUpdatedState(onSelectIndex)
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (latestPoints.isNotEmpty()) {
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * latestPoints.size)
                                .toInt().coerceIn(0, latestPoints.lastIndex)
                            latestOnSelect(if (latestPoints[idx].value != null) idx else null)
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val n = points.size.coerceAtLeast(1)
                val slotW = size.width / n
                val barW = (slotW * 0.56f).coerceIn(4.dp.toPx(), 26.dp.toPx())
                points.forEachIndexed { i, pt ->
                    val v = pt.value ?: return@forEachIndexed
                    val h = ((v / maxV).toFloat() * (size.height - 12.dp.toPx())).coerceAtLeast(4.dp.toPx())
                    val left = slotW * i + (slotW - barW) / 2f
                    drawRoundRect(
                        color = if (selectedIndex == null || selectedIndex == i) accentColor else accentColor.copy(alpha = 0.35f),
                        topLeft = Offset(left, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        val stride = (points.size / 7).coerceAtLeast(1)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            points.forEachIndexed { idx, pt ->
                if (points.size <= 7 || idx % stride == 0 || idx == points.lastIndex) {
                    Text(
                        text = pt.axisLabel,
                        fontSize = 11.sp,
                        fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (pt.isToday) ct.textPrimary else ct.textSecondary,
                    )
                }
            }
        }
    }
}

/**
 * Exact Google Health **`Heart rate` Intraday Touch-Scrubbable Zone Chart** with dotted threshold
 * lines, zone-colored line, vertical white scrub cursor + hollow dot, and zone legend.
 */
@Composable
fun InteractiveHrZoneChart(
    samples: List<HrSamplePoint>,
    hrMaxBpm: Int,
    sleepWindow: Pair<Long, Long>?,
    selectedSampleIndex: Int?,
    onSelectSample: (Int?) -> Unit,
    zoneId: ZoneId = ZoneId.systemDefault(),
    modifier: Modifier = Modifier,
) {
    val ct = LocalHealthChartTokens.current
    if (samples.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth().height(210.dp), contentAlignment = Alignment.Center) {
            Text("No heart rate samples cached for this day", color = ct.textSecondary, fontSize = 14.sp)
        }
        return
    }
    val startOfDayMs = samples.first().epochMs.let {
        Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate().atStartOfDay(zoneId).toInstant().toEpochMilli()
    }
    val endOfDayMs = startOfDayMs + 86_400_000L
    val zLight = (hrMaxBpm * 0.50).roundToInt()
    val zMod = (hrMaxBpm * 0.60).roundToInt()
    val zVig = (hrMaxBpm * 0.70).roundToInt()
    val zPeak = (hrMaxBpm * 0.85).roundToInt()
    val yMin = 30.0
    val yMax = maxOf(hrMaxBpm.toDouble(), samples.maxOf { it.bpm }.toDouble() + 10.0)
    val ySpan = (yMax - yMin).coerceAtLeast(1.0)

    fun colorForZone(z: Int): Color = when (z) {
        3 -> ct.zonePeak
        2 -> ct.zoneVigorous
        1 -> ct.zoneModerate
        else -> ct.zoneLight
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (sleepWindow != null) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp, end = 38.dp)) {
                Text("☾ Sleep window", fontSize = 11.sp, color = ct.textSecondary)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(215.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(samples) {
                        detectTapGestures { offset ->
                            val targetMs = startOfDayMs + ((offset.x / size.width.coerceAtLeast(1)) * 86_400_000L).toLong()
                            val nearest = samples.indices.minByOrNull { abs(samples[it].epochMs - targetMs) }
                            onSelectSample(nearest)
                        }
                    }
                    .pointerInput(samples) {
                        detectHorizontalDragGestures { change, _ ->
                            val targetMs = startOfDayMs + ((change.position.x / size.width.coerceAtLeast(1)) * 86_400_000L).toLong()
                            val nearest = samples.indices.minByOrNull { abs(samples[it].epochMs - targetMs) }
                            onSelectSample(nearest)
                        }
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    fun xForMs(ms: Long): Float = ((ms - startOfDayMs).toFloat() / (endOfDayMs - startOfDayMs)).coerceIn(0f, 1f) * size.width
                    fun yForBpm(bpm: Int): Float = size.height * (1f - ((bpm - yMin) / ySpan).toFloat()).coerceIn(0f, 1f)

                    // Optional subtle sleep background band
                    if (sleepWindow != null) {
                        val l = xForMs(sleepWindow.first)
                        val r = xForMs(sleepWindow.second)
                        if (r > l) {
                            drawRect(color = ct.cardSubtle, topLeft = Offset(l, 0f), size = Size(r - l, size.height))
                        }
                    }

                    // Dotted zone threshold lines
                    val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 6.dp.toPx()), 0f)
                    listOf(zLight to ct.zoneLight, zMod to ct.zoneModerate, zVig to ct.zoneVigorous, zPeak to ct.zonePeak).forEach { (bpm, col) ->
                        val y = yForBpm(bpm)
                        drawLine(
                            color = col.copy(alpha = 0.65f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = dash,
                        )
                    }

                    // Continuous zone-colored segments (break line on >15 min gap)
                    for (i in 1 until samples.size) {
                        val prev = samples[i - 1]
                        val curr = samples[i]
                        if (curr.epochMs - prev.epochMs <= 15 * 60_000L) {
                            drawLine(
                                color = colorForZone(maxOf(prev.zoneIndex, curr.zoneIndex)),
                                start = Offset(xForMs(prev.epochMs), yForBpm(prev.bpm)),
                                end = Offset(xForMs(curr.epochMs), yForBpm(curr.bpm)),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }

                    // Active touch scrub cursor + hollow dot
                    val sel = selectedSampleIndex?.let { samples.getOrNull(it) }
                    if (sel != null) {
                        val sx = xForMs(sel.epochMs)
                        val sy = yForBpm(sel.bpm)
                        drawLine(
                            color = ct.scrubLine,
                            start = Offset(sx, 0f),
                            end = Offset(sx, size.height),
                            strokeWidth = 1.8.dp.toPx(),
                        )
                        drawCircle(color = ct.canvas, radius = 5.5.dp.toPx(), center = Offset(sx, sy))
                        drawCircle(color = ct.scrubLine, radius = 5.5.dp.toPx(), center = Offset(sx, sy), style = Stroke(2.dp.toPx()))
                    }
                }
            }
            Column(
                modifier = Modifier
                    .width(38.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                Text("${yMax.roundToInt()}", fontSize = 11.sp, color = ct.textSecondary)
                Text("$zPeak", fontSize = 11.sp, color = ct.textSecondary)
                Text("$zVig", fontSize = 11.sp, color = ct.textSecondary)
                Text("$zMod", fontSize = 11.sp, color = ct.textSecondary)
                Text("${yMin.roundToInt()}", fontSize = 11.sp, color = ct.textSecondary)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 38.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf("12am", "4am", "8am", "12pm", "4pm", "8pm", "11pm").forEach {
                Text(it, fontSize = 10.sp, color = ct.textSecondary)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
        ) {
            ZoneLegendItem("Light", ct.zoneLight)
            ZoneLegendItem("Moderate", ct.zoneModerate)
            ZoneLegendItem("Vigorous", ct.zoneVigorous)
            ZoneLegendItem("Peak", ct.zonePeak)
        }
    }
}

@Composable
private fun ZoneLegendItem(label: String, color: Color) {
    val ct = LocalHealthChartTokens.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 11.sp, color = ct.textSecondary)
    }
}

/**
 * Clean horizontal progress bars for `Time in heart-rate zones`.
 */
@Composable
fun HrZoneBars(
    zones: List<HrZoneBucket>,
    modifier: Modifier = Modifier,
) {
    val ct = LocalHealthChartTokens.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        zones.forEach { z ->
            val col = when (z.zoneIndex) {
                3 -> ct.zonePeak
                2 -> ct.zoneVigorous
                1 -> ct.zoneModerate
                else -> ct.zoneLight
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${z.name} • ${z.percent}% • ${z.minutes} min",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = ct.textPrimary,
                    )
                    Text(z.rangeBpmText, fontSize = 11.sp, color = ct.textSecondary)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(ct.pillSurface),
                ) {
                    if (z.percent > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((z.percent / 100f).coerceIn(0.03f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(percent = 50))
                                .background(col),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Exact Google Health **Multi-Lane Connected Sleep Hypnogram** (`Total awake` pink, `REM` pale sky,
 * `Light` blue, `Deep` purple) with translucent vertical transition connectors.
 * Zero invented `Restlessness` lane!
 */
@Composable
fun MultiLaneHypnogram(
    data: SleepNightData,
    zoneId: ZoneId = ZoneId.systemDefault(),
    modifier: Modifier = Modifier,
) {
    val ct = LocalHealthChartTokens.current
    val locale = LocalLocale.current.platformLocale
    val timeFmt = remember(locale) { DateTimeFormatter.ofPattern("h:mm a", locale) }
    val totalSpan = (data.endMs - data.startMs).coerceAtLeast(1L)
    val startLabel = Instant.ofEpochMilli(data.startMs).atZone(zoneId).format(timeFmt).lowercase()
    val midLabel = Instant.ofEpochMilli(data.startMs + totalSpan / 2L).atZone(zoneId).format(timeFmt).lowercase()
    val endLabel = Instant.ofEpochMilli(data.endMs).atZone(zoneId).format(timeFmt).lowercase()

    val lanes = listOf(
        Triple("Total awake • ${TimeSeriesLoader.formatDuration(data.awakeMinutes)}", ct.sleepAwake, 0),
        Triple("REM • ${TimeSeriesLoader.formatDuration(data.remMinutes)}", ct.sleepRem, 1),
        Triple("Light • ${TimeSeriesLoader.formatDuration(data.lightMinutes)}", ct.sleepLight, 2),
        Triple("Deep • ${TimeSeriesLoader.formatDuration(data.deepMinutes)}", ct.sleepDeep, 3),
    )

    fun laneIndex(stage: Int): Int? = when (stage) {
        1, 7 -> 0
        6 -> 1
        4, 2 -> 2
        5 -> 3
        else -> null
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Exact pixel-aligned geometry so capsule tracks and connectors sit directly beneath each label
        val labelH = 22.dp
        val labelToTrackGap = 6.dp
        val trackH = 28.dp
        val betweenLanesGap = 18.dp
        val pitchDp = labelH + labelToTrackGap + trackH + betweenLanesGap
        val totalHeightDp = pitchDp * lanes.size - betweenLanesGap

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeightDp),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackPx = trackH.toPx()
                val labelOffsetPx = (labelH + labelToTrackGap).toPx()
                val pitchPx = pitchDp.toPx()

                fun yTopForLane(idx: Int): Float = labelOffsetPx + idx * pitchPx
                fun xForMs(ms: Long): Float = ((ms - data.startMs).toFloat() / totalSpan).coerceIn(0f, 1f) * size.width

                // Background rounded tracks
                lanes.forEachIndexed { idx, _ ->
                    val yTop = yTopForLane(idx)
                    drawRoundRect(
                        color = ct.sleepTrack,
                        topLeft = Offset(0f, yTop),
                        size = Size(size.width, trackPx),
                        cornerRadius = CornerRadius(trackPx / 2f, trackPx / 2f),
                    )
                }

                // Translucent vertical transition connectors between adjacent stage blocks
                var prevLane: Int? = null
                data.blocks.forEach { block ->
                    val lane = laneIndex(block.stageCode) ?: return@forEach
                    val bx = xForMs(block.startMs)
                    if (prevLane != null && prevLane != lane) {
                        val y1 = yTopForLane(prevLane!!) + trackPx / 2f
                        val y2 = yTopForLane(lane) + trackPx / 2f
                        drawLine(
                            color = lanes[lane].second.copy(alpha = 0.28f),
                            start = Offset(bx, y1),
                            end = Offset(bx, y2),
                            strokeWidth = 2.dp.toPx(),
                        )
                    }
                    prevLane = lane
                }

                // Rounded capsule stage blocks
                data.blocks.forEach { block ->
                    val lane = laneIndex(block.stageCode) ?: return@forEach
                    val l = xForMs(block.startMs)
                    val r = xForMs(block.endMs)
                    val yTop = yTopForLane(lane)
                    drawRoundRect(
                        color = lanes[lane].second,
                        topLeft = Offset(l, yTop),
                        size = Size((r - l).coerceAtLeast(3.dp.toPx()), trackPx),
                        cornerRadius = CornerRadius(trackPx / 2f, trackPx / 2f),
                    )
                }
            }
            Column {
                lanes.forEachIndexed { idx, (label, _, _) ->
                    Box(
                        modifier = Modifier.height(labelH),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = ct.textPrimary)
                    }
                    Spacer(Modifier.height(labelToTrackGap + trackH))
                    if (idx < lanes.lastIndex) {
                        Spacer(Modifier.height(betweenLanesGap))
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(startLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ct.textPrimary)
                Text("Time that you went to bed", fontSize = 10.sp, color = ct.textSecondary)
            }
            Text(midLabel, fontSize = 12.sp, color = ct.textSecondary)
            Column(horizontalAlignment = Alignment.End) {
                Text(endLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ct.textPrimary)
                Text("Time out of bed", fontSize = 10.sp, color = ct.textSecondary)
            }
        }
    }
}

/**
 * Exact Google Health **7 vertical stadium-pill exercise day checkmarks** (`S M T W T F S`).
 */
@Composable
fun ExerciseDayPillsRow(
    pills: List<ExerciseDayPill>,
    modifier: Modifier = Modifier,
) {
    val ct = LocalHealthChartTokens.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        pills.forEach { pill ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(if (pill.hasExercise) ct.exerciseTeal else ct.exerciseTealTrack)
                        .border(
                            width = if (pill.isToday) 1.5.dp else 0.dp,
                            color = if (pill.isToday) ct.textPrimary else Color.Transparent,
                            shape = RoundedCornerShape(percent = 50),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (pill.hasExercise) {
                        Text(
                            text = "✓",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ct.pillSelectedInk,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (pill.isToday) ct.pillSurface else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = pill.letter,
                        fontSize = 11.sp,
                        fontWeight = if (pill.isToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (pill.isToday) ct.textPrimary else ct.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * Clean paired systolic–diastolic vertical dot-connector chart for Blood Pressure (`E09`).
 */
@Composable
fun PairedBpRangeChart(
    points: List<BloodPressurePoint>,
    modifier: Modifier = Modifier,
) {
    val ct = LocalHealthChartTokens.current
    if (points.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth().height(170.dp), contentAlignment = Alignment.Center) {
            Text("No blood pressure readings cached", color = ct.textSecondary, fontSize = 13.sp)
        }
        return
    }
    val yMin = 50.0
    val yMax = maxOf(155.0, points.maxOf { it.systolic } + 12.0)
    val ySpan = yMax - yMin
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().height(170.dp)) {
            Canvas(modifier = Modifier.weight(1f).fillMaxHeight()) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 6.dp.toPx()), 0f)
                fun yFor(mmHg: Double): Float = size.height * (1f - ((mmHg - yMin) / ySpan).toFloat()).coerceIn(0f, 1f)
                // ACC/AHA subtle reference lines (120 systolic, 80 diastolic)
                drawLine(ct.inRangeGreen.copy(alpha = 0.5f), Offset(0f, yFor(120.0)), Offset(size.width, yFor(120.0)), 1.dp.toPx(), pathEffect = dash)
                drawLine(ct.linkAccent.copy(alpha = 0.45f), Offset(0f, yFor(80.0)), Offset(size.width, yFor(80.0)), 1.dp.toPx(), pathEffect = dash)
                val padX = 16.dp.toPx()
                val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                points.forEachIndexed { idx, pt ->
                    val x = if (points.size <= 1) size.width / 2f else padX + usableW * idx / (points.size - 1)
                    val sy = yFor(pt.systolic)
                    val dy = yFor(pt.diastolic)
                    drawLine(ct.textSecondary.copy(alpha = 0.7f), Offset(x, sy), Offset(x, dy), 2.5.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(ct.zonePeak, 4.5.dp.toPx(), Offset(x, sy))
                    drawCircle(ct.linkAccent, 4.5.dp.toPx(), Offset(x, dy))
                }
            }
            Column(
                modifier = Modifier.width(34.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                Text("${yMax.roundToInt()}", fontSize = 10.sp, color = ct.textSecondary)
                Text("120", fontSize = 10.sp, color = ct.inRangeGreen)
                Text("80", fontSize = 10.sp, color = ct.linkAccent)
                Text("50", fontSize = 10.sp, color = ct.textSecondary)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 34.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(points.first().axisLabel, fontSize = 10.sp, color = ct.textSecondary)
            if (points.size > 1) Text(points.last().axisLabel, fontSize = 10.sp, color = ct.textSecondary)
        }
    }
}

/**
 * Scrubbable intraday Glucose / CGM curve over ADA 70–180 mg/dL translucent target band (`E09`).
 */
@Composable
fun CgmTargetBandChart(
    points: List<GlucosePoint>,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ct = LocalHealthChartTokens.current
    if (points.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth().height(170.dp), contentAlignment = Alignment.Center) {
            Text("No glucose readings cached", color = ct.textSecondary, fontSize = 13.sp)
        }
        return
    }
    val yMin = minOf(55.0, points.minOf { it.mgDl } - 10.0)
    val yMax = maxOf(220.0, points.maxOf { it.mgDl } + 15.0)
    val ySpan = (yMax - yMin).coerceAtLeast(1.0)

    val latestPoints by rememberUpdatedState(points)
    val latestOnSelect by rememberUpdatedState(onSelectIndex)
    Row(modifier = modifier.fillMaxWidth().height(170.dp)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (latestPoints.isNotEmpty()) {
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * latestPoints.size).toInt().coerceIn(0, latestPoints.lastIndex)
                            latestOnSelect(idx)
                        }
                    }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures { change, _ ->
                        if (latestPoints.isNotEmpty()) {
                            val idx = ((change.position.x / size.width.coerceAtLeast(1)) * latestPoints.size).toInt().coerceIn(0, latestPoints.lastIndex)
                            latestOnSelect(idx)
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                fun yFor(mg: Double): Float = size.height * (1f - ((mg - yMin) / ySpan).toFloat()).coerceIn(0f, 1f)
                // ADA 70–180 mg/dL Target Band
                drawRect(
                    color = ct.inRangeBand,
                    topLeft = Offset(0f, yFor(180.0)),
                    size = Size(size.width, (yFor(70.0) - yFor(180.0)).coerceAtLeast(4f)),
                )
                val padX = 8.dp.toPx()
                val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                fun xFor(i: Int): Float = if (points.size <= 1) size.width / 2f else padX + usableW * i / (points.size - 1)
                val path = Path()
                points.forEachIndexed { i, p ->
                    val pos = Offset(xFor(i), yFor(p.mgDl))
                    if (i == 0) path.moveTo(pos.x, pos.y) else path.lineTo(pos.x, pos.y)
                }
                drawPath(path, ct.linkAccent, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                selectedIndex?.let { points.getOrNull(it) }?.let { sel ->
                    val sx = xFor(selectedIndex)
                    val sy = yFor(sel.mgDl)
                    drawLine(ct.scrubLine, Offset(sx, 0f), Offset(sx, size.height), 1.5.dp.toPx())
                    drawCircle(ct.canvas, 5.dp.toPx(), Offset(sx, sy))
                    drawCircle(ct.scrubLine, 5.dp.toPx(), Offset(sx, sy), style = Stroke(2.dp.toPx()))
                }
            }
        }
        Column(
            modifier = Modifier.width(36.dp).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End,
        ) {
            Text("${yMax.roundToInt()}", fontSize = 10.sp, color = ct.textSecondary)
            Text("180", fontSize = 10.sp, color = ct.inRangeGreen)
            Text("70", fontSize = 10.sp, color = ct.inRangeGreen)
            Text("${yMin.roundToInt()}", fontSize = 10.sp, color = ct.textSecondary)
        }
    }
}
