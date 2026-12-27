package app.pokeplan.ui.world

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
import app.pokeplan.core.dex.MoveInfo
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.Moveset
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.RibbonIcon
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.TypePlate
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
import app.pokeplan.world.ContestEffect
import app.pokeplan.world.ContestShow
import app.pokeplan.world.Contests
import app.pokeplan.world.RivalHabit

private const val ACT_MILLIS = 900L
private const val SCREEN_WIDTH = 240f

private fun showTitle(show: ContestShow) =
    if (show.festival) "Show ${show.stage + 1}, ${show.kind.label}" else "${Contests.RANKS[show.rank]} ${show.kind.label}"


@Composable
private fun Soft(text: String, color: androidx.compose.ui.graphics.Color = Pixel.InkSoft) = Text(text, style = MaterialTheme.typography.bodyMedium, color = color)

@Composable
private fun Types(types: Set<PokemonType>) = PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
    types.forEach { TypePlate(it, width = 56.dp) }
}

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
    val saved = model.data.world.contest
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
        model.effect(Sfx.CONFIRM)
    }
    fun festival(p: OwnedPokemon) {
        finished = null
        acting = null
        page = null
        playing = model.store.worldContestFestival(p.id) != null
        model.effect(Sfx.CONFIRM)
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
                model.effect(Sfx.CONFIRM)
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
    val saved = world.contest
    val waiting = model.data.player.pokemon.firstOrNull { it.id == saved?.entrantId }
    if (saved != null && waiting != null) Column {
        WorldHead("Your show")
        FactRow("${waiting.nickname}, ${if (saved.festival) "Grand Festival" else saved.kind.label}", (if (saved.festival) "Show ${saved.stage + 1}, turn " else "Turn ") + "${saved.turns.size + 1} of ${Contests.TURNS}", lead = { OwnedFace(waiting) }, chevron = true, onClick = resume)
        PixelButton("Give up the show", { model.store.worldContestQuit() }, color = Pixel.InkSoft, compact = true)
    }
    ContestKind.entries.forEach { k ->
        val best = Contests.rank(world, k)
        HallCard(
            k, "${k.label} contest", if (best == 0) "No ribbon yet" else "Best ribbon: ${Contests.RANKS[best - 1]}", { open(k) },
            badge = { if (best > 0) RibbonIcon(ribbon(k, best), null, size = 56.dp) }, below = { Types(k.types) },
        )
    }
    FestivalRows(model, pages)
}

@Composable
private fun Entrants(model: AppModel, kind: ContestKind, pick: (String) -> Unit) {
    val world = model.data.world
    val all = model.data.player.pokemon
    val suits = remember(all, world.contestSets, kind) { all.associate { it.id to Contests.suits(world, kind, it) } }
    val fit = PickSort("Best fit", compareByDescending<OwnedPokemon> { suits[it.id] ?: 0 }.thenByDescending { it.level })
    WorldHead("${kind.label} contest")
    Types(kind.types)
    @Composable
    fun row(p: OwnedPokemon) {
        val rank = Contests.rank(world, kind, p.id)
        val count = suits[p.id] ?: 0
        FactRow(
            p.nickname, "Level ${p.level}, $count ${if (count == 1) "move suits" else "moves suit"}", lead = { OwnedFace(p) },
            trail = { if (rank > 0) RibbonIcon(ribbon(kind, rank), "${Contests.RANKS[rank - 1]} ribbon") }, chevron = true, onClick = { pick(p.id) },
        )
    }
    all.firstOrNull { it.id == world.contestLast[kind.name] }?.let {
        Column {
            Soft("Last time")
            row(it)
        }
    }
    WorldPokemonPicker(all, listOf(fit, byLevel, byName)) { row(it) }
}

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
    Types(kind.types)
    if (!choosing) {
        ConditionRow(model, kind, p) { blending = true }
        moves.forEach { MoveCard(it, listOfNotNull(if (Contests.fits(kind, it)) "Suits" else null, Contests.effect(it)?.label)) }
        if (moves.isEmpty()) Soft("No moves yet, so it will Struggle.")
        if (start != null) {
            if (world.contest != null) Soft("Starting ends your saved show.")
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
    remember(p.id, p.level, kind) { Moveset.learnable(p).sortedWith(compareByDescending<MoveInfo> { it.identifier in chosen }.thenByDescending { Contests.fits(kind, it) }) }.forEach { m ->
        val on = m.identifier in chosen
        MoveCard(m, listOfNotNull(if (on) "Chosen" else null, if (Contests.fits(kind, m)) "Suits" else null) + effectLines(m), marked = on) {
            val next = if (on) chosen - m.identifier else if (chosen.size < Moveset.MAX) chosen + m.identifier else chosen
            if (next.isNotEmpty() && next != chosen) save(next)
        }
    }
}

private fun effectLines(m: MoveInfo): List<String> = listOfNotNull(Contests.effect(m)?.let { "${it.label}: ${it.help.lowercase()}" })

@Composable
private fun MoveCard(m: MoveInfo, notes: List<String>, hearts: Int? = null, marked: Boolean = false, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().background(typeWash(m.type), PixelShape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) {}
            .heightIn(min = Spacing.Target).padding(horizontal = Spacing.M, vertical = Spacing.S),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        TypePlate(m.type, width = 64.dp)
        Column(Modifier.weight(1f)) {
            Text(m.name, style = MaterialTheme.typography.bodyLarge, color = Pixel.PickInk)
            if (notes.isNotEmpty()) Text(notes.joinToString(". "), style = MaterialTheme.typography.bodyMedium, color = Pixel.PickInk)
        }
        if (hearts != null) Text("♥ $hearts", style = MaterialTheme.typography.titleSmall, color = Pixel.PickInk)
        if (marked) app.pokeplan.ui.Glyph("check", Pixel.PickInk, size = 20.dp)
    }
}

