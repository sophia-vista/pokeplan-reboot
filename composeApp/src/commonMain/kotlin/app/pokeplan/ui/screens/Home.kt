package app.pokeplan.ui.screens

import app.pokeplan.app.ModulesInUse
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.util.lerp
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.hasAction
import app.pokeplan.ui.theme.LocalChromeColor
import app.pokeplan.ui.theme.LocalPageActive
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.Layout
import app.pokeplan.ui.overlayRoom
import app.pokeplan.ui.theme.TickButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.PixelShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import app.pokeplan.care.Visitors
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.reward.Reward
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.pokeplan.app.BuddyReaction
import app.pokeplan.app.BuddyScene
import app.pokeplan.core.reward.Feature
import app.pokeplan.core.reward.TrainerRank
import app.pokeplan.plan.FocusRules
import app.pokeplan.app.plan.miniQuestText
import app.pokeplan.plan.MiniQuest
import app.pokeplan.plan.Task
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.describe
import app.pokeplan.ui.Acquisition
import app.pokeplan.ui.acquisitionOfSource
import app.pokeplan.ui.rewardSourceLabel
import app.pokeplan.ui.Place
import app.pokeplan.ui.theme.ExpBar
import app.pokeplan.ui.theme.ListRow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import androidx.compose.foundation.layout.Spacer
import app.pokeplan.ui.theme.StairShape
import app.pokeplan.ui.theme.StatChip
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.care.CareSection
import app.pokeplan.ui.plan.taskMeta
import app.pokeplan.base.BaseRules
import app.pokeplan.base.ChoreState
import app.pokeplan.base.DueState
import app.pokeplan.heal.HealRules
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.OccurrenceState
import app.pokeplan.plan.Rank
import app.pokeplan.ui.base.BaseSection
import app.pokeplan.ui.link.LinkSection
import app.pokeplan.ui.mint.MintSection
import app.pokeplan.ui.mint.mintSubtitle
import app.pokeplan.ui.world.WorldSection
import androidx.compose.runtime.key
import app.pokeplan.app.plan.startFocus
import app.pokeplan.app.buddyEvent
import app.pokeplan.app.plan.canRerollMiniQuests
import app.pokeplan.app.plan.claimWelcomeBack
import app.pokeplan.app.plan.completeMiniQuest
import app.pokeplan.app.plan.doneToday
import app.pokeplan.app.levelProgress
import app.pokeplan.app.plan.miniQuestDone
import app.pokeplan.app.plan.miniQuestRewards
import app.pokeplan.app.plan.miniQuests
import app.pokeplan.app.plan.oldestOpenTask
import app.pokeplan.app.plan.openTodayTasks
import app.pokeplan.app.pet
import app.pokeplan.app.plan.rerollMiniQuests
import app.pokeplan.app.plan.welcomeBackDue

@Composable
fun HomeScreen(model: AppModel, openPokemon: (String) -> Unit = {}, go: (Place) -> Unit) {
    val store = model.store
    val data = model.data
    val points = data.player.trainerPoints
    LaunchedEffect(Unit) { if (model.updates != null) model.checkForUpdate() }

    CollapsingHomeHeader(model, openPokemon) { room, reach ->
        Column(Modifier.fillMaxSize().verticalScroll(model.homeScroll)) {
        Spacer(room)
        Column(
            reach.pageFrame().overlayRoom(),
            verticalArrangement = Arrangement.spacedBy(Spacing.L),
        ) {
            when (dueNotice(model)) {
                HomeNotice.WelcomeBack -> WelcomeBackCard(model)
                HomeNotice.RankUp -> RankUpCard(model)
                HomeNotice.WhatsNew -> WhatsNewCard(model)
                null -> {}
            }
            TodayCard(model)
            val hidden = data.settings.hiddenHomeBlocks
            val toFill = if (HomeBlock.QUICK_FILL.name !in hidden) QuickFillSources.counts(model).values.sum() else 0
            ModuleRows(model, go, if (toFill > 0) "$toFill to fill in" else null) {
                NumbersSection(model, go)
                if (HomeBlock.ON_THIS_DAY.name !in hidden) OnThisDayCard(model)
                if (HomeBlock.QUICK_FILL.name !in hidden) QuickFillHomeCard(model)
                if (store.sees(Feature.MINI_QUESTS) && HomeBlock.MINI_QUESTS.name !in hidden) MiniQuestsCard(model, go)
                if (HomeBlock.RECENT.name !in hidden) RecentCard(model, go)
            }
            RestDayRow(model)
        }
        }
    }
}

