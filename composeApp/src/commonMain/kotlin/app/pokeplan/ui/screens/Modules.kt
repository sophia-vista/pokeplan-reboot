package app.pokeplan.ui.screens

import app.pokeplan.app.uses
import app.pokeplan.app.ModulesInUse
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import app.pokeplan.ui.overlayRoom
import app.pokeplan.ui.theme.ModuleAccent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import app.pokeplan.ui.BackHandler
import app.pokeplan.core.reward.Feature
import app.pokeplan.plan.Task
import app.pokeplan.plan.TaskViews
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Place
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.theme.LocalFrameTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.frameToneOf
import app.pokeplan.ui.theme.RegionLook
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import app.pokeplan.ui.base.BaseScreen
import app.pokeplan.ui.base.baseSubtitle
import app.pokeplan.ui.care.CareScreen
import app.pokeplan.ui.heal.HealScreen
import app.pokeplan.ui.heal.healSubtitle
import app.pokeplan.ui.link.LinkScreen
import app.pokeplan.ui.link.linkSubtitle
import app.pokeplan.ui.mint.MintScreen
import app.pokeplan.ui.mint.mintSubtitle
import app.pokeplan.ui.plan.AddTo
import app.pokeplan.ui.plan.FocusScreen
import app.pokeplan.ui.plan.PlanView
import app.pokeplan.ui.plan.ProgressView
import app.pokeplan.ui.plan.planTasks
import app.pokeplan.ui.pokemon.PlanPartyPanel
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.world.WorldScreen
import app.pokeplan.app.moduleEvent
import app.pokeplan.app.plan.todayTasks

enum class Module(val label: String, val icon: String, val look: RegionLook) {
    PLAN("Plan", "journal", RegionLook.PLAN), CARE("Care", "soothe-bell", RegionLook.CARE), HEAL("Heal", "potion", RegionLook.HEAL), MINT("Mint", "amulet-coin", RegionLook.MINT), BASE("Base", "chipped-pot", RegionLook.BASE), LINK("Link", "link-cord", RegionLook.LINK), WORLD("World", "town-map", RegionLook.WORLD),
}

val hideableModules: List<Module> = Module.entries

fun hiddenInEffect(stored: Set<String>): Set<String> = ModulesInUse.hidden(stored)

fun hiddenAfter(stored: Set<String>, module: Module, use: Boolean): Set<String> {
    val now = hiddenInEffect(stored)
    val next = if (use) now - module.name else now + module.name
    return if (hiddenInEffect(next) == next) next else now
}

/** Whether the player uses [m]: Home, the Modules menu and its search show only these (9A). */
fun AppModel.uses(m: Module): Boolean = data.uses(m.name)

fun AppModel.focusAction(from: Module? = module): Pair<String, () -> Unit>? {
    fun goTo(place: Place) { open(place, true); tabRequest = place.tab }
    val here = from?.takeIf { it != Module.PLAN && uses(it) }
    if (here != null) return "Open ${here.label}" to { goTo(Place.valueOf(here.name)) }
    return if (uses(Module.PLAN)) "Start a focus session" to { goTo(Place.FOCUS) } else null
}

enum class PlanSection(val label: String, val icon: String) {
    TASKS("Tasks", "journal"), CALENDAR("Events", "town-map"), FOCUS("Focus", "mystery-egg"), NOTES("Notes", "scope-lens"), SETTINGS("Settings", "oaks-letter"),
}

private fun focusOn(model: AppModel, task: Task) { model.focusTaskId = task.id; model.planSection = PlanSection.FOCUS }

