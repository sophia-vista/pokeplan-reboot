package app.pokeplan.ui.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.pokeplan.ui.theme.quietClickable
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.pokeplan.app.GameStore
import app.pokeplan.app.world.maisonAct
import app.pokeplan.app.world.maisonSettle
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormInfo
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.app.world.maisonPrize
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.decodeAsset
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.DuelAction
import app.pokeplan.world.Maison
import app.pokeplan.world.MaisonChallenge
import app.pokeplan.world.MaisonAway
import app.pokeplan.world.MaisonLine
import app.pokeplan.world.MaisonMon
import app.pokeplan.world.MaisonMoves
import app.pokeplan.world.MaisonState
import app.pokeplan.world.MaisonStyle
import app.pokeplan.world.MaisonTeams
import app.pokeplan.world.MaisonUpgrade
import kotlinx.coroutines.delay

private const val TICK_MILLIS = 1_000L
private const val AWAY_SHOWN = 3
private const val ROOM_WIDE = 160
private const val ROOM_HIGH = 144
private const val ROOM_GAP = 8
private const val FLOOR_WIDE = 336
private const val LOBBY_WIDE = 360
private const val LOBBY_HIGH = 160
private const val MON_BOX = 64
private const val MON_STEP = 44
private const val PERSON_WIDE = 16
private const val PERSON_HIGH = 32
private const val PERSON_FOOT = 114
private const val LONE_FOOT = 78
private const val BACK_FOOT = 58
private const val FRONT_FOOT = 88
private const val CARD_SHARE = 0.52f
private const val SLOTS_ACROSS = 3
private const val LARGE_TEXT = 1.2f

private enum class MaisonStep { FLOOR, TEAM, PICK, BUILD, TROPHIES, OFFER, DUEL }

private class Guest(val name: String, val x: Int, val foot: Int)

private val rooms = mapOf(
    MaisonLine.SINGLES to ("room_singles" to "youngster"),
    MaisonLine.DOUBLES to ("room_doubles" to "beauty"),
    MaisonLine.TRIPLES to ("room_triples" to "black_belt"),
    MaisonLine.ROTATION to ("room_rotation" to "gentleman"),
)

private val queue = listOf(Guest("lass", 180, 104), Guest("man_1", 180, 128), Guest("hiker", 180, 152), Guest("expert_m", 96, 152), Guest("woman_1", 120, 156))

private val art = mutableMapOf<String, ImageBitmap>()

@Composable
internal fun maisonPicture(name: String): ImageBitmap? = picture(name)

@Composable
private fun picture(name: String): ImageBitmap? {
    val loaded by produceState(art[name], name) { value = art[name] ?: decodeAsset("files/maison/$name.png")?.also { art[name] = it } }
    return loaded
}

internal fun DrawScope.maisonPixels(image: ImageBitmap, x: Int, y: Int, scale: Int) = pixels(image, x, y, scale)

private fun DrawScope.pixels(image: ImageBitmap, x: Int, y: Int, scale: Int) =
    drawImage(image, IntOffset.Zero, IntSize(image.width, image.height), IntOffset(x * scale, y * scale), IntSize(image.width * scale, image.height * scale), filterQuality = FilterQuality.None)

@Composable
private fun pixelsDp(count: Int): Dp = with(LocalDensity.current) { count.toDp() }

