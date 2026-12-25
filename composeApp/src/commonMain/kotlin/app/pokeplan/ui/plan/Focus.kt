package app.pokeplan.ui.plan

import app.pokeplan.ui.screens.stillMotion
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.text.style.TextOverflow
import app.pokeplan.core.reward.Reward
import app.pokeplan.ui.theme.ChoiceRow
import app.pokeplan.ui.theme.ToggleRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.pokeplan.plan.FailReason
import app.pokeplan.plan.FocusEvent
import app.pokeplan.plan.FocusRules
import app.pokeplan.plan.Phase
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.Emotion
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.RankBadge
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.SpeakerBox
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.long
import app.pokeplan.ui.plan.notes.MenuLine
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.SettingLine
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.ui.screens.TypedValueField
import app.pokeplan.app.ExactInput
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.semantics.Role
import app.pokeplan.app.plan.dismissFocusEnd
import app.pokeplan.app.FocusEnd
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.screens.PageTabs
import app.pokeplan.ui.screens.PlanSection
import app.pokeplan.ui.screens.formDraft
import app.pokeplan.ui.theme.Sizes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import app.pokeplan.app.plan.endFocusBreak
import app.pokeplan.app.plan.focusEvent
import app.pokeplan.app.plan.startFocus
import app.pokeplan.app.plan.startFocusBreak
import app.pokeplan.app.plan.todayTasks

@Composable
fun FocusScreen(model: AppModel, openPokemon: ((String) -> Unit)? = null, onBack: (() -> Unit)? = null) = app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.PLAN) { FocusBody(model, openPokemon, onBack) }

@Composable
private fun FocusBody(model: AppModel, openPokemon: ((String) -> Unit)?, onBack: (() -> Unit)?) {
    val session = model.data.focus
    var sheet by remember { mutableStateOf<FocusSheet?>(null) }
    val setting = session == null && model.data.focusBreakEndsAt == null
    val menu: (@Composable (close: () -> Unit) -> Unit)? = if (!setting) null else ({ close ->
        fun open(to: FocusSheet) { close(); sheet = to }
        if (model.appLauncher != null) MenuLine("Allowed apps") { open(FocusSheet.APPS) }
        if (model.data.focusHistory.isNotEmpty()) MenuLine("Recent sessions") { open(FocusSheet.RECENT) }
        MenuLine("Deep Focus rules") { open(FocusSheet.RULES) }
    })
    when (sheet) {
        FocusSheet.APPS -> model.appLauncher?.let { launcher -> NavSheet("Allowed apps", { sheet = null }) { AllowedApps(model, launcher) } }
        FocusSheet.RECENT -> NavSheet("Recent sessions", { sheet = null }) { RecentSessions(model) }
        FocusSheet.RULES -> NavSheet("Deep Focus rules", { sheet = null }) {
            Text(
                "Leaving the app for over 10 seconds, or moving the phone, ends the session and pays nothing. Two 3-minute pauses a day, a call, and Magic Guard are allowed.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        null -> {}
    }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Focus", subtitle = if (session?.deepFocus == true) "Deep Focus" else null, icon = "timer-ball", onBack = onBack, color = ModuleAccent.PLAN.header, trailing = { app.pokeplan.ui.screens.PlanMenuKey(model, menu) },
            flatBottom = model.planSection == app.pokeplan.ui.screens.PlanSection.FOCUS || session == null && model.data.focusBreakEndsAt == null)
        if (model.planSection == app.pokeplan.ui.screens.PlanSection.FOCUS) PageTabs(listOf(PlanSection.TASKS, PlanSection.FOCUS), PlanSection.FOCUS, { it.label }) { model.planSection = it }
        EndFeel(model)
        if (session == null && model.data.focusBreakEndsAt != null) Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).pageFrame(),
            verticalArrangement = Arrangement.spacedBy(Spacing.M),
        ) { BreakView(model) }
        else if (session == null) SetupView(model, openPokemon)
        else Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).pageFrame(),
            verticalArrangement = Arrangement.spacedBy(Spacing.M),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RunningView(model)
        }
    }
}