@Composable
fun ModulesScreen(model: AppModel, focusTab: Boolean, openPokemon: (String) -> Unit) {
    val open = model.module
    androidx.compose.runtime.CompositionLocalProvider(LocalFocusTab provides focusTab) {
    ScreenSwitch(open, depth = { if (it == null) 0 else 1 }) { page ->
        when (page) {
            Module.PLAN -> androidx.compose.runtime.CompositionLocalProvider(LocalFrameTone provides frameToneOf(Module.PLAN.look.accent)) { PlanScreen(model, focusTab, openPokemon) }
            Module.CARE -> androidx.compose.runtime.CompositionLocalProvider(LocalFrameTone provides frameToneOf(Module.CARE.look.accent)) { ModuleGate(model, Module.CARE) { CareScreen(model, openPokemon) } }
            Module.HEAL -> androidx.compose.runtime.CompositionLocalProvider(LocalFrameTone provides frameToneOf(Module.HEAL.look.accent)) { ModuleGate(model, Module.HEAL) { HealScreen(model, openPokemon) } }
            Module.MINT -> androidx.compose.runtime.CompositionLocalProvider(LocalFrameTone provides frameToneOf(Module.MINT.look.accent)) { ModuleOpening(model, Module.MINT) { MintScreen(model, openPokemon) } }
            Module.BASE -> androidx.compose.runtime.CompositionLocalProvider(LocalFrameTone provides frameToneOf(Module.BASE.look.accent)) { ModuleGate(model, Module.BASE) { BaseScreen(model, openPokemon) } }
            Module.LINK -> androidx.compose.runtime.CompositionLocalProvider(LocalFrameTone provides frameToneOf(Module.LINK.look.accent)) { ModuleGate(model, Module.LINK) { LinkScreen(model, openPokemon) } }
            Module.WORLD -> androidx.compose.runtime.CompositionLocalProvider(LocalFrameTone provides frameToneOf(Module.WORLD.look.accent)) { WorldScreen(model, openPokemon) }
            null -> ModulesMenu(model)
        }
    }
    }
}

@Composable
private fun ModulesMenu(model: AppModel) {
    model.careData
    model.healData
    model.mintData
    model.baseData
    model.linkData
    val today = model.store.todayTasks().size
    val reduce = model.stillMotion()
    val scroll = rememberScrollState()
    var query by remember { mutableStateOf("") }
    val reveal = rememberPullReveal(scroll, keepOpen = { query.isNotBlank() }, onClose = { query = "" })
    val closeSearch = reveal::close
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Modules", icon = "explorer-kit", trailing = {
            app.pokeplan.ui.theme.GlyphKey("settings-cog", "Gear", { model.gearOpen = true }, sound = Sfx.DOOR_ENTER)
        })
        Column(
            Modifier.weight(1f).pullReveal(reveal).verticalScroll(scroll).pageFrame().overlayRoom(),
        ) {
            val routinesLeft = if (model.careReady) model.care.todayRoutines().count { !it.doneOn(model.care.today) } else 0
            PullRevealSlot(reveal, reduce) { JumpSearch(model, query, { query = it }, onDone = closeSearch) }
            MenuList(
                listOfNotNull(
                    MenuEntry(Module.PLAN.name, Module.PLAN.icon, Module.PLAN.label, if (today == 0) "tasks and focus" else "$today to do today", tint = ModuleAccent.PLAN.accent, sound = Sfx.DOOR_ENTER),
                    MenuEntry(Module.MINT.name, Module.MINT.icon, Module.MINT.label, mintSubtitle(model), tint = ModuleAccent.MINT.accent, sound = Sfx.DOOR_ENTER),
                    MenuEntry(Module.BASE.name, Module.BASE.icon, Module.BASE.label, baseSubtitle(model), tint = ModuleAccent.BASE.accent, sound = Sfx.DOOR_ENTER),
                    MenuEntry(
                        Module.CARE.name, Module.CARE.icon, Module.CARE.label, if (routinesLeft == 0) "routines and calm" else if (routinesLeft == 1) "1 routine today" else "$routinesLeft routines today", tint = ModuleAccent.CARE.accent,
                    ),
                    MenuEntry(Module.HEAL.name, Module.HEAL.icon, Module.HEAL.label, healSubtitle(model), tint = ModuleAccent.HEAL.accent, sound = Sfx.DOOR_ENTER),
                    MenuEntry(Module.LINK.name, Module.LINK.icon, Module.LINK.label, if (model.linkReady) linkSubtitle(model) else "people, memories, reminders", tint = ModuleAccent.LINK.accent, sound = Sfx.DOOR_ENTER),
                    MenuEntry(Module.WORLD.name, Module.WORLD.icon, Module.WORLD.label, "dungeons and expeditions", badge = model.data.world.finds.size, tint = ModuleAccent.WORLD.accent, sound = Sfx.DOOR_ENTER),
                ).filter { model.uses(Module.valueOf(it.key)) },
                rowTint = true,
            ) { key -> model.module = Module.valueOf(key) }
        }
    }
}

private data class PlanRoute(val section: PlanSection?, val task: String?)

