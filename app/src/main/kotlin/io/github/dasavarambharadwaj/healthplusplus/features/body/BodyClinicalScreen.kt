package io.github.dasavarambharadwaj.healthplusplus.features.body

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthRadii
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthColors
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthFocusColors
import io.github.dasavarambharadwaj.healthplusplus.features.insights.CitationFootnotePill
import io.github.dasavarambharadwaj.healthplusplus.features.insights.Epic2InsightSnapshot
import io.github.dasavarambharadwaj.healthplusplus.features.insights.EvidenceBottomSheetHost
import io.github.dasavarambharadwaj.healthplusplus.features.insights.EvidenceDisclosureUi
import io.github.dasavarambharadwaj.healthplusplus.features.insights.LocalUserProfile
import io.github.dasavarambharadwaj.healthplusplus.features.insights.UrgentReferenceBanner
import io.github.dasavarambharadwaj.healthplusplus.features.insights.payload
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.ClinicalReferenceRules
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Locked **`B1` — Vibrant Gauge Grid** (`E09`, rules `#16`, `#22–#33`).
 * Ultra-visual, minimal-text design: arcs, sparklines, glowing dot scales, and stacked CGM bars.
 * Caveats & institutional citations live inside the quiet `ⓘ` bottom sheet (`INV-3`, `INV-4`).
 */
