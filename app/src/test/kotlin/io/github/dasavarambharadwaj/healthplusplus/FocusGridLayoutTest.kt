package io.github.dasavarambharadwaj.healthplusplus.features.today

import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PinnedSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusGridLayoutTest {

    @Test
    fun addingAllLargeAndSmallBoxesHasNoLimitAndOverflowsToPageThree() {
        var layout = emptyList<FocusBoxPlacement>()
        for (spec in FocusGridCatalog.largeBoxes) {
            layout = FocusGridCatalog.addBox(layout, spec.id, FocusBoxKind.LARGE, spec.metricKey)
        }
        for (def in TodayMetricCatalog.definitions) {
            layout = FocusGridCatalog.addBox(layout, FocusGridCatalog.smallIdFor(def.key), FocusBoxKind.SMALL, def.key)
        }

        // All 6 large boxes + all 12 small boxes = 18 total boxes with zero drops.
        assertEquals(FocusGridCatalog.largeBoxes.size + TodayMetricCatalog.definitions.size, layout.size)
        // 6 large (36 cells) + 12 small (24 cells) = 60 cells / 24 per 4x6 page -> >= 3 pages!
        assertTrue("Expected overflow onto page 3+", FocusGridCatalog.pageCount(layout) >= 3)
        assertNoOverlaps(layout)
    }

    @Test
    fun moveBoxSwapsWithoutOverlappingOrDroppingBoxes() {
        val initial = FocusGridCatalog.defaultLayout()
        // Move large Steps (0,0) onto large Intensity (0,2) -> clean swap!
        val swapped = FocusGridCatalog.moveBox(initial, "lg-steps-bars", targetPage = 0, targetRow = 0, targetCol = 2)
        assertEquals(initial.size, swapped.size)
        val steps = swapped.first { it.id == "lg-steps-bars" }
        val intensity = swapped.first { it.id == "lg-intensity-ring" }
        assertEquals(0, steps.row)
        assertEquals(2, steps.col)
        assertEquals(0, intensity.row)
        assertEquals(0, intensity.col)
        assertNoOverlaps(swapped)

        // Move large box down to row 3 col 0 (overlaps 3 small boxes) -> displaces safely with zero loss.
        val rearranged = FocusGridCatalog.moveBox(swapped, "lg-steps-bars", targetPage = 0, targetRow = 3, targetCol = 0)
        assertEquals(initial.size, rearranged.size)
        val movedSteps = rearranged.first { it.id == "lg-steps-bars" }
        assertEquals(3, movedSteps.row)
        assertEquals(0, movedSteps.col)
        assertNoOverlaps(rearranged)
    }

    @Test
    fun largeBoxClampsInsideFourBySixBounds() {
        val initial = FocusGridCatalog.defaultLayout()
        // Row 5 is invalid for a 3-row-tall metric box large -> clamps to row 3.
        val moved = FocusGridCatalog.moveBox(initial, "lg-steps-bars", targetPage = 0, targetRow = 5, targetCol = 3)
        val box = moved.first { it.id == "lg-steps-bars" }
        assertEquals(3, box.row)
        assertEquals(2, box.col)
        assertNoOverlaps(moved)
    }

    @Test
    fun codecRoundTripsV2LayoutAndMigratesLegacyKeys() {
        val layout = FocusGridCatalog.addBox(
            FocusGridCatalog.defaultLayout(),
            "lg-steps-ring",
            FocusBoxKind.LARGE,
            TodayMetricCatalog.KEY_STEPS,
            preferredPage = 2,
        )
        val encoded = FocusGridCatalog.encodeToPinnedSlots(layout)
        val decoded = FocusGridCatalog.decodeFromPinnedSlots(encoded)
        assertEquals(layout, decoded)

        val legacy = listOf(
            PinnedSlot(0, "steps", 0),
            PinnedSlot(1, "sleep", 0),
            PinnedSlot(2, "hrv", 0),
        )
        val fromLegacy = FocusGridCatalog.decodeFromPinnedSlots(legacy)
        assertEquals(3, fromLegacy.size)
        assertTrue(fromLegacy.all { it.kind == FocusBoxKind.SMALL })
        assertNoOverlaps(fromLegacy)
    }

    @Test
    fun defaultLayoutIncludesAllScoreBoxesAndRoundTripsCodec() {
        val initial = FocusGridCatalog.defaultLayout()
        assertNoOverlaps(initial)
        for (key in TodayMetricCatalog.scoreKeys) {
            assertTrue("Missing score box $key in defaultLayout", initial.any { it.metricKey == key })
        }
        val encoded = FocusGridCatalog.encodeToPinnedSlots(initial)
        val decoded = FocusGridCatalog.decodeFromPinnedSlots(encoded)
        assertEquals(initial, decoded)
    }

    private fun assertNoOverlaps(placements: List<FocusBoxPlacement>) {
        for (i in placements.indices) {
            val a = placements[i]
            assertTrue("Out of bounds: $a", FocusGridCatalog.isInBounds(a.row, a.col, a.kind))
            for (j in i + 1 until placements.size) {
                val b = placements[j]
                assertFalse("Overlap between $a and $b", a.overlaps(b))
            }
        }
    }
}
