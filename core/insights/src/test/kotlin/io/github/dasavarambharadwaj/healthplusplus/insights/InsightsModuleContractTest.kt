package io.github.dasavarambharadwaj.healthplusplus.insights

import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindow
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.CitationId
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitation
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsightResult
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsightRuleContract
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsightRuleId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InsightsModuleContractTest {

    @Test
    fun insightContractsOperateOnPureJvm() {
        val citation = InstitutionalCitation(
            id = CitationId("test-ref-1"),
            title = "Reference Guideline",
            institution = "Example Health Institute",
            referenceYear = 2025,
            referenceUrl = "https://example.org/guideline",
        )
        val rule = object : InsightRuleContract<Int> {
            override val id: InsightRuleId = InsightRuleId("sample-rule")
            override val citationIds: List<CitationId> = listOf(citation.id)

            override fun evaluate(input: Int): InsightResult {
                return InsightResult(
                    ruleId = id,
                    summaryText = "Sample value: $input",
                    citationIds = citationIds,
                    baselineWindow = BaselineWindow(dayCount = 14, minimumSamples = 7),
                )
            }
        }

        val result = rule.evaluate(42)
        assertEquals(InsightRuleId("sample-rule"), result.ruleId)
        assertEquals(listOf(citation.id), result.citationIds)
        assertTrue(result.baselineWindow?.dayCount == 14)
    }

    @Test(expected = IllegalArgumentException::class)
    fun baselineWindowRejectsNonPositiveDays() {
        BaselineWindow(dayCount = 0, minimumSamples = 1)
    }
}
