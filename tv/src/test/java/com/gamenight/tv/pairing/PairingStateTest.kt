package com.gamenight.tv.pairing

import com.gamenight.shared.protocol.Auth
import com.gamenight.shared.protocol.PROTOCOL_VERSION
import com.gamenight.shared.protocol.RejectReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PairingStateTest {
    private fun auth(pair: String? = null, code: String? = null, dev: String? = null, v: Int = PROTOCOL_VERSION) =
        Auth(v, "Pixel", pair, code, dev)

    @Test fun unpaired_correctQrToken_accepted() { val s = PairingState(null); assertIs<AuthResult.Accepted>(s.verify(auth(pair = s.pairToken))) }
    @Test fun unpaired_correctCode_accepted() { val s = PairingState(null); assertIs<AuthResult.Accepted>(s.verify(auth(code = s.code))) }
    @Test fun wrongCode_rejected() { val s = PairingState(null); assertEquals(AuthResult.Rejected(RejectReason.BAD_CREDENTIALS), s.verify(auth(code = "x"))) }
    @Test fun knownDevice_acceptedWithSameToken() = assertEquals(AuthResult.Accepted("dev1"), PairingState("dev1").verify(auth(dev = "dev1")))
    @Test fun paired_newPhoneWithValidCode_needsConfirmation() { val s = PairingState("dev1"); assertEquals(AuthResult.NeedsConfirmation, s.verify(auth(code = s.code))) }

    @Test fun confirmReplace_issuesNewTokenAndOldOneStopsWorking() {
        val s = PairingState("dev1"); val t = s.confirmReplace()
        assertNotEquals("dev1", t); assertIs<AuthResult.Rejected>(s.verify(auth(dev = "dev1")))
    }

    @Test fun auth_withOtherProtocolVersion_isRejected() =
        assertEquals(AuthResult.Rejected(RejectReason.PROTOCOL_MISMATCH), PairingState("dev1").verify(auth(dev = "dev1", v = 99)))

    @Test fun code_isFourDigits() = assertTrue(PairingState(null).code.matches(Regex("\\d{4}")))

    @Test fun acceptedPairing_rotatesCodeAndToken() {
        val s = PairingState(null); val oldToken = s.pairToken
        val r = s.verify(auth(pair = oldToken))
        assertIs<AuthResult.Accepted>(r)
        assertEquals(r.deviceToken, s.deviceToken)
        assertNotEquals(oldToken, s.pairToken)
    }
}

class PairingLockoutTest {
    private var now = 0L
    private fun state() = PairingState(null, clock = { now })
    private fun wrong(s: PairingState) = s.verify(Auth(PROTOCOL_VERSION, "x", null, "0000".takeIf { s.code != "0000" } ?: "1111", null))

    @Test fun fiveFailures_rotateCodeAndLockFor30s() {
        val s = state(); val first = s.code
        repeat(5) { wrong(s) }
        assertNotEquals(first, s.code)
        val good = s.code
        assertEquals(AuthResult.Rejected(RejectReason.BAD_CREDENTIALS), s.verify(Auth(PROTOCOL_VERSION, "x", null, good, null)))
        now += 30_001
        assertIs<AuthResult.Accepted>(s.verify(Auth(PROTOCOL_VERSION, "x", null, good, null)))
    }

    @Test fun knownDevice_notAffectedByLockout() {
        val s = PairingState("dev1", clock = { now })
        repeat(6) { s.verify(Auth(PROTOCOL_VERSION, "x", null, "9999".takeIf { s.code != "9999" } ?: "8888", null)) }
        assertEquals(AuthResult.Accepted("dev1"), s.verify(Auth(PROTOCOL_VERSION, "x", null, null, "dev1")))
    }
}