private val HEADER_BUDDY_ROOM = 112.dp
private val HEADER_SHUT = 76.dp
private val HEADER_BUDDY_BIG = 96.dp
private val HEADER_BUDDY_SMALL = 96.dp
private const val HEADER_VEIL = 0.38f
private const val WALK_FROM = 0.05f
private const val WALK_TO = 0.55f
private const val NAME_FROM = 0.5f
private const val NAME_TO = 0.75f
private const val RANK_GONE = 0.2f
private const val SIZE_SWAP = 0.7f
private const val STRIDE_HOLD = 140L
private const val SETTLE_WAIT = 60L
private const val SETTLE_MILLIS = 180

@Composable
private fun TodayCard(model: AppModel) {
    val ahead = rememberAgendaAhead(model)
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelTitle("Today")
            AgendaContent(model, ahead)
        }
    }
}

@Composable
private fun NumbersSection(model: AppModel, go: (Place) -> Unit) {
    val store = model.store
    val data = model.data
    val locked = data.settings.lockedModules + ModulesInUse.hidden(data.settings.hiddenModules)
    val day = store.today
    val mintOn = Module.MINT.name !in locked && !model.mintData.settings.gate
    val money = if (mintOn) MintRules.upcoming(model.mintData, day, 0).filter { it.state == OccurrenceState.DUE || it.state == OccurrenceState.OVERDUE } else emptyList()
    val baseOn = Module.BASE.name !in locked
    val overview = if (baseOn) BaseRules.overview(model.baseData, day, app.pokeplan.ui.AppFormats.weekStart) else null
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
        waterMl = if (healOn) HealRules.hydrationOn(model.healData, day) else null, waterTargetMl = if (healOn) model.healData.settings.hydrationTargetMl else null,
        followUps = if (linkOn) model.link.dueNow().size else null, dates = if (linkOn) model.link.upcoming(LINK_DATES_DAYS).size else null,
        safariVisits = if (linkOn && model.link.safariOn) model.linkData.people.count { p -> model.link.safariPool(p.id).isNotEmpty() && model.link.safariReady(p.id) && !model.link.safariToday(p.id).visited } else null,
        teamsOut = if (Module.WORLD.name in locked) 0 else world.teams.count { it.expedition != null }, jobsReady = if (Module.WORLD.name in locked) 0 else world.missions.count { it.done },
    )
    val rows = HomeToday.rows(facts)
    if (rows.isEmpty()) return
    val across = if (LocalDensity.current.fontScale > 1.3f) 1 else 2
    HomeSection {
        app.pokeplan.ui.theme.Accordion("Today in numbers", count = rows.size, startOpen = false, memory = model.homeOpen) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                rows.chunked(across).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        pair.forEach { row -> key(row.label) { TodayCount(row, Modifier.weight(1f)) { openToday(model, go, row) } } }
                        if (pair.size < across) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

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
        "Journal" -> { go(Place.CARE); model.careSection = CareSection.DREAM; model.carePage = app.pokeplan.ui.care.CarePage.Write() }
        "Hot spring" -> openLive(model, go, HomeLiveAction.CARE_DREAM)
        "To do" -> { go(Place.LINK); app.pokeplan.ui.link.openReminders(model, dates = model.link.dueNow().isEmpty()) }
        "Friend Safari" -> openLive(model, go, HomeLiveAction.LINK_SAFARI)
        "Teams" -> { go(Place.WORLD); model.worldSection = WorldSection.TEAMS }
        else -> go(placeOf(row.module))
    }
}

internal fun openLive(model: AppModel, go: (Place) -> Unit, kind: HomeLiveAction) {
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
        HomeLiveAction.CARE_DREAM -> { go(Place.CARE); model.careSection = CareSection.CALM }
        HomeLiveAction.LINK_SAFARI -> { go(Place.LINK); model.linkSection = LinkSection.PEOPLE }
        HomeLiveAction.PLAN_CALENDAR -> { go(Place.PLAN); model.planSection = PlanSection.CALENDAR }
    }
}

private const val RECENT_SHOWN = 4

