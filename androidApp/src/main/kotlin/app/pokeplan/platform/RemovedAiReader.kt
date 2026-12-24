package app.pokeplan.platform

import android.content.Context
import java.io.File
import java.security.KeyStore

internal fun deleteAiReaderKey(context: Context) {
    if (!File(context.applicationInfo.dataDir, "shared_prefs/pokelife_ai_reader.xml").exists()) return
    runCatching { KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry("pokelife.ai.v1") }
    runCatching { context.deleteSharedPreferences("pokelife_ai_reader") }
}
