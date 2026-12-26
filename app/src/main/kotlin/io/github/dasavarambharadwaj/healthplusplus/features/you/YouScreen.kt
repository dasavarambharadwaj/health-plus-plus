package io.github.dasavarambharadwaj.healthplusplus.features.you

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import io.github.dasavarambharadwaj.healthplusplus.features.common.FriendlyLabels
import io.github.dasavarambharadwaj.healthplusplus.features.common.SourceFilterMode
import io.github.dasavarambharadwaj.healthplusplus.features.common.SourceFilterPreference
import io.github.dasavarambharadwaj.healthplusplus.features.common.canonicalSourceKey
import io.github.dasavarambharadwaj.healthplusplus.features.common.matchesSourceKey
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemeMode
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.StoredThemeSeed
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.BiologicalSex
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Calm matte **`You`** Hub (`E10` + `E11`):
 * - Both top rings are **interactive** (`Permissions` → manage permissions/onboarding;
 *   `Insights Unlocked` → scrolls smoothly to your on-device profile!).
 * - Zero raw package dumps — friendly app chips via [FriendlyLabels.appLabel].
 * - Single grouped menu card for Sync Diagnostics, Onboarding & Permissions, and Privacy Rationale
 *   (preserving `you_open_diagnostics`, `you_reopen_onboarding`, `you_open_rationale`).
 * - Fully theme-aware in Light, Dark, AMOLED, Dynamic, and all 4 seed palettes.
 */
