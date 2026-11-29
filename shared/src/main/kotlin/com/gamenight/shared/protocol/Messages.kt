package com.gamenight.shared.protocol

import com.gamenight.shared.model.WinRule
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val PROTOCOL_VERSION = 1
const val DEFAULT_PORT = 47800
const val NSD_SERVICE_TYPE = "_gamenight._tcp"
/** Tiempo que el podio queda en la TV antes de volver al reposo de la noche. */
const val PODIUM_DURATION_MS = 8_000L
/** Lo que tarda la ruleta de la TV en revelar al ganador (giro + pausa); el celular espera lo mismo para no adelantarlo. */
const val ROULETTE_REVEAL_MS = 7_000L

@Serializable data class PlayerView(val id: String, val name: String, val color: Long, val emoji: String)
@Serializable data class ScoreRow(val player: PlayerView, val total: Int, val place: Int)
@Serializable data class StandingView(val player: PlayerView, val wins: Int, val podiums: Int, val rank: Int)
@Serializable data class PlacementView(val player: PlayerView, val place: Int, val total: Int)

/** Lo que la TV debe dibujar. El podio y el campeón son pantallas (no momentos) para sobrevivir a una reconexión. */
@Serializable
sealed interface TvScreen {
    @Serializable @SerialName("night_idle")
    data class NightIdle(val title: String, val standings: List<StandingView>, val lastMatch: String?) : TvScreen

    @Serializable @SerialName("roulette")
    data class Roulette(
        val gameName: String,
        val gameEmoji: String,
        val players: List<PlayerView>,
        val excluded: List<String>,
        /** Resultado ya decidido por el celular (para una TV que se reconecta). */
        val winnerId: String? = null,
        /** Portada del juego (BoardGameGeek), si la hay. */
        val gameImage: String? = null,
    ) : TvScreen

    @Serializable @SerialName("scoreboard")
    data class Scoreboard(val gameName: String, val gameEmoji: String, val rows: List<ScoreRow>, val target: Int?, val winRule: WinRule) : TvScreen

    @Serializable @SerialName("podium")
    data class Podium(val gameName: String, val placements: List<PlacementView>) : TvScreen

    @Serializable @SerialName("champion")
    data class Champion(val title: String, val standings: List<StandingView>, val matchCount: Int, val durationMinutes: Int) : TvScreen
}

@Serializable
sealed interface Message

// Celular -> TV
@Serializable @SerialName("auth")
data class Auth(val protocolVersion: Int, val phoneName: String, val pairToken: String?, val code: String?, val deviceToken: String?) : Message

@Serializable @SerialName("snapshot") data class Snapshot(val screen: TvScreen?) : Message
@Serializable @SerialName("roulette_spin") data class RouletteSpin(val winnerId: String) : Message
@Serializable @SerialName("score_changed") data class ScoreChanged(val playerId: String, val delta: Int) : Message
@Serializable @SerialName("lead_changed") data class LeadChanged(val playerId: String) : Message
@Serializable @SerialName("settings") data class Settings(val showSpotify: Boolean = true, val soundsOn: Boolean = false) : Message

// TV -> celular
@Serializable @SerialName("paired") data class Paired(val deviceToken: String, val tvName: String) : Message
@Serializable @SerialName("rejected") data class Rejected(val reason: RejectReason) : Message
@Serializable @SerialName("awaiting_confirmation") data object AwaitingConfirmation : Message

@Serializable
enum class RejectReason { BAD_CREDENTIALS, PROTOCOL_MISMATCH, DECLINED }
