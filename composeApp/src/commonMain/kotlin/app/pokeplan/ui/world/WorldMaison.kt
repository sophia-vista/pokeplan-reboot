package app.pokeplan.ui.world

import app.pokeplan.ui.theme.GroupBox
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import app.pokeplan.ui.battle.BattleSounds
import app.pokeplan.ui.theme.quietClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.app.world.maisonPrize
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.decodeAsset
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.NavSheet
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
private val ROOM_WORDS = Spacing.Target * 3
private const val ROOM_HIGH = 144
private const val ROOM_GAP = 8
private const val FLOOR_WIDE = 336
private const val MON_BOX = 64
private const val MON_STEP = 44
private const val PERSON_WIDE = 16
private const val PERSON_HIGH = 32
private const val PERSON_FOOT = 107
private const val LONE_FOOT = 66
private const val BACK_FOOT = 52
private const val FRONT_FOOT = 80
private const val PAIR_SPREAD = 16
private const val SLOTS_ACROSS = 3

private enum class MaisonStep { FLOOR, TEAM, PICK, BUILD, TROPHIES, OFFER, DUEL }

private val rooms = mapOf(
    MaisonLine.SINGLES to "youngster",
    MaisonLine.DOUBLES to "beauty",
    MaisonLine.TRIPLES to "black_belt",
    MaisonLine.ROTATION to "gentleman",
)

private const val NEXT_GUEST = "person_lass"

private fun duelSound(before: MaisonState, after: MaisonState): Sfx? {
    return BattleSounds.of(before.duel ?: return null, after.duel ?: return null)
}

@Composable
internal fun maisonPicture(name: String): ImageBitmap? = picture(name)

@Composable
private fun picture(name: String): ImageBitmap? = gamePicture("maison/$name")

internal fun DrawScope.maisonBackdrop(image: ImageBitmap, wide: Int, high: Int, scale: Int) =
    drawImage(image, IntOffset.Zero, IntSize(image.width, image.height), IntOffset.Zero, IntSize(wide * scale, high * scale), filterQuality = FilterQuality.High)

private fun DrawScope.pixels(image: ImageBitmap, x: Int, y: Int, scale: Int) =
    drawImage(image, IntOffset.Zero, IntSize(image.width, image.height), IntOffset(x * scale, y * scale), IntSize(image.width * scale, image.height * scale), filterQuality = FilterQuality.None)

