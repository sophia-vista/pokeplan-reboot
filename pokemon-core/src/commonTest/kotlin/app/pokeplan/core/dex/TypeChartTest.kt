package app.pokeplan.core.dex

import kotlin.test.Test
import kotlin.test.assertEquals

class TypeChartTest {
    @Test
    fun aDualTypeMultipliesBothInEveryGame() {
        TypeStrength.entries.forEach { game ->
            assertEquals(game.superEffective * game.superEffective, game.of(PokemonType.WATER, listOf(PokemonType.ROCK, PokemonType.GROUND)), game.name)
            assertEquals(game.superEffective * game.notVery, game.of(PokemonType.WATER, listOf(PokemonType.ROCK, PokemonType.GRASS)), game.name)
            assertEquals(1.0, game.of(PokemonType.FIRE, listOf(PokemonType.NORMAL)), game.name)
        }
    }

    @Test
    fun eachGameKeepsItsOwnStrength() {
        fun row(game: TypeStrength) = listOf(PokemonType.FIRE, PokemonType.GRASS).map { game.of(PokemonType.WATER, listOf(it)) } + game.of(PokemonType.NORMAL, listOf(PokemonType.GHOST))
        assertEquals(listOf(1.5, 0.9, 0.5), row(TypeStrength.RESCUE_BASE))
        assertEquals(listOf(1.4, 0.7, 0.5), row(TypeStrength.GUILD_EXPEDITION))
        assertEquals(listOf(2.0, 0.6, 0.3), row(TypeStrength.STADIUM_LEAGUE))
        assertEquals(listOf(2.0, 0.5, 0.25), row(TypeStrength.BATTLE_MAISON))
    }

    @Test
    fun everyPairHasAnAnswer() {
        var strong = 0
        for (move in PokemonType.entries) for (defender in PokemonType.entries) if (TypeChart.against(move, defender) == Effectiveness.SUPER) strong++
        assertEquals(51, strong)
    }
}
