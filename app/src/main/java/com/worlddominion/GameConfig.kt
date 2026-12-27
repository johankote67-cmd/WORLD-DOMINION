package com.worlddominion

data class GameConfig(
    val mode: String = "CONQUISTA INDIVIDUAL",
    val territoryCount: Int = 100,
    val opponents: Int = 5,
    val difficulty: String = "Experta"
) {
    val factionCount: Int get() = opponents + 1
    val mapLabel: String get() = when (territoryCount) {
        in 1..75 -> "Pequeño"
        in 76..150 -> "Mediano"
        else -> "Grande"
    }
}
