package io.github.dasavarambharadwaj.healthplusplus.designsystem.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing

/**
 * Calm tonal status pill aligned with DESIGN.md rounded-full pill surfaces.
 */
@Composable
fun StatusPill(
    label: String,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(percent = 50),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            modifier = Modifier.padding(
                horizontal = HealthSpacing.Space3,
                vertical = HealthSpacing.Space1,
            ),
        )
    }
}
