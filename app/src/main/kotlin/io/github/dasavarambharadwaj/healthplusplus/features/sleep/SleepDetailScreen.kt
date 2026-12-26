package io.github.dasavarambharadwaj.healthplusplus.features.sleep

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthChartTokens
import io.github.dasavarambharadwaj.healthplusplus.features.charts.FilterChipRow
import io.github.dasavarambharadwaj.healthplusplus.features.charts.LearnMoreLink
import io.github.dasavarambharadwaj.healthplusplus.features.charts.MetricBarChart
import io.github.dasavarambharadwaj.healthplusplus.features.charts.MultiLaneHypnogram
import io.github.dasavarambharadwaj.healthplusplus.features.charts.PeriodNavRow
import io.github.dasavarambharadwaj.healthplusplus.features.charts.SleepNightData
import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeRangePills
import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeRangePreset
import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeSeriesLoader
import io.github.dasavarambharadwaj.healthplusplus.features.insights.EvidenceBottomSheetHost
import io.github.dasavarambharadwaj.healthplusplus.features.insights.EvidenceDisclosureUi
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitationCatalog
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Exact Google Health **`Sleep` Detail Screen** (`E11.4`):
 * `D | W | M | 3M | Y`, `< > ↺`, `Sleep duration` + `Learn more`, hero duration & window,
 * multi-lane connected pill hypnogram (`Awake`, `REM`, `Light`, `Deep`), and
 * `Timeline | Benchmarks | 30-day average` chips. Zero Sleep Score (`INV-3`).
 */
@Composable
fun SleepDetailScreen(
    timeSeriesLoader: TimeSeriesLoader,
    dispatchers: DispatcherProvider,
    onBack: () -> Unit,
    zoneId: ZoneId = ZoneId.systemDefault(),
    modifier: Modifier = Modifier,
) {
    val ct = LocalHealthChartTokens.current
    var selectedRange by rememberSaveable { mutableStateOf(TimeRangePreset.DAY) }
    var periodOffset by rememberSaveable(selectedRange) { mutableIntStateOf(0) }
    var selectedChip by rememberSaveable { mutableIntStateOf(0) } // 0=Timeline, 1=Benchmarks, 2=30-day avg
    var selectedBarIdx by remember { mutableStateOf<Int?>(null) }
    var data by remember { mutableStateOf<SleepNightData?>(null) }
    var activeEvidence by remember { mutableStateOf<EvidenceDisclosureUi?>(null) }

    LaunchedEffect(selectedRange, periodOffset) {
        data = withContext(dispatchers.io) {
            runCatching { timeSeriesLoader.loadSleepData(selectedRange, periodOffset) }.getOrNull()
        }
    }

    val sleepDisclosure = remember {
        EvidenceDisclosureUi(
            title = "Sleep Duration & Efficiency",
            ruleId = "SLEEP_DURATION_EFF",
            summaryText = "Adults generally benefit from 7–9 hours of sleep. Efficiency = asleep ÷ time in bed (≥85% typical healthy reference).",
            caveatText = "Consumer wearables estimate sleep stages from motion and heart rate. No proprietary Sleep Score is computed.",
            citations = listOfNotNull(
                InstitutionalCitationCatalog.byId(InstitutionalCitationCatalog.AASM_SRS_SLEEP_2015),
                InstitutionalCitationCatalog.byId(InstitutionalCitationCatalog.NSF_QUALITY_2017),
            ),
        )
    }

    val locale = LocalLocale.current.platformLocale
    val timeFmt = remember(locale) { DateTimeFormatter.ofPattern("h:mm a", locale) }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("sleep_detail_screen"),
        color = ct.canvas,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "sl_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(onClick = onBack, modifier = Modifier.testTag("sleep_detail_back")) {
                        Text("←", fontSize = 20.sp, color = ct.textPrimary)
                    }
                    Text("Sleep", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = ct.textPrimary)
                }
            }

            item(key = "sl_range") {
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
                item(key = "sl_period_nav") {
                    PeriodNavRow(
                        periodLabel = loaded.periodLabel,
                        canAdvanceNext = loaded.canAdvanceNext,
                        onPrev = { periodOffset -= 1 },
                        onNext = { if (periodOffset < 0) periodOffset += 1 },
                        onReset = { periodOffset = 0 },
                    )
                }

                item(key = "sl_hero") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Sleep duration", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = ct.textPrimary)
                            LearnMoreLink(onClick = { activeEvidence = sleepDisclosure })
                        }
                        if (loaded.asleepMinutes > 0 && selectedRange == TimeRangePreset.DAY) {
                            val windowStr = "${Instant.ofEpochMilli(loaded.startMs).atZone(zoneId).format(timeFmt).lowercase()} – ${Instant.ofEpochMilli(loaded.endMs).atZone(zoneId).format(timeFmt).lowercase()}"
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = TimeSeriesLoader.formatDuration(loaded.asleepMinutes),
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = ct.textPrimary,
                                    style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                                )
                                Text(
                                    text = windowStr,
                                    fontSize = 14.sp,
                                    color = ct.textSecondary,
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )
                            }
                            val rangeText = if (loaded.efficiencyPct >= 85) "Your sleep efficiency is in range." else "Below the ≥85% typical reference."
                            Text(
                                text = "You spent ${TimeSeriesLoader.formatDuration(loaded.inBedMinutes)} in bed, with a sleep efficiency of ${loaded.efficiencyPct}%. $rangeText",
                                fontSize = 13.sp,
                                color = ct.textSecondary,
                            )
                        } else if (loaded.avg30DayMinutes != null && selectedRange != TimeRangePreset.DAY) {
                            Text(
                                text = "${TimeSeriesLoader.formatDuration(loaded.avg30DayMinutes)} avg",
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Normal,
                                color = ct.textPrimary,
                            )
                            Text(
                                text = "Average efficiency: ${loaded.avg30DayEfficiencyPct ?: 0}% (30-day window).",
                                fontSize = 13.sp,
                                color = ct.textSecondary,
                            )
                        } else {
                            Text(
                                text = if (!loaded.hasPermission) "No access" else "No data",
                                fontSize = 32.sp,
                                color = ct.textPrimary,
                            )
                            Text(
                                text = if (!loaded.hasPermission) "Grant Sleep permission in Health Connect." else "No cached sleep session for this night.",
                                fontSize = 13.sp,
                                color = ct.textSecondary,
                            )
                        }
                    }
                }

                if (selectedRange == TimeRangePreset.DAY && loaded.asleepMinutes > 0) {
                    item(key = "sl_chart_or_chip") {
                        when (selectedChip) {
                            0 -> if (loaded.hasStageDetails) {
                                MultiLaneHypnogram(data = loaded, zoneId = zoneId)
                            } else {
                                Surface(shape = RoundedCornerShape(18.dp), color = ct.card, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Sleep stage intervals were not provided for this session — showing total duration (${TimeSeriesLoader.formatDuration(loaded.asleepMinutes)}) and efficiency (${loaded.efficiencyPct}%).",
                                        fontSize = 13.sp,
                                        color = ct.textSecondary,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            }
                            1 -> SleepBenchmarksCard(loaded)
                            else -> SleepThirtyDayCard(loaded)
                        }
                    }

                    item(key = "sl_chips") {
                        FilterChipRow(
                            options = listOf("Timeline", "Benchmarks", "30-day average"),
                            selectedIndex = selectedChip,
                            onSelect = { selectedChip = it },
                        )
                    }
                } else if (loaded.weeklyBars.isNotEmpty()) {
                    item(key = "sl_bars") {
                        MetricBarChart(
                            points = loaded.weeklyBars,
                            accentColor = ct.sleepLight,
                            selectedIndex = selectedBarIdx,
                            onSelectIndex = { selectedBarIdx = it },
                        )
                    }
                }

                item(key = "sl_quality_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalDivider(color = ct.divider)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Sleep breakdown", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = ct.textPrimary)
                            LearnMoreLink(onClick = { activeEvidence = sleepDisclosure })
                        }
                        SleepStatRow("Sleep efficiency", "${loaded.efficiencyPct}%", "Typical ≥85%")
                        SleepStatRow("Deep sleep", TimeSeriesLoader.formatDuration(loaded.deepMinutes), "Restorative stage")
                        SleepStatRow("REM sleep", TimeSeriesLoader.formatDuration(loaded.remMinutes), "Typical ~20–25%")
                        SleepStatRow("Light sleep", TimeSeriesLoader.formatDuration(loaded.lightMinutes), "Baseline stage")
                        SleepStatRow("Total awake", TimeSeriesLoader.formatDuration(loaded.awakeMinutes), "Time awake in bed")
                    }
                }
            }
        }
    }

    EvidenceBottomSheetHost(disclosure = activeEvidence, onDismiss = { activeEvidence = null })
}

