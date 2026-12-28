package com.worlddominion

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Landmass(
    val id: Int,
    val centerX: Float,
    val centerY: Float,
    val radiusX: Float,
    val radiusY: Float
)

data class Territory(
    val id: Int,
    val x: Float,
    val y: Float,
    var owner: Int,
    val landmassId: Int,
    var units: Float = 20f,
    val neighbors: MutableList<Int> = mutableListOf(),
    var shieldUntilSeconds: Float = 0f
)

data class AttackResult(val success: Boolean, val message: String)

class WorldSimulation(
    territoryCount: Int = 100,
    val factionCount: Int = 6,
    private val productionPerSecond: Float = 0.8f
) {
    val landmasses: List<Landmass> = createLandmasses()
    val territories: MutableList<Territory> = createInitialWorld(territoryCount)
    var elapsedSeconds: Float = 0f
        private set

    private val threatMemory = FloatArray(factionCount)
    private val factionAttackCooldown = FloatArray(factionCount)
    private var playerAttacks = 0
    private var playerSuccessfulAttacks = 0

    private fun createLandmasses(): List<Landmass> = listOf(
        Landmass(0, -0.57f, -0.43f, 0.25f, 0.19f),
        Landmass(1, -0.04f, -0.57f, 0.24f, 0.17f),
        Landmass(2, 0.53f, -0.39f, 0.25f, 0.20f),
        Landmass(3, -0.59f, 0.30f, 0.24f, 0.20f),
        Landmass(4, -0.06f, 0.27f, 0.29f, 0.22f),
        Landmass(5, 0.55f, 0.37f, 0.23f, 0.19f),
        Landmass(6, 0.28f, -0.01f, 0.12f, 0.10f)
    )

    private fun createInitialWorld(count: Int): MutableList<Territory> {
        require(count >= factionCount) { "Each faction needs at least one territory." }
        require(factionCount in 2..20) { "Faction count must be between 2 and 20." }

        val points = mutableListOf<Triple<Float, Float, Int>>()
        val baseCount = count / landmasses.size
        val remainder = count % landmasses.size

        landmasses.forEach { land ->
            val amount = baseCount + if (land.id < remainder) 1 else 0
            repeat(amount) { localIndex ->
                val angle = localIndex * 2.3999632
                val radial = sqrt((localIndex + 0.5) / amount.toDouble()).toFloat() * 0.82f
                val wobble = 1f + 0.10f * sin(localIndex * 1.73 + land.id).toFloat()
                val x = (land.centerX + cos(angle).toFloat() * radial * land.radiusX * wobble)
                    .coerceIn(-0.91f, 0.91f)
                val y = (land.centerY + sin(angle).toFloat() * radial * land.radiusY * wobble)
                    .coerceIn(-0.91f, 0.91f)
                points += Triple(x, y, land.id)
            }
        }

        // Las facciones comienzan en territorios semilla distintos y se expanden por proximidad.
        val seeds = (0 until factionCount).map { faction ->
            (faction * count / factionCount).coerceIn(0, count - 1)
        }
        val result = points.mapIndexed { index, point ->
            val owner = seeds.indices.minByOrNull { faction ->
                val seed = points[seeds[faction]]
                val dx = point.first - seed.first
                val dy = point.second - seed.second
                dx * dx + dy * dy
            } ?: 0
            Territory(index, point.first, point.second, owner, point.third, units = 24f)
        }.toMutableList()

        // Las conexiones terrestres solo se crean dentro de una misma masa de tierra.
        landmasses.forEach { land ->
            val group = result.filter { it.landmassId == land.id }
            group.forEach { territory ->
                val nearest = group.asSequence()
                    .filter { it.id != territory.id }
                    .map { other ->
                        val dx = territory.x - other.x
                        val dy = territory.y - other.y
                        other.id to (dx * dx + dy * dy)
                    }
                    .sortedBy { it.second }
                    .take(min(3, group.size - 1))
                    .map { it.first }
                territory.neighbors.addAll(nearest)
            }

            // Respaldo de conectividad dentro de cada continente/isla.
            val ordered = group.sortedBy { atan2(it.y - land.centerY, it.x - land.centerX) }
            ordered.forEachIndexed { index, territory ->
                if (ordered.size > 1) {
                    val next = ordered[(index + 1) % ordered.size]
                    if (next.id !in territory.neighbors) territory.neighbors += next.id
                    if (territory.id !in next.neighbors) next.neighbors += territory.id
                }
            }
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
        if (source.landmassId != target.landmassId) return AttackResult(false, "Hay agua entre ambos territorios. Necesitas una ruta naval.")
        if (targetId !in source.neighbors) return AttackResult(false, "Solo puedes atacar territorios terrestres conectados.")
        val committed = (source.units * 0.5f).toInt().toFloat()
        if (committed < 1f) return AttackResult(false, "Necesitas más unidades para atacar.")
        playerAttacks++
        source.units -= committed
        val result = resolveBattle(target, source.owner, committed)
        if (result.success) playerSuccessfulAttacks++
        return result
    }

    fun navalAttack(fromId: Int, targetId: Int): AttackResult {
        if (fromId !in territories.indices || targetId !in territories.indices) return AttackResult(false, "Territorio no válido.")
        val source = territories[fromId]; val target = territories[targetId]
        if (source.owner != 0) return AttackResult(false, "El barco debe salir de un territorio tuyo.")
        if (target.owner == 0) return AttackResult(false, "Ese territorio ya es tuyo.")
        if (source.landmassId == target.landmassId) return AttackResult(false, "Selecciona un territorio separado por el océano.")
        val committed = (source.units * 0.60f).toInt().toFloat()
        if (committed < 5f) return AttackResult(false, "Necesitas al menos 9 unidades para organizar el desembarco.")
        source.units -= committed
        val result = resolveBattle(target, source.owner, committed)
        return if (result.success) AttackResult(true, "¡Desembarco exitoso! ${result.message}") else AttackResult(false, "Desembarco rechazado. ${result.message}")
    }
    fun airStrike(targetId: Int): AttackResult {
        if (targetId !in territories.indices) return AttackResult(false, "Territorio no válido.")
        val target = territories[targetId]
        if (target.owner == 0) return AttackResult(false, "El ataque aéreo solo puede alcanzar territorios enemigos.")
        target.units = (target.units * 0.75f).coerceAtLeast(1f)
        return AttackResult(true, "Ataque aéreo: las tropas enemigas se redujeron un 25%.")
    }

    fun airTransport(fromId: Int, targetId: Int): AttackResult {
        if (fromId !in territories.indices || targetId !in territories.indices) return AttackResult(false, "Territorio no válido.")
        if (fromId == targetId) return AttackResult(false, "Elige dos territorios distintos.")
        val source = territories[fromId]
        val target = territories[targetId]
        if (source.owner != 0 || target.owner != 0) return AttackResult(false, "El transporte aéreo solo conecta territorios tuyos.")
        val capacity = (100f - target.units).coerceAtLeast(0f)
        val moved = min(source.units * 0.35f, capacity)
        if (moved < 1f) return AttackResult(false, "No hay capacidad suficiente en el destino o tropas disponibles.")
        source.units -= moved
        target.units += moved
        return AttackResult(true, "Transporte completado: ${moved.toInt()} unidades trasladadas.")
    }

    fun bombard(targetId: Int): AttackResult {
        if (targetId !in territories.indices) return AttackResult(false, "Territorio no válido.")
        val target = territories[targetId]
        if (target.owner == 0) return AttackResult(false, "La bomba solo puede atacar territorios enemigos.")
        target.units = (target.units * 0.55f).coerceAtLeast(1f)
        return AttackResult(true, "Bombardeo: las tropas enemigas se redujeron un 45%.")
    }

    fun activateShield(targetId: Int): AttackResult {
        if (targetId !in territories.indices) return AttackResult(false, "Territorio no válido.")
        val target = territories[targetId]
        if (target.owner != 0) return AttackResult(false, "El escudo solo protege territorios tuyos.")
        if (target.shieldUntilSeconds > elapsedSeconds) return AttackResult(false, "Ese territorio ya está protegido.")
        target.shieldUntilSeconds = elapsedSeconds + 15f
        return AttackResult(true, "Escudo activado durante 15 segundos.")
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
                    if (target.owner == faction || target.landmassId != source.landmassId) continue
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
        val shielded = defender == 0 && target.shieldUntilSeconds > elapsedSeconds
        val effectiveDefense = if (shielded) target.units * 2f else target.units
        if (force > effectiveDefense) {
            val survivors = force - effectiveDefense
            target.owner = attacker
            target.units = survivors.coerceAtLeast(1f)
            target.shieldUntilSeconds = 0f
            return AttackResult(true, "¡Territorio ${target.id + 1} conquistado!")
        }
        target.units = (target.units - if (shielded) force * 0.5f else force).coerceAtLeast(0f)
        return AttackResult(false, "Ataque rechazado. Quedan ${target.units.toInt()} unidades enemigas.")
    }
}
