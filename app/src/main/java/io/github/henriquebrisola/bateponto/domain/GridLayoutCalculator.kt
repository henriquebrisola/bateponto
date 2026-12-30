package io.github.henriquebrisola.bateponto.domain

sealed class FabAnchor {
    /** Anchored cleanly at a grid seam intersection (fractions of viewport width/height). */
    data class Intersection(val xFraction: Float, val yFraction: Float) : FabAnchor()

    /** Anchored safely at top-center (for 1 player, scrolling grids, or center-occupied layouts). */
    data object TopCenterSafe : FabAnchor()
}

data class GridSpec(
    val columns: Int,
    val rowCounts: List<Int>,
    val shouldScroll: Boolean,
    val rowHeightDp: Float,
    val fabAnchor: FabAnchor,
)

/**
 * Computes responsive grid geometry for the full-screen board game scoreboard.
 *
 * - Adapts column counts to portrait vs landscape orientation.
 * - Expands the final row to 100% width whenever the player count is not evenly divisible.
 * - Keeps 100% viewport fill while every row stays >= [minRowHeightDp], and automatically
 *   enables vertical scrolling when more players require extra vertical space.
 * - Chooses a non-intrusive FAB anchor on a grid seam intersection whenever possible.
 */
object GridLayoutCalculator {

    const val DEFAULT_MIN_ROW_HEIGHT_DP = 104f

    fun calculate(
        playerCount: Int,
        isLandscape: Boolean,
        viewportHeightDp: Float,
        minRowHeightDp: Float = DEFAULT_MIN_ROW_HEIGHT_DP,
    ): GridSpec {
        val safeCount = playerCount.coerceAtLeast(1)
        val columns = columnsFor(safeCount, isLandscape)

        val fullRows = safeCount / columns
        val remainder = safeCount % columns
        val rowCounts = buildList {
            repeat(fullRows) { add(columns) }
            if (remainder > 0) add(remainder)
        }

        val totalRows = rowCounts.size
        val safeViewport = viewportHeightDp.coerceAtLeast(minRowHeightDp)
        val proportionalHeight = safeViewport / totalRows
        val shouldScroll = proportionalHeight < minRowHeightDp
        val rowHeightDp = if (shouldScroll) minRowHeightDp else proportionalHeight

        val fabAnchor = computeFabAnchor(
            playerCount = safeCount,
            columns = columns,
            rowCounts = rowCounts,
            shouldScroll = shouldScroll,
        )

        return GridSpec(
            columns = columns,
            rowCounts = rowCounts,
            shouldScroll = shouldScroll,
            rowHeightDp = rowHeightDp,
            fabAnchor = fabAnchor,
        )
    }

    private fun columnsFor(playerCount: Int, isLandscape: Boolean): Int {
        return when {
            playerCount <= 1 -> 1
            playerCount == 2 -> if (isLandscape) 2 else 1
            playerCount == 3 -> if (isLandscape) 3 else 2
            playerCount == 4 -> 2
            playerCount in 5..6 -> if (isLandscape) 3 else 2
            playerCount in 7..8 -> if (isLandscape) 4 else 2
            else -> if (isLandscape) 4 else 3
        }
    }

    private fun computeFabAnchor(
        playerCount: Int,
        columns: Int,
        rowCounts: List<Int>,
        shouldScroll: Boolean,
    ): FabAnchor {
        if (playerCount <= 1 || shouldScroll) {
            return FabAnchor.TopCenterSafe
        }

        val totalRows = rowCounts.size
        // 2 players: sits neatly centered on the single dividing line
        if (playerCount == 2) {
            return FabAnchor.Intersection(0.5f, 0.5f)
        }
        // 3 players in landscape (3 columns x 1 row): center is inside the middle tile
        if (totalRows == 1 && columns % 2 == 1) {
            return FabAnchor.TopCenterSafe
        }
        // Even rows with even columns (e.g., 4 in 2x2, 8 in 2x4 or 4x2) or 3 portrait (2+1 T-junction)
        if (totalRows == 2 && (columns % 2 == 0 || playerCount == 3)) {
            return FabAnchor.Intersection(0.5f, 0.5f)
        }
        if (totalRows % 2 == 0 && columns % 2 == 0) {
            return FabAnchor.Intersection(0.5f, 0.5f)
        }
        // 3 rows with even columns (e.g., 5 or 6 in portrait 2-col): intersection between row 1 & row 2
        if (columns % 2 == 0 && totalRows >= 2) {
            val seamRow = totalRows / 2
            return FabAnchor.Intersection(0.5f, seamRow.toFloat() / totalRows.toFloat())
        }
        // 2 rows with 3 columns (5 or 6 landscape): sits cleanly on the horizontal seam between row 1 & 2
        if (totalRows == 2) {
            return FabAnchor.Intersection(0.5f, 0.5f)
        }
        return FabAnchor.TopCenterSafe
    }
}
