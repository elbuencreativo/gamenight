package com.gamenight.tv.spotify

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyTest {
    @Test fun parsesATrackWithArtistsAndDevice() {
        val json = JSONObject(
            """{"is_playing":true,"device":{"name":"Sala"},
                "item":{"type":"track","name":"Song 2","artists":[{"name":"Blur"},{"name":"Otro"}],
                "album":{"images":[{"url":"https://i/640","width":640},{"url":"https://i/300","width":300},{"url":"https://i/64","width":64}]}}}""",
        )
        val info = parsePlayback(json)!!
        assertEquals("Song 2", info.title)
        assertEquals("Blur, Otro", info.subtitle)
        assertEquals("Sala", info.device)
        assertTrue(info.playing)
        assertEquals("https://i/300", info.coverUrl) // la más pequeña que aún se ve bien
    }

    @Test fun parsesAnEpisodeWithShowName() {
        val json = JSONObject(
            """{"is_playing":false,"item":{"type":"episode","name":"Cap 1","show":{"name":"Mi podcast"},
                "images":[{"url":"https://p/300","width":300}]}}""",
        )
        val info = parsePlayback(json)!!
        assertEquals("Mi podcast", info.subtitle)
        assertFalse(info.playing)
        assertNull(info.device)
    }

    @Test fun nothingPlayingIsNull() {
        assertNull(parsePlayback(JSONObject("""{"is_playing":false,"currently_playing_type":"ad"}""")))
        assertNull(pickCover(JSONArray("[]")))
        assertNull(pickCover(null))
    }
}
