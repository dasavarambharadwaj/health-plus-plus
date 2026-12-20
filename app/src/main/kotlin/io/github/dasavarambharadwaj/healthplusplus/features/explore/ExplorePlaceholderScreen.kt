package io.github.dasavarambharadwaj.healthplusplus.features.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthColors

/**
 * Stage 1 `Explore` tab placeholder (`E03-REQ-01`). The all-metric viewer and denied-category
 * grant flow belong to a later story; this intentionally renders no metric viewer yet.
 */
@Composable
fun ExplorePlaceholderScreen(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("explore_placeholder"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HealthSpacing.CompactHorizontalMargin, vertical = HealthSpacing.Space5),
            verticalArrangement = Arrangement.spacedBy(HealthSpacing.Space3),
        ) {
            Text(
                text = "Explore",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Stage 1 placeholder",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "The full all-metric catalog and category viewer will live here in a later stage. Today currently shows your pinned raw Health Connect metrics and Today's Track.",
                style = MaterialTheme.typography.bodySmall,
                color = LocalHealthColors.current.inkSecondary,
            )
        }
    }
}
