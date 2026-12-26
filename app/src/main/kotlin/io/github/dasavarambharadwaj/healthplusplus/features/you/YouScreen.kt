package io.github.dasavarambharadwaj.healthplusplus.features.you

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthRadii
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthColors
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemeMode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemeSeed
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.BiologicalSex
import java.util.Locale

/**
 * Locked **`V2` — Interactive My Device & Data Dashboard** (`E10`).
 * Preserves existing test tags (`you_open_diagnostics`, `you_reopen_onboarding`, `you_open_rationale`)
 * while wiring live theme swatches, AMOLED/Dynamic switches, optional profile unlocking `E02` rules,
 * routine targets feeding `Today's Track`, connected source chips, and offline JSON/CSV export.
 */
@Composable
fun YouScreen(
    state: YouUiState,
    onSelectSeed: (StoredThemeSeed) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetThemeMode: (StoredThemeMode) -> Unit,
    onAdjustAge: (Int) -> Unit,
    onSetBiologicalSex: (BiologicalSex?) -> Unit,
    onSetDiabetesContext: (Boolean) -> Unit,
    onAdjustStepsTarget: (Int) -> Unit,
    onAdjustBedtimeHour: (Int) -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onReopenOnboarding: () -> Unit,
    onOpenRationale: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHealthColors.current
    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("you_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = HealthSpacing.CompactHorizontalMargin,
                end = HealthSpacing.CompactHorizontalMargin,
                top = HealthSpacing.Space5,
                bottom = HealthSpacing.Space6,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "you_header") {
                Text(
                    text = "You",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            // Privacy Shield (calm matte surface, zero gradient)
            item(key = "privacy_shield") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("✓", color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        }
                        Column {
                            Text(
                                text = "100% On-Device · Read-Only",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Zero network permission · OS device lock",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                            )
                        }
                    }
                }
            }

            // Live 2-up Rings (Permissions + E02 Rules)
            item(key = "live_rings") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProgressRingCard(
                        title = "Permissions",
                        valueText = "${state.grantedCount}/${state.totalCatalogCount}",
                        fraction = if (state.totalCatalogCount > 0) state.grantedCount.toFloat() / state.totalCatalogCount else 0f,
                        ringColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    ProgressRingCard(
                        title = "E02 Rules",
                        valueText = "${state.unlockedRuleCount}/${state.totalRuleCount}",
                        fraction = state.unlockedRuleCount.toFloat() / state.totalRuleCount,
                        ringColor = if (state.unlockedRuleCount >= state.totalRuleCount) Color(0xFF69E693) else Color(0xFFFFCA3A),
                        modifier = Modifier.weight(1f).testTag("you_rules_ring"),
                    )
                }
            }

            // Theme Swatches + AMOLED + Light + Dynamic
            item(key = "theme_card") {
                val pref = state.themePreference
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "LIVE THEME & MODE",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                            color = colors.inkSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            listOf(
                                StoredThemeSeed.SAGE to Color(0xFF678D52),
                                StoredThemeSeed.OCEAN to Color(0xFF2B7BA8),
                                StoredThemeSeed.TERRACOTTA to Color(0xFFC47D5B),
                                StoredThemeSeed.LILAC to Color(0xFF9672BA),
                            ).forEach { (seed, swatchColor) ->
                                val selected = !pref.useDynamicColor && pref.seed == seed
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("you_swatch_${seed.name.lowercase()}")
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (selected) 3.dp else 0.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = CircleShape,
                                        )
                                        .clickable(role = Role.Button) { onSelectSeed(seed) },
                                )
                            }
                        }
                        SettingSwitchRow(
                            label = "Dynamic wallpaper color",
                            checked = pref.useDynamicColor,
                            onCheckedChange = onSetDynamicColor,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                StoredThemeMode.SYSTEM to "System",
                                StoredThemeMode.LIGHT to "Light",
                                StoredThemeMode.DARK to "Dark",
                                StoredThemeMode.AMOLED to "AMOLED",
                            ).forEach { (mode, label) ->
                                val selected = pref.mode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("you_mode_${mode.name.lowercase()}")
                                        .clip(RoundedCornerShape(percent = 50))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        )
                                        .clickable(role = Role.Tab) { onSetThemeMode(mode) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Optional On-Device Profile (Live unlocks 30/33 -> 33/33)
            item(key = "profile_card") {
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "OPTIONAL PROFILE (ON-DEVICE)",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                            color = colors.inkSecondary,
                        )
                        StepperRow(
                            label = "Age",
                            valueText = state.profile.ageYears?.let { "$it y" } ?: "Unset",
                            onMinus = { onAdjustAge(-1) },
                            onPlus = { onAdjustAge(1) },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Ref sex (norms)", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SexPill("Off", state.profile.biologicalSex == null) { onSetBiologicalSex(null) }
                                SexPill("M", state.profile.biologicalSex == BiologicalSex.MALE) { onSetBiologicalSex(BiologicalSex.MALE) }
                                SexPill("F", state.profile.biologicalSex == BiologicalSex.FEMALE) { onSetBiologicalSex(BiologicalSex.FEMALE) }
                            }
                        }
                        SettingSwitchRow(
                            label = "Diabetes context targets",
                            checked = state.profile.diabetesContext,
                            onCheckedChange = onSetDiabetesContext,
                        )
                    }
                }
            }

            // Routine Targets -> Today's Track
            item(key = "routines_card") {
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "LOCAL ROUTINES → TODAY'S TRACK",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                            color = colors.inkSecondary,
                        )
                        StepperRow(
                            label = "Steps target",
                            valueText = String.format(Locale.US, "%,d", state.stepsTarget),
                            onMinus = { onAdjustStepsTarget(-500) },
                            onPlus = { onAdjustStepsTarget(500) },
                        )
                        StepperRow(
                            label = "Bedtime routine",
                            valueText = String.format(Locale.US, "%02d:00", state.bedtimeHour),
                            onMinus = { onAdjustBedtimeHour(-1) },
                            onPlus = { onAdjustBedtimeHour(1) },
                        )
                    }
                }
            }

            // Connected Sources & Offline Export
            item(key = "sources_export") {
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "SOURCES & OFFLINE EXPORT",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                            color = colors.inkSecondary,
                        )
                        if (state.connectedSources.isEmpty()) {
                            Text(
                                text = "No synced app origins cached yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                            )
                        } else {
                            Text(
                                text = state.connectedSources.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onExportJson, modifier = Modifier.weight(1f).testTag("you_export_json")) {
                                Text("Export JSON")
                            }
                            OutlinedButton(onClick = onExportCsv, modifier = Modifier.weight(1f).testTag("you_export_csv")) {
                                Text("Export CSV")
                            }
                        }
                        state.exportStatusMessage?.let { msg ->
                            Text(text = msg, style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                        }
                    }
                }
            }

            // Preserved Stage 1 Entry Points
            item(key = "controls") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onOpenDiagnostics,
                        modifier = Modifier.fillMaxWidth().testTag("you_open_diagnostics"),
                    ) {
                        Text("Open Sync Diagnostics")
                    }
                    OutlinedButton(
                        onClick = onReopenOnboarding,
                        modifier = Modifier.fillMaxWidth().testTag("you_reopen_onboarding"),
                    ) {
                        Text("Review Onboarding & Permissions")
                    }
                    OutlinedButton(
                        onClick = onOpenRationale,
                        modifier = Modifier.fillMaxWidth().testTag("you_open_rationale"),
                    ) {
                        Text("Privacy & Data Rationale")
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressRingCard(
    title: String,
    valueText: String,
    fraction: Float,
    ringColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(HealthRadii.Large),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(64.dp)) {
                    val stroke = Stroke(width = 12f, cap = StrokeCap.Round)
                    drawCircle(color = trackColor, style = stroke)
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * fraction.coerceIn(0f, 1f),
                        useCenter = false,
                        style = stroke,
                    )
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = LocalHealthColors.current.inkSecondary,
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun StepperRow(label: String, valueText: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onMinus, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                Text("−")
            }
            Text(valueText, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold))
            OutlinedButton(onClick = onPlus, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                Text("+")
            }
        }
    }
}

@Composable
private fun SexPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else LocalHealthColors.current.inkSecondary,
        )
    }
}
