package app.pokeplan.widgets

import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.link.DateGlance
import app.pokeplan.link.DateLine
import app.pokeplan.linkStore
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.layout.wrapContentSize
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import app.pokeplan.platform.AndroidCryPlayer
import app.pokeplan.R
import app.pokeplan.MainActivity
import app.pokeplan.app.BuddyReaction
import app.pokeplan.app.ReactionIcon
import app.pokeplan.app.BuddyScene
import app.pokeplan.app.GameStore
import app.pokeplan.care.Routine
import app.pokeplan.core.pokemon.Items
import app.pokeplan.plan.Phase
import app.pokeplan.plan.Rank
import app.pokeplan.ui.Place
import app.pokeplan.ui.plan.clock
import app.pokeplan.careStore
import app.pokeplan.baseStore
import app.pokeplan.app.base.DueWork
import app.pokeplan.app.base.dueWork
import app.pokeplan.app.base.finishDue
import app.pokeplan.careReadable
import app.pokeplan.mint.summary
import app.pokeplan.mintStore
import app.pokeplan.widgetStore
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import app.pokeplan.app.world.worldSettle
import app.pokeplan.app.plan.completeTask
import app.pokeplan.app.buddyEvent
import app.pokeplan.app.levelProgress
import app.pokeplan.app.pet
import app.pokeplan.app.useItem

private val red = Color(0xFFE84436)
private val paper = Color(0xFFF7F5F0)
private val panel = Color(0xFFFFFFFF)
private val ink = Color(0xFF252637)
private val soft = Color(0xFF666B7E)
private val shade = Color(0xFFE9E9EF)
private val green = Color(0xFF1E7F52)
private val blue = Color(0xFF2B6CCE)

private fun rankColor(rank: Rank) = when (rank) {
    Rank.E -> Color(0xFF666B7E)
    Rank.D -> Color(0xFF1E7F52)
    Rank.C -> Color(0xFF2C6CCC)
    Rank.B -> Color(0xFF946000)
    Rank.A -> Color(0xFFB42332)
}

private fun openApp(context: Context, tab: String? = null, pokemon: String? = null, addTask: Boolean = false) = actionStartActivity(
    Intent(context, MainActivity::class.java).apply {
        tab?.let { putExtra(MainActivity.EXTRA_TAB, it) }
        pokemon?.let { putExtra(MainActivity.EXTRA_POKEMON, it) }
        if (addTask) putExtra(MainActivity.EXTRA_ADD_TASK, true)
    },
)

