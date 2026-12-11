package com.gamenight.mobile.link

import com.gamenight.shared.protocol.Auth
import com.gamenight.shared.protocol.AwaitingConfirmation
import com.gamenight.shared.protocol.Message
import com.gamenight.shared.protocol.Paired
import com.gamenight.shared.protocol.RejectReason
import com.gamenight.shared.protocol.Rejected
import com.gamenight.shared.protocol.ScoreChanged
import com.gamenight.shared.protocol.Settings
import com.gamenight.shared.protocol.Snapshot
import com.gamenight.shared.protocol.TvScreen
import com.gamenight.shared.protocol.TvStatus
import com.gamenight.shared.protocol.OpenNowPlayingAccess
import com.gamenight.shared.protocol.decode
import com.gamenight.shared.protocol.encode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

private class FakeConnection : Connection {
    val inbox = Channel<String>(Channel.UNLIMITED)
    val sent = mutableListOf<Message>()
    override val incoming: Flow<String> = inbox.consumeAsFlow()
    override suspend fun send(text: String) { sent += decode(text)!! }
    override suspend fun close() { inbox.close() }
    fun receive(m: Message) { inbox.trySend(encode(m)) }
}

private class FakeTransport(var failFirst: Int = 0) : Transport {
    val connections = mutableListOf<FakeConnection>()
    var attempts = 0
    override suspend fun connect(host: String, port: Int): Connection? {
        attempts++
        if (attempts <= failFirst) return null
        return FakeConnection().also { connections += it }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TvLinkTest {
    private val idle = TvScreen.Dice(emptyList(), 0)
    private val idleB = TvScreen.Dice(emptyList(), 1)
    private val delays = mutableListOf<Long>()

    private fun TestScope.link(t: FakeTransport) = TvLink(t, backgroundScope, delayFn = { delays += it }, phoneName = "Pixel")
    private fun types(c: FakeConnection) = c.sent.map { it::class.simpleName }

    @Test fun firstConnect_sendsAuthThenSettingsAndSnapshotAfterPaired() = runTest {
        val t = FakeTransport(); val l = link(t)
        l.publish(idle, Settings())
        l.pairWithCode("10.0.0.2", 47800, "1234"); runCurrent()
        val c = t.connections.single()
        assertEquals(listOf("Auth"), types(c))
        assertEquals("1234", (c.sent[0] as Auth).code)
        c.receive(Paired("dev", "Sala")); runCurrent()
        assertEquals(listOf("Auth", "Settings", "Snapshot"), types(c))
        assertEquals(LinkStatus.CONNECTED, l.status.value)
    }

    @Test fun reconnect_resendsAuthSettingsAndSnapshotFirst() = runTest {
        val t = FakeTransport(); val l = link(t)
        l.publish(idle, Settings())
        l.pairWithCode("10.0.0.2", 47800, "1234"); runCurrent()
        t.connections[0].receive(Paired("dev", "Sala")); runCurrent()
        t.connections[0].close(); runCurrent()
        val c2 = t.connections[1]
        assertEquals("dev", (c2.sent[0] as Auth).deviceToken)
        c2.receive(Paired("dev", "Sala")); runCurrent()
        assertEquals(listOf("Auth", "Settings", "Snapshot"), types(c2))
    }

    @Test fun failingConnect_retriesWithBackoff() = runTest {
        val t = FakeTransport(failFirst = 3); val l = link(t)
        l.connectSaved("10.0.0.2", 47800, "dev"); runCurrent()
        assertEquals(listOf(1000L, 2000L, 4000L), delays)
        assertEquals(1, t.connections.size)
    }

    @Test fun publishWhileDisconnected_sendsLatestOnlyOnReconnect() = runTest {
        val t = FakeTransport(); val l = link(t)
        l.publish(idle, Settings()); l.publish(idleB, Settings())
        l.connectSaved("10.0.0.2", 47800, "dev"); runCurrent()
        t.connections[0].receive(Paired("dev", "Sala")); runCurrent()
        val snaps = t.connections[0].sent.filterIsInstance<Snapshot>()
        assertEquals(listOf(Snapshot(idleB)), snaps)
    }

    @Test fun publishWhileConnected_sendsSnapshot() = runTest {
        val t = FakeTransport(); val l = link(t)
        l.connectSaved("10.0.0.2", 47800, "dev"); runCurrent()
        t.connections[0].receive(Paired("dev", "Sala")); runCurrent()
        l.publish(idleB, Settings()); runCurrent()
        assertEquals(Snapshot(idleB), t.connections[0].sent.last())
    }

    @Test fun momentWhileDisconnected_isDropped() = runTest {
        val t = FakeTransport(); val l = link(t)
        l.moment(ScoreChanged("a", 1))
        l.connectSaved("10.0.0.2", 47800, "dev"); runCurrent()
        t.connections[0].receive(Paired("dev", "Sala")); runCurrent()
        assertEquals(0, t.connections[0].sent.count { it is ScoreChanged })
    }

    @Test fun rejectedBadCredentials_goesUnpaired() = runTest {
        val t = FakeTransport(); val l = link(t)
        l.connectSaved("10.0.0.2", 47800, "old"); runCurrent()
        t.connections[0].receive(Rejected(RejectReason.BAD_CREDENTIALS)); runCurrent()
        assertEquals(LinkStatus.UNPAIRED, l.status.value)
        assertEquals(1, t.attempts)
    }

    @Test fun awaitingConfirmation_status() = runTest {
        val t = FakeTransport(); val l = link(t)
        l.pairWithCode("10.0.0.2", 47800, "1234"); runCurrent()
        t.connections[0].receive(AwaitingConfirmation); runCurrent()
        assertEquals(LinkStatus.AWAITING_TV_CONFIRMATION, l.status.value)
    }

    @Test fun pairWithUri_usesQrToken() = runTest {
        val t = FakeTransport(); val l = link(t)
        l.pairWithUri("gamenight://pair?host=10.0.0.9&port=47800&token=qr1"); runCurrent()
        assertEquals("qr1", (t.connections[0].sent[0] as Auth).pairToken)
    }

    @Test fun pause_stopsRetrying_resume_reconnectsWithSavedToken() = runTest {
        val t = FakeTransport(); val l = link(t)
        l.pairWithCode("10.0.0.2", 47800, "1234"); runCurrent()
        t.connections[0].receive(Paired("dev", "Sala")); runCurrent()
        l.pause(); runCurrent()
        val before = t.attempts
        runCurrent()
        assertEquals(before, t.attempts)
        l.resume(); runCurrent()
        assertEquals("dev", (t.connections.last().sent[0] as Auth).deviceToken)
    }

    @Test fun resume_withoutPause_doesNothing() = runTest {
        val t = FakeTransport(); val l = link(t)
        l.resume(); runCurrent()
        assertEquals(0, t.attempts)
    }

    @Test fun tvStatus_trackedWhileConnected_andAccessRequestSent() = runTest {
        val t = FakeTransport(); val l = link(t)
        l.pairWithCode("10.0.0.2", 47800, "1234"); runCurrent()
        val c = t.connections.single()
        c.receive(Paired("dev", "Sala")); c.receive(TvStatus(nowPlayingAccess = false)); runCurrent()
        assertEquals(TvStatus(false), l.tvStatus.value)
        l.openNowPlayingAccess(); runCurrent()
        assertEquals(OpenNowPlayingAccess, c.sent.last())
        c.receive(TvStatus(nowPlayingAccess = true)); runCurrent()
        assertEquals(TvStatus(true), l.tvStatus.value)
        c.close(); runCurrent()
        assertEquals(null, l.tvStatus.value)
    }
}
