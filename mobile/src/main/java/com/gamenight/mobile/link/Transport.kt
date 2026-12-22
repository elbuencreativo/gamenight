package com.gamenight.mobile.link

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

/** Abstrae el WebSocket para poder probar TvLink sin red. */
interface Transport {
    /** null si no se pudo conectar. */
    suspend fun connect(host: String, port: Int): Connection?
}

interface Connection {
    /** Termina cuando la conexión se cierra. */
    val incoming: Flow<String>
    suspend fun send(text: String)
    suspend fun close()
}

class OkHttpTransport(
    private val client: OkHttpClient = OkHttpClient.Builder().pingInterval(5, TimeUnit.SECONDS).build(),
) : Transport {
    override suspend fun connect(host: String, port: Int): Connection? {
        // OkHttp lanza excepción con una dirección mal formada; aquí es solo "no se pudo conectar".
        val request = runCatching { Request.Builder().url("ws://$host:$port/ws").build() }.getOrNull() ?: return null
        val inbox = Channel<String>(Channel.UNLIMITED)
        val opened = CompletableDeferred<Boolean>()
        val ws = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) { opened.complete(true) }
            override fun onMessage(webSocket: WebSocket, text: String) { inbox.trySend(text) }
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(1000, null); inbox.close() }
            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) { inbox.close() }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) { opened.complete(false); inbox.close() }
        })
        if (withTimeoutOrNull(8_000) { opened.await() } != true) { ws.cancel(); return null }
        return object : Connection {
            override val incoming: Flow<String> = inbox.consumeAsFlow()
            override suspend fun send(text: String) { ws.send(text) }
            override suspend fun close() { ws.close(1000, null) }
        }
    }
}
