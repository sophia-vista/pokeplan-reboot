package app.pokeplan.data

interface RowCipher {
    fun seal(plain: String): String

    fun open(sealed: String): String?

    companion object {
        const val PREFIX = "m1."

        fun isSealed(text: String): Boolean = text.startsWith(PREFIX)
    }
}

interface BlobCipher {
    fun sealBytes(plain: ByteArray): ByteArray

    fun openBytes(sealed: ByteArray): ByteArray?

    companion object {
        private val MAGIC = byteArrayOf('P'.code.toByte(), 'L'.code.toByte(), 'P'.code.toByte(), '1'.code.toByte())

        fun isSealed(bytes: ByteArray): Boolean = bytes.size > MAGIC.size && MAGIC.indices.all { bytes[it] == MAGIC[it] }

        fun marked(body: ByteArray): ByteArray = MAGIC + body

        fun body(sealed: ByteArray): ByteArray = sealed.copyOfRange(MAGIC.size, sealed.size)
    }
}

open class SealedRowsException(message: String, cause: Throwable? = null) : IllegalStateException(message, cause)

class KeyFaultException(cause: Throwable?) : SealedRowsException("The phone's key could not be used just now", cause)

fun RowCipher.opens(sealed: String): Boolean = try { open(sealed) != null } catch (e: KeyFaultException) { false }

class LinkLockedException : SealedRowsException("Link's records are sealed with a key this phone does not have")

class NotesLockedException : SealedRowsException("Notes are sealed with a key this phone does not have")

class MintLockedException : SealedRowsException("Mint's records are sealed with a key this phone does not have")

class HealLockedException : SealedRowsException("Heal's records are sealed with a key this phone does not have")

class CareLockedException : SealedRowsException("Care's journal and diary are sealed with a key this phone does not have")