@Composable
internal fun MaisonView(model: AppModel, onBack: () -> Unit) {
    val met = remember { model.data.world.maison.diancie }
    var state by remember { mutableStateOf(model.store.maisonArrive()) }
    var joined by remember { mutableStateOf(state.diancie && !met) }
    var step by remember { mutableStateOf(if (state.duel != null) MaisonStep.DUEL else MaisonStep.FLOOR) }
    var line by remember { mutableStateOf(MaisonLine.SINGLES) }
    var draft by remember { mutableStateOf(state.team(line)) }
    var focus by remember { mutableStateOf(0) }
    var more by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(model.store.nowMillis) }
    val foreground = rememberInForeground()
    val still = model.stillMotion()

    fun change(heard: (MaisonState, MaisonState) -> Sfx, edit: (MaisonState) -> MaisonState) {
        val had = state.diancie
        val before = state
        state = model.store.maisonAct(edit)
        if (state.diancie && !had) joined = true else if (state != before) model.tap(heard(before, state))
    }
    fun act(sound: Sfx = Sfx.SELECT, edit: (MaisonState) -> MaisonState) = change({ _, _ -> sound }, edit)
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
    SectionScaffold("Battle Maison", subtitle, onBack = onBack, color = Module.WORLD.look.header, trailing = { Purse("${amount(state.bp)} BP", "Battle Points") }, scroll = false, region = true) {
        if (step == MaisonStep.PICK) UpTo { step = MaisonStep.TEAM } else if (step != MaisonStep.FLOOR) UpTo { step = MaisonStep.FLOOR }
        fun challenge(practice: Boolean) {
            val prize = model.store.maisonPrize(state)
            act(Sfx.CONFIRM) { MaisonChallenge.start(MaisonChallenge.leave(it), practice, prize) }
            step = MaisonStep.DUEL
        }
        when (step) {
            MaisonStep.FLOOR -> Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
                        MaisonFloor(state, line, still) { next ->
                            model.tap(Sfx.CURSOR)
                            if (next == line && Maison.open(state, next)) step = MaisonStep.TEAM
                            pick(next)
                        }
                        NextUp(state, now) { act(Sfx.CONFIRM, Maison::cheer) }
                    }
                    GameFoot("More", { more = true }, Modifier.padding(horizontal = Spacing.L, vertical = Spacing.M)) { modifier ->
                        PixelButton(
                            if (state.duel != null) "Back to your challenger" else "Special challenger, ${state.passes} of ${MaisonChallenge.PASSES}",
                            { step = if (state.duel != null) MaisonStep.DUEL else MaisonStep.OFFER }, modifier, color = Module.WORLD.look.accent, main = true, maxLines = 2,
                        )
                    }
                }
                if (more) MoreSheet(
                    state, line, { more = false },
                    onTeam = { pick(if (Maison.open(state, line)) line else MaisonLine.SINGLES); step = MaisonStep.TEAM },
                    onBuild = { step = MaisonStep.BUILD },
                    onTrophies = { step = MaisonStep.TROPHIES },
                    onMega = { act(Sfx.CONFIRM) { Maison.mega(it, line) } },
                    onSuper = { on -> act { Maison.setSuper(it, line, on) } },
                )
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
            MaisonStep.PICK -> PickPage(
                state, line, draft, model,
                onChange = { next -> model.tap(Sfx.CURSOR); draft = next; focus = 0 },
                onSuggest = { model.tap(Sfx.SELECT); draft = MaisonTeams.suggest(state, line, model.data.player.pokemon, theme); focus = 0 },
                onDone = { model.tap(Sfx.CONFIRM); step = MaisonStep.TEAM },
            )
            MaisonStep.BUILD -> BuildPage(state) { upgrade -> act(Sfx.ITEM_GET) { Maison.buy(it, upgrade) } }
            MaisonStep.TROPHIES -> TrophyPage(state)
            MaisonStep.OFFER -> OfferPage(state, model, now, ::challenge)
            MaisonStep.DUEL -> {
                val duel = state.duel
                if (duel == null) OfferPage(state, model, now, ::challenge)
                else DuelPage(
                    duel, still,
                    onAct = { action, to -> change({ before, after -> duelSound(before, after) ?: if (action == DuelAction.MEGA) Sfx.CONFIRM else Sfx.SELECT }) { MaisonChallenge.act(it, action, to) } },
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
private fun MaisonFloor(state: MaisonState, selected: MaisonLine, still: Boolean, onPick: (MaisonLine) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().background(Pixel.Shade)) {
        val wide = constraints.maxWidth
        val scale = (wide / FLOOR_WIDE).coerceAtLeast(1)
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.S), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
            MaisonLine.entries.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(pixelsDp(ROOM_GAP * scale))) {
                    pair.forEach { line -> Room(state, line, line == selected, scale, still) { onPick(line) } }
                }
            }
        }
    }
}

private fun run(state: MaisonState, line: MaisonLine): String {
    val goal = Maison.goal(state, line)
    val run = if (state.streak(line) > goal) "${state.streak(line)} wins" else "${state.streak(line)} of $goal"
    return if (Maison.running(state, line)) "Super $run" else run
}

private fun before(line: MaisonLine): String = "Win ${Maison.OPEN_STREAK} in ${MaisonLine.entries[line.ordinal - 1].label}"

