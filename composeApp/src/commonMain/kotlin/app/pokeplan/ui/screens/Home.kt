package app.pokeplan.ui.screens

import app.pokeplan.ui.overlayRoom
import app.pokeplan.ui.theme.TickButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.ModuleAccent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.pokeplan.care.Visitors
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.reward.Reward
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.Sprite
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import app.pokeplan.ui.theme.PixelBar
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import app.pokeplan.ui.WhatsNew
import app.pokeplan.ui.AppVersion
import androidx.compose.ui.semantics.semantics
import app.pokeplan.ui.theme.spoken
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import app.pokeplan.ui.theme.FrameTone
import app.pokeplan.ui.SceneImage
import app.pokeplan.ui.theme.RegionLook
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.pokeplan.app.BuddyReaction
import app.pokeplan.app.BuddyScene
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.reward.Feature
import app.pokeplan.core.reward.TrainerRank
import app.pokeplan.plan.FocusRules
import app.pokeplan.plan.MiniQuest
import app.pokeplan.plan.Task
import app.pokeplan.plan.EventCompanions
import app.pokeplan.world.WorldSim
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.describe
import app.pokeplan.ui.isWorldSource
import app.pokeplan.ui.Acquisition
import app.pokeplan.ui.acquisitionOfSource
import app.pokeplan.ui.Place
import app.pokeplan.ui.theme.ExpBar
import app.pokeplan.ui.theme.ListRow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.dialogueBox
import app.pokeplan.ui.theme.frameToneOf
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.RankBadge
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import androidx.compose.foundation.layout.Spacer
import app.pokeplan.ui.theme.StairShape
import app.pokeplan.ui.theme.dialogueFillInsetY
import app.pokeplan.ui.theme.dialogueFillInsetX
import app.pokeplan.ui.theme.StatChip
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.care.CareSection
import app.pokeplan.ui.heal.HealSection
import app.pokeplan.app.world.worldReport
import app.pokeplan.ui.care.MoodKeys
import app.pokeplan.ui.plan.taskMeta
import app.pokeplan.base.BaseRules
import app.pokeplan.base.ChoreState
import app.pokeplan.base.DueState
import app.pokeplan.heal.HealRules
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.OccurrenceState
import app.pokeplan.plan.Rank
import app.pokeplan.plan.TaskViews
import app.pokeplan.ui.base.BaseSection
import app.pokeplan.ui.link.LinkSection
import app.pokeplan.ui.mint.MintSection
import app.pokeplan.ui.mint.mintSubtitle
import app.pokeplan.ui.world.WorldSection
import app.pokeplan.world.Dungeons
import androidx.compose.runtime.key

@Composable
fun HomeScreen(model: AppModel, openPokemon: (String) -> Unit = {}, go: (Place) -> Unit) {
    val store = model.store
    val data = model.data
    val points = data.player.trainerPoints
    // Every time Home opens (owner, 27 November 2026): ask for the newest build, so the "Update" cue on Me and the notification stay current.
    LaunchedEffect(Unit) { if (model.updates != null) model.checkForUpdate() }

    Column(Modifier.fillMaxSize()) {
        // The buddy's scene covers the whole header (owner, 5 December 2026); the name, rank bar and chips sit over it on a translucent chrome panel, and the buddy stands in the part below.
        val hasBuddy = data.player.buddy != null
        Box(Modifier.fillMaxWidth().clip(StairShape(intArrayOf(4, 2, 1, 0), roundTop = false))) {
            if (hasBuddy) HomeBuddyStage(model, compact = true, flush = true, modifier = Modifier.matchParentSize()) { data.player.buddyId?.let(openPokemon) }
            Column {
                ScreenHeader(
                    title = data.trainerName,
                    subtitle = TrainerRank.nameFor(points) + data.activeDays.size.let { if (it > 0) ", $it active day${if (it == 1) "" else "s"}" else "" },
                    color = if (hasBuddy) Pixel.Scrim.copy(alpha = 0.38f) else Pixel.Chrome,
                    chromeColor = Pixel.Chrome,
                    footer = { RankProgress(points) },
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                            if (store.sees(Feature.COINS)) StatChip("${data.player.coins}", { ItemIcon("amulet-coin", size = 28.dp, description = "Poké") })
                        }
                    },
                )
                if (hasBuddy) Spacer(Modifier.fillMaxWidth().height(HEADER_BUDDY_ROOM))
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(model.homeScroll).pageFrame().overlayRoom(),
            verticalArrangement = Arrangement.spacedBy(Spacing.L),
        ) {
            when (dueNotice(model)) {
                HomeNotice.WelcomeBack -> WelcomeBackCard(model)
                HomeNotice.RankUp -> RankUpCard(model)
                HomeNotice.WhatsNew -> WhatsNewCard(model)
                null -> {}
            }
            RewardBox(model)
            TodayCard(model, go)
            OnThisDayCard(model)
            QuickFillHomeCard(model)
            ModuleCards(model, go)
            QuickActionsCard(model, go)

            if (store.sees(Feature.MINI_QUESTS)) MiniQuestsCard(model, go)
            RecentCard(model, go)
        }
    }
}