@Composable
private fun Performance(model: AppModel, p: OwnedPokemon, show: ContestShow, done: () -> Unit) {
    var act by remember(show.turns.size) { mutableStateOf(0) }
    val end by rememberUpdatedState(done)
    LaunchedEffect(show.turns.size) {
        for (i in 0..show.rivals.size) {
            act = i
            val turn = show.turns.last()
            if (i == 0) {
                model.cry(p)
                model.effect(if (turn.jammed) Sfx.DAMAGE else if (turn.burst) Sfx.SURPRISE else if (turn.combo) Sfx.RANK_UP else Sfx.CONFIRM)
            } else model.cry(show.rivals[i - 1])
            delay(ACT_MILLIS)
        }
        end()
    }
    val turn = show.turns.last()
    val name = if (act == 0) p.nickname else Dex.species(show.rivals[act - 1]).name
    val message = when {
        act > 0 -> "$name appealed!"
        turn.jammed -> "$name was jammed using ${turn.move}!"
        turn.burst -> "$name used ${turn.move}. The crowd goes wild!"
        turn.combo -> "$name used ${turn.move}. A combo!"
        else -> "$name appealed with ${turn.move}!"
    }
    WorldHead("${showTitle(show)}, turn ${show.turns.size} of ${Contests.TURNS}")
    BoxWithConstraints(Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Skip", onClick = end)) {
        val px = maxWidth / SCREEN_WIDTH
        Box(Modifier.size(px * 148, px * 112).clip(PixelShape)) {
            SceneImage("contest-${show.kind.name.lowercase()}", Modifier.matchParentSize(), scale = 2, drop = 48)
            Box(Modifier.align(Alignment.BottomCenter).offset(y = px * 14).size(px * 96), contentAlignment = Alignment.Center) {
                if (act == 0) {
                    AnimatedSprite(
                        p.shownForm.id, p.isShiny, p.nickname, size = px * 96, cosmetic = CosmeticForms.artKey(p),
                        action = if (turn.jammed) SpriteAction.HURT else SpriteAction.ATTACK, actionKey = show.turns.size,
                    )
                    Effect(show.moveInfos().firstOrNull { it.name == turn.move }?.type ?: PokemonType.NORMAL, turn.hearts.first(), show.turns.size * 4)
                } else {
                    val species = show.rivals[act - 1]
                    AnimatedSprite(Dex.defaultForm(species).id, false, name, size = px * 96, action = SpriteAction.ATTACK, actionKey = show.turns.size * 4 + act)
                    Effect(Dex.defaultForm(species).types.first(), turn.hearts[act], show.turns.size * 4 + act)
                }
            }
        }
        (0..show.rivals.size).forEach { i ->
            val who = if (i == 0) p.nickname else Dex.species(show.rivals[i - 1]).name
            val hearts = show.totals[i] - if (i >= act) turn.hearts[i] else 0
            Box(Modifier.offset(px * 148, px * (40 * i)).size(px * 92, px * 40).semantics(mergeDescendants = true) {}) {
                ContestArt(if (i == 0) "row-mine" else "row", Modifier.matchParentSize())
                Column(Modifier.fillMaxWidth().padding(horizontal = px * 5, vertical = px * 2)) {
                    Text((if (i == act) "▶ " else "") + who, style = MaterialTheme.typography.bodyMedium, color = Pixel.PickInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("♥ $hearts", Modifier.align(Alignment.End), style = MaterialTheme.typography.titleSmall, color = Pixel.PickInk)
                }
            }
        }
        Box(Modifier.padding(top = px * 112).width(px * 148).heightIn(min = px * 48), contentAlignment = Alignment.CenterStart) {
            ContestArt("message", Modifier.matchParentSize())
            Text(message, Modifier.padding(horizontal = px * 7, vertical = px * 6), style = MaterialTheme.typography.bodyMedium, color = Pixel.PickInk)
        }
    }
}

@Composable
internal fun ContestArt(name: String, modifier: Modifier) {
    val image by produceState<ImageBitmap?>(null, name) { value = Res.readBytes("files/contest-fx/$name.png").decodeToImageBitmap() }
    image?.let { Image(it, null, modifier, contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.None) }
}

@Composable
private fun Stage(model: AppModel, p: OwnedPokemon, show: ContestShow) {
    val met = model.data.world.rivalsMet
    Box(Modifier.fillMaxWidth().height(272.dp).clip(PixelShape).border(1.dp, Pixel.Border, PixelShape)) {
        SceneImage("contest-${show.kind.name.lowercase()}", Modifier.matchParentSize(), crisp = true)
        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = Spacing.M), horizontalArrangement = Arrangement.SpaceEvenly) {
            show.rivals.forEachIndexed { n, species ->
                val i = n + 1
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                    AnimatedSprite(
                        Dex.defaultForm(species).id, false, Dex.species(species).name, size = 96.dp,
                    )
                }
                Score(if (species in met) show.habits(species).joinToString("\n") { it.label } else Dex.species(species).name, show.totals[i])
                }
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).size(128.dp), contentAlignment = Alignment.Center) {
            AnimatedSprite(
                p.shownForm.id, p.isShiny, p.nickname, size = 128.dp, cosmetic = CosmeticForms.artKey(p),
            )
        }
        Score("You", show.totals[0], mine = true, modifier = Modifier.align(Alignment.BottomStart).padding(Spacing.S))
    }
}

