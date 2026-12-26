package io.github.dasavarambharadwaj.healthplusplus.navigation

/**
 * Plain string navigation routes (`R8`-safe, zero reflection/type-safe serialization routes)
 * for the `Today / Explore / You` shell and basic destinations (`E03-REQ-01`, `E03-REQ-10`).
 */
object HealthRoutes {
    const val TODAY = "today"
    const val EXPLORE = "explore"
    const val EXPLORE_VITALS = "explore/vitals"
    const val EXPLORE_HEART_RATE = "explore/heart_rate"
    const val EXPLORE_SLEEP = "explore/sleep"
    const val EXPLORE_SLEEP_RECOVERY = "explore/sleep_recovery"
    const val EXPLORE_WORKOUTS = "explore/workouts"
    const val EXPLORE_BODY_CLINICAL = "explore/body_clinical"
    const val ARG_SERIES_KIND = "seriesKind"
    const val METRIC_TREND_PATTERN = "explore/metric/{$ARG_SERIES_KIND}"
    const val YOU = "you"
    const val SYNC_DIAGNOSTICS = "sync_diagnostics"

    fun metricTrend(seriesKindName: String): String = "explore/metric/$seriesKindName"

    const val ARG_RECORD_ID = "recordId"
    const val WORKOUT_PATTERN = "workout/{$ARG_RECORD_ID}"
    const val WORKOUT_DETAIL_PATTERN = WORKOUT_PATTERN

    fun workout(recordId: String): String =
        "workout/${HealthDeepLinks.encodePathSegment(recordId)}"

    fun workoutDetail(recordId: String): String = workout(recordId)

    fun decodeWorkoutArg(rawArg: String?): String? =
        rawArg?.takeIf { it.isNotEmpty() }?.let(HealthDeepLinks::decodePathSegment)?.takeIf { it.isNotEmpty() }

    fun routeFor(deepLink: HealthDeepLink): String = when (deepLink) {
        HealthDeepLink.TodayTrack -> TODAY
        is HealthDeepLink.WorkoutDetail -> workout(deepLink.recordId)
    }
}