@Composable
private fun RegionCard(
    name: String, icon: String, look: RegionLook, darkness: Float, lead: OwnedPokemon?, status: String?,
    still: Boolean, onOpen: () -> Unit, step: @Composable () -> Unit,
) {
    val shape = DialogueShape
    val fillX = dialogueFillInsetX()
    val edge = 2.dp
    Column(Modifier.fillMaxWidth().dialogueBox(tone = frameToneOf(look.accent).let { FrameTone(edge = lerp(look.accent, Color.White, 0.2f), band = it.band, deep = it.deep) }).padding(bottom = dialogueFillInsetY())) {
        // The module's header band: its colour, icon and name, flush with the frame (it covers the frame's inner rings and stops at the outer edge line).
        Row(
            Modifier.fillMaxWidth().padding(start = edge, end = edge, top = edge).clip(StairShape(intArrayOf(1, 0), roundBottom = false))
                .background(look.header)
                .clickable(onClickLabel = "Open $name", role = Role.Button, onClick = onOpen).padding(horizontal = Spacing.BoxX, vertical = Spacing.S),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            ItemIcon(icon, size = Sizes.Icon, description = null)
            PixelTitle(name, Modifier.weight(1f), large = true, onLight = false)
            Text("›", style = MaterialTheme.typography.titleLarge, color = Color.White)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = fillX).clickable(onClickLabel = "Open $name", role = Role.Button, onClick = onOpen).padding(horizontal = Spacing.BoxX, vertical = Spacing.S),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            val window = PixelShape
            Box(Modifier.size(48.dp).clip(window).border(Sizes.Hairline, Pixel.Border, window), contentAlignment = Alignment.BottomCenter) {
                SceneImage(look.scene, Modifier.matchParentSize(), darkness)
                if (lead != null) AnimatedSprite(lead.form.id, lead.isShiny, lead.nickname, size = 44.dp, animate = !still, ground = 2.dp, cosmetic = CosmeticForms.artKey(lead))
                else ItemIcon(icon, size = Sizes.Icon, description = null, modifier = Modifier.align(Alignment.Center))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                if (lead != null) Text(leadLine(lead), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 2)
                if (status != null) Text(status, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = fillX + Spacing.S).height(1.dp).background(Pixel.Border))
        // A Column, not a Box: a card with a main step and live lines must stack its rows, never draw them on top of each other.
        Column(Modifier.fillMaxWidth().padding(horizontal = fillX + Spacing.BoxX, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) { step() }
    }
}

@Composable
private fun StepRow(text: String, action: String?, color: Color = Pixel.Green, lead: @Composable () -> Unit = {}, onClick: () -> Unit = {}) {
    if (LocalDensity.current.fontScale > 1.3f) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                lead()
                Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            }
            if (action != null) PixelButton(action, onClick, Modifier.fillMaxWidth(), color = color, compact = true)
        }
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        lead()
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        if (action != null) PixelButton(action, onClick, color = color, compact = true)
    }
}

private fun leadLine(p: OwnedPokemon) = "${p.nickname}, Lv. ${p.level}"

/** One module on Home: how urgent it is, the status it shows, and the one thing worth doing from here. */
private data class ModuleConcern(
    val module: Module,
    val severity: Int,
    val status: String?,
    val step: String,
    val action: String? = null,
    val actionTone: Color = Pixel.Green,
    val rank: Rank? = null,
    /** The module's live, time-sensitive lines ([HomeOpportunities]), one row each under the main step. */
    val live: List<HomeLiveLine> = emptyList(),
    // Last, so a trailing lambda at a call site is the action.
    val onAction: () -> Unit = {},
)

/** The part of the Home header left clear of text for the buddy to stand in. */
private val HEADER_BUDDY_ROOM = 112.dp

private const val SOON_DAYS = 3
private const val LINK_DATES_DAYS = 7

private fun countOf(n: Int, one: String, many: String) = if (n == 1) "1 $one" else "$n $many"

private fun placeOf(module: Module): Place = when (module) {
    Module.PLAN -> Place.PLAN
    Module.MINT -> Place.MINT
    Module.BASE -> Place.BASE
    Module.CARE -> Place.CARE
    Module.HEAL -> Place.HEAL
    Module.LINK -> Place.LINK
    Module.WORLD -> Place.WORLD
}

@Composable
private fun ModuleCards(model: AppModel, go: (Place) -> Unit) {
    val darkness = BuddyScene.darkness(model.store.now.hour, model.store.now.minute)
    // Built in the canonical order, then a stable sort puts the modules with something due first.
    val live = liveLines(model)
    fun from(module: Module): (Place) -> Unit = go
    val concerns = listOf(
        planConcern(model, from(Module.PLAN)),
        mintConcern(model, from(Module.MINT)),
        baseConcern(model, from(Module.BASE)),
        careConcern(model, from(Module.CARE)),
        healConcern(model, from(Module.HEAL)),
        linkConcern(model, from(Module.LINK)),
        worldConcern(model, from(Module.WORLD)),
    ).filter { model.uses(it.module) }.map { concern ->
        val lines = live[concern.module].orEmpty()
        if (lines.isEmpty()) concern else concern.copy(severity = maxOf(concern.severity, HomeOpportunities.severityOf(lines.first())), live = lines)
    }.sortedByDescending { it.severity }
    // The mock-up's split: what needs you first under one counted header, the quiet modules behind a closed one.
    val (urgent, quiet) = concerns.partition { it.severity > 0 }
    if (urgent.isNotEmpty()) SectionLabel("Needs attention (${urgent.size})", icon = "town-map")
    urgent.forEach { concern -> key(concern.module.name) { ModuleCard(model, concern, darkness, go) } }
    if (quiet.isNotEmpty()) {
        app.pokeplan.ui.theme.Accordion("All quiet", count = quiet.size, memory = model.homeOpen) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
                quiet.forEach { concern -> key(concern.module.name) { ModuleCard(model, concern, darkness, go) } }
            }
        }
    }
}

