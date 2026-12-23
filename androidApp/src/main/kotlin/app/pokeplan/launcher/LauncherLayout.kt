package app.pokeplan.launcher

import android.content.Context
import app.pokeplan.data.PhoneLayout
import app.pokeplan.ui.launcher.LauncherPrefs
import app.pokeplan.ui.launcher.restoredOver
import org.json.JSONObject

internal class LauncherLayout(context: Context) : PhoneLayout {
    private val prefs = context.getSharedPreferences(LauncherActivity.PREFS, Context.MODE_PRIVATE)

    override fun read(): String? = prefs.getString(LauncherActivity.PREFS_KEY, null)?.let { JSONObject().put(TEXT, it).toString() }

    override fun write(json: String) {
        val restored = LauncherPrefs.decode(runCatching { JSONObject(json).getString(TEXT) }.getOrNull() ?: return)
        val current = LauncherPrefs.decode(prefs.getString(LauncherActivity.PREFS_KEY, null))
        prefs.edit().putString(LauncherActivity.PREFS_KEY, restored.restoredOver(current).encode()).commit()
    }

    private companion object { const val TEXT = "prefs" }
}
