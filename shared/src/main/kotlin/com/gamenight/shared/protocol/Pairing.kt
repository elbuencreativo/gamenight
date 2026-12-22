package com.gamenight.shared.protocol

import java.net.URLDecoder
import java.net.URLEncoder

data class PairInfo(val host: String, val port: Int, val token: String)

private const val PAIR_PREFIX = "gamenight://pair?"

fun buildPairUri(info: PairInfo): String =
    PAIR_PREFIX + "host=${enc(info.host)}&port=${info.port}&token=${enc(info.token)}"

fun parsePairUri(uri: String): PairInfo? {
    if (!uri.startsWith(PAIR_PREFIX)) return null
    // Un QR ajeno puede traer cualquier cosa (p. ej. un "%" suelto): se rechaza, no se cae.
    return runCatching { parseParams(uri) }.getOrNull()
}

private fun parseParams(uri: String): PairInfo? {
    val params = uri.removePrefix(PAIR_PREFIX).split('&').mapNotNull { part ->
        val i = part.indexOf('=')
        if (i <= 0) null else part.substring(0, i) to URLDecoder.decode(part.substring(i + 1), "UTF-8")
    }.toMap()
    val host = params["host"]?.takeIf { it.isNotEmpty() } ?: return null
    val port = params["port"]?.toIntOrNull() ?: return null
    val token = params["token"]?.takeIf { it.isNotEmpty() } ?: return null
    return PairInfo(host, port, token)
}

/** Espera antes del reintento [attempt] (desde 0): 1 s, 2 s, 4 s, 8 s y luego 10 s fijos. */
fun backoffDelayMs(attempt: Int): Long = minOf(1000L shl minOf(attempt, 4), 10_000L)

private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
