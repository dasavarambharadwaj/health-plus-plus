package io.github.dasavarambharadwaj.healthplusplus

import io.github.dasavarambharadwaj.healthplusplus.navigation.HealthDeepLink
import io.github.dasavarambharadwaj.healthplusplus.navigation.HealthDeepLinks
import io.github.dasavarambharadwaj.healthplusplus.navigation.HealthRoutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM tests for internal deep-link parsing, URL-encoded record IDs, and plain string
 * routes (`E03-REQ-10`, `INV-1`). Zero Android classes are required.
 */
class HealthDeepLinksTest {

    @Test
    fun canonicalTodayTrackUriParsesToTodayTrack() {
        assertEquals("healthplusplus://today/track", HealthDeepLinks.TODAY_TRACK_URI)
        assertEquals(HealthDeepLinks.TODAY_TRACK_URI, HealthDeepLinks.todayTrackUri())
        assertEquals(HealthDeepLink.TodayTrack, HealthDeepLinks.parse(HealthDeepLinks.TODAY_TRACK_URI))
        assertEquals(
            HealthDeepLink.TodayTrack,
            HealthDeepLinks.parse("healthplusplus://TODAY/TRACK"),
        )
        assertEquals(
            HealthDeepLink.TodayTrack,
            HealthDeepLinks.parse("healthplusplus://today/track?source=test#fragment"),
        )
        assertEquals(
            HealthRoutes.TODAY,
            HealthRoutes.routeFor(HealthDeepLink.TodayTrack),
        )
    }

    @Test
    fun encodedWorkoutIdsRoundTripCleanlyOnPureJvm() {
        val ids = listOf(
            "abc-123",
            "session/2026-12-20",
            "run 5/10",
            "workout?a=1#two",
            "plus+space%percent",
            "ワークアウト / 朝",
        )
        for (recordId in ids) {
            val uri = HealthDeepLinks.workoutDetailUri(recordId)
            assertTrue("URI must use canonical prefix", uri.startsWith(HealthDeepLinks.WORKOUT_URI_PREFIX))
            assertFalse("Path segment must be URL encoded", uri.substringAfterLast('/').contains(' '))
            assertEquals(
                "Deep-link URI must round-trip for $recordId",
                HealthDeepLink.WorkoutDetail(recordId),
                HealthDeepLinks.parse(uri),
            )

            val route = HealthRoutes.workout(recordId)
            assertTrue(route.startsWith("workout/"))
            val encodedArg = route.removePrefix("workout/")
            assertEquals(
                "Route argument must round-trip for $recordId",
                recordId,
                HealthRoutes.decodeWorkoutArg(encodedArg),
            )
            assertEquals(
                route,
                HealthRoutes.routeFor(HealthDeepLink.WorkoutDetail(recordId)),
            )
        }
    }

    @Test
    fun encodedWorkoutIdAlsoAcceptsQueryAndFragmentAfterPath() {
        val recordId = "session/with space"
        val encoded = HealthDeepLinks.encodePathSegment(recordId)
        assertEquals(
            HealthDeepLink.WorkoutDetail(recordId),
            HealthDeepLinks.parse("healthplusplus://workout/$encoded?ignored=true"),
        )
    }

    @Test
    fun invalidOrForeignUrisReturnNullCalmly() {
        val invalid = listOf(
            null,
            "",
            "   ",
            "https://today/track",
            "healthplusplus://today",
            "healthplusplus://today/track/extra",
            "healthplusplus://today/other",
            "healthplusplus://workout/",
            "healthplusplus://workout",
            "healthplusplus://unknown/track",
            "healthplusplus://today/../workout/abc",
        )
        for (raw in invalid) {
            assertNull("Expected null for $raw", HealthDeepLinks.parse(raw))
        }
    }

    @Test
    fun routePatternUsesPlainStringRecordIdArgument() {
        assertEquals("today", HealthRoutes.TODAY)
        assertEquals("explore", HealthRoutes.EXPLORE)
        assertEquals("you", HealthRoutes.YOU)
        assertEquals("sync_diagnostics", HealthRoutes.SYNC_DIAGNOSTICS)
        assertEquals("workout/{recordId}", HealthRoutes.WORKOUT_PATTERN)
        assertEquals("workout/detail", HealthRoutes.workoutDetail("detail"))
    }
}
