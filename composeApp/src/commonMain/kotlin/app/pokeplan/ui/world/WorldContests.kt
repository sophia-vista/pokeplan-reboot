package app.pokeplan.ui.world

import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.Emotion
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.SceneImage
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.screens.stillMotion
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.decodeToImageBitmap
import res.Res
import kotlin.math.min
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pokeplan.app.world.worldContestFestival
import app.pokeplan.app.world.worldContestPlay
import app.pokeplan.app.world.worldContestQuit
import app.pokeplan.app.world.worldContestSet
import app.pokeplan.app.world.worldContestStart
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.Moveset
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.RibbonIcon
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.typeWash
import app.pokeplan.world.ContestKind
import app.pokeplan.world.ContestPrize
import app.pokeplan.world.ContestAct
import app.pokeplan.world.ContestEffect
import app.pokeplan.world.ContestForecast
import app.pokeplan.world.ContestMove
import app.pokeplan.world.ContestMoves
import app.pokeplan.world.ContestShow
import app.pokeplan.world.ContestTurn
import app.pokeplan.world.Contests

private const val ACT_MILLIS = 900L
private const val SCREEN_WIDTH = 240f

private fun showTitle(show: ContestShow) =
    if (show.festival) "Show ${show.stage + 1}, ${show.kind.label}" else "${Contests.RANKS[show.rank]} ${show.kind.label}"

@Composable
internal fun WorldContestView(model: AppModel) {
    var kind by remember { mutableStateOf<ContestKind?>(null) }
    var entrantId by remember { mutableStateOf<String?>(null) }
    var playing by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf<ContestPage?>(null) }
    var finished by remember { mutableStateOf<Pair<ContestShow, ContestPrize?>?>(null) }
    var acting by remember { mutableStateOf<Pair<ContestShow, ContestPrize?>?>(null) }
    val still = model.stillMotion()
    val entrant = model.data.player.pokemon.firstOrNull { it.id == entrantId }
    val saved = Contests.running(model.data.world)
    fun close(result: Pair<ContestShow, ContestPrize?>) {
        acting = null
        if (!result.first.over || result.first.between) return
        entrantId = result.first.entrantId
        kind = result.first.kind
        playing = false
        finished = result
        model.haptic()
    }
    fun begin(k: ContestKind, id: String) {
        acting = null
        finished = null
        playing = model.store.worldContestStart(k, id) != null
    }
    fun festival(p: OwnedPokemon) {
        finished = null
        acting = null
        page = null
        playing = model.store.worldContestFestival(p.id) != null
    }
    val done = finished
    val onStage = acting
    when {
        onStage != null -> {
            val p = model.data.player.pokemon.firstOrNull { it.id == onStage.first.entrantId }
            UpTo { acting = null; playing = false; entrantId = null; kind = null }
            if (p != null) Performance(model, p, onStage.first) { close(onStage) }
        }
        done != null && entrant != null -> {
            UpTo { finished = null }
            Results(model, entrant, done.first, done.second, again = { if (done.first.festival) festival(entrant) else begin(done.first.kind, entrant.id) }, moves = { finished = null }, leave = { finished = null; entrantId = null; kind = null })
        }
        playing && saved != null && model.data.player.pokemon.any { it.id == saved.entrantId } -> {
            UpTo { playing = false; entrantId = null; kind = null }
            Show(model, saved) { choice ->
                if (!saved.resting) model.tap(Sfx.CONFIRM)
                model.store.worldContestPlay(choice)?.let { result -> if (still) close(result) else acting = result }
            }
        }
        page != null -> {
            UpTo { page = null }
            when (page!!) {
                ContestPage.FESTIVAL -> FestivalEntry(model, ::festival)
                ContestPage.CASE -> RibbonCase(model)
                ContestPage.WINNERS -> WinnersHall(model)
            }
        }
        kind == null -> Hall(model, resume = { playing = true }, pages = { page = it }, open = { kind = it; entrantId = null })
        entrant == null -> {
            UpTo { kind = null }
            Entrants(model, kind!!) { entrantId = it }
        }
        else -> {
            UpTo { entrantId = null }
            Backstage(model, kind!!, entrant) { begin(kind!!, entrant.id) }
        }
    }
}

