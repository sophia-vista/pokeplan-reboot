package app.pokeplan.platform

import app.pokeplan.app.platform.AppLauncher
import app.pokeplan.app.platform.InstalledApp
import android.content.Context
import android.content.Intent

class AndroidAppLauncher(private val context: Context) : AppLauncher {
    override fun installed(): List<InstalledApp> = try {
        val pm = context.packageManager
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(main, 0)
            .map { InstalledApp(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    } catch (e: Exception) {
        emptyList()
    }

    override fun label(packageName: String): String? = try {
        val pm = context.packageManager
        if (pm.getLaunchIntentForPackage(packageName) == null) null else pm.getApplicationInfo(packageName, 0).loadLabel(pm).toString()
    } catch (e: Exception) {
        null
    }

    override fun open(packageName: String): Boolean = try {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent == null) false else { context.startActivity(intent); true }
    } catch (e: Exception) {
        false
    }
}
