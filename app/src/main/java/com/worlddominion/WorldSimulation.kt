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

data class FactionCombatStats(val attacks: Int, val conquests: Int, val eliminations: Int)

class WorldSimulation(
    territoryCount: Int = 100,
    val factionCount: Int = 6,
    private val productionPerSecond: Float = 0.8f,
    private val worldSeed: Long = 20261227L
) {
    val landmasses: List<Landmass> = createLandmasses()
    val territories: MutableList<Territory> = createInitialWorld(territoryCount)
    var elapsedSeconds: Float = 0f
        private set

    private val threatMemory = FloatArray(factionCount)
    private val factionAttackCooldown = FloatArray(factionCount)
    private val factionAirStrikeCooldown = FloatArray(factionCount)
    private val factionAirTransportCooldown = FloatArray(factionCount)
    private val factionCombatAttempts = IntArray(factionCount)
    private val factionConquests = IntArray(factionCount)
    private val factionEliminations = IntArray(factionCount)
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
        val random = java.util.Random(worldSeed)
        val baseCount = count / landmasses.size
        val remainder = count % landmasses.size

        landmasses.forEach { land ->
            val amount = baseCount + if (land.id < remainder) 1 else 0
            val phase = random.nextDouble() * 2.0 * PI
            repeat(amount) { localIndex ->
                val angle = localIndex * 2.3999632 + phase
                val radialVariation = 0.78 + random.nextDouble() * 0.12
                val radial = sqrt((localIndex + 0.5) / amount.toDouble()).toFloat() * radialVariation.toFloat()
                val wobble = 1f + 0.08f * sin(localIndex * 1.73 + land.id).toFloat() +
                    (random.nextFloat() - 0.5f) * 0.08f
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
        // Reparte exactamente el mismo número de territorios (diferencia máxima de 1)
        // sin perder la proximidad geográfica de las semillas. Los puntos con una
        // preferencia territorial más clara se asignan primero; si una facción llena
        // su cuota, el punto pasa a la siguiente facción más cercana.
        val quotas = IntArray(factionCount) { count / factionCount }
        repeat(count % factionCount) { quotas[it]++ }
        val distances = points.map { point ->
            seeds.map { seedIndex ->
                val seed = points[seedIndex]
                val dx = point.first - seed.first
                val dy = point.second - seed.second
                dx * dx + dy * dy
            }
        }
        val assignmentOrder = points.indices.sortedWith(
            compareByDescending<Int> { index ->
                val sorted = distances[index].sorted()
                if (sorted.size > 1) sorted[1] - sorted[0] else Float.MAX_VALUE
            }.thenBy { it }
        )
        val remaining = quotas.copyOf()
        val owners = IntArray(count) { -1 }
        assignmentOrder.forEach { territoryIndex ->
            val nearestAvailable = seeds.indices
                .filter { remaining[it] > 0 }
                .minByOrNull { distances[territoryIndex][it] } ?: 0
            owners[territoryIndex] = nearestAvailable
            remaining[nearestAvailable]--
        }
        val result = points.mapIndexed { index, point ->
            Territory(index, point.first, point.second, owners[index], point.third, units = 24f)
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
            factionAirStrikeCooldown[faction] = (factionAirStrikeCooldown[faction] - deltaSeconds).coerceAtLeast(0f)
            factionAirTransportCooldown[faction] = (factionAirTransportCooldown[faction] - deltaSeconds).coerceAtLeast(0f)
            threatMemory[faction] = (threatMemory[faction] - deltaSeconds * 0.035f).coerceAtLeast(0f)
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
        target.shieldUntilSeconds = elapsedSeconds + 12f
        return AttackResult(true, "Escudo activado durante 12 segundos.")
    }

    fun aiTurn(difficulty: String, personalityOffset: Int = 0) {
        val level = difficulty.lowercase()
        val baseThreshold = when (level) {
            "fácil" -> 0.72f
            "normal" -> 0.64f
            "difícil" -> 0.56f
            else -> 0.50f
        }
        val cooldown = when (level) {
            "fácil" -> 3.2f
            "normal" -> 2.3f
            "difícil" -> 1.6f
            else -> 1.1f
        }
        val playerSuccessRate = if (playerAttacks == 0) 0f
            else playerSuccessfulAttacks.toFloat() / playerAttacks.coerceAtLeast(1)

        for (faction in 1 until factionCount) {
            val owned = territories.filter { it.owner == faction }
            if (owned.isEmpty()) continue

            // Presión de eliminación: evita que la IA siga repartiendo ataques
            // cuando un rival ya está cerca de desaparecer. Se recalcula al inicio
            // del turno de cada facción para reflejar conquistas recientes.
            val enemyTerritoryCounts = IntArray(factionCount)
            territories.forEach { enemyTerritoryCounts[it.owner]++ }
            val strongestEnemyTerritoryCount = enemyTerritoryCounts.indices
                .filter { it != 0 && it != faction && enemyTerritoryCounts[it] > 0 }
                .maxOfOrNull { enemyTerritoryCounts[it] } ?: 0
            fun eliminationPressure(targetOwner: Int): Float {
                if (targetOwner == 0) return 0f // No altera la prioridad especial contra el jugador.
                val remaining = enemyTerritoryCounts[targetOwner]
                // La IA empieza a concentrarse antes de que un rival llegue a 10 territorios:
                // cuanto mayor sea la diferencia frente al enemigo más fuerte, mayor la prioridad.
                val attritionBonus = ((strongestEnemyTerritoryCount - remaining).coerceAtLeast(0) * 0.55f)
                    .coerceAtMost(8.0f)
                val finishBonus = when (remaining) {
                    1 -> 5.00f
                    in 2..3 -> 3.50f
                    in 4..6 -> 2.00f
                    in 7..10 -> 0.75f
                    else -> 0f
                }
                return attritionBonus + finishBonus
            }

            // Apoyo aéreo independiente del ataque principal, con enfriamiento propio.
            if (factionAirStrikeCooldown[faction] <= 0f) {
                // Explora solo los vecinos de la facción; evita recorrer el mapa completo
                // y volver a buscar owned.any(...) para cada territorio.
                val adjacentEnemyIds = HashSet<Int>()
                owned.forEach { source ->
                    source.neighbors.forEach { neighborId ->
                        val candidate = territories[neighborId]
                        if (candidate.owner != faction && candidate.units >= 8f) {
                            adjacentEnemyIds.add(neighborId)
                        }
                    }
                }
                val airTarget = adjacentEnemyIds.asSequence()
                    .map { territories[it] }
                    .minByOrNull { target -> target.units - if (target.owner == 0) 4f else 0f }
                if (airTarget != null) {
                    airTarget.units = (airTarget.units * 0.80f).coerceAtLeast(1f)
                    factionAirStrikeCooldown[faction] = 9f
                }
            }

            // Refuerzos aéreos: solo desde una retaguardia y sin vaciar la defensa.
            if (factionAirTransportCooldown[faction] <= 0f) {
                // Ordena las posibles retaguardias una sola vez; para cada frente
                // se toma la primera fuente distinta del destino.
                val transportSources = owned.mapNotNull { sourceCandidate ->
                    if (sourceCandidate.units < 30f) return@mapNotNull null
                    val strongestSourceThreat = sourceCandidate.neighbors
                        .asSequence()
                        .map { territories[it] }
                        .filter { it.owner != faction }
                        .maxOfOrNull { it.units } ?: 0f
                    val sourceReserve = maxOf(12f, strongestSourceThreat * 0.55f)
                    val movable = min(
                        sourceCandidate.units * 0.20f,
                        (sourceCandidate.units - sourceReserve).coerceAtLeast(0f)
                    )
                    if (movable >= 3f) sourceCandidate to movable else null
                }.sortedByDescending { it.second }

                var transportSource: Territory? = null
                var transportTarget: Territory? = null
                var transportAmount = 0f
                var transportPriority = Float.NEGATIVE_INFINITY

                for (targetCandidate in owned) {
                    if (targetCandidate.units >= 45f) continue
                    val strongestTargetThreat = targetCandidate.neighbors
                        .asSequence()
                        .map { territories[it] }
                        .filter { it.owner != faction }
                        .maxOfOrNull { it.units } ?: continue
                    val sourceOption = transportSources.firstOrNull { it.first.id != targetCandidate.id }
                        ?: continue
                    val capacity = (70f - targetCandidate.units).coerceAtLeast(0f)
                    val amount = min(sourceOption.second, capacity)
                    if (amount < 3f) continue
                    val priority = strongestTargetThreat - targetCandidate.units
                    if (priority > transportPriority) {
                        transportPriority = priority
                        transportSource = sourceOption.first
                        transportTarget = targetCandidate
                        transportAmount = amount
                    }
                }

                val from = transportSource
                val to = transportTarget
                if (from != null && to != null) {
                    from.units -= transportAmount
                    to.units = (to.units + transportAmount).coerceAtMost(100f)
                    factionAirTransportCooldown[faction] = 12f
                }
            }

            // El enfriamiento de ataque terrestre no bloquea el apoyo aéreo.
            if (factionAttackCooldown[faction] > 0f) continue

            // Personalidades deterministas: cada facción conserva un estilo reconocible.
            val personality = Math.floorMod(faction + personalityOffset, 3) // 0 expansionista, 1 defensiva, 2 oportunista
            val personalityThreshold = when (personality) {
                0 -> -0.08f
                1 -> 0.06f
                else -> -0.02f
            }
            val caution = (threatMemory[faction] * 0.035f).coerceAtMost(0.28f)
            val attackThreshold = (baseThreshold + personalityThreshold + caution).coerceAtLeast(0.55f)

            var bestSource: Territory? = null
            var bestTarget: Territory? = null
            var bestForce = 0f
            var bestScore = Float.NEGATIVE_INFINITY

            for (source in owned) {
                if (source.units < 16f) continue
                val hostileNeighbors = source.neighbors.map { territories[it] }
                    .filter { it.owner != faction }
                if (hostileNeighbors.isEmpty()) continue

                val strongestNeighbor = hostileNeighbors.maxOfOrNull { it.units } ?: 0f
                val playerAdjacent = hostileNeighbors.any { it.owner == 0 }
                val personalityReserve = when (personality) {
                    0 -> 0.26f
                    1 -> 0.60f
                    else -> 0.42f
                }
                val baseReserve = if (playerAdjacent) {
                    maxOf(9f, strongestNeighbor * 0.62f)
                } else {
                    maxOf(6f, strongestNeighbor * 0.38f)
                }
                val reserve = baseReserve + source.units * personalityReserve * 0.10f + threatMemory[faction] * 0.45f
                val available = (source.units - reserve).coerceAtLeast(0f)
                val commitment = when (personality) {
                    0 -> 0.56f
                    1 -> 0.50f
                    else -> 0.50f
                }
                val force = min(source.units * commitment, available)
                if (force < 5f) continue

                for (target in hostileNeighbors) {
                    val defense = target.units.coerceAtLeast(1f)
                    val ratio = force / defense
                    val targetNeighbors = target.neighbors.map { territories[it] }
                    val targetHasWeakBorder = targetNeighbors.any {
                        it.owner != target.owner && it.units < defense
                    }
                    val targetIsPlayer = target.owner == 0
                    val targetIsContested = targetNeighbors.count { it.owner != target.owner } >= 2
                    val targetIsWeak = defense <= 18f
                    val targetHasFriendlySupport = targetNeighbors.any { it.owner == faction }
                    val playerPressure = if (targetIsPlayer) 0.42f + playerSuccessRate * 0.12f else 0f

                    val personalityBonus = when (personality) {
                        // Busca expandirse y acepta objetivos algo más difíciles.
                        0 -> (if (targetHasFriendlySupport) 0.32f else 0.07f) +
                            (if (targetIsWeak) 0.14f else 0f)
                        // Prefiere neutralizar amenazas cercanas al jugador y no sobreextenderse.
                        1 -> (if (targetIsPlayer) 0.18f else 0f) +
                            (if (playerAdjacent) 0.06f else 0f)
                        // Aprovecha territorios debilitados o frentes con varios contendientes.
                        else -> (if (targetIsContested) 0.52f else 0f) +
                            (if (targetHasWeakBorder) 0.36f else 0f) +
                            (if (targetIsWeak) 0.20f else 0f)
                    }
                    val overextensionPenalty = if (personality == 1) {
                        if (hostileNeighbors.size >= 3) 0.14f else 0f
                    } else 0f

                    val score = ratio * 2.0f +
                        (1f / (defense + 4f)) * 7f +
                        playerPressure +
                        personalityBonus +
                        eliminationPressure(target.owner) -
                        overextensionPenalty -
                        caution

                    // Permite desgaste: una fuerza menor puede atacar si supera el umbral táctico.
                    // resolveBattle reduce la defensa cuando el ataque no conquista.
                    if (ratio >= attackThreshold && score > bestScore) {
                        bestScore = score
                        bestSource = source
                        bestTarget = target
                        bestForce = force
                    }
                }
            }

            // Si no existe una oportunidad terrestre, la facción evalúa un desembarco.
            // El transporte naval compromete como máximo el 60% de la fuerza disponible.
            if (bestSource == null) {
                // Evalúa el territorio más débil de cada facción enemiga, no solo
                // uno por masa terrestre. Así ninguna facción queda fuera de los
                // objetivos navales por compartir continente con un rival más débil.
                val weakestEnemyByFaction = territories.asSequence()
                    .filter { it.owner != faction }
                    .groupBy { it.owner }
                    .mapValues { (_, candidates) -> candidates.minByOrNull { it.units }!! }
                val enemyTerritories = weakestEnemyByFaction.values
                var navalSource: Territory? = null
                var navalTarget: Territory? = null
                var navalForce = 0f
                var navalScore = Float.NEGATIVE_INFINITY

                for (sourceCandidate in owned) {
                    if (sourceCandidate.units < 16f) continue
                    val hostileNeighbors = sourceCandidate.neighbors
                        .map { territories[it] }
                        .filter { it.owner != faction }
                    val strongestNeighbor = hostileNeighbors.maxOfOrNull { it.units } ?: 0f
                    val playerAdjacent = hostileNeighbors.any { it.owner == 0 }
                    val reserveBase = if (playerAdjacent) {
                        maxOf(9f, strongestNeighbor * 0.62f)
                    } else {
                        maxOf(6f, strongestNeighbor * 0.38f)
                    }
                    val reserve = reserveBase +
                        sourceCandidate.units * personalityReserveFactor(personality) * 0.10f +
                        threatMemory[faction] * 0.45f
                    val available = (sourceCandidate.units - reserve).coerceAtLeast(0f)
                    val force = min(sourceCandidate.units * 0.60f, available)
                    if (force < 5f) continue

                    for (targetCandidate in enemyTerritories) {
                        if (targetCandidate.landmassId == sourceCandidate.landmassId) continue
                        val defense = targetCandidate.units.coerceAtLeast(1f)
                        val ratio = force / defense
                        if (ratio < attackThreshold) continue
                        val targetIsPlayer = targetCandidate.owner == 0
                        val score = ratio * 1.7f +
                            (1f / (defense + 4f)) * 7f +
                            (if (targetIsPlayer) 0.32f + playerSuccessRate * 0.08f else 0f) +
                            eliminationPressure(targetCandidate.owner) -
                            caution - 0.20f // El cruce marítimo implica un riesgo adicional.
                        if (score > navalScore) {
                            navalScore = score
                            navalSource = sourceCandidate
                            navalTarget = targetCandidate
                            navalForce = force
                        }
                    }
                }

                val embarkationSource = navalSource
                val landingTarget = navalTarget
                if (embarkationSource != null && landingTarget != null) {
                    embarkationSource.units -= navalForce
                    resolveBattle(landingTarget, faction, navalForce)
                    factionAttackCooldown[faction] = cooldown
                    threatMemory[faction] = (threatMemory[faction] * 0.72f).coerceAtLeast(0f)
                    continue
                }
            }

            val source = bestSource ?: continue
            val target = bestTarget ?: continue
            source.units -= bestForce
            resolveBattle(target, faction, bestForce)
            factionAttackCooldown[faction] = cooldown
            threatMemory[faction] = (threatMemory[faction] * 0.72f).coerceAtLeast(0f)
        }
    }

    fun factionCombatStats(factionId: Int): FactionCombatStats {
        require(factionId in 0 until factionCount)
        return FactionCombatStats(factionCombatAttempts[factionId], factionConquests[factionId], factionEliminations[factionId])
    }

    private fun personalityReserveFactor(personality: Int): Float = when (personality) {
        0 -> 0.26f
        1 -> 0.60f
        else -> 0.42f
    }

    private fun resolveBattle(target: Territory, attacker: Int, force: Float): AttackResult {
        val defender = target.owner
        if (attacker in factionCombatAttempts.indices && defender != attacker) factionCombatAttempts[attacker]++
        if (defender != attacker && defender in threatMemory.indices) {
            threatMemory[defender] = (threatMemory[defender] + if (attacker == 0) 1.5f else 0.6f).coerceAtMost(10f)
        }
        val shielded = defender == 0 && target.shieldUntilSeconds > elapsedSeconds
        val effectiveDefense = if (shielded) target.units * 1.6f else target.units
        if (force > effectiveDefense) {
            val survivors = force - effectiveDefense
            if (attacker in factionConquests.indices && defender != attacker) factionConquests[attacker]++
            if (attacker in factionEliminations.indices && defender != attacker && territories.count { it.owner == defender } == 1) {
                factionEliminations[attacker]++
            }
            target.owner = attacker
            target.units = survivors.coerceAtLeast(1f)
            target.shieldUntilSeconds = 0f
            return AttackResult(true, "¡Territorio ${target.id + 1} conquistado!")
        }
        target.units = (target.units - if (shielded) force * 0.65f else force).coerceAtLeast(0f)
        return AttackResult(false, "Ataque rechazado. Quedan ${target.units.toInt()} unidades enemigas.")
    }
}
