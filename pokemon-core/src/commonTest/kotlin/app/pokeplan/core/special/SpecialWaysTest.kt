package app.pokeplan.core.special

import app.pokeplan.core.dex.Dex
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SpecialWaysTest {
    @Test
    fun everySpecialSpeciesHasExactlyOneWay() {
        val listed = SpecialWays.table.values.flatten()
        assertEquals(listed.size, listed.toSet().size, "a species is in two ways")
        assertEquals(Dex.species.filter { it.isSpecial }.map { it.id }.toSet(), listed.toSet())
    }

    @Test
    fun everySetMemberCanBeMet() {
        SpecialWays.sets.flatMap { it.members }.filter { Dex.species(it).isSpecial }.forEach { assertTrue(SpecialWays.wayOf(it) != null, Dex.species(it).name) }
    }

    @Test
    fun theFourteenthMeetingIsAlwaysShiny() {
        assertTrue(SpecialMeetings.shinyChance(0) < 0.03)
        assertEquals(1.0, SpecialMeetings.shinyChance(13))
    }

    @Test
    fun aWorldLegendStartsAtOnePercentAndTheFiftiethMeetingIsAlwaysShiny() {
        assertEquals(0.01, SpecialMeetings.worldShinyChance(0))
        assertEquals(0.49, SpecialMeetings.worldShinyChance(48))
        assertEquals(1.0, SpecialMeetings.worldShinyChance(49))
    }

    @Test
    fun anOfferIsNeverEmpty() {
        for (way in SpecialWays.table.values) assertTrue(SpecialMeetings.offer(emptyList(), way, SpecialWays.CHOICES, Random(1)).isNotEmpty())
    }
}
