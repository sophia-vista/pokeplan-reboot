package app.pokeplan.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import app.pokeplan.app.world.worldReport
import app.pokeplan.base.BaseRules
import app.pokeplan.base.ChoreState
import app.pokeplan.base.DueState
import app.pokeplan.care.Visitors
import app.pokeplan.heal.HealRules
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.OccurrenceState
import app.pokeplan.plan.EventCompanions
import app.pokeplan.plan.TaskViews
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Place
import app.pokeplan.ui.base.BaseSection
import app.pokeplan.ui.care.CareSection
import app.pokeplan.ui.mint.MintSection
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.focusRing
import app.pokeplan.ui.world.WorldSection
import app.pokeplan.world.Dungeons
import app.pokeplan.world.WorldSim
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toInstant

/** A row of Home: a lead, the words and whatever trails them, with no frame (DESIGN_SYSTEM, "Frames and page layout"). */
@Composable
internal fun OpenRow(
    onClick: (() -> Unit)?, onClickLabel: String?, lead: @Composable () -> Unit, trail: @Composable () -> Unit = {}, content: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clip(DialogueShape)
            .let { if (onClick == null) it else it.focusRing(DialogueShape).clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick) }
            .defaultMinSize(minHeight = Spacing.Target).padding(vertical = Spacing.S),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        Box(Modifier.bleedStart(Spacing.S).size(Spacing.Target), contentAlignment = Alignment.Center) { lead() }
        Column(Modifier.weight(1f)) { content() }
        trail()
    }
}

/** A closed section of Home under the module rows: a thin line, then the section, open on the page. */
@Composable
internal fun HomeSection(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Rule()
        content()
    }
}

/** One module on Home: how urgent it is, the next step it names, and where the row goes. */
private data class ModuleConcern(
    val module: Module,
    val severity: Int,
    val step: String,
    // Last, so a trailing lambda at a call site is the target.
    val onOpen: () -> Unit = {},
)

private const val SOON_DAYS = 3
internal const val LINK_DATES_DAYS = 7

private fun countOf(n: Int, one: String, many: String) = if (n == 1) "1 $one" else "$n $many"

internal fun placeOf(module: Module): Place = when (module) {
    Module.PLAN -> Place.PLAN
    Module.MINT -> Place.MINT
    Module.BASE -> Place.BASE
    Module.CARE -> Place.CARE
    Module.HEAL -> Place.HEAL
    Module.LINK -> Place.LINK
    Module.WORLD -> Place.WORLD
}

