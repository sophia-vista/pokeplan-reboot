package app.pokeplan.ui.world

import app.pokeplan.ui.screens.stillMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.pokeplan.app.world.worldContestFinish
import app.pokeplan.app.world.worldContestStart
import app.pokeplan.app.world.worldCourse
import app.pokeplan.app.world.worldFeed
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.ContestKind
import app.pokeplan.world.ContestPrize
import app.pokeplan.world.ContestShow
import app.pokeplan.world.Contests
import app.pokeplan.world.Course
import app.pokeplan.world.CourseResult
import app.pokeplan.world.Pokeathlon
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

@Composable
internal fun WorldHead(text: String) = Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)

@Composable
private fun Soft(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)

@Composable
internal fun OwnedFace(p: OwnedPokemon) = Portrait(p.shownForm.id, p.isShiny, p.nickname, size = pagePortraitSize(), cosmetic = CosmeticForms.artKey(p))

@Composable
private fun Theirs(species: Int) = Portrait(Dex.defaultForm(species).id, false, Dex.species(species).name, size = pagePortraitSize())

private fun mascot(kind: ContestKind): Int = when (kind) {
    ContestKind.COOL -> 448
    ContestKind.BEAUTY -> 350
    ContestKind.CUTE -> 25
    ContestKind.SMART -> 65
    ContestKind.TOUGH -> 68
}

private fun candidates(model: AppModel) = model.data.player.pokemon.sortedByDescending { it.level }.take(20)

