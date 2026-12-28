package com.worlddominion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldSimulationAiTest {

    private fun createDuel(sourceUnits: Float, targetUnits: Float): Triple<WorldSimulation, Territory, Territory> {
        val simulation = WorldSimulation(territoryCount = 14, factionCount = 3)
        simulation.territories.forEach {
            it.owner = 0
            it.units = 20f
            it.neighbors.clear()
        }

        val source = simulation.territories[0].apply {
            owner = 1
            units = sourceUnits
        }
        val target = simulation.territories[1].apply {
            owner = 0
            units = targetUnits
        }
        source.neighbors += target.id
        target.neighbors += source.id
        return Triple(simulation, source, target)
    }

    @Test
    fun expertAiCapturesWeakAdjacentTerritoryWhenItHasEnoughForce() {
        val (simulation, source, target) = createDuel(sourceUnits = 50f, targetUnits = 5f)

        simulation.aiTurn("Experta")

        assertEquals(1, target.owner)
        assertTrue(source.units < 50f)
        assertTrue(target.units >= 1f)
    }

    @Test
    fun aiAirSupportRemainsAvailableDuringGroundAttackCooldown() {
        val (simulation, source, firstTarget) = createDuel(sourceUnits = 50f, targetUnits = 5f)

        // Primer turno: conquista terrestre, pero no consume el enfriamiento aéreo
        // porque el objetivo inicial está por debajo del umbral de apoyo aéreo.
        simulation.aiTurn("Experta")
        assertEquals(1, firstTarget.owner)

        val secondTarget = simulation.territories[2].apply {
            owner = 0
            units = 40f
            neighbors.clear()
        }
        source.neighbors += secondTarget.id
        secondTarget.neighbors += source.id

        // El ataque terrestre sigue en enfriamiento; el apoyo aéreo debe funcionar.
        simulation.aiTurn("Experta")

        assertEquals(0, secondTarget.owner)
        assertEquals(32f, secondTarget.units, 0.001f)
    }

    @Test
    fun aiKeepsItsReserveWhenAvailableForceIsInsufficient() {
        val (simulation, source, target) = createDuel(sourceUnits = 30f, targetUnits = 40f)

        simulation.aiTurn("Experta")

        assertEquals(0, target.owner)
        assertEquals(30f, source.units, 0.001f)
    }

    @Test
    fun attackCooldownPreventsRepeatedImmediateAttacks() {
        val (simulation, source, target) = createDuel(sourceUnits = 50f, targetUnits = 5f)

        simulation.aiTurn("Experta")
        val unitsAfterFirstTurn = source.units
        val ownerAfterFirstTurn = target.owner

        simulation.aiTurn("Experta")

        assertEquals(1, ownerAfterFirstTurn)
        assertEquals(unitsAfterFirstTurn, source.units, 0.001f)
    }
    @Test
    fun aiCanLaunchNavalInvasionAcrossLandmasses() {
        val simulation = WorldSimulation(territoryCount = 21, factionCount = 3)
        simulation.territories.forEach {
            it.owner = 0
            it.units = 20f
            it.neighbors.clear()
        }

        val source = simulation.territories.first().apply {
            owner = 1
            units = 50f
        }
        val target = simulation.territories.first { it.landmassId != source.landmassId }.apply {
            owner = 0
            units = 5f
        }

        simulation.aiTurn("Experta")

        assertEquals(1, target.owner)
        assertTrue(source.units < 50f)
    }

    @Test
    fun aiAirStrikeReducesAdjacentEnemyUnitsByTwentyPercent() {
        val (simulation, source, target) = createDuel(sourceUnits = 10f, targetUnits = 40f)

        simulation.aiTurn("Experta")

        assertEquals(0, target.owner)
        assertEquals(32f, target.units, 0.001f)
        assertEquals(10f, source.units, 0.001f)
    }

    @Test
    fun aiAirTransportMovesLimitedReinforcementsWithoutEmptyingSource() {
        val simulation = WorldSimulation(territoryCount = 21, factionCount = 3)
        simulation.territories.forEach {
            it.owner = 0
            it.units = 100f
            it.neighbors.clear()
        }
        val source = simulation.territories[0].apply {
            owner = 1
            units = 60f
        }
        val target = simulation.territories[1].apply {
            owner = 1
            units = 20f
        }
        val enemy = simulation.territories[2].apply {
            owner = 0
            units = 100f
        }
        target.neighbors += enemy.id
        enemy.neighbors += target.id

        simulation.aiTurn("Experta")

        assertEquals(48f, source.units, 0.001f)
        assertEquals(32f, target.units, 0.001f)
        assertTrue(source.units >= 12f)
        assertTrue(target.units <= 70f)
    }

    @Test
    fun shieldLastsTwelveSecondsAndCannotBeRefreshedWhileActive() {
        val simulation = WorldSimulation(territoryCount = 14, factionCount = 3)
        val protectedTerritory = simulation.territories[0].apply { owner = 0 }

        val firstActivation = simulation.activateShield(protectedTerritory.id)
        assertTrue(firstActivation.success)
        assertEquals(12f, protectedTerritory.shieldUntilSeconds, 0.001f)

        val secondActivation = simulation.activateShield(protectedTerritory.id)
        assertTrue(!secondActivation.success)

        simulation.advance(12.1f)
        val afterExpiration = simulation.activateShield(protectedTerritory.id)
        assertTrue(afterExpiration.success)
        assertEquals(24.1f, protectedTerritory.shieldUntilSeconds, 0.01f)
    }

    @Test
    fun supportedMapSizesRemainValidWithTwentyFactions() {
        listOf(200, 500, 1_000).forEach { territoryCount ->
            val simulation = WorldSimulation(
                territoryCount = territoryCount,
                factionCount = 20
            )

            assertEquals(territoryCount, simulation.territories.size)
            assertEquals(7, simulation.landmasses.size)
            assertTrue(simulation.territories.all { it.owner in 0 until 20 })
            assertTrue(simulation.territories.all { it.neighbors.isNotEmpty() })

            simulation.advance(1f)
            simulation.aiTurn("Normal")

            assertTrue(simulation.territories.all { it.units.isFinite() })
            assertTrue(simulation.territories.all { it.units in 0f..100f })
            assertTrue(simulation.territories.all { territory ->
                territory.neighbors.all { neighborId ->
                    neighborId in simulation.territories.indices &&
                        simulation.territories[neighborId].landmassId == territory.landmassId
                }
            })
        }
    }

    @Test
    fun initialTerritoryDistributionIsBalancedForSupportedMapSizes() {
        listOf(200, 500, 1_000).forEach { territoryCount ->
            val simulation = WorldSimulation(
                territoryCount = territoryCount,
                factionCount = 20
            )
            val counts = IntArray(20)
            simulation.territories.forEach { counts[it.owner]++ }

            assertTrue(counts.all { it > 0 })
            assertTrue(counts.maxOrNull()!! - counts.minOrNull()!! <= 1)
        }
    }

    @Test
    fun maximumFactionCountIsTwentyAndInvalidCountsAreRejected() {
        val simulation = WorldSimulation(territoryCount = 200, factionCount = 20)
        assertEquals(20, simulation.factionCount)

        val invalidLow = runCatching {
            WorldSimulation(territoryCount = 200, factionCount = 1)
        }
        val invalidHigh = runCatching {
            WorldSimulation(territoryCount = 200, factionCount = 21)
        }

        assertTrue(invalidLow.isFailure)
        assertTrue(invalidHigh.isFailure)
    }

}