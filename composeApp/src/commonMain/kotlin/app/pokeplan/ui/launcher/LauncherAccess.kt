package app.pokeplan.ui.launcher

interface LauncherAccess {
    fun prefs(): LauncherPrefs
    fun save(prefs: LauncherPrefs)
    fun openSettings()
}