@Composable
private fun WidgetHeader(header: Bitmap?, fallback: Color, onClick: Action, content: @Composable RowScope.() -> Unit) {
    Box(GlanceModifier.fillMaxWidth().height(44.dp).clickable(onClick)) {
        if (header != null) Image(ImageProvider(header), contentDescription = null, modifier = GlanceModifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Box(GlanceModifier.fillMaxSize().background(fallback)) {}
        Row(GlanceModifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

@Composable
private fun TickButton(description: String, done: Boolean = false, onClick: Action? = null) {
    val button = GlanceModifier.size(36.dp).background(if (done) shade else green).cornerRadius(18.dp).semantics { contentDescription = description }
    Box(if (onClick != null) button.clickable(onClick) else button, contentAlignment = Alignment.Center) {
        Text("✓", style = TextStyle(color = ColorProvider(if (done) green else Color.White), fontSize = 15.sp, fontWeight = FontWeight.Bold))
    }
}

suspend fun updateWidgets(context: Context) =
    updateWidgets(context, listOf(TodayWidget(), BuddyWidget(), FocusWidget(), CareWidget(), CareMoodWidget(), ChoresWidget(), WorldWidget(), MintWidget(), MintDueWidget(), CountdownWidget(), DatesWidget()))

private suspend fun updateWidgets(context: Context, widgets: List<GlanceAppWidget>) {
    val manager = GlanceAppWidgetManager(context)
    for (widget in widgets) {
        val ids = manager.getGlanceIds(widget.javaClass)
        if (ids.isEmpty()) continue
        val stamp = System.currentTimeMillis()
        for (id in ids) updateAppWidgetState(context, id) { it[RefreshKey] = stamp }
        widget.updateAll(context)
    }
}

private val RefreshKey = longPreferencesKey("refresh")

private suspend fun <T> GlanceAppWidget.provideFresh(context: Context, id: GlanceId, load: suspend () -> T, content: @Composable (T) -> Unit): Nothing {
    val offMain: suspend () -> T = { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { load() } }
    val first = offMain()
    val firstStamp = getAppWidgetState<Preferences>(context, id)[RefreshKey]
    provideContent {
        val stamp = currentState(RefreshKey)
        var value by remember { mutableStateOf(first) }
        LaunchedEffect(stamp) { if (stamp != firstStamp) value = offMain() }
        content(value)
    }
}

private val TaskIdKey = ActionParameters.Key<String>("taskId")

private fun density(context: Context) = context.resources.displayMetrics.density

private fun buddyScene(context: Context, store: GameStore, heightDp: Int, roundBottom: Boolean = true): Bitmap? {
    val buddy = store.data.player.buddy ?: return null
    val d = density(context)
    return WidgetArt.scene(
        context, BuddyScene.PLAN, BuddyScene.darkness(store.now.hour, store.now.minute),
        (420 * d).toInt(), (heightDp * d).toInt(), 20 * d, roundBottom,
    )
}

private fun GlanceModifier.pill(color: Color = panel) = background(color).cornerRadius(14.dp)

class CompleteTaskAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[TaskIdKey] ?: return
        val store = widgetStore(context)
        if (store.data.tasks.any { it.id == id && it.isOpen }) store.completeTask(id)
        updateWidgets(context)
    }
}

private data class TodayState(val list: TodayList, val name: String)

class TodayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) =
        provideFresh(context, id, { load(context) }) { (state, header) -> TodayContent(context, state, header) }

    private suspend fun load(context: Context): Pair<TodayState, Bitmap?> {
        val store = widgetStore(context)
        val list = if (store.data.onboarded) todayList(context, store) else TodayList(emptyList(), 0, 0, plan = true)
        val d = density(context)
        val header = buddyScene(context, store, 44, roundBottom = false)
            ?: WidgetArt.wallpaper(context, "bw07", (420 * d).toInt(), (44 * d).toInt(), 20 * d, d, roundBottom = false)
        return TodayState(list, store.data.trainerName) to header
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}

@Composable
private fun TodayContent(context: Context, state: TodayState, header: Bitmap?) {
    val list = state.list
    Column(GlanceModifier.fillMaxSize().background(paper).cornerRadius(20.dp)) {
        WidgetHeader(header, red, openApp(context, Place.PLANNER.name)) {
            Text(
                "Today", GlanceModifier.pill().padding(horizontal = 12.dp, vertical = 4.dp),
                style = TextStyle(color = ColorProvider(red), fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
            Spacer(GlanceModifier.defaultWeight())
            if (list.plan) {
                Text(
                    "+ Add", GlanceModifier.pill().padding(horizontal = 10.dp, vertical = 4.dp).semantics { contentDescription = "Add a task" }
                        .clickable(rippleOverride = R.drawable.no_ripple, onClick = openApp(context, Place.PLANNER.name, addTask = true)),
                    style = TextStyle(color = ColorProvider(green), fontSize = 13.sp, fontWeight = FontWeight.Bold),
                )
                Spacer(GlanceModifier.width(6.dp))
            }
            if (list.total > 0) Text(
                "${list.done} of ${list.total} done", GlanceModifier.pill().padding(horizontal = 10.dp, vertical = 4.dp),
                style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp, fontWeight = FontWeight.Medium),
            )
        }
        Column(GlanceModifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
            if (list.total > 0) {
                LinearProgressIndicator(
                    progress = list.done.toFloat() / list.total,
                    modifier = GlanceModifier.fillMaxWidth().height(6.dp),
                    color = ColorProvider(green), backgroundColor = ColorProvider(shade),
                )
                Spacer(GlanceModifier.height(6.dp))
            }
            if (list.rows.isEmpty()) {
                Text(
                    when {
                        state.name.isEmpty() -> "Open PokéLife to start"
                        list.done > 0 -> "All done for today"
                        list.plan -> "Nothing planned. Tap to add a task."
                        else -> "Nothing planned for today"
                    },
                    GlanceModifier.clickable(openApp(context, if (list.plan) Place.PLANNER.name else null)),
                    style = TextStyle(color = ColorProvider(soft), fontSize = 13.sp),
                )
            } else {
                LazyColumn {
                    items(list.rows, itemId = { (it.kind + it.id).hashCode().toLong() }) { row -> TodayLine(context, row) }
                }
            }
        }
    }
}

@Composable
private fun TodayLine(context: Context, row: TodayRow) {
    val place = when (row.kind) {
        TODAY_ROUTINE -> Place.CARE
        TODAY_CHORE -> Place.BASE
        else -> Place.PLANNER
    }
    val tick = when (row.kind) {
        TODAY_ROUTINE -> actionRunCallback<CompleteRoutineAction>(actionParametersOf(RoutineIdKey to row.id))
        TODAY_CHORE -> actionRunCallback<FinishChoreAction>(actionParametersOf(DueWorkKey to row.id))
        else -> actionRunCallback<CompleteTaskAction>(actionParametersOf(TaskIdKey to row.id))
    }
    Row(GlanceModifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        val rank = row.rank
        val icon = row.icon?.let { WidgetArt.item(context, it, 1) }
        if (rank != null) Box(GlanceModifier.size(26.dp).background(rankColor(rank)), contentAlignment = Alignment.Center) {
            Text(rank.letter.toString(), style = TextStyle(color = ColorProvider(Color.White), fontSize = 13.sp, fontWeight = FontWeight.Bold))
        } else if (icon != null) {
            Image(ImageProvider(icon), contentDescription = null, modifier = GlanceModifier.size(26.dp))
        } else Spacer(GlanceModifier.width(26.dp))
        Spacer(GlanceModifier.width(10.dp))
        Text(
            row.title, GlanceModifier.defaultWeight().clickable(openApp(context, place.name)),
            style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp), maxLines = 2,
        )
        Spacer(GlanceModifier.width(8.dp))
        TickButton("Finish ${row.title}", onClick = tick)
    }
}

private object BuddyTalk {
    private const val FILE = "buddy_widget"
    private const val SHOWN_MILLIS = 4_000L

    fun last(context: Context): ReactionIcon? = ReactionIcon.of(context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("icon", null))

    fun show(context: Context, icon: ReactionIcon) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString("icon", icon.key).putLong("until", System.currentTimeMillis() + SHOWN_MILLIS).apply()
    }

    fun current(context: Context): ReactionIcon? {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        if (System.currentTimeMillis() > prefs.getLong("until", 0)) return null
        return ReactionIcon.of(prefs.getString("icon", null))
    }

    fun remaining(context: Context): Long =
        (context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getLong("until", 0) - System.currentTimeMillis()).coerceAtLeast(0)

    fun celebrated(context: Context): Long = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getLong("celebrated", 0)
    fun celebrate(context: Context, at: Long) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putLong("celebrated", at).apply()

    suspend fun settleLater(context: Context) {
        delay(SHOWN_MILLIS + 300)
        updateWidgets(context)
    }
}