@Composable
internal fun MaisonView(model: AppModel, onBack: () -> Unit) {
    val met = remember { model.data.world.maison.diancie }
    var state by remember { mutableStateOf(model.store.maisonArrive()) }
    var joined by remember { mutableStateOf(state.diancie && !met) }
    var step by remember { mutableStateOf(if (state.duel != null) MaisonStep.DUEL else MaisonStep.FLOOR) }
    var line by remember { mutableStateOf(MaisonLine.SINGLES) }
    var draft by remember { mutableStateOf(state.team(line)) }
    var focus by remember { mutableStateOf(0) }
    var now by remember { mutableStateOf(model.store.nowMillis) }
    val foreground = rememberInForeground()
    val still = model.stillMotion()

    fun act(sound: Sfx = Sfx.SELECT, edit: (MaisonState) -> MaisonState) {
        val had = state.diancie
        val before = state
        state = model.store.maisonAct(edit)
        if (state.diancie && !had) joined = true else if (state != before) model.tap(sound)
    }
    fun pick(next: MaisonLine) {
        line = next
        draft = state.team(next)
        focus = 0
    }

    LaunchedEffect(foreground) {
        if (!foreground) return@LaunchedEffect
        fun take(next: MaisonState) {
            if (next.diancie && !state.diancie) joined = true
            state = next
        }
        take(model.store.maisonArrive())
        while (true) {
            delay(TICK_MILLIS)
            now = model.store.nowMillis
            if (now >= state.next || (state.cheers < Maison.CHEERS && now - state.cheerAt >= Maison.CHEER_REFILL)) take(model.store.maisonSettle(false))
        }
    }
    val theme = Maison.theme(now)
    val subtitle = "${theme.label} week   Rank ${Maison.rank(state)}"
    SectionScaffold("Battle Maison", subtitle, onBack = onBack, color = Module.WORLD.look.header, trailing = { MaisonPurse(state.bp) }, scroll = false, region = true) {
        if (step == MaisonStep.PICK) UpTo { step = MaisonStep.TEAM } else if (step != MaisonStep.FLOOR) UpTo { step = MaisonStep.FLOOR }
        fun challenge(practice: Boolean) {
            val prize = model.store.maisonPrize(state)
            act(Sfx.CONFIRM) { MaisonChallenge.start(MaisonChallenge.leave(it), practice, prize) }
            step = MaisonStep.DUEL
        }
        when (step) {
            MaisonStep.FLOOR -> Box(Modifier.fillMaxSize()) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val tall = maxHeight
                    Column(Modifier.fillMaxSize()) {
                        val scroll = rememberScrollState()
                        Box(Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll)) {
                            MaisonFloor(state, line, still, now, scroll) { model.tap(Sfx.CURSOR); pick(it) }
                        }
                        Box(Modifier.fillMaxWidth().height(Sizes.Frame).background(Module.WORLD.look.accent))
                        Column(Modifier.fillMaxWidth().heightIn(max = tall * CARD_SHARE).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.L, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            Record(state, line, { on -> act { Maison.setSuper(it, line, on) } })
                            PixelButton(
                                if (state.duel != null) "Back to your challenger" else "Special challenger, ${state.passes} of ${MaisonChallenge.PASSES} passes",
                                { step = if (state.duel != null) MaisonStep.DUEL else MaisonStep.OFFER }, Modifier.fillMaxWidth(), color = Pixel.Gold, maxLines = 2,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                PixelButton(if (LocalDensity.current.fontScale > LARGE_TEXT) "Cheer ${state.cheers} of ${Maison.CHEERS}" else "Cheer now, ${state.cheers} left", { act(Sfx.CONFIRM, Maison::cheer) }, Modifier.weight(1f), color = Pixel.InkSoft, enabled = state.cheers > 0)
                                val ready = state.charge >= Maison.CHARGE && state.mega == null && Maison.open(state, line)
                                PixelButton(
                                    if (state.mega != null) "Mega ready" else "Mega ${state.charge} of ${Maison.CHARGE}", { act(Sfx.CONFIRM) { Maison.mega(it, line) } },
                                    Modifier.weight(1f), color = Pixel.Violet, enabled = ready,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                PixelButton("Team", { pick(if (Maison.open(state, line)) line else MaisonLine.SINGLES); step = MaisonStep.TEAM }, Modifier.weight(1f), color = Pixel.InkSoft)
                                PixelButton("Build", { step = MaisonStep.BUILD }, Modifier.weight(1f), color = Module.WORLD.look.accent, main = true)
                                PixelButton("Trophies", { step = MaisonStep.TROPHIES }, Modifier.weight(1f), color = Pixel.InkSoft)
                            }
                        }
                    }
                }
                val away = state.away
                if (away != null) AwayCard(state, away, still) { act(Sfx.ITEM_GET, Maison::collect) }
                else if (joined) VisitorCard(model) { joined = false }
            }
            MaisonStep.TEAM -> TeamPage(
                state, line, draft, focus, theme, model,
                onLine = { model.tap(Sfx.CURSOR); pick(it) },
                onFocus = { model.tap(Sfx.CURSOR); focus = it },
                onAdd = { model.tap(Sfx.SELECT); step = MaisonStep.PICK },
                onRemove = { model.tap(Sfx.SELECT); draft = draft.filterIndexed { i, _ -> i != focus }; focus = 0 },
                onSuggest = { model.tap(Sfx.SELECT); draft = MaisonTeams.suggest(state, line, model.data.player.pokemon, theme); focus = 0 },
                onSave = { act(Sfx.CONFIRM) { Maison.setTeam(it, line, draft) }; step = MaisonStep.FLOOR },
            )
            MaisonStep.PICK -> PickPage(state, line, draft, model) { chosen ->
                model.tap(Sfx.SELECT)
                draft = (draft + chosen).take(line.size)
                focus = draft.lastIndex
                step = MaisonStep.TEAM
            }
            MaisonStep.BUILD -> BuildPage(state) { upgrade -> act(Sfx.ITEM_GET) { Maison.buy(it, upgrade) } }
            MaisonStep.TROPHIES -> TrophyPage(state)
            MaisonStep.OFFER -> OfferPage(state, model, now, ::challenge)
            MaisonStep.DUEL -> {
                val duel = state.duel
                if (duel == null) OfferPage(state, model, now, ::challenge)
                else DuelPage(
                    duel, still,
                    onAct = { action, to -> act(if (action == DuelAction.MEGA) Sfx.CONFIRM else Sfx.SELECT) { MaisonChallenge.act(it, action, to) } },
                    onDone = { act { MaisonChallenge.leave(it) }; step = MaisonStep.FLOOR },
                )
            }
        }
    }
}

