package com.gamenight.tv.server

import java.net.Inet4Address
import java.net.NetworkInterface

/** IPv4 de la red local (la que va en el QR), o null sin red. */
fun localIpv4(): String? = runCatching {
    NetworkInterface.getNetworkInterfaces().toList()
        .filter { it.isUp && !it.isLoopback }
        .flatMap { it.inetAddresses.toList() }
        .filterIsInstance<Inet4Address>()
        .firstOrNull { it.isSiteLocalAddress }?.hostAddress
}.getOrNull()