suspend fun announceBuddyEvent(context: Context, updateWhenQuiet: Boolean = false) {
    val store = widgetStore(context)
    val event = store.buddyEvent()
    if (event != null && event.atMillis > BuddyTalk.celebrated(context) && !stillWidgets(context, store)) {
        BuddyTalk.celebrate(context, event.atMillis)
        BuddyTalk.show(context, event.event.icon)
        updateWidgets(context)
        BuddyTalk.settleLater(context)
    } else if (updateWhenQuiet) {
        updateWidgets(context)
    }
}


class PetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val store = widgetStore(context)
        store.pet()
        if (store.data.settings.haptics) app.pokeplan.platform.AndroidHaptics(context).tick()
        store.data.player.buddy?.takeIf { store.data.settings.criesLevel > 0f && !app.pokeplan.platform.AndroidPhoneState(context).hushed }
            ?.let { AndroidCryPlayer.shared(context).play(it.speciesId, store.data.settings.criesLevel * app.pokeplan.ui.Loudness.cry(it.speciesId)) }
        BuddyTalk.show(context, store.data.player.buddy?.let { BuddyReaction.pet(it, store.now.hour, avoid = BuddyTalk.last(context)) } ?: ReactionIcon.HEART)
        updateWidgets(context)
        BuddyTalk.settleLater(context)
    }
}

class FeedAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val store = widgetStore(context)
        val buddy = store.data.player.buddy ?: return
        val berry = store.buddyBerry() ?: return
        store.useItem(berry, buddy.id)
        BuddyTalk.show(context, BuddyReaction.feed(buddy, avoid = BuddyTalk.last(context)))
        updateWidgets(context)
        BuddyTalk.settleLater(context)
    }
}

private data class BuddyState(
    val name: String?, val buddyId: String?, val level: Int, val progress: Float, val reaction: Bitmap?, val description: String,
    val scene: Bitmap?, val still: Bitmap?, val idle: RemoteViews?, val berryName: String?, val berryIcon: Bitmap?,
)

class BuddyWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(DpSize(110.dp, 110.dp), DpSize(250.dp, 110.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) =
        provideFresh(context, id, { load(context) }) { BuddyContent(context, it) }

    private suspend fun load(context: Context): BuddyState {
        val store = widgetStore(context)
        val buddy = store.data.player.buddy
        val moment = BuddyTalk.current(context)
        if (moment != null) scheduleWidgetRefresh(context, BuddyTalk.remaining(context) + 300)
        val berry = store.buddyBerry()
        val d = density(context)
        val darkness = BuddyScene.darkness(store.now.hour, store.now.minute)
        val focusing = store.data.focus != null
        val sleep = if (buddy != null && focusing) WidgetArt.sleepFrames(context, buddy.shownForm.id, buddy.isShiny, CosmeticForms.artKey(buddy)) else null
        val animated = when {
            buddy == null || stillWidgets(context, store) -> null
            focusing -> sleep
            else -> WidgetArt.idleFrames(context, buddy.shownForm.id, buddy.isShiny, CosmeticForms.artKey(buddy))
        }
        val idle = animated?.let { frames ->
            RemoteViews(context.packageName, R.layout.widget_sprite).also { flipper ->
                frames.forEach { bitmap ->
                    flipper.addView(R.id.sprite_flipper, RemoteViews(context.packageName, R.layout.widget_sprite_frame).also { it.setImageViewBitmap(R.id.sprite_frame, bitmap) })
                }
                flipper.setContentDescription(R.id.sprite_flipper, "${buddy?.nickname}, level ${buddy?.level}")
            }
        }
        return BuddyState(
            name = buddy?.nickname, buddyId = buddy?.id, level = buddy?.level ?: 1, progress = buddy?.let { store.levelProgress(it) } ?: 0f,
            reaction = moment?.let { WidgetArt.reaction(context, it, (36 * d).toInt()) }, description = "${buddy?.nickname}, level ${buddy?.level}",
            scene = buddy?.let { WidgetArt.scene(context, BuddyScene.PLAN, darkness, (420 * d).toInt(), (200 * d).toInt(), 20 * d) },
            still = if (idle == null) buddy?.let { sleep?.first() ?: WidgetArt.still(context, it.shownForm.id, it.isShiny, CosmeticForms.artKey(it)) } else null,
            idle = idle, berryName = berry?.let { Items.get(it)?.name }, berryIcon = berry?.let { WidgetArt.item(context, it, 2) },
        )
    }
}

class BuddyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BuddyWidget()
}

