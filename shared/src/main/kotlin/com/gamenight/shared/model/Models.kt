package com.gamenight.shared.model

import kotlinx.serialization.Serializable

@Serializable
enum class WinRule { HIGHEST, LOWEST }

@Serializable
data class Placement(val playerId: String, val place: Int, val total: Int)
