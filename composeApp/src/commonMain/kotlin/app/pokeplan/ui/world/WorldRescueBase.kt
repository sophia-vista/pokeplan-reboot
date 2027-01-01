package app.pokeplan.ui.world

import androidx.compose.foundation.layout.defaultMinSize
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.gear.formatHms
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.launcher.TownTiles
import app.pokeplan.ui.launcher.floorImage
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.pokeplan.app.world.rescueSave
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormKind
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Sfx
import androidx.compose.foundation.layout.width
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.TypePlate
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.battle.moveEffect
import app.pokeplan.ui.battle.signatureMove
import app.pokeplan.ui.decodeAsset
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.rememberRunningSeconds
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.world.GummiFeed
import app.pokeplan.world.RescueBase
import app.pokeplan.world.RescueBoost
import app.pokeplan.world.RescueBuy
import app.pokeplan.world.RescueIq
import app.pokeplan.world.RescueFoes
import app.pokeplan.world.RescueMatch
import app.pokeplan.world.RescueChallenge
import app.pokeplan.world.RescueJob
import app.pokeplan.world.RescueRequestKind
import app.pokeplan.world.RescueSkill
import app.pokeplan.world.RescueState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class Place(val label: String) { GATHER("Gather"), BATTLE("Battle"), BASE("Base"), EXPLORE("Explore") }

private enum class Section { SKILLS, CHALLENGES, MILESTONES }

private const val TICK_MILLIS = 200L
private const val STAGE_SOUND_GAP = 3_000L
private const val SAVE_TICKS = 25
private const val REPEAT_MILLIS = 160L
private const val HOLD_MILLIS = 350L
private val STAGE_PICTURES = listOf("basic", "construction", "final")
private val BASES = listOf("pikachu", "bulbasaur", "charmander", "squirtle", "eevee", "machop", "chikorita", "cyndaquil", "totodile", "treecko", "torchic", "mudkip", "psyduck", "meowth", "cubone", "skitty")
private const val FOE_MILLIS = 1000L
private const val DIM = 0.3f
private const val GRID = 3
private const val SOON = 3
private const val LARGE_TEXT = 1.15f
private const val GUMMI = "pmd2-045"
private val MATCH_WORDS = mapOf(RescueMatch.STRONG to "Strong", RescueMatch.WEAK to "Weak")
private val GUMMI_ICONS = mapOf(
    PokemonType.FIRE to 42, PokemonType.FIGHTING to 43, PokemonType.ELECTRIC to 44, PokemonType.GRASS to 45, PokemonType.BUG to 46,
    PokemonType.ICE to 47, PokemonType.WATER to 48, PokemonType.DRAGON to 49, PokemonType.GHOST to 50, PokemonType.POISON to 55,
    PokemonType.GROUND to 56, PokemonType.PSYCHIC to 57, PokemonType.ROCK to 58, PokemonType.NORMAL to 47, PokemonType.FLYING to 47,
    PokemonType.DARK to 50, PokemonType.STEEL to 47,
).mapValues { "pmd2-0${it.value}" }

internal fun short(n: Double): String {
    val units = listOf("", "K", "M", "B", "T", "Qa", "Qi", "Sx", "Sp", "Oc", "No", "Dc")
    var v = n
    var u = 0
    while (v >= 1000 && u < units.lastIndex) { v /= 1000; u++ }
    val whole = v >= 100 || v == v.toInt().toDouble() || (u == 0 && v >= 10)
    return if (whole) "${v.toInt()}${units[u]}" else "${(v * 10).toInt() / 10.0}${units[u]}"
}

private enum class Heading(val action: SpriteAction) {
    DOWN(SpriteAction.WALK_DOWN), SIDE(SpriteAction.WALK_SIDE), UP(SpriteAction.WALK_UP), DIAG_DOWN(SpriteAction.WALK_DIAG_DOWN), DIAG_UP(SpriteAction.WALK_DIAG_UP)
}

private class Scene(val walk: Map<Pair<Int, Heading>, Strip>, val hop: Map<Int, Strip>, val foes: Map<Int, Strip>, val hurt: Map<Int, Strip>, val attack: Map<Int, Strip>)

private val ROUTE = listOf("H", "Y", "C", "E", "C", "D", "J", "W", "J", "C", "Y", "H")
private val SPOTS = mapOf(
    "W" to Offset(40f, 366f), "J" to Offset(212f, 366f), "C" to Offset(276f, 366f), "E" to Offset(512f, 366f),
    "D" to Offset(276f, 432f), "Y" to Offset(276f, 300f), "H" to Offset(276f, 232f),
)
private val LEGS = ROUTE.zipWithNext { a, b -> SPOTS.getValue(a) to SPOTS.getValue(b) }
private val ROUTE_LENGTH = LEGS.sumOf { (a, b) -> (b - a).getDistance().toDouble() }.toFloat()
private const val WALK_SPEED = 28f
private const val APPLE = "pmd2-021"
private const val STONE = "pmd2-033"
private const val POINT = "pmd2-061"

@Composable
private fun WithIcon(icon: String, modifier: Modifier = Modifier, label: String? = null, content: @Composable (Modifier) -> Unit) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
        ItemIcon(icon, size = Sizes.Icon, description = label)
        content(Modifier.weight(1f, fill = false))
    }
}

@Composable
private fun Stock(icon: String, amount: String, spoken: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
        ItemIcon(icon, size = Sizes.IconS, description = null)
        Purse(amount, spoken)
    }
}

internal fun onRoute(distance: Float): Pair<Offset, Offset> {
    var left = distance.mod(ROUTE_LENGTH)
    for ((a, b) in LEGS) {
        val length = (b - a).getDistance()
        if (left <= length) return (a + (b - a) * (left / length)) to (b - a)
        left -= length
    }
    return LEGS.last().second to Offset(1f, 0f)
}

private fun headingOf(way: Offset): Heading = when {
    abs(way.x) > abs(way.y) * 2 -> Heading.SIDE
    abs(way.y) > abs(way.x) * 2 -> if (way.y > 0) Heading.DOWN else Heading.UP
    else -> if (way.y > 0) Heading.DIAG_DOWN else Heading.DIAG_UP
}

