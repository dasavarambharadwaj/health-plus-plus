package io.github.dasavarambharadwaj.healthplusplus.insights

import io.github.dasavarambharadwaj.healthplusplus.insights.rules.InsightEvaluation

internal fun <T> InsightEvaluation<T>.requireComputed(): InsightEvaluation.Computed<T> =
    this as InsightEvaluation.Computed<T>

internal fun <T> InsightEvaluation<T>.requireInsufficient(): InsightEvaluation.InsufficientData<T> =
    this as InsightEvaluation.InsufficientData<T>
