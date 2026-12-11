package com.gamenight.tv.server

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import android.content.Context
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gamenight.shared.protocol.Auth
import com.gamenight.shared.protocol.AwaitingConfirmation
import com.gamenight.shared.protocol.DEFAULT_PORT
import com.gamenight.shared.protocol.LeadChanged
import com.gamenight.shared.protocol.Message
import com.gamenight.shared.protocol.PairInfo
import com.gamenight.shared.protocol.Paired
import com.gamenight.shared.protocol.RejectReason
import com.gamenight.shared.protocol.Rejected
import com.gamenight.shared.protocol.SlotSpin
import com.gamenight.shared.protocol.DiceRolled
import com.gamenight.shared.protocol.ScoreChanged
import com.gamenight.shared.protocol.Settings
import com.gamenight.shared.protocol.Snapshot
import com.gamenight.shared.protocol.OpenNowPlayingAccess
import com.gamenight.shared.protocol.TvStatus
import com.gamenight.shared.protocol.TvScreen
import com.gamenight.shared.protocol.buildPairUri
import com.gamenight.shared.protocol.decode
import com.gamenight.shared.protocol.encode
import com.gamenight.tv.pairing.AuthResult
import com.gamenight.tv.pairing.PairingState
import java.net.InetSocketAddress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.delay
import org.java_websocket.WebSocket
import org.java_websocket.drafts.Draft_6455
import org.java_websocket.extensions.IExtension
import org.java_websocket.protocols.IProtocol
import org.java_websocket.protocols.Protocol
import org.java_websocket.handshake.ClientHandshake
import org.java_websocket.server.WebSocketServer

sealed interface TvUiState {
    data class Waiting(val pairUri: String, val code: String, val message: String? = null) : TvUiState
    data class Confirming(val phoneName: String) : TvUiState
    /** [pairCode]: código para que otro celular tome el control (se muestra solo si el actual se desconectó). */
    data class Showing(val screen: TvScreen, val connected: Boolean, val pairCode: String = "") : TvUiState
}

private val Context.tvStore by preferencesDataStore("tv")
private val DEVICE_TOKEN = stringPreferencesKey("device_token")
private const val TAG = "GameNightTv"
private const val MAX_FRAME_BYTES = 256 * 1024
private const val AUTH_TIMEOUT_MS = 10_000L

/** Servidor WebSocket de la TV: un solo celular controla; la TV dibuja lo último que recibió. */
/**
 * Un solo servidor por proceso: si Android recrea la actividad (al volver de otra pantalla, un cambio de
 * configuración…), la nueva usa el mismo servidor y el celular sigue conectado. Antes cada actividad creaba el suyo
 * y la conexión quedaba en el servidor viejo, sin pantalla.
 */
object TvServerHolder {
    @Volatile private var instance: TvServer? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    fun get(context: Context): TvServer =
        instance ?: synchronized(this) { instance ?: TvServer(context.applicationContext, scope).also { instance = it } }
}

class TvServer(private val context: Context, private val scope: CoroutineScope) {
    val tvName: String = AndroidSettings.Global.getString(context.contentResolver, "device_name") ?: Build.MODEL

    private val pairing = PairingState(runBlocking { context.tvStore.data.map { it[DEVICE_TOKEN] }.first() })
    private val _ui = MutableStateFlow<TvUiState>(waiting())
    val ui: StateFlow<TvUiState> = _ui.asStateFlow()
    private val _moments = MutableSharedFlow<Message>(extraBufferCapacity = 16)
    val moments: SharedFlow<Message> = _moments.asSharedFlow()
    private val _accessRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** El celular pidió abrir el acceso a notificaciones de esta TV (para ver qué suena). */
    val accessRequests: SharedFlow<Unit> = _accessRequests.asSharedFlow()
    @Volatile private var nowPlayingAccess = false

