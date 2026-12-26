package io.github.dasavarambharadwaj.healthplusplus.features.explore

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.components.BackArrowButton
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthRadii
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthColors
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthFocusColors
import io.github.dasavarambharadwaj.healthplusplus.features.common.FriendlyLabels
import io.github.dasavarambharadwaj.healthplusplus.features.insights.BaselineRangeTrack
import io.github.dasavarambharadwaj.healthplusplus.features.insights.CitationFootnotePill
import io.github.dasavarambharadwaj.healthplusplus.features.insights.Epic2InsightSnapshot
import io.github.dasavarambharadwaj.healthplusplus.features.insights.EvidenceBottomSheetHost
import io.github.dasavarambharadwaj.healthplusplus.features.insights.EvidenceDisclosureUi
import io.github.dasavarambharadwaj.healthplusplus.features.insights.InsufficientBaselineBar
import io.github.dasavarambharadwaj.healthplusplus.features.insights.payload
import io.github.dasavarambharadwaj.healthplusplus.features.insights.summaryText
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.SleepRules
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Locked **`V4` — Stacked Hypnogram & Vitals Waterfall** (`E07`, rules `#5–#17`, `#32–#33`).
 * Zero Sleep Score, zero Readiness Score, zero Fitness Age (`INV-3`).
 */
