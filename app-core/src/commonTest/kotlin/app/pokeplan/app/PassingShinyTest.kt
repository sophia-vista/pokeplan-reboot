package app.pokeplan.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PassingShinyTest {
    @Test
    fun theRollIsStableAndRare() {
        assertEquals(passingShiny(7L), passingShiny(7L))
        val shiny = (0L until 200_000L).count { passingShiny(it) }
        assertTrue(shiny in 250..540, "$shiny of 200000 at 1 in $GAME_SHINY_ODDS")
    }
}
