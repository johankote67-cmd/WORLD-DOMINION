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

}