@Composable
fun BodyClinicalScreen(
    snapshot: Epic2InsightSnapshot?,
    profile: LocalUserProfile,
    onToggleCycle: (Boolean) -> Unit,
    onToggleNutrition: (Boolean) -> Unit,
    onToggleFhir: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHealthColors.current
    val focus = LocalHealthFocusColors.current
    var activeEvidence by remember { mutableStateOf<EvidenceDisclosureUi?>(null) }

    val bp = snapshot?.bpRef
    val spo2 = snapshot?.spo2Ref
    val temp = snapshot?.bodyTempRef
    val glucose = snapshot?.glucoseRef
    val cgm = snapshot?.cgmTir

    val urgentNotice = buildList {
        if (bp?.payload?.category == ClinicalReferenceRules.BpCategory.SEVERE_CRISIS) {
            add("BP >180/120 mmHg — re-check & consult a clinician promptly.")
        }
        if (spo2?.payload?.band == ClinicalReferenceRules.Spo2Band.SEVERELY_LOW) {
            add("SpO2 <90% — verify sensor fit & consult a clinician promptly.")
        }
        if (!glucose?.payload?.lowAlert.isNullOrBlank()) {
            add("Glucose <70 mg/dL — verify reading & follow clinician guidance.")
        }
        if (temp?.payload?.feverRefFlag == true) {
            add("Temperature ≥38.0°C (100.4°F) — educational fever reference.")
        }
    }.firstOrNull()

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("body_clinical_screen"),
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
                    TextButton(onClick = onBack, modifier = Modifier.testTag("body_clinical_back")) {
                        Text("‹ Explore")
                    }
                    Text(
                        text = "Vitals",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    CitationFootnotePill(
                        label = "Refs",
                        onClick = {
                            val c = (bp?.citationIds.orEmpty() + spo2?.citationIds.orEmpty() + glucose?.citationIds.orEmpty()).distinct()
                            activeEvidence = EvidenceDisclosureUi.fromCitationIds(
                                title = "Clinical Reference Ranges",
                                ruleId = "E09 · #22–#33",
                                summaryText = "Educational reference bands only — never diagnoses, screenings, or medical advice.",
                                citationIds = c,
                                caveatText = "AHA/ACC 2025 BP · WHO SpO2 · ADA 2026 Glucose/CGM · Geneva 2019 site-locked Temp · Gallagher 2000 BIA caveat.",
                            )
                        },
                    )
                }
            }

            if (urgentNotice != null) {
                item(key = "urgent") { UrgentReferenceBanner(message = urgentNotice) }
            }

            // Hero BP Gauge Card
            item(key = "bp_hero") {
                val p = bp?.payload
                val sys = p?.systolic?.roundToInt()
                val dia = p?.diastolic?.roundToInt()
                val markerFrac = when {
                    sys == null -> 0.2f
                    sys < 120 -> 0.16f
                    sys < 130 -> 0.38f
                    sys < 140 -> 0.62f
                    else -> 0.88f
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(HealthRadii.Large))
                        .background(Brush.linearGradient(listOf(focus.blue.track, MaterialTheme.colorScheme.surfaceContainer)))
                        .padding(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "BLOOD PRESSURE",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                color = focus.blue.bright,
                            )
                            Text(
                                text = p?.category?.label?.substringBefore(" (") ?: "—",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF69E693),
                            )
                        }
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (sys != null && dia != null) "$sys/$dia" else "—",
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text("mmHg", style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary)
                        }
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxWidth().height(16.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            val w = maxWidth
                            Row(
                                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(percent = 50)),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF69E693)))
                                Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFFCA3A)))
                                Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFFA25C)))
                                Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFF8A80)))
                            }
                            if (sys != null) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = (w * markerFrac) - 8.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color.White),
                                )
                            }
                        }
                    }
                }
            }

            // SpO2 Radial Arc + Temp Pill Gauge
            item(key = "spo2_temp") {
                val spPct = spo2?.payload?.latestPct
                val tempC = temp?.payload?.tempC
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(HealthRadii.Large),
                        color = focus.teal.track,
                        modifier = Modifier.weight(1f).height(126.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "SpO2",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                color = focus.teal.bright,
                            )
                            Box(contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.size(width = 108.dp, height = 62.dp)) {
                                    val stroke = Stroke(width = 14f, cap = StrokeCap.Round)
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.14f),
                                        startAngle = 180f,
                                        sweepAngle = 180f,
                                        useCenter = false,
                                        topLeft = Offset(10f, 8f),
                                        size = Size(size.width - 20f, size.height * 1.6f),
                                        style = stroke,
                                    )
                                    val frac = ((spPct ?: 0.0) / 100.0).coerceIn(0.0, 1.0).toFloat()
                                    drawArc(
                                        color = focus.teal.bright,
                                        startAngle = 180f,
                                        sweepAngle = 180f * frac,
                                        useCenter = false,
                                        topLeft = Offset(10f, 8f),
                                        size = Size(size.width - 20f, size.height * 1.6f),
                                        style = stroke,
                                    )
                                }
                                Text(
                                    text = spPct?.let { "${it.roundToInt()}%" } ?: "—",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(top = 18.dp),
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(HealthRadii.Large),
                        color = focus.amber.track,
                        modifier = Modifier.weight(1f).height(126.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "TEMP · ${temp?.payload?.location?.name ?: "SITE"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                color = focus.amber.bright,
                            )
                            Text(
                                text = tempC?.let { "${String.format(Locale.US, "%.1f", it)}°C" } ?: "—",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(percent = 50)),
                            ) {
                                Box(Modifier.weight(0.65f).fillMaxHeight().background(Color(0xFF69E693)))
                                Box(Modifier.weight(0.35f).fillMaxHeight().background(Color(0xFFFF8A80).copy(alpha = 0.45f)))
                            }
                        }
                    }
                }
            }

            // Weight Area Sparkline + BMI/BF Dual Bars
            item(key = "weight_bmi_bf") {
                val wt = snapshot?.weightTrend?.payload
                val bmi = snapshot?.bmiRef?.payload
                val bf = snapshot?.bodyFatRef?.payload
                val pts = snapshot?.recentWeightPointsKg.orEmpty()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(HealthRadii.Large),
                        color = focus.purple.track,
                        modifier = Modifier.weight(1f).height(128.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "WEIGHT",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                color = focus.purple.bright,
                            )
                            Text(
                                text = wt?.let { "${String.format(Locale.US, "%.1f", it.latestKg)} kg" } ?: "—",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (pts.size >= 2) {
                                AreaSparklineCanvas(values = pts, color = focus.purple.bright)
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(HealthRadii.Large),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.weight(1f).height(128.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "BMI · BF%",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                color = colors.inkSecondary,
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(bmi?.let { String.format(Locale.US, "%.1f", it.bmi) } ?: "—", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                                Text(bf?.let { "${String.format(Locale.US, "%.1f", it.latestPct)}%" } ?: "—", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = focus.teal.bright)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(percent = 50)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                                    Box(Modifier.fillMaxWidth(((bmi?.bmi ?: 0.0) / 40.0).toFloat().coerceIn(0f, 1f)).fillMaxHeight().background(Color(0xFF69E693)))
                                }
                                Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(percent = 50)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                                    Box(Modifier.fillMaxWidth(((bf?.latestPct ?: 0.0) / 40.0).toFloat().coerceIn(0f, 1f)).fillMaxHeight().background(focus.teal.bright))
                                }
                            }
                        }
                    }
                }
            }

            // Lean / Bone / Water 3-up strip
            item(key = "comp_strip") {
                val lean = snapshot?.leanTrend?.payload
                val bone = snapshot?.boneTrend?.payload
                val water = snapshot?.waterTrend?.payload
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                    ) {
                        CompPill("Lean", lean?.latestKg?.let { "${String.format(Locale.US, "%.1f", it)} kg" } ?: "—")
                        CompPill("Bone", bone?.latestKg?.let { "${String.format(Locale.US, "%.2f", it)} kg" } ?: "—")
                        CompPill("Water", water?.latestKg?.let { "${String.format(Locale.US, "%.1f", it)} kg" } ?: "—")
                    }
                }
            }

            // CGM Time-in-Range Stacked Bar (only when interstitial data meets density gate)
            cgm?.payload?.let { p ->
                item(key = "cgm_tir") {
                    Surface(
                        shape = RoundedCornerShape(HealthRadii.Large),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.width(18.dp).height(58.dp).clip(RoundedCornerShape(percent = 50)),
                            ) {
                                if (p.tar180Pct > 0) Box(Modifier.weight(p.tar180Pct.toFloat()).fillMaxWidth().background(Color(0xFFFFA25C)))
                                if (p.tirPct > 0) Box(Modifier.weight(p.tirPct.toFloat()).fillMaxWidth().background(Color(0xFF69E693)))
                                if (p.tbr70Pct > 0) Box(Modifier.weight(p.tbr70Pct.toFloat()).fillMaxWidth().background(Color(0xFFFF8A80)))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("CGM 14D · CV ${p.cvPct.roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                Text("${p.tirPct.roundToInt()}% (70–180)", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${p.tar180Pct.roundToInt()}% ↑", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFFFFA25C))
                                Text("${p.tbr70Pct.roundToInt()}% ↓", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFFFF8A80))
                            }
                        }
                    }
                }
            }

            // Opt-in Vault (Cycle, Nutrition, FHIR 12 categories — off by default!)
            item(key = "opt_in_vault") {
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().testTag("opt_in_vault_card"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "OPT-IN VAULT (LOCAL ONLY)",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                            color = colors.inkSecondary,
                        )
                        VaultToggleRow("Cycle Tracking (7 types)", profile.cycleVaultEnabled, onToggleCycle)
                        VaultToggleRow("Nutrition & Hydration (read-only)", profile.nutritionVaultEnabled, onToggleNutrition)
                        VaultToggleRow("FHIR Health Vault (12 categories)", profile.fhirVaultEnabled, onToggleFhir)
                    }
                }
            }
        }
    }

    EvidenceBottomSheetHost(disclosure = activeEvidence, onDismiss = { activeEvidence = null })
}

@Composable
private fun CompPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
        Text(label, style = MaterialTheme.typography.labelSmall, color = LocalHealthColors.current.inkSecondary)
    }
}

@Composable
private fun VaultToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun AreaSparklineCanvas(values: List<Double>, color: Color) {
    Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
        if (values.size < 2) return@Canvas
        val min = values.min()
        val max = values.max()
        val span = (max - min).takeIf { it > 0.0 } ?: 1.0
        val step = size.width / (values.size - 1)
        val line = Path()
        val area = Path()
        values.forEachIndexed { idx, v ->
            val x = idx * step
            val y = size.height * (1f - ((v - min) / span).toFloat() * 0.78f - 0.1f)
            if (idx == 0) {
                line.moveTo(x, y)
                area.moveTo(x, size.height)
                area.lineTo(x, y)
            } else {
                line.lineTo(x, y)
                area.lineTo(x, y)
            }
        }
        area.lineTo(size.width, size.height)
        area.close()
        drawPath(area, color = color.copy(alpha = 0.22f))
        drawPath(line, color = color, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
    }
}
