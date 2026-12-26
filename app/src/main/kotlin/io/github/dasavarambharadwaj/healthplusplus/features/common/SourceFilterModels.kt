package io.github.dasavarambharadwaj.healthplusplus.features.common

import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.AppStateRepository
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedHeartRateMinute
import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.CachedRecordRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

enum class SourceFilterMode {
    /** Combine all synced sources; when records conflict/overlap, [SourceFilterPreference.primaryPackage] wins. */
    COMBINED_PRIORITY,

    /** Display records ONLY from [SourceFilterPreference.primaryPackage]. */
    SINGLE_SOURCE,
}

data class SourceFilterPreference(
    val mode: SourceFilterMode = SourceFilterMode.COMBINED_PRIORITY,
    val primaryPackage: String? = null,
) {
    val isSingleSourceActive: Boolean
        get() = mode == SourceFilterMode.SINGLE_SOURCE && !primaryPackage.isNullOrBlank()

    val isPriorityActive: Boolean
        get() = mode == SourceFilterMode.COMBINED_PRIORITY && !primaryPackage.isNullOrBlank()
}

const val KEY_SOURCE_FILTER_MODE = "source_filter_mode"
const val KEY_SOURCE_FILTER_PRIMARY = "source_filter_primary"

fun parseSourceFilterPreference(
    mode: String?,
    primaryPackage: String?,
): SourceFilterPreference {
    val parsedMode = when (mode?.trim()?.uppercase()) {
        SourceFilterMode.SINGLE_SOURCE.name -> SourceFilterMode.SINGLE_SOURCE
        else -> SourceFilterMode.COMBINED_PRIORITY
    }
    val cleanedPkg = primaryPackage?.trim()?.takeIf { it.isNotEmpty() }
    return SourceFilterPreference(
        mode = if (cleanedPkg == null && parsedMode == SourceFilterMode.SINGLE_SOURCE) {
            SourceFilterMode.COMBINED_PRIORITY
        } else {
            parsedMode
        },
        primaryPackage = cleanedPkg,
    )
}

fun AppStateRepository.observeSourceFilterPreference(): Flow<SourceFilterPreference> =
    combine(
        observeSetting(KEY_SOURCE_FILTER_MODE),
        observeSetting(KEY_SOURCE_FILTER_PRIMARY),
    ) { mode, primary ->
        parseSourceFilterPreference(mode, primary)
    }.distinctUntilChanged()

suspend fun AppStateRepository.saveSourceFilterPreference(
    preference: SourceFilterPreference,
    updatedEpochMs: Long,
) {
    setSetting(KEY_SOURCE_FILTER_MODE, preference.mode.name, updatedEpochMs)
    setSetting(KEY_SOURCE_FILTER_PRIMARY, preference.primaryPackage.orEmpty(), updatedEpochMs)
}

/**
 * Groups multiple internal Health Connect phone-sensor package IDs under a single canonical key
 * so `"Phone sensors"` never appears twice in the source picker.
 */
fun canonicalSourceKey(packageName: String): String {
    val pkg = packageName.trim()
    return if (pkg.startsWith("com.android.healthconnect")) {
        "group:phone_sensors"
    } else {
        pkg
    }
}

/**
 * Returns true if [rowPackage] belongs to the selected [selectedKey] (supporting both exact
 * package names and grouped keys like `"group:phone_sensors"`).
 */
fun matchesSourceKey(rowPackage: String, selectedKey: String?): Boolean {
    if (selectedKey.isNullOrBlank()) return false
    return canonicalSourceKey(rowPackage) == canonicalSourceKey(selectedKey)
}

/**
 * Applies [preference] to raw Health Connect [CachedRecordRow]s:
 * - In [SourceFilterMode.SINGLE_SOURCE], keeps ONLY rows matching [SourceFilterPreference.primaryPackage].
 * - In [SourceFilterMode.COMBINED_PRIORITY], keeps all rows (callers should prefer primary when
 *   resolving same-day conflicts via [preferPrimaryRows] or [resolveAdditiveTotal]).
 */