private fun sessionHatch(model: AppModel, end: FocusEnd): OwnedPokemon? = model.data.rewardLog.asReversed()
    .firstOrNull { e -> e.atMillis >= end.atMillis && (e.source.startsWith("Focus: ") || e.source.startsWith("Magic Guard: ")) && e.rewards.any { it is Reward.Hatched } }
    ?.rewards?.filterIsInstance<Reward.Hatched>()?.lastOrNull()?.pokemon

@Composable
private fun EndFeel(model: AppModel) {
    val end = model.data.lastFocusEnd
    val heard = model.formDraft("plan:focus-end").value("heard") { mutableSetOf<Long>() }
    LaunchedEffect(end) {
        if (end != null && heard.add(end.atMillis)) {
            model.haptic()
            model.effect(if (!end.completed) Sfx.BACK else if (sessionHatch(model, end) != null) Sfx.EGG_GET else Sfx.FOCUS_END)
        }
    }
}

@Composable
private fun Results(model: AppModel, end: FocusEnd, openPokemon: ((String) -> Unit)?) {
    if (!end.completed) FailedBox(model, end.failReason)
    SessionSummary(model, end)
    if (!end.completed) return
    if (end.guarded) SpeakerBox(model, Emotion.JOYOUS) { Text("Your egg was protected. Magic Guard: once a week.", style = MaterialTheme.typography.bodyLarge) } // copy-ok: result
    val owned = sessionHatch(model, end)?.let { h -> model.data.player.pokemon.firstOrNull { it.id == h.id } } ?: return
    val open = if (openPokemon == null) Modifier else Modifier.clickable(role = Role.Button, onClickLabel = "Meet ${owned.nickname}") {
        model.store.dismissFocusEnd()
        openPokemon(owned.id)
    }
    Row(
        Modifier.fillMaxWidth().then(open).defaultMinSize(minHeight = Spacing.Target).semantics(mergeDescendants = true) {}.padding(vertical = Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
    ) {
        app.pokeplan.ui.AnimatedSprite(owned.shownForm.id, owned.isShiny, owned.nickname, size = Sizes.IconL, animate = !model.stillMotion(), cosmetic = CosmeticForms.artKey(owned))
        Column(Modifier.weight(1f)) {
            Text("${owned.nickname} joined you", style = MaterialTheme.typography.bodyLarge)
            Text("From your Focus Egg", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        if (openPokemon != null) app.pokeplan.ui.Glyph("chevron-right", Pixel.InkSoft, size = Sizes.Icon)
    }
}

@Composable
private fun BreakView(model: AppModel) {
    val endsAt = model.data.focusBreakEndsAt ?: return
    val remaining = (endsAt - model.now).coerceAtLeast(0)
    SpeakerBox(model, Emotion.JOYOUS) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.fillMaxWidth()) {
            Text(if (remaining == 0L) "Break's over. Ready when you are." else "Break time. Stretch, sip some water.", style = MaterialTheme.typography.bodyLarge)
            if (remaining > 0) Text(clock(remaining), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
    PixelButton(if (remaining == 0L) "Done" else "End break", { model.store.endFocusBreak() }, Modifier.fillMaxWidth(), Pixel.InkSoft)
}

@Composable
private fun SessionSummary(model: AppModel, end: FocusEnd) {
    if (end.plannedMinutes <= 0) return
    val task = end.taskId?.let { id -> model.data.tasks.firstOrNull { it.id == id } }
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            PixelTitle(if (end.completed || end.minutes == end.plannedMinutes) "${end.minutes} min focused" else "${end.minutes} of ${end.plannedMinutes} min focused")
            if (task != null) Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(task.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val listName = task.listId?.let { id -> model.data.lists.firstOrNull { it.id == id }?.name }
                if (listName != null) Text(listName, style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (end.deepFocus) Text("Deep Focus", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            if (end.candies > 0) Text("+${end.candies} Exp. ${if (end.candies == 1) "Candy" else "Candies"} for the time done", style = MaterialTheme.typography.bodyLarge) // copy-ok: result
        }
    }
}

@Composable
private fun FailedBox(model: AppModel, reason: FailReason?) {
    SpeakerBox(model, Emotion.NORMAL) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(FocusRules.FAILED_MESSAGE, style = MaterialTheme.typography.titleMedium)
            Text(
                when (reason) {
                    FailReason.LEFT_APP -> "The app was away for over 10 seconds." // copy-ok: result
                    FailReason.MOVED_PHONE -> "The phone moved during Deep Focus."
                    else -> "The session ended early."
                },
                style = MaterialTheme.typography.bodyLarge,
            )
            PixelButton("Just ${FocusRules.RETRY_MINUTES} min", {
                model.effect(Sfx.FOCUS_START)
                model.store.dismissFocusEnd()
                model.store.startFocus(FocusRules.RETRY_MINUTES, deepFocus = false)
            }, Modifier.fillMaxWidth(), Pixel.Tone, compact = true)
        }
    }
}

private enum class FocusSheet { APPS, RECENT, RULES }

private val MAIN_LENGTHS = listOf(15, 25, 45, 60)
private val MORE_LENGTHS = listOf(FocusRules.RETRY_MINUTES, 10, 90)

@Composable
private fun ColumnScope.SetupView(model: AppModel, openPokemon: ((String) -> Unit)?) {
    val store = model.store
    val end = model.data.lastFocusEnd
    val eggs = store.earns(LifeModule.PLAN)
    val settings = model.data.settings
    var minutes by remember { mutableStateOf(settings.defaultFocusMinutes) }
    var deep by remember { mutableStateOf(settings.deepFocus) }
    var countUp by remember { mutableStateOf(settings.focusCountUp) }
    var other by remember { mutableStateOf(false) }
    var choosing by remember { mutableStateOf(false) }
    var taskId by remember { mutableStateOf(model.focusTaskId) }
    val everyOpen = planTasks(model).filter { it.isOpen }
    val chosen = taskId?.let { id -> everyOpen.firstOrNull { it.id == id } }

    val tilt = if (model.stillMotion()) null else rememberInfiniteTransition().animateFloat(
        -2.5f, 2.5f, infiniteRepeatable(tween(1_800, easing = app.pokeplan.ui.Ease.InOut), RepeatMode.Reverse),
    )
    Column(
        Modifier.weight(1f).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(232.dp)) {
            app.pokeplan.ui.SceneImage("route", Modifier.matchParentSize())
            val onPath = maxWidth * (160f / 753f)
            Row(Modifier.align(Alignment.BottomCenter).padding(bottom = onPath), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.L)) {
                model.data.player.planLead?.let { lead ->
                    app.pokeplan.ui.AnimatedSprite(lead.shownForm.id, lead.isShiny, lead.nickname, Modifier.groundShadow(44.dp), size = 80.dp, animate = !model.stillMotion(), ground = 0.dp, cosmetic = CosmeticForms.artKey(lead))
                }
                if (eggs && end == null) ItemIcon("mystery-egg", size = 40.dp, modifier = Modifier.groundShadow(28.dp).graphicsLayer { rotationZ = tilt?.value ?: 0f })
            }
        }
        Column(Modifier.fillMaxWidth().pageFrame(), verticalArrangement = Arrangement.spacedBy(Spacing.M), horizontalAlignment = Alignment.CenterHorizontally) {
        if (end != null) Results(model, end, openPokemon) else {
        val large = MaterialTheme.typography.headlineMedium
        Text(clock(if (countUp) 0L else minutes * 60_000L), style = large.copy(fontSize = large.fontSize * 2, lineHeight = large.lineHeight * 2), textAlign = TextAlign.Center)
        if (!countUp) Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            MAIN_LENGTHS.forEach { m ->
                TabButton("$m", m == minutes, { minutes = m; other = false }, Modifier.weight(1f).semantics { contentDescription = "$m minutes" }, role = Role.RadioButton, horizontal = 0.dp)
            }
            TabButton("Other", other || minutes !in MAIN_LENGTHS, { other = !other }, Modifier.weight(1.4f), role = Role.Checkbox, horizontal = 0.dp)
        }
        if (other && !countUp) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            MORE_LENGTHS.forEach { m ->
                TabButton("$m", m == minutes, { minutes = m }, Modifier.semantics { contentDescription = "$m minutes" }, role = Role.RadioButton)
            }
            TypedValueField(
                minutes, { if (it != null && it in FocusRules.RETRY_MINUTES..FocusRules.MAX_MINUTES) minutes = it },
                { ExactInput.parseDurationMinutes(it) }, { ExactInput.formatMinutes(it) },
                placeholder = "Minutes", takes = "Whole minutes, such as 45 or 1h30", modifier = Modifier.weight(1f),
                reject = { if (it < FocusRules.RETRY_MINUTES || it > FocusRules.MAX_MINUTES) "Between ${FocusRules.RETRY_MINUTES} min and ${ExactInput.formatMinutes(FocusRules.MAX_MINUTES)}" else null },
            )
        }
        Column(Modifier.fillMaxWidth()) {
            HorizontalDivider(color = Pixel.Border)
            SettingLine("Working on", chosen?.title.orEmpty(), { choosing = true }, placeholder = "Nothing in particular", end = true)
            if (eggs && (countUp || minutes >= FocusRules.RETRY_MINUTES)) {
                Row(
                    Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).semantics(mergeDescendants = true) {}.padding(vertical = Spacing.M),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Reward", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    Text(if (countUp) "Focus Egg from ${FocusRules.RETRY_MINUTES} min" else "Focus Egg", style = MaterialTheme.typography.bodyLarge)
                }
                HorizontalDivider(color = Pixel.Border)
            }
            ToggleRow("Deep Focus", deep, Modifier.padding(vertical = Spacing.M), detail = "Ends if the phone moves") { deep = it }
            ToggleRow("Count up", countUp, Modifier.padding(bottom = Spacing.M), detail = "Stop when you are done") { countUp = it }
            HorizontalDivider(color = Pixel.Border)
        }
        }
        }
    }
    if (choosing) NavSheet("Working on", { choosing = false }) { TaskPicker(model, everyOpen, taskId) { taskId = it; choosing = false } }
    PageFoot {
        if (end != null) {
            if (end.completed && !end.guarded) PixelButton("${FocusRules.BREAK_MILLIS / 60_000} min break", { store.startFocusBreak() }, Modifier.weight(1f), Pixel.InkSoft)
            PixelButton("Done", { store.dismissFocusEnd() }, Modifier.weight(1f), ModuleAccent.PLAN.accent, main = true)
        } else PixelButton("Start", {
            model.effect(Sfx.FOCUS_START)
            if (settings.defaultFocusMinutes != minutes || settings.deepFocus != deep || settings.focusCountUp != countUp) store.changeSettings { it.copy(defaultFocusMinutes = minutes, deepFocus = deep, focusCountUp = countUp) }
            store.startFocus(if (countUp) FocusRules.MAX_MINUTES else minutes, deep, taskId, countUp = countUp); store.dismissFocusEnd()
        }, Modifier.weight(1f), ModuleAccent.PLAN.accent, main = true)
    }
}