@Composable
private fun Hall(model: AppModel, resume: () -> Unit, pages: (ContestPage) -> Unit, open: (ContestKind) -> Unit) {
    val world = model.data.world
    val saved = Contests.running(world)
    val waiting = model.data.player.pokemon.firstOrNull { it.id == saved?.entrantId }
    if (saved != null && waiting != null) GroupBox("Your show") {
        FactRow("${waiting.nickname}, ${if (saved.festival) "Grand Festival" else saved.kind.label}", (if (saved.festival) "Show ${saved.stage + 1}, turn " else "Turn ") + "${saved.turns.size + 1} of ${Contests.TURNS}", lead = { OwnedFace(waiting) }, chevron = true, onClick = resume)
        PixelButton("Give up the show", { model.store.worldContestQuit() }, color = Pixel.InkSoft, compact = true)
    }
    ContestKind.entries.forEach { k ->
        val best = Contests.rank(world, k)
        HallCard(
            k, "${k.label} contest", if (best == 0) "No ribbon yet" else "Best ribbon: ${Contests.RANKS[best - 1]}", { open(k) },
            badge = { if (best > 0) RibbonIcon(ribbon(k, best), null, size = 56.dp) },
        )
    }
    FestivalRows(model, pages)
}

@Composable
private fun Entrants(model: AppModel, kind: ContestKind, pick: (String) -> Unit) {
    val world = model.data.world
    val all = model.data.player.pokemon
    val suits = remember(all, world.contestSets, kind) { all.associate { it.id to Contests.suits(world, kind, it) } }
    val last = world.contestLast[kind.name]
    val faces = remember(suits, last) {
        all.sortedWith(compareByDescending<OwnedPokemon> { it.id == last }.thenByDescending { suits[it.id] ?: 0 }.thenByDescending { it.level })
            .map { p -> teamFace(p, suitWords(suits[p.id] ?: 0)) }
    }
    WorldHead("${kind.label} contest")
    TeamGrid(faces, one = true, best = "Best fit") { pick(it.id) }
}

private fun suitWords(count: Int): String = if (count == 0) "" else if (count == 1) "1 suits" else "$count suit"

