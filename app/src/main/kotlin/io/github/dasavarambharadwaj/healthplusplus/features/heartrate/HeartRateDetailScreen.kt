package io.github.dasavarambharadwaj.healthplusplus.features.heartrate

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthChartTokens
import io.github.dasavarambharadwaj.healthplusplus.features.charts.HeartRatePeriodData
import io.github.dasavarambharadwaj.healthplusplus.features.charts.HrRangeBar
import io.github.dasavarambharadwaj.healthplusplus.features.charts.HrZoneBars
import io.github.dasavarambharadwaj.healthplusplus.features.charts.InteractiveHrZoneChart
import io.github.dasavarambharadwaj.healthplusplus.features.charts.LearnMoreLink
import io.github.dasavarambharadwaj.healthplusplus.features.charts.PeriodNavRow
import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeRangePills
import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeRangePreset
import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeSeriesLoader
import io.github.dasavarambharadwaj.healthplusplus.features.insights.EvidenceBottomSheetHost
import io.github.dasavarambharadwaj.healthplusplus.features.insights.EvidenceDisclosureUi
import io.github.dasavarambharadwaj.healthplusplus.features.insights.LocalUserProfile
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitationCatalog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import kotlinx.coroutines.withContext
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Exact Google Health **`Heart rate` Detail Screen** (`E11.3`):
 * `D | W | M | 3M | Y`, `< > ↺`, interactive touch-scrubbing with white cursor + live BPM/time +
 * `✕` dismiss, dotted zone lines, dismissible accuracy card, and `Time in heart-rate zones` bars.
 */
