package com.gamenight.mobile.link

import android.os.Build
import com.gamenight.shared.protocol.Auth
import com.gamenight.shared.protocol.AwaitingConfirmation
import com.gamenight.shared.protocol.Message
import com.gamenight.shared.protocol.PROTOCOL_VERSION
import com.gamenight.shared.protocol.Paired
import com.gamenight.shared.protocol.RejectReason
import com.gamenight.shared.protocol.Rejected
import com.gamenight.shared.protocol.Settings
import com.gamenight.shared.protocol.Snapshot
import com.gamenight.shared.protocol.OpenNowPlayingAccess
import com.gamenight.shared.protocol.TvStatus
import com.gamenight.shared.protocol.TvScreen
import com.gamenight.shared.protocol.backoffDelayMs
import com.gamenight.shared.protocol.decode
import com.gamenight.shared.protocol.encode
import com.gamenight.shared.protocol.parsePairUri
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class LinkStatus { UNPAIRED, CONNECTING, CONNECTED, AWAITING_TV_CONFIRMATION, REJECTED }

/** TV emparejada, para guardarla en ajustes. */
data class PairedTv(val name: String, val host: String, val port: Int, val deviceToken: String)

/**
 * Cliente del celular: se conecta a la TV, se autentica y le manda la pantalla actual, los ajustes y los momentos.
 * Reintenta solo con backoff; al (re)conectar siempre manda Auth → Settings → Snapshot.
 */
class TvLink(
    private val transport: Transport,
    private val scope: CoroutineScope,
    private val delayFn: suspend (Long) -> Unit = { delay(it) },
    private val phoneName: String = Build.MODEL ?: "Celular",
) {
    private data class Target(val host: String, val port: Int, val pairToken: String?, val code: String?, val deviceToken: String?)
    private class Stop : Exception()

    private val _status = MutableStateFlow(LinkStatus.UNPAIRED)
    val status: StateFlow<LinkStatus> = _status.asStateFlow()
    private val _paired = MutableSharedFlow<PairedTv>(extraBufferCapacity = 4)
    val pairedEvents: SharedFlow<PairedTv> = _paired.asSharedFlow()
    private val _rejected = MutableSharedFlow<RejectReason>(extraBufferCapacity = 4)
    /** La TV rechazó las credenciales guardadas (hay que olvidarla y volver a emparejar). */
    val rejections: SharedFlow<RejectReason> = _rejected.asSharedFlow()
    private val _tvStatus = MutableStateFlow<TvStatus?>(null)
    /** Lo último que informó la TV conectada; null sin conexión o si la TV es de una versión que no lo envía. */
    val tvStatus: StateFlow<TvStatus?> = _tvStatus.asStateFlow()

    private val sendLock = Mutex()
    private var job: Job? = null
    /** Último destino (con el token de dispositivo ya recibido), para retomar tras una pausa. */
    @Volatile private var lastTarget: Target? = null
    @Volatile private var paused = false
    @Volatile private var conn: Connection? = null
    @Volatile private var screen: TvScreen? = null
    @Volatile private var settings: Settings = Settings()

    /** false si [uri] no es un código de GameNight. */
    fun pairWithUri(uri: String): Boolean {
        val i = parsePairUri(uri) ?: return false
        start(Target(i.host, i.port, i.token, null, null))
        return true
    }

    fun pairWithCode(host: String, port: Int, code: String) = start(Target(host, port, null, code, null))

    fun connectSaved(host: String, port: Int, deviceToken: String) = start(Target(host, port, null, null, deviceToken))

    fun forget() {
        job?.cancel(); job = null; conn = null; lastTarget = null; paused = false
        _tvStatus.value = null
        _status.value = LinkStatus.UNPAIRED
    }

    /** Deja de reintentar (ahorro de batería); el estado sigue en "buscando" hasta [resume]. */
    fun pause() {
        if (job == null) return
        job?.cancel(); job = null; conn = null; paused = true
    }

    /** Retoma la conexión si estaba en pausa. */
    fun resume() {
        if (!paused) return
        paused = false
        lastTarget?.let { start(it) }
    }

    /** Guarda lo último y lo envía si está conectado. */
    fun publish(screen: TvScreen?, settings: Settings) {
        val screenChanged = screen != this.screen
        val settingsChanged = settings != this.settings
        this.screen = screen; this.settings = settings
        val c = conn ?: return
        scope.launch {
            if (settingsChanged) send(c, settings)
            if (screenChanged) send(c, Snapshot(screen))
        }
    }

    /** Pide a la TV abrir su pantalla de acceso a notificaciones (para ver qué suena). */
    fun openNowPlayingAccess() = moment(OpenNowPlayingAccess)

    /** Animaciones puntuales: se envían solo si hay conexión; si no, se descartan. */
    fun moment(m: Message) {
        val c = conn ?: return
        scope.launch { send(c, m) }
    }

    private suspend fun send(c: Connection, m: Message) = sendLock.withLock { runCatching { c.send(encode(m)) } }

    private fun start(t: Target) {
        lastTarget = t; paused = false
        job?.cancel()
        job = scope.launch { run(t) }
    }

    private suspend fun run(initial: Target) {
        var target = initial
        var attempt = 0
        while (true) {
            _status.value = LinkStatus.CONNECTING
            val c = transport.connect(target.host, target.port)
            if (c == null) { delayFn(backoffDelayMs(attempt++)); continue }
            var stop = false
            send(c, Auth(PROTOCOL_VERSION, phoneName, target.pairToken, target.code, target.deviceToken))
            try {
                c.incoming.collect { text ->
                    when (val m = decode(text)) {
                        is Paired -> {
                            target = target.copy(pairToken = null, code = null, deviceToken = m.deviceToken)
                            lastTarget = target
                            attempt = 0
                            send(c, settings)
                            send(c, Snapshot(screen))
                            conn = c
                            _status.value = LinkStatus.CONNECTED
                            _paired.emit(PairedTv(m.tvName, target.host, target.port, m.deviceToken))
                        }
                        AwaitingConfirmation -> _status.value = LinkStatus.AWAITING_TV_CONFIRMATION
                        is TvStatus -> _tvStatus.value = m
                        is Rejected -> {
                            _status.value = if (m.reason == RejectReason.BAD_CREDENTIALS) LinkStatus.UNPAIRED else LinkStatus.REJECTED
                            _rejected.emit(m.reason)
                            stop = true
                            throw Stop()
                        }
                        else -> Unit
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Stop o error de red: se trata como conexión cerrada.
            }
            conn = null
            _tvStatus.value = null
            if (stop) { runCatching { c.close() }; return }
            _status.value = LinkStatus.CONNECTING
            delayFn(backoffDelayMs(attempt++))
        }
    }
}
