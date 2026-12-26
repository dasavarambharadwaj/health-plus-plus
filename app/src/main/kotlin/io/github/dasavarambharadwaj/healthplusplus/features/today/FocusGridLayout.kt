package io.github.dasavarambharadwaj.healthplusplus.features.today

import io.github.dasavarambharadwaj.healthplusplus.healthdata.repository.PinnedSlot

/**
 * Fixed 4x6 Focus grid layout engine for `Today`:
 * - Grid per page: `4` logical columns x `6` rows = `24` cells (`417dp` locked height).
 * - **`metric box small`**: `1x2` (`rowSpan = 1`, `colSpan = 2`).
 * - **`metric box large`**: `3x2` (`rowSpan = 3`, `colSpan = 2`).
 * - Unlimited `metric box large` and `metric box small` boxes; overflow automatically creates
 *   Page 2, Page 3, Page 4, etc.
 */
enum class FocusBoxKind(val rowSpan: Int, val colSpan: Int) {
    SMALL(rowSpan = 1, colSpan = 2),
    LARGE(rowSpan = 3, colSpan = 2),
}

enum class LargeBoxStyle {
    BARS,
    RING,
}

enum class FocusTileCategory {
    TEAL,
    AMBER,
    PURPLE,
    BLUE,
    NEUTRAL,
}

data class LargeBoxSpec(
    val id: String,
    val metricKey: String,
    val title: String,
    val style: LargeBoxStyle,
    val category: FocusTileCategory,
    val footLabel: String,
)

data class FocusBoxPlacement(
    val id: String,
    val kind: FocusBoxKind,
    val metricKey: String,
    val page: Int,
    val row: Int,
    val col: Int,
) {
    val rowSpan: Int get() = kind.rowSpan
    val colSpan: Int get() = kind.colSpan

    fun occupies(r: Int, c: Int): Boolean =
        r in row until (row + rowSpan) && c in col until (col + colSpan)

    fun overlaps(other: FocusBoxPlacement): Boolean {
        if (page != other.page) return false
        val rowsOverlap = row < other.row + other.rowSpan && other.row < row + rowSpan
        val colsOverlap = col < other.col + other.colSpan && other.col < col + colSpan
        return rowsOverlap && colsOverlap
    }
}

object FocusGridCatalog {
    const val GRID_COLS = 4
    const val GRID_ROWS = 6
    const val COL_STEP = 2
    const val MIN_VISIBLE_PAGES = 2
    private const val CODEC_PREFIX = "v2|"

    val largeBoxes: List<LargeBoxSpec> = listOf(
        LargeBoxSpec("lg-steps-bars", TodayMetricCatalog.KEY_STEPS, "Steps", LargeBoxStyle.BARS, FocusTileCategory.TEAL, "Today's raw count"),
        LargeBoxSpec("lg-intensity-ring", TodayMetricCatalog.KEY_INTENSITY, "Intensity", LargeBoxStyle.RING, FocusTileCategory.AMBER, "Goal target"),
        LargeBoxSpec("lg-steps-ring", TodayMetricCatalog.KEY_STEPS, "Steps", LargeBoxStyle.RING, FocusTileCategory.TEAL, "Goal target"),
        LargeBoxSpec("lg-dist-bars", TodayMetricCatalog.KEY_DISTANCE, "Distance", LargeBoxStyle.BARS, FocusTileCategory.TEAL, "Today's raw distance"),
        LargeBoxSpec("lg-burn-bars", TodayMetricCatalog.KEY_ACTIVE_BURN, "Active burn", LargeBoxStyle.BARS, FocusTileCategory.TEAL, "Today's active kcal"),
        LargeBoxSpec("lg-zone-bars", TodayMetricCatalog.KEY_INTENSITY, "Intensity min", LargeBoxStyle.BARS, FocusTileCategory.AMBER, "Today's raw min"),
    )

    private val largeById: Map<String, LargeBoxSpec> = largeBoxes.associateBy { it.id }

    fun largeSpec(id: String): LargeBoxSpec? = largeById[id]

    fun smallIdFor(metricKey: String): String = "sm-$metricKey"

    fun largeIdFor(largeSpecId: String): String = largeSpecId

