package app.pokeplan.world

import app.pokeplan.core.dex.PokemonType
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RescueFeedTest {
    @Test
    fun allRecruitsAndTypesFeedCleanly() {
        val recruits = RescueBase.recruits
        for (seed in 0 until 40) {
            val random = Random(seed)
            val team = recruits.shuffled(random).take(6)
            val helpers = team.indices.map { RescueHelper(listOf(1, 25, 50)[it % 3], if (it % 2 == 0) RescueJob.GATHER else RescueJob.BATTLE) }
            val treats = PokemonType.entries.associateWith { if (random.nextBoolean()) random.nextInt(0, 8) else 0 }
            val state = RescueState(
                helpers = helpers,
                lineup = team.withIndex().associate { it.index to it.value },
                gummis = random.nextInt(0, 30),
                treats = treats,
                iq = team.indices.associateWith { random.nextInt(0, 70) },
                picks = team.indices.associateWith { if (random.nextBoolean()) setOf(RescueIq.GOURMET) else setOf(RescueIq.ALL_ROUNDER) },
                challenge = RescueChallenge.entries[seed % RescueChallenge.entries.size],
            )
            val fed = RescueBase.feedAll(state)
            assertEquals(0, RescueBase.gummiTotal(fed.state))
            assertEquals(RescueBase.gummiTotal(state), fed.consumed.values.sum())
            assertTrue(fed.iq.values.all { it > 0 })
            assertEquals(state.picks, fed.state.picks)
            assertTrue(fed.consumed.keys.all { it == null || it in PokemonType.entries })
        }
    }

    @Test
    fun manyGummiesFeedCleanly() {
        val state = RescueState(
            helpers = List(6) { RescueHelper(50) },
            lineup = mapOf(0 to 1, 1 to 4, 2 to 7, 3 to 25, 4 to 133, 5 to 66),
            gummis = 5000,
            treats = PokemonType.entries.associateWith { 500 },
        )
        val fed = RescueBase.feedAll(state)
        assertEquals(0, RescueBase.gummiTotal(fed.state))
    }
}

