package app.pokeplan.app

object ModulesInUse {
    const val PLAN = "PLAN"

    val names: List<String> = listOf(PLAN, "CARE", "HEAL", "MINT", "BASE", "LINK", "WORLD")

    fun hidden(stored: Set<String>): Set<String> = if (names.all { it in stored }) emptySet() else stored
}

fun AppData.uses(module: String): Boolean = module !in ModulesInUse.hidden(settings.hiddenModules)

fun AppData.mutedReminderModules(): Set<String> = settings.mutedModules intersect ModulesInUse.hidden(settings.hiddenModules)
