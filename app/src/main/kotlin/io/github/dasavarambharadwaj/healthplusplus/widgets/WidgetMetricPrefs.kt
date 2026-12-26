package io.github.dasavarambharadwaj.healthplusplus.widgets

import android.content.Context
import io.github.dasavarambharadwaj.healthplusplus.features.today.TodayMetricCatalog

/**
 * Lightweight per-widget `SharedPreferences` store persisting the user's chosen metric keys
 * (in exact display order) for each `appWidgetId`. Zero Room schema migration required.
 */
object WidgetMetricPrefs {
    private const val PREFS_NAME = "widget_metric_prefs"
    private const val KEY_PREFIX = "metrics_"

    private val defaultOrder: List<String> = listOf(
        TodayMetricCatalog.KEY_STEPS,
        TodayMetricCatalog.KEY_SLEEP,
        TodayMetricCatalog.KEY_READINESS,
        TodayMetricCatalog.KEY_HEART_RATE,
        TodayMetricCatalog.KEY_DISTANCE,
        TodayMetricCatalog.KEY_ACTIVE_BURN,
        TodayMetricCatalog.KEY_HRV,
        TodayMetricCatalog.KEY_RESTING_HR,
        TodayMetricCatalog.KEY_SLEEP_SCORE,
        TodayMetricCatalog.KEY_CARDIO_LOAD,
    )

    fun defaultsForCount(slotCount: Int): List<String> =
        defaultOrder.take(slotCount.coerceIn(1, 10))

    fun getSelectedKeys(context: Context, appWidgetId: Int, slotCount: Int): List<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("$KEY_PREFIX$appWidgetId", null)
        if (raw.isNullOrBlank()) return defaultsForCount(slotCount)
        val parsed = raw.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() && TodayMetricCatalog.definition(it) != null }
            .distinct()
            .take(slotCount)
        return if (parsed.isEmpty()) defaultsForCount(slotCount) else parsed
    }

    fun saveSelectedKeys(context: Context, appWidgetId: Int, keys: List<String>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("$KEY_PREFIX$appWidgetId", keys.distinct().joinToString(","))
            .commit()
    }

    fun removeWidget(context: Context, appWidgetId: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove("$KEY_PREFIX$appWidgetId").apply()
    }
}