/** Modules as open rows under Today: those that need attention, then the rest behind a closed "All quiet". */
@Composable
internal fun ModuleRows(model: AppModel, go: (Place) -> Unit) {
    val live = liveLines(model)
    val locked = model.data.settings.lockedModules
    // Built in the canonical order, then a stable sort puts the modules with something due first.
    val rows = listOf(
        Module.PLAN to { planConcern(model, go) },
        Module.MINT to { mintConcern(model, go) },
        Module.BASE to { baseConcern(model, go) },
        Module.CARE to { careConcern(model, go) },
        Module.HEAL to { healConcern(model, go) },
        Module.LINK to { linkConcern(model, go) },
        Module.WORLD to { worldConcern(model, go) },
    ).filter { model.uses(it.first) }.map { (module, concern) ->
        // A locked module's records are never read for its row.
        val isLocked = module.name in locked || (module == Module.MINT && model.mintData.settings.gate)
        val own = if (isLocked) null else concern()
        val row = HomeOpportunities.rowOf(own?.severity ?: 0, own?.step.orEmpty(), live[module]?.firstOrNull(), isLocked)
        val open: () -> Unit = row.live?.let { kind -> { openLive(model, go, kind) } } ?: own?.onOpen ?: { go(placeOf(module)) }
        Triple(module, row, open)
    }.sortedByDescending { it.second.severity }
    val (urgent, quiet) = rows.partition { it.second.severity > 0 }
    if (rows.isEmpty()) return
    Column(Modifier.fillMaxWidth()) {
        urgent.forEachIndexed { i, (module, row, open) ->
            key(module.name) {
                if (i > 0) Rule()
                ModuleRow(module, row.text, open)
            }
        }
        if (quiet.isNotEmpty()) {
            if (urgent.isNotEmpty()) Rule()
            Accordion("All quiet", count = quiet.size, memory = model.homeOpen) {
                Column {
                    quiet.forEach { (module, row, open) ->
                        key(module.name) {
                            Rule()
                            ModuleRow(module, row.text, open)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleRow(module: Module, line: String, onOpen: () -> Unit) {
    OpenRow(
        onOpen, "Open ${module.label}",
        lead = { ItemIcon(module.icon, size = Sizes.Icon, description = null) },
        trail = { Glyph("chevron-right", Pixel.InkSoft, size = Spacing.L) },
    ) {
        Text(module.label, style = MaterialTheme.typography.titleSmall)
        Text(line, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

private fun planConcern(model: AppModel, go: (Place) -> Unit): ModuleConcern {
    val store = model.store
    val data = model.data
    val open = store.openTodayTasks()
    val next = open.firstOrNull { it.id == data.pickedTaskId } ?: open.firstOrNull()
    val overdue = TaskViews.overdue(data.tasks, store.now).size
    return when {
        data.focus != null -> ModuleConcern(Module.PLAN, if (overdue > 0) 3 else 2, "An egg is incubating") { go(Place.FOCUS) }
        next != null -> ModuleConcern(Module.PLAN, if (overdue > 0) 3 else 2, next.title) { go(Place.PLAN) }
        store.doneToday() > 0 -> ModuleConcern(Module.PLAN, 0, "All done for today") { go(Place.PLAN) }
        else -> ModuleConcern(Module.PLAN, 0, "Nothing planned for today") { go(Place.PLAN) }
    }
}

private fun mintConcern(model: AppModel, go: (Place) -> Unit): ModuleConcern {
    val data = model.mintData
    val today = model.store.today
    val due = MintRules.upcoming(data, today, 0).count { !it.bill.income && (it.state == OccurrenceState.DUE || it.state == OccurrenceState.OVERDUE) }
    val soon = MintRules.upcoming(data, today, SOON_DAYS).filter { !it.bill.income && it.state == OccurrenceState.UPCOMING }
    val bills = { go(Place.MINT); model.mintPlansTab = 1; model.mintSection = MintSection.PLANS }
    val soonStep = if (soon.size == 1) {
        val days = today.daysUntil(soon.first().payDay)
        "1 bill due ${if (days <= 1) "tomorrow" else "in $days days"}"
    } else {
        countOf(soon.size, "bill", "bills") + " due within $SOON_DAYS days"
    }
    return when {
        due > 0 -> ModuleConcern(Module.MINT, 3, "${countOf(due, "bill", "bills")} to settle") { bills() }
        soon.isNotEmpty() -> ModuleConcern(Module.MINT, 2, soonStep) { bills() }
        else -> ModuleConcern(Module.MINT, 0, "No bills due") { go(Place.MINT) }
    }
}

private fun baseConcern(model: AppModel, go: (Place) -> Unit): ModuleConcern {
    val data = model.baseData
    val overview = BaseRules.overview(data, model.store.today)
    val chores = overview.chores
    val upkeep = overview.maintenance
    val overdue = chores.count { it.state == ChoreState.OVERDUE } + upkeep.count { it.state == DueState.OVERDUE }
    val dueToday = chores.count { it.state == ChoreState.DUE } + upkeep.count { it.state == DueState.DUE }
    val total = chores.size + upkeep.size
    val parts = buildList {
        if (chores.isNotEmpty()) add(countOf(chores.size, "chore", "chores"))
        if (upkeep.isNotEmpty()) add(countOf(upkeep.size, "upkeep", "upkeep"))
    }.joinToString(" and ")
    val openSection = {
        go(Place.BASE)
        model.baseSection = if (chores.isNotEmpty()) BaseSection.CHORES else BaseSection.MAINTENANCE
    }
    return when {
        overdue > 0 -> ModuleConcern(Module.BASE, 3, parts + if (overdue == total) " overdue" else " due") { openSection() }
        dueToday > 0 -> ModuleConcern(Module.BASE, 2, "$parts due") { openSection() }
        total > 0 -> ModuleConcern(Module.BASE, 2, "$parts due soon") { openSection() }
        else -> ModuleConcern(Module.BASE, 0, "Nothing due today") { go(Place.BASE) }
    }
}

private fun careConcern(model: AppModel, go: (Place) -> Unit): ModuleConcern {
    model.careData
    if (!model.careReady) return ModuleConcern(Module.CARE, 0, "Opening…") { go(Place.CARE) }
    val today = model.care.todayRoutines()
    val next = today.firstOrNull { !it.doneOn(model.care.today) }
    val routines = { go(Place.CARE); model.careSection = CareSection.ROUTINES }
    return when {
        next != null -> ModuleConcern(Module.CARE, 2, next.title) { routines() }
        today.isNotEmpty() -> ModuleConcern(Module.CARE, 0, "Routines done for today") { go(Place.CARE) }
        model.careData.routines.none { !it.archived } -> ModuleConcern(Module.CARE, 0, "No routines yet") { routines() }
        else -> ModuleConcern(Module.CARE, 0, "No routines today") { go(Place.CARE) }
    }
}

private fun healConcern(model: AppModel, go: (Place) -> Unit): ModuleConcern {
    val data = model.healData
    if (!model.healReady) return ModuleConcern(Module.HEAL, 0, "Opening…") { go(Place.HEAL) }
    val ml = HealRules.hydrationOn(data, model.store.today)
    val target = data.settings.hydrationTargetMl
    val step = when {
        ml == null -> "No water logged today"
        target != null -> "${waterText(ml)} of ${waterText(target)}"
        else -> "${waterText(ml)} so far"
    }
    val behind = target != null && (ml ?: 0) < target
    return ModuleConcern(Module.HEAL, if (behind) 1 else 0, step) { go(Place.HEAL) }
}

private fun waterText(ml: Int): String = if (ml >= 1000) HealRules.format(ml / 1000.0) + " L" else "$ml ml"

private fun linkConcern(model: AppModel, go: (Place) -> Unit): ModuleConcern {
    model.linkData
    if (!model.linkReady) return ModuleConcern(Module.LINK, 0, "Opening…") { go(Place.LINK) }
    val due = model.link.dueNow()
    val dates = model.link.upcoming(LINK_DATES_DAYS)
    val step = buildList {
        if (due.isNotEmpty()) add("${countOf(due.size, "to do", "to dos")} due")
        if (dates.isNotEmpty()) add("${countOf(dates.size, "date", "dates")} this week")
    }.joinToString(", ").ifEmpty { "No to dos due" }
    val openSection = {
        go(Place.LINK)
        if (due.isNotEmpty() || dates.isNotEmpty()) app.pokeplan.ui.link.openReminders(model, dates = due.isEmpty())
    }
    return when {
        due.isNotEmpty() -> ModuleConcern(Module.LINK, 3, step) { openSection() }
        dates.isNotEmpty() -> ModuleConcern(Module.LINK, 1, step) { openSection() }
        else -> ModuleConcern(Module.LINK, 0, "No to dos due") { go(Place.LINK) }
    }
}

private fun worldConcern(model: AppModel, go: (Place) -> Unit): ModuleConcern {
    val world = model.data.world
    val trips = world.teams.mapNotNull { it.expedition }
    if (trips.isEmpty()) return ModuleConcern(Module.WORLD, 0, "Send a team exploring, gathering or battling") { go(Place.WORLD) }
    val line = tripLine(world, trips.first()) + if (trips.size > 1) ", and ${trips.size - 1} more" else ""
    return ModuleConcern(Module.WORLD, 1, line) { go(Place.WORLD); model.worldSection = WorldSection.TEAMS }
}

/** "Exploring Tiny Woods", "Gathering at Tiny Woods", "Battling the Kanto battle teams, 3 of 8 beaten". */
private fun tripLine(world: app.pokeplan.world.WorldData, trip: app.pokeplan.world.Expedition): String {
    val job = trip.job
    val place = app.pokeplan.world.Pursuits.place(world, trip.dungeonId)?.name
    return when (job) {
        app.pokeplan.world.Pursuit.EXPLORE -> if (place != null) "Exploring $place" else "Out in a dungeon"
        app.pokeplan.world.Pursuit.GATHER -> if (place != null) "Gathering at $place" else "Gathering"
        app.pokeplan.world.Pursuit.BATTLE -> {
            val at = app.pokeplan.world.Pursuits.position(world, trip)
            (if (place != null) "Battling $place" else "Battling") + if (at != null) ", ${at.first} of ${at.second} beaten" else ""
        }
    }
}

/**
 * The save-derived facts behind the module cards' live lines, gathered once here so the selection in
 * [HomeOpportunities] is pure and testable without a store, a clock or a device. Each module's lines
 * go on that module's card; there is no separate strip.
 */
@Composable
private fun liveLines(model: AppModel): Map<Module, List<HomeLiveLine>> {
    val store = model.store
    val data = model.data
    val world = data.world
    val locked = data.settings.lockedModules
    val now = store.nowMillis
    val report = store.worldReport()
    val nextFloor = remember(world, data.player.pokemon, now) { WorldSim.nextFloorAt(world, data.player.pokemon, now) }
    val safariVisits = if (Module.LINK.name in locked || !model.linkReady || !model.link.safariOn) 0 else model.linkData.people.count { p ->
        model.link.safariPool(p.id).isNotEmpty() && model.link.safariReady(p.id) && model.link.safariToday(p.id).let { !it.visited }
    }
    val companion = remember(data.events, now) {
        EventCompanions.due(data.events, store.now) { it.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds() }
    }
    val live = HomeLive(
        reportFloors = report?.floors ?: 0,
        floorDue = report == null && nextFloor != null && nextFloor <= now,
        floorDueWhere = world.teams.firstNotNullOfOrNull { team -> team.expedition?.takeIf { it.job == app.pokeplan.world.Pursuit.EXPLORE }?.let { Dungeons.byId(it.dungeonId)?.name } } ?: "",
        jobsReady = world.missions.count { it.done },
        finds = world.finds.size,
        outbreaks = if (Module.MINT.name in locked || model.mintData.settings.gate) 0 else data.outbreaks.size,
        dreamers = if (Module.CARE.name in locked || !model.careReady || model.care.befriendsLeft() <= 0) 0 else Visitors.meadow(model.careData.visitors).count { model.care.canVisit(it) },
        safariVisits = safariVisits,
        companionCandies = companion.sumOf { it.candies },
        companionTitle = companion.firstOrNull()?.title ?: "",
        meets = store.readyEncounters().groupBy { it.method }.mapNotNull { (method, _) ->
            HomeLiveAction.valueOf("MEET_${method.module.name}").takeIf { it.module.name !in locked && !(it.module == Module.MINT && model.mintData.settings.gate) }?.let { it to method.ready }
        }.toMap(),
    )
    return HomeOpportunities.byModule(live)
}

/** Pulls a lead left by its own inner padding, so what is drawn lines up with the titles. */
internal fun Modifier.bleedStart(by: Dp) = layout { measurable, constraints ->
    val px = by.roundToPx()
    val placed = measurable.measure(constraints)
    layout(placed.width - px, placed.height) { placed.place(-px, 0) }
}
