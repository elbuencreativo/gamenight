package com.gamenight.shared.protocol

import com.gamenight.shared.tools.DiceRoll
import com.gamenight.shared.tools.DieKind
import com.gamenight.shared.tools.DieResult
import com.gamenight.shared.tools.TimerMode
import com.gamenight.shared.tools.TimerPhase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CodecTest {
    private val ana = PlayerView("a", "Ana", 0xFFE5484DL)

    @Test fun roundTrip_everyMessage() {
        val all: List<Message> = listOf(
            Auth(2, "Pixel", "tok", null, null),
            Snapshot(TvScreen.Counter(listOf(ScoreRow(ana, 7, 1)))),
            Snapshot(TvScreen.Podium("Contador", listOf(PlacementView(ana, 1, 10)))),
            Snapshot(TvScreen.FirstPlayer(listOf(ana), "a")),
            Snapshot(TvScreen.Dice(listOf(DieKind.D6, DieKind.D20), -2, DiceRoll(listOf(DieResult(DieKind.D6, 4), DieResult(DieKind.D20, 17)), -2, 19))),
            Snapshot(TvScreen.Timer(TimerMode.RANDOM, TimerPhase.RUNNING, 21_000, 33_000, 3)),
            Snapshot(TvScreen.Life(com.gamenight.shared.tools.newLifeGame(listOf("A", "B"), listOf(1, 2), 40).change(0, 5, 1))),
            Snapshot(null),
            ScoreChanged("a", -5), LeadChanged("a"), SlotSpin("a"), DiceRolled(42), Settings(true, false, true),
            Paired("dev", "Sala"), Rejected(RejectReason.PROTOCOL_MISMATCH), AwaitingConfirmation,
        )
        all.forEach { assertEquals(it, decode(encode(it))) }
    }

    @Test fun encode_usesTypeDiscriminator() = assertTrue(encode(SlotSpin("a")).contains("\"type\":\"slot_spin\""))

    @Test fun decode_garbage_returnsNull() { assertNull(decode("no json")); assertNull(decode("{\"type\":\"nope\"}")) }

    @Test fun decode_ignoresUnknownFields() = assertEquals(LeadChanged("a"), decode("{\"type\":\"lead_changed\",\"playerId\":\"a\",\"extra\":1}"))

    @Test fun rulesScreen_roundTrips() {
        val m = Snapshot(TvScreen.Rules("Catan", "¿Comerciar fuera de turno?", answer = "**Sí**, con el jugador activo.",
            sources = listOf("Reglamento"), provider = "Gemini"))
        assertEquals(m, decode(encode(m)))
        val waiting = Snapshot(TvScreen.Rules("", ""))
        assertEquals(waiting, decode(encode(waiting)))
    }

    @Test fun nowPlayingAccessMessages_roundTrip() {
        listOf(TvStatus(true), TvStatus(false), OpenNowPlayingAccess).forEach { assertEquals(it, decode(encode(it))) }
    }
}