@Composable
private fun TaskPicker(model: AppModel, everyOpen: List<app.pokeplan.plan.Task>, taskId: String?, choose: (String?) -> Unit) {
    val tasks = model.store.todayTasks().filter { it.id !in model.data.pending.map { p -> p.original.id } }
    var query by remember { mutableStateOf("") }
    var listFilter by remember { mutableStateOf<String?>(null) }
    val activeLists = model.data.lists.filter { !it.archived }
    fun listName(t: app.pokeplan.plan.Task): String? = t.listId?.let { id -> activeLists.firstOrNull { it.id == id }?.name }
    val pool = everyOpen.filter { listFilter == null || it.listId == listFilter }
    val chosen = taskId?.let { id -> pool.firstOrNull { it.id == id } }
    val todayPool = tasks.filter { listFilter == null || it.listId == listFilter }
    val shown = todayPool.take(4).let { first -> if (chosen != null && first.none { it.id == chosen.id }) listOf(chosen) + first.take(3) else first }
    val found = if (query.isBlank()) emptyList() else pool.filter { t -> query.lowercase().split(' ').filter { it.isNotEmpty() }.all { it in t.title.lowercase() } && shown.none { it.id == t.id } }.take(6)
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        TaskChoice("Nothing in particular", null, null, taskId == null) { choose(null) }
        shown.forEach { t -> TaskChoice(t.title, t.rank, listName(t), taskId == t.id) { choose(t.id) } }
        if (pool.size > shown.size || listFilter != null) {
            app.pokeplan.ui.theme.PixelField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = "Search open tasks")
            if (activeLists.isNotEmpty() && (query.isNotBlank() || listFilter != null)) FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                TabButton("Any list", listFilter == null, { listFilter = null })
                activeLists.forEach { l -> TabButton(l.name, listFilter == l.id, { listFilter = l.id }) }
            }
            found.forEach { t -> TaskChoice(t.title, t.rank, listName(t), taskId == t.id) { choose(t.id) } }
        }
    }
}