/** The daily overview across modules (owner, 4 December 2026): one row per thing today that has something in it, each opening its module. */
@Composable
private fun TodayCard(model: AppModel, go: (Place) -> Unit) {
    val store = model.store
    val data = model.data
    // A module the player does not use (9A) adds no Today row, as a locked one does not.
    val locked = data.settings.lockedModules + data.settings.hiddenModules
    val day = store.today
    val mintOn = Module.MINT.name !in locked && !model.mintData.settings.gate
    val money = if (mintOn) MintRules.upcoming(model.mintData, day, 0).filter { it.state == OccurrenceState.DUE || it.state == OccurrenceState.OVERDUE } else emptyList()
    val baseOn = Module.BASE.name !in locked
    val overview = if (baseOn) BaseRules.overview(model.baseData, day) else null
    val careOn = Module.CARE.name !in locked && model.careReady
    val routines = if (careOn) model.care.todayRoutines() else emptyList()
    val healOn = Module.HEAL.name !in locked && model.healReady
    val linkOn = Module.LINK.name !in locked && model.linkReady
    val world = data.world
    val facts = TodayFacts(
        tasksDone = store.doneToday(), tasksOpen = if (Module.PLAN.name in locked) null else store.openTodayTasks().size,
        eventsToday = if (Module.PLAN.name in locked) null else data.events.sumOf { it.occurrences(day, day).size },
        budget = if (mintOn && model.mintData.accounts.any { it.status == app.pokeplan.mint.AccountStatus.ACTIVE }) mintSubtitle(model) else null,
        billsDue = if (mintOn) money.count { !it.bill.income } else null, incomeDue = if (mintOn) money.count { it.bill.income } else null,
        choresDue = overview?.let { o -> o.chores.count { it.state == ChoreState.DUE || it.state == ChoreState.OVERDUE } + o.maintenance.count { it.state == DueState.DUE || it.state == DueState.OVERDUE } },
        routinesDone = routines.count { it.doneOn(model.care.today) }, routinesTotal = if (careOn) routines.size else null,
        journalWritten = if (careOn) model.care.diaryToday() != null else null,
        dreamers = if (careOn && model.care.befriendsLeft() > 0) Visitors.meadow(model.careData.visitors).count { model.care.canVisit(it) } else null,
        waterMl = if (healOn) HealRules.hydrationOn(model.healData, day) ?: 0 else null, waterTargetMl = if (healOn) model.healData.settings.hydrationTargetMl else null,
        followUps = if (linkOn) model.link.dueNow().size else null, dates = if (linkOn) model.link.upcoming(LINK_DATES_DAYS).size else null,
        safariVisits = if (linkOn && model.link.safariOn) model.linkData.people.count { p -> model.link.safariPool(p.id).isNotEmpty() && model.link.safariReady(p.id) && !model.link.safariToday(p.id).visited } else null,
        teamsOut = if (Module.WORLD.name in locked) 0 else world.teams.count { it.expedition != null }, jobsReady = if (Module.WORLD.name in locked) 0 else world.missions.count { it.done },
    )
    val rows = HomeToday.rows(facts)
    // One section (owner, 7 December 2026): the Today rows, then under a thin divider the day or week agenda.
    val ahead = rememberAgendaAhead(model)
    val agendaOn = ahead.values.any { it.isNotEmpty() }
    if (rows.isEmpty() && !agendaOn) return
    TextBox {
        app.pokeplan.ui.theme.Accordion("Today", count = if (rows.isEmpty()) ahead[day].orEmpty().size else rows.size, startOpen = true, memory = model.homeOpen) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                // What to do comes first; the counts are a small block under it (owner, 22 December 2026: 2A).
                AgendaContent(model, ahead)
                if (rows.isNotEmpty() && agendaOn) Box(Modifier.fillMaxWidth().height(1.dp).background(Pixel.Border))
                rows.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        pair.forEach { row -> key(row.label) { TodayCount(row, Modifier.weight(1f)) { openToday(model, go, row) } } }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** One count of the day, half the box wide: its name over its number, tapping opens its place. */
@Composable
private fun TodayCount(row: TodayRow, modifier: Modifier, onOpen: () -> Unit) {
    Row(
        modifier.defaultMinSize(minHeight = Spacing.Target).clip(PixelShape).clickable(onClickLabel = "Open ${row.label}", role = Role.Button, onClick = onOpen),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        ItemIcon(row.module.icon, size = Sizes.IconS, description = null)
        Column(Modifier.weight(1f)) {
            Text(row.label, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Text(row.value, style = MaterialTheme.typography.bodyLarge, color = if (row.done) Pixel.Green else Pixel.Ink)
        }
    }
}

private fun openToday(model: AppModel, goTo: (Place) -> Unit, row: TodayRow) {
    val go = goTo
    when (row.label) {
        "Calendar" -> openLive(model, go, HomeLiveAction.PLAN_CALENDAR)
        "Bills" -> { go(Place.MINT); model.mintPlansTab = 1; model.mintSection = MintSection.PLANS }
        "Chores" -> { go(Place.BASE); model.baseSection = BaseSection.CHORES }
        "Routines" -> { go(Place.CARE); model.careSection = CareSection.ROUTINES }
        "Journal" -> { go(Place.CARE); model.reflectJournal = true; model.careSection = CareSection.DREAM }
        "Dream World" -> openLive(model, go, HomeLiveAction.CARE_DREAM)
        "Follow-ups" -> { go(Place.LINK); app.pokeplan.ui.link.openReminders(model, dates = model.link.dueNow().isEmpty()) }
        "Friend Safari" -> openLive(model, go, HomeLiveAction.LINK_SAFARI)
        "Teams" -> { go(Place.WORLD); model.worldSection = WorldSection.TEAMS }
        else -> go(placeOf(row.module))
    }
}

@Composable
private fun ModuleCard(model: AppModel, concern: ModuleConcern, darkness: Float, go: (Place) -> Unit) {
    RegionCard(
        concern.module.label, concern.module.icon, concern.module.look, darkness, leadOf(model, concern.module),
        concern.status, still = model.data.settings.reduceMotion,
        onOpen = { go(placeOf(concern.module)) },
    ) {
        StepRow(concern.step, concern.action, concern.actionTone, lead = { concern.rank?.let { RankBadge(it) } }, onClick = concern.onAction)
        concern.live.forEach { line -> key(line.id) { StepRow(line.text, line.action, Pixel.InkSoft, onClick = { openLive(model, go, line.kind) }) } }
    }
}

private fun leadOf(model: AppModel, module: Module): OwnedPokemon? {
    val player = model.data.player
    return when (module) {
        Module.PLAN -> player.planLead
        Module.MINT -> player.mintLead
        Module.BASE -> player.baseLead
        Module.CARE -> player.careLead
        Module.HEAL -> player.healLead
        Module.LINK -> player.linkLead
        Module.WORLD -> {
            val world = model.data.world
            val team = world.teams.firstOrNull { it.expedition != null } ?: world.teams.firstOrNull { it.members.isNotEmpty() }
            team?.members?.firstNotNullOfOrNull { id -> player.pokemon.firstOrNull { it.id == id } }
        }
    }
}

private fun planConcern(model: AppModel, go: (Place) -> Unit): ModuleConcern {
    val store = model.store
    val data = model.data
    val open = store.openTodayTasks()
    val next = open.firstOrNull { it.id == data.pickedTaskId } ?: open.firstOrNull()
    val doneToday = store.doneToday()
    val total = doneToday + open.size
    val overdue = TaskViews.overdue(data.tasks, store.now).size
    val status = if (total == 0) null else "$doneToday of $total tasks done today"
    return when {
        data.focus != null -> ModuleConcern(Module.PLAN, if (overdue > 0) 3 else 2, status, "An egg is incubating", "Open", ModuleAccent.PLAN.accent) { go(Place.FOCUS) }
        next != null -> ModuleConcern(Module.PLAN, if (overdue > 0) 3 else 2, status, next.title, "Done", Pixel.Green, next.rank) { model.completeTask(next.id) }
        doneToday > 0 -> ModuleConcern(Module.PLAN, 0, status, "All done for today", "Open", ModuleAccent.PLAN.accent) { go(Place.PLAN) }
        else -> ModuleConcern(Module.PLAN, 0, null, "Nothing planned for today", "Add a task", ModuleAccent.PLAN.accent) { model.addTaskRequested = true; go(Place.PLANNER) }
    }
}

private fun mintConcern(model: AppModel, go: (Place) -> Unit): ModuleConcern {
    val data = model.mintData
    val today = model.store.today
    if (data.settings.gate) return ModuleConcern(Module.MINT, 0, null, "Locked", "Open", ModuleAccent.MINT.accent) { go(Place.MINT) }
    val due = MintRules.upcoming(data, today, 0).count { !it.bill.income && (it.state == OccurrenceState.DUE || it.state == OccurrenceState.OVERDUE) }
    val soon = MintRules.upcoming(data, today, SOON_DAYS).filter { !it.bill.income && it.state == OccurrenceState.UPCOMING }
    val bills = { go(Place.MINT); model.mintPlansTab = 1; model.mintSection = MintSection.PLANS }
    val summary = mintSubtitle(model)
    val soonStep = if (soon.size == 1) {
        val days = today.daysUntil(soon.first().payDay)
        "1 bill due ${if (days <= 1) "tomorrow" else "in $days days"}"
    } else {
        countOf(soon.size, "bill", "bills") + " due within $SOON_DAYS days"
    }
    return when {
        due > 0 -> ModuleConcern(Module.MINT, 3, summary, "${countOf(due, "bill", "bills")} to settle", "Settle", ModuleAccent.MINT.accent) { bills() }
        soon.isNotEmpty() -> ModuleConcern(Module.MINT, 2, summary, soonStep, "Settle", ModuleAccent.MINT.accent) { bills() }
        else -> ModuleConcern(Module.MINT, 0, summary, "No bills due", "Open", ModuleAccent.MINT.accent) { go(Place.MINT) }
    }
}

private fun baseConcern(model: AppModel, go: (Place) -> Unit): ModuleConcern {
    val data = model.baseData
    if (Module.BASE.name in model.data.settings.lockedModules) return ModuleConcern(Module.BASE, 0, null, "Locked", "Open", ModuleAccent.BASE.accent) { go(Place.BASE) }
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
        overdue > 0 -> ModuleConcern(Module.BASE, 3, null, parts + if (overdue == total) " overdue" else " due", "Open", ModuleAccent.BASE.accent) { openSection() }
        dueToday > 0 -> ModuleConcern(Module.BASE, 2, null, "$parts due", "Open", ModuleAccent.BASE.accent) { openSection() }
        total > 0 -> ModuleConcern(Module.BASE, 2, null, "$parts due soon", "Open", ModuleAccent.BASE.accent) { openSection() }
        else -> ModuleConcern(Module.BASE, 0, null, "Nothing due today", "Open", ModuleAccent.BASE.accent) { go(Place.BASE) }
    }
}

private fun careConcern(model: AppModel, go: (Place) -> Unit): ModuleConcern {
    if (Module.CARE.name in model.data.settings.lockedModules) return ModuleConcern(Module.CARE, 0, null, "Locked", "Open", ModuleAccent.CARE.accent) { go(Place.CARE) }
    val careData = model.careData
    if (!model.careReady) return ModuleConcern(Module.CARE, 0, null, "Opening…", "Open", ModuleAccent.CARE.accent) { go(Place.CARE) }
    val care = model.care
    val today = care.todayRoutines()
    val done = today.count { it.doneOn(care.today) }
    val next = today.firstOrNull { !it.doneOn(care.today) }
    val status = if (today.isEmpty()) null else "$done of ${today.size} routines today"
    val openPractice = { calm: Boolean -> go(Place.CARE); model.careSection = if (calm) CareSection.CALM else CareSection.ROUTINES }
    return when {
        next != null -> ModuleConcern(Module.CARE, 2, status, next.title, "Done", Pixel.Green) { model.effect(Sfx.SELECT); model.haptic(); care.completeRoutine(next.id) }
        today.isNotEmpty() -> ModuleConcern(Module.CARE, 0, status, "Routines done for today", "Calm break", ModuleAccent.CARE.accent) { openPractice(true) }
        careData.routines.none { !it.archived } -> ModuleConcern(Module.CARE, 0, null, "No routines yet", "Add routine", ModuleAccent.CARE.accent) { openPractice(false) }
        else -> ModuleConcern(Module.CARE, 0, null, "No routines today", "Calm break", ModuleAccent.CARE.accent) { openPractice(true) }
    }
}

private fun healConcern(model: AppModel, go: (Place) -> Unit): ModuleConcern {
    if (Module.HEAL.name in model.data.settings.lockedModules) return ModuleConcern(Module.HEAL, 0, null, "Locked", "Open", ModuleAccent.HEAL.accent) { go(Place.HEAL) }
    val data = model.healData
    if (!model.healReady) return ModuleConcern(Module.HEAL, 0, null, "Opening…", "Open", ModuleAccent.HEAL.accent) { go(Place.HEAL) }
    val ml = HealRules.hydrationOn(data, model.store.today)
    val target = data.settings.hydrationTargetMl
    val step = when {
        ml == null -> "No water logged today"
        target != null -> "${waterText(ml)} of ${waterText(target)}"
        else -> "${waterText(ml)} so far"
    }
    val behind = target != null && (ml ?: 0) < target
    return ModuleConcern(Module.HEAL, if (behind) 1 else 0, null, step, "+250 ml", ModuleAccent.HEAL.accent) {
        model.heal.logDrink(250); model.haptic(); model.effect(Sfx.HEAL)
    }
}

private fun waterText(ml: Int): String = if (ml >= 1000) HealRules.format(ml / 1000.0) + " L" else "$ml ml"

private fun linkConcern(model: AppModel, go: (Place) -> Unit): ModuleConcern {
    if (Module.LINK.name in model.data.settings.lockedModules) return ModuleConcern(Module.LINK, 0, null, "Locked", "Open", ModuleAccent.LINK.accent) { go(Place.LINK) }
    model.linkData
    if (!model.linkReady) return ModuleConcern(Module.LINK, 0, null, "Opening…", "Open", ModuleAccent.LINK.accent) { go(Place.LINK) }
    val due = model.link.dueNow()
    val dates = model.link.upcoming(LINK_DATES_DAYS)
    val step = buildList {
        if (due.isNotEmpty()) add("${countOf(due.size, "follow-up", "follow-ups")} due")
        if (dates.isNotEmpty()) add("${countOf(dates.size, "date", "dates")} this week")
    }.joinToString(", ").ifEmpty { "No follow-ups due" }
    val openSection = {
        go(Place.LINK)
        if (due.isNotEmpty() || dates.isNotEmpty()) app.pokeplan.ui.link.openReminders(model, dates = due.isEmpty())
    }
    return when {
        due.isNotEmpty() -> ModuleConcern(Module.LINK, 3, null, step, "Open", ModuleAccent.LINK.accent) { openSection() }
        dates.isNotEmpty() -> ModuleConcern(Module.LINK, 1, null, step, "Open", ModuleAccent.LINK.accent) { openSection() }
        else -> ModuleConcern(Module.LINK, 0, null, "No follow-ups due", "Open", ModuleAccent.LINK.accent) { go(Place.LINK) }
    }
}

private fun worldConcern(model: AppModel, go: (Place) -> Unit): ModuleConcern {
    val world = model.data.world
    val trips = world.teams.mapNotNull { it.expedition }
    val openSection = { section: WorldSection? ->
        go(Place.WORLD)
        model.worldSection = section
    }
    return when {
        trips.isNotEmpty() -> {
            // One line per pursuit that has a team out: where it is, and how far a ladder has got.
            val lines = trips.map { trip -> tripLine(world, trip) }
            val kinds = trips.groupingBy { it.job }.eachCount()
            val status = if (trips.size == 1) "1 team out" else "${trips.size} teams out: " + kinds.entries.joinToString(", ") { (job, n) -> "$n ${job.label.lowercase()}" }
            ModuleConcern(
                Module.WORLD, 1, status, lines.first() + if (lines.size > 1) ", and ${lines.size - 1} more" else "",
                "Open", ModuleAccent.WORLD.accent,
            ) { openSection(WorldSection.TEAMS) }
        }
        else -> ModuleConcern(Module.WORLD, 0, null, "Send a team exploring, gathering or battling", "Open", ModuleAccent.WORLD.accent) { go(Place.WORLD) }
    }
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

private fun openLive(model: AppModel, go: (Place) -> Unit, kind: HomeLiveAction) {
    when (kind) {
        HomeLiveAction.WORLD_REPORT -> go(Place.WORLD)
        HomeLiveAction.WORLD_BOARD -> { go(Place.WORLD); model.worldExploreGuild = true; model.worldSection = WorldSection.EXPLORE }
        HomeLiveAction.WORLD_FINDS -> { go(Place.WORLD); model.worldSection = WorldSection.BAG }
        HomeLiveAction.MINT_OUTBREAK, HomeLiveAction.MEET_MINT -> go(Place.MINT)
        HomeLiveAction.MEET_PLAN -> { go(Place.PLAN); model.planSection = null }
        HomeLiveAction.MEET_CARE -> { go(Place.CARE); model.careSection = null }
        HomeLiveAction.MEET_HEAL -> { go(Place.HEAL); model.healSection = null }
        HomeLiveAction.MEET_BASE -> { go(Place.BASE); model.baseSection = null }
        HomeLiveAction.MEET_LINK -> { go(Place.LINK); model.linkSection = null }
        HomeLiveAction.CARE_DREAM -> { go(Place.CARE); model.careSection = CareSection.DREAM }
        HomeLiveAction.LINK_SAFARI -> { go(Place.LINK); model.linkSection = LinkSection.PEOPLE }
        HomeLiveAction.PLAN_CALENDAR -> { go(Place.PLAN); model.planSection = PlanSection.CALENDAR }
    }
}

/** The module actions worth one tap from Home. Closed by default (12B): one title opens the compact action row. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun QuickActionsCard(model: AppModel, go: (Place) -> Unit) {
    model.careData; model.healData
    val locked = model.data.settings.lockedModules
    val mood = if (Module.CARE.name in locked || !model.careReady) -1 else model.care.diaryToday()?.mood
    val needsCheckIn = Module.CARE.name !in locked && model.careReady && model.care.diaryToday() == null
    val routine = if (Module.CARE.name !in locked && model.careReady) model.care.todayRoutines().firstOrNull { !it.doneOn(model.care.today) } else null
    val shortcuts = 1 + (if (Module.MINT.name !in locked && !model.mintData.settings.gate) 1 else 0) + (if (Module.CARE.name !in locked) (if (needsCheckIn) 2 else 1) else 0) +
        (if (Module.HEAL.name !in locked) 2 else 0) + (if (Module.BASE.name !in locked) 1 else 0) + (if (Module.LINK.name !in locked) 2 else 0)
    TextBox {
        app.pokeplan.ui.theme.Accordion("Quick actions", count = shortcuts, memory = model.homeOpen) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelButton("Add task", { model.addTaskRequested = true; go(Place.PLANNER) }, color = ModuleAccent.PLAN.accent, compact = true)
                    if (Module.MINT.name !in locked && !model.mintData.settings.gate) {
                        PixelButton("Add expense", { go(Place.MINT); model.mintSection = MintSection.ACTIVITY }, color = Pixel.InkSoft, compact = true)
                    }
                    if (Module.CARE.name !in locked) {
                        PixelButton("Routine", {
                            if (!model.careReady) return@PixelButton
                            val next = model.care.todayRoutines().firstOrNull { !it.doneOn(model.care.today) }
                            if (next != null) { model.effect(Sfx.SELECT); model.haptic(); model.care.completeRoutine(next.id); model.say("Routine done: ${next.title}."); model.offerUndo("Done: ${next.title}") { model.care.undoRoutine(next.id) } } else { go(Place.CARE); model.careSection = CareSection.ROUTINES }
                        }, color = Pixel.InkSoft, compact = true)
                        if (needsCheckIn) PixelButton("Check in", { go(Place.CARE); model.reflectJournal = false; model.careSection = CareSection.DREAM }, color = Pixel.InkSoft, compact = true)
                    }
                    if (Module.HEAL.name !in locked) {
                        PixelButton("+250 ml", { if (!model.healReady) return@PixelButton; val before = model.healData; model.heal.logDrink(250); model.haptic(); model.effect(Sfx.HEAL); model.say("Water logged."); model.offerUndo("Water logged") { model.heal.restore(before) } }, color = Pixel.InkSoft, compact = true)
                        PixelButton("Log health", { go(Place.HEAL); model.healReadingGroup = null; model.healPeriodOpen = false; model.healSection = null }, color = Pixel.InkSoft, compact = true)
                    }
                    if (Module.BASE.name !in locked) PixelButton("Add chore", { go(Place.BASE); model.baseSection = BaseSection.CHORES }, color = Pixel.InkSoft, compact = true)
                    if (Module.LINK.name !in locked) PixelButton("Add person", { go(Place.LINK); app.pokeplan.ui.link.addPersonNow(model) }, color = Pixel.InkSoft, compact = true)
                    if (Module.LINK.name !in locked) PixelButton("Add memory", { go(Place.LINK); app.pokeplan.ui.link.addMemoryNow(model) }, color = Pixel.InkSoft, compact = true)
                }
                if (mood != -1) MoodKeys(mood) { model.care.setMood(it); model.haptic() }
                RestDayRow(model)
            }
        }
    }
}

private const val RECENT_SHOWN = 4

@Composable
private fun RecentCard(model: AppModel, go: (Place) -> Unit) {
    val store = model.store
    val entries = model.data.rewardLog.filter { it.seen }.takeLast(RECENT_SHOWN).reversed()
    if (entries.isEmpty()) return
    TextBox { app.pokeplan.ui.theme.Accordion("Recently", count = entries.size, startOpen = true, memory = model.homeOpen) { Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
    entries.forEach { entry ->
        val hatched = entry.rewards.filterIsInstance<Reward.Hatched>().firstOrNull()?.pokemon
        val owned = hatched?.let { h -> model.data.player.pokemon.firstOrNull { it.id == h.id } }
        ListRow(
            lead = {
                Box(Modifier.size(Spacing.Target), contentAlignment = Alignment.Center) {
                    if (hatched != null) Sprite(hatched.form.id, hatched.isShiny, hatched.nickname, size = Spacing.Target, cosmetic = CosmeticForms.artKey(hatched))
                    else entry.rewards.firstNotNullOfOrNull { it.iconItem() }?.let { ItemIcon(it, size = Sizes.Icon, description = null) }
                }
            },
            onClick = owned?.let { p -> { model.openPokemonId = p.id; go(Place.COLLECTION) } },
            onClickLabel = owned?.let { "Open ${it.nickname}" },
        ) {
            Text(if (hatched != null) "${hatched.nickname} ${if (isWorldSource(entry.source)) "joined you" else when (acquisitionOfSource(entry.source)) { Acquisition.ARRIVAL -> "arrived"; Acquisition.FIELD -> "was found"; Acquisition.LEDGER -> "was catalogued"; Acquisition.HABITAT -> "settled in"; Acquisition.POSTCARD -> "was delivered"; Acquisition.SAFARI -> "was met"; Acquisition.EGG -> "hatched" }}" else entry.source, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
            val what = if (hatched != null) entry.source else entry.rewards.take(2).joinToString(", ") { it.describe() }
            Text(listOf(what, daysAgo(store.today, store.dayOf(entry.atMillis))).filter { it.isNotEmpty() }.joinToString(", "), style = MaterialTheme.typography.bodyMedium, maxLines = 2)
        }
    } } } }
}

private fun daysAgo(today: LocalDate, day: LocalDate): String = when (val n = day.daysUntil(today)) {
    0 -> "today"
    1 -> "yesterday"
    else -> "$n days ago"
}

@Composable
fun HomeBuddyStage(model: AppModel, compact: Boolean = false, flush: Boolean = false, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val store = model.store
    val data = model.data
    val buddy = data.player.buddy ?: return
    BuddyStage(
        buddy = buddy, scene = BuddyScene.of(buddy.form.types), darkness = BuddyScene.darkness(store.now.hour, store.now.minute),
        progress = store.levelProgress(buddy), event = store.buddyEvent(),
        calm = data.settings.reduceMotion, resting = data.focus != null,
        onPet = { avoid -> store.pet(); model.cry(buddy); BuddyReaction.pet(buddy, store.now.hour, avoid = avoid) },
        onOpen = onOpen, onHaptic = { model.haptic() }, onEvent = { model.cry(buddy) },
        celebrated = model.celebratedAt, onCelebrated = { model.celebratedAt = it }, compact = compact, flush = flush, modifier = modifier,
    )
}

@Composable
internal fun NextUp(
    task: Task, onDone: () -> Unit, onFocus: (() -> Unit)?, onChoose: (() -> Unit)?,
    picked: Boolean = false, day: kotlinx.datetime.LocalDate? = null, boxed: Boolean = true,
) {
    // `boxed = false` lets the PLAN home keep the next task inside its Quick actions box, as PLAN.md 3 asks.
    val content: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            if (picked) Text("Picked for you: +10% candies", style = MaterialTheme.typography.labelMedium, color = Pixel.Green)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                TickButton("Done", onDone, Pixel.Green)
                Column(Modifier.weight(1f)) {
                    TaskTitleLine(task, MaterialTheme.typography.titleSmall)
                    val meta = taskMeta(task, day)
                    if (meta.isNotEmpty()) Text(meta, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (onFocus != null || onChoose != null) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), modifier = Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                if (onFocus != null) PixelButton("Focus on this", onFocus, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                if (onChoose != null) PixelButton(if (picked) "Pick another" else "Pick for me", onChoose, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
        }
    }
    if (boxed) TextBox { content() } else content()
}

@Composable
internal fun TaskTitleLine(task: Task, style: androidx.compose.ui.text.TextStyle) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(task.title, Modifier.weight(1f, fill = false), style = style, maxLines = 3)
        Text(task.rank.letter.toString(), Modifier.semantics { contentDescription = task.rank.spoken }, style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
    }
}

@Composable
fun TaskRow(task: Task, onDone: () -> Unit) {
    ListRow(lead = { TickButton("Done", onDone, Pixel.Green) }) {
        TaskTitleLine(task, MaterialTheme.typography.bodyLarge)
        val meta = taskMeta(task)
        if (meta.isNotEmpty()) Text(meta, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun RankProgress(points: Int) {
    val rank = TrainerRank.rankFor(points)
    val low = TrainerRank.thresholds[rank]
    val high = TrainerRank.thresholds.getOrNull(rank + 1)
    val next = TrainerRank.pointsToNext(points)
    val label = if (next == null) "Top rank" else "$next points to ${TrainerRank.names[rank + 1]}"
    ExpBar(if (high == null) 1f else (points - low).toFloat() / (high - low), label, tag = "", color = Pixel.Yellow, barHeight = 8.dp)
}

@Composable
private fun RestDayRow(model: AppModel) {
    val store = model.store
    val day = store.streakDay
    if (day in model.data.activeDays) return
    val resting = day in model.data.restDays
    var refused by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(
            if (resting) "Rest day" else if (refused) "No rest days left this month" else "Rest day",
            Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
        )
        PixelButton(if (resting) "Undo" else "Rest today", { refused = !store.toggleRestDay(day) }, color = Pixel.InkSoft, compact = true)
    }
}

@Composable
private fun MiniQuestsCard(model: AppModel, go: (Place) -> Unit) {
    val store = model.store
    model.data
    val quests = store.miniQuests()
    TextBox {
        app.pokeplan.ui.theme.Accordion("Mini-quests", count = quests.size, startOpen = true, memory = model.homeOpen) { Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            quests.forEach { q ->
                val done = store.miniQuestDone(q.id)
                val avoided = q.kind == MiniQuest.Kind.AVOIDED_TASK
                val oldest = if (avoided) store.oldestOpenTask() else null
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text(q.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (done) Pixel.InkSoft else Color.Unspecified)
                    when {
                        done -> Text("Done", style = MaterialTheme.typography.bodyMedium, color = Pixel.Green)
                        avoided && oldest != null && model.data.focus == null -> PixelButton("Start 5 min", {
                            store.completeMiniQuest(q.id)
                            model.effect(Sfx.FOCUS_START); store.startFocus(FocusRules.justFiveMinutes().minutesRoundedUp, deepFocus = false, taskId = oldest.id)
                            go(Place.FOCUS)
                        }, color = Pixel.Tone, compact = true)
                        else -> TickButton("Done", { if (store.completeMiniQuest(q.id)) model.effect(Sfx.HEAL) }, Pixel.Green)
                    }
                }
            }
            val got = store.miniQuestRewards()
            got.forEach { r ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    r.iconItem()?.let { ItemIcon(it, size = Sizes.IconS) }
                    Text("You got ${r.describe()}", style = MaterialTheme.typography.bodyMedium, color = Pixel.Green)
                }
            }
            if (store.canRerollMiniQuests()) PixelButton("Different ones", { store.rerollMiniQuests() }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        } }
    }
}

private enum class HomeNotice { WelcomeBack, RankUp, WhatsNew }

/** The one notice card due now, in order: welcome back, rank up, what's new. */
private fun dueNotice(model: AppModel): HomeNotice? {
    model.data
    val version = AppVersion.NAME
    return when {
        model.store.welcomeBackDue() -> HomeNotice.WelcomeBack
        model.store.newlyOpened().isNotEmpty() -> HomeNotice.RankUp
        WhatsNew.forVersion(version) != null && model.data.lastSeenVersion != version -> HomeNotice.WhatsNew
        else -> null
    }
}

@Composable
private fun WelcomeBackCard(model: AppModel) {
    model.data
    if (!model.store.welcomeBackDue()) return
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Welcome back!")
            Text("It's good to see you. Here's a little something to start again with.", style = MaterialTheme.typography.bodyLarge) // copy-ok: game
            PixelButton("Open the gift", { model.store.claimWelcomeBack(); model.effect(Sfx.HEAL) }, Modifier.fillMaxWidth(), Pixel.Green)
        }
    }
}

@Composable
private fun RankUpCard(model: AppModel) {
    val opened = model.store.newlyOpened()
    LaunchedEffect(opened.isEmpty()) { if (opened.isNotEmpty()) model.effect(Sfx.RANK_UP) }
    if (opened.isEmpty()) return
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("Rank up: ${TrainerRank.nameFor(model.data.player.trainerPoints)}!", style = MaterialTheme.typography.titleSmall)
            Text("New for you:", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            opened.forEach { Text("•  ${it.label}", style = MaterialTheme.typography.bodyLarge) }
            PixelButton("Got it", { model.store.markRankSeen() }, Modifier.fillMaxWidth(), Pixel.Green)
        }
    }
}

@Composable
private fun WhatsNewCard(model: AppModel) {
    val version = AppVersion.NAME
    val lines = WhatsNew.forVersion(version) ?: return
    if (model.data.lastSeenVersion == version) return
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("What's new in $version", style = MaterialTheme.typography.titleSmall)
            lines.forEach { Text("•  $it", style = MaterialTheme.typography.bodyLarge) }
            PixelButton("Got it", { model.store.markVersionSeen(version) }, Modifier.fillMaxWidth(), Pixel.Green)
        }
    }
}

