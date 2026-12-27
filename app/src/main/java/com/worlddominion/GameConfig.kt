package com.worlddominion

data class GameConfig(
    val mode: String = "CONQUISTA INDIVIDUAL",
    val territoryCount: Int = 100,
    val opponents: Int = 5,
    val difficulty: String = "Experta"
) {
    val factionCount: Int get() = opponents + 1
    val mapLabel: String get() = when (territoryCount) {
        in 1..300 -> "Pequeño"
        in 301..700 -> "Mediano"
        else -> "Grande"
    }
}