@Composable
private fun PlanScreen(model: AppModel, focusTab: Boolean, openPokemon: (String) -> Unit) {
    ScreenSwitch(PlanRoute(model.planSection, model.openTaskId), depth = { (if (it.section == null) 0 else 1) + (if (it.task == null) 0 else 1) }) { route ->
        val task = route.task
        if (task == null) PlanPage(model, route.section, focusTab, openPokemon)
        else app.pokeplan.ui.plan.TaskPage(model, task, onFocus = if (focusTab) ({ t -> focusOn(model, t) }) else null)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PlanPage(model: AppModel, section: PlanSection?, focusTab: Boolean, openPokemon: (String) -> Unit) {
    val back = { model.backOr { model.planSection = null } }
    when (section) {
        null -> {
            val toModules = { model.module = null }
            BackHandler(enabled = true, onBack = toModules)
            PlanHome(model, focusTab, toModules, openPokemon)
        }
        PlanSection.FOCUS -> {
            BackHandler(enabled = true, onBack = back)
            FocusScreen(model, openPokemon, onBack = back)
        }
        PlanSection.NOTES -> {} // Full screen, drawn over the tabs by the app (NotesFullScreen).
        else -> PlanView(model, section, onBack = back, open = { model.planSection = it }, onFocus = if (focusTab) ({ t -> focusOn(model, t) }) else null)
    }
}

/** PLAN's menu: its three domains (owner, 22 December 2026), tasks (with Focus), events and notes. */
@Composable
internal fun PlanMenuKey(model: AppModel, page: (@Composable (close: () -> Unit) -> Unit)? = null) {
    val open = planTasks(model).count { it.isOpen }
    val tint = ModuleAccent.PLAN.accent
    val sections = listOf(
        MenuEntry(PlanSection.TASKS.name, PlanSection.TASKS.icon, PlanSection.TASKS.label, badge = if (model.data.focus != null) 1 else 0, tint = tint, count = if (open > 0) "$open" else ""),
        MenuEntry(PlanSection.CALENDAR.name, PlanSection.CALENDAR.icon, PlanSection.CALENDAR.label, tint = tint),
        MenuEntry(PlanSection.NOTES.name, PlanSection.NOTES.icon, PlanSection.NOTES.label, tint = tint),
        MenuEntry(PlanSection.SETTINGS.name, PlanSection.SETTINGS.icon, PlanSection.SETTINGS.label, tint = app.pokeplan.ui.theme.Pixel.InkSoft),
    )
    val current = model.planSection.let { if (it == PlanSection.FOCUS) PlanSection.TASKS else it }
    ModuleMenuKey(model, Module.PLAN, sections, current?.name, page) { key -> model.planSection = key?.let(PlanSection::valueOf) }
}

@Composable
private fun PlanHome(model: AppModel, focusTab: Boolean, onBack: () -> Unit, openPokemon: (String) -> Unit) {
    val data = model.data
    val store = model.store
    val session = data.focus
    val open = planTasks(model).count { it.isOpen }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            Module.PLAN.label, mark = { ModuleMark(Module.PLAN) }, onBack = onBack, color = Module.PLAN.look.header,
            trailing = { PlanMenuKey(model) },
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).pageFrame(),
            verticalArrangement = Arrangement.spacedBy(Spacing.L),
        ) {
            TodayStack(
                scene = {
                    ModuleLeadStage(model, Module.PLAN, data.player.planLead, store.moduleEvent(null), resting = session != null, openPokemon = openPokemon, scene = "fa-sky-blue-plains", height = app.pokeplan.ui.theme.Sizes.TodayScene, keep = 166f / 336f)
                    FirstRecordEgg(model, app.pokeplan.app.Tutorials.PLAN_FOCUS, model.data.tasks.count { it.completedAtMillis != null })
                },
                today = { app.pokeplan.ui.plan.PlanToday(model, focusTab) },
                lines = {
                    QuickFillEntry(model, Module.PLAN, line = true)
                    app.pokeplan.ui.pokemon.MethodPanel(model, app.pokeplan.core.life.LifeModule.PLAN, line = true, found = false)
                },
                party = { PlanPartyPanel(model, openPokemon) },
                found = { app.pokeplan.ui.pokemon.MethodPanel(model, app.pokeplan.core.life.LifeModule.PLAN, found = true) },
            )
        }
    }
}

/** The views of the tasks domain: the list and Focus. PLAN has no Goals (owner, 22 December 2026; REP-156): saved goals are kept, not shown. */
@Composable
internal fun TaskDomainPills(model: AppModel, focusTab: Boolean) {
    val views = listOfNotNull(PlanSection.TASKS, PlanSection.FOCUS.takeIf { focusTab })
    if (views.size < 2) return
    PageTabs(views, model.planSection ?: PlanSection.TASKS, { it.label }) { model.planSection = it }
}
