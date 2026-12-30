package com.bateponto.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ScreenPhase {
    SETUP,
    GAME,
}

@Serializable
data class GameState(
    val players: List<Player>,
    val phase: ScreenPhase = ScreenPhase.SETUP,
    val isEditingActiveMatch: Boolean = false,
)
