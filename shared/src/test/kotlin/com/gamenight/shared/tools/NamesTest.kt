package com.gamenight.shared.tools

import kotlin.test.Test
import kotlin.test.assertEquals

class NamesTest {
    @Test fun usedNamesGoFirst_dedupedIgnoringCase_defaultsAndBlanksSkipped() {
        val merged = mergeRecentNames(saved = listOf("Junes", "Caro", "fercho"), used = listOf(" Fercho ", "", "Jugador 3", "Leo G"))
        assertEquals(listOf("Fercho", "Leo G", "Junes", "Caro"), merged)
    }

    @Test fun keepsAtMostMax() = assertEquals(24, mergeRecentNames((1..40).map { "N$it" }, emptyList()).size)

    @Test fun suggest_byPrefixThenContains_excludingNamesInUse() {
        val saved = listOf("Leo G", "Leo Vi", "Caro", "Paleo", "Junes")
        assertEquals(listOf("Leo Vi", "Paleo"), suggestNames(saved, typed = "leo", inUse = listOf("Leo G")))
    }

    @Test fun suggest_emptyTyped_showsRecent_upTo6() {
        val saved = (1..10).map { "P$it" }
        assertEquals(listOf("P1", "P2", "P3", "P4", "P5", "P6"), suggestNames(saved, typed = "", inUse = emptyList()))
    }

    @Test fun suggest_exactMatchHidden() = assertEquals(emptyList(), suggestNames(listOf("Caro"), typed = "caro", inUse = emptyList()))
}

class CapitalizeTest {
    @Test fun firstLetterUppercase() = assertEquals("Leo", capitalizeFirst("leo"))
    @Test fun keepsRestAsTyped() = assertEquals("María de la Cruz", capitalizeFirst("maría de la Cruz"))
    @Test fun leadingSpacesAndEmpty() { assertEquals("  Ana", capitalizeFirst("  ana")); assertEquals("", capitalizeFirst("")) }
    @Test fun alreadyOrNonLetter() { assertEquals("Leo", capitalizeFirst("Leo")); assertEquals("¿Se puede?", capitalizeFirst("¿se puede?")) }
}
