package com.gamenight.shared.tools

import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
enum class DieKind(val sides: Int) { D4(4), D6(6), D8(8), D10(10), D12(12), D20(20) }

@Serializable
data class DieResult(val kind: DieKind, val value: Int)

@Serializable
data class DiceRoll(val results: List<DieResult>, val modifier: Int, val total: Int)

/** Tira cada dado del grupo; null si el grupo está vacío. */
fun rollDice(pool: List<DieKind>, modifier: Int, random: Random): DiceRoll? {
    if (pool.isEmpty()) return null
    val results = pool.map { DieResult(it, random.nextInt(1, it.sides + 1)) }
    return DiceRoll(results, modifier, results.sumOf { it.value } + modifier)
}
