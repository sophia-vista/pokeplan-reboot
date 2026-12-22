package app.pokeplan.data

interface RowCipher {
    fun seal(plain: String): String

    fun open(sealed: String): String?

    companion object {
        const val PREFIX = "m1."

        fun isSealed(text: String): Boolean = text.startsWith(PREFIX)
    }
}

/** The same key for bytes kept outside the database (LINK's photo files), so a picture is not turned into text to be sealed. */
interface BlobCipher {
    fun sealBytes(plain: ByteArray): ByteArray

    fun openBytes(sealed: ByteArray): ByteArray?

    companion object {
        private val MAGIC = byteArrayOf('P'.code.toByte(), 'L'.code.toByte(), 'P'.code.toByte(), '1'.code.toByte())

        /** A sealed file says so in its first four bytes, which no picture format starts with. */
        fun isSealed(bytes: ByteArray): Boolean = bytes.size > MAGIC.size && MAGIC.indices.all { bytes[it] == MAGIC[it] }

        fun marked(body: ByteArray): ByteArray = MAGIC + body

        fun body(sealed: ByteArray): ByteArray = sealed.copyOfRange(MAGIC.size, sealed.size)
    }
}

class LinkLockedException : IllegalStateException("Link's records are sealed with a key this phone does not have")

class NotesLockedException : IllegalStateException("Notes are sealed with a key this phone does not have")

class MintLockedException : IllegalStateException("Mint's records are sealed with a key this phone does not have")

class HealLockedException : IllegalStateException("Heal's records are sealed with a key this phone does not have")

class CareLockedException : IllegalStateException("Care's journal and diary are sealed with a key this phone does not have")
