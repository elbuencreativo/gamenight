package com.gamenight.mobile.link

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.gamenight.shared.protocol.NSD_SERVICE_TYPE
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class FoundTv(val name: String, val host: String, val port: Int)

/** La TV se anuncia como "GameNight · <nombre>" (con su nombre solo choca con el control remoto de Google TV). */
fun displayName(serviceName: String): String = serviceName.removePrefix("GameNight · ")

/** Busca TVs con GameNight en la red local (NSD). Resuelve de a una, como pide NsdManager. */
@Suppress("DEPRECATION")
class TvDiscovery(context: Context) {
    private val nsd = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val _tvs = MutableStateFlow<List<FoundTv>>(emptyList())
    val tvs: StateFlow<List<FoundTv>> = _tvs.asStateFlow()
    private val queue = ConcurrentLinkedQueue<NsdServiceInfo>()
    private val resolving = AtomicBoolean(false)
    private var listener: NsdManager.DiscoveryListener? = null

    fun start() {
        if (listener != null) return
        _tvs.value = emptyList()
        val l = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(type: String) {}
            override fun onDiscoveryStopped(type: String) {}
            override fun onStartDiscoveryFailed(type: String, code: Int) { listener = null }
            override fun onStopDiscoveryFailed(type: String, code: Int) {}
            override fun onServiceFound(info: NsdServiceInfo) { queue += info; resolveNext() }
            override fun onServiceLost(info: NsdServiceInfo) { _tvs.update { list -> list.filterNot { it.name == displayName(info.serviceName) } } }
        }
        listener = l
        nsd.discoverServices(NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, l)
    }

    fun stop() {
        listener?.let { runCatching { nsd.stopServiceDiscovery(it) } }
        listener = null
        queue.clear()
    }

    private fun resolveNext() {
        if (!resolving.compareAndSet(false, true)) return
        val info = queue.poll() ?: run { resolving.set(false); return }
        nsd.resolveService(info, object : NsdManager.ResolveListener {
            override fun onResolveFailed(i: NsdServiceInfo, code: Int) { resolving.set(false); resolveNext() }
            override fun onServiceResolved(i: NsdServiceInfo) {
                val host = i.host?.hostAddress
                if (host != null) _tvs.update { list -> (list.filterNot { it.name == displayName(i.serviceName) } + FoundTv(displayName(i.serviceName), host, i.port)) }
                resolving.set(false); resolveNext()
            }
        })
    }
}
