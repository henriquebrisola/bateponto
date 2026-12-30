package io.github.henriquebrisola.bateponto.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerColorPaletteTest {

    @Test
    fun curatedColorsAreAllDistinct() {
        val colors = PlayerColorPalette.curatedColors
        assertEquals(colors.size, colors.toSet().size)
    }

    @Test
    fun generatesStrictlyUniqueColorsBeyondCuratedPalette() {
        val used = mutableSetOf<Long>()
        repeat(40) {
            val next = PlayerColorPalette.nextUniqueColor(used)
            assertFalse("Generated duplicate color: $next", next in used)
            used.add(next)
        }
        assertEquals(40, used.size)
    }

    @Test
    fun generateDistinctExtraColorAvoidsExistingColors() {
        val used = PlayerColorPalette.curatedColors.take(4).toSet()
        val extra = PlayerColorPalette.generateDistinctExtraColor(used)
        assertFalse(extra in used)
        assertFalse(extra in PlayerColorPalette.curatedColors)
    }

    @Test
    fun autoContrastMatchesMinimalistFlatHeroColors() {
        // Amber Yellow (#FFCA28) -> dark charcoal text
        assertTrue(PlayerColorPalette.shouldUseDarkContent(0xFFFFCA28L))
        assertEquals(PlayerColorPalette.DARK_CONTENT_ARGB, PlayerColorPalette.contentColorArgb(0xFFFFCA28L))

        // Coral Red (#EF5350), Cobalt Blue (#2979FF), Emerald Teal (#26A69A) -> crisp white text
        assertFalse(PlayerColorPalette.shouldUseDarkContent(0xFFEF5350L))
        assertFalse(PlayerColorPalette.shouldUseDarkContent(0xFF2979FFL))
        assertFalse(PlayerColorPalette.shouldUseDarkContent(0xFF26A69AL))
    }
}
