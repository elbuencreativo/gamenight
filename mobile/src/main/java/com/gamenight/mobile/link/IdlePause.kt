package com.gamenight.mobile.link

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Ahorro de batería: con la app en segundo plano y sin poder llegar a la TV durante [graceMs] (por ejemplo, la TV se
 * apagó al terminar la noche), llama a [onPause] para dejar de reintentar y soltar el Wi‑Fi. Conectado, nunca pausa.
 */
fun CoroutineScope.pauseWhenIdle(
    status: StateFlow<LinkStatus>,
    foreground: StateFlow<Boolean>,
    graceMs: Long,
    onPause: () -> Unit,
): Job = launch {
    combine(status, foreground) { s, fg -> !fg && s == LinkStatus.CONNECTING }
        .distinctUntilChanged()
        .collectLatest { idle -> if (idle) { delay(graceMs); onPause() } }
}
