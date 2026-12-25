package io.github.dasavarambharadwaj.healthplusplus.insights.rules

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Locale-stable formatting helpers for `summaryText` display strings.
 * Rule thresholds are always evaluated on unrounded `Double` values before calling these helpers.
 */
internal object DisplayFormat {
    fun int(value: Double): String = if (value.isFinite()) value.roundToInt().toString() else "N/A"

    fun dec1(value: Double): String =
        if (value.isFinite()) String.format(Locale.US, "%.1f", value) else "N/A"

    fun dec2(value: Double): String =
        if (value.isFinite()) String.format(Locale.US, "%.2f", value) else "N/A"

    fun signedDec1(value: Double): String =
        if (value.isFinite()) String.format(Locale.US, "%+.1f", value) else "N/A"

    fun signedDec2(value: Double): String =
        if (value.isFinite()) String.format(Locale.US, "%+.2f", value) else "N/A"

    fun signedInt(value: Double): String =
        if (value.isFinite()) {
            val r = value.roundToInt()
            if (r >= 0) "+$r" else r.toString()
        } else {
            "N/A"
        }

    fun optInt(value: Double?): String = value?.let { int(it) } ?: "N/A"

    fun optDec1(value: Double?): String = value?.let { dec1(it) } ?: "N/A"

    fun optDec2(value: Double?): String = value?.let { dec2(it) } ?: "N/A"

    fun optSignedDec1(value: Double?): String = value?.let { signedDec1(it) } ?: "N/A"
}