    /** Llamado al cambiar el permiso de "qué suena": se avisa al celular conectado. */
    fun setNowPlayingAccess(granted: Boolean) {
        if (granted == nowPlayingAccess) return
        nowPlayingAccess = granted
        active?.let { send(it, TvStatus(granted)) }
    }
    private val _settings = MutableStateFlow(Settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val nsd = NsdAdvertiser(context)
    private var server: WebSocketServer? = null
    @Volatile private var active: WebSocket? = null
    @Volatile private var pending: WebSocket? = null
    @Volatile private var lastScreen: TvScreen? = null
    @Volatile private var protocolMismatch = false

    private fun waiting(message: String? = null): TvUiState.Waiting {
        val host = localIpv4() ?: "0.0.0.0"
        return TvUiState.Waiting(buildPairUri(PairInfo(host, DEFAULT_PORT, pairing.pairToken)), pairing.code, message)
    }

    /** Estado de UI según la conexión y la última pantalla. */
    private fun refreshUi() {
        if (_ui.value is TvUiState.Confirming && pending != null) return
        val screen = lastScreen
        val connected = active != null
        _ui.value = when {
            screen != null -> TvUiState.Showing(screen, connected, pairing.code)
            protocolMismatch -> waiting("Actualiza GameNight en el celular y la TV")
            connected -> waiting("📱 Celular conectado · elige una herramienta")
            else -> waiting()
        }
    }

    fun start() {
        if (server != null) return
        // Mensajes de 256 KB como máximo (una pantalla pesa unos pocos KB).
        val draft = Draft_6455(emptyList<IExtension>(), listOf<IProtocol>(Protocol("")), MAX_FRAME_BYTES)
        val s = object : WebSocketServer(InetSocketAddress(DEFAULT_PORT), listOf(draft)) {
            override fun onOpen(conn: WebSocket, handshake: ClientHandshake) {
                // Quien no se identifica en 10 s se desconecta (no ocupa la TV).
                scope.launch { delay(AUTH_TIMEOUT_MS); if (conn != active && conn != pending) runCatching { conn.close() } }
            }
            override fun onClose(conn: WebSocket, code: Int, reason: String?, remote: Boolean) = onClosed(conn)
            override fun onMessage(conn: WebSocket, message: String) = onText(conn, message)
            override fun onError(conn: WebSocket?, ex: Exception) { Log.w(TAG, "websocket", ex) }
            override fun onStart() {}
        }
        s.isReuseAddr = true
        s.connectionLostTimeout = 10
        s.start()
        server = s
        nsd.register("GameNight · $tvName", DEFAULT_PORT)
        refreshUi()
    }

    fun stop() {
        nsd.unregister()
        runCatching { server?.stop(500) }
        server = null
        active = null; pending = null
    }

    private fun send(conn: WebSocket, m: Message) { runCatching { conn.send(encode(m)) } }

    private fun onText(conn: WebSocket, text: String) {
        val m = decode(text) ?: return
        if (m is Auth) { onAuth(conn, m); return }
        if (conn != active) return // solo el celular emparejado manda
        when (m) {
            is Snapshot -> { lastScreen = m.screen; refreshUi() }
            is Settings -> _settings.value = m
            is SlotSpin, is DiceRolled, is ScoreChanged, is LeadChanged -> _moments.tryEmit(m)
            OpenNowPlayingAccess -> _accessRequests.tryEmit(Unit)
            else -> Unit
        }
    }

    private fun onAuth(conn: WebSocket, auth: Auth) {
        when (val r = pairing.verify(auth)) {
            is AuthResult.Accepted -> {
                protocolMismatch = false
                val old = active
                active = conn
                if (old != null && old != conn) runCatching { old.close() }
                saveToken(r.deviceToken)
                send(conn, Paired(r.deviceToken, tvName))
                send(conn, TvStatus(nowPlayingAccess))
                refreshUi()
            }
            AuthResult.NeedsConfirmation -> {
                pending?.let { runCatching { it.close() } }
                pending = conn
                _ui.value = TvUiState.Confirming(auth.phoneName)
                send(conn, AwaitingConfirmation)
            }
            is AuthResult.Rejected -> {
                if (r.reason == RejectReason.PROTOCOL_MISMATCH) { protocolMismatch = true; refreshUi() }
                send(conn, Rejected(r.reason))
                runCatching { conn.close() }
            }
        }
    }

    /** OK (aceptar) o Atrás (rechazar) en el aviso "¿Cambiar de celular?". */
    fun confirmReplace(accept: Boolean) {
        val conn = pending ?: return
        pending = null
        if (accept) {
            val token = pairing.confirmReplace()
            val old = active
            active = conn
            lastScreen = null
            if (old != null && old != conn) runCatching { old.close() }
            saveToken(token)
            send(conn, Paired(token, tvName))
            send(conn, TvStatus(nowPlayingAccess))
        } else {
            send(conn, Rejected(RejectReason.DECLINED))
            runCatching { conn.close() }
        }
        _ui.value = waiting() // salir de Confirming antes de recalcular
        refreshUi()
    }

    private fun onClosed(conn: WebSocket) {
        if (conn == pending) { pending = null; refreshUi() }
        if (conn == active) { active = null; refreshUi() }
    }

    private fun saveToken(token: String) {
        scope.launch { context.tvStore.edit { it[DEVICE_TOKEN] = token } }
    }
}