@Composable
private fun RecentCard(model: AppModel, go: (Place) -> Unit) {
    val store = model.store
    val entries = model.data.rewardLog.filter { it.seen }.takeLast(RECENT_SHOWN).reversed()
    if (entries.isEmpty()) return
    HomeSection { app.pokeplan.ui.theme.Accordion("Recently", count = entries.size, startOpen = false, memory = model.homeOpen) { Column {
    entries.forEach { entry ->
        val hatched = entry.rewards.filterIsInstance<Reward.Hatched>().firstOrNull()?.pokemon
        val owned = hatched?.let { h -> model.data.player.pokemon.firstOrNull { it.id == h.id } }
        OpenRow(
            onClick = owned?.let { p -> { model.openPokemonId = p.id; go(Place.COLLECTION) } },
            onClickLabel = owned?.let { "Open ${it.nickname}" },
            lead = {
                if (hatched != null) Sprite(hatched.shownForm.id, hatched.isShiny, hatched.nickname, size = Spacing.Target, cosmetic = CosmeticForms.artKey(hatched))
                else entry.rewards.firstNotNullOfOrNull { it.iconItem() }?.let { ItemIcon(it, size = Sizes.Icon, description = null) }
            },
        ) {
            Text(if (hatched != null) "${hatched.nickname} ${if (acquisitionOfSource(entry.source, model.data.origins[hatched.id]?.how) == Acquisition.EGG) "hatched" else "joined you"}" else rewardSourceLabel(entry.source), style = MaterialTheme.typography.bodyLarge, maxLines = 2)
            val what = if (hatched != null) rewardSourceLabel(entry.source) else entry.rewards.take(2).joinToString(", ") { it.describe() }
            Text(listOf(what, daysAgo(store.today, store.dayOf(entry.atMillis))).filter { it.isNotEmpty() }.joinToString(", "), style = MaterialTheme.typography.bodyMedium, maxLines = 2)
        }
    } } } }
}

