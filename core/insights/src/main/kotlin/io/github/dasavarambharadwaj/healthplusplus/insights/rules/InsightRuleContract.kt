package io.github.dasavarambharadwaj.healthplusplus.insights.rules

import io.github.dasavarambharadwaj.healthplusplus.insights.baselines.BaselineWindow
import io.github.dasavarambharadwaj.healthplusplus.insights.citations.CitationId
import kotlinx.serialization.Serializable

/**
 * Stable identifier for a deterministic rule implemented in E02.
 */
@Serializable
@JvmInline
value class InsightRuleId(val value: String)

/**
 * Non-diagnostic output envelope emitted by deterministic insight rules (`INV-3`).
 */
@Serializable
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

/**
 * Biological reference sex used solely for open norm-table lookups (`FRIEND 2022`, `Gallagher 2000`,
 * `Mifflin–St Jeor`). Never inferred when unset (`INV-4`).
 */
@Serializable
enum class BiologicalSex {
    MALE,
    FEMALE,
}

/**
 * Optional caller-supplied on-device profile context stored in `app_state.db` (`E10`, `INV-1`, `INV-4`).
 * All fields default to null/false so rules degrade gracefully when unset.
 */
@Serializable
data class UserProfileContext(
    val ageYears: Int? = null,
    val biologicalSex: BiologicalSex? = null,
    val measuredHrMaxBpm: Double? = null,
    val diabetesContext: Boolean = false,
    val customDailyStepTarget: Int? = null,
)

/**
 * Typed reason why a rule returned [InsightEvaluation.InsufficientData] (`INV-4`).
 */
@Serializable
enum class InsufficientDataReason {
    PERMISSION_DENIED,
    FEATURE_UNAVAILABLE,
    NO_DATA,
    INSUFFICIENT_BASELINE,
    INVALID_INPUT,
    LOW_CGM_DENSITY,
    EXCESSIVE_UNKNOWN_STAGES,
    MISSING_STAGES,
    MISSING_DEMOGRAPHICS,
    UNSUPPORTED_AGE,
    OUT_OF_RANGE_SCALE,
    MISSING_HEIGHT_OR_WEIGHT,
    NON_CGM_SPECIMEN,
    UNMAPPED_CONTEXT,
}

/**
 * Relative position of a metric against its personal rolling baseline band.
 */
@Serializable
enum class BaselinePosition(val label: String) {
    BELOW_USUAL("below usual range"),
    WITHIN_USUAL("within usual range"),
    ABOVE_USUAL("above usual range"),
}

/**
 * Explicit typed evaluation outcome emitted by Story 2.2 rule evaluators (`INV-4`).
 * [InsufficientData] may carry a non-null [partialPayload] when a raw reading can still be shown safely.
 */
sealed interface InsightEvaluation<out T> {
    val ruleId: InsightRuleId
    val citationIds: List<CitationId>
    val baselineWindow: BaselineWindow?

    data class Computed<T>(
        val result: InsightResult,
        val payload: T,
    ) : InsightEvaluation<T> {
        override val ruleId: InsightRuleId get() = result.ruleId
        override val citationIds: List<CitationId> get() = result.citationIds
        override val baselineWindow: BaselineWindow? get() = result.baselineWindow
    }

    data class InsufficientData<T>(
        override val ruleId: InsightRuleId,
        val reason: InsufficientDataReason,
        val detail: String,
        override val citationIds: List<CitationId>,
        override val baselineWindow: BaselineWindow? = null,
        val partialPayload: T? = null,
    ) : InsightEvaluation<T>
}

@Serializable
enum class InsightStatus {
    COMPUTED,
    INSUFFICIENT_DATA,
}

/**
 * Plain serializable insight envelope persisted into `app_state.db` (`AD-3`).
 * Contains zero Android types.
 */
@Serializable
data class SerializedInsightEnvelope(
    val ruleId: InsightRuleId,
    val status: InsightStatus,
    val summaryText: String,
    val citationIds: List<CitationId>,
    val baselineWindow: BaselineWindow? = null,
    val insufficientDataReason: InsufficientDataReason? = null,
    val payloadJson: String? = null,
    val evaluatedAtEpochMillis: Long? = null,
)

fun <T> InsightEvaluation<T>.toEnvelope(
    payloadEncoder: ((T) -> String)? = null,
    evaluatedAtEpochMillis: Long? = null,
): SerializedInsightEnvelope = when (this) {
    is InsightEvaluation.Computed -> SerializedInsightEnvelope(
        ruleId = ruleId,
        status = InsightStatus.COMPUTED,
        summaryText = result.summaryText,
        citationIds = citationIds,
        baselineWindow = baselineWindow,
        insufficientDataReason = null,
        payloadJson = payloadEncoder?.invoke(payload),
        evaluatedAtEpochMillis = evaluatedAtEpochMillis,
    )
    is InsightEvaluation.InsufficientData -> SerializedInsightEnvelope(
        ruleId = ruleId,
        status = InsightStatus.INSUFFICIENT_DATA,
        summaryText = detail,
        citationIds = citationIds,
        baselineWindow = baselineWindow,
        insufficientDataReason = reason,
        payloadJson = partialPayload?.let { payloadEncoder?.invoke(it) },
        evaluatedAtEpochMillis = evaluatedAtEpochMillis,
    )
}
