package app.pokeplan.data

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BoundedReadTest {
    @Test
    fun stopsAtTheLimitOrEndOfStream() {
        val bytes = ByteArray(DEFAULT_BUFFER_SIZE + 3) { it.toByte() }
        val input = bytes.inputStream()
        assertFailsWith<IllegalArgumentException> { input.readAtMost(-1) }
        assertEquals(0, input.readAtMost(0).size)
        assertContentEquals(bytes.copyOf(bytes.size - 1), input.readAtMost(bytes.size - 1))
        assertContentEquals(byteArrayOf(bytes.last()), input.readAtMost(Int.MAX_VALUE))
        assertEquals(0, input.readAtMost(1).size)
    }
}