@Composable
private fun Score(who: String, hearts: Int, mine: Boolean = false, modifier: Modifier = Modifier) {
    Column(modifier.background(Pixel.Panel.copy(alpha = 0.85f), PixelShape).padding(horizontal = Spacing.XS).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("♥ $hearts", style = MaterialTheme.typography.bodyMedium, color = if (mine) Module.WORLD.look.accent else Pixel.Ink)
        Text(who, style = MaterialTheme.typography.labelSmall, color = Pixel.Ink, textAlign = TextAlign.Center)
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
        "+$hearts ♥", Modifier.offset(y = (-16 - 32 * rise).dp).background(Pixel.Panel, PixelShape).padding(horizontal = Spacing.S),
        style = MaterialTheme.typography.titleSmall, color = Pixel.Ink,
    )
}

@Composable
private fun Show(model: AppModel, show: ContestShow, choose: (Int) -> Unit) {
    val p = model.data.player.pokemon.first { it.id == show.entrantId }
    WorldHead("${showTitle(show)}, turn ${show.turns.size + 1} of ${Contests.TURNS}")
    Stage(model, p, show)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Soft("Crowd ${show.crowd} of ${Contests.CROWD_MAX}")
        PixelBar(show.crowd / Contests.CROWD_MAX.toFloat(), color = Module.WORLD.look.accent)
    }
    show.jammer?.takeIf { show.jamComing }?.let { jammer ->
        Text("${Dex.species(jammer).name} will interrupt. Use a Steady move.", style = MaterialTheme.typography.bodyLarge, color = Pixel.Red)
    }
    val moves = show.moveInfos()
    if (moves.isEmpty()) PixelButton("Struggle", { choose(0) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
    moves.forEachIndexed { i, move ->
        val next = Contests.forecast(show, p, i)
        val notes = listOfNotNull(
            if (next.burst) "Fills the crowd meter" else null,
            if (next.combo) "Combo" else if (next.fitting) "Suits" else null,
            if (next.repeated) "Used last turn" else null,
            if (next.jammed) "Will be jammed" else null,
            next.effect?.label,
        )
        MoveCard(move, notes, hearts = next.hearts) { choose(i) }
    }
}

@Composable
private fun Results(model: AppModel, p: OwnedPokemon, show: ContestShow, prize: ContestPrize?, again: () -> Unit, moves: () -> Unit, leave: () -> Unit) {
    var detail by remember(show) { mutableStateOf(false) }
    val totals = show.grand
    val order = totals.indices.sortedByDescending { totals[it] }
    LaunchedEffect(show) {
        model.effect(if (show.won) Sfx.MISSION_SUCCESS else Sfx.SAD)
        if (show.won) model.cry(p)
    }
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
            val name = if (rival == null) p.nickname else Dex.species(rival).name
            val face = if (place == 0) Emotion.JOYOUS else if (place == 1) Emotion.HAPPY else Emotion.SAD
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(PLACES[place], style = MaterialTheme.typography.titleSmall, color = if (i == 0) Module.WORLD.look.accent else Pixel.Ink)
                Portrait(rival?.let { Dex.defaultForm(it).id } ?: p.shownForm.id, rival == null && p.isShiny, name, emotion = face, size = 72.dp, cosmetic = if (rival == null) CosmeticForms.artKey(p) else null)
                Text("♥ ${totals[i]}", style = MaterialTheme.typography.bodyLarge)
                Text(name, style = MaterialTheme.typography.labelSmall, color = Pixel.InkSoft, textAlign = TextAlign.Center)
                rival?.let { r -> Text(show.habits(r).joinToString("\n") { it.label }, style = MaterialTheme.typography.labelSmall, color = Pixel.InkSoft, textAlign = TextAlign.Center) }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        WorldHead(if (show.festival) "Your last show" else "Your turns")
        val infos = show.moveInfos()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            show.turns.forEach { t ->
                val type = infos.firstOrNull { it.name == t.move }?.type ?: PokemonType.NORMAL
                Column(Modifier.weight(1f).background(typeWash(type), PixelShape).padding(vertical = Spacing.S).semantics(mergeDescendants = true) { contentDescription = t.move }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("♥ ${t.hearts.first()}", style = MaterialTheme.typography.titleSmall, color = Pixel.PickInk)
                }
            }
        }
        PixelButton(if (detail) "Hide turns" else "Why these hearts", { detail = !detail }, color = Pixel.InkSoft, compact = true)
        if (detail) Column {
            if (show.festival) FactRow("Earlier shows", value = "♥ ${show.banked.firstOrNull() ?: 0}")
            FactRow("Appeal round", value = "♥ ${show.appeal}")
            show.turns.forEachIndexed { n, t ->
                val notes = listOfNotNull(
                    if (t.burst) "Crowd burst" else null, if (t.combo) "Combo" else if (t.fitting) "Suited" else "Did not suit",
                    if (t.jammed) "Jammed" else null, t.effect?.label,
                    if (show.turns.getOrNull(n - 1)?.move == t.move) "Repeated, 2 fewer" else null,
                    if (show.turns.getOrNull(n - 1)?.effect == ContestEffect.SHOWSTOPPER) "Tired, 1 fewer" else null,
                )
                FactRow(t.move, notes.joinToString(". "), value = "♥ ${t.hearts.first()}")
            }
        }
    }
    if (!show.festival) PixelButton("Change moves", moves, Modifier.fillMaxWidth(), Pixel.InkSoft)
    PixelButton("Done", leave, Modifier.fillMaxWidth(), Pixel.InkSoft)
}
