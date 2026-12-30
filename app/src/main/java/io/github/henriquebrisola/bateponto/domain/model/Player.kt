package io.github.henriquebrisola.bateponto.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Player(
    val id: String,
    val name: String = "",
    val colorArgb: Long,
    val score: Int = 0,
)
