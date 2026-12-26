package io.github.dasavarambharadwaj.healthplusplus.insights

import io.github.dasavarambharadwaj.healthplusplus.insights.citations.CitationId
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.InstitutionalCitationCatalog
import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsightCatalogRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InstitutionalCitationCatalogTest {

    @Test
    fun catalogContainsAll66UniqueCitationsWithValidMetadata() {
        val all = InstitutionalCitationCatalog.all()
        assertEquals(66, all.size)
        assertEquals(66, InstitutionalCitationCatalog.size)
        assertEquals(66, InstitutionalCitationCatalog.allIds().size)

        for (citation in all) {
            assertTrue("Empty id", citation.id.value.isNotBlank())
            assertTrue("Empty title for ${citation.id.value}", citation.title.isNotBlank())
            assertTrue("Empty institution for ${citation.id.value}", citation.institution.isNotBlank())
            assertTrue("Invalid year for ${citation.id.value}", citation.referenceYear in 1990..2030)
            assertTrue(
                "URL must be https:// for ${citation.id.value}",
                citation.referenceUrl.startsWith("https://"),
            )
            assertNotNull(InstitutionalCitationCatalog.byId(citation.id))
        }
    }

    @Test
    fun spotCheckApprovedCitationsExist() {
        assertEquals(2025, InstitutionalCitationCatalog.requireById(CitationId("ding_steps_2025")).referenceYear)
        assertEquals(2025, InstitutionalCitationCatalog.requireById(CitationId("aha_acc_bp_2025")).referenceYear)
        assertEquals(2026, InstitutionalCitationCatalog.requireById(CitationId("ada_soc_2026_dx")).referenceYear)
        assertEquals(2022, InstitutionalCitationCatalog.requireById(CitationId("friend_2022")).referenceYear)
        assertEquals(2000, InstitutionalCitationCatalog.requireById(CitationId("gallagher_bf_2000")).referenceYear)
        assertEquals(2019, InstitutionalCitationCatalog.requireById(CitationId("geneva_temp_2019")).referenceYear)
        assertNotNull(InstitutionalCitationCatalog.byId(CitationId("compendium_2024")))
    }

    @Test
    fun all41RulesResolveAllCitationsInCatalog() {
        assertEquals(41, InsightCatalogRegistry.allRuleIds.size)
        assertEquals(41, InsightCatalogRegistry.citationsByRule.size)
        assertEquals(emptyList<Any>(), InsightCatalogRegistry.findUnresolvedCitations())
        assertTrue(InsightCatalogRegistry.validateAllCitationsResolvable())
    }
}