@Composable
internal fun WorldContestView(model: AppModel) {
    var kind by remember { mutableStateOf<ContestKind?>(null) }
    var entrant by remember { mutableStateOf<OwnedPokemon?>(null) }
    var show by remember { mutableStateOf<ContestShow?>(null) }
    var prize by remember { mutableStateOf<ContestPrize?>(null) }
    val open = kind
    val world = model.data.world
    if (open == null) {
        Column {
            WorldHead("Five contests")
            ContestKind.entries.forEach { k ->
                val best = Contests.rank(world, k)
                FactRow(k.label, if (best == 0) "No ribbon yet" else "Best ribbon: ${Contests.RANKS[best - 1]}", lead = { Theirs(mascot(k)) }, chevron = true, onClick = { kind = k })
            }
            Soft("You choose the move each turn. Every Pokémon earns its own ribbons.")
        }
        return
    }
    val p = entrant
    val playing = show
    if (p == null || playing == null) {
        UpTo { if (show != null) show = null else kind = null }
        Column {
            WorldHead("${open.label} contest")
            candidates(model).forEach { c ->
                val rank = Contests.rank(world, open, c.id).coerceAtMost(Contests.RANKS.lastIndex)
                val fits = c.activeMoves.count { it.type in open.types }
                FactRow(c.nickname, "${Contests.RANKS[rank]} rank, level ${c.level}, $fits ${if (fits == 1) "move suits" else "moves suit"}", lead = { OwnedFace(c) }, chevron = true, onClick = {
                    entrant = c
                    prize = null
                    show = model.store.worldContestStart(open, c.id)
                })
            }
        }
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
        OwnedFace(p)
        Column {
            Text(if (playing.over) "${p.nickname}, finished" else "${p.nickname}, turn ${playing.turns.size + 1} of ${Contests.TURNS}", style = MaterialTheme.typography.bodyLarge)
            Soft("${Contests.RANKS[playing.rank]} rank")
        }
    }
    val totals = playing.totals
    val order = totals.indices.sortedByDescending { totals[it] }
    Column {
        order.forEachIndexed { place, i ->
            val name = if (i == 0) p.nickname else Dex.species(playing.rivals[i - 1]).name
            FactRow(name, "♥ ${totals[i]}", value = if (playing.turns.isNotEmpty()) PLACES[place] else "")
        }
    }
    playing.turns.lastOrNull()?.let { t ->
        Soft("${t.move}: ${t.hearts.first()} ${if (t.hearts.first() == 1) "heart" else "hearts"}" + (if (t.combo) ", a combo" else "") + (if (t.jammed) ", jammed by a rival" else "") + ".")
    }
    if (playing.over) {
        val won = prize
        Text(
            when {
                won != null -> "${p.nickname} won the ${Contests.RANKS[playing.rank]} ribbon and ${won.poke} Poké" + if (won.candy) " and an Exp. Candy." else "."
                playing.won -> "${p.nickname} won."
                else -> "Not this time. Try another order of moves."
            },
            style = MaterialTheme.typography.bodyLarge,
        )
        PixelButton("Play again", { prize = null; show = model.store.worldContestStart(open, p.id) }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
        PixelButton("Done", { show = null }, Modifier.fillMaxWidth(), Pixel.InkSoft)
        return
    }
    WorldHead("Choose a move")
    fun choose(index: Int) {
        val next = Contests.play(playing, open, p, index)
        show = next
        model.effect(Sfx.CONFIRM)
        if (next.over) { prize = model.store.worldContestFinish(open, p.id, next); model.haptic() }
    }
    val moves = p.activeMoves
    if (moves.isEmpty()) PixelButton("Struggle", { choose(0) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
    moves.forEachIndexed { i, move ->
        val hint = when {
            Contests.repeats(playing, move) -> "used last turn, 2 fewer"
            Contests.combo(playing, open, move) -> "combo +1"
            Contests.steady(move) -> "safe from a jam"
            Contests.fits(open, move) -> "suits the contest"
            else -> ""
        }
        val good = Contests.combo(playing, open, move) && !Contests.repeats(playing, move)
        PixelButton(if (hint.isEmpty()) move.name else "${move.name}, $hint", { choose(i) }, Modifier.fillMaxWidth(), if (good) Module.WORLD.look.accent else Pixel.InkSoft, main = good)
    }
}

private val courseHosts = mapOf(Course.SPEED to 135, Course.POWER to 68, Course.SKILL to 215, Course.STAMINA to 242, Course.JUMP to 187)

@Composable
internal fun WorldAthlonView(model: AppModel) {
    var course by remember { mutableStateOf<Course?>(null) }
    val picked = remember { mutableStateListOf<String>() }
    val fed = remember { mutableStateListOf<String>() }
    var playing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Pair<CourseResult, Int>?>(null) }
    val open = course
    val world = model.data.world
    if (open == null) {
        Column {
            WorldHead("Five courses")
            Course.entries.forEach { c ->
                val best = Pokeathlon.best(world, c)
                FactRow("${c.label} course", "${c.event}. " + if (best == 0) "No medal yet" else "Best: ${Pokeathlon.MEDALS[best - 1]}", lead = { Theirs(courseHosts.getValue(c)) }, chevron = true, onClick = { course = c; result = null })
            }
        }
        return
    }
    val team = picked.mapNotNull { id -> model.data.player.pokemon.firstOrNull { it.id == id } }
    val done = result
    if (done != null) {
        CourseResults(open, team, done, again = { result = null; fed.clear() }, leave = { result = null; fed.clear(); course = null })
        return
    }
    fun finish(performance: Double) {
        playing = false
        result = model.store.worldCourse(open, picked.toList(), performance, fed.toSet())
        model.confirmFeel(Sfx.CONFIRM)
    }
    if (playing && team.size == Pokeathlon.ENTRANTS) {
        WorldHead(open.event)
        Soft(open.help)
        CourseGame(open, team, team.map { Pokeathlon.stars(open, it, it.id in fed) }, !model.stillMotion(), ::finish)
        PixelButton("Let them do it", { finish(Pokeathlon.ON_THEIR_OWN) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
        return
    }
    UpTo { course = null }
    WorldHead("${open.event}, pick ${Pokeathlon.ENTRANTS}")
    Soft("Performance comes from ${open.stat} and level. A berry adds one star for this course.")
    Column {
        (team + candidates(model).filterNot { it.id in picked }).forEach { p ->
            val on = p.id in picked
            val stars = "★".repeat(Pokeathlon.stars(open, p, p.id in fed))
            FactRow(p.nickname, stars + if (p.id in fed) " fed" else "", lead = { OwnedFace(p) }, value = if (on) "Picked" else "", onClick = {
                if (on) picked.remove(p.id) else if (picked.size < Pokeathlon.ENTRANTS) picked.add(p.id)
            })
            if (on && p.id !in fed && model.data.player.inventory.counts.any { it.key.startsWith("berry-") && it.value > 0 }) {
                PixelButton("Feed ${p.nickname} a berry", { if (model.store.worldFeed()) fed.add(p.id) }, color = Pixel.InkSoft, compact = true)
            }
        }
    }
    PixelButton("Start", { playing = true }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, enabled = picked.size == Pokeathlon.ENTRANTS, main = true)
    PixelButton("Let them do it", { finish(Pokeathlon.ON_THEIR_OWN) }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = picked.size == Pokeathlon.ENTRANTS)
}

private val PLACES = listOf("1st", "2nd", "3rd", "4th")

@Composable
private fun CourseResults(course: Course, team: List<OwnedPokemon>, done: Pair<CourseResult, Int>, again: () -> Unit, leave: () -> Unit) {
    val (result, prize) = done
    WorldHead("Results")
    val names = remember(result) { Pokeathlon.rivalNames(result.total.toLong()) }
    val rows = (listOf("Your team" to result.total) + names.zip(result.rivals)).sortedByDescending { it.second }
    Column {
        rows.forEachIndexed { i, (name, score) -> FactRow(name, if (name == "Your team") team.joinToString { it.nickname } else "", value = "${PLACES[i]}, $score points") }
    }
    if (prize > 0) Text("New team medal on the ${course.label} course, $prize Poké.", style = MaterialTheme.typography.bodyLarge)
    WorldHead("Medals")
    Column {
        team.forEachIndexed { i, p ->
            val medal = result.medals.getOrElse(i) { 0 }
            FactRow(p.nickname, if (medal == 0) "No medal, ${result.scores[i]} points" else "${Pokeathlon.MEDALS[medal - 1]}, ${result.scores[i]} points", lead = { OwnedFace(p) })
        }
    }
    PixelButton("Play again", again, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
    PixelButton("Choose a course", leave, Modifier.fillMaxWidth(), Pixel.InkSoft)
}

@Composable
private fun CourseGame(course: Course, team: List<OwnedPokemon>, stars: List<Int>, moving: Boolean, finish: (Double) -> Unit) {
    when (course) {
        Course.SPEED -> HurdleDash(team.first(), stars.first(), moving, finish)
        Course.POWER -> BlockSmash(team, stars, finish)
        Course.SKILL -> SnowThrow(team.first(), stars.first(), moving, finish)
        Course.STAMINA -> RelayRun(team, stars, finish)
        Course.JUMP -> LampJump(team.first(), stars.first(), finish)
    }
}

@Composable
private fun ticker(): Float {
    var seconds by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        var start = 0L
        while (true) withFrameNanos { now -> if (start == 0L) start = now; seconds = (now - start) / 1_000_000_000f }
    }
    return seconds
}

@Composable
private fun Runner(p: OwnedPokemon, moving: Boolean, size: Int = 56) =
    AnimatedSprite(p.shownForm.id, p.isShiny, p.nickname, size = size.dp, animate = moving, mirror = true, cosmetic = CosmeticForms.artKey(p))

private const val HURDLES = 8
private val RIVAL_RUNNERS = listOf(128, 85, 53)
private const val STRIDE = 1.6f

@Composable
private fun HurdleDash(p: OwnedPokemon, stars: Int, moving: Boolean, finish: (Double) -> Unit) {
    val now = ticker()
    val window = 0.12f + 0.03f * stars
    val cleared = remember { mutableStateListOf<Int>() }
    val hurdle = (now / STRIDE).toInt()
    val at = now / STRIDE - hurdle
    val done by rememberUpdatedState(finish)
    LaunchedEffect(hurdle >= HURDLES) { if (hurdle >= HURDLES) done(cleared.size / HURDLES.toDouble()) }
    Soft("Hurdle ${minOf(hurdle + 1, HURDLES)} of $HURDLES, ${cleared.size} cleared")
    BoxWithConstraints(Modifier.fillMaxWidth().height(64.dp).background(Pixel.Shade)) {
        val track = maxWidth
        Box(Modifier.align(Alignment.BottomStart).offset(x = track * 0.2f).width(track * window).height(6.dp).background(Pixel.Green))
        Box(Modifier.align(Alignment.BottomStart).offset(x = track * (0.2f + (1f - at))).width(8.dp).height(28.dp).background(Pixel.Ink))
        Box(Modifier.align(Alignment.BottomStart).offset(y = if (hurdle in cleared && at > 0.6f) (-12).dp else 0.dp)) { Runner(p, moving) }
    }
    RIVAL_RUNNERS.forEachIndexed { lane, species ->
        BoxWithConstraints(Modifier.fillMaxWidth().height(56.dp)) {
            val track = maxWidth
            Box(Modifier.align(Alignment.BottomStart).offset(x = track * (0.2f + (1f - at))).width(8.dp).height(24.dp).background(Pixel.InkSoft))
            val pace = 0.04f + 0.03f * lane + 0.05f * (now / (STRIDE * HURDLES)).coerceAtMost(1f) * lane
            Box(Modifier.align(Alignment.BottomStart).offset(x = track * pace, y = if (at > 0.7f) (-8).dp else 0.dp)) {
                AnimatedSprite(Dex.defaultForm(species).id, false, Dex.species(species).name, size = 56.dp, animate = moving, mirror = true)
            }
        }
    }
    PixelButton("Jump", {
        val gap = 1f - at
        if (gap <= window && hurdle !in cleared && hurdle < HURDLES) cleared.add(hurdle)
    }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
}

private const val SMASH_SECONDS = 10f

@Composable
private fun Swap(team: List<OwnedPokemon>, energy: List<Float>, active: Int, pick: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
        team.forEachIndexed { i, p ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Box(Modifier.border(if (i == active) 3.dp else Sizes.Line, if (i == active) Module.WORLD.look.accent else Pixel.Border).pointerInput(i) { detectTapGestures { pick(i) } }) { OwnedFace(p) }
                PixelBar(energy[i], Modifier.width(pagePortraitSize()), if (energy[i] > 0.25f) Pixel.Green else Pixel.Red)
            }
        }
    }
}

@Composable
private fun BlockSmash(team: List<OwnedPokemon>, stars: List<Int>, finish: (Double) -> Unit) {
    val now = ticker()
    var active by remember { mutableStateOf(0) }
    var broken by remember { mutableStateOf(0f) }
    val energy = remember { mutableStateListOf(1f, 1f, 1f) }
    val over = now >= SMASH_SECONDS
    val done by rememberUpdatedState(finish)
    LaunchedEffect(over) { if (over) done(broken / 40.0) }
    Soft("${(SMASH_SECONDS - now).toInt().coerceAtLeast(0)} seconds left, ${broken.toInt()} blocks")
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        repeat(6 - broken.toInt() % 6) { Box(Modifier.width(160.dp).height(20.dp).background(Pixel.Tone).border(2.dp, Pixel.Ink)) }
        Runner(team[active], false, 72)
    }
    PixelButton("Smash", {
        if (!over) {
            broken += if (energy[active] > 0f) 0.8f + 0.1f * stars[active] else 0.3f
            energy[active] = (energy[active] - 0.07f).coerceAtLeast(0f)
        }
    }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
    Swap(team, energy, active) { active = it }
}

private const val RELAY_SECONDS = 12f

@Composable
private fun RelayRun(team: List<OwnedPokemon>, stars: List<Int>, finish: (Double) -> Unit) {
    val now = ticker()
    var active by remember { mutableStateOf(0) }
    var run by remember { mutableStateOf(0f) }
    var last by remember { mutableStateOf(0f) }
    val energy = remember { mutableStateListOf(1f, 1f, 1f) }
    val over = now >= RELAY_SECONDS
    val done by rememberUpdatedState(finish)
    LaunchedEffect(now) {
        val step = (now - last).coerceAtMost(0.1f)
        last = now
        if (!over) {
            run += step * if (energy[active] > 0f) 1f else 0.3f
            energy.indices.forEach { i ->
                energy[i] = (energy[i] + if (i == active) -step / (2.5f + 0.5f * stars[i]) else step / 8f).coerceIn(0f, 1f)
            }
        }
    }
    LaunchedEffect(over) { if (over) done((run / RELAY_SECONDS - 0.3f) / 0.7) }
    Soft("${(RELAY_SECONDS - now).toInt().coerceAtLeast(0)} seconds left, lap ${1 + (run / 3f).toInt()}")
    BoxWithConstraints(Modifier.fillMaxWidth().height(96.dp).background(Pixel.Shade)) {
        Box(Modifier.align(Alignment.BottomStart).offset(x = (maxWidth - 56.dp) * (run % 3f / 3f))) { Runner(team[active], true) }
    }
    Swap(team, energy, active) { active = it }
}

private const val SNOWBALLS = 8
private val TARGETS = listOf(225, 361)

@Composable
private fun SnowThrow(p: OwnedPokemon, stars: Int, moving: Boolean, finish: (Double) -> Unit) {
    val now = ticker()
    var thrown by remember { mutableStateOf(0) }
    var points by remember { mutableStateOf(0.0) }
    var says by remember { mutableStateOf("Tap a target.") }
    val done by rememberUpdatedState(finish)
    val reach = 0.08f + 0.025f * stars
    val targets = listOf(0.5f + 0.38f * sin(now * 1.7f), 0.5f + 0.38f * sin(now * 1.1f + 2f))
    val where by rememberUpdatedState(targets)
    Soft("${SNOWBALLS - thrown} snowballs left. $says")
    BoxWithConstraints(Modifier.fillMaxWidth().height(200.dp).background(Pixel.Shade).pointerInput(reach) {
        detectTapGestures { spot ->
            if (thrown >= SNOWBALLS) return@detectTapGestures
            val x = spot.x / size.width
            val y = spot.y / size.height
            val miss = where.withIndex().minOf { (i, t) -> abs(x - t) + abs(y - (0.2f + 0.3f * i)) * 0.5f }
            val hit = if (miss <= reach / 2) 1.0 else if (miss <= reach * 1.5f) 0.6 else 0.0
            points += hit
            says = if (hit == 1.0) "A clean hit." else if (hit > 0) "Clipped it." else "Missed."
            thrown++
            if (thrown == SNOWBALLS) done(points / SNOWBALLS)
        }
    }) {
        targets.forEachIndexed { i, x ->
            val species = TARGETS[i]
            Box(Modifier.offset(x = maxWidth * x - 32.dp, y = maxHeight * (0.2f + 0.3f * i) - 32.dp)) {
                AnimatedSprite(Dex.defaultForm(species).id, false, Dex.species(species).name, size = 64.dp, animate = moving)
            }
        }
        Box(Modifier.align(Alignment.Center)) { ItemIcon("snowball", size = 32.dp) }
        Box(Modifier.align(Alignment.BottomCenter)) { Runner(p, moving, 72) }
    }
}

private const val LAMPS = 6

@Composable
private fun LampJump(p: OwnedPokemon, stars: Int, finish: (Double) -> Unit) {
    val now = ticker()
    var round by remember { mutableStateOf(0) }
    var points by remember { mutableStateOf(0.0) }
    var from by remember { mutableStateOf(1.2f) }
    var says by remember { mutableStateOf("Wait for the lamp.") }
    val done by rememberUpdatedState(finish)
    val lit = now >= from
    val quick = 0.35f + 0.05f * stars
    fun next(gain: Double, line: String) {
        points += gain
        says = line
        round++
        from = now + 0.8f + Random.nextFloat() * 1.6f
        if (round == LAMPS) done(points / LAMPS)
    }
    LaunchedEffect(round, lit && now - from > 1.5f) { if (round < LAMPS && lit && now - from > 1.5f) next(0.0, "Too slow.") }
    Soft("Lamp ${minOf(round + 1, LAMPS)} of $LAMPS. $says")
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Box(Modifier.size(48.dp).background(if (lit) Pixel.Green else Pixel.Shade).border(3.dp, Pixel.Ink))
        Text(if (lit) "Now" else "Wait", style = MaterialTheme.typography.titleSmall)
        Runner(p, false, 72)
    }
    PixelButton("Jump", {
        if (round < LAMPS) {
            if (!lit) next(0.0, "Too early.")
            else if (now - from <= quick) next(1.0, "Perfect jump.")
            else if (now - from <= quick + 0.35f) next(0.6, "A good jump.")
            else next(0.2, "A late jump.")
        }
    }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
}
