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

class IpInputTest {
    @Test fun validIp() = kotlin.test.assertTrue(isIpv4("192.168.1.20"))
    @Test fun incompleteOrOutOfRange() {
        kotlin.test.assertFalse(isIpv4("192.168.1"))
        kotlin.test.assertFalse(isIpv4("300.1.1.1"))
        kotlin.test.assertFalse(isIpv4("1..1.1"))
        kotlin.test.assertFalse(isIpv4(""))
    }
}
