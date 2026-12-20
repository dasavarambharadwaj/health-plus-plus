package io.github.dasavarambharadwaj.healthplusplus.features.you

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthColors

/**
 * Stage 1 `You` tab placeholder (`E03-REQ-01`) that keeps existing Diagnostics, Onboarding,
 * and Privacy Rationale entry points reachable until `E10` settings/export UI lands.
 */
@Composable
fun YouPlaceholderScreen(
    onOpenDiagnostics: () -> Unit,
    onReopenOnboarding: () -> Unit,
    onOpenRationale: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("you_placeholder"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HealthSpacing.CompactHorizontalMargin, vertical = HealthSpacing.Space5),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space3),
        ) {
            Text(
                text = "You",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Stage 1 placeholder",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "Theme, export, and data-control settings arrive in a later stage. Local sync diagnostics and permission review remain available below.",
                style = MaterialTheme.typography.bodySmall,
                color = LocalHealthColors.current.inkSecondary,
            )
            Button(
                onClick = onOpenDiagnostics,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("you_open_diagnostics"),
            ) {
                Text("Open Sync Diagnostics")
            }
            OutlinedButton(
                onClick = onReopenOnboarding,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("you_reopen_onboarding"),
            ) {
                Text("Review Onboarding & Permissions")
            }
            OutlinedButton(
                onClick = onOpenRationale,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("you_open_rationale"),
            ) {
                Text("Privacy & Data Rationale")
            }
        }
    }
}