private fun GameStore.maisonArrive(): MaisonState {
    val back = maisonSettle(true)
    return if ((back.away?.challengers ?: AWAY_SHOWN) < AWAY_SHOWN) maisonAct(Maison::collect) else back
}

private fun amount(value: Int): String = value.toString().reversed().chunked(3).joinToString(",").reversed()

@Composable
private fun MaisonPurse(bp: Int) {
    Text("${amount(bp)} BP", Modifier.semantics { contentDescription = "${amount(bp)} Battle Points" }, style = MaterialTheme.typography.titleMedium, color = Pixel.Yellow)
}

@Composable
internal fun MaisonPanel(modifier: Modifier = Modifier, edge: Color = Pixel.Border, fill: Color = Pixel.Panel, content: @Composable () -> Unit) {
    Column(modifier.background(fill).border(Sizes.Line, edge).padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) { content() }
}

@Composable
private fun MaisonFloor(state: MaisonState, selected: MaisonLine, still: Boolean, now: Long, scroll: ScrollState, onPick: (MaisonLine) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().background(Pixel.Shade)) {
        val wide = constraints.maxWidth
        val scale = (wide / FLOOR_WIDE).coerceAtLeast(1)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            MaisonLine.entries.chunked(2).forEach { pair ->
                Row(Modifier.padding(top = Spacing.S), horizontalArrangement = Arrangement.spacedBy(pixelsDp(ROOM_GAP * scale))) {
                    pair.forEach { line -> Room(state, line, line == selected, scale, still) { onPick(line) } }
                }
            }
            Lobby(state, scale, now, scroll)
        }
    }
}

