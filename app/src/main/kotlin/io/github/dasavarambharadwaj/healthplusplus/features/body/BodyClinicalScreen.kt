package io.github.dasavarambharadwaj.healthplusplus.features.body

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthChartTokens
import io.github.dasavarambharadwaj.healthplusplus.features.charts.BloodPressurePoint
import io.github.dasavarambharadwaj.healthplusplus.features.charts.CgmTargetBandChart
import io.github.dasavarambharadwaj.healthplusplus.features.charts.GlucosePoint
import io.github.dasavarambharadwaj.healthplusplus.features.charts.LearnMoreLink
import io.github.dasavarambharadwaj.healthplusplus.features.charts.PairedBpRangeChart
import io.github.dasavarambharadwaj.healthplusplus.features.charts.SeriesKind
import io.github.dasavarambharadwaj.healthplusplus.features.charts.TimeSeriesLoader
import io.github.dasavarambharadwaj.healthplusplus.features.insights.Epic2InsightSnapshot
import io.github.dasavarambharadwaj.healthplusplus.features.insights.EvidenceBottomSheetHost
import io.github.dasavarambharadwaj.healthplusplus.features.insights.EvidenceDisclosureUi
import io.github.dasavarambharadwaj.healthplusplus.features.insights.LocalUserProfile
import io.github.dasavarambharadwaj.healthplusplus.features.insights.UrgentReferenceBanner
import io.github.dasavarambharadwaj.healthplusplus.features.insights.payload
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.DispatcherProvider
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitationCatalog
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.ClinicalReferenceRules
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Calm matte Google Health-style **`Body & Clinical`** screen (`E11.6`, `INV-3`, `INV-4`):
 * - Real **paired systolic–diastolic BP chart** (ACC/AHA 120 / 80 lines)
 * - Real **scrubbable CGM / Glucose curve** (ADA 70–180 mg/dL target band)
 * - Clean Body Composition cards linking into full `D/W/M/3M/Y` trend detail screens
 * - Calm opt-in toggles for Cycle (7), Nutrition/Hydration, and FHIR Health Vault
 *   (`READ_MEDICAL_DATA_*` intentionally absent from release manifest).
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
    timeSeriesLoader: TimeSeriesLoader? = null,
    dispatchers: DispatcherProvider? = null,
    onOpenSeries: (SeriesKind) -> Unit = {},
    sourceFilterKey: Any? = null,
    sourceFilterContent: (@Composable () -> Unit)? = null,
) {
    val ct = LocalHealthChartTokens.current
    var activeEvidence by remember { mutableStateOf<EvidenceDisclosureUi?>(null) }
    var bpPoints by remember { mutableStateOf<List<BloodPressurePoint>>(emptyList()) }
    var glucosePoints by remember { mutableStateOf<List<GlucosePoint>>(emptyList()) }
    var selectedGlucoseIdx by remember { mutableStateOf<Int?>(null) }

    if (timeSeriesLoader != null && dispatchers != null) {
        LaunchedEffect(timeSeriesLoader, sourceFilterKey) {
            bpPoints = withContext(dispatchers.io) {
                runCatching { timeSeriesLoader.loadBloodPressurePoints(30) }.getOrDefault(emptyList())
            }
            glucosePoints = withContext(dispatchers.io) {
                runCatching { timeSeriesLoader.loadGlucosePoints(1) }.getOrDefault(emptyList())
            }
        }
    }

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

    val scrubbedGlucose = selectedGlucoseIdx?.let { glucosePoints.getOrNull(it) }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("body_clinical_screen"),
        color = ct.canvas,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "bc_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(onClick = onBack, modifier = Modifier.testTag("body_clinical_back")) {
                        Text("←", fontSize = 20.sp, color = ct.textPrimary)
                    }
                    Text("Body & clinical", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = ct.textPrimary)
                }
            }

            if (sourceFilterContent != null) {
                item(key = "bc_source_filter") {
                    sourceFilterContent()
                }
            }

            if (urgentNotice != null) {
                item(key = "bc_urgent") { UrgentReferenceBanner(message = urgentNotice) }
            }

            // Blood Pressure paired systolic-diastolic card
            item(key = "bc_bp") {
                Surface(shape = RoundedCornerShape(20.dp), color = ct.card, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Blood pressure", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = ct.textPrimary)
                            LearnMoreLink(onClick = {
                                activeEvidence = EvidenceDisclosureUi(
                                    title = "Blood Pressure Categories",
                                    ruleId = "BP_REF",
                                    summaryText = "Normal <120/<80, Elevated 120–129/<80, Stage 1 130–139/80–89, Stage 2 ≥140/≥90 mmHg.",
                                    caveatText = "Educational reference only — never diagnostic.",
                                    citations = listOfNotNull(
                                        InstitutionalCitationCatalog.byId(InstitutionalCitationCatalog.AHA_ACC_BP_2025),
                                    ),
                                )
                            })
                        }
                        val bpVal = bp?.payload?.let { "${it.systolic.roundToInt()}/${it.diastolic.roundToInt()}" } ?: "—"
                        val bpCat = bp?.payload?.categoryLabel?.takeIf { it.isNotBlank() }
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = bpVal,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Medium,
                                color = ct.textPrimary,
                                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                            )
                            if (bp?.payload != null) {
                                Text(
                                    text = if (bpCat != null) "mmHg • $bpCat" else "mmHg",
                                    fontSize = 12.sp,
                                    color = ct.textSecondary,
                                    modifier = Modifier.padding(bottom = 5.dp),
                                )
                            }
                        }
                        PairedBpRangeChart(points = bpPoints)
                    }
                }
            }

            // Blood Glucose / CGM target band card
            item(key = "bc_glucose") {
                Surface(shape = RoundedCornerShape(20.dp), color = ct.card, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Blood glucose (CGM)", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = ct.textPrimary)
                            LearnMoreLink(onClick = {
                                activeEvidence = EvidenceDisclosureUi(
                                    title = "CGM Time in Range",
                                    ruleId = "CGM_TIR",
                                    summaryText = "Shaded target band shows 70–180 mg/dL. Drag across the curve to inspect individual readings.",
                                    caveatText = "Informational tracking only — follow your clinician's guidance.",
                                    citations = listOfNotNull(
                                        InstitutionalCitationCatalog.byId(InstitutionalCitationCatalog.BATTELINO_CGM_2019),
                                        InstitutionalCitationCatalog.byId(InstitutionalCitationCatalog.ADA_SOC_2026_GOALS),
                                    ),
                                )
                            })
                        }
                        val gText = when {
                            scrubbedGlucose != null -> "${scrubbedGlucose.mgDl.roundToInt()}"
                            glucose?.payload != null -> "${glucose.payload!!.valueMgDl.roundToInt()}"
                            else -> "—"
                        }
                        val gSub = when {
                            scrubbedGlucose != null -> "mg/dL • ${scrubbedGlucose.timeLabel}"
                            cgm?.payload != null -> "mg/dL • ${cgm.payload!!.tirPct.roundToInt()}% in range (70–180)"
                            else -> "Past 24 hours"
                        }
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = gText,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Medium,
                                color = ct.textPrimary,
                                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                            )
                            Text(gSub, fontSize = 12.sp, color = ct.textSecondary, modifier = Modifier.padding(bottom = 5.dp))
                        }
                        CgmTargetBandChart(
                            points = glucosePoints,
                            selectedIndex = selectedGlucoseIdx,
                            onSelectIndex = { selectedGlucoseIdx = it },
                        )
                    }
                }
            }

            // Body composition list linking to full D/W/M/3M/Y trends
            item(key = "bc_body_section") {
                Text(
                    text = "Body composition & temp",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = ct.textPrimary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            val bodyRows: List<Triple<SeriesKind, String, String>> = listOf(
                Triple(SeriesKind.WEIGHT, snapshot?.weightTrend?.payload?.latestKg?.let { String.format(Locale.US, "%.1f kg", it) } ?: "—", "7d / 30d / 90d / Y trend"),
                Triple(SeriesKind.BODY_FAT, snapshot?.bodyFatRef?.payload?.latestPct?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—", "Scale trend"),
                Triple(SeriesKind.LEAN_MASS, snapshot?.leanTrend?.payload?.latestKg?.let { String.format(Locale.US, "%.1f kg", it) } ?: "—", "Lean mass"),
                Triple(SeriesKind.BONE_MASS, snapshot?.boneTrend?.payload?.latestKg?.let { String.format(Locale.US, "%.2f kg", it) } ?: "—", "Bone mineral"),
                Triple(SeriesKind.BODY_WATER, snapshot?.waterTrend?.payload?.latestKg?.let { String.format(Locale.US, "%.1f kg", it) } ?: "—", "Total body water"),
                Triple(SeriesKind.BMR, (snapshot?.bmrEstimate?.payload?.recordedKcalDay ?: snapshot?.bmrEstimate?.payload?.estimatedKcalDay)?.let { "${it.roundToInt()} kcal/d" } ?: "—", "Mifflin-St Jeor ref"),
                Triple(SeriesKind.BODY_TEMP, temp?.payload?.tempC?.let { String.format(Locale.US, "%.1f°C", it) } ?: "—", "Grouped by measurement site"),
            )
            items(bodyRows, key = { it.first.name }) { (kind, valText, hint) ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button) { onOpenSeries(kind) },
                    shape = RoundedCornerShape(18.dp),
                    color = ct.card,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(kind.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = ct.textPrimary)
                            Text(hint, fontSize = 12.sp, color = ct.textSecondary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = valText,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = ct.textPrimary,
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            )
                            Text("›", fontSize = 18.sp, color = ct.textSecondary)
                        }
                    }
                }
            }

            // Opt-in vault toggles
            item(key = "bc_vault_section") {
                Text(
                    text = "Opt-in categories",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = ct.textPrimary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            item(key = "bc_vault_toggles") {
                Surface(shape = RoundedCornerShape(20.dp), color = ct.card, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        VaultToggleRow("Cycle tracking", profile.cycleVaultEnabled, onToggleCycle)
                        VaultToggleRow("Nutrition & hydration", profile.nutritionVaultEnabled, onToggleNutrition)
                        VaultToggleRow("Medical records (coming soon)", profile.fhirVaultEnabled, onToggleFhir)
                        Text(
                            text = "Medical records sync isn't enabled in this build yet.",
                            fontSize = 11.sp,
                            color = ct.textSecondary,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                }
            }
        }
    }

    EvidenceBottomSheetHost(disclosure = activeEvidence, onDismiss = { activeEvidence = null })
}

@Composable
private fun VaultToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val ct = LocalHealthChartTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onCheckedChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 14.sp, color = ct.textPrimary)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