@Composable
private fun CollapsingHomeHeader(model: AppModel, openPokemon: (String) -> Unit, body: @Composable (room: Modifier, reach: Modifier) -> Unit) {
    val store = model.store
    val data = model.data
    val points = data.player.trainerPoints
    val buddy = data.player.buddy
    val scroll = model.homeScroll
    val calm = model.stillMotion()
    var tall by remember { mutableIntStateOf(0) }
    var head by remember { mutableIntStateOf(0) }
    var short by remember { mutableIntStateOf(0) }
    var nameShut by remember { mutableIntStateOf(0) }
    var wide by remember { mutableIntStateOf(0) }
    var heading by remember { mutableIntStateOf(0) }
    var view by remember { mutableIntStateOf(0) }
    fun shut(): Float {
        val at = if (tall <= short) 0f else (scroll.value.toFloat() / (tall - short)).coerceIn(0f, 1f)
        return if (!calm) at else if (at < 0.5f) 0f else 1f
    }
    fun walked(): Float = ((shut() - WALK_FROM) / (WALK_TO - WALK_FROM)).coerceIn(0f, 1f)
    fun named(): Float = ((shut() - NAME_FROM) / (NAME_TO - NAME_FROM)).coerceIn(0f, 1f)
    fun rankAlpha(): Float = (1f - shut() / RANK_GONE).coerceIn(0f, 1f)
    val ranked by remember(calm) { derivedStateOf { shut() < RANK_GONE } }
    val small by remember(calm) { derivedStateOf { shut() >= SIZE_SWAP } }
    val between by remember(calm) { derivedStateOf { shut() > WALK_FROM && shut() < WALK_TO } }
    val walks by produceState(false, buddy?.form?.id, buddy?.isShiny, buddy?.let { CosmeticForms.artKey(it) }) {
        value = buddy != null && hasAction(buddy.shownForm.id, buddy.isShiny, SpriteAction.WALK_SIDE, CosmeticForms.artKey(buddy))
    }
    if (!calm) {
        LaunchedEffect(scroll) {
            var last = scroll.value
            snapshotFlow { scroll.value }.collectLatest { now ->
                val moved = (now - last).sign
                last = now
                if (moved != 0) {
                    heading = moved
                    delay(STRIDE_HOLD)
                    heading = 0
                }
            }
        }
        LaunchedEffect(scroll) {
            snapshotFlow { scroll.isScrollInProgress }.collect { busy ->
                if (!busy) {
                    delay(SETTLE_WAIT)
                    val span = tall - short
                    if (!scroll.isScrollInProgress && scroll.value > 0 && scroll.value < span) {
                        try {
                            scroll.animateScrollTo(if (scroll.value * 2 < span) 0 else span, tween(SETTLE_MILLIS, easing = FastOutSlowInEasing))
                        } catch (e: CancellationException) {
                            currentCoroutineContext().ensureActive()
                        }
                    }
                }
            }
        }
    }
    val chrome = LocalChromeColor.current
    if (LocalPageActive.current) SideEffect { chrome?.value = Pixel.Chrome }
    val bar = StairShape(intArrayOf(4, 2, 1, 0), roundTop = false)
    val covered = model.quickFillOpen || model.gearOpen || model.pendingShare != null
    val bleed = if (covered) 0 else WindowInsets.statusBars.getTop(LocalDensity.current)
    val stride = StageStride(
        size = if (small) HEADER_BUDDY_SMALL else HEADER_BUDDY_BIG,
        walking = SpriteAction.WALK_SIDE.takeIf { walks && !calm && between && heading != 0 },
        mirror = heading > 0,
        tucked = small,
        veil = { HEADER_VEIL * shut() },
        place = { feet ->
            val away = wide / 2f - (Spacing.Page + HEADER_BUDDY_SMALL / 2).toPx()
            IntOffset(-(away * walked()).roundToInt(), ((feet + Spacing.S).toPx() * walked()).roundToInt())
        },
        under = { bleed + head },
    )
    val header: @Composable () -> Unit = {
        Layout(
            contents = listOf<@Composable () -> Unit>(
                { if (buddy != null) HomeBuddyStage(model, compact = true, flush = true, modifier = Modifier.fillMaxSize(), stride = stride) { openPokemon(buddy.id) } },
                { if (buddy != null) Box(Modifier.graphicsLayer { alpha = 1f - shut() }.clip(bar).background(Pixel.Scrim.copy(alpha = HEADER_VEIL))) },
                { Box { PixelTitle(data.trainerName, Modifier.semantics { heading() }, large = true, onLight = false, maxLines = 1) } },
                {
                    if (ranked) Text(
                        TrainerRank.nameFor(points) + data.activeDays.size.let { if (it > 0) ", $it active day${if (it == 1) "" else "s"}" else "" },
                        Modifier.graphicsLayer { alpha = rankAlpha() }, style = MaterialTheme.typography.bodyMedium, color = Color.White,
                    )
                },
                { if (ranked) Box(Modifier.graphicsLayer { alpha = rankAlpha() }) { RankProgress(points) } },
                { if (store.sees(Feature.COINS)) StatChip("${data.player.coins}", { ItemIcon("amulet-coin", size = 28.dp, description = "Poké") }) },
            ),
            modifier = Modifier.fillMaxWidth().clip(bar).background(Pixel.Chrome),
        ) { parts, constraints ->
            val (stages, veils, names, ranks, meters) = parts
            val purses = parts[5]
            val width = constraints.maxWidth
            val page = Spacing.Page.roundToPx()
            val pad = Spacing.M.roundToPx()
            wide = width
            val coin = purses.firstOrNull()?.measure(Constraints())
            val coinHeight = coin?.height ?: 0
            val end = Spacing.L.roundToPx() + (coin?.let { it.width + pad } ?: 0)
            val corner = if (buddy == null) page else page + HEADER_BUDDY_SMALL.roundToPx() + pad
            val across = if (buddy == null) 0f else named()
            val start = lerp(page, corner, across)
            val name = names.first().measure(Constraints(maxWidth = (width - start - end).coerceAtLeast(0)))
            val rank = ranks.firstOrNull()?.measure(Constraints(maxWidth = (width - page - end).coerceAtLeast(0)))
            val meter = meters.firstOrNull()?.measure(Constraints.fixedWidth((width - page * 2).coerceAtLeast(0)))
            val words = name.height + (rank?.height ?: 0)
            val line = maxOf(words, coinHeight)
            val gap = Spacing.XS.roundToPx()
            if (rank != null && meter != null && across == 0f) {
                head = pad + line + gap + meter.height + pad
                tall = head + if (buddy == null) 0 else HEADER_BUDDY_ROOM.roundToPx()
            }
            if (across == 1f) nameShut = name.height
            val tight = Spacing.S.roundToPx() * 2
            short = maxOf(HEADER_SHUT.roundToPx(), nameShut + tight, coinHeight + tight)
            val shown = shut()
            val height = maxOf(minOf(short, tall), tall - scroll.value)
            val behind = stages.firstOrNull()?.measure(Constraints.fixed(width, bleed + height))
            val band = veils.firstOrNull()?.measure(Constraints.fixed(width, bleed + head.coerceAtMost(height)))
            layout(width, bleed + height) {
                behind?.place(0, 0)
                band?.place(0, 0)
                val openName = pad + (line - words) / 2
                val nameTop = lerp(if (rank != null) openName else pad, (short - name.height) / 2, shown)
                name.place(start, bleed + nameTop)
                rank?.place(page, bleed + nameTop + name.height)
                meter?.place(page, bleed + pad + line + gap)
                coin?.place(width - Spacing.L.roundToPx() - coin.width, bleed + lerp(pad + (line - coinHeight) / 2, (short - coinHeight) / 2, shown))
            }
        }
    }
    Layout(
        contents = listOf<@Composable () -> Unit>(header, {
            body(
                Modifier.layout { measurable, c -> val p = measurable.measure(c); layout(c.maxWidth, tall) { p.place(0, 0) } },
                Modifier.layout { measurable, c ->
                    val p = measurable.measure(c)
                    val full = view - short
                    layout(p.width, if (tall + p.height > view && p.height < full) full else p.height) { p.place(0, 0) }
                },
            )
        }),
        modifier = Modifier.fillMaxSize(),
    ) { (top, page), constraints ->
        view = constraints.maxHeight
        val over = top.first().measure(constraints.copy(minHeight = 0))
        val below = page.first().measure(constraints)
        layout(constraints.maxWidth, constraints.maxHeight) {
            below.place(0, 0)
            over.place(0, -bleed)
        }
    }
}

