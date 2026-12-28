package com.worlddominion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AITournamentTest {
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

        val opportunist = report.profileSummaries.first { it.profile == "Oportunista" }
        assertEquals(0, opportunist.factionSamples)
        assertEquals(0.0, opportunist.averageTerritories, 0.0)
        assertEquals(0.0, opportunist.survivalRate, 0.0)
    }

    @Test
    fun generatesDownloadableBalanceReportForFullFactionCount() {
        val config = AITournamentConfig(
            territoryCount = 200,
            factionCount = 20,
            difficulty = "Normal",
            turns = 90,
            rotations = 15,
            seed = 20261227L
        )
        val report = AITournament.run(config)
        val outputDirectory = java.io.File("build/reports/ai-tournament")
        check(outputDirectory.mkdirs() || outputDirectory.isDirectory)
        val output = java.io.File(outputDirectory, "ai-tournament-report.csv")
        val csv = buildString {
            appendLine("section,metric,value")
            appendLine("config,territories,${config.territoryCount}")
            appendLine("config,factions,${config.factionCount}")
            appendLine("config,difficulty,${config.difficulty}")
            appendLine("config,turns,${config.turns}")
            appendLine("config,rotations,${config.rotations}")
            appendLine("config,seed,${config.seed}")
            appendLine("config,passive_player_average_territories,${report.passivePlayerAverageTerritories}")
            appendLine()
            appendLine("profile,samples,average_territories,average_units,survival_rate,first_place_finishes")
            report.profileSummaries.forEach { summary ->
                appendLine("${summary.profile},${summary.factionSamples},${summary.averageTerritories},${summary.averageUnits},${summary.survivalRate},${summary.firstPlaceFinishes}")
            }
            appendLine()
            appendLine("rotation,faction_id,profile,territories,units,alive")
            report.factionResults.forEach { result ->
                appendLine("${result.rotation},${result.factionId},${result.profile},${result.territories},${result.units},${result.alive}")
            }
        }
        output.writeText(csv, Charsets.UTF_8)
        assertTrue(output.isFile && output.length() > 0)
        assertEquals(285, report.factionResults.size)
        assertEquals(3, report.profileSummaries.size)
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
    fun tournamentRejectsInvalidConfigurations() {
        assertTrue(runCatching {
            AITournamentConfig(factionCount = 2)
        }.isFailure)
        assertTrue(runCatching {
            AITournamentConfig(turns = 0)
        }.isFailure)
    }
}
