package app.pokeplan.platform

import android.content.Context
import android.util.Log
import app.pokeplan.app.platform.AiKeyVault
import app.pokeplan.data.KeystoreAiKey

/**
 * The AI screenshot reader's switch and API key (REP-137). The key is sealed with its own Android Keystore key
 * (AES-256-GCM) and kept in app-private preferences, which are excluded from every Android backup. It is not in any
 * Mint, Heal or save record, and nothing here logs it.
 */
class AndroidAiKeyVault(context: Context) : AiKeyVault {
    private val prefs = context.applicationContext.getSharedPreferences("pokelife_ai_reader", Context.MODE_PRIVATE)

    override fun enabled(): Boolean = prefs.getBoolean(ON, false)

    override fun setEnabled(on: Boolean) { prefs.edit().putBoolean(ON, on).apply() }

    override fun hasKey(): Boolean = prefs.contains(KEY)

    override fun saveKey(key: String): Boolean {
        val clean = key.trim()
        if (clean.isEmpty()) return false
        val sealed = runCatching { KeystoreAiKey.cipher().seal(clean) }
            .onFailure { Log.w(TAG, "no key store for the API key: ${it.javaClass.simpleName}") }.getOrNull() ?: return false
        prefs.edit().putString(KEY, sealed).apply()
        return true
    }

    override fun key(): String? = prefs.getString(KEY, null)?.let { sealed -> runCatching { KeystoreAiKey.cipher().open(sealed) }.getOrNull() }

    override fun forget() { prefs.edit().remove(KEY).putBoolean(ON, false).apply() }

    private companion object {
        const val TAG = "AiKeyVault"
        const val ON = "on"
        const val KEY = "key"
    }
}
