package io.github.dasavarambharadwaj.healthplusplus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.dasavarambharadwaj.healthplusplus.designsystem.theme.HealthPlusPlusTheme
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing

/**
 * Handles both Android <=13 (`ACTION_SHOW_PERMISSIONS_RATIONALE`) and Android 14+
 * (`.ViewPermissionUsageActivity` alias for `VIEW_PERMISSION_USAGE`) rationale intents (`E01-REQ-04`).
 */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HealthPlusPlusTheme {
                RationaleScreen(onClose = ::finish)
            }
        }
    }
}

@Composable
private fun RationaleScreen(onClose: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HealthSpacing.Space5, vertical = HealthSpacing.Space5),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space4),
        ) {
            Text(
                text = "Privacy & Data Rationale",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )

            RationaleSection(
                title = "100% Local & Offline",
                body = "health ++ does not declare the Android INTERNET permission and never sends health records, analytics, or crash reports off your device.",
            )

            RationaleSection(
                title = "Strict Read-Only Access",
                body = "health ++ only requests read permissions for Health Connect records. It never writes, edits, or deletes data stored in Health Connect.",
            )

            RationaleSection(
                title = "Separate On-Device Storage",
                body = "Cached Health Connect records live in health_cache.db. Your app settings and saved permission states live separately in app_state.db. Both databases are excluded from cloud backup and Android 12+ device-to-device transfer.",
            )

            RationaleSection(
                title = "Background, History & Workout Routes",
                body = "Background read access lets the app sync locally when closed. History access unlocks records older than 30 days. Workout route GPS access is controlled manually inside Health Connect settings. Denying any permission only disables that data category.",
            )

            RationaleSection(
                title = "Revoking Access",
                body = "You can change or revoke any permission at any time from Android Settings > Health Connect > App permissions > health ++.",
            )

            Spacer(modifier = Modifier.height(HealthSpacing.Space2))

            Button(
                onClick = onClose,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Close")
            }
        }
    }
}

@Composable
private fun RationaleSection(title: String, body: String) {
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
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
