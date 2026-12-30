package io.github.henriquebrisola.bateponto.domain

import io.github.henriquebrisola.bateponto.domain.model.Player
import org.junit.Assert.assertEquals
import org.junit.Test

class SmartInitialsTest {

    private fun player(id: String, name: String) = Player(
        id = id,
        name = name,
        colorArgb = 0xFFEF5350L,
    )

    @Test
    fun distinctFirstLettersProduceSingleInitials() {
        val players = listOf(player("1", "Laila"), player("2", "Henrique"))
        val labels = SmartInitials.compute(players)
        assertEquals("L", labels["1"])
        assertEquals("H", labels["2"])
    }

    @Test
    fun sharedPrefixExpandsOnlyCollidingNames() {
        val players = listOf(
            player("1", "Laila"),
            player("2", "Lucas"),
            player("3", "Henrique"),
        )
        val labels = SmartInitials.compute(players)
        assertEquals("La", labels["1"])
        assertEquals("Lu", labels["2"])
        assertEquals("H", labels["3"])
    }

    @Test
    fun blankNamesUseLocalizedFallbackPrefix() {
        val players = listOf(
            player("1", ""),
            player("2", "   "),
            player("3", "Henrique"),
        )
        val labelsEn = SmartInitials.compute(players, fallbackPrefix = "P")
        assertEquals("P1", labelsEn["1"])
        assertEquals("P2", labelsEn["2"])
        assertEquals("H", labelsEn["3"])

        val labelsPt = SmartInitials.compute(players, fallbackPrefix = "J")
        assertEquals("J1", labelsPt["1"])
        assertEquals("J2", labelsPt["2"])
        assertEquals("H", labelsPt["3"])
    }

    @Test
    fun exactPrefixKeepsShortNameAndAdvancesLongerPastSpace() {
        val players = listOf(
            player("1", "Ana"),
            player("2", "Ana Clara"),
        )
        val labels = SmartInitials.compute(players)
        assertEquals("Ana", labels["1"])
        assertEquals("Ana C", labels["2"])
    }

    @Test
    fun compoundNamesWithSameSecondInitialDisambiguateFurther() {
        val players = listOf(
            player("1", "Ana"),
            player("2", "Ana Clara"),
            player("3", "Ana Carolina"),
        )
        val labels = SmartInitials.compute(players)
        assertEquals("Ana", labels["1"])
        assertEquals("Ana Cl", labels["2"])
        assertEquals("Ana Ca", labels["3"])
    }

    @Test
    fun identicalNamesReceiveSequentialNumericSuffixesWhileOthersStayShort() {
        val players = listOf(
            player("1", "Ana"),
            player("2", "ana"),
            player("3", "Arthur"),
            player("4", "Henrique"),
        )
        val labels = SmartInitials.compute(players)
        assertEquals("Ana 1", labels["1"])
        assertEquals("ana 2", labels["2"])
        assertEquals("Ar", labels["3"])
        assertEquals("H", labels["4"])
    }

    @Test
    fun diacriticsCollideOnComparisonWhilePreservingOriginalSpelling() {
        val distinct = listOf(
            player("1", "Álex"),
            player("2", "Alice"),
            player("3", "Ana"),
        )
        val distinctLabels = SmartInitials.compute(distinct)
        assertEquals("Ále", distinctLabels["1"])
        assertEquals("Ali", distinctLabels["2"])
        assertEquals("An", distinctLabels["3"])

        val sameNormalized = listOf(
            player("1", "Álex"),
            player("2", "Alex"),
        )
        val sameLabels = SmartInitials.compute(sameNormalized)
        assertEquals("Álex 1", sameLabels["1"])
        assertEquals("Alex 2", sameLabels["2"])
    }

    @Test
    fun emojisAndGraphemeClustersAreNeverSplitMidCodePoint() {
        val players = listOf(
            player("1", "🦊 Fox"),
            player("2", "🦊 Bear"),
            player("3", "🐉 Dragon"),
        )
        val labels = SmartInitials.compute(players)
        assertEquals("🦊 F", labels["1"])
        assertEquals("🦊 B", labels["2"])
        assertEquals("🐉", labels["3"])
    }

    @Test
    fun extraInternalAndOuterSpacesAreCollapsed() {
        val players = listOf(
            player("1", "  Ana   Clara  "),
            player("2", "Ana"),
        )
        val labels = SmartInitials.compute(players)
        assertEquals("Ana C", labels["1"])
        assertEquals("Ana", labels["2"])
    }
}
