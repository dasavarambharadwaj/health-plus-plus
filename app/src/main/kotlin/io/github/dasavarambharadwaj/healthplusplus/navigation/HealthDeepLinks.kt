package io.github.dasavarambharadwaj.healthplusplus.navigation

import java.io.UnsupportedEncodingException
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Canonical internal deep-link destinations (`E03-REQ-10`).
 * Plain JVM data types only so URI routing stays unit-testable without Android runtime.
 */
sealed interface HealthDeepLink {
    data object TodayTrack : HealthDeepLink

    data class WorkoutDetail(val recordId: String) : HealthDeepLink
}

/**
 * Pure-Kotlin internal URI helpers using [URLEncoder]/[URLDecoder] (zero `android.net.Uri`)
 * so encoded workout IDs round-trip cleanly on a plain JVM (`E03-REQ-10`, `INV-1`).
 *
 * No exported `intent-filter` is declared in the manifest; these URIs are dispatched
 * internally to `MainActivity`.
 */
object HealthDeepLinks {
    const val SCHEME = "healthplusplus"
    const val BASE_URI = "$SCHEME://"
    const val HOST_TODAY = "today"
    const val HOST_WORKOUT = "workout"
    const val PATH_TRACK = "track"

    const val TODAY_TRACK_URI = "healthplusplus://today/track"
    const val WORKOUT_URI_PREFIX = "healthplusplus://workout/"

    fun todayTrackUri(): String = TODAY_TRACK_URI

    fun workoutDetailUri(recordId: String): String =
        "$WORKOUT_URI_PREFIX${encodePathSegment(recordId)}"

    fun parse(rawUri: String?): HealthDeepLink? {
        if (rawUri.isNullOrBlank()) return null
        val trimmed = rawUri.trim()
        if (!trimmed.startsWith(BASE_URI, ignoreCase = true)) return null

        // Strip any query/fragment before matching the canonical path.
        val authorityAndPath = trimmed.substring(BASE_URI.length).substringBefore('?').substringBefore('#')
        if (authorityAndPath.isEmpty()) return null
        val segments = authorityAndPath.split('/')
        if (segments.size != 2) return null

        val host = segments[0]
        val path = segments[1]
        return when {
            host.equals(HOST_TODAY, ignoreCase = true) &&
                path.equals(PATH_TRACK, ignoreCase = true) -> HealthDeepLink.TodayTrack

            host.equals(HOST_WORKOUT, ignoreCase = true) && path.isNotEmpty() -> {
                val decoded = decodePathSegment(path)
                if (decoded.isEmpty()) null else HealthDeepLink.WorkoutDetail(decoded)
            }

            else -> null
        }
    }

    fun encodePathSegment(value: String): String =
        try {
            // String-charset overloads are API 1; the Charset overloads require API 33.
            URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
        } catch (_: UnsupportedEncodingException) {
            value
        }

    fun decodePathSegment(value: String): String =
        try {
            URLDecoder.decode(value, StandardCharsets.UTF_8.name())
        } catch (_: IllegalArgumentException) {
            value
        } catch (_: UnsupportedEncodingException) {
            value
        }
}
