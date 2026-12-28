package app.pokeplan.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

object KeystoreMintKey {
    fun cipher(create: Boolean = false): AesGcmCipher = KeystoreKeys.cipher("pokelife.mint.v1", "pokelife-mint", create)
}

object KeystoreHealKey {
    fun cipher(create: Boolean = false): AesGcmCipher = KeystoreKeys.cipher("pokelife.heal.v1", "pokelife-heal", create)
}

object KeystoreCareKey {
    fun cipher(create: Boolean = false): AesGcmCipher = KeystoreKeys.cipher("pokelife.care.v1", "pokelife-care", create)
}

object KeystoreLinkKey {
    fun cipher(create: Boolean = false): AesGcmCipher = KeystoreKeys.cipher("pokelife.link.v1", "pokelife-link", create)
}

object KeystoreBackupKey {
    fun cipher(create: Boolean = false): AesGcmCipher = KeystoreKeys.cipher("pokelife.backup.v1", "pokelife-backup", create)
}

object KeystoreOffPhoneKey {
    fun cipher(create: Boolean = false): AesGcmCipher = KeystoreKeys.cipher("pokelife.offphone.v1", "pokelife-offphone", create)
}

class KeyMissingException(alias: String) : IllegalStateException("the phone has no key named $alias")

internal object KeystoreKeys {
    private const val STORE = "AndroidKeyStore"
    private const val TRIES = 3
    private const val PAUSE_MILLIS = 60L

    fun cipher(alias: String, context: String, create: Boolean): AesGcmCipher {
        val key = held(alias) ?: if (create) made(alias) else throw KeyMissingException(alias)
        return AesGcmCipher(key, context)
    }

    private fun held(alias: String): SecretKey? {
        var fault: Exception? = null
        repeat(TRIES) { n ->
            if (n > 0) Thread.sleep(PAUSE_MILLIS)
            try {
                val store = KeyStore.getInstance(STORE).apply { load(null) }
                if (!store.containsAlias(alias)) return null
                (store.getKey(alias, null) as? SecretKey)?.let { return it }
                fault = null
            } catch (e: Exception) {
                fault = e
            }
        }
        throw KeyFaultException(fault)
    }

    private fun made(alias: String): SecretKey =
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE).apply {
            init(
                KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
        }.generateKey()
}

object KeystoreNotesKey {
    fun cipher(create: Boolean = false): AesGcmCipher = KeystoreKeys.cipher("pokelife.notes.v1", "pokelife-notes", create)
}
