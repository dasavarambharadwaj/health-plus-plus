package io.github.dasavarambharadwaj.healthplusplus.features.vitals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthChartTokens
import io.github.dasavarambharadwaj.healthplusplus.features.charts.SeriesKind
import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeSeriesLoader
import io.github.dasavarambharadwaj.healthplusplus.features.charts.VitalSparkCardData
import io.github.dasavarambharadwaj.healthplusplus.features.charts.VitalsSparklineCard
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import kotlinx.coroutines.withContext

/**
 * Exact Google Health **`Vitals` Hub** (`Tracked metrics`):
 * vertical stack of calm matte `#1A1D1F` cards, each showing today's value (or `No data`) on the
 * left and a real 7-day personal-range mini sparkline on the right (`E11.2`).
 */
@Composable
fun VitalsHubScreen(
    timeSeriesLoader: TimeSeriesLoader,
    dispatchers: DispatcherProvider,
    onOpenSeries: (SeriesKind) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    sourceFilterKey: Any? = null,
    sourceFilterContent: (@Composable () -> Unit)? = null,
) {
    val ct = LocalHealthChartTokens.current
    var cards by remember { mutableStateOf<List<VitalSparkCardData>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(timeSeriesLoader, sourceFilterKey) {
        isLoading = true
        cards = withContext(dispatchers.io) {
            runCatching { timeSeriesLoader.loadVitalsHub() }.getOrDefault(emptyList())
        }
        isLoading = false
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("vitals_hub_screen"),
        color = ct.canvas,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "vh_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(onClick = onBack, modifier = Modifier.testTag("vitals_hub_back")) {
                        Text("←", fontSize = 20.sp, color = ct.textPrimary)
                    }
                    Text(
                        text = "Vitals",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                        color = ct.textPrimary,
                    )
                }
            }
            if (sourceFilterContent != null) {
                item(key = "vh_source_filter") {
                    sourceFilterContent()
                }
            }
            item(key = "vh_section") {
                Text(
                    text = "Tracked metrics",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = ct.textPrimary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                )
            }
            if (isLoading) {
                item(key = "vh_loading") {
                    Text("Loading cached vitals…", fontSize = 13.sp, color = ct.textSecondary)
                }
            } else {
                items(cards, key = { it.kind.name }) { card ->
                    VitalsSparklineCard(
                        data = card,
                        onClick = { onOpenSeries(card.kind) },
                    )
                }
            }
        }
    }
}