@Composable
fun HeartRateDetailScreen(
    timeSeriesLoader: TimeSeriesLoader,
    profile: LocalUserProfile,
    dispatchers: DispatcherProvider,
    onBack: () -> Unit,
    zoneId: ZoneId = ZoneId.systemDefault(),
    modifier: Modifier = Modifier,
    sourceFilterKey: Any? = null,
    sourceFilterContent: (@Composable () -> Unit)? = null,
) {
    val ct = LocalHealthChartTokens.current
    var selectedRange by rememberSaveable { mutableStateOf(TimeRangePreset.DAY) }
    var periodOffset by rememberSaveable(selectedRange) { mutableIntStateOf(0) }
    var scrubbedIdx by remember(selectedRange, periodOffset) { mutableStateOf<Int?>(null) }
    var showAccuracyCard by rememberSaveable { mutableStateOf(true) }
    var data by remember { mutableStateOf<HeartRatePeriodData?>(null) }
    var activeEvidence by remember { mutableStateOf<EvidenceDisclosureUi?>(null) }

    LaunchedEffect(selectedRange, periodOffset, profile, sourceFilterKey) {
        data = withContext(dispatchers.io) {
            runCatching { timeSeriesLoader.loadHeartRateSeries(selectedRange, periodOffset, profile) }.getOrNull()
        }
    }

    val hrDisclosure = remember(data?.hrMaxSourceLabel, data?.hrMaxUsedBpm) {
        EvidenceDisclosureUi(
            title = "Heart Rate Zones & Accuracy",
            ruleId = "HR_ZONES",
            summaryText = "Zones use ${data?.hrMaxSourceLabel ?: "Tanaka"} (HRmax = ${data?.hrMaxUsedBpm ?: 190} bpm): Light 50–59%, Moderate 60–69%, Vigorous 70–84%, Peak ≥85%.",
            caveatText = "Optical wrist sensors can lag during brief sprints or loose fit. Non-diagnostic reference only.",
            citations = listOfNotNull(
                InstitutionalCitationCatalog.byId(InstitutionalCitationCatalog.TANAKA_HRMAX_2001),
                InstitutionalCitationCatalog.byId(InstitutionalCitationCatalog.AHA_THR_RHR),
            ),
        )
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("heart_rate_detail_screen"),
        color = ct.canvas,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "hr_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(onClick = onBack, modifier = Modifier.testTag("heart_rate_back")) {
                        Text("←", fontSize = 20.sp, color = ct.textPrimary)
                    }
                    Text(
                        text = "Heart rate",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = ct.textPrimary,
                    )
                }
            }

            if (sourceFilterContent != null) {
                item(key = "hr_source_filter") {
                    sourceFilterContent()
                }
            }

            item(key = "hr_range_pills") {
                TimeRangePills(
                    ranges = TimeRangePreset.entries,
                    selected = selectedRange,
                    onSelect = {
                        selectedRange = it
                        periodOffset = 0
                    },
                )
            }

            val loaded = data
            if (loaded != null) {
                item(key = "hr_period_nav") {
                    PeriodNavRow(
                        periodLabel = loaded.periodLabel,
                        canAdvanceNext = loaded.canAdvanceNext,
                        onPrev = { periodOffset -= 1 },
                        onNext = { if (periodOffset < 0) periodOffset += 1 },
                        onReset = { periodOffset = 0 },
                    )
                }

                val scrubbedSample = if (selectedRange == TimeRangePreset.DAY) {
                    scrubbedIdx?.let { loaded.daySamples.getOrNull(it) }
                } else null

                item(key = "hr_hero") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val heroMain = when {
                                scrubbedSample != null -> "${scrubbedSample.bpm}"
                                loaded.minBpm != null && loaded.maxBpm != null -> "${loaded.minBpm}–${loaded.maxBpm}"
                                else -> "No data"
                            }
                            Text(
                                text = heroMain,
                                fontSize = 40.sp,
                                fontWeight = FontWeight.Normal,
                                color = ct.textPrimary,
                                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                                modifier = Modifier.testTag("hr_hero_value"),
                            )
                            if (scrubbedSample != null || loaded.minBpm != null) {
                                Text(
                                    text = "bpm",
                                    fontSize = 16.sp,
                                    color = ct.textSecondary,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }
                            if (scrubbedSample != null) {
                                Spacer(Modifier.weight(1f))
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(ct.pillSurface)
                                        .clickable(role = Role.Button) { scrubbedIdx = null }
                                        .testTag("hr_scrub_dismiss"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("✕", fontSize = 13.sp, color = ct.textPrimary)
                                }
                            }
                        }
                        val subText = when {
                            scrubbedSample != null -> scrubbedSample.timeLabel
                            !loaded.hasPermission -> "Grant Heart Rate permission in Health Connect."
                            loaded.maxBpm != null -> {
                                val peakLabel = when {
                                    loaded.maxBpm >= loaded.hrMaxUsedBpm * 0.85 -> "peak"
                                    loaded.maxBpm >= loaded.hrMaxUsedBpm * 0.70 -> "vigorous"
                                    loaded.maxBpm >= loaded.hrMaxUsedBpm * 0.60 -> "moderate"
                                    else -> "light"
                                }
                                "High of ${loaded.maxBpm} BPM in $peakLabel zone"
                            }
                            else -> "No cached heart rate readings for this period."
                        }
                        Text(subText, fontSize = 13.sp, color = ct.textSecondary)
                    }
                }

                item(key = "hr_chart") {
                    if (selectedRange == TimeRangePreset.DAY) {
                        val sleepWin = if (loaded.sleepWindowStartMs != null && loaded.sleepWindowEndMs != null) {
                            loaded.sleepWindowStartMs to loaded.sleepWindowEndMs
                        } else null
                        InteractiveHrZoneChart(
                            samples = loaded.daySamples,
                            hrMaxBpm = loaded.hrMaxUsedBpm,
                            sleepWindow = sleepWin,
                            selectedSampleIndex = scrubbedIdx,
                            onSelectSample = { scrubbedIdx = it },
                            zoneId = zoneId,
                        )
                    } else {
                        HrMinMaxRangeChart(bars = loaded.rangeBars)
                    }
                }

                if (showAccuracyCard) {
                    item(key = "hr_accuracy_card") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = ct.card,
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "ⓘ  About heart rate accuracy",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = ct.textPrimary,
                                    )
                                    Text(
                                        text = "✕",
                                        fontSize = 14.sp,
                                        color = ct.textSecondary,
                                        modifier = Modifier
                                            .clickable(role = Role.Button) { showAccuracyCard = false }
                                            .padding(4.dp),
                                    )
                                }
                                Text(
                                    text = "To get the most reliable readings, check that your watch is snug on your wrist.",
                                    fontSize = 13.sp,
                                    color = ct.textSecondary,
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    OutlinedButton(onClick = { activeEvidence = hrDisclosure }) {
                                        Text("Learn more", color = ct.linkAccent)
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "hr_zones") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Time in heart-rate zones",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ct.textPrimary,
                            )
                            LearnMoreLink(onClick = { activeEvidence = hrDisclosure })
                        }
                        Text(
                            text = "Zones are estimated from ${loaded.hrMaxSourceLabel} (HRmax ${loaded.hrMaxUsedBpm} bpm).",
                            fontSize = 12.sp,
                            color = ct.textSecondary,
                        )
                        HrZoneBars(zones = loaded.zoneBuckets)
                    }
                }
            }
        }
    }

    EvidenceBottomSheetHost(disclosure = activeEvidence, onDismiss = { activeEvidence = null })
}

