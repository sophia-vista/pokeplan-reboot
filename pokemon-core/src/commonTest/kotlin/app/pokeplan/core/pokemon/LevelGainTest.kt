package app.pokeplan.core.pokemon

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LevelGainTest {
    @Test
    fun aLevelShowsTheStatsThatRoseAndTheMovesLearnedOnTheWay() {
        val before = pokemon(Ids.PIKACHU, level = 1)
        val after = before.copy(level = 40)
        val gain = LevelGain.between(before, after)
        assertEquals(39, gain.levels)
        assertEquals(Stat.entries, gain.stats.map { it.stat })
        assertTrue(gain.stats.all { it.after > it.before })
        assertEquals((after.activeMoves - before.activeMoves.toSet()), gain.learned)
        assertTrue(gain.learned.isNotEmpty())
        assertTrue(gain.learnable.isEmpty())
    }

    @Test
    fun handPickedMovesStayAndNewOnesAreOnlyOffered() {
        val start = pokemon(Ids.PIKACHU, level = 1)
        val before = start.withMoves(listOf(start.activeMoves.first().identifier))
        val gain = LevelGain.between(before, before.copy(level = 40))
        assertTrue(gain.learned.isEmpty())
        assertTrue(gain.learnable.isNotEmpty())
    }

    @Test
    fun aCandyThatGivesNoLevelChangesNothing() {
        val p = pokemon(Ids.PIKACHU, level = 5)
        val gain = LevelGain.between(p, p.copy(candyProgress = 1))
        assertEquals(0, gain.levels)
        assertTrue(gain.stats.isEmpty() && gain.learned.isEmpty())
    }
}