@OptIn(ExperimentalLayoutApi::class)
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
    onSetShowRoughEstimates: (Boolean) -> Unit = {},
    onAdjustWaistCm: (Double) -> Unit = {},
    onAdjustHuntActivityIndex: (Double) -> Unit = {},
    sourceFilter: SourceFilterPreference = SourceFilterPreference(),
    onSelectSourceFilter: (SourceFilterPreference) -> Unit = {},
) {
    val colors = LocalHealthColors.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("you_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        LazyColumn(
            state = listState,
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

            // Privacy Shield (clickable → Privacy & Data Rationale)
            item(key = "privacy_shield") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(HealthRadii.Large))
                        .clickable(role = Role.Button, onClick = onOpenRationale),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "100% On-Device · Read-Only",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "No internet permission · No uploads · Tap for details",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                            )
                        }
                        Text("›", fontSize = 18.sp, color = colors.inkSecondary)
                    }
                }
            }

            // Interactive 2-up Live Rings
            item(key = "live_rings") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProgressRingCard(
                        title = "Permissions",
                        actionHint = "Manage ›",
                        valueText = "${state.grantedCount}/${state.totalCatalogCount}",
                        fraction = if (state.totalCatalogCount > 0) state.grantedCount.toFloat() / state.totalCatalogCount else 0f,
                        ringColor = MaterialTheme.colorScheme.primary,
                        onClick = onReopenOnboarding,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("you_permissions_ring"),
                    )
                    ProgressRingCard(
                        title = "Insights",
                        actionHint = if (state.unlockedRuleCount < state.totalRuleCount) "Set profile ›" else "Active ›",
                        valueText = "${state.unlockedRuleCount}/${state.totalRuleCount}",
                        fraction = state.unlockedRuleCount.toFloat() / state.totalRuleCount,
                        ringColor = if (state.unlockedRuleCount >= state.totalRuleCount) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.tertiary
                        },
                        onClick = {
                            scope.launch { listState.animateScrollToItem(3) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("you_rules_ring"),
                    )
                }
            }

            // Appearance & Theme
            item(key = "theme_card") {
                val pref = state.themePreference
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            listOf(
                                StoredThemeSeed.SAGE to Color(0xFF678D52),
                                StoredThemeSeed.OCEAN to Color(0xFF2B7BA8),
                                StoredThemeSeed.TERRACOTTA to Color(0xFFC47D5B),
                                StoredThemeSeed.LILAC to Color(0xFF9672BA),
                            ).forEach { (seed, swatchColor) ->
                                val selected = !pref.useDynamicColor && pref.seed == seed
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("you_swatch_${seed.name.lowercase()}")
                                        .clip(CircleShape)
                                        .clickable(role = Role.Button) { onSelectSeed(seed) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .border(
                                                width = if (selected) 3.dp else 0.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                shape = CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Text("✓", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        }
                                    }
                                }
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
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Optional On-Device Profile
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
                            text = "Personal profile (optional, on-device)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        StepperRow(
                            label = "Age",
                            valueText = state.profile.ageYears?.let { "$it y" } ?: "Not set",
                            onMinus = { onAdjustAge(-1) },
                            onPlus = { onAdjustAge(1) },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Reference sex",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SexPill("Off", state.profile.biologicalSex == null) { onSetBiologicalSex(null) }
                                SexPill("M", state.profile.biologicalSex == BiologicalSex.MALE) { onSetBiologicalSex(BiologicalSex.MALE) }
                                SexPill("F", state.profile.biologicalSex == BiologicalSex.FEMALE) { onSetBiologicalSex(BiologicalSex.FEMALE) }
                            }
                        }
                        SettingSwitchRow(
                            label = "Glucose target context",
                            checked = state.profile.diabetesContext,
                            onCheckedChange = onSetDiabetesContext,
                        )
                    }
                }
            }

            // Opt-in Rough Estimates (E12-REQ-06, off by default)
            item(key = "rough_estimates_card") {
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("you_rough_estimates_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Rough estimates (experimental)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Off by default. Enables HUNT aerobic Fitness Age (±5–6 VO2max / ~10+ yr margin, Norwegian cohort) and Uth HR-ratio VO2max fallback (n=10/n=36 fit men, ±8% SEE). Never cellular/DNA age.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                        SettingSwitchRow(
                            label = "Show rough estimates in Explore",
                            checked = state.profile.showRoughEstimates,
                            onCheckedChange = onSetShowRoughEstimates,
                        )
                        if (state.profile.showRoughEstimates) {
                            StepperRow(
                                label = "Waist circumference",
                                valueText = state.profile.waistCircumferenceCm?.let {
                                    String.format(Locale.US, "%.0f cm", it)
                                } ?: "Not set",
                                onMinus = { onAdjustWaistCm(-1.0) },
                                onPlus = { onAdjustWaistCm(1.0) },
                            )
                            StepperRow(
                                label = "HUNT activity index",
                                valueText = state.profile.huntActivityIndex?.let {
                                    String.format(Locale.US, "%.0f / 45", it)
                                } ?: "Not set",
                                onMinus = { onAdjustHuntActivityIndex(-2.0) },
                                onPlus = { onAdjustHuntActivityIndex(2.0) },
                            )
                        }
                    }
                }
            }

            // Daily goals & bedtime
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
                            text = "Daily goals & bedtime",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        StepperRow(
                            label = "Steps target",
                            valueText = String.format(Locale.US, "%,d", state.stepsTarget),
                            onMinus = { onAdjustStepsTarget(-500) },
                            onPlus = { onAdjustStepsTarget(500) },
                        )
                        StepperRow(
                            label = "Bedtime goal",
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
                            text = "Data sources & priority",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (sourceFilter.isSingleSourceActive) {
                                "Showing data strictly from the selected source across the app."
                            } else {
                                "Combining all sources. Tap a source below to prioritize it when records conflict."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                SourceFilterMode.COMBINED_PRIORITY to "Combined (priority)",
                                SourceFilterMode.SINGLE_SOURCE to "Single source",
                            ).forEach { (mode, label) ->
                                val selected = sourceFilter.mode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(percent = 50))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        )
                                        .clickable(role = Role.Tab) {
                                            val primary = sourceFilter.primaryPackage
                                                ?: state.connectedSources.firstOrNull()
                                            onSelectSourceFilter(
                                                SourceFilterPreference(
                                                    mode = if (primary == null) SourceFilterMode.COMBINED_PRIORITY else mode,
                                                    primaryPackage = primary,
                                                ),
                                            )
                                        }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        if (state.connectedSources.isEmpty()) {
                            Text(
                                text = "No synced source apps yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val distinctSources = state.connectedSources
                                    .map(::canonicalSourceKey)
                                    .distinct()
                                    .sortedBy { FriendlyLabels.appLabel(it).lowercase() }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(percent = 50))
                                        .background(
                                            if (sourceFilter.primaryPackage == null) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            },
                                        )
                                        .clickable(role = Role.Tab) {
                                            onSelectSourceFilter(
                                                SourceFilterPreference(
                                                    mode = SourceFilterMode.COMBINED_PRIORITY,
                                                    primaryPackage = null,
                                                ),
                                            )
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = if (sourceFilter.primaryPackage == null) "✓ Auto (best)" else "Auto (best)",
                                        fontSize = 12.sp,
                                        fontWeight = if (sourceFilter.primaryPackage == null) FontWeight.Bold else FontWeight.Medium,
                                        color = if (sourceFilter.primaryPackage == null) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                                distinctSources.forEach { pkg ->
                                    val isPrimary = matchesSourceKey(pkg, sourceFilter.primaryPackage)
                                    val appName = FriendlyLabels.appLabel(pkg)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(percent = 50))
                                            .background(
                                                if (isPrimary) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                                },
                                            )
                                            .clickable(role = Role.Tab) {
                                                onSelectSourceFilter(
                                                    sourceFilter.copy(primaryPackage = pkg),
                                                )
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = if (isPrimary) "✓ $appName" else appName,
                                            fontSize = 12.sp,
                                            fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isPrimary) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f)) {
                                Text("Export JSON")
                            }
                            Button(onClick = onExportCsv, modifier = Modifier.weight(1f)) {
                                Text("Export CSV")
                            }
                        }
                        state.exportStatusMessage?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Compact grouped Settings menu (preserves existing test tags without duplicate giant buttons)
            item(key = "controls") {
                Surface(
                    shape = RoundedCornerShape(HealthRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        MenuRow(
                            title = "Sync diagnostics",
                            subtitle = "Last sync, quotas & cache counts",
                            testTag = "you_open_diagnostics",
                            onClick = onOpenDiagnostics,
                        )
                        HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(horizontal = 14.dp))
                        MenuRow(
                            title = "Review onboarding & permissions",
                            subtitle = "Battery settings & Health Connect grants",
                            testTag = "you_reopen_onboarding",
                            onClick = onReopenOnboarding,
                        )
                        HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(horizontal = 14.dp))
                        MenuRow(
                            title = "Privacy & data rationale",
                            subtitle = "How local read-only access works",
                            testTag = "you_open_rationale",
                            onClick = onOpenRationale,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
) {
    val colors = LocalHealthColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
        }
        Text("›", fontSize = 20.sp, color = colors.inkSecondary)
    }
}

@Composable
private fun ProgressRingCard(
    title: String,
    actionHint: String,
    valueText: String,
    fraction: Float,
    ringColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    Surface(
        shape = RoundedCornerShape(HealthRadii.Large),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .clip(RoundedCornerShape(HealthRadii.Large))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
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
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
            Text(actionHint, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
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
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CircularStepperButton("−", onMinus)
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
            )
            CircularStepperButton("+", onPlus)
        }
    }
}

@Composable
private fun CircularStepperButton(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, fontSize = 18.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SexPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        )
    }
}