@Composable
internal fun Backstage(model: AppModel, kind: ContestKind, p: OwnedPokemon, start: (() -> Unit)?) {
    var choosing by remember(p.id, kind) { mutableStateOf(false) }
    var blending by remember(p.id, kind) { mutableStateOf(false) }
    if (blending) {
        UpTo { blending = false }
        WorldBlenderView(model, kind, p) { blending = false }
        return
    }
    val world = model.data.world
    val moves = Contests.moves(world, kind, p)
    val chosen = moves.map { it.identifier }
    val planned = moves.map { ContestMoves.of(it) }
    fun save(next: List<String>) = model.store.worldContestSet(kind, p.id, next)
    val rank = Contests.rank(world, kind, p.id).coerceAtMost(Contests.RANKS.lastIndex)
    HallStage(kind, 184.dp) {
        AnimatedSprite(
            p.shownForm.id, p.isShiny, p.nickname, Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.S), size = 144.dp,
            action = SpriteAction.POSE, cosmetic = CosmeticForms.artKey(p),
        )
        RibbonIcon(ribbon(kind, rank + 1), "Playing for the ${Contests.RANKS[rank]} ribbon", Modifier.align(Alignment.TopEnd).padding(Spacing.S), size = 56.dp)
    }
    Column {
        Text(p.nickname, style = MaterialTheme.typography.bodyLarge)
        Soft("${Contests.RANKS[rank]} rank, level ${p.level}")
    }
    CrowdTaste(kind)
    if (!choosing) {
        ConditionRow(model, kind, p) { blending = true }
        MoveKeys(moves.size) { at, modifier ->
            PlanKey(planned[at], planned, modifier)
        }
        if (moves.isEmpty()) Soft("No moves yet, so it will Struggle.")
        if (start != null) {
            if (Contests.running(world) != null) Soft("Starting ends your saved show.")
            PixelButton("Start the show", start, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
        }
        PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Change moves", { choosing = true }, color = Pixel.InkSoft, compact = true)
            PixelButton("Best set", { save(Contests.bestSet(kind, p).map { it.identifier }) }, color = Pixel.InkSoft, compact = true)
            if (Contests.setKey(kind, p.id) in world.contestSets) PixelButton("Use battle moves", { save(emptyList()) }, color = Pixel.InkSoft, compact = true)
        }
        return
    }
    WorldHead("${chosen.size} of ${Moveset.MAX} chosen")
    PixelButton("Done", { choosing = false }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
    remember(p.id, p.level, kind) {
        Moveset.learnable(p).map { ContestMoves.of(it) }
            .sortedWith(compareByDescending<ContestMove> { it.move.identifier in chosen }.thenByDescending { kind.feels(it.kind) }.thenByDescending { it.effect.worth })
    }.forEach { m ->
        val on = m.move.identifier in chosen
        PlanKey(m, planned, Modifier.fillMaxWidth(), picked = on) {
            val next = if (on) chosen - m.move.identifier else if (chosen.size < Moveset.MAX) chosen + m.move.identifier else chosen
            if (next.isNotEmpty() && next != chosen) save(next)
        }
    }
}

@Composable
private fun PlanKey(m: ContestMove, set: List<ContestMove>, modifier: Modifier, picked: Boolean = false, onClick: (() -> Unit)? = null) =
    MoveKey(
        m.move.name, null, modifier, uses = "♥ ${m.effect.hearts}", tag = if (picked) "Chosen" else "", note = planNote(m, set), picked = picked,
        harm = jamWords(m.effect.jam), plate = { KindPlate(m.kind) }, onClick = onClick,
    )

private fun planNote(m: ContestMove, set: List<ContestMove>): String {
    val before = set.firstOrNull { it != m && m.comboAfter(it) }
    return when {
        before != null -> "Combo after ${before.move.name}"
        m.starts == null -> m.effect.help
        m.effect == ContestEffect.HIGHLY_APPEALING -> "Starts a combo"
        else -> "Starts a combo. ${m.effect.help}"
    }
}

private fun showNote(m: ContestMove, next: ContestForecast): String = listOfNotNull(
    if (next.burst) "Fills the crowd meter." else null,
    if (next.combo) "Combo!" else if (next.repeated) "Used last turn." else if (next.starts) "Starts a combo." else null,
    m.effect.help,
).joinToString(" ")

private fun actWords(act: ContestAct, names: List<String>): String {
    val who = names[act.who]
    if (act.idle) return "$who did not appeal."
    if (act.nervous) return "$who was too nervous to appeal."
    val jammed = act.jams.indices.filter { act.jams[it] > 0 }
    val news = listOfNotNull(
        if (act.combo) "A combo!" else null,
        if (act.burst) "The crowd goes wild!" else null,
        if (jammed.isEmpty()) null else "${jammed.singleOrNull()?.let { names[it] } ?: "${jammed.size} others"} ${if (jammed.size == 1) "was" else "were"} jammed.",
        if (act.repeated) "The crowd has seen it before." else null,
        if (act.star) "It earned a star." else null,
        if (act.crowd < 0) "The crowd is bored." else null,
    )
    return (listOf("${moveName(act.move)}.") + news.take(2)).joinToString(" ")
}

