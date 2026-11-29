package com.gamenight.shared.rules

import com.gamenight.shared.model.Placement

data class Standing(val playerId: String, val wins: Int, val podiums: Int, val placeSum: Int, val rank: Int)

/** Tabla de la noche: victorias, luego podios, luego la suma de lugares (menor es mejor). */
fun nightStandings(nightPlayerIds: List<String>, finishedMatches: List<List<Placement>>): List<Standing> {
    val all = finishedMatches.flatten()
    val rows = nightPlayerIds.map { id ->
        val mine = all.filter { it.playerId == id }
        Standing(id, mine.count { it.place == 1 }, mine.count { it.place <= 3 }, mine.sumOf { it.place }, 0)
    }
    val cmp = compareByDescending<Standing> { it.wins }.thenByDescending { it.podiums }.thenBy { it.placeSum }
    val sorted = rows.sortedWith(cmp)
    return sorted.map { s -> s.copy(rank = sorted.indexOfFirst { cmp.compare(it, s) == 0 } + 1) }
}

/** Primeros de la tabla; sin campeón si nadie ganó una partida (noche cerrada sin partidas). */
fun List<Standing>.champions(): List<String> = filter { it.rank == 1 && it.wins > 0 }.map { it.playerId }
