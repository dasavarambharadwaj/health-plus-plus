package io.github.dasavarambharadwaj.healthplusplus.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.dasavarambharadwaj.healthplusplus.designsystem.components.StatusPill
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthConnectAvailability
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionGroup
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState

@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onOpenRationale: () -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
    onRequestPermissions: (Set<String>) -> Unit,
    onRequestAllAvailableRecords: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onRefresh: () -> Unit,
    onEnterApp: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = HealthSpacing.Space5),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space3),
        ) {
            item {
                Spacer(modifier = Modifier.height(HealthSpacing.Space3))
                Text(
                    text = "health ++",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(HealthSpacing.Space2))
                Text(
                    text = "Offline, read-only Health Connect companion. Zero internet permission, zero writes to Health Connect, separate local databases.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(HealthSpacing.Space2))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(HealthSpacing.Space2),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onOpenRationale) {
                        Text("Privacy & Data Rationale")
                    }
                    TextButton(onClick = onRefresh) {
                        Text("Refresh Status")
                    }
                }
            }

            item {
                AvailabilityCard(
                    state = state,
                    onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                    onRequestAllAvailableRecords = onRequestAllAvailableRecords,
                )
            }

            if (state.lastError != null) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Status: ${state.lastError.code}. You can continue with partial grants.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(HealthSpacing.Space4),
                        )
                    }
                }
            }

            items(
                items = state.groups,
                key = { it.group.name },
            ) { groupState ->
                PermissionGroupCard(
                    groupState = groupState,
                    isSdkAvailable = state.availability == HealthConnectAvailability.AVAILABLE,
                    onRequestGroup = onRequestPermissions,
                    onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                )
            }

            item {
                BatteryOptimizationCard(
                    isUnrestricted = state.isIgnoringBatteryOptimizations,
                    note = state.batteryStatusNote,
                    onOpenBatterySettings = onOpenBatterySettings,
                )
            }

            item {
                Spacer(modifier = Modifier.height(HealthSpacing.Space2))
                Button(
                    onClick = onEnterApp,
                    enabled = state.canEnterApp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Continue to health ++")
                }
                Spacer(modifier = Modifier.height(HealthSpacing.Space5))
            }
        }
    }
}

@Composable
private fun AvailabilityCard(
    state: OnboardingUiState,
    onOpenHealthConnectSettings: () -> Unit,
    onRequestAllAvailableRecords: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(HealthSpacing.Space4),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space2),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Health Connect",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                StatusPill(
                    label = when (state.availability) {
                        HealthConnectAvailability.AVAILABLE -> "AVAILABLE"
                        HealthConnectAvailability.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> "UPDATE NEEDED"
                        HealthConnectAvailability.SDK_UNAVAILABLE -> "UNAVAILABLE"
                    },
                )
            }
            Text(
                text = "${state.grantedCount} granted · ${state.deniedCount} denied · ${state.unavailableCount} unavailable",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.availability == HealthConnectAvailability.AVAILABLE) {
                Button(
                    onClick = onRequestAllAvailableRecords,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Grant All Available Read Groups")
                }
            } else {
                OutlinedButton(
                    onClick = onOpenHealthConnectSettings,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Open Health Connect Settings")
                }
            }
        }
    }
}

@Composable
private fun PermissionGroupCard(
    groupState: PermissionGroupUiState,
    isSdkAvailable: Boolean,
    onRequestGroup: (Set<String>) -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(HealthSpacing.Space4),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space2),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = groupState.group.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                StatusPill(label = groupState.summaryLabel)
            }
            Text(
                text = groupState.group.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${groupState.grantedCount} granted · ${groupState.deniedCount} denied · ${groupState.unavailableCount} unavailable",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when {
                !isSdkAvailable -> Unit
                groupState.group == HealthPermissionGroup.EXERCISE_ROUTES -> {
                    OutlinedButton(
                        onClick = onOpenHealthConnectSettings,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Manage in Health Connect")
                    }
                }
                groupState.summaryState == HealthPermissionState.UNAVAILABLE ||
                    groupState.requestablePermissions.isEmpty() -> {
                    Text(
                        text = "Unavailable on this Health Connect version; omitted from requests.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> {
                    OutlinedButton(
                        onClick = { onRequestGroup(groupState.requestablePermissions) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Request ${groupState.group.displayTitle}")
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryOptimizationCard(
    isUnrestricted: Boolean,
    note: String?,
    onOpenBatterySettings: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(HealthSpacing.Space4),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space2),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Battery Usage (Optional)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                StatusPill(label = if (isUnrestricted) "UNRESTRICTED" else "OPTIMIZED")
            }
            Text(
                text = "Samsung One UI and some OEMs pause background sync unless battery usage is set to Unrestricted.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (note != null) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = onOpenBatterySettings,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Open Battery Settings")
            }
        }
    }
}

/**
 * Minimal post-onboarding shell for S1 (`Today` / `Explore` / `You` screens land in E03+).
 */
@Composable
fun AppReadyPlaceholderScreen(
    state: OnboardingUiState,
    onReopenOnboarding: () -> Unit,
    onOpenRationale: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = HealthSpacing.Space5, vertical = HealthSpacing.Space5),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space4),
        ) {
            Text(
                text = "health ++",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(HealthSpacing.Space4),
                    verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space2),
                ) {
                    Text(
                        text = "Ready (Offline Shell)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${state.grantedCount} granted · ${state.deniedCount} denied · ${state.unavailableCount} unavailable",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Separate local databases initialized: health_cache.db and app_state.db.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (state.diagnosticSummary != null) {
                        Text(
                            text = state.diagnosticSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = onReopenOnboarding,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Review Permissions & Battery")
            }
            TextButton(
                onClick = onOpenRationale,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Privacy & Data Rationale")
            }
        }
    }
}
