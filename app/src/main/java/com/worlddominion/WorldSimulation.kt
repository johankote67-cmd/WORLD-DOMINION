package com.worlddominion

import kotlin.math.cos
import kotlin.math.sin

data class Territory(
    val id: Int,
    val x: Float,
    val y: Float,
    var owner: Int,
    var units: Float = 20f,
    val neighbors: MutableList<Int> = mutableListOf()
)

class WorldSimulation(
    territoryCount: Int = 100,
    private val factionCount: Int = 6,
    private val productionPerSecond: Float = 0.8f
) {
    val territories: MutableList<Territory> = createInitialWorld(territoryCount)
    var elapsedSeconds: Float = 0f
        private set

    private fun createInitialWorld(count: Int): MutableList<Territory> {
        require(count >= 2) { "A world needs at least two territories." }
        val result = MutableList(count) { index ->
            val angle = (2.0 * Math.PI * index / count).toFloat()
            Territory(index, cos(angle), sin(angle), index % factionCount)
        }
        result.forEachIndexed { index, territory ->
            territory.neighbors += (index - 1 + count) % count
            territory.neighbors += (index + 1) % count
        }
        return result
    }

    fun advance(deltaSeconds: Float) {
        require(deltaSeconds >= 0f && deltaSeconds.isFinite())
        elapsedSeconds += deltaSeconds
        territories.forEach { territory ->
            territory.units = (territory.units + productionPerSecond * deltaSeconds).coerceAtMost(100f)
        }
    }
}