@Composable
private fun Room(state: MaisonState, line: MaisonLine, selected: Boolean, scale: Int, still: Boolean, onPick: () -> Unit) {
    val open = Maison.open(state, line)
    val (floor, challenger) = rooms.getValue(line)
    val back = picture(floor)
    val person = picture("person_$challenger")
    val wide = pixelsDp(ROOM_WIDE * scale)
    val words = if (!open) "Locked" else "Streak ${state.streak(line)}${if (Maison.running(state, line)) ", Super" else ""}"
    val large = LocalDensity.current.fontScale > LARGE_TEXT
    val goal = Maison.goal(state, line)
    val plate: @Composable (Modifier) -> Unit = { modifier ->
        Column(
            modifier.fillMaxWidth().background(Pixel.Panel).border(Sizes.Line, if (selected) Pixel.Gold else Pixel.Border).padding(horizontal = Spacing.S, vertical = Spacing.Tight),
            verticalArrangement = Arrangement.spacedBy(Spacing.Tight),
        ) {
            val name: @Composable () -> Unit = { Text(line.label, style = MaterialTheme.typography.titleSmall, color = if (selected) Pixel.Gold else Pixel.Ink) }
            val run: @Composable () -> Unit = { Text(words, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft) }
            if (large) {
                name()
                run()
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    name()
                    run()
                }
            }
            PixelBar(if (open) state.streak(line) / goal.toFloat() else 0f)
        }
    }
    Column(Modifier.width(wide).quietClickable(onClick = onPick).semantics { contentDescription = "${line.label}, $words"; this.selected = selected }) {
        Box(Modifier.size(wide, pixelsDp(ROOM_HIGH * scale)).clipToBounds()) {
            Canvas(Modifier.fillMaxSize()) {
                back?.let { pixels(it, 0, 0, scale) }
                if (open) person?.let { pixels(it, ROOM_WIDE / 2 - PERSON_WIDE / 2, PERSON_FOOT - PERSON_HIGH, scale) }
                if (!open) drawRect(Color.Black.copy(alpha = 0.6f))
            }
            if (open) {
                val team = MaisonTeams.filled(state, line)
                val first = if (team.size > 3) team.take((team.size + 1) / 2) else team
                val second = team.drop(first.size)
                listOf(first to if (second.isEmpty()) LONE_FOOT else BACK_FOOT, second to FRONT_FOOT).forEach { (row, foot) ->
                    row.forEachIndexed { i, mon ->
                        val left = ROOM_WIDE / 2 + ((i - (row.size - 1) / 2.0) * MON_STEP).toInt() - MON_BOX / 2
                        Box(Modifier.offset(pixelsDp(left * scale), pixelsDp((foot - MON_BOX) * scale))) {
                            AnimatedSprite(mon.info.id, mon.shiny, Dex.species(mon.species).name, size = pixelsDp(MON_BOX * scale), animate = !still, ground = pixelsDp(0), fixedScale = scale)
                        }
                    }
                }
            }
            if (!large) plate(Modifier.align(Alignment.BottomCenter))
        }
        if (large) plate(Modifier)
    }
}

@Composable
private fun Lobby(state: MaisonState, scale: Int, now: Long, scroll: ScrollState) {
    var high by remember { mutableStateOf(0) }
    val hall = picture("lobby")
    val people = queue.map { it to picture("person_${it.name}") }
    val minutes = ((state.next - now + 59_999) / 60_000).coerceAtLeast(1)
    val (type, ahead) = Maison.nextRegular(state)
    Box(Modifier.size(pixelsDp(LOBBY_WIDE * scale), pixelsDp(LOBBY_HIGH * scale)), contentAlignment = Alignment.BottomEnd) {
        Canvas(Modifier.fillMaxSize().clipToBounds()) {
            hall?.let { pixels(it, 0, 0, scale) }
            people.forEach { (guest, image) -> image?.let { pixels(it, guest.x - PERSON_WIDE / 2, guest.foot - PERSON_HIGH, scale) } }
        }
        MaisonPanel(Modifier.offset { IntOffset(0, -(scroll.maxValue - scroll.value).coerceIn(0, (LOBBY_HIGH * scale - high).coerceAtLeast(0))) }.onSizeChanged { high = it.height }.padding(Spacing.M)) {
            Text("Next in $minutes min", style = MaterialTheme.typography.titleSmall, color = Pixel.Ink)
            Text(if (ahead == 0) "A ${type.label} regular" else "${type.label} regular in ${ahead + 1}", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        }
    }
}

@Composable
private fun Record(state: MaisonState, line: MaisonLine, onSuper: (Boolean) -> Unit) {
    val open = Maison.open(state, line)
    val goal = Maison.goal(state, line)
    MaisonPanel(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${line.label} record", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
            if (open) Text(if (state.streak(line) > goal) "${state.streak(line)} wins" else "${state.streak(line)} of $goal", style = MaterialTheme.typography.titleMedium, color = Pixel.Gold)
        }
        Text(aim(state, line), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        if (open) PixelBar(state.streak(line) / goal.toFloat(), color = Pixel.Gold)
    }
    if (Maison.superOpen(state, line)) {
        val on = Maison.running(state, line)
        val run = state.streak(line)
        var asking by remember(line, on) { mutableStateOf(false) }
        val words = when {
            asking && run > 0 -> "End the run of $run and switch?"
            on -> "Super line: on"
            else -> "Super line: off"
        }
        PixelButton(words, { if (run > 0 && !asking) asking = true else onSuper(!on) }, Modifier.fillMaxWidth(), color = if (asking && run > 0) Pixel.Warning else Pixel.InkSoft, maxLines = 2)
    }
}

private fun aim(state: MaisonState, line: MaisonLine): String {
    if (!Maison.open(state, line)) return "Win ${Maison.OPEN_STREAK} straight in ${MaisonLine.entries[line.ordinal - 1].label} first"
    val goal = Maison.goal(state, line)
    return when {
        Maison.running(state, line) -> "Super trophy at $goal. Best ${state.superBest(line)}"
        goal == Maison.OPEN_STREAK -> "Reach $goal to open ${MaisonLine.entries[line.ordinal + 1].label}. Best ${state.best(line)}"
        Maison.superOpen(state, line) -> "The Super line is open. Best ${state.best(line)}"
        else -> "Super line at $goal. Best ${state.best(line)}"
    }
}

@Composable
private fun AwayCard(state: MaisonState, away: MaisonAway, still: Boolean, onCollect: () -> Unit) {
    val banner = picture("banner")
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)).quietClickable {}, contentAlignment = Alignment.Center) {
        Column(
            Modifier.fillMaxWidth().padding(Spacing.L).background(Pixel.Panel).border(Sizes.Frame, Module.WORLD.look.accent).verticalScroll(rememberScrollState()).padding(Spacing.L),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val scale = (constraints.maxWidth / 200).coerceAtLeast(1)
                Canvas(Modifier.size(pixelsDp(200 * scale), pixelsDp(104 * scale))) { banner?.let { pixels(it, 0, 0, scale) } }
            }
            Text("While you were out", style = MaterialTheme.typography.titleLarge, color = Pixel.Ink, textAlign = TextAlign.Center)
            Text(lasted(away.millis), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft, textAlign = TextAlign.Center)
            Tally("Challengers", "${away.challengers}")
            Tally("Turned back", "${away.turnedBack}")
            Tally("Broke a streak", "${away.broke}")
            Tally("Points earned", "${amount(away.bp)} BP", Pixel.Gold)
            val hot = MaisonLine.entries.filter { Maison.open(state, it) }.maxBy { state.streak(it) }
            val lead = MaisonTeams.filled(state, hot).first()
            if (state.streak(hot) > 0) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
                AnimatedSprite(lead.info.id, lead.shiny, "", size = Sizes.SpriteL, animate = !still)
                Column(Modifier.weight(1f)) {
                    Text("${Dex.species(lead.species).name} is on a roll", style = MaterialTheme.typography.titleSmall, color = Pixel.Ink)
                    Text("${hot.label} run: ${state.streak(hot)} wins", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                }
            }
            PixelButton("Collect ${amount(away.bp)} BP", onCollect, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
        }
    }
}

