package com.gamenight.tv.spotify

import android.media.session.PlaybackState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SpotifyTest {
    private val pkg = "com.gamenight.tv"

    @Test fun accessDetectsOurListener() {
        assertTrue(isNowPlayingAccessEnabled("$pkg/$pkg.spotify.NowPlayingListener", pkg))
        assertTrue(isNowPlayingAccessEnabled("com.otra/.X:$pkg/.spotify.NowPlayingListener", pkg))
        assertFalse(isNowPlayingAccessEnabled("com.otra/.X", pkg))
        assertFalse(isNowPlayingAccessEnabled("com.gamenight.tvx/.X", pkg))
        assertFalse(isNowPlayingAccessEnabled(null, pkg))
        assertFalse(isNowPlayingAccessEnabled("", pkg))
    }

    @Test fun playbackStates() {
        assertEquals(true, playingFor(PlaybackState.STATE_PLAYING))
        assertEquals(true, playingFor(PlaybackState.STATE_BUFFERING))
        assertEquals(true, playingFor(PlaybackState.STATE_CONNECTING))
        assertEquals(false, playingFor(PlaybackState.STATE_PAUSED))
        assertNull(playingFor(PlaybackState.STATE_STOPPED))
        assertNull(playingFor(PlaybackState.STATE_NONE))
        assertNull(playingFor(null))
    }

    @Test fun bothSpotifyApps() = assertEquals(setOf("com.spotify.tv.android", "com.spotify.music"), SPOTIFY_PACKAGES)
}