internal fun contestSound(act: ContestAct): Sfx? = when {
    act.idle -> null
    act.nervous || act.repeated -> Sfx.CONFUSED
    act.burst -> Sfx.APPLAUSE
    act.combo -> Sfx.GOOD_MARK
    act.jamming -> Sfx.DAMAGE
    act.star -> Sfx.STAR
    act.crowd < 0 -> Sfx.SAD
    else -> null
}

private fun moveName(identifier: String): String = ContestMoves.of(identifier).move.name

@Composable
private fun Performance(model: AppModel, p: OwnedPokemon, show: ContestShow, done: () -> Unit) {
    var at by remember(show.turns.size) { mutableStateOf(0) }
    val end by rememberUpdatedState(done)
    val turn = show.turns.last()
    LaunchedEffect(show.turns.size) {
        turn.acts.forEachIndexed { i, act ->
            at = i
            val sound = contestSound(act)
            if (sound != null) model.effect(sound) else if (!act.idle) if (act.who == 0) model.cry(p) else model.cry(show.rivals[act.who - 1].speciesId)
            delay(ACT_MILLIS)
        }
        end()
    }
    val act = turn.acts[at]
    val names = listOf(p.nickname) + show.rivals.map { it.nickname }
    val appealed = !act.idle && !act.nervous
    WorldHead("${showTitle(show)}, turn ${show.turns.size} of ${Contests.TURNS}")
    BoxWithConstraints(Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Skip", onClick = end)) {
        val px = maxWidth / SCREEN_WIDTH
        Box(Modifier.size(px * 148, px * 112).clip(PixelShape)) {
            SceneImage("contest-${show.kind.name.lowercase()}", Modifier.matchParentSize(), crisp = true)
            Box(Modifier.align(Alignment.BottomCenter).offset(y = px * 14).size(px * 96), contentAlignment = Alignment.Center) {
                val key = show.turns.size * 4 + at
                val action = if (appealed) SpriteAction.ATTACK else SpriteAction.IDLE
                if (act.who == 0) AnimatedSprite(p.shownForm.id, p.isShiny, p.nickname, size = px * 96, cosmetic = CosmeticForms.artKey(p), action = action, actionKey = key)
                else AnimatedSprite(Dex.defaultForm(show.rivals[act.who - 1].speciesId).id, false, names[act.who], size = px * 96, action = action, actionKey = key)
                if (appealed) Effect(ContestMoves.of(act.move).move.type, act.hearts, key)
            }
        }
        names.forEachIndexed { i, who ->
            val hearts = show.totals[i] - turn.hearts(i) + turn.hearts(i, at + 1)
            val waiting = turn.acts.drop(at + 1).firstOrNull { it.who == i }
            val stars = show.stands[i].stars - if (waiting?.star == true) 1 else 0
            Box(Modifier.offset(px * 148, px * (40 * i)).size(px * 92, px * 40).semantics(mergeDescendants = true) {}) {
                ContestArt(if (i == 0) "row-mine" else "row", Modifier.matchParentSize())
                Slot(act.jams.getOrElse(i) { 0 }, stars, Modifier.offset(px * 12, px * 16).size(px * 17, px * 16))
                Column(Modifier.fillMaxWidth().padding(horizontal = px * 5, vertical = px * 2)) {
                    Text((if (i == act.who) "▶ " else "") + who, style = MaterialTheme.typography.bodyMedium, color = Pixel.PickInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("♥ $hearts", Modifier.align(Alignment.End), style = MaterialTheme.typography.titleSmall, color = Pixel.PickInk)
                }
            }
        }
        Box(Modifier.padding(top = px * 112).width(px * 148).heightIn(min = px * 48), contentAlignment = Alignment.CenterStart) {
            ContestArt("message", Modifier.matchParentSize())
            Text(actWords(act, names), Modifier.padding(horizontal = px * 7, vertical = px * 6), style = MaterialTheme.typography.bodyMedium, color = Pixel.PickInk)
        }
    }
}

@Composable
private fun Slot(jam: Int, stars: Int, modifier: Modifier) {
    val words = if (jam > 0) "-$jam" else starWords(stars)
    if (words.isNotEmpty()) Box(modifier.semantics { contentDescription = if (jam > 0) "Jammed $jam" else "Stars $stars" }, contentAlignment = Alignment.Center) {
        Text(words, style = MaterialTheme.typography.bodyMedium, color = if (jam > 0) Pixel.GateTake else Pixel.GateTimes, maxLines = 1, softWrap = false)
    }
}

private fun starWords(stars: Int): String = if (stars > 1) "$stars★" else "★".repeat(stars)

@Composable
internal fun ContestArt(name: String, modifier: Modifier) {
    val image by produceState<ImageBitmap?>(null, name) { value = Res.readBytes("files/contest-fx/$name.png").decodeToImageBitmap() }
    image?.let { Image(it, null, modifier, contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.None) }
}

@Composable
private fun Stage(p: OwnedPokemon, show: ContestShow, combo: Boolean) {
    Box(Modifier.fillMaxWidth().height(272.dp).clip(PixelShape).border(1.dp, Pixel.Border, PixelShape)) {
        SceneImage("contest-${show.kind.name.lowercase()}", Modifier.matchParentSize(), crisp = true)
        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = Spacing.M), horizontalArrangement = Arrangement.SpaceEvenly) {
            show.rivals.forEachIndexed { n, rival ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                        AnimatedSprite(Dex.defaultForm(rival.speciesId).id, false, Dex.species(rival.speciesId).name, size = 96.dp)
                    }
                    Score(show, n + 1, rival.nickname)
                }
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).size(128.dp), contentAlignment = Alignment.Center) {
            AnimatedSprite(
                p.shownForm.id, p.isShiny, p.nickname, size = 128.dp, cosmetic = CosmeticForms.artKey(p),
            )
        }
        Score(show, 0, "You", if (combo) "Combo ready" else "", Modifier.align(Alignment.BottomStart).padding(Spacing.S))
    }
}