    fun defaultLayout(): List<FocusBoxPlacement> = listOf(
        // Page 0 (Standard): 2 metric box large (3x2) + 3 rows of metric box small (6 boxes)
        FocusBoxPlacement("lg-steps-bars", FocusBoxKind.LARGE, TodayMetricCatalog.KEY_STEPS, page = 0, row = 0, col = 0),
        FocusBoxPlacement("lg-intensity-ring", FocusBoxKind.LARGE, TodayMetricCatalog.KEY_INTENSITY, page = 0, row = 0, col = 2),
        FocusBoxPlacement(smallIdFor(TodayMetricCatalog.KEY_SLEEP), FocusBoxKind.SMALL, TodayMetricCatalog.KEY_SLEEP, page = 0, row = 3, col = 0),
        FocusBoxPlacement(smallIdFor(TodayMetricCatalog.KEY_INTENSITY), FocusBoxKind.SMALL, TodayMetricCatalog.KEY_INTENSITY, page = 0, row = 3, col = 2),
        FocusBoxPlacement(smallIdFor(TodayMetricCatalog.KEY_HEART_RATE), FocusBoxKind.SMALL, TodayMetricCatalog.KEY_HEART_RATE, page = 0, row = 4, col = 0),
        FocusBoxPlacement(smallIdFor(TodayMetricCatalog.KEY_RESTING_HR), FocusBoxKind.SMALL, TodayMetricCatalog.KEY_RESTING_HR, page = 0, row = 4, col = 2),
        FocusBoxPlacement(smallIdFor(TodayMetricCatalog.KEY_STEPS), FocusBoxKind.SMALL, TodayMetricCatalog.KEY_STEPS, page = 0, row = 5, col = 0),
        FocusBoxPlacement(smallIdFor(TodayMetricCatalog.KEY_ACTIVE_BURN), FocusBoxKind.SMALL, TodayMetricCatalog.KEY_ACTIVE_BURN, page = 0, row = 5, col = 2),
        // Page 1 (Expanded): remaining default small boxes + configurable score boxes
        FocusBoxPlacement(smallIdFor(TodayMetricCatalog.KEY_DISTANCE), FocusBoxKind.SMALL, TodayMetricCatalog.KEY_DISTANCE, page = 1, row = 0, col = 0),
        FocusBoxPlacement(smallIdFor(TodayMetricCatalog.KEY_SPO2), FocusBoxKind.SMALL, TodayMetricCatalog.KEY_SPO2, page = 1, row = 0, col = 2),
        FocusBoxPlacement(smallIdFor(TodayMetricCatalog.KEY_HRV), FocusBoxKind.SMALL, TodayMetricCatalog.KEY_HRV, page = 1, row = 1, col = 0),
        FocusBoxPlacement(smallIdFor(TodayMetricCatalog.KEY_READINESS), FocusBoxKind.SMALL, TodayMetricCatalog.KEY_READINESS, page = 1, row = 1, col = 2),
        FocusBoxPlacement(smallIdFor(TodayMetricCatalog.KEY_SLEEP_SCORE), FocusBoxKind.SMALL, TodayMetricCatalog.KEY_SLEEP_SCORE, page = 1, row = 2, col = 0),
        FocusBoxPlacement(smallIdFor(TodayMetricCatalog.KEY_CARDIO_LOAD), FocusBoxKind.SMALL, TodayMetricCatalog.KEY_CARDIO_LOAD, page = 1, row = 2, col = 2),
        FocusBoxPlacement(smallIdFor(TodayMetricCatalog.KEY_BIO_AGE), FocusBoxKind.SMALL, TodayMetricCatalog.KEY_BIO_AGE, page = 1, row = 3, col = 0),
    )

    fun pageCount(placements: List<FocusBoxPlacement>, extraPages: Int = 0): Int {
        val highest = placements.maxOfOrNull { it.page } ?: 0
        return maxOf(MIN_VISIBLE_PAGES, highest + 1 + extraPages)
    }

    fun isInBounds(row: Int, col: Int, kind: FocusBoxKind): Boolean =
        row >= 0 && row + kind.rowSpan <= GRID_ROWS && (col == 0 || col == COL_STEP)

