package com.gamenight.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class WinRule { HIGHEST, LOWEST }

@Serializable
enum class MatchStatus { SETUP, PLAYING, FINISHED, CANCELLED }

@Serializable
data class Player(val id: String, val name: String, val color: Long, val emoji: String, val archived: Boolean = false)

@Serializable
data class GameTemplate(
    val id: String,
    val name: String,
    val emoji: String,
    val buttons: List<Int> = listOf(1, 5, 10),
    val winRule: WinRule = WinRule.HIGHEST,
    val targetScore: Int? = null,
    val allowNegative: Boolean = true,
    /** Datos de BoardGameGeek, si el juego se eligió desde la búsqueda. */
    val bggId: Int? = null,
    val imageUrl: String? = null,
    val minPlayers: Int? = null,
    val maxPlayers: Int? = null,
    val playingTime: Int? = null,
)

/** Copia de las reglas de la plantilla al crear la partida: si la plantilla cambia después, la partida no cambia. */
@Serializable
data class MatchRules(val buttons: List<Int>, val winRule: WinRule, val targetScore: Int?, val allowNegative: Boolean)

/** Siempre los botones estándar y negativos permitidos; del juego solo cuentan quién gana y la meta. */
fun GameTemplate.toRules(): MatchRules = MatchRules(listOf(1, 5, 10), winRule, targetScore, allowNegative = true)

@Serializable
data class Night(
    val id: String,
    val title: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val playerIds: List<String>,
    /** Inicios "regalados" a quien llegó tarde, para que la rotación justa no le dé prioridad. */
    val startBaseline: Map<String, Int> = emptyMap(),
)

@Serializable
data class Match(
    val id: String,
    val nightId: String,
    val templateId: String,
    val gameName: String,
    val gameEmoji: String,
    val rules: MatchRules,
    val playerIds: List<String>,
    val starterId: String? = null,
    val startedAt: Long,
    val endedAt: Long? = null,
    val status: MatchStatus = MatchStatus.SETUP,
    val gameImageUrl: String? = null,
)

@Serializable
data class ScoreEvent(val id: String, val matchId: String, val playerId: String, val delta: Int, val at: Long)

@Serializable
data class Placement(val playerId: String, val place: Int, val total: Int)