@Composable
private fun Score(show: ContestShow, i: Int, who: String, ready: String = "", modifier: Modifier = Modifier) {
    Column(modifier.background(Pixel.Panel.copy(alpha = 0.85f), PixelShape).padding(horizontal = Spacing.XS).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(listOf("♥ ${show.totals[i]}", starWords(show.stands[i].stars)).filter { it.isNotEmpty() }.joinToString("  "), style = MaterialTheme.typography.bodyMedium, color = if (i == 0) Module.WORLD.look.accent else Pixel.Ink)
        Text("${PLACES[show.order.indexOf(i)]} $who", style = MaterialTheme.typography.labelSmall, color = Pixel.Ink, textAlign = TextAlign.Center)
        if (ready.isNotEmpty()) Text(ready, style = MaterialTheme.typography.labelSmall, color = Pixel.Warning)
    }
}

private class EffectStrip(val width: Int, val height: Int, val times: List<Int>)

private var effectStrips: Map<String, EffectStrip>? = null

@Composable
private fun Effect(type: PokemonType, hearts: Int, key: Int) {
    val name = type.name.lowercase()
    val strip by produceState(effectStrips?.get(name), name) {
        val all = effectStrips ?: Res.readBytes("files/contest-fx/fx.tsv").decodeToString().lines().filter { it.isNotBlank() }.associate { line ->
            val c = line.split('\t')
            c[0] to EffectStrip(c[1].toInt(), c[2].toInt(), c[4].split(',').map { it.toInt() })
        }.also { effectStrips = it }
        value = all[name]
    }
    val image by produceState<ImageBitmap?>(null, name) { value = Res.readBytes("files/contest-fx/$name.png").decodeToImageBitmap() }
    var frame by remember(key) { mutableStateOf(0) }
    var rise by remember(key) { mutableStateOf(0f) }
    LaunchedEffect(key, strip) {
        val times = strip?.times ?: return@LaunchedEffect
        var spent = 0L
        while (spent < ACT_MILLIS) {
            val at = frame % times.size
            delay(times[at].toLong().coerceAtLeast(30))
            spent += times[at].coerceAtLeast(30)
            rise = (spent / ACT_MILLIS.toFloat()).coerceAtMost(1f)
            frame++
        }
    }
    val shown = image ?: return
    val s = strip ?: return
    Canvas(Modifier.size(96.dp)) {
        val scale = (min(size.width / s.width, size.height / s.height).toInt()).coerceIn(1, 4)
        drawImage(
            shown, srcOffset = IntOffset((frame % s.times.size) * s.width, 0), srcSize = IntSize(s.width, s.height),
            dstOffset = IntOffset(((size.width - s.width * scale) / 2).toInt(), ((size.height - s.height * scale) / 2).toInt()),
            dstSize = IntSize(s.width * scale, s.height * scale), filterQuality = FilterQuality.None,
        )
    }
    Text(
        (if (hearts > 0) "+" else "") + "$hearts ♥", Modifier.offset(y = (-16 - 32 * rise).dp).background(Pixel.Panel, PixelShape).padding(horizontal = Spacing.S),
        style = MaterialTheme.typography.titleSmall, color = Pixel.Ink,
    )
}

