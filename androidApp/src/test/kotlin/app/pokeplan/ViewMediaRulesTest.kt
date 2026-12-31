package app.pokeplan

import org.junit.Test
import kotlin.test.assertEquals

class ViewMediaRulesTest {
    @Test
    fun hugePicturesAreSampledDown() {
        assertEquals(1, sampleFor(4000, 3000))
        assertEquals(2, sampleFor(8000, 6000))
        assertEquals(16, sampleFor(30_000, 30_000))
        assertEquals(32, sampleFor(100_000, 10))
    }
}
