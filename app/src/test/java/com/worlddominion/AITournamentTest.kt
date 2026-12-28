package com.worlddominion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AITournamentTest {
    @Test
    fun worldSeedChangesMapGeometryAndRemainsDeterministic() {
        val first = WorldSimulation(200, 10, worldSeed = 101L)
        val repeat = WorldSimulation(200, 10, worldSeed = 101L)
        val different = WorldSimulation(200, 10, worldSeed = 202L)

        assertEquals(first.territories.map { it.x to it.y }, repeat.territories.map { it.x to it.y })
        assertTrue(first.territories.map { it.x to it.y } != different.territories.map { it.x to it.y })
        assertEquals(first.territories.map { it.landmassId }, different.territories.map { it.landmassId })
    }

    @Test
    fun tournamentIsDeterministicAndReportsAllThreeProfiles() {
        val config = AITournamentConfig(
            territoryCount = 200,
            factionCount = 10,
            difficulty = "Normal",
            turns = 25,
            rotations = 3
        )

        val first = AITournament.run(config)
        val second = AITournament.run(config)

        assertEquals(27, first.factionResults.size)
        assertEquals(3, first.profileSummaries.size)
        assertEquals(
            first.profileSummaries.map { it.profile to it.averageTerritories },
            second.profileSummaries.map { it.profile to it.averageTerritories }
        )
        assertTrue(first.profileSummaries.all { it.factionSamples > 0 })
        assertTrue(first.profileSummaries.all { it.survivalRate in 0.0..1.0 })
        assertTrue(first.factionResults.all { it.territories >= 0 && it.units.isFinite() })
        assertTrue(first.factionResults.all { it.attacks >= it.conquests && it.conquests >= 0 && it.eliminations >= 0 })
        assertTrue(first.profileSummaries.all { it.averageAttacks >= it.averageConquests })
        assertTrue(first.passivePlayerAverageTerritories >= 0.0)
    }

    @Test
    fun tournamentHandlesConfigurationsWithoutEveryProfile() {
        val report = AITournament.run(
            AITournamentConfig(
                territoryCount = 30,
                factionCount = 3,
                difficulty = "Fácil",
                turns = 1,
                rotations = 1
            )
        )

        // Con dos facciones IA y una rotación, los perfiles asignados son
        // Defensiva y Oportunista; Expansionista no participa en esta configuración.
        val expansionist = report.profileSummaries.first { it.profile == "Expansionista" }
        assertEquals(0, expansionist.factionSamples)
        assertEquals(0.0, expansionist.averageTerritories, 0.0)
        assertEquals(0.0, expansionist.survivalRate, 0.0)
    }

    @Test
    fun generatesComparable90And180TurnTournamentReports() {
        val territoryCounts = listOf(500, 1000)
        val difficulties = listOf("Fácil", "Normal", "Difícil", "Experta")
        val turnDurations = listOf(90, 180)
        val outputDirectory = java.io.File("build/reports/ai-tournament")
        check(outputDirectory.mkdirs() || outputDirectory.isDirectory)

        turnDurations.forEach { turns ->
            val reports = territoryCounts.flatMap { territoryCount ->
                difficulties.map { difficulty ->
                    AITournament.run(
                        AITournamentConfig(
                            territoryCount = territoryCount,
                            factionCount = 20,
                            difficulty = difficulty,
                            turns = turns,
                            rotations = 15,
                            seed = 20261227L
                        )
                    )
                }
            }
            val fileName = if (turns == 90) "ai-tournament-report.csv"
                else "ai-tournament-180-turn-report.csv"
            val output = java.io.File(outputDirectory, fileName)
            val csv = buildString {
                appendLine("section,map_size,difficulty,metric,value")
                reports.forEach { report ->
                    val mapSize = report.config.territoryCount
                    appendLine("config,$mapSize,${report.config.difficulty},factions,${report.config.factionCount}")
                    appendLine("config,$mapSize,${report.config.difficulty},turns,${report.config.turns}")
                    appendLine("config,$mapSize,${report.config.difficulty},rotations,${report.config.rotations}")
                    appendLine("config,$mapSize,${report.config.difficulty},base_seed,${report.config.seed}")
                    appendLine("config,$mapSize,${report.config.difficulty},passive_player_average_territories,${report.passivePlayerAverageTerritories}")
                    report.profileSummaries.forEach { summary ->
                        appendLine("profile,$mapSize,${report.config.difficulty},${summary.profile}_samples,${summary.factionSamples}")
                        appendLine("profile,$mapSize,${report.config.difficulty},${summary.profile}_average_territories,${summary.averageTerritories}")
                        appendLine("profile,$mapSize,${report.config.difficulty},${summary.profile}_average_units,${summary.averageUnits}")
                        appendLine("profile,$mapSize,${report.config.difficulty},${summary.profile}_survival_rate,${summary.survivalRate}")
                        appendLine("profile,$mapSize,${report.config.difficulty},${summary.profile}_first_place_finishes,${summary.firstPlaceFinishes}")
                        appendLine("profile,$mapSize,${report.config.difficulty},${summary.profile}_average_attacks,${summary.averageAttacks}")
                        appendLine("profile,$mapSize,${report.config.difficulty},${summary.profile}_average_conquests,${summary.averageConquests}")
                        appendLine("profile,$mapSize,${report.config.difficulty},${summary.profile}_total_eliminations,${summary.totalEliminations}")
                    }
                    report.factionResults.forEach { result ->
                        appendLine("faction,$mapSize,${report.config.difficulty},rotation_${result.rotation}_map_seed_${report.config.seed + result.rotation}_faction_${result.factionId},${result.profile}:${result.initialTerritories}:${result.territories}:${result.units}:${result.alive}:${result.attacks}:${result.conquests}:${result.eliminations}")
                    }
                }
            }
            output.writeText(csv, Charsets.UTF_8)
            assertTrue(output.isFile && output.length() > 0)
            assertEquals(8, reports.size)
            assertTrue(reports.all { report -> report.factionResults.size == 285 })
            assertTrue(reports.all { report -> report.profileSummaries.all { it.factionSamples == 95 } })
            assertEquals(setOf(500, 1000), reports.map { it.config.territoryCount }.toSet())
            assertEquals(difficulties.toSet(), reports.map { it.config.difficulty }.toSet())
            assertTrue(reports.all { it.config.turns == turns })
        }
    }

    @Test
    fun tournamentBalancesProfileSamplesAcrossRotations() {
        val report = AITournament.run(
            AITournamentConfig(
                territoryCount = 20,
                factionCount = 20,
                difficulty = "Fácil",
                turns = 1,
                rotations = 15,
                seed = 20261227L
            )
        )

        assertEquals(285, report.factionResults.size)
        assertTrue(report.profileSummaries.all { it.factionSamples == 95 })
    }


    @Test
    fun tournamentProfileLabelsMatchExecutedFactionPersonalities() {
        val report = AITournament.run(
            AITournamentConfig(
                territoryCount = 60,
                factionCount = 7,
                difficulty = "Normal",
                turns = 2,
                rotations = 3,
                seed = 77L
            )
        )
        val expected = mapOf(0 to "Expansionista", 1 to "Defensiva", 2 to "Oportunista")
        report.factionResults.forEach { result ->
            assertEquals(expected[(result.factionId + result.rotation) % 3], result.profile)
        }
    }

    @Test
    fun tournamentRejectsInvalidConfigurations() {
        assertTrue(runCatching {
            AITournamentConfig(factionCount = 2)
        }.isFailure)
        assertTrue(runCatching {
            AITournamentConfig(turns = 0)
        }.isFailure)
    }
}