@Composable
private fun BuddyContent(context: Context, s: BuddyState) {
    val height = LocalSize.current.height
    val box = (height.value * 0.72f).dp
    Box(GlanceModifier.fillMaxSize().cornerRadius(20.dp).clickable(rippleOverride = R.drawable.no_ripple, onClick = openApp(context))) {
        if (s.scene != null) Image(ImageProvider(s.scene), contentDescription = null, modifier = GlanceModifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Box(GlanceModifier.fillMaxSize().background(Color(0xFF8FCB7F))) {}
        if (s.name == null) {
            Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Open PokéLife to start", GlanceModifier.pill().padding(horizontal = 12.dp, vertical = 8.dp), style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp))
            }
            return@Box
        }
        Box(GlanceModifier.fillMaxSize().padding(bottom = 6.dp), contentAlignment = Alignment.BottomCenter) {
            Box(GlanceModifier.size(box).clickable(rippleOverride = R.drawable.no_ripple, onClick = actionRunCallback<PetAction>())) {
                if (s.idle != null) AndroidRemoteViews(remoteViews = s.idle, modifier = GlanceModifier.fillMaxSize())
                else if (s.still != null) Image(ImageProvider(s.still), contentDescription = s.description, modifier = GlanceModifier.fillMaxSize(), contentScale = ContentScale.Fit)
            }
        }
        Box(GlanceModifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.BottomStart) {
            Column(
                GlanceModifier.background(Color(0x66000000)).cornerRadius(12.dp).padding(horizontal = 8.dp, vertical = 5.dp)
                    .clickable(rippleOverride = R.drawable.no_ripple, onClick = openApp(context, "COLLECTION", s.buddyId))
                    .semantics { contentDescription = "${s.name}, level ${s.level}, ${(s.progress * 100).toInt()} percent to the next level" },
            ) {
                Text("${s.name}  Lv. ${s.level}", style = TextStyle(color = ColorProvider(Color.White), fontSize = 13.sp, fontWeight = FontWeight.Medium))
                Spacer(GlanceModifier.height(3.dp))
                LinearProgressIndicator(
                    progress = s.progress, modifier = GlanceModifier.width(72.dp).height(3.dp),
                    color = ColorProvider(Color(0xFFFFCB05)), backgroundColor = ColorProvider(Color(0x55FFFFFF)),
                )
            }
        }
        if (s.berryIcon != null) Box(GlanceModifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.BottomEnd) {
            Box(
                GlanceModifier.size(40.dp).background(Color(0xCCFFFFFF)).cornerRadius(20.dp)
                    .semantics { contentDescription = "Give ${s.name} a ${s.berryName ?: "berry"}" }.clickable(rippleOverride = R.drawable.no_ripple, onClick = actionRunCallback<FeedAction>()),
                contentAlignment = Alignment.Center,
            ) { Image(ImageProvider(s.berryIcon), contentDescription = null, modifier = GlanceModifier.size(28.dp)) }
        }
        if (s.reaction != null) Box(GlanceModifier.fillMaxSize().padding(top = 6.dp), contentAlignment = Alignment.TopCenter) {
            Image(ImageProvider(s.reaction), contentDescription = "reaction", modifier = GlanceModifier.size(36.dp))
        }
    }
}

private data class FocusState(
    val running: Boolean, val title: String, val detail: String, val wallpaper: Bitmap?, val egg: Bitmap?,
    val countdown: RemoteViews? = null,
)

class FocusWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(DpSize(110.dp, 55.dp), DpSize(110.dp, 110.dp), DpSize(250.dp, 110.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) =
        provideFresh(context, id, { load(context) }) { FocusContent(context, it) }

    private suspend fun load(context: Context): FocusState {
        val store = widgetStore(context)
        val session = store.data.focus
        val backdrop = buddyScene(context, store, 200)
            ?: WidgetArt.wallpaper(context, "bw11", (420 * density(context)).toInt(), (200 * density(context)).toInt(), 20 * density(context), density(context))
        return if (session != null && !session.isFinished) {
            val end = session.startedAtMillis + session.durationMillis + session.pausedMillis
            val paused = session.phase is Phase.Paused
            FocusState(
                running = true,
                title = if (paused) "Paused" else "Focusing",
                detail = if (paused) "Open the app to continue" else if (session.countUp) "Stop in the app when done" else "Focus ends at ${clock(end)}",
                countdown = if (paused) null else RemoteViews(context.packageName, R.layout.widget_countdown).also {
                    val left = if (session.countUp) -session.focusedMillis(store.nowMillis) else (end - store.nowMillis).coerceAtLeast(0)
                    it.setChronometerCountDown(R.id.countdown, !session.countUp)
                    it.setChronometer(R.id.countdown, SystemClock.elapsedRealtime() + left, null, true)
                },
                wallpaper = backdrop,
                egg = WidgetArt.item(context, "mystery-egg", 3),
            )
        } else {
            FocusState(
                running = false, title = "Start focus", detail = "${store.data.settings.defaultFocusMinutes} min session",
                wallpaper = backdrop,
                egg = WidgetArt.item(context, "mystery-egg", 3),
            )
        }
    }

    private fun clock(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).let { app.pokeplan.ui.AppFormats.time(it.hour, it.minute) }
}

class FocusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FocusWidget()
}

@Composable
private fun FocusContent(context: Context, s: FocusState) {
    val tall = LocalSize.current.height >= 100.dp
    Box(GlanceModifier.fillMaxSize().cornerRadius(20.dp).clickable(openApp(context, Place.FOCUS.name))) {
        if (s.wallpaper != null) Image(ImageProvider(s.wallpaper), contentDescription = null, modifier = GlanceModifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Box(GlanceModifier.fillMaxSize().background(red)) {}
        Row(GlanceModifier.fillMaxSize().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (s.egg != null && tall) {
                Image(ImageProvider(s.egg), contentDescription = null, modifier = GlanceModifier.size(64.dp))
                Spacer(GlanceModifier.width(8.dp))
            }
            Column(GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    s.title, GlanceModifier.background(red).cornerRadius(14.dp).padding(horizontal = 12.dp, vertical = 5.dp),
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 15.sp, fontWeight = FontWeight.Bold),
                )
                Spacer(GlanceModifier.height(4.dp))
                if (s.countdown != null) AndroidRemoteViews(remoteViews = s.countdown, modifier = GlanceModifier.wrapContentSize())
                Text(
                    s.detail, GlanceModifier.pill().padding(horizontal = 8.dp, vertical = 3.dp),
                    style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp), maxLines = 2,
                )
            }
        }
    }
}

private val RoutineIdKey = ActionParameters.Key<String>("routineId")

class CompleteRoutineAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[RoutineIdKey] ?: return
        val game = widgetStore(context)
        if (!careIsLocked(game)) {
            val care = careStore(context, game)
            if (care.todayRoutines().any { it.id == id && !it.doneOn(care.today) }) care.completeRoutine(id)
        }
        updateWidgets(context)
    }
}

private fun careIsLocked(game: app.pokeplan.app.GameStore): Boolean = Place.CARE.name in game.data.settings.lockedModules

