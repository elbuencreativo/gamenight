package com.gamenight.shared.protocol

import com.gamenight.shared.tools.DiceRoll
import com.gamenight.shared.tools.DieKind
import com.gamenight.shared.tools.LifeGame
import com.gamenight.shared.tools.TimerMode
import com.gamenight.shared.tools.TimerPhase
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** v2: caja de herramientas (contador, primer jugador, dados, reloj). */
const val PROTOCOL_VERSION = 2
const val DEFAULT_PORT = 47800
const val NSD_SERVICE_TYPE = "_gamenight._tcp"
/** Tiempo que el podio queda en la TV. */
const val PODIUM_DURATION_MS = 8_000L

@Serializable data class PlayerView(val id: String, val name: String, val color: Long, val emoji: String = "")
@Serializable data class ScoreRow(val player: PlayerView, val total: Int, val place: Int)
@Serializable data class PlacementView(val player: PlayerView, val place: Int, val total: Int)

/** Lo que la TV debe dibujar. */
@Serializable
sealed interface TvScreen {
    @Serializable @SerialName("counter")
    data class Counter(val rows: List<ScoreRow>) : TvScreen

    @Serializable @SerialName("podium")
    data class Podium(val title: String, val placements: List<PlacementView>) : TvScreen

    @Serializable @SerialName("first_player")
    data class FirstPlayer(
        val players: List<PlayerView>,
        val winnerId: String? = null,
        /** Sorteo sin repetir: quien sale queda eliminado y [drawn] guarda el orden de salida (incluye a [winnerId]). */
        val draw: Boolean = false,
        val drawn: List<PlayerView> = emptyList(),
    ) : TvScreen

    @Serializable @SerialName("dice")
    data class Dice(val pool: List<DieKind>, val modifier: Int, val roll: DiceRoll? = null) : TvScreen

    /** Contador de vida de Magic: vida y daño de comandante de cada jugador. */
    @Serializable @SerialName("life")
    data class Life(val game: LifeGame) : TvScreen

    /**
     * Buscador de reglas en grande para que todos lean. Sin [question], la TV invita a preguntar desde el celular;
     * [answer] viene en el markdown sencillo de la IA (negritas y viñetas). [provider] = quién respondió.
     */
    @Serializable @SerialName("rules")
    data class Rules(
        val game: String,
        val question: String,
        val loading: Boolean = false,
        val answer: String? = null,
        val sources: List<String> = emptyList(),
        val provider: String? = null,
        /** Mensaje si la consulta falló (sin cuota, sin conexión…). */
        val error: String? = null,
    ) : TvScreen

    /** En modo RANDOM la TV no muestra los segundos (solo los usa para el tic-tac y el buzzer). */
    @Serializable @SerialName("timer")
    data class Timer(val mode: TimerMode, val phase: TimerPhase, val remainingMs: Long, val totalMs: Long, val turn: Int) : TvScreen
}

@Serializable
sealed interface Message

// Celular -> TV
@Serializable @SerialName("auth")
data class Auth(val protocolVersion: Int, val phoneName: String, val pairToken: String?, val code: String?, val deviceToken: String?) : Message

/** null = sin herramienta abierta (la TV muestra "elige una herramienta"). */
@Serializable @SerialName("snapshot") data class Snapshot(val screen: TvScreen?) : Message
@Serializable @SerialName("score_changed") data class ScoreChanged(val playerId: String, val delta: Int) : Message
@Serializable @SerialName("lead_changed") data class LeadChanged(val playerId: String) : Message
@Serializable @SerialName("slot_spin") data class SlotSpin(val winnerId: String) : Message
@Serializable @SerialName("dice_rolled") data class DiceRolled(val nonce: Long) : Message
@Serializable @SerialName("settings")
data class Settings(val showSpotify: Boolean = true, val soundsOn: Boolean = false, val timerSounds: Boolean = true) : Message
/** Pide a la TV abrir su pantalla de acceso a notificaciones (para la tarjeta "qué suena"). */
@Serializable @SerialName("open_now_playing_access") data object OpenNowPlayingAccess : Message

// TV -> celular
@Serializable @SerialName("paired") data class Paired(val deviceToken: String, val tvName: String) : Message
@Serializable @SerialName("rejected") data class Rejected(val reason: RejectReason) : Message
@Serializable @SerialName("awaiting_confirmation") data object AwaitingConfirmation : Message
/**
 * Estado de la TV que el celular muestra en Ajustes. [nowPlayingAccess]: la TV tiene el acceso a notificaciones que
 * Android exige para leer qué suena en su Spotify. Se envía al emparejar y cada vez que cambia.
 */
@Serializable @SerialName("tv_status") data class TvStatus(val nowPlayingAccess: Boolean) : Message

@Serializable
enum class RejectReason { BAD_CREDENTIALS, PROTOCOL_MISMATCH, DECLINED }
