package app.pokeplan.ui.screens

import app.pokeplan.kit.plural

enum class HomeLiveAction(val module: Module) {
    WORLD_REPORT(Module.WORLD), WORLD_BOARD(Module.WORLD), WORLD_FINDS(Module.WORLD),
    MINT_OUTBREAK(Module.MINT), CARE_DREAM(Module.CARE), LINK_SAFARI(Module.LINK), PLAN_CALENDAR(Module.PLAN),
    MEET_PLAN(Module.PLAN), MEET_CARE(Module.CARE), MEET_HEAL(Module.HEAL), MEET_MINT(Module.MINT), MEET_BASE(Module.BASE), MEET_LINK(Module.LINK),
}

data class HomeLiveLine(val id: String, val text: String, val action: String, val urgency: Int, val kind: HomeLiveAction) {
    val module: Module get() = kind.module
}

data class HomeLive(
    val reportFloors: Int = 0,
    val floorDue: Boolean = false,
    val floorDueWhere: String = "",
    val jobsReady: Int = 0,
    val finds: Int = 0,
    val outbreaks: Int = 0,
    val dreamers: Int = 0,
    val safariVisits: Int = 0,
    val companionCandies: Int = 0,
    val companionTitle: String = "",
    val meets: Map<HomeLiveAction, String> = emptyMap(),
)

data class HomeRow(val severity: Int, val text: String, val live: HomeLiveAction? = null)

object HomeOpportunities {
    fun select(live: HomeLive): List<HomeLiveLine> {
        val lines = buildList {
            if (live.reportFloors > 0) add(HomeLiveLine("world-report", "Expedition report: ${plural(live.reportFloors, "floor", "floors")} climbed", "Open", 5, HomeLiveAction.WORLD_REPORT))
            if (live.jobsReady > 0) add(HomeLiveLine("world-jobs", "${plural(live.jobsReady, "job", "jobs")} ready to report", "Report", 5, HomeLiveAction.WORLD_BOARD))
            if (live.outbreaks > 0) add(HomeLiveLine("mint-outbreak", if (live.outbreaks == 1) "An outbreak is ready to claim" else "${plural(live.outbreaks, "outbreak", "outbreaks")} ready to claim", "Claim", 4, HomeLiveAction.MINT_OUTBREAK))
            live.meets.forEach { (kind, text) -> add(HomeLiveLine("meet-${kind.module.name.lowercase()}", text, "Meet", 3, kind)) }
            if (live.floorDue) {
                val where = live.floorDueWhere.takeIf { it.isNotBlank() }?.let { " in $it" } ?: ""
                add(HomeLiveLine("world-floor", "A new floor is waiting$where", "Open", 3, HomeLiveAction.WORLD_REPORT))
            }
            if (live.finds > 0) add(HomeLiveLine("world-finds", "${plural(live.finds, "Pokémon is", "Pokémon are")} waiting in Finds", "Meet", 3, HomeLiveAction.WORLD_FINDS))
            if (live.dreamers > 0) add(HomeLiveLine("care-dream", "${plural(live.dreamers, "dreamer is", "dreamers are")} waiting to visit", "Visit", 2, HomeLiveAction.CARE_DREAM))
            if (live.safariVisits > 0) add(HomeLiveLine("link-safari", "${plural(live.safariVisits, "Safari visit is", "Safari visits are")} open", "Visit", 2, HomeLiveAction.LINK_SAFARI))
            if (live.companionCandies > 0) {
                val who = live.companionTitle.takeIf { it.isNotBlank() }?.let { "$it: " } ?: ""
                add(HomeLiveLine("plan-candies", "${who}${plural(live.companionCandies, "candy", "candies")} waiting", "Open", 1, HomeLiveAction.PLAN_CALENDAR))
            }
        }
        return lines.sortedByDescending { it.urgency }
    }

    fun byModule(live: HomeLive): Map<Module, List<HomeLiveLine>> = select(live).groupBy { it.module }

    fun severityOf(line: HomeLiveLine): Int = when {
        line.urgency >= 4 -> 3
        line.urgency >= 3 -> 2
        else -> 1
    }

    fun rowOf(severity: Int, step: String, live: HomeLiveLine?, locked: Boolean): HomeRow = when {
        locked -> HomeRow(0, "Locked")
        live != null && severityOf(live) > severity -> HomeRow(severityOf(live), live.text, live.kind)
        else -> HomeRow(severity, step)
    }
}