@Composable
private fun HrMinMaxRangeChart(bars: List<HrRangeBar>) {
    val ct = LocalHealthChartTokens.current
    val mins = bars.mapNotNull { it.minBpm }
    val maxs = bars.mapNotNull { it.maxBpm }
    if (mins.isEmpty() || maxs.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
            Text("No heart rate data for this period", color = ct.textSecondary, fontSize = 14.sp)
        }
        return
    }
    val yMin = (mins.minOrNull()!! - 10).coerceAtLeast(30).toDouble()
    val yMax = (maxs.maxOrNull()!! + 10).toDouble()
    val ySpan = (yMax - yMin).coerceAtLeast(1.0)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().height(195.dp)) {
            Canvas(modifier = Modifier.weight(1f).fillMaxHeight()) {
                val n = bars.size.coerceAtLeast(1)
                val slotW = size.width / n
                val strokeW = (slotW * 0.34f).coerceIn(3.dp.toPx(), 10.dp.toPx())
                fun yFor(bpm: Int): Float = size.height * (1f - ((bpm - yMin) / ySpan).toFloat()).coerceIn(0f, 1f)
                bars.forEachIndexed { idx, b ->
                    val lo = b.minBpm ?: return@forEachIndexed
                    val hi = b.maxBpm ?: return@forEachIndexed
                    val x = slotW * idx + slotW / 2f
                    drawLine(
                        color = ct.zoneLight,
                        start = Offset(x, yFor(hi)),
                        end = Offset(x, yFor(lo)),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round,
                    )
                    b.avgBpm?.let { avg ->
                        drawCircle(color = ct.textPrimary, radius = 2.5.dp.toPx(), center = Offset(x, yFor(avg.roundToInt())))
                    }
                }
            }
            Column(
                modifier = Modifier.width(34.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                Text("${yMax.roundToInt()}", fontSize = 11.sp, color = ct.textSecondary)
                Text("${((yMax + yMin) / 2).roundToInt()}", fontSize = 11.sp, color = ct.textSecondary)
                Text("${yMin.roundToInt()}", fontSize = 11.sp, color = ct.textSecondary)
            }
        }
        Spacer(Modifier.height(6.dp))
        val stride = (bars.size / 7).coerceAtLeast(1)
        Row(modifier = Modifier.fillMaxWidth().padding(end = 34.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            bars.forEachIndexed { idx, b ->
                if (bars.size <= 7 || idx % stride == 0 || idx == bars.lastIndex) {
                    Text(
                        text = b.label,
                        fontSize = 11.sp,
                        fontWeight = if (b.isToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (b.isToday) ct.textPrimary else ct.textSecondary,
                    )
                }
            }
        }
    }
}