private fun daysAgo(today: LocalDate, day: LocalDate): String = when (val n = day.daysUntil(today)) {
    0 -> "today"
    1 -> "yesterday"
    else -> "$n days ago"
}

@Composable
fun HomeBuddyStage(model: AppModel, compact: Boolean = false, flush: Boolean = false, modifier: Modifier = Modifier, stride: StageStride? = null, onOpen: () -> Unit) {
    val store = model.store
    val data = model.data
    val buddy = data.player.buddy ?: return
    BuddyStage(
        buddy = buddy, scene = BuddyScene.of(buddy.form.types), darkness = BuddyScene.darkness(store.now.hour, store.now.minute),
        progress = store.levelProgress(buddy), event = store.buddyEvent(),
        calm = model.stillMotion(), resting = data.focus != null || model.phoneQuiet,
        onPet = { avoid -> store.pet(); model.cry(buddy); BuddyReaction.pet(buddy, store.now.hour, avoid = avoid) },
        onOpen = onOpen, onHaptic = { model.haptic() }, onEvent = { model.cry(buddy) },
        celebrated = model.celebratedAt, onCelebrated = { model.celebratedAt = it }, compact = compact, flush = flush, modifier = modifier, stride = stride,
    )
}

@Composable
internal fun NextUp(
    task: Task, onDone: () -> Unit, onFocus: (() -> Unit)?, onChoose: (() -> Unit)?,
    picked: Boolean = false, day: kotlinx.datetime.LocalDate? = null, boxed: Boolean = true,
) {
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
private fun MiniQuestsCard(model: AppModel, go: (Place) -> Unit) {
    val store = model.store
    model.data
    model.careData; model.baseData; model.linkData
    val quests = store.miniQuests()
    val records = model.miniQuestStores()
    val locks = model.miniQuestLocks()
    HomeSection {
        app.pokeplan.ui.theme.Accordion("Mini-quests", count = quests.size, startOpen = false, memory = model.homeOpen) { Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            quests.forEach { q ->
                val done = store.miniQuestDone(q.id)
                val avoided = q.kind == MiniQuest.Kind.AVOIDED_TASK
                val oldest = if (avoided) store.oldestOpenTask() else null
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text(store.miniQuestText(q, records, locks), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (done) Pixel.InkSoft else Color.Unspecified)
                    when {
                        done -> Text("Done", style = MaterialTheme.typography.bodyMedium, color = Pixel.Green)
                        avoided && oldest != null && model.data.focus == null && model.uses(Module.PLAN) -> PixelButton("Start 5 min", {
                            store.completeMiniQuest(q.id)
                            model.effect(Sfx.FOCUS_START); store.startFocus(FocusRules.justFiveMinutes().minutesRoundedUp, deepFocus = false, taskId = oldest.id)
                            go(Place.FOCUS)
                        }, color = Pixel.Tone, compact = true)
                        q.from != null -> PixelButton("Open", { model.openMiniQuest(q, go) }, color = Pixel.Tone, compact = true)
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

