package io.github.dasavarambharadwaj.healthplusplus.diagnostics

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import io.github.dasavarambharadwaj.healthplusplus.designsystem.components.StatusPill
import io.github.dasavarambharadwaj.healthplusplus.designsystem.components.BackArrowButton
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthStatusColors
import io.github.dasavarambharadwaj.healthplusplus.healthdata.client.HealthPermissionState

/**
 * Local privacy-safe Diagnostics screen (`E01-REQ-14`, `INV-1`).
 * Displays sync status, call counters, backoff state, permissions, per-type counts, and provenance
 * metadata only — zero health values, record timestamps, names, or record IDs.
 */
@Composable
fun SyncDiagnosticsScreen(
    state: SyncDiagnosticsUiState,
    onSyncNow: () -> Unit,
    onRefresh: () -> Unit,
    onReopenOnboarding: () -> Unit,
    onOpenRationale: () -> Unit,
    onBack: (() -> Unit)? = null,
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
                if (onBack != null) {
                    BackArrowButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("diagnostics_back"),
                    )
                }
                Spacer(modifier = Modifier.height(HealthSpacing.Space3))
                Text(
                    text = "health ++",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(HealthSpacing.Space1))
                Text(
                    text = "Local Sync Diagnostics · Zero network · Read-only Health Connect mirror",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(HealthSpacing.Space2))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(HealthSpacing.Space2),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onRefresh) {
                        Text("Refresh")
                    }
                    TextButton(onClick = onOpenRationale) {
                        Text("Privacy & Data Rationale")
                    }
                }
            }

            item {
                SyncStatusCard(
                    state = state,
                    onSyncNow = onSyncNow,
                    onReopenOnboarding = onReopenOnboarding,
                )
            }

            item {
                GuardQuotaCard(state = state)
            }

            item {
                PermissionsSummaryCard(state = state)
            }

            item {
                Text(
                    text = "Record Types & Provenance (${state.typeRows.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = HealthSpacing.Space2),
                )
            }

            items(
                items = state.typeRows,
                key = { it.typeCode },
            ) { row ->
                TypeDiagnosticCard(row = row)
            }

            item {
                Spacer(modifier = Modifier.height(HealthSpacing.Space5))
            }
        }
    }
}

@Composable
private fun SyncStatusCard(
    state: SyncDiagnosticsUiState,
    onSyncNow: () -> Unit,
    onReopenOnboarding: () -> Unit,
) {
    val pillLabel = when {
        state.isSyncing -> "SYNCING"
        state.isBackedOff -> "BACKED OFF"
        else -> state.lastSyncStatus
    }
    val pillColor = when {
        state.isBackedOff || state.lastSyncStatus == "RATE_LIMITED" -> HealthStatusColors.Alert
        state.lastSyncStatus == "COMPLETED" -> HealthStatusColors.RecoveryHigh
        state.lastSyncStatus == "SKIPPED_BACKGROUND_RESTRICTED" -> HealthStatusColors.RecoveryMid
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val pillContentColor = when {
        state.isBackedOff ||
            state.lastSyncStatus == "RATE_LIMITED" ||
            state.lastSyncStatus == "COMPLETED" ->
            Color.White
        state.lastSyncStatus == "SKIPPED_BACKGROUND_RESTRICTED" ->
            Color(0xFF1A1200)
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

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
                    text = "Delta Sync",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                StatusPill(
                    label = pillLabel,
                    containerColor = pillColor,
                    contentColor = pillContentColor,
                )
            }
            Text(
                text = "Reason: ${state.lastSyncReason}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = state.lastSyncSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.lastSyncErrorCode != null) {
                Text(
                    text = "Last code: ${state.lastSyncErrorCode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = HealthStatusColors.Alert,
                )
            }
            Button(
                onClick = onSyncNow,
                enabled = !state.isSyncing,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (state.isSyncing) "Syncing…" else "Sync Now")
            }
            OutlinedButton(
                onClick = onReopenOnboarding,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Review Permissions & Battery")
            }
        }
    }
}

@Composable
private fun GuardQuotaCard(state: SyncDiagnosticsUiState) {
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
                    text = "Health Connect Guard",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                StatusPill(
                    label = if (state.isBackedOff) {
                        "BACKOFF ${state.backoffRemainingSeconds}s"
                    } else {
                        "CALLS ${state.totalGuardCalls}"
                    },
                )
            }
            Text(
                text = "Rate-limit hits: ${state.rateLimitHits} · Backoff step: ${state.backoffStep}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            for (op in state.operationCounts) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = op.operationName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = op.count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionsSummaryCard(state: SyncDiagnosticsUiState) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(HealthSpacing.Space4),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space1),
        ) {
            Text(
                text = "Permissions",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${state.grantedPermissionsCount} granted · ${state.deniedPermissionsCount} denied · ${state.unavailablePermissionsCount} unavailable",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TypeDiagnosticCard(row: TypeDiagnosticUi) {
    val pillLabel = row.lastErrorCode ?: row.permissionState.name
    val pillColor = when {
        row.lastErrorCode == "PERMISSION_DENIED" || row.permissionState == HealthPermissionState.DENIED ->
            HealthStatusColors.RecoveryMid
        row.lastErrorCode != null && row.lastErrorCode != "UNAVAILABLE" ->
            HealthStatusColors.Alert
        row.permissionState == HealthPermissionState.GRANTED ->
            HealthStatusColors.RecoveryHigh
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val pillContentColor = when {
        row.lastErrorCode == "PERMISSION_DENIED" || row.permissionState == HealthPermissionState.DENIED ->
            Color(0xFF1A1200)
        row.lastErrorCode != null && row.lastErrorCode != "UNAVAILABLE" ->
            Color.White
        row.permissionState == HealthPermissionState.GRANTED && row.lastErrorCode == null ->
            Color.White
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(HealthSpacing.Space4),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space1),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${row.recordClassName} (#${row.typeCode})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(
                    label = pillLabel,
                    containerColor = pillColor,
                    contentColor = pillContentColor,
                )
            }
            Text(
                text = "Cached records: ${row.recordCount}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            for (prov in row.provenanceLines) {
                Text(
                    text = "${prov.originPackage} · ${prov.deviceLabel} · ${prov.recordingMethodLabel} · ${prov.count}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
