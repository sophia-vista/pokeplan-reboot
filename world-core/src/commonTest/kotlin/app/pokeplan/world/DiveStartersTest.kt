package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiveStartersTest {
    @Test
    fun threeDifferentStartersAreOfferedAndKeptUntilOneIsTaken() {
        val first = DiveStarters.offer(DiveProgress(), 1)
        assertEquals(DiveStarters.OFFERED, first.offer.toSet().size)
        assertTrue(first.offer.all { it in DiveStarters.pool })
        assertEquals(first, DiveStarters.offer(first, 2))
        assertTrue(DiveStarters.taken(first).offer.isEmpty())
    }

    @Test
    fun offersChangeFromRunToRunAndReachTheWholePool() {
        val drawn = (1L..500L).flatMap { DiveStarters.offer(DiveProgress(), it).offer }.toSet()
        assertEquals(DiveStarters.pool.toSet(), drawn)
    }

    @Test
    fun everyStarterIsUnevolvedAndHasAnAttack() {
        DiveStarters.pool.forEach {
            assertEquals(null, Dex.species(it).evolvesFrom, "$it")
            assertTrue(DiveMoves.known(it).isNotEmpty(), "$it")
        }
    }
}
