package com.gamenight.shared.bgg

import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader

/** API XML2 de BoardGameGeek (requiere token de aplicación registrada; uso no comercial). */
const val BGG_API = "https://boardgamegeek.com/xmlapi2"

data class BggHit(val id: Int, val name: String, val year: Int?)

data class BggGame(
    val id: Int,
    val name: String,
    val year: Int?,
    val thumbnail: String?,
    val minPlayers: Int?,
    val maxPlayers: Int?,
    val playingTime: Int?,
) {
    /** ¿Sirve para [players] jugadores? Sin datos no se descarta. */
    fun fits(players: Int): Boolean = (minPlayers == null || players >= minPlayers) && (maxPlayers == null || players <= maxPlayers)
}

private fun parse(xml: String): Element? = runCatching {
    val f = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = false
        setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    }
    f.newDocumentBuilder().parse(InputSource(StringReader(xml))).documentElement
}.getOrNull()

private fun Element.children(tag: String): List<Element> =
    (0 until childNodes.length).map { childNodes.item(it) }.filterIsInstance<Element>().filter { it.tagName == tag }

private fun Element.valueOf(tag: String): String? = children(tag).firstOrNull()?.getAttribute("value")?.ifEmpty { null }
private fun Element.textOf(tag: String): String? = children(tag).firstOrNull()?.textContent?.trim()?.ifEmpty { null }
private fun Element.primaryName(): String? =
    (children("name").firstOrNull { it.getAttribute("type") == "primary" } ?: children("name").firstOrNull())?.getAttribute("value")?.ifEmpty { null }

/** Resultados de /search?type=boardgame. Vacío si la respuesta no es válida. */
fun parseBggSearch(xml: String): List<BggHit> {
    val root = parse(xml)?.takeIf { it.tagName == "items" } ?: return emptyList()
    return root.children("item").mapNotNull { item ->
        val id = item.getAttribute("id").toIntOrNull() ?: return@mapNotNull null
        val name = item.primaryName() ?: return@mapNotNull null
        BggHit(id, name, item.valueOf("yearpublished")?.toIntOrNull())
    }
}

/** Primer juego de /thing?id=…, o null. */
fun parseBggThing(xml: String): BggGame? {
    val item = parse(xml)?.children("item")?.firstOrNull() ?: return null
    val id = item.getAttribute("id").toIntOrNull() ?: return null
    return BggGame(
        id, item.primaryName() ?: return null, item.valueOf("yearpublished")?.toIntOrNull(), item.textOf("thumbnail"),
        item.valueOf("minplayers")?.toIntOrNull()?.takeIf { it > 0 }, item.valueOf("maxplayers")?.toIntOrNull()?.takeIf { it > 0 },
        item.valueOf("playingtime")?.toIntOrNull()?.takeIf { it > 0 },
    )
}