@Composable
private fun RecentSessions(model: AppModel) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        model.data.focusHistory.takeLast(5).asReversed().forEach { r ->
            val title = r.taskId?.let { id -> model.data.tasks.firstOrNull { it.id == id }?.title }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text("${r.minutes} min", style = MaterialTheme.typography.bodyLarge)
                Text(title ?: "No task", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (r.completed) "Done" else "Stopped", style = MaterialTheme.typography.bodyMedium, color = if (r.completed) Pixel.Green else Pixel.InkSoft)
            }
        }
    }
}

@Composable
private fun TaskChoice(title: String, rank: app.pokeplan.plan.Rank?, listName: String?, selected: Boolean, onClick: () -> Unit) {
    ChoiceRow(selected, onClick, lead = { if (rank != null) RankBadge(rank) }) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (listName != null) Text(listName, style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun FocusWatch(model: AppModel) {
    val store = model.store
    val session = model.data.focus ?: return
    val phone = model.phone
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        store.focusEvent(
            when {
                phone?.inCall == true -> FocusEvent.CallStarted
                phone?.screenOff == true -> FocusEvent.ScreenLocked
                else -> FocusEvent.Left
            },
        )
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (phone?.inCall == true) store.focusEvent(FocusEvent.CallStarted)
        else if (phone?.screenOff == true) store.focusEvent(FocusEvent.ScreenLocked)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        store.focusEvent(FocusEvent.CallEnded)
        store.focusEvent(FocusEvent.Returned)
    }

    val foreground = rememberInForeground()
    if (session.deepFocus && model.motion != null) {
        DisposableEffect(session.id, foreground) {
            if (foreground) model.motion.start { store.focusEvent(FocusEvent.Moved) }
            onDispose { model.motion.stop() }
        }
    }
}

@Composable
private fun RunningView(model: AppModel) {
    val store = model.store
    val session = model.data.focus ?: return
    val now = model.now
    val remaining = session.remainingMillis(now).coerceAtLeast(0)
    val total = session.durationMillis
    val paused = session.phase is Phase.Paused
    val away = session.phase is Phase.Away

    val angle = if (model.stillMotion() || paused) null else rememberInfiniteTransition().animateFloat(
        initialValue = -5f, targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse),
    )
    Box(Modifier.graphicsLayer { rotationZ = angle?.value ?: 0f }) { ItemIcon(if (store.earns(LifeModule.PLAN)) "mystery-egg" else "timer-ball", size = 200.dp) }

    SpeakerBox(model, if (away) Emotion.SIGH else if (paused) Emotion.NORMAL else Emotion.DETERMINED) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.fillMaxWidth()) {
            val focused = session.focusedMillis(now)
            Text(
                clock(if (session.countUp) focused / 1000 * 1000 else remaining), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            val elapsed = 1f - remaining.toFloat() / total
            if (!session.countUp) PixelBar(elapsed, color = Pixel.Tone, label = "${(elapsed * 100).toInt()} percent of the session done")
            val status = when {
                paused && (session.phase as Phase.Paused).reason == app.pokeplan.plan.PauseReason.CALL -> "Paused for a call"
                paused -> "Paused. Resume within ${FocusRules.EMERGENCY_PAUSE_MILLIS / 60_000} minutes."
                away && (session.phase as Phase.Away).handedOff -> "Away in an allowed app. Come back within ${FocusRules.HAND_OFF_MILLIS / 60_000} minutes."
                away -> "Away. Return to continue."
                else -> null
            }
            if (status != null) Text(status, style = MaterialTheme.typography.bodyLarge)
        }
    }

    val allowed = model.data.settings.focusAllowedApps
    val launcher = model.appLauncher
    if (launcher != null && allowed.isNotEmpty() && session.phase is Phase.Running) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            allowed.forEach { pkg ->
                PixelButton("Open ${launcher.label(pkg) ?: pkg}", {
                    if (launcher.open(pkg)) store.focusEvent(FocusEvent.HandedOff)
                }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            }
        }
    }

    val pausesLeft = FocusRules.EMERGENCY_PAUSES_PER_DAY - session.emergencyPausesUsed
    val emergency = (session.phase as? Phase.Paused)?.reason == app.pokeplan.plan.PauseReason.EMERGENCY
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        if (emergency) {
            PixelButton("Resume", { store.focusEvent(FocusEvent.EmergencyPauseEnded) }, Modifier.weight(1f), Pixel.Tone)
        } else {
            PixelButton("Pause", { store.focusEvent(FocusEvent.EmergencyPauseStarted) }, Modifier.weight(1f).semantics { contentDescription = "Pause, $pausesLeft left today" }, Pixel.Tone, enabled = pausesLeft > 0 && !paused)
        }
        var sure by remember { mutableStateOf(false) }
        LaunchedEffect(sure) { if (sure) { kotlinx.coroutines.delay(4_000); sure = false } }
        if (session.countUp && session.focusedMillis(now) >= FocusRules.RETRY_MINUTES * 60_000L) PixelButton("Stop", { store.focusEvent(FocusEvent.Stopped) }, Modifier.weight(1f), ModuleAccent.PLAN.accent)
        else PixelButton(if (sure) "End session?" else "End session", { if (sure) store.focusEvent(FocusEvent.GaveUp) else sure = true }, Modifier.weight(1f), if (sure) Pixel.Danger else Pixel.InkSoft)
    }
}