private data class CareState(val started: Boolean, val locked: Boolean, val routines: List<Routine>, val done: Int, val diarySaved: Boolean, val today: kotlinx.datetime.LocalDate)

class CareWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) =
        provideFresh(context, id, { load(context) }) { (state, header) -> CareContent(context, state, header) }

    private suspend fun load(context: Context): Pair<CareState, Bitmap?> {
        val game = widgetStore(context)
        val locked = careIsLocked(game)
        val care = careStore(context, game)
        val today = if (locked) emptyList() else care.todayRoutines()
        val d = density(context)
        val dark = BuddyScene.darkness(game.now.hour, game.now.minute)
        val header = WidgetArt.scene(context, BuddyScene.CARE, dark, (420 * d).toInt(), (44 * d).toInt(), 20 * d, roundBottom = false)
        val state = CareState(
            started = game.data.onboarded, locked = locked,
            routines = today.sortedBy { it.doneOn(care.today) }.take(8),
            done = today.count { it.doneOn(care.today) }, diarySaved = !locked && care.diaryToday() != null, today = care.today,
        )
        return state to header
    }
}

class CareWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CareWidget()
}

@Composable
private fun CareContent(context: Context, state: CareState, header: Bitmap?) {
    val open = openApp(context, Place.CARE.name)
    Column(GlanceModifier.fillMaxSize().background(paper).cornerRadius(20.dp)) {
        WidgetHeader(header, green, open) {
            Text(
                "Care", GlanceModifier.pill().padding(horizontal = 12.dp, vertical = 4.dp),
                style = TextStyle(color = ColorProvider(green), fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
            Spacer(GlanceModifier.defaultWeight())
            if (state.routines.isNotEmpty()) Text(
                "${state.done} of ${state.routines.size} done", GlanceModifier.pill().padding(horizontal = 10.dp, vertical = 4.dp),
                style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp, fontWeight = FontWeight.Medium),
            )
        }
        Column(GlanceModifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
            if (!state.started) {
                Text(
                    "Open PokéLife to start",
                    GlanceModifier.clickable(openApp(context, null)),
                    style = TextStyle(color = ColorProvider(soft), fontSize = 13.sp),
                )
                return@Column
            }
            if (state.locked) {
                Text("Locked. Open Care to see your routines.", GlanceModifier.clickable(open), style = TextStyle(color = ColorProvider(soft), fontSize = 13.sp))
                return@Column
            }
            Text(
                if (state.diarySaved) "Diary card saved today" else "Diary card: how did today feel?",
                GlanceModifier.fillMaxWidth().padding(bottom = 6.dp).clickable(open),
                style = TextStyle(color = ColorProvider(soft), fontSize = 13.sp),
            )
            if (state.routines.isEmpty()) {
                Text("No routines today. Tap to add one.", GlanceModifier.clickable(open), style = TextStyle(color = ColorProvider(soft), fontSize = 13.sp))
            } else LazyColumn {
                items(state.routines, itemId = { it.id.hashCode().toLong() }) { r ->
                    val done = r.doneOn(state.today)
                    Row(GlanceModifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        val icon = r.icon?.let { WidgetArt.item(context, it, 1) }
                        if (icon != null) {
                            Image(ImageProvider(icon), contentDescription = null, modifier = GlanceModifier.size(26.dp))
                            Spacer(GlanceModifier.width(10.dp))
                        }
                        Text(
                            r.title + (r.time?.let { "  ${clock(it)}" } ?: ""),
                            GlanceModifier.defaultWeight().clickable(open),
                            style = TextStyle(color = ColorProvider(if (done) soft else ink), fontSize = 13.sp), maxLines = 2,
                        )
                        Spacer(GlanceModifier.width(8.dp))
                        if (done) TickButton("${r.title}, done today", done = true)
                        else TickButton("Done: ${r.title}", onClick = actionRunCallback<CompleteRoutineAction>(actionParametersOf(RoutineIdKey to r.id)))
                    }
                }
            }
        }
    }
}


internal val DueWorkKey = ActionParameters.Key<String>("dueWork")

class FinishChoreAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val key = parameters[DueWorkKey] ?: return
        val game = widgetStore(context)
        if (Place.BASE.name !in game.data.settings.lockedModules) baseStore(context, game).finishDue(key)
        updateWidgets(context)
    }
}

private data class ChoresState(val started: Boolean, val locked: Boolean, val due: List<DueWork>)

class ChoresWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) =
        provideFresh(context, id, { load(context) }) { (state, header) -> ChoresContent(context, state, header) }

    private fun load(context: Context): Pair<ChoresState, Bitmap?> {
        val game = widgetStore(context)
        val locked = Place.BASE.name in game.data.settings.lockedModules
        val due = if (locked) emptyList() else dueWork(baseStore(context, game).data, game.today, game.data.settings.weekStart).take(8)
        val d = density(context)
        val dark = BuddyScene.darkness(game.now.hour, game.now.minute)
        val header = WidgetArt.scene(context, BuddyScene.BASE, dark, (420 * d).toInt(), (44 * d).toInt(), 20 * d, roundBottom = false)
        return ChoresState(game.data.onboarded, locked, due) to header
    }
}

class ChoresWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ChoresWidget()
}