@Composable
private fun SleepBenchmarksCard(data: SleepNightData) {
    val ct = LocalHealthChartTokens.current
    val asleep = data.asleepMinutes.coerceAtLeast(1)
    val deepPct = ((data.deepMinutes * 100.0) / asleep).toInt()
    val remPct = ((data.remMinutes * 100.0) / asleep).toInt()
    val lightPct = ((data.lightMinutes * 100.0) / asleep).toInt()
    Surface(shape = RoundedCornerShape(20.dp), color = ct.card, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Open Adult Benchmarks (AASM / NSF)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ct.textPrimary)
            SleepStatRow("Duration", TimeSeriesLoader.formatDuration(data.asleepMinutes), "Ref: 7–9 h")
            SleepStatRow("Efficiency", "${data.efficiencyPct}%", "Ref: ≥85%")
            SleepStatRow("Deep %", "$deepPct%", "Ref: ~13–23%")
            SleepStatRow("REM %", "$remPct%", "Ref: ~20–25%")
            SleepStatRow("Light %", "$lightPct%", "Ref: ~50–60%")
        }
    }
}

@Composable
private fun SleepThirtyDayCard(data: SleepNightData) {
    val ct = LocalHealthChartTokens.current
    Surface(shape = RoundedCornerShape(20.dp), color = ct.card, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("30-Day Personal Average", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ct.textPrimary)
            SleepStatRow("Avg duration", data.avg30DayMinutes?.let(TimeSeriesLoader::formatDuration) ?: "—", "Tonight: ${TimeSeriesLoader.formatDuration(data.asleepMinutes)}")
            SleepStatRow("Avg efficiency", data.avg30DayEfficiencyPct?.let { "$it%" } ?: "—", "Tonight: ${data.efficiencyPct}%")
        }
    }
}

@Composable
private fun SleepStatRow(label: String, value: String, hint: String) {
    val ct = LocalHealthChartTokens.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(label, fontSize = 14.sp, color = ct.textPrimary)
            Text(hint, fontSize = 11.sp, color = ct.textSecondary)
        }
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = ct.textPrimary,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
        )
    }
}
