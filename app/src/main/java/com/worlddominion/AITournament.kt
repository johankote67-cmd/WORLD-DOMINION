package com.worlddominion

/**
 * Herramienta determinista de balance. No forma parte del bucle de juego ni de la UI.
 *
 * La facción 0 se reserva como rival pasivo (representa al jugador); las facciones
 * 1..N-1 ejecutan la IA real. Las semillas cambian de forma reproducible qué perfil
 * ocupa cada zona inicial para reducir el sesgo de posición.
 */
data class AITournamentConfig(
    val territoryCount: Int = 200,
    val factionCount: Int = 20,
    val difficulty: String = "Normal",
    val turns: Int = 90,
    val rotations: Int = 3,
    val seed: Long = 20261227L
) {
    init {
        require(factionCount in 3..20) { "El torneo necesita entre 3 y 20 facciones." }
        require(territoryCount >= factionCount)
        require(turns > 0)
        require(rotations > 0)
        require(difficulty in setOf("Fácil", "Normal", "Difícil", "Experta"))
    }
}

data class AIFactionTournamentResult(
    val rotation: Int,
    val factionId: Int,
    val profile: String,
    val initialTerritories: Int,
    val territories: Int,
    val units: Float,
    val alive: Boolean,
    val attacks: Int,
    val conquests: Int,
    val eliminations: Int
)

data class AIProfileTournamentSummary(
    val profile: String,
    val factionSamples: Int,
    val averageTerritories: Double,
    val averageUnits: Double,
    val survivalRate: Double,
    val firstPlaceFinishes: Int,
    val averageAttacks: Double,
    val averageConquests: Double,
    val totalEliminations: Int
)

data class AITournamentReport(
    val config: AITournamentConfig,
    val factionResults: List<AIFactionTournamentResult>,
    val profileSummaries: List<AIProfileTournamentSummary>,
    val passivePlayerAverageTerritories: Double
) {
    val leadingProfile: String?
        get() = profileSummaries.maxByOrNull { it.averageTerritories }?.profile
}

object AITournament {
    private val profileNames = mapOf(
        0 to "Expansionista",
        1 to "Defensiva",
        2 to "Oportunista"
    )

    fun run(config: AITournamentConfig = AITournamentConfig()): AITournamentReport {
        val results = mutableListOf<AIFactionTournamentResult>()
        var passivePlayerTerritories = 0L
        val firstPlaceByRotation = mutableMapOf<Int, Set<Int>>()

        repeat(config.rotations) { rotation ->
            val simulation = WorldSimulation(config.territoryCount, config.factionCount, worldSeed = config.seed + rotation)
            val aiCount = config.factionCount - 1

            // Mantiene la facción 0 pasiva y usa una permutación reproducible
            // de las etiquetas IA para variar qué perfil ocupa cada zona inicial.
            val factionPermutation = (1..aiCount).shuffled(java.util.Random(config.seed + rotation))
            simulation.territories.forEach { territory ->
                if (territory.owner != 0) {
                    territory.owner = factionPermutation[territory.owner - 1]
                }
            }
            val initialCounts = IntArray(config.factionCount)
            simulation.territories.forEach { territory -> initialCounts[territory.owner]++ }

            repeat(config.turns) {
                simulation.advance(1f)
                simulation.aiTurn(config.difficulty, personalityOffset = rotation)
            }

            val counts = IntArray(config.factionCount)
            val units = FloatArray(config.factionCount)
            simulation.territories.forEach { territory ->
                counts[territory.owner]++
                units[territory.owner] += territory.units
            }
            passivePlayerTerritories += counts[0]

            val rotationResults = (1 until config.factionCount).map { faction ->
                // Rota el perfil adicional entre expansionista, defensiva y oportunista.
                // Con 19 IA y 15 rotaciones, cada perfil acumula exactamente 95 muestras.
                val profileIndex = (faction + rotation) % profileNames.size
                AIFactionTournamentResult(
                    rotation = rotation,
                    factionId = faction,
                    profile = profileNames[profileIndex] ?: "Desconocido",
                    initialTerritories = initialCounts[faction],
                    territories = counts[faction],
                    units = units[faction],
                    alive = counts[faction] > 0,
                    attacks = simulation.factionCombatStats(faction).attacks,
                    conquests = simulation.factionCombatStats(faction).conquests,
                    eliminations = simulation.factionCombatStats(faction).eliminations
                )
            }
            val topTerritories = rotationResults.maxOfOrNull { it.territories }
            val winnerIds = if (topTerritories == null) emptySet() else {
                rotationResults.filter { it.territories == topTerritories }.map { it.factionId }.toSet()
            }
            results += rotationResults
            // Todos los empatados reciben un primer puesto; no se favorece al ID menor.
            firstPlaceByRotation[rotation] = winnerIds
        }

        val summaries = profileNames.values.map { profile ->
            val sample = results.filter { it.profile == profile }
            val wins = sample.count { result ->
                result.factionId in firstPlaceByRotation[result.rotation].orEmpty()
            }
            AIProfileTournamentSummary(
                profile = profile,
                factionSamples = sample.size,
                averageTerritories = sample.map { it.territories.toDouble() }.average().takeIf { it.isFinite() } ?: 0.0,
                averageUnits = sample.map { it.units.toDouble() }.average().takeIf { it.isFinite() } ?: 0.0,
                survivalRate = if (sample.isEmpty()) 0.0 else sample.count { it.alive }.toDouble() / sample.size,
                firstPlaceFinishes = wins,
                averageAttacks = sample.map { it.attacks.toDouble() }.average().takeIf { it.isFinite() } ?: 0.0,
                averageConquests = sample.map { it.conquests.toDouble() }.average().takeIf { it.isFinite() } ?: 0.0,
                totalEliminations = sample.sumOf { it.eliminations }
            )
        }

        return AITournamentReport(
            config = config,
            factionResults = results,
            profileSummaries = summaries,
            passivePlayerAverageTerritories = passivePlayerTerritories.toDouble() / config.rotations
        )
    }
}