    fun canPlace(
        placements: List<FocusBoxPlacement>,
        candidate: FocusBoxPlacement,
        ignoreIds: Set<String> = emptySet(),
    ): Boolean {
        if (!isInBounds(candidate.row, candidate.col, candidate.kind)) return false
        return placements.none { existing ->
            existing.id !in ignoreIds && existing.overlaps(candidate)
        }
    }

    /**
     * Finds the first free 4x6 position scanning existing pages starting at [preferredPage],
     * automatically spilling to a brand-new page (Page 3, Page 4, ...) when full.
     */
    fun findFirstFreeSlot(
        placements: List<FocusBoxPlacement>,
        kind: FocusBoxKind,
        preferredPage: Int = 0,
        ignoreIds: Set<String> = emptySet(),
    ): Triple<Int, Int, Int> {
        val start = preferredPage.coerceAtLeast(0)
        val maxExisting = placements.maxOfOrNull { it.page } ?: 0
        val upper = maxOf(maxExisting, start) + 1
        for (page in start..upper) {
            for (row in 0..(GRID_ROWS - kind.rowSpan)) {
                for (col in listOf(0, COL_STEP)) {
                    val probe = FocusBoxPlacement("_probe", kind, "_m", page, row, col)
                    if (canPlace(placements, probe, ignoreIds)) {
                        return Triple(page, row, col)
                    }
                }
            }
        }
        return Triple(upper + 1, 0, 0)
    }

    fun addBox(
        placements: List<FocusBoxPlacement>,
        id: String,
        kind: FocusBoxKind,
        metricKey: String,
        preferredPage: Int = 0,
    ): List<FocusBoxPlacement> {
        if (placements.any { it.id == id }) return placements
        val (page, row, col) = findFirstFreeSlot(placements, kind, preferredPage)
        return placements + FocusBoxPlacement(id, kind, metricKey, page, row, col)
    }

    fun removeBox(
        placements: List<FocusBoxPlacement>,
        id: String,
    ): List<FocusBoxPlacement> = placements.filterNot { it.id == id }

    /**
     * Moves [dragId] to ([targetPage], [targetRow], [targetCol]) inside the 4x6 grid.
     * Any displaced box(es) cleanly swap into the vacated origin slot or the next free slot
     * (spilling to a new page if needed) so zero boxes ever overlap or vanish.
     */
    fun moveBox(
        placements: List<FocusBoxPlacement>,
        dragId: String,
        targetPage: Int,
        targetRow: Int,
        targetCol: Int,
    ): List<FocusBoxPlacement> {
        val moving = placements.firstOrNull { it.id == dragId } ?: return placements
        val clampedPage = targetPage.coerceAtLeast(0)
        val clampedRow = targetRow.coerceIn(0, GRID_ROWS - moving.rowSpan)
        val clampedCol = if (targetCol >= COL_STEP) COL_STEP else 0

        if (moving.page == clampedPage && moving.row == clampedRow && moving.col == clampedCol) {
            return placements
        }

        val moved = moving.copy(page = clampedPage, row = clampedRow, col = clampedCol)
        val blockers = placements.filter { it.id != dragId && it.overlaps(moved) }
        if (blockers.isEmpty()) {
            return placements.map { if (it.id == dragId) moved else it }
        }

        // Remove moving + blockers temporarily, place moving at target, then re-seat blockers.
        val blockerIds = blockers.map { it.id }.toSet()
        val updated = placements
            .filterNot { it.id == dragId || it.id in blockerIds }
            .toMutableList()
        updated += moved

        for (blocker in blockers.sortedBy { it.row * 10 + it.col }) {
            // First try the dragged box's vacated spot for a natural swap feel.
            val swapCandidate = blocker.copy(page = moving.page, row = moving.row, col = moving.col)
            if (canPlace(updated, swapCandidate)) {
                updated += swapCandidate
            } else {
                val (p, r, c) = findFirstFreeSlot(updated, blocker.kind, preferredPage = blocker.page)
                updated += blocker.copy(page = p, row = r, col = c)
            }
        }
        return updated
    }

    /** Returns boxes in exact column-major order matching a 6-row `LazyHorizontalGrid`. */
    fun toOrderedSequence(placements: List<FocusBoxPlacement>): List<FocusBoxPlacement> =
        placements.sortedWith(compareBy<FocusBoxPlacement> { it.page }.thenBy { it.col }.thenBy { it.row })

