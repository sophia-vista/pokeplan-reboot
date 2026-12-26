package app.pokeplan.core.dex

import kotlin.test.Test
import kotlin.test.assertEquals

class TypeChartTest {
    @Test
    fun aDualTypeMultipliesBothAsInRescueTeam() {
        assertEquals(1.5, TypeChart.multiplier(PokemonType.WATER, listOf(PokemonType.FIRE)))
        assertEquals(2.25, TypeChart.multiplier(PokemonType.WATER, listOf(PokemonType.ROCK, PokemonType.GROUND)))
        assertEquals(0.5, TypeChart.multiplier(PokemonType.NORMAL, listOf(PokemonType.GHOST)))
        assertEquals(1.0, TypeChart.multiplier(PokemonType.FIRE, listOf(PokemonType.NORMAL)))
    }

    @Test
    fun everyPairHasAnAnswer() {
        var strong = 0
        for (move in PokemonType.entries) for (defender in PokemonType.entries) if (TypeChart.against(move, defender) == Effectiveness.SUPER) strong++
        assertEquals(51, strong)
    }
}