@Composable
internal fun RescueBaseView(model: AppModel, onBack: () -> Unit) {
    var state by remember { mutableStateOf(model.data.world.rescue) }
    var away by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var place by remember { mutableStateOf(Place.GATHER) }
    var joined by remember { mutableStateOf(emptyList<Int>()) }
    var swapping by remember { mutableStateOf<Int?>(null) }
    var opened by remember { mutableStateOf<Int?>(null) }
    var section by remember { mutableStateOf<Section?>(null) }
    var amount by remember { mutableStateOf(RescueBuy.ONE) }
    var visiting by remember { mutableStateOf<Int?>(null) }
    var more by remember { mutableStateOf(false) }
    var others by remember { mutableStateOf(false) }
    var feedNote by remember { mutableStateOf<String?>(null) }
    fun save() {
        if (state.arrivals.isNotEmpty()) {
            joined = joined + state.arrivals
            model.cry(state.arrivals.last())
        }
        state = model.store.rescueSave(state)
    }
    val foreground = rememberInForeground()
    fun settle() {
        val before = state
        val now = model.store.nowMillis
        state = RescueBase.tick(before, now)
        if (before.lastAt > 0 && now - before.lastAt >= RescueBase.AWAY_AFTER) away = (state.apples - before.apples) to (state.stones - before.stones)
    }
    GameSession(model, foreground, save = ::save, leave = { model.store.rescueSave(state) }) {
        var ticks = 0
        var climbed = 0L
        while (true) {
            val stage = state.floor
            settle()
            val now = model.store.nowMillis
            if (state.floor > stage && place == Place.BATTLE && now - climbed >= STAGE_SOUND_GAP) { climbed = now; model.tap(Sfx.NEXT_STAGE) }
            if (++ticks % SAVE_TICKS == 0 || state.arrivals.isNotEmpty()) save()
            delay(TICK_MILLIS)
        }
    }

    fun act(sound: Sfx?, change: (RescueState) -> RescueState) {
        val next = change(state)
        if (next == state) return
        state = next
        model.haptic()
        sound?.let { model.tap(it) }
        if (state.arrivals.isNotEmpty()) save()
    }

    val large = LocalDensity.current.fontScale > LARGE_TEXT
    val atWork = place == Place.GATHER || place == Place.BATTLE
    val job = if (place == Place.BATTLE) RescueJob.BATTLE else RescueJob.GATHER
    SectionScaffold(
        "Rescue Base", "+${short(RescueBase.applesPerSecond(state))} Apples/s", onBack = onBack, color = Module.WORLD.look.header, scroll = false, region = true,
        trailing = {
            if (!large) Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) { Stock(APPLE, short(state.apples), "Apples"); Stock(STONE, short(state.stones), "Stones") }
        },
        headFoot = if (!large) null else ({
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.L)) { Stock(APPLE, short(state.apples), "Apples"); Stock(STONE, short(state.stones), "Stones") }
        }),
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = Spacing.S, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            RescueScene(state, place, visiting) {
                if (place == Place.BATTLE) act(Sfx.SELECT) { RescueBase.hit(it) } else if (place != Place.EXPLORE) act(Sfx.CURSOR) { RescueBase.tapTree(it) }
            }
            app.pokeplan.ui.screens.PageTabs(Place.entries, place, { it.label }) { place = it; others = false }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(if (place == Place.BASE) Spacing.L else Spacing.S)) {
                away?.let { (apples, stones) ->
                    TextBox {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                            Text("While you were away", style = MaterialTheme.typography.titleMedium)
                            Text("${short(apples)} Apples and ${short(stones)} Stones", style = MaterialTheme.typography.bodyMedium)
                            PixelButton("Nice", { away = null }, Modifier.fillMaxWidth(), compact = true)
                        }
                    }
                }
                if (joined.isNotEmpty()) JoinedCard(joined) { joined = emptyList() }
                feedNote?.let { note ->
                    TextBox {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                            Text("Gummis", style = MaterialTheme.typography.titleMedium)
                            Text(note, style = MaterialTheme.typography.bodyMedium)
                            PixelButton("Nice", { feedNote = null }, Modifier.fillMaxWidth(), compact = true)
                        }
                    }
                }
                when (place) {
                    Place.BASE -> {
                        Group("Rescue mail") {
                            MailCard(
                                state,
                                take = { act(Sfx.SELECT) { RescueBase.takeRequest(it) } },
                                replace = { act(Sfx.SELECT) { RescueBase.replaceRequest(it) } },
                                claim = { act(Sfx.UNLOCK) { RescueBase.claimRequest(it) } },
                            )
                        }
                        Group("Build") { BuildCard(state) { act(Sfx.UNLOCK) { RescueBase.build(it) } } }
                        Group("Recruits, ${state.recruited.size} of ${RescueBase.recruits.size}") { RecruitCard(state) { act(Sfx.RECRUIT) { RescueBase.roll(it) } } }
                        Group("Prestige") {
                            RestartCard(state) { act(Sfx.UNLOCK) { RescueBase.restart(it) }; save(); place = Place.GATHER }
                            if (state.stars > 0 || RescueBase.starGain(state) > 0) Ascend(state) { act(Sfx.UNLOCK) { RescueBase.ascend(it) }; save(); place = Place.GATHER }
                        }
                        val flip = { to: Section -> section = if (section == to) null else to }
                        if (state.points > 0) {
                            Fold("Skills, ${RescueBase.free(state)} to spend", section == Section.SKILLS) { flip(Section.SKILLS) }
                            if (section == Section.SKILLS) Skills(state, { skill -> act(Sfx.LEARN) { RescueBase.learn(it, skill) } }, { act(Sfx.LEARN) { RescueBase.learnAll(it) } })
                        }
                        if (state.teams > 0) {
                            Fold("Challenges, ${RescueChallenge.entries.sumOf { RescueBase.won(state, it) }} of ${RescueChallenge.entries.size * RescueBase.CHALLENGE_MOST}", section == Section.CHALLENGES) { flip(Section.CHALLENGES) }
                            if (section == Section.CHALLENGES) Challenges(state, { act(Sfx.SELECT) { RescueBase.quit(it) }; save(); place = Place.GATHER }) { challenge -> act(Sfx.UNLOCK) { RescueBase.take(it, challenge) }; save(); place = Place.GATHER }
                        }
                        Fold("Milestones, ${RescueBase.milestones.count { it.reached(state) }} of ${RescueBase.milestones.size}", section == Section.MILESTONES) { flip(Section.MILESTONES) }
                        if (section == Section.MILESTONES) Milestones(state)
                    }
                    Place.EXPLORE -> Explore(state, model.store.nowMillis, visiting, { visiting = it }) { act(Sfx.DOOR_ENTER) { RescueBase.scout(it, model.store.nowMillis) } }
                    else -> {
                        if (place == Place.BATTLE && remember(state.helpers, state.lineup, state.floor, state.recruited) { RescueBase.bestTeam(state) != state })
                            PixelButton("Best team for ${RescueBase.theme(state).title}", { act(Sfx.SELECT) { RescueBase.bestTeam(it) } }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, compact = true)
                        Helpers(state, job, others, amount, opened, { opened = if (opened == it) null else it; swapping = null }, swapping, { swapping = if (swapping == it) null else it }, ::act)
                        if (state.helpers.isEmpty()) Meet(state, { act(Sfx.RECRUIT) { RescueBase.hire(it) } }, { act(Sfx.RECRUIT) { RescueBase.hireAll(it) } })
                    }
                }
            }
            if (atWork && state.helpers.isNotEmpty()) GameFoot("More", { more = true }) { modifier ->
                HoldButton("Level all", Module.WORLD.look.accent, modifier, compact = false, main = true) { act(Sfx.SELECT) { RescueBase.levelAll(it) } }
            }
        }
        if (more && atWork) NavSheet(place.label, { more = false }) {
            GroupBox {
                FactRow("Levels at a time", value = amount.label, chevron = true) { amount = RescueBuy.entries[(amount.ordinal + 1) % RescueBuy.entries.size] }
                RescueBase.hireCost(state)?.let { cost ->
                    val ready = state.apples >= cost
                    FactRow("Meet ${nextFace(state)}", value = "${short(cost)} Apples", chevron = ready, onClick = if (ready) ({ more = false; act(Sfx.RECRUIT) { RescueBase.hire(it) } }) else null)
                }
                val hired = RescueBase.hireAll(state)
                val count = hired.helpers.size - state.helpers.size
                if (count > 0) FactRow("Meet all ($count)", value = "${short(state.apples - hired.apples)} Apples", chevron = true) {
                    more = false
                    act(Sfx.RECRUIT) { RescueBase.hireAll(it) }
                }
                val here = state.helpers.count { it.job == job }
                val rest = state.helpers.size - here
                val title = if (job == RescueJob.GATHER) "Battling" else "Gathering"
                if (here > 0 && rest > 0) FactRow(title, if (others) "Shown in the list" else "", value = "$rest", chevron = true) { others = !others; more = false }
                FactRow("Gummis", value = "${RescueBase.gummiTotal(state)}")
                if (state.helpers.isNotEmpty() && RescueBase.gummiTotal(state) > 0) {
                    FactRow("Feed all Gummis", value = "${RescueBase.gummiTotal(state)}") {
                        more = false
                        val fed = RescueBase.feedAll(state)
                        if (fed.state != state) {
                            act(Sfx.EATING) { fed.state }
                            feedNote = feedSummary(fed.state, fed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MailCard(state: RescueState, take: () -> Unit, replace: () -> Unit, claim: () -> Unit) {
    val request = state.request
    if (request == null) {
        Text("No request. Free, and it never expires.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        PixelButton("Take a rescue request", take, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, compact = true)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        val title = when (request.kind) {
            RescueRequestKind.FLOOR -> "Reach floor ${request.target}"
            RescueRequestKind.BOSS -> "Defeat the boss on floor ${request.target}"
            RescueRequestKind.FOES -> "Defeat ${request.target} enemies"
        }
        Text(title, style = MaterialTheme.typography.bodyLarge)
        val done = RescueBase.requestDone(state, request)
        val progress = when (request.kind) {
            RescueRequestKind.FLOOR -> "Floor ${state.floor} of ${request.target}"
            RescueRequestKind.BOSS -> "Beat floor ${request.target}"
            RescueRequestKind.FOES -> "${maxOf(0, state.floor - 1)} of ${request.target} enemies"
        }
        Text(if (done) "Done. Claim the reward." else progress, style = MaterialTheme.typography.bodySmall, color = if (done) Module.WORLD.look.accent else Pixel.InkSoft)
        val reward = listOfNotNull(
            request.apples.takeIf { it > 0 }?.let { "${short(it)} Apples" },
            request.stones.takeIf { it > 0 }?.let { "${short(it)} Stones" },
            request.gummis.takeIf { it > 0 }?.let { "$it Gummis" },
        ).joinToString(", ")
        Text("Reward: $reward", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (done) PixelButton("Claim", claim, Modifier.weight(1f), color = Module.WORLD.look.accent, compact = true)
            PixelButton("Replace", replace, Modifier.weight(1f), color = Pixel.InkSoft, compact = true)
        }
    }
}

private fun feedSummary(state: RescueState, feed: GummiFeed): String {
    val eaten = feed.consumed.entries.sortedBy { it.key?.ordinal ?: -1 }.joinToString(", ") { (type, count) -> "${gummiName(type)} x$count" }
    val iq = feed.iq.entries.sortedBy { it.key }.filter { it.value > 0 }.joinToString(", ") { (slot, gain) ->
        "${RescueBase.form(RescueBase.look(state, slot)).name} +$gain"
    }
    return "Fed ${feed.consumed.values.sum()} Gummis: $eaten. IQ gained: $iq."
}

private fun nextFace(state: RescueState): String = Dex.species(RescueBase.species(state, state.helpers.size)).name

@Composable
private fun Meet(state: RescueState, hire: () -> Unit, hireAll: () -> Unit) {
    val cost = RescueBase.hireCost(state) ?: return
    val everyone = RescueBase.hireAllCost(state)
    val all = RescueBase.applesPerTap(state) > everyone
    val total = if (all) everyone else cost
    PixelButton(
        if (all) "Meet everyone for ${short(total)} Apples" else "Meet ${nextFace(state)} for ${short(cost)} Apples",
        if (all) hireAll else hire,
        Modifier.fillMaxWidth(),
        color = Module.WORLD.look.accent,
        enabled = state.apples >= total,
        main = true,
        maxLines = 2,
    )
}

private fun areaTitle(name: String): String = name.split('_').joinToString(" ") { it.lowercase().replaceFirstChar(Char::uppercase) }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Explore(state: RescueState, now: Long, visiting: Int?, visit: (Int) -> Unit, send: () -> Unit) {
    val shown = visiting ?: (state.areas - 1)
    Text("Friend Areas, ${state.areas} of ${RescueBase.areaNames.size}", style = MaterialTheme.typography.titleMedium)
    Text("Each one adds 3% speed.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    val scout = state.scout
    val cost = RescueBase.scoutCost(state)
    if (scout != null) {
        val minutes = ((scout.until - now) / 60_000 + 1).coerceAtLeast(1)
        val left = if (minutes < 60) "$minutes min" else "${minutes / 60} h ${minutes % 60} min"
        Text("Scouts are back in $left.", style = MaterialTheme.typography.bodyLarge)
        PixelBar(1f - (scout.until - now).toFloat() / (RescueBase.scoutMinutes(state) * 60_000f), label = "Scouting")
    } else if (cost != null) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        ItemIcon(APPLE, size = Sizes.IconL, description = null)
        PixelButton("Send scouts, ${short(cost)} Apples", send, Modifier.weight(1f), color = if (state.apples >= cost) Module.WORLD.look.accent else Pixel.InkSoft, enabled = state.apples >= cost, compact = true)
    }
    (0 until state.areas).chunked(GRID).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            row.forEach { at -> AreaThumb(RescueBase.areaNames[at], at == shown, Modifier.weight(1f)) { visit(at) } }
            repeat(GRID - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    if (shown in 0 until state.areas && shown < RescueBase.areaNames.size) {
        val residents = RescueBase.residents(state, shown)
        var chosen by remember(shown) { mutableStateOf<Int?>(null) }
        Text("Residents of ${areaTitle(RescueBase.areaNames[shown])}", style = MaterialTheme.typography.titleMedium)
        if (residents.isEmpty()) Text("No friends here yet.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        else FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            residents.forEach { species ->
                val name = Dex.species(species).name
                Face(Dex.defaultForm(species).id, name, Modifier, { chosen = species })
            }
        }
        chosen?.let { species ->
            TextBox {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    Text(Dex.species(species).name, style = MaterialTheme.typography.titleMedium)
                    Text(RescueBase.residentNote(species), style = MaterialTheme.typography.bodyMedium)
                    PixelButton("Nice", { chosen = null }, Modifier.fillMaxWidth(), compact = true)
                }
            }
        }
    }
}

@Composable
private fun AreaThumb(name: String, chosen: Boolean, modifier: Modifier, pick: () -> Unit) {
    val picture by produceState<ImageBitmap?>(null, name) { value = decodeAsset("files/rescue-maps/FRIEND_AREA_$name.png") }
    Box(modifier.height(Sizes.SpriteM).pickFrame(chosen).padding(Sizes.Line).clickable(onClickLabel = "Visit", role = Role.Button, onClick = pick)) {
        picture?.let { Image(it, areaTitle(name), Modifier.fillMaxSize(), contentScale = ContentScale.Crop, filterQuality = FilterQuality.None) }
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    GroupBox(title) { Column(Modifier.fillMaxWidth().padding(vertical = Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) { content() } }
}

@Composable
private fun Fold(title: String, open: Boolean, flip: () -> Unit) {
    PixelButton("$title  ${if (open) "-" else "+"}", flip, Modifier.fillMaxWidth(), color = if (open) Module.WORLD.look.accent else Pixel.InkSoft, compact = true)
}

@Composable
private fun Challenges(state: RescueState, quit: () -> Unit, take: (RescueChallenge) -> Unit) {
    var sure by remember { mutableStateOf<RescueChallenge?>(null) }
    var stopping by remember { mutableStateOf(false) }
    GroupBox(footer = "Restarts the run. Each level pays.") { RescueChallenge.entries.forEachIndexed { i, challenge ->
        if (i > 0) Rule()
        Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).padding(vertical = Spacing.XS), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val done = RescueBase.won(state, challenge)
                Text("${challenge.title}, $done/${RescueBase.CHALLENGE_MOST}", style = MaterialTheme.typography.bodyLarge)
                Text(challenge.does + if (done < RescueBase.CHALLENGE_MOST) ". Floor ${RescueBase.goal(state, challenge)}." else "", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            }
            when {
                RescueBase.won(state, challenge) >= RescueBase.CHALLENGE_MOST -> Text("Won", style = MaterialTheme.typography.bodyMedium)
                challenge == state.challenge -> PixelButton("Stop", { stopping = true }, color = Pixel.InkSoft, compact = true)
                else -> PixelButton("Start", { sure = challenge }, color = Module.WORLD.look.accent, compact = true)
            }
        }
        if (sure == challenge) Confirm("This run is lost.", "Start", "Cancel", { sure = null; take(challenge) }) { sure = null }
        if (stopping && challenge == state.challenge) Confirm("This run is lost.", "Stop it", "Cancel", { stopping = false; quit() }) { stopping = false }
    } }
}

@Composable
private fun Ascend(state: RescueState, ascend: () -> Unit) {
    var sure by remember { mutableStateOf(false) }
    val gain = RescueBase.starGain(state)
    Text("Guild Stars ${state.stars}", style = MaterialTheme.typography.titleMedium)
    Text("Triples speed. Next: ${RescueBase.starCost(state.stars)} points.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    if (gain > 0 && !sure) PixelButton("Trade points for $gain stars", { sure = true }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, compact = true)
    if (sure) Confirm("Spends every point and skill.", "Trade", "Cancel", { sure = false; ascend() }) { sure = false }
}

@Composable
private fun Milestones(state: RescueState) {
    var past by remember { mutableStateOf(false) }
    val (done, left) = RescueBase.milestones.partition { it.reached(state) }
    left.take(SOON).forEach { Text(it.title, style = MaterialTheme.typography.bodyMedium) }
    if (done.isNotEmpty()) Fold("Done, ${done.size}", past) { past = !past }
    if (past) done.forEach { Text(it.title, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
}

@Composable
private fun BuildCard(state: RescueState, build: () -> Unit) {
    val cost = RescueBase.buildCost(state)
    val boss = (state.stage + 1) * RescueBase.BOSS_EVERY
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Stage ${state.stage + 1} of ${RescueBase.STAGES}. Speed x${listOf("1", "1.5", "2.25")[state.stage.coerceIn(0, 2)]}.", style = MaterialTheme.typography.bodyMedium)
        if (cost == null) Text("The base is finished.", style = MaterialTheme.typography.titleMedium)
        else {
            Text(if (state.challenge == RescueChallenge.CAMP) "No building while camping out." else if (state.floor > boss) "Building it makes everything 1.5 times faster." else "Beat the boss on floor $boss first.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) { ItemIcon(STONE, size = Sizes.IconL, description = null); PixelButton("Build for ${short(cost)} Stones", build, Modifier.weight(1f), color = if (RescueBase.canBuild(state)) Module.WORLD.look.accent else Pixel.InkSoft, enabled = RescueBase.canBuild(state), compact = true) }
        }
    }
}

@Composable
private fun RestartCard(state: RescueState, restart: () -> Unit) {
    var sure by remember { mutableStateOf(false) }
    val gain = RescueBase.restartGain(state)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        WithIcon(POINT) { Text("Rescue Points ${state.points}. Each adds 10% speed.", it, style = MaterialTheme.typography.bodyMedium) }
        if (gain == 0) Text("Beat floor ${RescueBase.RESTART_AFTER} to start anew.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        else {
            Text("Gain $gain points. Progress starts over.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PixelButton(if (sure) "Yes, start a new team" else "Prestige: new Rescue Team", { if (sure) { sure = false; restart() } else sure = true }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, compact = true)
            if (sure) PixelButton("Keep this team", { sure = false }, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
private fun Skills(state: RescueState, learn: (RescueSkill) -> Unit, learnAll: () -> Unit) {
    val after = RescueBase.learnAll(state)
    val count = after.skills.entries.sumOf { (skill, level) -> level - RescueBase.skill(state, skill) }
    val cost = RescueBase.free(state) - RescueBase.free(after)
    Text("Cheapest first, ties go down the list.", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
    Text("Unlocked skills only. Never overspends.", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
    if (count > 0) PixelButton("Learn all: $count levels for $cost points", learnAll, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, compact = true)
    RescueSkill.entries.groupBy { it.tier }.forEach { (tier, skills) ->
        val locked = state.stars < RescueBase.starsFor(skills.first())
        GroupBox(if (locked) "Tier $tier, needs ${RescueBase.starsFor(skills.first())} stars" else "Tier $tier") { skills.forEachIndexed { i, skill ->
        if (i > 0) Rule()
        val cost = RescueBase.skillCost(state, skill).takeUnless { state.stars < RescueBase.starsFor(skill) }
        Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = Spacing.Target).padding(vertical = Spacing.XS), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${skill.title}, " + if (skill.most == Int.MAX_VALUE) "level ${RescueBase.skill(state, skill)}" else "${RescueBase.skill(state, skill)} of ${skill.most}", style = MaterialTheme.typography.bodyLarge)
                Text(skill.does, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            }
            if (cost != null) PixelButton("Learn $cost", { learn(skill) }, color = if (RescueBase.free(state) >= cost) Module.WORLD.look.accent else Pixel.InkSoft, compact = true)
        }
        } }
    }
}

@Composable
private fun JoinedCard(joined: List<Int>, done: () -> Unit) {
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text(joined.joinToString(", ") { Dex.species(it).name } + " joined your Pokémon", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                joined.takeLast(5).forEach { Portrait(Dex.defaultForm(it).id, false, Dex.species(it).name, size = pagePortraitSize()) }
            }
            PixelButton("Welcome", done, Modifier.fillMaxWidth(), compact = true)
        }
    }
}

@Composable
private fun RecruitCard(state: RescueState, roll: () -> Unit) {
    val cost = RescueBase.rollCost(state)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Some bosses bring one. Rolls repeat.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) { ItemIcon(STONE, size = Sizes.IconL, description = null); PixelButton("Roll for ${short(cost)} Stones", roll, Modifier.weight(1f), color = if (state.stones >= cost) Module.WORLD.look.accent else Pixel.InkSoft, enabled = state.stones >= cost, compact = true) }
    }
}

private fun powered(state: RescueState, boost: RescueBoost): String = "${RescueBase.form(boost.form).name}, ${(boost.until - state.lastAt + 999) / 1000} s left"

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Helpers(state: RescueState, job: RescueJob, others: Boolean, amount: RescueBuy, opened: Int?, open: (Int) -> Unit, swapping: Int?, swap: (Int) -> Unit, act: (Sfx?, (RescueState) -> RescueState) -> Unit) {
    val here = state.helpers.indices.filter { state.helpers[it].job == job }
    val away = state.helpers.indices.filter { state.helpers[it].job != job }
    (here + if (others || here.isEmpty()) away else emptyList()).forEach { i ->
        val helper = state.helpers[i]
        val species = RescueBase.shown(state, i)
        val name = RescueBase.form(RescueBase.look(state, i)).name
        val levels = RescueBase.wanted(state, i, amount)
        val cost = RescueBase.totalCost(state, i, levels)
        val choices = RescueBase.choices(state, i)
        val rate = if (helper.job == RescueJob.GATHER) 1.0 else RescueBase.FIGHT
        val unit = if (helper.job == RescueJob.GATHER) "Apples/s" else "damage/s"
        val each = RescueBase.strength(state, i) * RescueBase.multiplier(state)
        val forms = RescueBase.powers(state, i)
        val active = RescueBase.boost(state, i)
        val wait = (RescueBase.waiting(state, i) + 999) / 1000
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clickable(onClickLabel = "Options for $name", role = Role.Button) { open(i) }, horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                Portrait(species, false, name, size = pagePortraitSize())
                Column(Modifier.weight(1f)) {
                    val tags = listOfNotNull(
                        if (helper.job == RescueJob.BATTLE) MATCH_WORDS[RescueBase.match(state, species)] else null,
                        "New face".takeIf { RescueBase.fresh(state, i) },
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        Text("$name Lv ${helper.level}", style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (tags.isNotEmpty()) Text(tags.joinToString(", "), style = MaterialTheme.typography.bodyLarge, color = Module.WORLD.look.accent)
                    }
                    Text("${short(each * rate)} $unit", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                    PixelBar((helper.level % RescueBase.EVOLVE_EVERY).toFloat() / RescueBase.EVOLVE_EVERY, color = Module.WORLD.look.accent, label = "Towards the next bonus")
                    if (choices.isNotEmpty()) Text("Can evolve", style = MaterialTheme.typography.bodySmall, color = Module.WORLD.look.accent)
                    if (forms.isNotEmpty()) {
                        if (active != null) Text(powered(state, active), style = MaterialTheme.typography.bodySmall)
                        else if (wait == 0L) Text("Power up ready", style = MaterialTheme.typography.bodySmall, color = Module.WORLD.look.accent)
                    }
                }
            }
            HoldButton("+$levels  ${short(cost)}", if (state.apples >= cost) Module.WORLD.look.accent else Pixel.InkSoft, Modifier.width(Sizes.SpriteL + Spacing.L), state.apples >= cost) { act(Sfx.SELECT) { RescueBase.levelMany(it, i, RescueBase.wanted(it, i, amount)) } }
        }
        if (opened == i) NavSheet("$name Lv ${helper.level}", { open(i) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                Portrait(species, false, name, size = Sizes.SpriteS)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) { Types(RescueBase.form(RescueBase.shown(state, i)).types) }
            }
            if (forms.isNotEmpty()) {
                if (active != null) Text(powered(state, active), style = MaterialTheme.typography.bodyMedium)
                else if (wait > 0) Text("Power up ready in ${formatHms(wait)}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                else forms.forEach { to ->
                    PixelButton(if (forms.size == 1) "Power up" else "Power up: ${RescueBase.form(to).name}", { open(i); act(Sfx.EVOLUTION) { RescueBase.power(it, i, to) } }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, maxLines = 2)
                }
            }
            if (choices.isNotEmpty()) {
                Text("Evolve into", style = MaterialTheme.typography.titleMedium)
                Grid(choices) { to, modifier -> Face(to, RescueBase.form(to).name, modifier, { act(Sfx.EVOLUTION) { RescueBase.evolve(it, i, to) } }) }
            }
            val next = RescueBase.strength(state, i, helper.level + 1) * RescueBase.multiplier(state)
            Text("Next: ${short(next * rate)} $unit. Doubles at ${helper.level + RescueBase.toNext(helper.level)}.", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            Text("IQ ${RescueBase.iq(state, i)}", style = MaterialTheme.typography.titleMedium)
            Gummis(state, i) { type -> act(Sfx.EATING) { RescueBase.feed(it, i, type) } }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                if (RescueBase.branched(state, i) != null) PixelButton("Other evolution", { act(Sfx.SELECT) { RescueBase.unevolve(it, i) } }, compact = true, color = Pixel.InkSoft)
                PixelButton(if (helper.job == RescueJob.GATHER) "Send to battle" else "Send to gather", {
                    open(i)
                    act(Sfx.SELECT) { RescueBase.assign(it, i, if (helper.job == RescueJob.GATHER) RescueJob.BATTLE else RescueJob.GATHER) }
                }, compact = true, color = Pixel.InkSoft)
                if (RescueBase.available(state).size > 1) PixelButton("Swap", { open(i); swap(i) }, compact = true, color = Pixel.InkSoft)
            }
            IqPicks(state, i) { skill -> act(Sfx.SELECT) { RescueBase.pick(it, i, skill) } }
        }
        if (swapping == i) SwapPicker(state, i, name, { swap(i) }) { other -> act(Sfx.SELECT) { RescueBase.choose(it, i, other) }; swap(i) }
    }
}

@Composable
private fun SwapPicker(state: RescueState, slot: Int, name: String, close: () -> Unit, pick: (Int) -> Unit) {
    val battling = state.helpers[slot].job == RescueJob.BATTLE
    val order = remember(slot, state.floor, state.lineup) { RescueBase.swapOrder(state, slot) }
    val strong = if (battling) order.filter { RescueBase.match(state, RescueBase.wouldBe(state, slot, it)) == RescueMatch.STRONG } else emptyList()
    val next = RescueBase.nextTheme(state)
    val fresh = state.veterans.isNotEmpty() && order.any { it !in state.veterans }
    NavSheet("Swap $name", close) {
        if (battling) {
            Area("Now", RescueBase.theme(state).title, RescueBase.foeTypes(state))
            Area("Next", next.title, next.types)
        }
        if (fresh) Text("* is a new face", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            listOf("Strong here" to strong, "Others" to order - strong.toSet()).forEach { (title, group) ->
                if (group.isNotEmpty()) {
                    if (battling) Text(title, style = MaterialTheme.typography.titleMedium)
                    Grid(group) { species, modifier ->
                        val look = RescueBase.wouldBe(state, slot, species)
                        val label = RescueBase.form(look).name
                        Face(look, if (fresh && species !in state.veterans) "$label *" else label, modifier, { pick(species) }) {
                            val note = when {
                                state.helpers.indices.any { RescueBase.species(state, it) == species } -> "In team"
                                state.jobs[species] == RescueJob.GATHER && battling -> "Gathers"
                                state.jobs[species] == RescueJob.BATTLE && !battling -> "Battles"
                                else -> null
                            }
                            if (battling && RescueBase.strongIn(look, next)) Text("Strong next", style = MaterialTheme.typography.bodySmall, color = Module.WORLD.look.accent)
                            note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> Grid(items: List<T>, cell: @Composable (T, Modifier) -> Unit) {
    val across = if (LocalDensity.current.fontScale > LARGE_TEXT) GRID - 1 else GRID
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        items.chunked(across).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                row.forEach { cell(it, Modifier.weight(1f)) }
                repeat(across - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Face(form: Int, label: String, modifier: Modifier, pick: () -> Unit, notes: @Composable () -> Unit = {}) {
    Column(modifier.clickable(onClickLabel = "Pick $label", role = Role.Button, onClick = pick), horizontalAlignment = Alignment.CenterHorizontally) {
        Portrait(form, false, label, size = Sizes.SpriteS)
        Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Types(RescueBase.form(form).types)
        notes()
    }
}

@Composable
private fun Types(types: List<PokemonType>) {
    types.forEach { TypePlate(it, width = Sizes.SpriteS) }
}

@Composable
private fun MoreBelow(scroll: ScrollState) {
    if (scroll.maxValue > 0) Text(if (scroll.canScrollForward) "More below" else " ", Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft, textAlign = TextAlign.Center)
}

@Composable
private fun Area(label: String, title: String, types: List<PokemonType>) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
        Text("$label: $title", style = MaterialTheme.typography.bodyMedium)
        types.forEach { TypePlate(it, width = Sizes.SpriteS) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Gummis(state: RescueState, slot: Int, feed: (PokemonType?) -> Unit) {
    var all by remember { mutableStateOf(false) }
    val order = RescueBase.gummiOrder(state, slot)
    val best = order.firstOrNull()
    if (order.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ItemIcon(gummiIcon(best), size = Sizes.IconL, description = gummiName(best))
            if (best == null) Text("Plain", style = MaterialTheme.typography.bodySmall) else TypePlate(best, width = Sizes.SpriteS)
        }
        HoldButton("Feed best Gummi, +${RescueBase.gummiGain(state, slot, best)} IQ", Pixel.Blue, Modifier.weight(1f)) { feed(RescueBase.gummiOrder(state, slot).firstOrNull()) }
    }
    if (order.size == 1) return
    Fold("Other Gummis, ${RescueBase.gummiTotal(state)}", all) { all = !all }
    if (all) FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        order.forEach { type ->
            val count = if (type == null) state.gummis else state.treats[type] ?: 0
            val label = "Feed ${gummiName(type)}, $count held, +${RescueBase.gummiGain(state, slot, type)} IQ"
            Column(Modifier.width(Sizes.SpriteS).clickable(onClickLabel = label, role = Role.Button) { feed(type) }, horizontalAlignment = Alignment.CenterHorizontally) {
                ItemIcon(gummiIcon(type), size = Sizes.IconL, description = gummiName(type))
                if (type == null) Text("Plain", style = MaterialTheme.typography.bodySmall) else TypePlate(type, width = Sizes.SpriteS)
                Text("x$count", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            }
        }
    }
}

private fun gummiIcon(type: PokemonType?): String = type?.let { GUMMI_ICONS.getValue(it) } ?: GUMMI

private fun gummiName(type: PokemonType?): String = "${type?.label ?: "Plain"} Gummi"

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IqPicks(state: RescueState, slot: Int, pick: (RescueIq) -> Unit) {
    RescueIq.entries.filter { RescueBase.iq(state, slot) >= it.iq }.groupBy { it.iq }.forEach { (iq, pair) ->
        Text("IQ $iq", style = MaterialTheme.typography.titleMedium)
        pair.forEach { skill ->
            val on = RescueBase.has(state, slot, skill)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(skill.title, style = MaterialTheme.typography.bodyLarge)
                    Text(skill.does, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                }
                if (on) Text("Using", style = MaterialTheme.typography.bodyLarge, color = Module.WORLD.look.accent)
                else PixelButton("Use", { pick(skill) }, color = Module.WORLD.look.accent, compact = true)
            }
        }
    }
}

@Composable
private fun HoldButton(label: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier, enabled: Boolean = true, compact: Boolean = true, main: Boolean = false, action: () -> Unit) {
    val run by rememberUpdatedState(action)
    var repeated by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    PixelButton(
        label, { if (!repeated) run() },
        modifier.pointerInput(enabled) {
            if (enabled) awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                repeated = false
                val held = scope.launch {
                    delay(HOLD_MILLIS)
                    while (true) { repeated = true; run(); delay(REPEAT_MILLIS) }
                }
                waitForUpOrCancellation(PointerEventPass.Initial)
                held.cancel()
            }
        },
        color = color, enabled = enabled, compact = compact, main = main,
    )
}

private const val ATTACK_SECONDS = 1.6f
private const val LUNGE_SECONDS = 0.15f

internal suspend fun attackMove(form: Int): Int? = signatureMove(RescueBase.form(form).speciesId)

private fun giant(form: Int): Int = if (RescueBase.form(form).kind == FormKind.GMAX) 2 else 1

@Composable
private fun RescueScene(state: RescueState, place: Place, visiting: Int?, tap: () -> Unit) {
    val reduce = app.pokeplan.ui.screens.LocalReduceMotion.current
    val foreground = rememberInForeground()
    val clock = rememberRunningSeconds(!reduce && foreground)
    val design = BASES[state.teams % BASES.size]
    val pictures by produceState<List<ImageBitmap?>>(emptyList(), design) { value = STAGE_PICTURES.map { decodeAsset("files/world/team-base-$design-$it.png") } }
    val live by rememberUpdatedState(state.floor)
    val shownFloor by produceState(state.floor) { while (true) { value = live; delay(FOE_MILLIS) } }
    val band = RescueBase.band(shownFloor)
    val tiles = TownTiles.source(RescueBase.theme(state, shownFloor).tiles[band / RescueFoes.themes.size % 2])
    val rooms = remember { RescueRooms() }
    val shownArea = RescueBase.areaNames.getOrNull(visiting ?: (state.areas - 1))?.takeIf { state.areas > 0 }
    val area by produceState<ImageBitmap?>(null, shownArea) { value = shownArea?.let { decodeAsset("files/rescue-maps/FRIEND_AREA_$it.png") } }
    val atlas = floorImage(tiles)
    val walls = floorImage("$tiles-auto")
    val team = RescueBase.roster.indices.map { RescueBase.shown(state, it) to RescueBase.look(state, it) }
    val wild = RescueBase.foe(state)
    val house = RescueBase.monsterHouse(state)
    val houseForms = if (house) RescueBase.houseFoes(state).map { Dex.defaultForm(it).id }.distinct() else emptyList()
    val wildShiny = app.pokeplan.app.passingShiny(state.teams * 100_003L + state.floor)
    val cast by produceState<Scene?>(null, team, wild, houseForms, wildShiny) {
        suspend fun all(forms: List<Pair<Int, Int>>, action: SpriteAction, shiny: Boolean = false) = forms.mapNotNull { (shown, base) -> (strip(shown, action, shiny) ?: strip(base, action, shiny))?.let { shown to it } }.toMap()
        val foeForms = (listOf(Dex.defaultForm(wild).id) + houseForms).distinct()
        val foes = foeForms.map { it to it }
        val walk = Heading.entries.flatMap { heading -> all(team, heading.action).map { (it.key to heading) to it.value } }.toMap()
        value = Scene(walk, all(team, SpriteAction.HOP), all(foes, SpriteAction.WALK_DOWN, wildShiny), all(foes, SpriteAction.HURT, wildShiny), all(team, SpriteAction.ATTACK_UP))
    }
    val attackers = if (place == Place.BATTLE) state.helpers.indices.filter { state.helpers[it].job == RescueJob.BATTLE } else emptyList()
    val attackerForms = attackers.map { RescueBase.shown(state, it) }
    val effects by produceState(emptyList<app.pokeplan.ui.battle.MoveEffect?>(), attackerForms) { value = attackerForms.map { moveEffect(attackMove(it)) } }
    val meadow by produceState<ImageBitmap?>(null) { value = decodeAsset("files/rescue-maps/FRIEND_AREA_SKY_BLUE_PLAINS.png") }
    var tappedAt by remember { mutableFloatStateOf(-10f) }
    var gained by remember { mutableStateOf("") }
    val measure = rememberTextMeasurer()
    val title = MaterialTheme.typography.titleLarge
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val press by rememberUpdatedState {
        gained = if (place == Place.BATTLE) "-${short(RescueBase.damagePerTap(state))}" else "+${short(RescueBase.applesPerTap(state))}"
        tappedAt = clock.value
        tap()
    }
    val name = if (place == Place.BATTLE) "Attack" else "Shake the tree for Apples"
    Column(Modifier.fillMaxWidth().border(Sizes.Line, Pixel.Ink).padding(Sizes.Line)) {
    if (place == Place.BATTLE) Column(Modifier.fillMaxWidth().padding(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (RescueBase.isBoss(state.floor)) "Boss ${state.floor}" else if (house) "Monster House, floor ${state.floor}" else "Floor ${state.floor}",
                Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
            )
            Text(RescueBase.theme(state).title, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            RescueBase.foeTypes(state).forEach { TypePlate(it, width = 52.dp) }
        }
        PixelBar((1.0 - state.damage / RescueBase.health(state, state.floor)).toFloat(), label = "Foe health")
    }
    Canvas(
        Modifier.fillMaxWidth().height(if (place == Place.BATTLE) 200.dp else 240.dp).clipToBounds()
            .semantics { contentDescription = name; role = Role.Button; onClick(name) { press(); true } }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    val held = scope.launch { while (true) { press(); delay(REPEAT_MILLIS) } }
                    waitForUpOrCancellation()
                    held.cancel()
                }
            },
    ) {
        val now = clock.value
        val w = size.width
        val h = size.height
        val scale = (density * 1.6f).roundToInt().coerceAtLeast(1)
        val since = now - tappedAt
        val fresh = !reduce && since in 0f..0.5f
        val strips = cast
        if (place == Place.EXPLORE) {
            drawRect(Pixel.Outline)
            area?.let { image ->
                val zoom = kotlin.math.ceil(maxOf(w / image.width, h / image.height)).toInt()
                drawImage(image, IntOffset.Zero, IntSize(image.width, image.height), IntOffset(((w - image.width * zoom) / 2).roundToInt(), ((h - image.height * zoom) / 2).roundToInt()), IntSize(image.width * zoom, image.height * zoom), filterQuality = FilterQuality.None)
            }
            if (Pixel.dark) drawRect(Pixel.Outline, alpha = DIM)
            label(measure, shownArea?.let(::areaTitle) ?: "No areas yet", title, w / 2, 20.dp.toPx(), Pixel.Outline)
        } else if (place == Place.BATTLE) {
            val room = rooms.at(w, h, shownFloor, band)
            val pixel = room.pixel
            val tile = room.tile
            for (y in 0 until room.rows) for (x in 0 until room.cols) {
                (if (room.isWall(x, y)) walls else atlas)?.let { drawTile(it, room.across(x, y), room.down(x, y), IntOffset(room.left + x * tile, room.top + y * tile), tile) }
            }
            if (Pixel.dark) drawRect(Pixel.Outline, alpha = DIM)
            if (strips != null) {
                val boss = RescueBase.isBoss(shownFloor)
                val struck = fresh && since < 0.15f
                if (house && houseForms.isNotEmpty()) {
                    val count = houseForms.size
                    houseForms.forEachIndexed { at, form ->
                        val calm = strips.foes[form]
                        val shown = if (struck) strips.hurt[form] ?: calm else calm
                        if (calm != null && shown != null) {
                            val frames = listOfNotNull(calm, strips.hurt[form])
                            val tall = frames.maxOf { it.animation.height }
                            val zoom = minOf(pixel * 2, (w * 0.26f / frames.maxOf { it.animation.width }).toInt(), (h * 0.32f / tall).toInt()).coerceAtLeast(pixel)
                            val spread = (at - (count - 1) / 2f) * tile * 1.7f
                            val lift = if (at % 2 == 0) -tile * 0.3f else 0f
                            stand(shown, now, room.middle(room.foe) + spread + if (struck) sin(now * 60f) * 4.dp.toPx() else 0f, room.feet(room.foe) + lift - 0.25f * shown.animation.height * zoom, zoom)
                        }
                    }
                } else {
                    val foe = Dex.defaultForm(RescueBase.foe(state, shownFloor)).id
                    val calm = strips.foes[foe]
                    val shown = if (struck) strips.hurt[foe] ?: calm else calm
                    if (calm != null && shown != null) {
                        val frames = listOfNotNull(calm, strips.hurt[foe])
                        val tall = frames.maxOf { it.animation.height }
                        val zoom = minOf(if (boss) pixel * 3 else pixel * 2, (w * 0.4f / frames.maxOf { it.animation.width }).toInt(), (h * 0.38f / tall).toInt()).coerceAtLeast(pixel)
                        stand(shown, now, room.middle(room.foe) + if (struck) sin(now * 60f) * 4.dp.toPx() else 0f, room.feet(room.foe) - 0.25f * shown.animation.height * zoom, zoom)
                    }
                }
                val fighters = attackers
                val spots = room.fighters(fighters.size)
                val beat = (now / ATTACK_SECONDS).toInt()
                val into = now - beat * ATTACK_SECONDS
                val acting = if (reduce || fighters.isEmpty()) -1 else beat % fighters.size
                fighters.forEachIndexed { at, i ->
                    val species = RescueBase.shown(state, i)
                    val attack = if (at == acting) strips.attack[species]?.takeIf { into < it.animation.times.sum() / 1000f } else null
                    (strips.walk[species to Heading.UP] ?: strips.hop[species])?.let { steady ->
                        val zoom = pixel * giant(species)
                        val it = attack ?: steady
                        val spot = spots[at]
                        val lunge = if (struck && at < RescueRoom.PER_ROW || at == acting && into < LUNGE_SECONDS) 6.dp.toPx() else 0f
                        stand(it, if (attack != null) into else now + at * 0.25f, room.middle(spot), room.feet(spot) - 0.25f * it.animation.height * zoom - lunge, zoom)
                    }
                }
                effects.getOrNull(acting)?.let { moveEffect(it, ((into - LUNGE_SECONDS) * 1000).toInt(), room.middle(room.foe), room.feet(room.foe) - tile / 2, scale) }
                if (fighters.isEmpty()) label(measure, "Send a helper to battle", title, w / 2, h * 0.72f, Pixel.Outline)
            }
        } else {
            val gathering = place == Place.GATHER
            val image = if (gathering) meadow else pictures.getOrNull(state.stage.coerceAtMost(STAGE_PICTURES.lastIndex))
            if (image != null) {
                val zoom = kotlin.math.ceil(maxOf(w / image.width, h / image.height)).toInt()
                val left = ((w - image.width * zoom) / 2).roundToInt()
                val top = ((h - image.height * zoom) * if (gathering) 0.85f else 0.5f).roundToInt()
                drawImage(image, IntOffset.Zero, IntSize(image.width, image.height), IntOffset(left, top), IntSize(image.width * zoom, image.height * zoom), filterQuality = FilterQuality.None)
                if (Pixel.dark) drawRect(Pixel.Outline, alpha = DIM)
                fun at(spot: Offset) = Offset(left + spot.x * zoom, top + spot.y * zoom)
                if (strips != null) state.helpers.indices.filter { !gathering || state.helpers[it].job == RescueJob.GATHER }.forEach { i ->
                    val (spot, way) = if (gathering) {
                        val angle = now * (0.16f + i * 0.015f) * (if (i % 2 == 0) 1 else -1) + i * 1.05f
                        val turn = if (i % 2 == 0) 1f else -1f
                        val rx = 60f + (i % 3) * 20f
                        val ry = 40f + (i % 3) * 14f
                        Offset(228f + rx * cos(angle), 224f + ry * sin(angle)) to Offset(-rx * sin(angle) * turn, ry * cos(angle) * turn)
                    } else onRoute(now * WALK_SPEED + i * ROUTE_LENGTH / RescueBase.roster.size)
                    val heading = headingOf(way)
                    val species = RescueBase.shown(state, i)
                    strips.walk[species to heading]?.let {
                        val point = at(spot)
                        stand(it, now + i * 0.3f, point.x, point.y, (zoom + 1) * giant(species), mirror = way.x < 0 && heading != Heading.DOWN && heading != Heading.UP)
                    }
                }
            }
            if (state.helpers.isEmpty()) label(measure, "Tap for Apples", title, w / 2, h * 0.88f, Pixel.Outline)
        }
        if (fresh) label(measure, gained, title, (if (place == Place.BATTLE) w * 0.7f else w / 2) + (tappedAt * 97f % 40f - 20f) * density, h * 0.3f - since * 80.dp.toPx(), Pixel.GateAdd, 1f - since * 2f)
    }
    }
}
