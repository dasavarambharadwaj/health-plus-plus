package io.github.dasavarambharadwaj.healthplusplus.features.insights

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthRadii
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.HealthSpacing
import io.github.dasavarambharadwaj.healthplusplus.designsystem.tokens.LocalHealthColors
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.CitationId
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitation
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitationCatalog

/**
 * Payload displayed inside the locked V1 **`Evidence & Reference`** bottom sheet (`E07` shared,
 * reused across `E08` and `E09` to enforce `INV-3`).
 */
data class EvidenceDisclosureUi(
    val title: String,
    val ruleId: String,
    val summaryText: String,
    val windowNote: String? = null,
    val caveatText: String? = null,
    val citations: List<InstitutionalCitation> = emptyList(),
) {
    companion object {
        fun fromCitationIds(
            title: String,
            ruleId: String,
            summaryText: String,
            citationIds: List<CitationId>,
            windowNote: String? = null,
            caveatText: String? = null,
        ): EvidenceDisclosureUi = EvidenceDisclosureUi(
            title = title,
            ruleId = ruleId,
            summaryText = summaryText,
            windowNote = windowNote,
            caveatText = caveatText,
            citations = citationIds.mapNotNull(InstitutionalCitationCatalog::byId),
        )
    }
}

/**
 * Locked V1 quiet footnote pill (`ⓘ [Institution Year]`). Keeps cards visual-first while making
 * open institutional sources one tap away (`INV-3`).
 */
@Composable
fun CitationFootnotePill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.primary,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(containerColor)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = "ⓘ $label",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EvidenceBottomSheetHost(
    disclosure: EvidenceDisclosureUi?,
    onDismiss: () -> Unit,
) {
    if (disclosure == null) return
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = HealthRadii.Large, topEnd = HealthRadii.Large),
    ) {
        EvidenceSheetContent(disclosure)
    }
}

@Composable
fun EvidenceSheetContent(disclosure: EvidenceDisclosureUi) {
    val colors = LocalHealthColors.current
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("evidence_bottom_sheet")
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HealthSpacing.CompactHorizontalMargin)
            .padding(bottom = HealthSpacing.Space6),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = disclosure.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Educational reference only",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary,
            )
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "NON-DIAGNOSTIC SUMMARY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = colors.inkSecondary,
                )
                Text(
                    text = disclosure.summaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        disclosure.windowNote?.takeIf(String::isNotBlank)?.let { note ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "CALCULATION & BASELINE WINDOW",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = colors.inkSecondary,
                    )
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        disclosure.caveatText?.takeIf(String::isNotBlank)?.let { caveat ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = caveat,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
        if (disclosure.citations.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "INSTITUTIONAL CITATIONS (${disclosure.citations.size})",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = colors.inkSecondary,
                )
                disclosure.citations.forEach { citation ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(citation.referenceUrl)),
                                    )
                                }
                            },
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = citation.title,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${citation.institution} · ${citation.referenceYear}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = citation.referenceUrl,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                color = colors.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = "Offline privacy: links open externally only if you tap them — health ++ makes zero network requests.",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = colors.inkSecondary,
        )
    }
}

/**
 * Reusable SWC / SD personal baseline track (`E07` shared).
 */
@Composable
fun BaselineRangeTrack(
    markerFraction: Float,
    bandStartFraction: Float,
    bandEndFraction: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val start = bandStartFraction.coerceIn(0f, 1f)
    val end = bandEndFraction.coerceIn(start, 1f)
    val marker = markerFraction.coerceIn(0f, 1f)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val widthDp = maxWidth
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
        Box(
            modifier = Modifier
                .offset(x = widthDp * start)
                .fillMaxWidth((end - start).coerceIn(0.05f, (1f - start).coerceAtLeast(0.05f)))
                .height(8.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(accentColor.copy(alpha = 0.35f)),
        )
        Box(
            modifier = Modifier
                .offset(x = ((widthDp * marker) - 7.dp).coerceIn(0.dp, (widthDp - 14.dp).coerceAtLeast(0.dp)))
                .size(14.dp)
                .clip(CircleShape)
                .background(accentColor),
        )
    }
}

@Composable
fun InsufficientBaselineBar(
    currentSamples: Int,
    requiredSamples: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    val fraction = if (requiredSamples <= 0) 0f else (currentSamples.toFloat() / requiredSamples).coerceIn(0f, 1f)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = LocalHealthColors.current.inkSecondary,
            )
            Text(
                text = "$currentSamples / $requiredSamples",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

@Composable
fun UrgentReferenceBanner(
    message: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = modifier
            .fillMaxWidth()
            .testTag("urgent_reference_banner"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = "URGENT REFERENCE NOTICE · NON-DIAGNOSTIC",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}
