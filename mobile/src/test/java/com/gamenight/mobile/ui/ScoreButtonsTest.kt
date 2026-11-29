package com.gamenight.mobile.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class ScoreButtonsTest {
    @Test fun tap_adds() = assertEquals(5, scoreDeltaFor(5, longPress = false))
    @Test fun longPress_subtracts() = assertEquals(-10, scoreDeltaFor(10, longPress = true))

    @Test fun parseButtons_keepsPositiveNumbersInOrder() = assertEquals(listOf(2, 3, 10), parseButtons("2, 3 ,x, -1, 10"))
    @Test fun parseButtons_emptyFallsBackToDefault() = assertEquals(listOf(1, 5, 10), parseButtons("  "))
    @Test fun parseButtons_dropsDuplicates() = assertEquals(listOf(1, 5), parseButtons("1,1,5"))
}
