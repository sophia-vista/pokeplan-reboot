package app.pokeplan.data

import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MintRowMemoTest {
    private class Counting(private val inner: RowCipher) : RowCipher {
        var seals = 0; var opens = 0
        override fun seal(plain: String): String { seals++; return inner.seal(plain) }
        override fun open(sealed: String): String? { opens++; return inner.open(sealed) }
    }

    private fun key(seed: Int) = Counting(AesGcmCipher(SecretKeySpec(ByteArray(32) { (it * 7 + seed).toByte() }, "AES")))
    private fun doc(n: Int, tweak: Int = -1) = """{"transactions":[${(1..n).joinToString(",") { """{"id":"t$it","day":"2026-10-01","amountMinor":${if (it == tweak) 999 else 100}}""" }}],"settings":{"a":1}}"""

    private fun store(c: RowCipher): DataStore = JvmDatabase.open().also { s ->
        s.live.activate(null, null, 1)
        s.mintCipher = c
        s.mintTables.activate(null, 2)
    }

    @Test fun readingAndSavingAgainOpensNoRowTwice() {
        val c = key(1); val s = store(c)
        s.mintTables.write(doc(300))
        c.seals = 0; c.opens = 0
        repeat(3) { assertNotNull(s.mintTables.readOrNull()) }
        s.mintTables.write(doc(300, tweak = 7))
        assertTrue("999" in assertNotNull(s.mintTables.read()))
        assertEquals(1, c.seals)
        assertEquals(0, c.opens)
    }

    @Test fun aChangeOrARollbackBehindItsBackIsNeverServedFromMemory() {
        val c = key(1); val s = store(c)
        s.mintTables.write(doc(20))
        assertFailsWith<IllegalStateException> { s.transaction { s.mintTables.write(doc(20, tweak = 4)); error("rolled back") } }
        assertTrue("999" !in assertNotNull(s.mintTables.read()))
        s.driver.execute(null, "DELETE FROM mint_transaction WHERE key = 't5'", 0)
        assertTrue("\"t5\"" !in assertNotNull(s.mintTables.read()))
    }

    @Test fun anotherKeyCannotReadWhatTheFirstOneOpened() {
        val s = store(key(1))
        s.mintTables.write(doc(10))
        assertNotNull(s.mintTables.read())
        s.mintCipher = key(2)
        assertTrue(s.mintTables.locked())
        assertNull(s.mintTables.readOrNull())
    }
}
