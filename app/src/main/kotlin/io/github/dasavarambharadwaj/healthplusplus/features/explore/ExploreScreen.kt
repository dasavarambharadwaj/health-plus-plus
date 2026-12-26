package io.github.dasavarambharadwaj.healthplusplus.features.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.components.StatusPill
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthRadii
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthColors
import io.github.dasavarambharadwaj.healthplusplus.features.charts.SeriesKind
import io.github.dasavarambharadwaj.healthplusplus.features.common.SourceFilterBar
import io.github.dasavarambharadwaj.healthplusplus.features.common.SourceFilterPreference
import io.github.dasavarambharadwaj.healthplusplus.features.insights.Epic2InsightSnapshot
import io.github.dasavarambharadwaj.healthplusplus.features.insights.payload
import io.github.dasavarambharadwaj.healthplusplus.features.insights.summaryText
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsightEvaluation
import io.github.dasavarambharadwaj.healthplusplus.healthdata.common.RecordTypeCode
import java.util.Locale

/**
 * Calm, open-canvas Stage 1 & Stage 2 `Explore` screen combining the vibrant V1 lens stack
 * (`E07`–`E09`) with all 42 Health Connect record types grouped across the 7 non-special
 * permission categories (`E03-REQ-08`, `E03-REQ-08b`, `E03-REQ-09`, `DESIGN.md`, `INV-3`, `INV-4`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    state: ExploreUiState,
    onSelectMetric: (RecordTypeCode) -> Unit,
    onDismissDetail: () -> Unit,
    onRequestPermissions: (Set<String>) -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
    modifier: Modifier = Modifier,
    insightSnapshot: Epic2InsightSnapshot? = null,
    onOpenSleepRecovery: () -> Unit = {},
    onOpenWorkouts: () -> Unit = {},
    onOpenBodyClinical: () -> Unit = {},
    onOpenVitals: () -> Unit = onOpenSleepRecovery,
    onOpenHeartRate: () -> Unit = onOpenSleepRecovery,
    onOpenSleep: () -> Unit = onOpenSleepRecovery,
    onOpenSeries: (SeriesKind) -> Unit = {},
    onOpenRichMetric: ((RecordTypeCode) -> Boolean)? = null,
    availableSources: List<String> = emptyList(),
    sourceFilter: SourceFilterPreference = SourceFilterPreference(),
    onSelectSourceFilter: (SourceFilterPreference) -> Unit = {},
) {
    val colors = LocalHealthColors.current
    val locale = LocalLocale.current.platformLocale
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val trimmedQuery = searchQuery.trim().lowercase(locale)
    val filteredCategories = remember(state.categories, trimmedQuery, locale) {
        if (trimmedQuery.isEmpty()) {
            state.categories
        } else {
            state.categories.mapNotNull { cat ->
                val matchesCat = cat.group.displayTitle.lowercase(locale).contains(trimmedQuery)
                val granted = if (matchesCat) cat.grantedMetrics else cat.grantedMetrics.filter {
                    it.title.lowercase(locale).contains(trimmedQuery)
                }
                val denied = if (matchesCat) cat.deniedMetrics else cat.deniedMetrics.filter {
                    it.title.lowercase(locale).contains(trimmedQuery)
                }
                val unavail = if (matchesCat) cat.unavailableMetrics else cat.unavailableMetrics.filter {
                    it.title.lowercase(locale).contains(trimmedQuery)
                }
                if (granted.isEmpty() && denied.isEmpty() && unavail.isEmpty()) null
                else cat.copy(grantedMetrics = granted, deniedMetrics = denied, unavailableMetrics = unavail)
            }
        }
    }
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("explore_screen"),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("explore_list"),
            contentPadding = PaddingValues(
                start = HealthSpacing.CompactHorizontalMargin,
                end = HealthSpacing.CompactHorizontalMargin,
                top = HealthSpacing.Space5,
                bottom = HealthSpacing.Space5,
            ),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space5),
        ) {
            item(key = "explore_header") {
                ExploreHeader(state = state)
            }

            item(key = "explore_search_and_source") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search metrics, sleep, heart rate…") },
                        singleLine = true,
                        shape = RoundedCornerShape(percent = 50),
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                TextButton(onClick = { searchQuery = "" }) {
                                    Text("Clear", fontSize = 12.sp)
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = colors.borderSubtle,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("explore_search_input"),
                    )
                    if (availableSources.isNotEmpty()) {
                        SourceFilterBar(
                            availableSources = availableSources,
                            selected = sourceFilter,
                            onSelect = onSelectSourceFilter,
                        )
                    }
                }
            }

            if (trimmedQuery.isEmpty() && insightSnapshot != null && state.hasPermissionSnapshot && state.grantedMetricCount > 0) {
                item(key = "explore_lens_stack_item") {
                    ExploreLensStackHeader(
                        snapshot = insightSnapshot,
                        onOpenSleepRecovery = onOpenSleepRecovery,
                        onOpenWorkouts = onOpenWorkouts,
                        onOpenBodyClinical = onOpenBodyClinical,
                        onOpenVitals = onOpenVitals,
                        onOpenHeartRate = onOpenHeartRate,
                        onOpenSleep = onOpenSleep,
                        onOpenSeries = onOpenSeries,
                    )
                }
            }

            // Epic 12: Rough estimates section rendered ONLY when user explicitly opted in (default OFF)
            val huntEval = insightSnapshot?.huntFitnessAge
            val uthEval = insightSnapshot?.uthVo2MaxRatio
            if (trimmedQuery.isEmpty() && (huntEval != null || (uthEval is InsightEvaluation.Computed))) {
                item(key = "explore_rough_estimates") {
                    Surface(
                        shape = RoundedCornerShape(HealthRadii.Large),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("explore_rough_estimates_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "ROUGH ESTIMATES · OPT-IN ONLY",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.inkSecondary,
                            )
                            huntEval?.let { ev ->
                                val p = ev.payload
                                Text(
                                    text = if (p != null) {
                                        "HUNT Fitness Age: ~${p.fitnessAgeYears} yrs (est. ${String.format(Locale.US, "%.1f", p.estimatedVo2Peak)} mL/kg/min)"
                                    } else {
                                        "HUNT Fitness Age: needs inputs"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = ev.summaryText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary,
                                )
                            }
                            if (uthEval is InsightEvaluation.Computed) {
                                Text(
                                    text = "Uth VO2max ratio: ~${String.format(Locale.US, "%.1f", uthEval.payload.estimatedVo2Max)} mL/kg/min",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = uthEval.summaryText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkSecondary,
                                )
                            }
                        }
                    }
                }
            }

            state.errorMessage?.let { message ->
                item(key = "explore_error") {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        modifier = Modifier.testTag("explore_error"),
                    )
                }
            }

            if (!state.isLoading && !state.hasPermissionSnapshot) {
                item(key = "explore_empty_permissions") {
                    EmptyPermissionSnapshotCard(
                        onGrantAccess = {
                            onRequestPermissions(state.allRequestableDeniedPermissions)
                        },
                        grantEnabled = state.allRequestableDeniedPermissions.isNotEmpty(),
                        onOpenSettings = onOpenHealthConnectSettings,
                    )
                }
            } else {
                if (trimmedQuery.isNotEmpty() && filteredCategories.isEmpty()) {
                    item(key = "explore_search_empty") {
                        Text(
                            text = "No metrics match \"$searchQuery\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                } else {
                    items(
                        items = filteredCategories,
                        key = { it.group.name },
                    ) { category ->
                        CategorySection(
                            category = category,
                            onSelectMetric = { type ->
                                val handled = onOpenRichMetric?.invoke(type) == true
                                if (!handled) onSelectMetric(type)
                            },
                            onOpenRawDetail = onSelectMetric,
                            onRequestPermissions = onRequestPermissions,
                            onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                        )
                    }
                }
            }
        }
    }

    val selectedDetail = state.selectedDetail
    if (selectedDetail != null) {
        ModalBottomSheet(
            onDismissRequest = onDismissDetail,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            ExploreDetailSheet(detail = selectedDetail)
        }
    }
}

@Composable
private fun ExploreHeader(state: ExploreUiState) {
    val colors = LocalHealthColors.current
    Column(verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space1)) {
        Text(
            text = "Explore",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag("explore_title"),
        )
        if (state.hasPermissionSnapshot) {
            val summary = buildString {
                append("${state.grantedMetricCount} granted")
                append(" · ${state.deniedMetricCount} denied")
                if (state.unavailableMetricCount > 0) {
                    append(" · ${state.unavailableMetricCount} unavailable")
                }
            }
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
                modifier = Modifier.testTag("explore_counts"),
            )
        } else if (!state.isLoading) {
            Text(
                text = "Metrics grouped by category",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
        }
    }
}

@Composable
private fun EmptyPermissionSnapshotCard(
    onGrantAccess: () -> Unit,
    grantEnabled: Boolean,
    onOpenSettings: () -> Unit,
) {
    val colors = LocalHealthColors.current
    Surface(
        shape = RoundedCornerShape(HealthRadii.Medium),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("explore_empty_permissions_card"),
    ) {
        Column(
            modifier = Modifier.padding(HealthSpacing.Space4),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space3),
        ) {
            Text(
                text = "No Health Connect permissions yet",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Grant read access to inspect synced raw metrics and source devices here, or open Health Connect settings to review permissions.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(HealthSpacing.Space2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onGrantAccess,
                    enabled = grantEnabled,
                    modifier = Modifier.testTag("explore_empty_grant_button"),
                ) {
                    Text("Grant access")
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("explore_empty_settings_button"),
                ) {
                    Text("Settings")
                }
            }
        }
    }
}

@Composable
private fun CategorySection(
    category: ExploreCategoryUi,
    onSelectMetric: (RecordTypeCode) -> Unit,
    onOpenRawDetail: (RecordTypeCode) -> Unit,
    onRequestPermissions: (Set<String>) -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
) {
    val colors = LocalHealthColors.current
    val pillContainer = if (category.statusLabel == "GRANTED") {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val pillContent = if (category.statusLabel == "GRANTED") {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        colors.inkSecondary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("explore_category_${category.group.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space2),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = category.group.displayTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            StatusPill(
                label = category.statusLabel,
                containerColor = pillContainer,
                contentColor = pillContent,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.borderSubtle),
        )

        if (category.grantedMetrics.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    category.grantedMetrics.forEachIndexed { index, metric ->
                        GrantedMetricRow(
                            metric = metric,
                            onClick = { onSelectMetric(metric.typeCode) },
                            onOpenRaw = { onOpenRawDetail(metric.typeCode) },
                        )
                        if (index < category.grantedMetrics.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(colors.borderSubtle.copy(alpha = 0.55f)),
                            )
                        }
                    }
                }
            }
        }

        if (category.deniedMetrics.isNotEmpty()) {
            DeniedPermissionsCard(
                category = category,
                onRequestPermissions = onRequestPermissions,
                onOpenHealthConnectSettings = onOpenHealthConnectSettings,
            )
        }

        if (category.unavailableMetrics.isNotEmpty()) {
            val titles = category.unavailableMetrics.joinToString(", ") { it.title }
            Text(
                text = "Unavailable on this device: $titles. Excluded from permission requests.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
                modifier = Modifier
                    .padding(top = HealthSpacing.Space1)
                    .testTag("explore_unavailable_${category.group.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun GrantedMetricRow(
    metric: ExploreMetricRowUi,
    onClick: () -> Unit,
    onOpenRaw: () -> Unit,
) {
    val colors = LocalHealthColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("explore_metric_${metric.typeCode.name.lowercase()}")
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = HealthSpacing.Space3),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = metric.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (metric.hasRecords) {
                    metric.latestTimestampLabel ?: "Synced"
                } else {
                    "No data yet"
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (metric.hasRecords) metric.valueText else "—",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (metric.hasRecords) MaterialTheme.colorScheme.primary else colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "›",
                fontSize = 18.sp,
                color = colors.inkSecondary,
            )
        }
    }
}

@Composable
private fun DeniedPermissionsCard(
    category: ExploreCategoryUi,
    onRequestPermissions: (Set<String>) -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
) {
    val colors = LocalHealthColors.current
    val deniedTitles = category.deniedMetrics.joinToString(", ") { it.title }
    Surface(
        shape = RoundedCornerShape(HealthRadii.Medium),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("explore_denied_card_${category.group.name.lowercase()}"),
    ) {
        Column(
            modifier = Modifier.padding(HealthSpacing.Space3),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space2),
        ) {
            Text(
                text = "Access needed: $deniedTitles",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkPrimary,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(HealthSpacing.Space2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onRequestPermissions(category.requestableDeniedPermissions) },
                    enabled = category.requestableDeniedPermissions.isNotEmpty(),
                    modifier = Modifier.testTag("explore_grant_${category.group.name.lowercase()}"),
                ) {
                    Text("Grant access")
                }
                TextButton(
                    onClick = onOpenHealthConnectSettings,
                    modifier = Modifier.testTag("explore_settings_${category.group.name.lowercase()}"),
                ) {
                    Text("Settings")
                }
            }
        }
    }
}

@Composable
private fun ExploreDetailSheet(detail: ExploreMetricDetailUi) {
    val colors = LocalHealthColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("explore_detail_sheet")
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HealthSpacing.CompactHorizontalMargin)
            .padding(bottom = HealthSpacing.Space6),
        verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space3),
    ) {
        Text(
            text = detail.title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = detail.latestValueText,
            style = MaterialTheme.typography.headlineSmall,
            color = if (detail.recordCount > 0) MaterialTheme.colorScheme.primary else colors.inkSecondary,
        )
        val recordWord = if (detail.recordCount == 1) "record" else "records"
        Text(
            text = "Raw Health Connect data · ${detail.recordCount} $recordWord cached",
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkSecondary,
        )

        detail.errorMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
        }

        if (detail.isLoading) {
            Text(
                text = "Loading recent entries…",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
        } else {
            if (detail.provenance.isNotEmpty()) {
                Text(
                    text = "SOURCES",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Column(verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space2)) {
                    detail.provenance.forEach { item ->
                        val countWord = if (item.recordCount == 1) "record" else "records"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                text = item.summaryLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkPrimary,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = HealthSpacing.Space2),
                            )
                            Text(
                                text = "${item.recordCount} $countWord",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                            )
                        }
                    }
                }
            }

            Text(
                text = "RECENT ENTRIES",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.primary,
            )
            if (detail.recentEntries.isEmpty()) {
                Text(
                    text = "No synced records yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    detail.recentEntries.forEachIndexed { index, entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("explore_detail_entry_$index")
                                .padding(vertical = HealthSpacing.Space2),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = entry.valueText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.inkPrimary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = HealthSpacing.Space2),
                                )
                                Text(
                                    text = entry.timestampLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary,
                                )
                            }
                            if (entry.sourceSummary.isNotBlank()) {
                                Text(
                                    text = entry.sourceSummary,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = colors.inkSecondary,
                                )
                            }
                            entry.detailLines.forEach { line ->
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = colors.inkSecondary,
                                )
                            }
                        }
                        if (index < detail.recentEntries.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(colors.borderSubtle.copy(alpha = 0.6f)),
                            )
                        }
                    }
                }
            }
        }
    }
}
