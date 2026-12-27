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

    @Test
    fun everyPartnerCanFightAndIsNotAlreadyInThePool() {
        DiveStarters.partners.forEach {
            assertTrue(it !in DiveStarters.pool, "$it")
            assertTrue(DiveMoves.known(it).isNotEmpty(), "$it")
        }
    }

    @Test
    fun aBoughtPartnerIsOfferedNextAndStaysInThePool() {
        val poor = DiveProgress(treasure = DiveStarters.PRICE - 1)
        assertEquals(poor, DiveStarters.unlock(poor, 25))
        val bought = DiveStarters.unlock(DiveProgress(treasure = DiveStarters.PRICE), 25)
        assertEquals(0, bought.treasure)
        assertEquals(bought, DiveStarters.unlock(bought, 25))
        val offered = DiveStarters.offer(bought, 1)
        assertEquals(25, offered.offer.first())
        assertEquals(DiveStarters.OFFERED, offered.offer.toSet().size)
        val after = DiveStarters.taken(offered)
        assertTrue((1L..500L).any { 25 in DiveStarters.offer(after, it).offer })
    }
}
