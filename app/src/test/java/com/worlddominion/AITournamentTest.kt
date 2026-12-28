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

        val expansionist = report.profileSummaries.first { it.profile == "Expansionista" }
        assertEquals(0, expansionist.factionSamples)
        assertEquals(0.0, expansionist.averageTerritories, 0.0)
        assertEquals(0.0, expansionist.survivalRate, 0.0)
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
