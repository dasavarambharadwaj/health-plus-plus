package io.github.dasavarambharadwaj.healthplusplus.insights.rules

import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindow
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.CitationId

/**
 * Stable identifier for a deterministic rule implemented in E02.
 */
@JvmInline
value class InsightRuleId(val value: String)

/**
 * Non-diagnostic output envelope emitted by deterministic insight rules (`INV-3`).
 */
data class InsightResult(
    val ruleId: InsightRuleId,
    val summaryText: String,
    val citationIds: List<CitationId>,
    val baselineWindow: BaselineWindow? = null,
)

/**
 * Pure Kotlin/JVM contract for E02 rules. Keeps zero Android or database dependencies.
 */
interface InsightRuleContract<in TInput> {
    val id: InsightRuleId
    val citationIds: List<CitationId>

    fun evaluate(input: TInput): InsightResult?
}