@Composable
fun SleepRecoveryCardioScreen(
    snapshot: Epic2InsightSnapshot?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHealthColors.current
    val focusColors = LocalHealthFocusColors.current
    var activeEvidence by remember { mutableStateOf<EvidenceDisclosureUi?>(null) }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("sleep_recovery_cardio_screen"),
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
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BackArrowButton(onClick = onBack, modifier = Modifier.testTag("sleep_recovery_back"))
                    Text(
                        text = "Sleep, Recovery & Cardio",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            // Unweighted recovery summary pill (Zero black-box score!)
            item(key = "unweighted_summary") {
                val summary = snapshot?.recoverySummary
                val payload = summary?.payload
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = focusColors.blue.track,
                    modifier = Modifier.fillMaxWidth(),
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
                            Text(
                                text = "UNWEIGHTED RECOVERY SIGNALS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = focusColors.blue.bright,
                            )
                            if (summary != null) {
                                CitationFootnotePill(
                                    label = "Plews 2013",
                                    onClick = {
                                        activeEvidence = EvidenceDisclosureUi.fromCitationIds(
                                            title = "Unweighted Recovery Summary",
                                            ruleId = summary.ruleId.value,
                                            summaryText = summary.summaryText,
                                            citationIds = summary.citationIds,
                                            windowNote = "30d personal rolling baselines · Requires ≥2 available signals · Zero weighted score.",
                                        )
                                    },
                                )
                            }
                        }
                        Text(
                            text = if (payload != null) {
                                "${payload.inRangeCount} of ${payload.availableCount} in 30d range"
                            } else {
                                "Building personal baselines"
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // V4 Stacked Hypnogram + Overnight HR + HRV Waterfall
            item(key = "waterfall") {
                val session = snapshot?.latestSleepSession
                val durPayload = snapshot?.sleepDuration?.payload
                val effPayload = snapshot?.sleepEfficiency?.payload
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sleep_waterfall_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = durPayload?.let { formatMinutesHm(it.durationMinutes) } ?: "No sleep cached",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = effPayload?.let { "Efficiency ${it.efficiencyPct.roundToInt()}% · ${it.band.label}" }
                                        ?: "Grant sleep access to view stages",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary,
                                )
                            }
                            snapshot?.sleepDuration?.let { eval ->
                                CitationFootnotePill(
                                    label = "AASM 2015",
                                    onClick = {
                                        activeEvidence = EvidenceDisclosureUi.fromCitationIds(
                                            title = "Sleep Duration & Staging",
                                            ruleId = eval.ruleId.value,
                                            summaryText = eval.summaryText,
                                            citationIds = eval.citationIds,
                                            caveatText = "Consumer wearables average ~62% agreement vs lab polysomnography (Schyvens et al. 2024).",
                                        )
                                    },
                                )
                            }
                        }
                        if (session != null && session.stages.isNotEmpty()) {
                            Text(
                                text = "HYPNOGRAM",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = colors.inkSecondary,
                            )
                            HypnogramCanvas(
                                session = session,
                                lightColor = focusColors.purple.fill,
                                deepColor = focusColors.blue.bright,
                                remColor = focusColors.purple.bright,
                                awakeColor = colors.inkSecondary.copy(alpha = 0.55f),
                            )
                        }
                        val hrPoints = snapshot?.latestSleepHrPoints.orEmpty()
                        if (hrPoints.size >= 2) {
                            Text(
                                text = "OVERNIGHT HR (${hrPoints.min()}–${hrPoints.max()} bpm)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = colors.inkSecondary,
                            )
                            SparklineCanvas(
                                values = hrPoints.map { it.toDouble() },
                                lineColor = focusColors.blue.bright,
                            )
                        }
                        val hrvPoints = snapshot?.latestSleepHrvPoints.orEmpty()
                        if (hrvPoints.size >= 2) {
                            Text(
                                text = "OVERNIGHT HRV (rMSSD)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = colors.inkSecondary,
                            )
                            SparklineCanvas(
                                values = hrvPoints,
                                lineColor = focusColors.teal.bright,
                            )
                        }
                    }
                }
            }

            // HRV lnRMSSD Baseline Card
            item(key = "hrv_card") {
                val hrv = snapshot?.hrvBaseline
                val p = hrv?.payload
                MetricBandCard(
                    kicker = "HRV · lnRMSSD (±0.5 SD SWC)",
                    valueText = p?.let { "${formatOneDec(it.latestMs)} ms" } ?: "—",
                    badgeText = p?.position?.label ?: "Building",
                    accent = focusColors.blue.bright,
                    citeLabel = "Plews 2013",
                    onCite = if (hrv != null) {
                        {
                            activeEvidence = EvidenceDisclosureUi.fromCitationIds(
                                title = "HRV lnRMSSD Personal Baseline",
                                ruleId = hrv.ruleId.value,
                                summaryText = hrv.summaryText,
                                citationIds = hrv.citationIds,
                                windowNote = "7d rolling mean vs 30d mean ± 0.5 SD (SWC).",
                            )
                        }
                    } else null,
                ) {
                    if (p != null) {
                        val low = p.expSwcLowMs ?: (p.latestMs * 0.8)
                        val high = p.expSwcHighMs ?: (p.latestMs * 1.2)
                        val span = ((high - low) * 2.0).coerceAtLeast(1.0)
                        val min = low - span * 0.25
                        val marker = ((p.latestMs - min) / span).toFloat()
                        BaselineRangeTrack(marker, 0.25f, 0.75f, focusColors.blue.bright)
                    } else {
                        InsufficientBaselineBar(0, 14, "30d baseline (min 14 nights)")
                    }
                }
            }

            // RHR + Skin Temp + Resp Rate row
            item(key = "recovery_trio") {
                val rhr = snapshot?.rhrBaseline
                val skin = snapshot?.skinTempBaseline
                val resp = snapshot?.respRateBaseline
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompactVitalCard(
                        title = "RHR",
                        value = rhr?.payload?.let { "${it.latestBpm.roundToInt()} bpm" } ?: "—",
                        sub = rhr?.payload?.position?.label ?: "—",
                        accent = focusColors.blue.bright,
                        modifier = Modifier.weight(1f),
                    )
                    CompactVitalCard(
                        title = "TEMP (${skin?.payload?.location?.name ?: "SITE"})",
                        value = skin?.payload?.let { formatSigned(it.deltaC, "°C") } ?: "—",
                        sub = skin?.payload?.position?.label ?: "—",
                        accent = focusColors.teal.bright,
                        modifier = Modifier.weight(1f),
                    )
                    CompactVitalCard(
                        title = "RESP",
                        value = resp?.payload?.let { formatOneDec(it.latestRate) } ?: "—",
                        sub = resp?.payload?.position?.label ?: "—",
                        accent = focusColors.amber.bright,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // SRI & Mindfulness
            item(key = "sri_card") {
                val sri = snapshot?.sleepRegularity
                val mindful = snapshot?.mindfulnessWeekly
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = focusColors.purple.track,
                    modifier = Modifier.fillMaxWidth(),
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
                            Text(
                                text = "SLEEP REGULARITY (SRI) & MINDFULNESS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = focusColors.purple.bright,
                            )
                            sri?.let { eval ->
                                CitationFootnotePill(
                                    label = "Windred 2024",
                                    onClick = {
                                        activeEvidence = EvidenceDisclosureUi.fromCitationIds(
                                            title = "Sleep Regularity Index",
                                            ruleId = eval.ruleId.value,
                                            summaryText = eval.summaryText,
                                            citationIds = eval.citationIds,
                                            windowNote = "Closed-form SRI [-100, 100] requiring ≥5 consecutive night pairs.",
                                        )
                                    },
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = sri?.payload?.let { "SRI ${it.sriScore.roundToInt()}" } ?: "Needs 5 nights",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = mindful?.payload?.let { "${it.sessionCount} sessions · ${it.totalMinutes.roundToInt()}m" } ?: "0 sessions",
                                style = MaterialTheme.typography.bodySmall,
                                color = focusColors.purple.bright,
                            )
                        }
                    }
                }
            }

            // Cardio: VO2max FRIEND 2022 + Tanaka HRmax
            item(key = "cardio_card") {
                val vo2 = snapshot?.vo2Max
                val hrmax = snapshot?.hrMaxEstimate
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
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
                                text = "CARDIO · VO2 MAX & HRmax",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = colors.inkSecondary,
                            )
                            vo2?.let { eval ->
                                CitationFootnotePill(
                                    label = "FRIEND 2022",
                                    onClick = {
                                        activeEvidence = EvidenceDisclosureUi.fromCitationIds(
                                            title = "VO2 Max & Tanaka HRmax",
                                            ruleId = eval.ruleId.value,
                                            summaryText = eval.summaryText,
                                            citationIds = eval.citationIds + hrmax?.citationIds.orEmpty(),
                                            caveatText = "Wearable VO2max differs from lab CPET; Tanaka HRmax has ±10–11 bpm SEE.",
                                        )
                                    },
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = vo2?.payload?.let { "${formatOneDec(it.latestVo2)} mL/kg" } ?: "—",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = focusColors.teal.bright,
                                )
                                Text(
                                    text = vo2?.payload?.friendMedian?.let { "Median ref ${formatOneDec(it)}" } ?: "Set age/sex in You",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = hrmax?.payload?.let { "${it.hrMaxBpm.roundToInt()} bpm" } ?: "—",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = hrmax?.payload?.source ?: "Set age in You",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    EvidenceBottomSheetHost(disclosure = activeEvidence, onDismiss = { activeEvidence = null })
}

@Composable
private fun HypnogramCanvas(
    session: SleepRules.SleepSessionData,
    lightColor: Color,
    deepColor: Color,
    remColor: Color,
    awakeColor: Color,
) {
    val startMs = session.startTime.toEpochMilli().toFloat()
    val totalMs = (session.endTime.toEpochMilli() - session.startTime.toEpochMilli()).coerceAtLeast(1L).toFloat()
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
    ) {
        session.stages.forEach { seg ->
            val segStart = seg.startTime ?: return@forEach
            val segEnd = seg.endTime ?: return@forEach
            val x = ((segStart.toEpochMilli() - startMs) / totalMs).coerceIn(0f, 1f) * size.width
            val w = (((segEnd.toEpochMilli() - segStart.toEpochMilli()) / totalMs).coerceIn(0.01f, 1f) * size.width)
            val (yFrac, color) = when (seg.stageType) {
                SleepRules.SleepStageType.AWAKE, SleepRules.SleepStageType.AWAKE_IN_BED, SleepRules.SleepStageType.OUT_OF_BED -> 0.04f to awakeColor
                SleepRules.SleepStageType.REM -> 0.24f to remColor
                SleepRules.SleepStageType.LIGHT, SleepRules.SleepStageType.SLEEPING -> 0.50f to lightColor
                SleepRules.SleepStageType.DEEP -> 0.74f to deepColor
                SleepRules.SleepStageType.UNKNOWN -> 0.50f to awakeColor.copy(alpha = 0.25f)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, size.height * yFrac),
                size = Size(w.coerceAtLeast(3f), size.height * 0.22f),
                cornerRadius = CornerRadius(6f, 6f),
            )
        }
    }
}

