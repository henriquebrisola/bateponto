package io.github.henriquebrisola.bateponto.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GridLayoutCalculatorTest {

    @Test
    fun singlePlayerUsesFullScreenAndTopSafeFab() {
        val spec = GridLayoutCalculator.calculate(
            playerCount = 1,
            isLandscape = false,
            viewportHeightDp = 800f,
        )
        assertEquals(listOf(1), spec.rowCounts)
        assertFalse(spec.shouldScroll)
        assertEquals(FabAnchor.TopCenterSafe, spec.fabAnchor)
    }

    @Test
    fun twoPlayersAdaptToPortraitAndLandscape() {
        val portrait = GridLayoutCalculator.calculate(2, isLandscape = false, viewportHeightDp = 800f)
        assertEquals(listOf(1, 1), portrait.rowCounts)
        assertEquals(FabAnchor.Intersection(0.5f, 0.5f), portrait.fabAnchor)

        val landscape = GridLayoutCalculator.calculate(2, isLandscape = true, viewportHeightDp = 400f)
        assertEquals(listOf(2), landscape.rowCounts)
        assertEquals(FabAnchor.Intersection(0.5f, 0.5f), landscape.fabAnchor)
    }

    @Test
    fun oddPlayerCountsExpandFinalRowToFullWidth() {
        val threePortrait = GridLayoutCalculator.calculate(3, isLandscape = false, viewportHeightDp = 800f)
        assertEquals(listOf(2, 1), threePortrait.rowCounts)
        assertEquals(FabAnchor.Intersection(0.5f, 0.5f), threePortrait.fabAnchor)

        val fivePortrait = GridLayoutCalculator.calculate(5, isLandscape = false, viewportHeightDp = 800f)
        assertEquals(listOf(2, 2, 1), fivePortrait.rowCounts)
    }

    @Test
    fun fourPlayersFormTwoByTwoWithCenteredIntersectionFab() {
        val spec = GridLayoutCalculator.calculate(4, isLandscape = false, viewportHeightDp = 800f)
        assertEquals(listOf(2, 2), spec.rowCounts)
        assertFalse(spec.shouldScroll)
        assertEquals(FabAnchor.Intersection(0.5f, 0.5f), spec.fabAnchor)
    }

    @Test
    fun manyPlayersAutomaticallyEnableScrollingAndMinimumHeight() {
        val spec = GridLayoutCalculator.calculate(
            playerCount = 24,
            isLandscape = false,
            viewportHeightDp = 700f,
            minRowHeightDp = 104f,
        )
        assertTrue(spec.shouldScroll)
        assertEquals(104f, spec.rowHeightDp, 0.01f)
        assertEquals(FabAnchor.TopCenterSafe, spec.fabAnchor)
    }
}