@Composable
private fun VisitorCard(model: AppModel, onClose: () -> Unit) {
    LaunchedEffect(Unit) { model.tap(Sfx.MISSION_SUCCESS) }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)).quietClickable {}, contentAlignment = Alignment.Center) {
        Column(
            Modifier.fillMaxWidth().padding(Spacing.L).background(Pixel.Panel).border(Sizes.Frame, Module.WORLD.look.accent).verticalScroll(rememberScrollState()).padding(Spacing.L),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            Sprite(Maison.DIANCIE, false, "Diancie", size = Sizes.SpriteL)
            Text("Diancie joined you", style = MaterialTheme.typography.titleLarge, color = Pixel.Ink, textAlign = TextAlign.Center)
            Text("Full wall! Look in your PC.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.Center)
            PixelButton("Welcome", onClose, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
        }
    }
}

private fun lasted(millis: Long): String {
    if (millis == Maison.AWAY_MILLIS) return "8 hours, the most your Maison holds"
    val minutes = millis / 60_000
    return if (minutes < 60) "$minutes minutes of battles" else "${minutes / 60} h ${minutes % 60} min of battles"
}

@Composable
private fun Tally(label: String, value: String, color: Color = Pixel.Ink) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
    }
}

private fun typesOf(form: FormInfo): String = form.types.joinToString(", ") { it.label }

