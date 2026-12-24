package app.pokeplan.launcher

import android.content.Context
import android.content.Intent
import app.pokeplan.ui.launcher.LauncherAccess
import app.pokeplan.ui.launcher.LauncherPrefs

class AndroidLauncherAccess(private val context: Context) : LauncherAccess {
    private fun stored() = context.getSharedPreferences(LauncherActivity.PREFS, Context.MODE_PRIVATE)

    override fun prefs(): LauncherPrefs = LauncherPrefs.decode(stored().getString(LauncherActivity.PREFS_KEY, null))

    override fun save(prefs: LauncherPrefs) {
        stored().edit().putString(LauncherActivity.PREFS_KEY, prefs.encode()).apply()
    }

    override fun openSettings() {
        context.startActivity(Intent(context, LauncherActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra(SETTINGS, true))
    }

    companion object {
        const val SETTINGS = "launcher.settings"
    }
}
