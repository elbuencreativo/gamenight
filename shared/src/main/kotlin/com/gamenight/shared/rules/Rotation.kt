package com.gamenight.shared.rules

import kotlin.random.Random

/** Quién puede salir en la ruleta y quién se muestra atenuado. */
data class RouletteDraw(val candidates: List<String>, val excluded: List<String>)

/**
 * Inicios efectivos de cada jugador en la noche: los que hizo más su baseline (si llegó tarde).
 * [starterHistory]: starterId de las partidas iniciadas de la noche, en orden cronológico.
 */
fun effectiveStarts(nightPlayerIds: List<String>, starterHistory: List<String>, baseline: Map<String, Int>): Map<String, Int> =
    nightPlayerIds.associateWith { id -> starterHistory.count { it == id } + (baseline[id] ?: 0) }

/** Quien llega tarde entra con el conteo mínimo actual: ni prioridad ni castigo. */
fun baselineForNewcomer(effective: Map<String, Int>): Int = effective.values.minOrNull() ?: 0

/**
 * Rotación justa: todos empiezan una vez antes de que alguien repita, y nadie empieza dos partidas seguidas
 * (salvo que sea el único con el conteo mínimo).
 */
fun fairCandidates(matchPlayerIds: List<String>, effective: Map<String, Int>, previousStarterId: String?): RouletteDraw {
    val counts = matchPlayerIds.associateWith { effective[it] ?: 0 }
    val min = counts.values.minOrNull() ?: 0
    var candidates = matchPlayerIds.filter { counts[it] == min }
    if (candidates.size >= 2 && previousStarterId in candidates) candidates = candidates - previousStarterId!!
    return RouletteDraw(candidates, matchPlayerIds - candidates.toSet())
}

fun pickStarter(draw: RouletteDraw, random: Random): String = draw.candidates.random(random)