private fun clock(millis: Long): String {
    val total = (millis + 999) / 1000
    return "${(total / 60).toString().padStart(2, '0')}:${(total % 60).toString().padStart(2, '0')}"
}

@Composable
private fun AllowedApps(model: AppModel, launcher: app.pokeplan.app.platform.AppLauncher) {
    val store = model.store
    val allowed = model.data.settings.focusAllowedApps
    var choosing by remember { mutableStateOf(false) }
    if (choosing) app.pokeplan.ui.mint.AppChooser(launcher, { choosing = false }) { pkg ->
        if (pkg.isNotEmpty() && pkg !in allowed) store.changeSettings { it.copy(focusAllowedApps = (it.focusAllowedApps + pkg).take(MAX_ALLOWED_APPS)) }
        choosing = false
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(
                "Open one from Focus and the session waits up to ${FocusRules.HAND_OFF_MILLIS / 60_000} minutes for you. Any other app still ends it after 10 seconds.",
                style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
            )
            allowed.forEach { pkg ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text(launcher.label(pkg) ?: pkg, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    PixelButton("Remove", { store.changeSettings { s -> s.copy(focusAllowedApps = s.focusAllowedApps - pkg) } }, color = Pixel.InkSoft, compact = true)
                }
            }
            if (allowed.size < MAX_ALLOWED_APPS) PixelButton("Add an app", { choosing = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

private const val MAX_ALLOWED_APPS = 3

private fun Modifier.groundShadow(width: Dp): Modifier = drawBehind {
    val step = 2.dp.toPx()
    val rows = 4
    val top = size.height - step * 3
    for (row in 0 until rows) {
        val half = width.toPx() / 2f * (if (row == 0 || row == rows - 1) 0.65f else 1f)
        drawRect(Color.Black.copy(alpha = 0.25f), Offset(center.x - half, top + row * step), Size(half * 2, step))
    }
}
