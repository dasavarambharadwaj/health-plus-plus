package io.github.dasavarambharadwaj.healthplusplus.insights.baselines

/**
 * Describes the rolling calendar window used to compute a personal baseline in E02.
 */
data class BaselineWindow(
    val dayCount: Int,
    val minimumSamples: Int,
) {
    init {
        require(dayCount > 0) { "Baseline window dayCount must be positive" }
        require(minimumSamples > 0) { "Baseline window minimumSamples must be positive" }
    }
}

/**
 * Pure deterministic baseline calculator contract implemented by E02.
 */
interface BaselineCalculator<in TInput, out TBaseline> {
    val window: BaselineWindow

    fun compute(samples: List<TInput>): TBaseline?
}
