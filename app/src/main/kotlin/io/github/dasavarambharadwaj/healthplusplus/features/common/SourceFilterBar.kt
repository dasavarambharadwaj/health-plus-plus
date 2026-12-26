package io.github.dasavarambharadwaj.healthplusplus.features.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Compact, theme-matched source selector strip shown across Overview, Explore, and detail pages.
 * Lets the user switch between:
 * - Combined (all sources, honoring their configured priority source on conflicts)
 * - Single source (show data strictly from one connected app/device)
 */
@Composable
fun SourceFilterBar(
    availableSources: List<String>,
    selected: SourceFilterPreference,
    onSelect: (SourceFilterPreference) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (availableSources.isEmpty()) return
    val distinctSources = availableSources.distinct().sortedBy { FriendlyLabels.appLabel(it).lowercase() }
    val allSelected = !selected.isSingleSourceActive

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("source_filter_bar"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val allLabel = if (selected.isPriorityActive && selected.primaryPackage != null) {
            "Combined · ${FriendlyLabels.appLabel(selected.primaryPackage)} first"
        } else {
            "All sources"
        }
        SourceChip(
            label = allLabel,
            selected = allSelected,
            testTag = "source_chip_all",
            onClick = {
                onSelect(
                    selected.copy(mode = SourceFilterMode.COMBINED_PRIORITY),
                )
            },
        )
        distinctSources.forEach { pkg ->
            val isSelected = selected.isSingleSourceActive && selected.primaryPackage == pkg
            SourceChip(
                label = FriendlyLabels.appLabel(pkg),
                selected = isSelected,
                testTag = "source_chip_${pkg.substringAfterLast('.').lowercase()}",
                onClick = {
                    onSelect(
                        SourceFilterPreference(
                            mode = SourceFilterMode.SINGLE_SOURCE,
                            primaryPackage = pkg,
                        ),
                    )
                },
            )
        }
    }
}

@Composable
private fun SourceChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val bg = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val fg = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
    } else {
        Color.Transparent
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(percent = 50))
            .clickable(role = Role.Tab, onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
