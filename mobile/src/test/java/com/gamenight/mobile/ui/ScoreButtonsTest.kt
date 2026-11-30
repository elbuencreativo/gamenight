package com.gamenight.mobile.ui

import kotlin.test.Test

class IpInputTest {
    @Test fun validIp() = kotlin.test.assertTrue(isIpv4("192.168.1.20"))
    @Test fun incompleteOrOutOfRange() {
        kotlin.test.assertFalse(isIpv4("192.168.1"))
        kotlin.test.assertFalse(isIpv4("300.1.1.1"))
        kotlin.test.assertFalse(isIpv4("1..1.1"))
        kotlin.test.assertFalse(isIpv4(""))
    }
}