@Composable
private fun ChoresContent(context: Context, state: ChoresState, header: Bitmap?) {
    val open = openApp(context, Place.BASE.name)
    Column(GlanceModifier.fillMaxSize().background(paper).cornerRadius(20.dp)) {
        WidgetHeader(header, green, open) {
            Text(
                "Chores today", GlanceModifier.pill().padding(horizontal = 12.dp, vertical = 4.dp),
                style = TextStyle(color = ColorProvider(green), fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
        }
        Column(GlanceModifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
            val notice = when {
                !state.started -> "Open PokéLife to start"
                state.locked -> "Locked. Open Base to see your chores."
                state.due.isEmpty() -> "Nothing due today."
                else -> null
            }
            if (notice != null) Text(notice, GlanceModifier.clickable(open), style = TextStyle(color = ColorProvider(soft), fontSize = 13.sp))
            else LazyColumn {
                items(state.due, itemId = { it.key.hashCode().toLong() }) { work ->
                    Row(GlanceModifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(work.title, GlanceModifier.defaultWeight().clickable(open), style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp), maxLines = 2)
                        Spacer(GlanceModifier.width(8.dp))
                        TickButton("Done: ${work.title}", onClick = actionRunCallback<FinishChoreAction>(actionParametersOf(DueWorkKey to work.key)))
                    }
                }
            }
        }
    }
}

internal val MoodLevelKey = ActionParameters.Key<Int>("moodLevel")

class SetMoodAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val level = parameters[MoodLevelKey] ?: return
        val game = widgetStore(context)
        if (careReadable(context) && !careIsLocked(game)) {
            val care = careStore(context, game)
            if (care.diaryToday()?.mood == null) care.setMood(level)
        }
        updateWidgets(context)
    }
}

private data class MoodState(val started: Boolean, val readable: Boolean, val saved: Boolean)

class CareMoodWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) =
        provideFresh(context, id, { load(context) }) { MoodContent(context, it) }

    private fun load(context: Context): MoodState {
        val game = widgetStore(context)
        val readable = careReadable(context) && !careIsLocked(game)
        return MoodState(game.data.onboarded, readable, readable && careStore(context, game).diaryToday()?.mood != null)
    }
}

class CareMoodWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CareMoodWidget()
}

@Composable
private fun MoodContent(context: Context, state: MoodState) {
    val open = openApp(context, Place.CARE.name)
    Column(GlanceModifier.fillMaxSize().background(paper).cornerRadius(20.dp).padding(12.dp).clickable(open), verticalAlignment = Alignment.CenterVertically) {
        Text(
            when {
                !state.started -> "Open PokéLife to start"
                !state.readable -> "Open PokéLife to check in"
                state.saved -> "Saved today"
                else -> "How is today?"
            },
            style = TextStyle(color = ColorProvider(ink), fontSize = 14.sp, fontWeight = FontWeight.Medium),
        )
        if (state.started && state.readable && !state.saved) Row(GlanceModifier.fillMaxWidth().padding(top = 8.dp)) {
            listOf("Rough", "Low", "Okay", "Good", "Great").forEachIndexed { i, word ->
                Box(GlanceModifier.defaultWeight().padding(horizontal = 2.dp)) {
                    Box(
                        GlanceModifier.fillMaxWidth().height(40.dp).pill().clickable(actionRunCallback<SetMoodAction>(actionParametersOf(MoodLevelKey to i + 1))),
                        contentAlignment = Alignment.Center,
                    ) { Text(word, style = TextStyle(color = ColorProvider(green), fontSize = 12.sp), maxLines = 1) }
                }
            }
        }
    }
}


private val teal = Color(0xFF0E8F85)

private data class WorldState(val started: Boolean, val rank: String, val lines: List<String>, val finds: Int, val jobsReady: Int)

class CountdownWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) =
        provideFresh(context, id, { countdownState(context) }) { row -> CountdownContent(context, row) }
}

internal suspend fun countdownState(context: Context): app.pokeplan.plan.CountdownRow? {
    val store = widgetStore(context)
    return app.pokeplan.plan.Countdowns.widget(store.data.dayCounts, store.data.settings.widgetCountdown, store.today)
}

class CountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CountdownWidget()
}

@Composable
private fun CountdownContent(context: Context, row: app.pokeplan.plan.CountdownRow?) {
    Column(
        GlanceModifier.fillMaxSize().background(paper).cornerRadius(20.dp).padding(12.dp).clickable(openApp(context, Place.PLANNER.name)),
        verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (row == null) Text("No countdown yet", style = TextStyle(color = ColorProvider(soft), fontSize = 14.sp))
        else {
            Text("${row.days}", style = TextStyle(color = ColorProvider(ink), fontSize = 34.sp, fontWeight = FontWeight.Bold))
            Text(
                (if (row.days == 1) "day " else "days ") + if (row.countdown.since) "since" else "to",
                style = TextStyle(color = ColorProvider(soft), fontSize = 13.sp),
            )
            Text(row.countdown.title, style = TextStyle(color = ColorProvider(ink), fontSize = 15.sp, fontWeight = FontWeight.Medium), maxLines = 2)
        }
    }
}

class WorldWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) =
        provideFresh(context, id, { load(context) }) { (state, header) -> WorldContent(context, state, header) }

    private suspend fun load(context: Context): Pair<WorldState, Bitmap?> {
        val game = widgetStore(context)
        game.worldSettle()
        val world = game.data.world
        val d = density(context)
        val header = WidgetArt.scene(context, "forest", BuddyScene.darkness(game.now.hour, game.now.minute), (420 * d).toInt(), (44 * d).toInt(), 20 * d, roundBottom = false)
        val lines = world.slots().map { team ->
            val trip = team.expedition?.takeIf { it.job == app.pokeplan.world.Pursuit.EXPLORE }
            val dungeon = trip?.let { app.pokeplan.world.Dungeons.byId(it.dungeonId) }
            when {
                dungeon != null -> "Team ${team.id}: ${dungeon.name}, floor ${trip.floorsClimbed % dungeon.floors + 1} of ${dungeon.floors}"
                team.members.isEmpty() -> "Team ${team.id}: no one yet"
                else -> "Team ${team.id}: resting at camp"
            }
        }
        return WorldState(game.data.onboarded, world.rank.label, lines, world.finds.size, world.missions.count { it.done }) to header
    }
}

class WorldWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WorldWidget()
}

@Composable
private fun WorldContent(context: Context, state: WorldState, header: Bitmap?) {
    val open = openApp(context, Place.WORLD.name)
    Column(GlanceModifier.fillMaxSize().background(paper).cornerRadius(20.dp)) {
        WidgetHeader(header, teal, open) {
            Text(
                "World", GlanceModifier.pill().padding(horizontal = 12.dp, vertical = 4.dp),
                style = TextStyle(color = ColorProvider(teal), fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
            Spacer(GlanceModifier.defaultWeight())
            if (state.started) Text(
                "${state.rank} rank", GlanceModifier.pill().padding(horizontal = 10.dp, vertical = 4.dp),
                style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp, fontWeight = FontWeight.Medium),
            )
        }
        Column(GlanceModifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp).clickable(open)) {
            if (!state.started) {
                Text("Open PokéLife to start", style = TextStyle(color = ColorProvider(soft), fontSize = 13.sp))
                return@Column
            }
            state.lines.forEach { line -> Text(line, GlanceModifier.fillMaxWidth().padding(vertical = 3.dp), style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp), maxLines = 2) }
            val extra = listOfNotNull(
                if (state.finds > 0) "${state.finds} to recruit" else null,
                if (state.jobsReady > 0) "${state.jobsReady} job${if (state.jobsReady == 1) "" else "s"} to claim" else null,
            )
            if (extra.isNotEmpty()) Text(extra.joinToString(", "), GlanceModifier.padding(top = 4.dp), style = TextStyle(color = ColorProvider(teal), fontSize = 13.sp, fontWeight = FontWeight.Bold))
        }
    }
}


private val gold = Color(0xFF8A6700)

internal object MintReveal {
    const val SHOWN_MILLIS = 5_000L
    private const val FILE = "mint_widget"

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun show(context: Context, now: Long = System.currentTimeMillis()) = prefs(context).edit().putLong("until", now + SHOWN_MILLIS).apply()

    fun shown(context: Context, now: Long = System.currentTimeMillis()): Boolean =
        prefs(context).getLong("until", 0) - now in 1..SHOWN_MILLIS
}

class RevealMintAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        MintReveal.show(context)
        updateWidgets(context, mintWidgets())
        delay(MintReveal.SHOWN_MILLIS + 100)
        updateWidgets(context, mintWidgets())
    }
}

private fun mintWidgets() = listOf(MintWidget(), MintDueWidget())

private fun mintTap(state: MintState, open: Action): Action = if (state.canReveal) actionRunCallback<RevealMintAction>() else open

internal data class MintState(
    val started: Boolean, val locked: Boolean, val hidden: Boolean, val canReveal: Boolean, val summary: app.pokeplan.mint.OverviewSummary?,
    val windowLabel: String, val today: kotlinx.datetime.LocalDate,
)

internal fun loadMint(context: Context): Pair<MintState, Bitmap?> {
    val game = widgetStore(context)
    val data = mintStore(context, game).data
    val today = game.today
    val d = density(context)
    val header = WidgetArt.scene(context, BuddyScene.MINT, BuddyScene.darkness(game.now.hour, game.now.minute), (420 * d).toInt(), (44 * d).toInt(), 20 * d, roundBottom = false)
    val locked = data.settings.gate
    val summary = if (locked || data.accounts.none { it.status == app.pokeplan.mint.AccountStatus.ACTIVE }) null else app.pokeplan.mint.OverviewCounts.summary(data, today, limit = 8)
    val hidden = data.settings.hideValues || !MintReveal.shown(context)
    val canReveal = hidden && !data.settings.hideValues && summary != null
    return MintState(game.data.onboarded, locked, hidden, canReveal, summary, data.settings.overviewWindow.label, today) to header
}

internal fun money(state: MintState, minor: Long): String = app.pokeplan.mint.Money.format(minor, state.summary?.currency ?: "PHP", state.hidden)

private fun dueDay(state: MintState, item: app.pokeplan.mint.DueItem): String = when {
    item.overdue -> "Overdue"
    item.day == state.today -> "Today"
    else -> app.pokeplan.ui.AppFormats.dayMonth(item.day)
}

class MintWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) =
        provideFresh(context, id, { loadMint(context) }) { (state, header) -> MintOverviewContent(context, state, header) }
}

class MintWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MintWidget()
}

class MintDueWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) =
        provideFresh(context, id, { loadMint(context) }) { (state, header) -> MintDueContent(context, state, header) }
}

class MintDueWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MintDueWidget()
}

private fun mintNotice(state: MintState): String? = when {
    !state.started -> "Open PokéLife to start"
    state.locked -> "Locked. Open Mint to see your money."
    state.summary == null -> "Add an account in Mint to see your overview."
    else -> null
}

