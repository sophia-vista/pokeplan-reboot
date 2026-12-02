package app.pokeplan.app.link

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FrameFitTest {
    @Test fun firstTryIsKeptWhenItFits() {
        val calls = mutableListOf<Pair<Int, Int>>()
        val out = fitFrame({ e, q -> calls += e to q; ByteArray(30) }, 100)
        assertEquals(30, out?.size)
        assertEquals(listOf(1600 to 85), calls)
    }

    @Test fun stepsDownWhenTooBig() {
        val out = fitFrame({ e, q -> if (e == 1600) ByteArray(1000) else if (q == 85) ByteArray(900) else ByteArray(10) { 7 } }, 100)
        assertContentEquals(ByteArray(10) { 7 }, out)
    }

    @Test fun nullWhenNothingFits() {
        assertNull(fitFrame({ _, _ -> ByteArray(1000) }, 100))
    }

    @Test fun nullEncodeIsSkipped() {
        val out = fitFrame({ e, q -> if (e == 1600 && q == 85) null else ByteArray(3) }, 100)
        assertEquals(3, out?.size)
    }

    @Test fun base64LengthIsPadded() {
        assertEquals(4, base64Length(1)); assertEquals(4, base64Length(3)); assertEquals(8, base64Length(4)); assertEquals(0, base64Length(0))
    }
}