fun List<CachedRecordRow>.applySourceFilter(preference: SourceFilterPreference): List<CachedRecordRow> {
    if (!preference.isSingleSourceActive) return this
    val target = preference.primaryPackage
    return filter { matchesSourceKey(it.dataOriginPackage, target) }
}

/**
 * For non-additive/point-in-time records in the same bucket (e.g., a day or latest reading):
 * if [preference.primaryPackage] has records in this list, returns only those; otherwise returns
 * all records so other sources fill gaps cleanly.
 */
fun List<CachedRecordRow>.preferPrimaryRows(preference: SourceFilterPreference): List<CachedRecordRow> {
    if (isEmpty()) return this
    val filtered = applySourceFilter(preference)
    if (preference.isSingleSourceActive || !preference.isPriorityActive) return filtered
    val target = preference.primaryPackage
    val primaryRows = filtered.filter { matchesSourceKey(it.dataOriginPackage, target) }
    return if (primaryRows.isNotEmpty()) primaryRows else filtered
}

/**
 * Picks a single best record from [this] respecting [preference] (latest by startTimeEpochMs).
 */
fun List<CachedRecordRow>.pickPreferredLatest(preference: SourceFilterPreference): CachedRecordRow? =
    preferPrimaryRows(preference).maxByOrNull { it.endTimeEpochMs.coerceAtLeast(it.startTimeEpochMs) }

/**
 * Resolves an additive daily metric across multiple sources without double-counting:
 * - In [SourceFilterMode.SINGLE_SOURCE]: sum only [preference.primaryPackage].
 * - In [SourceFilterMode.COMBINED_PRIORITY] with a primary source: use primary's total if > 0,
 *   otherwise fall back to the single highest-total source.
 * - Otherwise: use the single highest-total source (no double-counting).
 */
fun List<CachedRecordRow>.resolveAdditiveTotal(
    preference: SourceFilterPreference,
    valueOf: (CachedRecordRow) -> Double,
): Double {
    val filtered = applySourceFilter(preference)
    if (filtered.isEmpty()) return 0.0
    val primary = preference.primaryPackage
    if (!primary.isNullOrBlank()) {
        val primarySum = filtered
            .filter { matchesSourceKey(it.dataOriginPackage, primary) }
            .sumOf(valueOf)
        if (primarySum > 0.0 || preference.isSingleSourceActive) return primarySum
    }
    return filtered.groupBy { canonicalSourceKey(it.dataOriginPackage) }
        .values
        .maxOfOrNull { list -> list.sumOf(valueOf) } ?: 0.0
}

/**
 * Filters [CachedHeartRateMinute] rows according to [preference].
 */
fun List<CachedHeartRateMinute>.applyHrSourceFilter(
    preference: SourceFilterPreference,
): List<CachedHeartRateMinute> {
    if (!preference.isSingleSourceActive) return this
    val target = preference.primaryPackage
    return filter { matchesSourceKey(it.dataOriginPackage, target) }
}

/**
 * Groups HR minutes by epochMinute and resolves conflicts using [preference.primaryPackage]
 * when in combined priority mode.
 */
fun List<CachedHeartRateMinute>.resolveHrMinutes(
    preference: SourceFilterPreference,
): List<CachedHeartRateMinute> {
    val filtered = applyHrSourceFilter(preference)
    if (filtered.isEmpty()) return emptyList()
    val primary = preference.primaryPackage
    return filtered.groupBy { it.epochMinute }
        .entries
        .sortedBy { it.key }
        .mapNotNull { (_, candidates) ->
            candidates.firstOrNull { !primary.isNullOrBlank() && matchesSourceKey(it.dataOriginPackage, primary) }
                ?: candidates.maxByOrNull { it.sampleCount }
        }
}
