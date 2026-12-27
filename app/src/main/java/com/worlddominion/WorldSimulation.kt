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

data class AttackResult(
    val success: Boolean,
    val message: String
)

class WorldSimulation(
    territoryCount: Int = 100,
    val factionCount: Int = 6,
    private val productionPerSecond: Float = 0.8f
) {
    val territories: MutableList<Territory> = createInitialWorld(territoryCount)
    var elapsedSeconds: Float = 0f
        private set

    private fun createInitialWorld(count: Int): MutableList<Territory> {
        require(count >= 2) { "A world needs at least two territories." }
        require(factionCount in 2..8) { "Faction count must be between 2 and 8." }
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

    fun attack(fromId: Int, targetId: Int): AttackResult {
        if (fromId !in territories.indices || targetId !in territories.indices) {
            return AttackResult(false, "Territorio no válido.")
        }
        val source = territories[fromId]
        val target = territories[targetId]
        if (source.owner == target.owner) return AttackResult(false, "Ese territorio ya es tuyo.")
        if (targetId !in source.neighbors) return AttackResult(false, "Solo puedes atacar territorios conectados.")
        val committed = (source.units * 0.5f).toInt().toFloat()
        if (committed < 1f) return AttackResult(false, "Necesitas más unidades para atacar.")
        source.units -= committed
        return resolveBattle(target, source.owner, committed)
    }

    fun aiTurn(difficulty: String) {
        val aggression = when (difficulty.lowercase()) {
            "fácil" -> 0.85f
            "normal" -> 0.65f
            "difícil" -> 0.48f
            else -> 0.35f
        }
        for (faction in 1 until factionCount) {
            val sources = territories.filter { it.owner == faction && it.units >= 12f }
            val source = sources.maxByOrNull { it.units } ?: continue
            val target = source.neighbors.asSequence()
                .map { territories[it] }
                .filter { it.owner != faction }
                .minByOrNull { it.units } ?: continue
            if (source.units >= target.units * aggression + 8f) {
                val committed = (source.units * 0.45f).toInt().toFloat()
                source.units -= committed
                resolveBattle(target, faction, committed)
            }
        }
    }

    private fun resolveBattle(target: Territory, attacker: Int, force: Float): AttackResult {
        if (force > target.units) {
            val survivors = force - target.units
            target.owner = attacker
            target.units = survivors.coerceAtLeast(1f)
            return AttackResult(true, "¡Territorio ${target.id + 1} conquistado!")
        }
        target.units -= force
        return AttackResult(false, "Ataque rechazado. Quedan ${target.units.toInt()} unidades enemigas.")
    }
}