@Composable
private fun TeamPage(
    state: MaisonState, line: MaisonLine, draft: List<MaisonMon>, focus: Int, theme: app.pokeplan.core.dex.PokemonType, model: AppModel,
    onLine: (MaisonLine) -> Unit, onFocus: (Int) -> Unit, onAdd: () -> Unit, onRemove: () -> Unit, onSuggest: () -> Unit, onSave: () -> Unit,
) {
    val preview = state.copy(teams = state.teams + (line to draft))
    val shown = MaisonTeams.filled(preview, line)
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.L, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            MaisonLine.entries.chunked(if (LocalDensity.current.fontScale > LARGE_TEXT) 2 else 4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    row.forEach { tab ->
                        PixelButton(
                            tab.label, { onLine(tab) }, Modifier.weight(1f).semantics { selected = tab == line },
                            color = if (tab == line) Module.WORLD.look.accent else Pixel.InkSoft, enabled = Maison.open(state, tab), compact = true, main = tab == line,
                        )
                    }
                }
            }
            Text("Your leaders, ${draft.size} of ${line.size}", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
            Text("Level 50 copies, final form, best moves", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            val across = if (LocalDensity.current.fontScale > LARGE_TEXT) SLOTS_ACROSS - 1 else SLOTS_ACROSS
            shown.indices.chunked(across).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    row.forEach { slot -> Slot(shown[slot], slot == focus, Modifier.weight(1f).fillMaxHeight()) { onFocus(slot) } }
                    repeat(across - row.size) { Box(Modifier.weight(1f)) }
                }
            }
            val at = focus.coerceIn(0, shown.lastIndex)
            val mon = shown[at]
            MaisonPanel(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(Dex.species(mon.species).name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
                    Text(typesOf(mon.info), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                }
                MaisonMoves.best(mon.info).chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        pair.forEach { Text(it.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink) }
                        if (pair.size == 1) Box(Modifier.weight(1f))
                    }
                }
            }
            if (at < draft.size) PixelButton("Remove ${Dex.species(mon.species).name}", onRemove, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
            if (draft.size < line.size) PixelButton("Choose from your Pokémon", onAdd, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent)
            Text("Style bonuses", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
            Bonuses(state, line, draft, shown, theme)
            Text("Each species leads only one line.", Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft, textAlign = TextAlign.Center)
            if (draft != state.team(line) && state.streak(line) > 0) {
                Text("Saving ends the run of ${state.streak(line)}.", Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall, color = Pixel.Warning, textAlign = TextAlign.Center)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.L, vertical = Spacing.M), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Suggest", onSuggest, Modifier.weight(1f), color = Pixel.InkSoft, enabled = model.data.player.pokemon.any(MaisonTeams::eligible))
            PixelButton("Save team", onSave, Modifier.weight(1f), color = Module.WORLD.look.accent, enabled = draft != state.team(line), main = true)
        }
    }
}

@Composable
private fun Slot(mon: MaisonMon, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val name = Dex.species(mon.species).name
    Column(
        modifier.background(Pixel.Panel).border(Sizes.Line, if (on) Pixel.Gold else Pixel.Border).quietClickable(onClick = onClick)
            .semantics { selected = on }.padding(Spacing.XS),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedSprite(mon.info.id, mon.shiny, "", size = Sizes.SpriteM, animate = false)
        Text(name, style = MaterialTheme.typography.bodySmall, color = Pixel.Ink, textAlign = TextAlign.Center)
        if (mon.rental) Text("Rental", style = MaterialTheme.typography.labelSmall, color = Pixel.InkSoft)
    }
}

@Composable
private fun Bonuses(state: MaisonState, line: MaisonLine, draft: List<MaisonMon>, shown: List<MaisonMon>, theme: app.pokeplan.core.dex.PokemonType) {
    val met = MaisonTeams.styles(line, draft)
    MaisonStyle.entries.forEach { style ->
        val on = style in met
        val label = if (on && style == MaisonStyle.ONE_TYPE) "One type: all ${MaisonTeams.common(draft)?.label}" else style.label
        val note = when {
            on -> "+${style.percent}% BP"
            draft.size < line.size || draft.any { it.rental } -> "Needs ${line.size} of your own"
            else -> "Not met"
        }
        Bonus(label, note, on)
    }
    val themed = MaisonTeams.themeMatches(shown, theme)
    Bonus("This week: ${theme.label}", if (themed > 0) "+${Maison.THEME_PERCENT * themed / line.size}% BP" else "No match yet", themed > 0)
    val (type, _) = Maison.nextRegular(state)
    val counters = shown.count { MaisonTeams.counters(it, type) }
    val counted = counters * 2 >= shown.size
    Bonus("Next regular: ${type.label}", if (counted) "+${Maison.REGULAR_PERCENT}% BP" else "$counters of ${shown.size} counter it", counted)
}

