package io.github.dasavarambharadwaj.healthplusplus.insights.citations

/**
 * Stable identifier for an open institutional citation referenced by derived rules (`INV-3`).
 */
@JvmInline
value class CitationId(val value: String)

/**
 * Reference metadata describing an open, non-proprietary source backing an insight rule.
 * Concrete rule catalogs are populated in E02.
 */
data class InstitutionalCitation(
    val id: CitationId,
    val title: String,
    val institution: String,
    val referenceYear: Int,
    val referenceUrl: String,
)