@Composable
private fun Show(model: AppModel, show: ContestShow, choose: (Int) -> Unit) {
    val p = model.data.player.pokemon.first { it.id == show.entrantId }
    WorldHead("${showTitle(show)}, turn ${show.turns.size + 1} of ${Contests.TURNS}")
    val moves = show.contestMoves()
    val next = moves.indices.map { Contests.forecast(show, it) }
    Stage(p, show, !show.resting && next.any { it.combo })
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Soft("Crowd ${show.crowd} of ${Contests.CROWD_MAX}")
        PixelBar(show.crowd / Contests.CROWD_MAX.toFloat(), color = Module.WORLD.look.accent)
    }
    if (show.resting) {
        Text(if (show.stands.first().finished) "${p.nickname} has made its last appeal." else "${p.nickname} is resting this turn.", style = MaterialTheme.typography.bodyLarge)
        PixelButton("Watch this turn", { choose(0) }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
        return
    }
    if (moves.isEmpty()) PixelButton("Struggle", { choose(0) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
    MoveKeys(moves.size) { i, modifier ->
        val move = moves[i]
        MoveKey(
            move.move.name, null, modifier, uses = "♥ ${next[i].hearts}", note = showNote(move, next[i]), lit = next[i].combo,
            harm = jamWords(next[i].jam), plate = { KindPlate(move.kind) },
        ) { choose(i) }
    }
}

@Composable
private fun Results(model: AppModel, p: OwnedPokemon, show: ContestShow, prize: ContestPrize?, again: () -> Unit, moves: () -> Unit, leave: () -> Unit) {
    var detail by remember(show) { mutableStateOf(false) }
    val totals = show.grand
    val order = totals.indices.sortedByDescending { totals[it] }
    LaunchedEffect(show) { model.effect(if (show.won) Sfx.MISSION_SUCCESS else Sfx.CONTEST_LOST) }
    WorldHead(if (show.won) "${p.nickname} won" else "${p.nickname} did not win")
    HallStage(show.kind, 216.dp) {
        AnimatedSprite(
            p.shownForm.id, p.isShiny, p.nickname, Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.M), size = 160.dp,
            action = if (show.won) SpriteAction.POSE else SpriteAction.HURT, actionKey = show.turns.size, cosmetic = CosmeticForms.artKey(p),
        )
        if (show.won) FxBurst("welcome", 1, 192.dp, Modifier.align(Alignment.Center), play = !model.stillMotion())
        if (show.won && !show.festival) RibbonIcon(ribbon(show.kind, show.rank + 1), "${Contests.RANKS[show.rank]} ribbon", Modifier.align(Alignment.TopEnd).padding(Spacing.S), size = 80.dp)
    }
    if (show.festival && show.won) Text(if (prize != null) "Season ${show.season}: ${prize.poke} Poké." else "Season ${show.season} is yours.", style = MaterialTheme.typography.bodyLarge)
    else if (prize != null) Text("${Contests.RANKS[show.rank]} ribbon and ${prize.poke} Poké" + if (prize.candy) ", and an Exp. Candy." else ".", style = MaterialTheme.typography.bodyLarge)
    PixelButton("Play again", again, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        order.forEachIndexed { place, i ->
            val rival = if (i == 0) null else show.rivals[i - 1]
            val name = rival?.nickname ?: p.nickname
            val face = if (place == 0) Emotion.JOYOUS else if (place == 1) Emotion.HAPPY else Emotion.SAD
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(PLACES[place], style = MaterialTheme.typography.titleSmall, color = if (i == 0) Module.WORLD.look.accent else Pixel.Ink)
                Portrait(rival?.let { Dex.defaultForm(it.speciesId).id } ?: p.shownForm.id, rival == null && p.isShiny, name, emotion = face, size = 72.dp, cosmetic = if (rival == null) CosmeticForms.artKey(p) else null)
                Text("♥ ${totals[i]}", style = MaterialTheme.typography.bodyLarge)
                Text(name, style = MaterialTheme.typography.labelSmall, color = Pixel.InkSoft, textAlign = TextAlign.Center)
                rival?.let { r -> Text(r.trainer, style = MaterialTheme.typography.labelSmall, color = Pixel.InkSoft, textAlign = TextAlign.Center) }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        WorldHead(if (show.festival) "Your last show" else "Your turns")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            show.turns.forEach { t ->
                val type = t.act(0)?.takeUnless { it.idle }?.let { ContestMoves.of(it.move).move.type } ?: PokemonType.NORMAL
                Column(Modifier.weight(1f).background(typeWash(type), PixelShape).padding(vertical = Spacing.S).semantics(mergeDescendants = true) { contentDescription = turnName(t) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("♥ ${t.hearts(0)}", style = MaterialTheme.typography.titleSmall, color = Pixel.PickInk)
                }
            }
        }
        PixelButton(if (detail) "Hide turns" else "Why these hearts", { detail = !detail }, color = Pixel.InkSoft, compact = true)
        if (detail) GroupBox {
            if (show.festival) FactRow("Earlier shows", value = "♥ ${show.banked.firstOrNull() ?: 0}")
            FactRow("Appeal round", value = "♥ ${show.appeals.first()}")
            show.turns.forEach { FactRow(turnName(it), turnNote(it), value = "♥ ${it.hearts(0)}") }
        }
    }
    if (!show.festival) PixelButton("Change moves", moves, Modifier.fillMaxWidth(), Pixel.InkSoft)
    PixelButton("Done", leave, Modifier.fillMaxWidth(), Pixel.InkSoft)
}

private fun turnName(turn: ContestTurn): String = turn.act(0)?.takeUnless { it.idle }?.let { moveName(it.move) } ?: "No appeal"

private fun turnNote(turn: ContestTurn): String {
    val act = turn.act(0) ?: return ""
    val jammed = turn.jammed(0)
    return listOfNotNull(
        if (act.nervous) "Too nervous" else null, if (act.combo) "Combo" else null, if (act.repeated) "Repeated" else null, if (act.star) "Adds a star" else null,
        if (act.burst) "Full crowd meter" else if (act.crowd > 0) "Crowd +1" else if (act.crowd < 0) "Crowd -1" else null, if (jammed > 0) "Jammed $jammed" else null,
    ).joinToString(". ")
}