@Composable
private fun MintFrame(context: Context, state: MintState, header: Bitmap?, title: String, content: @Composable ColumnScope.() -> Unit) {
    val open = openApp(context, Place.MINT.name)
    Column(GlanceModifier.fillMaxSize().background(paper).cornerRadius(20.dp)) {
        WidgetHeader(header, gold, open) {
            Text(
                title, GlanceModifier.pill().padding(horizontal = 12.dp, vertical = 4.dp),
                style = TextStyle(color = ColorProvider(gold), fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
            Spacer(GlanceModifier.defaultWeight())
            if (mintNotice(state) == null) Text(
                state.windowLabel, GlanceModifier.pill().padding(horizontal = 10.dp, vertical = 4.dp),
                style = TextStyle(color = ColorProvider(ink), fontSize = 12.sp, fontWeight = FontWeight.Medium),
            )
        }
        Column(GlanceModifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp).clickable(mintTap(state, open)), content = content)
    }
}

@Composable
private fun MintOverviewContent(context: Context, state: MintState, header: Bitmap?) {
    MintFrame(context, state, header, "Mint") {
        val notice = mintNotice(state)
        val s = state.summary
        if (notice != null || s == null) {
            Text(notice ?: "", style = TextStyle(color = ColorProvider(soft), fontSize = 13.sp))
            return@MintFrame
        }
        Text("Available", style = TextStyle(color = ColorProvider(soft), fontSize = 12.sp))
        Text(money(state, s.availableMinor), style = TextStyle(color = ColorProvider(ink), fontSize = 24.sp, fontWeight = FontWeight.Bold), maxLines = 1)
        Spacer(GlanceModifier.height(4.dp))
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Net position", GlanceModifier.defaultWeight(), style = TextStyle(color = ColorProvider(soft), fontSize = 13.sp))
            Text(money(state, s.netMinor), style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp, fontWeight = FontWeight.Medium), maxLines = 1)
        }
        Row(GlanceModifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (s.dueCount == 0) "Nothing due" else "Due (${s.dueCount})", GlanceModifier.defaultWeight(), style = TextStyle(color = ColorProvider(soft), fontSize = 13.sp))
            if (s.dueCount > 0) Text(money(state, s.dueMinor), style = TextStyle(color = ColorProvider(gold), fontSize = 13.sp, fontWeight = FontWeight.Bold), maxLines = 1)
        }
    }
}

@Composable
private fun MintDueContent(context: Context, state: MintState, header: Bitmap?) {
    MintFrame(context, state, header, "Mint due") {
        val notice = mintNotice(state)
        val s = state.summary
        if (notice != null || s == null) {
            Text(notice ?: "", style = TextStyle(color = ColorProvider(soft), fontSize = 13.sp))
            return@MintFrame
        }
        if (s.next.isEmpty()) {
            Text("Nothing due. ${state.windowLabel}.", style = TextStyle(color = ColorProvider(soft), fontSize = 13.sp))
            return@MintFrame
        }
        val tap = mintTap(state, openApp(context, Place.MINT.name))
        LazyColumn {
            items(s.next, itemId = { (it.name + it.day).hashCode().toLong() }) { item ->
                Row(GlanceModifier.fillMaxWidth().padding(vertical = 3.dp).clickable(tap), verticalAlignment = Alignment.CenterVertically) {
                    Text(item.widgetName, GlanceModifier.defaultWeight(), style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp), maxLines = 1)
                    Spacer(GlanceModifier.width(6.dp))
                    Text(
                        dueDay(state, item), style = TextStyle(color = ColorProvider(if (item.overdue) Color(0xFFB42332) else soft), fontSize = 12.sp),
                        maxLines = 1,
                    )
                    item.amountMinor?.let { Text("  " + money(state, it), style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp, fontWeight = FontWeight.Medium), maxLines = 1) }
                }
            }
        }
    }
}

private data class DatesState(val started: Boolean, val locked: Boolean, val names: Boolean, val lines: List<DateLine>, val today: kotlinx.datetime.LocalDate)

class DatesWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) =
        provideFresh(context, id, { load(context) }) { (state, header) -> DatesContent(context, state, header) }

    private fun load(context: Context): Pair<DatesState, Bitmap?> {
        val game = widgetStore(context)
        val locked = Place.LINK.name in game.data.settings.lockedModules
        val data = if (locked) null else linkStore(context, game).data
        val lines = data?.let { DateGlance.lines(it, game.today) }.orEmpty()
        val d = density(context)
        val dark = BuddyScene.darkness(game.now.hour, game.now.minute)
        val header = WidgetArt.scene(context, BuddyScene.LINK, dark, (420 * d).toInt(), (44 * d).toInt(), 20 * d, roundBottom = false)
        return DatesState(game.data.onboarded, locked, data?.settings?.dateWidgetNames == true, lines, game.today) to header
    }
}

class DatesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DatesWidget()
}

private fun datesDay(line: DateLine): String =
    if (line.daysAway == 0) "Today" else app.pokeplan.ui.AppFormats.dayMonth(line.day)

@Composable
private fun DatesContent(context: Context, state: DatesState, header: Bitmap?) {
    val open = openApp(context, Place.LINK.name)
    Column(GlanceModifier.fillMaxSize().background(paper).cornerRadius(20.dp)) {
        WidgetHeader(header, blue, open) {
            Text(
                "Dates", GlanceModifier.pill().padding(horizontal = 12.dp, vertical = 4.dp),
                style = TextStyle(color = ColorProvider(blue), fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
        }
        Column(GlanceModifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp).clickable(open)) {
            val style = TextStyle(color = ColorProvider(ink), fontSize = 13.sp)
            val quiet = TextStyle(color = ColorProvider(soft), fontSize = 13.sp)
            when {
                !state.started -> Text("Open PokéLife to start", style = quiet)
                state.locked -> Text("Locked. Tap to open Link", style = quiet)
                !state.names -> DateGlance.counts(state.lines).forEach { Text(it, style = style) }
                state.lines.isEmpty() -> Text("No dates soon", style = quiet)
                else -> state.lines.take(5).forEach { line ->
                    Row(GlanceModifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text(datesDay(line), GlanceModifier.width(56.dp), style = quiet, maxLines = 1)
                        Text(line.text, GlanceModifier.defaultWeight(), style = style, maxLines = 1)
                    }
                }
            }
        }
    }
}

private fun stillWidgets(context: Context, store: app.pokeplan.app.GameStore): Boolean =
    store.data.settings.reduceMotion || app.pokeplan.platform.AndroidPhoneState(context).systemReduceMotion