@Composable
fun SparklineCanvas(
    values: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp),
    ) {
        if (values.size < 2) return@Canvas
        val min = values.min()
        val max = values.max()
        val span = (max - min).takeIf { it > 0.0 } ?: 1.0
        val step = size.width / (values.size - 1).coerceAtLeast(1)
        val path = Path()
        values.forEachIndexed { idx, v ->
            val x = idx * step
            val norm = ((v - min) / span).toFloat()
            val y = size.height * (1f - norm * 0.8f - 0.1f)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 4.5f, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun MetricBandCard(
    kicker: String,
    valueText: String,
    badgeText: String,
    accent: Color,
    citeLabel: String,
    onCite: (() -> Unit)?,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(HealthRadii.Large),
        color = MaterialTheme.colorScheme.surfaceContainer,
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
                    text = kicker,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = LocalHealthColors.current.inkSecondary,
                )
                if (onCite != null) {
                    CitationFootnotePill(label = citeLabel, onClick = onCite)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .background(accent.copy(alpha = 0.18f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = accent,
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun CompactVitalCard(
    title: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(HealthRadii.Medium),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                color = accent,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = LocalHealthColors.current.inkSecondary,
                maxLines = 1,
            )
        }
    }
}

private fun formatMinutesHm(minutes: Double): String {
    val total = minutes.roundToInt().coerceAtLeast(0)
    return "${total / 60}h ${total % 60}m"
}

private fun formatOneDec(v: Double): String = String.format(Locale.US, "%.1f", v)

private fun formatSigned(v: Double, unit: String): String =
    (if (v > 0.0) "+" else "") + String.format(Locale.US, "%.2f", v) + unit
