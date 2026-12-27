package com.worlddominion

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Territory(
    val id: Int,
    val x: Float,
    val y: Float,
    var owner: Int,
    var units: Float = 20f,
    val neighbors: MutableList<Int> = mutableListOf()
)

data class AttackResult(val success: Boolean, val message: String)

class WorldSimulation(
    territoryCount: Int = 100,
    val factionCount: Int = 6,
    private val productionPerSecond: Float = 0.8f
) {
    val territories: MutableList<Territory> = createInitialWorld(territoryCount)
    var elapsedSeconds: Float = 0f
        private set

    // La memoria se conserva durante toda la partida: la IA reacciona a la presión recibida.
    private val threatMemory = FloatArray(factionCount)
    private val factionAttackCooldown = FloatArray(factionCount)
    private var playerAttacks = 0
    private var playerSuccessfulAttacks = 0

    private fun createInitialWorld(count: Int): MutableList<Territory> {
        require(count >= factionCount) { "Each faction needs at least one territory." }
        require(factionCount in 2..20) { "Faction count must be between 2 and 20." }

        val result = MutableList(count) { index ->
            // Distribución de espiral de Fermat: compacta, determinista y sin anillo vacío.
            val angle = index * 2.3999632
            val radius = sqrt((index + 0.5) / count.toDouble()) * 0.94
            val x = (cos(angle) * radius).toFloat()
            val y = (sin(angle) * radius).toFloat()
            val sector = ((atan2(y.toDouble(), x.toDouble()) + PI) / (2.0 * PI) * factionCount)
                .toInt().coerceIn(0, factionCount - 1)
            Territory(index, x, y, sector, units = 24f)
        }

        // Cada nodo se conecta con sus tres vecinos geométricamente más cercanos.
        result.forEach { territory ->
            val nearest = result.asSequence()
                .filter { it.id != territory.id }
                .map { other ->
                    val dx = territory.x - other.x
                    val dy = territory.y - other.y
                    other.id to (dx * dx + dy * dy)
                }
                .sortedBy { it.second }
                .take(min(3, count - 1))
                .map { it.first }
            territory.neighbors.addAll(nearest)
        }

        // Un anillo angular de respaldo evita componentes aislados en mapas pequeños.
        val angularOrder = result.sortedBy { atan2(it.y, it.x) }
        angularOrder.forEachIndexed { index, territory ->
            val next = angularOrder[(index + 1) % count].id
            if (next != territory.id && next !in territory.neighbors) territory.neighbors += next
            val other = result[next]
            if (territory.id !in other.neighbors) other.neighbors += territory.id
        }
        return result
    }

    fun advance(deltaSeconds: Float) {
        require(deltaSeconds >= 0f && deltaSeconds.isFinite())
        elapsedSeconds += deltaSeconds
        territories.forEach { territory ->
            territory.units = (territory.units + productionPerSecond * deltaSeconds).coerceAtMost(100f)
        }
        for (faction in factionAttackCooldown.indices) {
            factionAttackCooldown[faction] = (factionAttackCooldown[faction] - deltaSeconds).coerceAtLeast(0f)
        }
    }

    fun attack(fromId: Int, targetId: Int): AttackResult {
        if (fromId !in territories.indices || targetId !in territories.indices) {
            return AttackResult(false, "Territorio no válido.")
        }
        val source = territories[fromId]
        val target = territories[targetId]
        if (source.owner != 0) return AttackResult(false, "Solo puedes ordenar ataques desde tus territorios.")
        if (source.owner == target.owner) return AttackResult(false, "Ese territorio ya es tuyo.")
        if (targetId !in source.neighbors) return AttackResult(false, "Solo puedes atacar territorios conectados.")
        val committed = (source.units * 0.5f).toInt().toFloat()
        if (committed < 1f) return AttackResult(false, "Necesitas más unidades para atacar.")
        playerAttacks++
        source.units -= committed
        val result = resolveBattle(target, source.owner, committed)
        if (result.success) playerSuccessfulAttacks++
        return result
    }

    fun aiTurn(difficulty: String) {
        val baseRisk = when (difficulty.lowercase()) {
            "fácil" -> 0.92f
            "normal" -> 0.76f
            "difícil" -> 0.62f
            else -> 0.50f
        }
        val playerSuccessRate = if (playerAttacks == 0) 0f else playerSuccessfulAttacks.toFloat() / playerAttacks
        for (faction in 1 until factionCount) {
            if (factionAttackCooldown[faction] > 0f) continue
            val owned = territories.filter { it.owner == faction }
            if (owned.isEmpty()) continue

            var bestSource: Territory? = null
            var bestTarget: Territory? = null
            var bestScore = Float.NEGATIVE_INFINITY
            for (source in owned) {
                if (source.units < 14f) continue
                for (neighborId in source.neighbors) {
                    val target = territories[neighborId]
                    if (target.owner == faction) continue
                    val force = source.units * 0.45f
                    val ratio = force / (target.units + 1f)
                    val defensiveExposure = source.neighbors.count { territories[it].owner != faction }
                    val targetThreat = if (target.owner == 0) 1.15f + playerSuccessRate * 0.45f else 1f
                    val score = (ratio * 2.2f + (1f / (target.units + 5f)) * 8f +
                        if (target.owner == 0) 1.3f else 0f) * targetThreat -
                        defensiveExposure * 0.08f
                    if (score > bestScore) {
                        bestScore = score
                        bestSource = source
                        bestTarget = target
                    }
                }
            }

            val source = bestSource ?: continue
            val target = bestTarget ?: continue
            val adaptiveRisk = (baseRisk - threatMemory[faction] * 0.035f).coerceIn(0.30f, 0.95f)
            val force = (source.units * 0.45f).toInt().toFloat()
            // La IA no ve unidades ocultas ni recibe recursos extra: decide con el mismo estado visible.
            if (force >= target.units * adaptiveRisk + 5f) {
                source.units -= force
                resolveBattle(target, faction, force)
                factionAttackCooldown[faction] = when (difficulty.lowercase()) {
                    "fácil" -> 2.8f
                    "normal" -> 2.0f
                    "difícil" -> 1.4f
                    else -> 1.0f
                }
            }
        }
    }

    private fun resolveBattle(target: Territory, attacker: Int, force: Float): AttackResult {
        val defender = target.owner
        if (defender != attacker && defender in threatMemory.indices) {
            threatMemory[defender] = (threatMemory[defender] + if (attacker == 0) 1.5f else 0.6f).coerceAtMost(10f)
        }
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
