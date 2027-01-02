package app.pokeplan.data

import java.security.GeneralSecurityException
import java.util.Base64
import javax.crypto.BadPaddingException
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AesGcmCipher(private val key: SecretKey, private val context: String = "pokelife-mint") : RowCipher, BlobCipher {
    override fun sealBytes(plain: ByteArray): ByteArray = BlobCipher.marked(closed(plain, "$context-file"))

    override fun openBytes(sealed: ByteArray): ByteArray? = if (BlobCipher.isSealed(sealed)) opened(BlobCipher.body(sealed), "$context-file") else null

    override fun seal(plain: String): String =
        RowCipher.PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(closed(plain.encodeToByteArray(), context))

    override fun open(sealed: String): String? {
        if (!RowCipher.isSealed(sealed)) return null
        val raw = try { Base64.getUrlDecoder().decode(sealed.substring(RowCipher.PREFIX.length)) } catch (e: IllegalArgumentException) { return null }
        return opened(raw, context)?.decodeToString()
    }

    private fun closed(plain: ByteArray, about: String): ByteArray = steady {
        val c = Cipher.getInstance(TRANSFORM)
        c.init(Cipher.ENCRYPT_MODE, key)
        c.updateAAD(about.encodeToByteArray())
        c.iv + c.doFinal(plain)
    }

    private fun opened(raw: ByteArray, about: String): ByteArray? {
        if (raw.size < IV_BYTES + TAG_BITS / 8) return null
        return try {
            steady {
                val c = Cipher.getInstance(TRANSFORM)
                c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, raw, 0, IV_BYTES))
                c.updateAAD(about.encodeToByteArray())
                c.doFinal(raw, IV_BYTES, raw.size - IV_BYTES)
            }
        } catch (e: BadPaddingException) {
            null
        }
    }

    private fun <T> steady(work: () -> T): T {
        var fault: Exception? = null
        repeat(TRIES) { n ->
            if (n > 0) Thread.sleep(PAUSE_MILLIS)
            try {
                return work()
            } catch (e: BadPaddingException) {
                throw e
            } catch (e: GeneralSecurityException) {
                fault = e
            } catch (e: RuntimeException) {
                fault = e
            }
        }
        throw KeyFaultException(fault)
    }

    private companion object {
        const val TRANSFORM = "AES/GCM/NoPadding"
        const val TAG_BITS = 128
        const val IV_BYTES = 12
        const val TRIES = 3
        const val PAUSE_MILLIS = 40L
    }
}
