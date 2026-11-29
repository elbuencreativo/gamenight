package com.gamenight.shared.update

import java.security.MessageDigest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** update.json de GitHub Releases: una entrada por app ("tv" y "mobile"). */
const val UPDATE_MANIFEST_URL = "https://github.com/elbuencreativo/gamenight/releases/latest/download/update.json"

enum class UpdateApp(val key: String) { TV("tv"), MOBILE("mobile") }

data class UpdateInfo(val versionCode: Int, val versionName: String, val apkUrl: String, val sha256: String?, val notes: String?)

sealed interface UpdateStatus {
    data object UpToDate : UpdateStatus
    data class Available(val info: UpdateInfo) : UpdateStatus
    data object Failed : UpdateStatus
}

/** Entrada de [app] en update.json; null si falta algo esencial, el JSON está roto o el APK no es http(s). */
fun parseUpdateManifest(text: String, app: UpdateApp): UpdateInfo? = runCatching {
    val o = Json.parseToJsonElement(text).jsonObject[app.key]?.jsonObject ?: return null
    fun str(k: String) = (o[k] as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull?.trim().orEmpty()
    val code = o["versionCode"]?.jsonPrimitive?.intOrNull ?: 0
    val name = str("versionName")
    val url = str("apkUrl")
    if (code <= 0 || name.isBlank() || !(url.startsWith("http://") || url.startsWith("https://"))) null
    else UpdateInfo(code, name, url, str("sha256").lowercase().ifEmpty { null }, str("notes").ifEmpty { null })
}.getOrNull()

/** Solo se ofrece una versión estrictamente más nueva. */
fun decideUpdate(currentCode: Int, remote: UpdateInfo?): UpdateStatus = when {
    remote == null -> UpdateStatus.Failed
    remote.versionCode > currentCode -> UpdateStatus.Available(remote)
    else -> UpdateStatus.UpToDate
}

fun sha256Hex(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

/** Si update.json trae checksum, el APK descargado debe coincidir. */
fun checksumMatches(expected: String?, actualHex: String): Boolean = expected == null || expected.equals(actualHex, ignoreCase = true)

/** Cada cuánto se busca sola una actualización. */
const val UPDATE_INTERVAL_MS = 12 * 60 * 60 * 1000L

/** Toca revisar si nunca se revisó, si pasó el intervalo o si el reloj retrocedió. */
fun shouldCheckForUpdate(lastCheckMs: Long, nowMs: Long, intervalMs: Long = UPDATE_INTERVAL_MS): Boolean =
    lastCheckMs <= 0 || lastCheckMs > nowMs || nowMs - lastCheckMs >= intervalMs
