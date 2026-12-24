package app.pokeplan.core.life

import kotlin.test.Test
import kotlin.test.assertEquals

class FindPaceTest {
    @Test
    fun carriedFractionsAddUpToExactlyTheRatio() {
        var carry = 0
        val paid = (1..6).map {
            val paced = FindPace.scale(LifeModule.HEAL, 1, carry)
            carry = paced.carry
            paced.points
        }
        assertEquals(listOf(2, 3, 2, 3, 2, 3), paid)
        assertEquals(15, paid.sum())
        assertEquals(0, carry)
    }
}
