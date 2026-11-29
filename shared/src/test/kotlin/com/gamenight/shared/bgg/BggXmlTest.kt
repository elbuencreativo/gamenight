package com.gamenight.shared.bgg

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BggXmlTest {
    // Ejemplos con la forma de las respuestas de /xmlapi2/search y /xmlapi2/thing (datos inventados).
    private val search = """<?xml version="1.0" encoding="utf-8"?>
        <items total="3" termsofuse="https://boardgamegeek.com/xmlapi/termsofuse">
          <item type="boardgame" id="101"><name type="primary" value="Isla Prueba"/><yearpublished value="2001"/></item>
          <item type="boardgame" id="102"><name type="alternate" value="Isla Prueba: Mares"/></item>
          <item type="boardgame" id="103"><name type="primary" value="Isla &amp; Faro"/><yearpublished value="2019"/></item>
        </items>"""

    private val thing = """<?xml version="1.0" encoding="utf-8"?>
        <items termsofuse="https://boardgamegeek.com/xmlapi/termsofuse">
          <item type="boardgame" id="101">
            <thumbnail>https://cf.geekdo-images.com/t.jpg</thumbnail>
            <image>https://cf.geekdo-images.com/i.jpg</image>
            <name type="alternate" sortindex="1" value="Otra"/>
            <name type="primary" sortindex="1" value="Isla Prueba"/>
            <yearpublished value="2001"/>
            <minplayers value="3"/><maxplayers value="4"/><playingtime value="90"/>
          </item>
        </items>"""

    @Test fun search_readsIdNameAndYear() {
        val hits = parseBggSearch(search)
        assertEquals(listOf(101, 102, 103), hits.map { it.id })
        assertEquals(BggHit(101, "Isla Prueba", 2001), hits[0])
        assertNull(hits[1].year)
        assertEquals("Isla & Faro", hits[2].name)
    }

    @Test fun thing_readsPrimaryNamePlayersTimeAndThumbnail() {
        assertEquals(BggGame(101, "Isla Prueba", 2001, "https://cf.geekdo-images.com/t.jpg", 3, 4, 90), parseBggThing(thing))
    }

    @Test fun brokenOrEmpty_isSafe() {
        assertTrue(parseBggSearch("<html>error</html>").isEmpty())
        assertTrue(parseBggSearch("").isEmpty())
        assertNull(parseBggThing("<items></items>"))
    }

    @Test fun fitsPlayers() {
        val g = BggGame(1, "x", null, null, 3, 4, 60)
        assertTrue(g.fits(3)); assertTrue(g.fits(4))
        assertEquals(false, g.fits(2)); assertEquals(false, g.fits(5))
        assertTrue(BggGame(1, "x", null, null, null, null, null).fits(7)) // sin datos: no descarta
    }
}
