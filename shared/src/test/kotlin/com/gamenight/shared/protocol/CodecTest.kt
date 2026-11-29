package com.gamenight.shared.protocol

import com.gamenight.shared.model.WinRule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CodecTest {
    private val ana = PlayerView("a", "Ana", 0xFFE5484DL, "🦊")

    @Test fun roundTrip_everyMessage() {
        val all: List<Message> = listOf(
            Auth(1, "Pixel", "tok", null, null),
            Snapshot(TvScreen.Scoreboard("Catan", "🏝️", listOf(ScoreRow(ana, 7, 1)), 10, WinRule.HIGHEST)),
            Snapshot(TvScreen.Roulette("Uno", "🃏", listOf(ana), emptyList())),
            Snapshot(TvScreen.NightIdle("Sábado", listOf(StandingView(ana, 1, 1, 1)), "Catan")),
            Snapshot(TvScreen.Podium("Catan", listOf(PlacementView(ana, 1, 10)))),
            Snapshot(TvScreen.Champion("Sábado", emptyList(), 3, 130)),
            Snapshot(null),
            RouletteSpin("a"), ScoreChanged("a", -5), LeadChanged("a"), Settings(true, false),
            Paired("dev", "Sala"), Rejected(RejectReason.PROTOCOL_MISMATCH), AwaitingConfirmation,
        )
        all.forEach { assertEquals(it, decode(encode(it))) }
    }

    @Test fun encode_usesTypeDiscriminator() = assertTrue(encode(RouletteSpin("a")).contains("\"type\":\"roulette_spin\""))

    @Test fun decode_garbage_returnsNull() {
        assertNull(decode("no json")); assertNull(decode("{\"type\":\"nope\"}"))
    }

    @Test fun decode_ignoresUnknownFields() =
        assertEquals(LeadChanged("a"), decode("{\"type\":\"lead_changed\",\"playerId\":\"a\",\"extra\":1}"))
}