    /**
     * Packs an ordered sequence of `metric box small` (1x2, span 1) and `metric box large`
     * (3x2, span 3) into exact 4x6 pages matching `LazyHorizontalGrid(GridCells.Fixed(6))`:
     * fills col 0 rows 0..5, then col 2 rows 0..5, then overflows cleanly to Page 2, Page 3, etc.
     */
    fun packOrderedSequence(ordered: List<FocusBoxPlacement>): List<FocusBoxPlacement> {
        val packed = mutableListOf<FocusBoxPlacement>()
        var page = 0
        var col = 0
        var row = 0
        for (box in ordered) {
            if (row + box.rowSpan > GRID_ROWS) {
                row = 0
                if (col == 0) {
                    col = COL_STEP
                } else {
                    col = 0
                    page += 1
                }
            }
            packed += box.copy(page = page, row = row, col = col)
            row += box.rowSpan
            if (row >= GRID_ROWS) {
                row = 0
                if (col == 0) {
                    col = COL_STEP
                } else {
                    col = 0
                    page += 1
                }
            }
        }
        return packed
    }

    /** Encodes placements into existing `pinned_slots` rows (zero Room schema migration). */
    fun encodeToPinnedSlots(placements: List<FocusBoxPlacement>): List<PinnedSlot> =
        placements.mapIndexed { index, box ->
            val kindTag = if (box.kind == FocusBoxKind.LARGE) "L" else "S"
            PinnedSlot(
                slotIndex = index,
                metricKey = "$CODEC_PREFIX$kindTag|${box.id}|${box.metricKey}|${box.row}|${box.col}",
                pageIndex = box.page,
            )
        }

    /**
     * Decodes `v2|` layout rows from `app_state.db`. Falls back gracefully to converting legacy
     * plain metric keys (e.g., `"steps"`, `"sleep"`) into a clean 4x6 grid layout.
     */
    fun decodeFromPinnedSlots(slots: List<PinnedSlot>): List<FocusBoxPlacement> {
        if (slots.isEmpty()) return defaultLayout()
        val hasV2 = slots.any { it.metricKey.startsWith(CODEC_PREFIX) }
        if (!hasV2) {
            return fromLegacyKeys(
                slots.sortedWith(compareBy<PinnedSlot> { it.pageIndex }.thenBy { it.slotIndex })
                    .map { it.metricKey },
            )
        }

        val decoded = mutableListOf<FocusBoxPlacement>()
        for (slot in slots.sortedWith(compareBy<PinnedSlot> { it.pageIndex }.thenBy { it.slotIndex })) {
            val raw = slot.metricKey
            if (!raw.startsWith(CODEC_PREFIX)) continue
            val parts = raw.removePrefix(CODEC_PREFIX).split("|")
            if (parts.size != 5) continue
            val kind = when (parts[0]) {
                "L" -> FocusBoxKind.LARGE
                "S" -> FocusBoxKind.SMALL
                else -> continue
            }
            val id = parts[1]
            val metricKey = parts[2]
            val row = parts[3].toIntOrNull() ?: continue
            val col = parts[4].toIntOrNull() ?: continue
            if (TodayMetricCatalog.definition(metricKey) == null) continue
            if (kind == FocusBoxKind.LARGE && largeSpec(id) == null) continue
            val candidate = FocusBoxPlacement(id, kind, metricKey, slot.pageIndex.coerceAtLeast(0), row, col)
            if (canPlace(decoded, candidate)) {
                decoded += candidate
            } else {
                val (p, r, c) = findFirstFreeSlot(decoded, kind, preferredPage = slot.pageIndex)
                decoded += candidate.copy(page = p, row = r, col = c)
            }
        }
        return if (decoded.isEmpty()) defaultLayout() else decoded
    }

    /** Packs legacy plain metric keys cleanly into small 1x2 tiles on 4x6 pages. */
    fun fromLegacyKeys(keys: List<String>): List<FocusBoxPlacement> {
        val valid = keys.filter { TodayMetricCatalog.definition(it) != null }.distinct()
        if (valid.isEmpty()) return defaultLayout()
        var layout = emptyList<FocusBoxPlacement>()
        for (key in valid) {
            layout = addBox(layout, smallIdFor(key), FocusBoxKind.SMALL, key, preferredPage = 0)
        }
        return layout
    }
}