@Composable
private fun Bonus(label: String, note: String, on: Boolean) {
    Row(
        Modifier.fillMaxWidth().background(Pixel.Panel).border(Sizes.Line, if (on) Pixel.Green else Pixel.Border).padding(Spacing.M),
        horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = if (on) Pixel.Ink else Pixel.InkSoft)
        Text(note, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = if (on) Pixel.Green else Pixel.InkSoft, textAlign = TextAlign.End)
    }
}

@Composable
private fun PickPage(state: MaisonState, line: MaisonLine, draft: List<MaisonMon>, model: AppModel, onPick: (MaisonMon) -> Unit) {
    val choices = remember(state, line, draft, model.data.player.pokemon) {
        val used = MaisonTeams.species(state, line) + draft.map { it.species }
        model.data.player.pokemon.filter { p -> MaisonTeams.eligible(p) && draft.none { it.owned == p.id } }
            .flatMap { p -> MaisonTeams.finals(p).filter { it.speciesId !in used }.map { p to it } }
            .distinctBy { (p, form) -> form.id to p.isShiny }
            .sortedByDescending { MaisonTeams.total(it.second) }
    }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = Spacing.L), contentPadding = PaddingValues(vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        item { Text("Choose for ${line.label}", style = MaterialTheme.typography.titleLarge, color = Pixel.Ink) }
        if (choices.isEmpty()) item {
            Text("No Pokémon to add. Rentals fill in.", Modifier.padding(vertical = Spacing.L), style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
        }
        items(choices) { (p, form) ->
            val name = Dex.species(form.speciesId).name
            Row(
                Modifier.fillMaxWidth().background(Pixel.Panel).border(Sizes.Line, Pixel.Border).quietClickable { onPick(MaisonTeams.copy(p, form)) }.padding(Spacing.S),
                horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
            ) {
                Portrait(form.id, p.isShiny, "", size = Sizes.SpriteS)
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleSmall, color = Pixel.Ink)
                    val from = if (form.speciesId == p.speciesId) "" else ", a copy of your ${p.nickname.ifBlank { Dex.species(p.speciesId).name }}"
                    Text("${typesOf(form)}$from", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                }
            }
        }
    }
}

@Composable
private fun BuildPage(state: MaisonState, onBuy: (MaisonUpgrade) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.L, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Text("Build", style = MaterialTheme.typography.titleLarge, color = Pixel.Ink)
        MaisonUpgrade.entries.forEach { upgrade ->
            MaisonPanel(Modifier.fillMaxWidth()) {
                Text(upgrade.label, style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
                Text(upgrade.effect, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                Text("Level ${state.level(upgrade)} of ${upgrade.prices.size}", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                val price = Maison.price(state, upgrade)
                PixelButton(
                    if (price == null) "Finished" else "Buy for ${amount(price)} BP", { onBuy(upgrade) }, Modifier.fillMaxWidth(),
                    color = Module.WORLD.look.accent, enabled = price != null && state.bp >= price,
                )
            }
        }
    }
}

private fun standing(best: Int, goal: Int): String = if (best >= goal) "Best run $best" else "$best of $goal wins"

@Composable
private fun TrophyPage(state: MaisonState) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.L, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Trophy wall, ${Maison.trophies(state)} of ${Maison.TROPHIES}", style = MaterialTheme.typography.titleLarge, color = Pixel.Ink)
        Text("Super lines", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
        MaisonLine.entries.forEach { line ->
            val best = state.superBest(line)
            Bonus(line.label, standing(best, Maison.LINE_TROPHY), best >= Maison.LINE_TROPHY)
        }
        Text("Styles", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
        MaisonStyle.entries.forEach { style ->
            val best = state.styleBest(style)
            Bonus(style.label, standing(best, Maison.STYLE_TROPHY), best >= Maison.STYLE_TROPHY)
        }
        MaisonPanel(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Sprite(Maison.DIANCIE, false, if (state.diancie) "Diancie" else "A Pokémon still hidden", size = Sizes.SpriteL, silhouette = if (state.diancie) null else Pixel.InkSoft)
                Text(
                    if (state.diancie) "Diancie joined you." else "A full wall brings a visitor.",
                    style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink, textAlign = TextAlign.Center,
                )
            }
        }
    }
}
