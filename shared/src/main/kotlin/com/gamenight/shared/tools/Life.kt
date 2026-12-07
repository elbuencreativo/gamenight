package com.gamenight.shared.tools

import kotlinx.serialization.Serializable

/** Daño de un mismo comandante que elimina a un jugador (regla de Commander). */
const val COMMANDER_LETHAL = 21

/** Vidas iniciales habituales: duelo, Brawl y Commander. */
val StartingLifeOptions = listOf(20, 30, 40)

@Serializable
data class LifePlayer(val id: String, val name: String, val color: Long, val life: Int,
                      /** Daño de comandante recibido de cada jugador (por índice; el propio siempre 0). */
                      val commander: List<Int>)

@Serializable
data class LifeGame(val players: List<LifePlayer>, val startingLife: Int) {
    /**
     * Cambia la vida de [index]. Con [from] es daño de comandante de ese jugador: suma (o deshace) daño de
     * comandante y resta (o devuelve) la misma vida, porque el daño de comandante también es daño normal.
     */
    fun change(index: Int, delta: Int, from: Int?): LifeGame {
        val p = players.getOrNull(index) ?: return this
        val updated = if (from == null) p.copy(life = p.life + delta)
        else {
            if (from == index || from !in players.indices) return this
            val before = p.commander[from]
            val after = (before + delta).coerceAtLeast(0)
            val real = after - before
            p.copy(life = p.life - real, commander = p.commander.mapIndexed { k, v -> if (k == from) after else v })
        }
        return copy(players = players.mapIndexed { k, v -> if (k == index) updated else v })
    }

    /** Por qué quedó eliminado [index] (sin vida o 21 de un mismo comandante), o null. */
    fun eliminationReason(index: Int): String? {
        val p = players.getOrNull(index) ?: return null
        if (p.life <= 0) return "Sin vida"
        val k = p.commander.indexOfFirst { it >= COMMANDER_LETHAL }
        return if (k >= 0) "21 de comandante de ${players[k].name}" else null
    }

    fun reset(): LifeGame = copy(players = players.map { it.copy(life = startingLife, commander = List(players.size) { 0 }) })
}

fun newLifeGame(names: List<String>, colors: List<Long>, startingLife: Int): LifeGame = LifeGame(
    names.mapIndexed { i, n ->
        LifePlayer("l$i", n.trim().ifEmpty { "Jugador ${i + 1}" }, colors.getOrElse(i) { 0xFFFFFFFF }, startingLife, List(names.size) { 0 })
    },
    startingLife,
)
