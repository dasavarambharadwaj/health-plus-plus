package io.github.dasavarambharadwaj.healthplusplus.features.charts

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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthChartTokens
import io.github.dasavarambharadwaj.healthplusplus.features.insights.EvidenceBottomSheetHost
import io.github.dasavarambharadwaj.healthplusplus.features.insights.EvidenceDisclosureUi
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitation
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.CitationId
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import kotlinx.coroutines.withContext

/**
 * Exact Google Health **`Breathing rate` Trend Detail Screen** (`E11.2`).
 * Powers every scalar/trend Health Connect metric (`BR`, `SpO2`, `RHR`, `HRV`, `Skin Temp`,
 * `Steps`, `Distance`, `Active Burn`, `Floors`, `VO2 Max`, `Weight`, `Body Fat`, etc.).
 */
@Composable
fun MetricTrendDetailScreen(
    kind: SeriesKind,
    timeSeriesLoader: TimeSeriesLoader,
    dispatchers: DispatcherProvider,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    sourceFilterKey: Any? = null,
    sourceFilterContent: (@Composable () -> Unit)? = null,
) {
    val ct = LocalHealthChartTokens.current
    var selectedRange by rememberSaveable(kind) { mutableStateOf(kind.defaultRanges.first()) }
    var periodOffset by rememberSaveable(kind, selectedRange) { mutableIntStateOf(0) }
    var selectedPointIdx by remember(kind, selectedRange, periodOffset) { mutableStateOf<Int?>(null) }
    var data by remember(kind) { mutableStateOf<MetricSeriesData?>(null) }
    var activeEvidence by remember { mutableStateOf<EvidenceDisclosureUi?>(null) }

    LaunchedEffect(kind, selectedRange, periodOffset, sourceFilterKey) {
        data = withContext(dispatchers.io) {
            runCatching { timeSeriesLoader.loadMetricSeries(kind, selectedRange, periodOffset) }.getOrNull()
        }
    }

    val disclosure = remember(kind) {
        val citeList = if (kind.citationUrl.isNotBlank()) {
            listOf(
                InstitutionalCitation(
                    id = CitationId("series_${kind.name.lowercase()}"),
                    title = kind.citationTitle.ifBlank { kind.title },
                    institution = kind.citationInstitution.ifBlank { "Health Connect Cache" },
                    referenceYear = 2026,
                    referenceUrl = kind.citationUrl,
                ),
            )
        } else emptyList()
        EvidenceDisclosureUi(
            title = kind.citationTitle.ifBlank { kind.title },
            ruleId = kind.name,
            summaryText = kind.citationSummary.ifBlank { "Displayed directly from your cached Health Connect records." },
            caveatText = "Educational reference only — not a medical diagnosis.",
            citations = citeList,
        )
    }

    val scrubbedPoint = selectedPointIdx?.let { data?.points?.getOrNull(it) }?.takeIf { it.value != null }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("metric_trend_screen_${kind.name.lowercase()}"),
        color = ct.canvas,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "td_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onBack, modifier = Modifier.testTag("metric_trend_back")) {
                            Text("←", fontSize = 20.sp, color = ct.textPrimary)
                        }
                        Text(
                            text = kind.title,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = ct.textPrimary,
                        )
                    }
                    LearnMoreLink(onClick = { activeEvidence = disclosure })
                }
            }

            if (sourceFilterContent != null) {
                item(key = "td_source_filter") {
                    sourceFilterContent()
                }
            }

            item(key = "td_range_pills") {
                TimeRangePills(
                    ranges = kind.defaultRanges,
                    selected = selectedRange,
                    onSelect = {
                        selectedRange = it
                        periodOffset = 0
                    },
                    useLongLabels = kind.defaultRanges.size <= 4,
                )
            }

            val loaded = data
            if (loaded != null) {
                item(key = "td_period_nav") {
                    PeriodNavRow(
                        periodLabel = loaded.periodLabel,
                        canAdvanceNext = loaded.canAdvanceNext,
                        onPrev = { periodOffset -= 1 },
                        onNext = { if (periodOffset < 0) periodOffset += 1 },
                        onReset = { periodOffset = 0 },
                    )
                }

                item(key = "td_hero") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = scrubbedPoint?.value?.let { TimeSeriesLoader.formatValue(it, kind.decimals) }
                                    ?: loaded.heroValueText,
                                fontSize = 40.sp,
                                fontWeight = FontWeight.Normal,
                                color = ct.textPrimary,
                                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                            )
                            Text(
                                text = if (scrubbedPoint != null) kind.unit else loaded.heroUnitText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = ct.textSecondary,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                            if (scrubbedPoint != null) {
                                Spacer(Modifier.weight(1f))
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(ct.pillSurface)
                                        .clickable(role = Role.Button) { selectedPointIdx = null },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("✕", fontSize = 13.sp, color = ct.textPrimary)
                                }
                            }
                        }
                        Text(
                            text = scrubbedPoint?.fullDateLabel ?: loaded.subtitle,
                            fontSize = 13.sp,
                            color = ct.textSecondary,
                        )
                    }
                }

                item(key = "td_chart") {
                    if (kind.isAdditive) {
                        MetricBarChart(
                            points = loaded.points,
                            accentColor = ct.exerciseTeal,
                            selectedIndex = selectedPointIdx,
                            onSelectIndex = { selectedPointIdx = it },
                        )
                    } else {
                        PersonalRangeLineChart(
                            points = loaded.points,
                            personalRange = loaded.personalRange,
                            decimals = kind.decimals,
                            selectedIndex = selectedPointIdx,
                            onSelectIndex = { selectedPointIdx = it },
                        )
                    }
                }

                if (loaded.breakdownRows.isNotEmpty()) {
                    item(key = "td_list_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = loaded.periodLabel,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ct.textPrimary,
                            )
                            Text(
                                text = "${kind.title} (${if (kind.isAdditive) "sum" else "avg"})",
                                fontSize = 13.sp,
                                color = ct.textSecondary,
                            )
                        }
                    }

                    items(loaded.breakdownRows, key = { "${it.epochMs}_${it.label}" }) { row ->
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(row.label, fontSize = 14.sp, color = ct.textPrimary)
                                Text(
                                    text = row.valueText,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ct.textPrimary,
                                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                )
                            }
                            HorizontalDivider(color = ct.divider)
                        }
                    }
                }
            }
        }
    }

    EvidenceBottomSheetHost(disclosure = activeEvidence, onDismiss = { activeEvidence = null })
}