@Composable
private fun Room(state: MaisonState, line: MaisonLine, selected: Boolean, scale: Int, still: Boolean, onPick: () -> Unit) {
    val open = Maison.open(state, line)
    val challenger = rooms.getValue(line)
    val back = picture("room")
    val person = picture("person_$challenger")
    val wide = pixelsDp(ROOM_WIDE * scale)
    val words = if (open) run(state, line) else "Locked"
    val large = wideText()
    val goal = Maison.goal(state, line)
    val plate: @Composable (Modifier) -> Unit = { modifier ->
        Column(
            modifier.fillMaxWidth().pickFrame(selected).padding(horizontal = Spacing.S, vertical = Spacing.Tight),
            verticalArrangement = Arrangement.spacedBy(Spacing.Tight),
        ) {
            val name: @Composable () -> Unit = { Text(line.label, style = MaterialTheme.typography.titleSmall, color = Pixel.Ink) }
            val run: @Composable () -> Unit = { Text(words, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft) }
            if (large || wide < ROOM_WORDS) {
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
    Column(Modifier.width(wide).quietClickable(onClick = onPick).semantics { contentDescription = "${line.label}, " + if (open) "$words${if (state.streak(line) > goal) "" else " wins"} in a row" else "locked. ${before(line)}"; this.selected = selected }) {
        Box(Modifier.size(wide, pixelsDp(ROOM_HIGH * scale)).clipToBounds()) {
            Canvas(Modifier.fillMaxSize()) {
                back?.let { maisonBackdrop(it, ROOM_WIDE, ROOM_HIGH, scale) }
                if (open) person?.let { pixels(it, ROOM_WIDE / 2 - PERSON_WIDE / 2, PERSON_FOOT - PERSON_HIGH, scale) }
                if (!open) drawRect(Color.Black.copy(alpha = 0.6f))
            }
            if (open) {
                val team = MaisonTeams.filled(state, line)
                val first = if (team.size > 3) team.take((team.size + 1) / 2) else team
                val second = team.drop(first.size)
                listOf(first to if (second.isEmpty()) LONE_FOOT else BACK_FOOT, second to FRONT_FOOT).forEach { (row, foot) ->
                    val step = MON_STEP + if (foot == FRONT_FOOT && row.size == 2) PAIR_SPREAD else 0
                    row.forEachIndexed { i, mon ->
                        val left = ROOM_WIDE / 2 + ((i - (row.size - 1) / 2.0) * step).toInt() - MON_BOX / 2
                        Box(Modifier.offset(pixelsDp(left * scale), pixelsDp((foot - MON_BOX) * scale))) {
                            AnimatedSprite(mon.info.id, mon.shiny, Dex.species(mon.species).name, size = pixelsDp(MON_BOX * scale), animate = !still, ground = pixelsDp(0), fixedScale = scale)
                        }
                    }
                }
            }
            if (!open) Text(before(line), Modifier.align(Alignment.Center).padding(Spacing.S), style = MaterialTheme.typography.bodyMedium, color = Color.White, textAlign = TextAlign.Center)
            if (!large) plate(Modifier.align(Alignment.BottomCenter))
        }
        if (large) plate(Modifier)
    }
}

@Composable
private fun NextUp(state: MaisonState, now: Long, onCheer: () -> Unit) {
    val minutes = ((state.next - now + 59_999) / 60_000).coerceAtLeast(1)
    val (type, ahead) = Maison.nextRegular(state)
    GamePanel(Modifier.fillMaxWidth().padding(horizontal = Spacing.L, vertical = Spacing.M)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            picture(NEXT_GUEST)?.let { Image(it, null, Modifier.size(Spacing.L, Sizes.Icon), filterQuality = FilterQuality.None) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text("Next in $minutes min", style = MaterialTheme.typography.titleSmall, color = Pixel.Ink)
                Text(if (ahead == 0) "A ${type.label} regular" else "${type.label} regular in ${ahead + 1}", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            }
            PixelButton("Cheer ${state.cheers}", onCheer, color = Pixel.InkSoft, enabled = state.cheers > 0)
        }
    }
}

@Composable
private fun MoreSheet(
    state: MaisonState, line: MaisonLine, onClose: () -> Unit, onTeam: () -> Unit, onBuild: () -> Unit, onTrophies: () -> Unit, onMega: () -> Unit, onSuper: (Boolean) -> Unit,
) {
    fun go(step: () -> Unit): () -> Unit = { onClose(); step() }
    val at = if (Maison.open(state, line)) line else MaisonLine.SINGLES
    NavSheet("Battle Maison", onClose) {
        GroupBox {
            FactRow("Team", MaisonLine.entries.filter { Maison.open(state, it) }.joinToString(", ") { it.label }, chevron = true, onClick = go(onTeam))
            FactRow("Build", "Upgrades", value = "${amount(state.bp)} BP", chevron = true, onClick = go(onBuild))
            FactRow("Trophies", "Best ${at.label} run ${maxOf(state.best(at), state.superBest(at))}", chevron = true, onClick = go(onTrophies))
            val ready = state.charge >= Maison.CHARGE && state.mega == null
            FactRow(
                "Mega", if (ready) "Powers the next ${at.label} battle" else "Powers the next battle",
                value = if (state.mega != null) "Ready in ${state.mega?.label}" else "${state.charge} of ${Maison.CHARGE}", chevron = ready, onClick = if (ready && at == line) go(onMega) else null,
            )
            if (Maison.superOpen(state, line)) SuperRow(state, line, onSuper)
        }
    }
}

@Composable
private fun SuperRow(state: MaisonState, line: MaisonLine, onSuper: (Boolean) -> Unit) {
    val on = Maison.running(state, line)
    val run = state.streak(line)
    var asking by remember(line, on) { mutableStateOf(false) }
    if (asking) Confirm("End the ${line.label} run of $run?", "Switch", "Keep it", { asking = false; onSuper(!on) }) { asking = false }
    else FactRow("Super ${line.label}", "Harder, half as much BP again", value = if (on) "On" else "Off", chevron = true) { if (run > 0) asking = true else onSuper(!on) }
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

@Composable
private fun TeamPage(
    state: MaisonState, line: MaisonLine, draft: List<MaisonMon>, focus: Int, theme: app.pokeplan.core.dex.PokemonType, model: AppModel,
    onLine: (MaisonLine) -> Unit, onFocus: (Int) -> Unit, onAdd: () -> Unit, onRemove: () -> Unit, onSuggest: () -> Unit, onSave: () -> Unit,
) {
    val preview = state.copy(teams = state.teams + (line to draft))
    val shown = MaisonTeams.filled(preview, line)
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.L, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            PickKeys(MaisonLine.entries, line, { it.label }, across = if (wideText()) 2 else 4, enabled = { Maison.open(state, it) }, pick = onLine)
            Text("Your leaders, ${draft.size} of ${line.size}", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
            Text("Copies at level 50", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            val across = if (wideText()) SLOTS_ACROSS - 1 else SLOTS_ACROSS
            shown.indices.chunked(across).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    row.forEach { slot -> Slot(shown[slot], slot == focus, Modifier.weight(1f).fillMaxHeight()) { onFocus(slot) } }
                    repeat(across - row.size) { Box(Modifier.weight(1f)) }
                }
            }
            val at = focus.coerceIn(0, shown.lastIndex)
            val mon = shown[at]
            val moves = MaisonMoves.best(mon.info)
            MoveKeys(moves.size) { i, modifier -> MoveKey(moves[i].name, moves[i].type, modifier) }
            if (at < draft.size) PixelButton("Remove ${Dex.species(mon.species).name}", onRemove, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
            PixelButton("Choose from your Pokémon", onAdd, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent)
            Text("Style bonuses", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
            Bonuses(state, line, draft, shown, theme)
            Text("Each species leads only one line.", Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft, textAlign = TextAlign.Center)
            if (draft != state.team(line) && state.streak(line) > 0) {
                Text("Saving ends the run of ${state.streak(line)}.", Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall, color = Pixel.Warning, textAlign = TextAlign.Center)
            }
        }
        GameFoot("Suggest", onSuggest, Modifier.padding(horizontal = Spacing.L, vertical = Spacing.M), enabled = model.data.player.pokemon.any(MaisonTeams::eligible)) { modifier ->
            PixelButton("Save team", onSave, modifier, color = Module.WORLD.look.accent, enabled = draft != state.team(line), main = true)
        }
    }
}

@Composable
private fun Slot(mon: MaisonMon, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val name = Dex.species(mon.species).name
    Column(
        modifier.pickFrame(on).quietClickable(onClick = onClick)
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

private fun faceOf(mon: MaisonMon, owner: OwnedPokemon? = null): TeamFace {
    val name = Dex.species(mon.species).name
    return TeamFace(mon.form + if (mon.shiny) " shiny" else "", mon.info.id, mon.shiny, name, listOfNotNull(name, owner?.nickname, owner?.species?.name).joinToString(" "), mon.info.types)
}

@Composable
private fun PickPage(
    state: MaisonState, line: MaisonLine, draft: List<MaisonMon>, model: AppModel,
    onChange: (List<MaisonMon>) -> Unit, onSuggest: () -> Unit, onDone: () -> Unit,
) {
    val roster = model.data.player.pokemon
    val copies = remember(roster) { MaisonTeams.copies(roster) }
    val faces = remember(copies, state.teams, line, draft) {
        copies.map { same ->
            val first = same.first()
            val face = faceOf(first, roster.firstOrNull { it.id == first.owned })
            val leads = MaisonLine.entries.firstOrNull { other -> other != line && state.team(other).any { it.species == first.species } }
            val taken = if (leads != null) "Leads ${leads.label}" else if (MaisonTeams.next(same, draft) == null) "Already on the team" else ""
            TeamFace(face.id, face.formId, face.shiny, face.name, face.species, face.types, taken = taken)
        }
    }
    val team = draft.map { faceOf(it) }
    fun drop(id: String) = onChange(draft.filterNot { faceOf(it).id == id })
    fun tap(face: TeamFace) {
        if (team.any { it.id == face.id }) return drop(face.id)
        if (draft.size >= line.size) return
        copies.firstOrNull { faceOf(it.first()).id == face.id }?.let { MaisonTeams.next(it, draft) }?.let { onChange(draft + it) }
    }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.L, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            SheetHead("${line.label} team", "${draft.size} of ${line.size}")
            TeamSlots(team, line.size) { drop(it.id) }
            TeamGrid(faces, team.map { it.id }, empty = "No Pokémon to add. Rentals fill in.") { tap(it) }
        }
        GameFoot("Suggest", onSuggest, Modifier.padding(horizontal = Spacing.L, vertical = Spacing.M), enabled = faces.isNotEmpty()) { modifier ->
            PixelButton("Done", onDone, modifier, color = Module.WORLD.look.accent, main = true)
        }
    }
}

@Composable
private fun BuildPage(state: MaisonState, onBuy: (MaisonUpgrade) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.L, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Text("Build", style = MaterialTheme.typography.titleLarge, color = Pixel.Ink)
        MaisonUpgrade.entries.forEach { upgrade ->
            GamePanel(Modifier.fillMaxWidth()) {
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
        GamePanel(Modifier.fillMaxWidth()) {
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
