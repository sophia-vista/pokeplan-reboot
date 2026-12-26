package app.pokeplan.ui.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.pokeplan.app.world.athlonHeat
import app.pokeplan.app.world.athlonLeave
import app.pokeplan.app.world.athlonStart
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.actionAnimation
import app.pokeplan.ui.animations
import app.pokeplan.ui.decodeAsset
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.sheet
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.AthlonEvent
import app.pokeplan.world.AthlonFinish
import app.pokeplan.world.AthlonGame
import app.pokeplan.world.AthlonRun
import app.pokeplan.world.Course
import app.pokeplan.world.HurdleGame
import app.pokeplan.world.LampGame
import app.pokeplan.world.Pokeathlon
import app.pokeplan.world.RelayGame
import app.pokeplan.world.SmashGame
import app.pokeplan.world.SnowGame
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

private val courseHosts = mapOf(Course.SPEED to 78, Course.POWER to 68, Course.SKILL to 215, Course.STAMINA to 242, Course.JUMP to 187)
private val courtNames = mapOf(
    AthlonEvent.HURDLE_DASH to "hurdle", AthlonEvent.RELAY_RUN to "relay", AthlonEvent.BLOCK_SMASH to "smash",
    AthlonEvent.SNOW_THROW to "snow", AthlonEvent.LAMP_JUMP to "lamp",
)
private val PRACTICE = courtNames.keys.toList()
private const val SHOWN = 20
private const val LARGE_TEXT = 1.3f
private const val HOP = 0.4

private sealed interface Athlon {
    data object Courses : Athlon
    data class Pick(val course: Course) : Athlon
    data object Festival : Athlon
    data object Records : Athlon
    data class Practice(val event: AthlonEvent?) : Athlon
    data class Over(val course: Course, val entrants: List<String>, val finish: AthlonFinish) : Athlon
}

private fun medalName(level: Int): String = if (level == 0) "No medal yet" else Pokeathlon.MEDALS[level - 1]

private fun eventNames(events: List<AthlonEvent>): String = events.joinToString { it.label }

@Composable
internal fun WorldAthlonView(model: AppModel) {
    var page by remember { mutableStateOf<Athlon>(if (model.data.world.athlon != null) Athlon.Festival else Athlon.Courses) }
    when (val at = page) {
        Athlon.Courses -> CourseList(model, { page = it })
        is Athlon.Pick -> TeamPick(model, at.course, { page = it })
        Athlon.Festival -> Festival(model, { page = it })
        Athlon.Records -> {
            UpTo { page = Athlon.Courses }
            Records(model)
        }
        is Athlon.Practice -> Practice(model, at.event, { page = it })
        is Athlon.Over -> Results(model, at, { page = it })
    }
}

@Composable
private fun CourseList(model: AppModel, go: (Athlon) -> Unit) {
    val world = model.data.world
    val run = world.athlon
    val large = LocalDensity.current.fontScale >= LARGE_TEXT
    var givingUp by remember { mutableStateOf(false) }
    if (run != null) {
        Column {
            WorldHead("Waiting for you")
            FactRow("${run.course.label} festival", "Event ${run.heats.size + 1} of ${run.events.size}: ${run.next?.label.orEmpty()}", lead = { Theirs(courseHosts.getValue(run.course)) }, chevron = true, onClick = { go(Athlon.Festival) })
        }
        if (givingUp) Confirm("Give up? Berries fed are lost.", "Give up", "Keep it", { givingUp = false; model.store.athlonLeave() }, { givingUp = false })
        else PixelButton("Give up this festival", { givingUp = true }, Modifier.fillMaxWidth(), Pixel.InkSoft)
    }
    Column {
        WorldHead("Five courses")
        Course.entries.forEach { c ->
            val events = eventNames(Pokeathlon.lineup(c))
            val medal = medalName(Pokeathlon.best(world, c))
            FactRow("${c.label} course", if (large) "$events. $medal" else events, lead = { Theirs(courseHosts.getValue(c)) }, value = if (large) "" else medal, chevron = run == null, onClick = if (run == null) ({ go(Athlon.Pick(c)) }) else null)
        }
        Soft(if (run == null) "Three events with one team." else "Finish or give up your festival first.")
    }
    PixelButton("Practice one event", { go(Athlon.Practice(null)) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
    PixelButton("Records", { go(Athlon.Records) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
}

@Composable
private fun TeamPick(model: AppModel, course: Course, go: (Athlon) -> Unit) {
    UpTo { go(Athlon.Courses) }
    val roster = model.data.player.pokemon
    val last = remember { model.data.world.athlonProgress.lastTeam.filter { id -> roster.any { it.id == id } } }
    val remembered = last.size == Pokeathlon.ENTRANTS
    val picked = remember { mutableStateListOf<String>().apply { addAll(if (remembered) last else Pokeathlon.suggest(course, roster).map { it.id }) } }
    var changing by remember { mutableStateOf(false) }
    val fed = remember { mutableStateListOf<String>() }
    val seed = remember { model.store.nowMillis }
    val berries = model.data.player.inventory.counts.entries.filter { it.key.startsWith("berry-") }.sumOf { it.value }
    val best = remember(roster, course) { roster.sortedWith(compareByDescending<OwnedPokemon> { Pokeathlon.stars(course, it) }.thenByDescending { it.level }) }
    val team = picked.mapNotNull { id -> roster.firstOrNull { it.id == id } }
    Soft("${eventNames(Pokeathlon.lineup(course))}. Stars come from ${course.stat}.")
    if (roster.size < Pokeathlon.ENTRANTS) {
        Text("You need three Pokémon. You have ${roster.size}.", style = MaterialTheme.typography.bodyLarge)
        return
    }
    fun toggle(id: String) {
        if (id in picked) {
            picked.remove(id)
            fed.remove(id)
            changing = true
        } else if (picked.size < Pokeathlon.ENTRANTS) picked.add(id)
    }
    Column {
        WorldHead(if (changing || team.size < Pokeathlon.ENTRANTS) "Pick ${Pokeathlon.ENTRANTS}" else if (remembered) "Your team, picked from last time" else "Your team, the strongest three")
        team.forEach { p ->
            val eats = p.id in fed
            Entrant(course, p, eats, true) { toggle(p.id) }
            if (!eats && berries > fed.size) PixelButton("Feed ${p.nickname} a berry", { fed.add(p.id) }, color = Pixel.InkSoft, compact = true)
        }
    }
    val rivals = Pokeathlon.rivalsFor(course, seed)
    Column {
        WorldHead("Against")
        FactRow(rivals.joinToString { it.name }, "${rivals.maxBy { it.strength.getValue(course) }.name} is strongest on this course")
    }
    val ready = picked.size == Pokeathlon.ENTRANTS
    PixelButton("Start the festival", {
        if (model.store.athlonStart(course, picked.toList(), fed.toSet(), seed)) go(Athlon.Festival)
    }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, enabled = ready, main = true)
    PixelButton("Let them do it", {
        if (model.store.athlonStart(course, picked.toList(), fed.toSet(), seed)) {
            var finish: AthlonFinish? = null
            while (model.data.world.athlon != null) finish = model.store.athlonHeat(Pokeathlon.ON_THEIR_OWN)
            model.confirmFeel(Sfx.CONFIRM)
            finish?.let { go(Athlon.Over(course, picked.toList(), it)) }
        }
    }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = ready)
    val open = changing || !ready
    PixelButton(if (open) "Done changing" else "Change team", { changing = !open }, Modifier.fillMaxWidth(), Pixel.InkSoft, enabled = ready)
    if (open) {
        if (ready) Soft("Team full. Tap one to swap out.")
        PixelButton("Pick the strongest three", {
            picked.clear()
            fed.clear()
            picked.addAll(Pokeathlon.suggest(course, roster).map { it.id })
        }, Modifier.fillMaxWidth(), Pixel.InkSoft)
        Column { best.filterNot { it.id in picked }.take(SHOWN).forEach { p -> Entrant(course, p, false, false) { toggle(p.id) } } }
    }
}

@Composable
private fun Entrant(course: Course, p: OwnedPokemon, fed: Boolean, on: Boolean, tap: () -> Unit) {
    FactRow(
        p.nickname, "★".repeat(Pokeathlon.stars(course, p, fed)) + " level ${p.level}" + if (fed) ", fed a berry" else "",
        lead = { Box(Modifier.border(Sizes.Line * 2, if (on) Module.WORLD.look.accent else Color.Transparent).padding(Sizes.Line * 2)) { OwnedFace(p) } },
        value = if (on) "Picked" else "", onClick = tap,
    )
}

@Composable
private fun Festival(model: AppModel, go: (Athlon) -> Unit) {
    val run = model.data.world.athlon
    val team = run?.let { Pokeathlon.team(it, model.data.player.pokemon) }
    if (run == null || team == null) {
        LaunchedEffect(Unit) {
            if (run != null) model.store.athlonLeave()
            go(Athlon.Courses)
        }
        return
    }
    var playing by remember(run.heats.size) { mutableStateOf(false) }
    var asking by remember(run.heats.size) { mutableStateOf(false) }
    fun finish(performance: Double, energy: List<Double>?) {
        val done = model.store.athlonHeat(performance, energy)
        playing = false
        model.confirmFeel(Sfx.CONFIRM)
        if (done != null) go(Athlon.Over(run.course, run.entrants, done))
    }
    val event = run.next ?: return
    if (playing) {
        UpTo { asking = true }
        val stars = team.map { Pokeathlon.stars(run.course, it, it.id in run.fed) }
        val game = remember(run.heats.size) { AthlonGame.of(event, stars, run.energy, run.seed * 7 + run.heats.size) } ?: return
        Soft("${run.course.label} course, event ${run.heats.size + 1} of ${run.events.size}: ${event.label}")
        if (asking) Confirm("Leave this event? It starts over.", "Leave", "Keep playing", { asking = false; playing = false }, { asking = false })
        Play(model, game, event, run.course, team, run, asking) { finish(game.performance, game.energy.toList()) }
        return
    }
    Soft("${run.course.label} course, event ${run.heats.size + 1} of ${run.events.size}")
    run.heats.lastOrNull()?.let { heat ->
        Column {
            WorldHead("${heat.event.label} done")
            Standings(heat.total, run.rivals, heat.rivals)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        WorldHead("Energy")
        Team(team, run.energy.map { it.toFloat() }, -1, -1) {}
        if (run.heats.isNotEmpty()) Soft("Everyone rests a quarter.")
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        WorldHead("Next: ${event.label}")
        Soft(event.help)
    }
    PixelButton("Play ${event.label}", { playing = true }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
    PixelButton("Let them do it", { finish(Pokeathlon.ON_THEIR_OWN, null) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
    PixelButton("Stop here, come back later", { go(Athlon.Courses) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
}

@Composable
private fun Standings(mine: Int, names: List<String>, scores: List<Int>, note: String = "") {
    val rows = (listOf("Your team" to mine) + names.zip(scores)).sortedByDescending { it.second }
    Column {
        rows.forEachIndexed { i, (name, score) -> FactRow(name, if (name == "Your team") note else "", value = "${PLACES[i]}, $score") }
    }
}

@Composable
private fun Results(model: AppModel, over: Athlon.Over, go: (Athlon) -> Unit) {
    UpTo { go(Athlon.Courses) }
    val result = over.finish.result
    val team = over.entrants.mapNotNull { id -> model.data.player.pokemon.firstOrNull { it.id == id } }
    WorldHead("${over.course.label} course finished")
    Standings(result.total, over.finish.rivalNames, result.rivals, if (over.finish.record) "New course record" else "")
    if (over.finish.prize > 0) Text("New team medal, ${over.finish.prize} Poké.", style = MaterialTheme.typography.bodyLarge)
    Column {
        WorldHead("Medals")
        team.forEachIndexed { i, p ->
            val medal = result.medals.getOrElse(i) { 0 }
            FactRow(p.nickname, (if (medal == 0) "No medal" else Pokeathlon.MEDALS[medal - 1]) + ", ${result.scores.getOrElse(i) { 0 }}", lead = { OwnedFace(p) })
        }
    }
    PixelButton("Rematch, same team", {
        if (model.store.athlonStart(over.course, over.entrants)) go(Athlon.Festival)
    }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
    PixelButton("Choose a course", { go(Athlon.Courses) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
}

@Composable
private fun Records(model: AppModel) {
    val world = model.data.world
    Column {
        WorldHead("Courses")
        Course.entries.forEach { c ->
            val best = world.athlonProgress.bestCourse[c]
            val next = Pokeathlon.TEAM_MARKS.getOrNull(Pokeathlon.best(world, c))
            FactRow("${c.label} course", medalName(Pokeathlon.best(world, c)) + if (next != null) ". Next medal at $next" else "", value = best?.toString() ?: "")
        }
    }
    Column {
        WorldHead("Events")
        PRACTICE.forEach { e -> FactRow(e.label, value = world.athlonProgress.bestEvent[e]?.toString() ?: "Not played") }
    }
}

@Composable
private fun Practice(model: AppModel, event: AthlonEvent?, go: (Athlon) -> Unit) {
    val course = Course.entries.firstOrNull { event in Pokeathlon.lineup(it) } ?: Course.SPEED
    val team = remember(event) { Pokeathlon.suggest(course, model.data.player.pokemon) }
    if (event == null || team.size < Pokeathlon.ENTRANTS) {
        UpTo { go(Athlon.Courses) }
        Column {
            WorldHead("Practice")
            val enough = model.data.player.pokemon.size >= Pokeathlon.ENTRANTS
            PRACTICE.forEach { e -> FactRow(e.label, e.help, chevron = enough, onClick = if (enough) ({ go(Athlon.Practice(e)) }) else null) }
            Soft(if (enough) "No pay, no berries and no medals." else "Practice needs three Pokémon.")
        }
        return
    }
    UpTo { go(Athlon.Practice(null)) }
    var round by remember(event) { mutableIntStateOf(0) }
    var result by remember(event, round) { mutableStateOf<Int?>(null) }
    val game = remember(event, round) { AthlonGame.of(event, team.map { Pokeathlon.stars(course, it) }, List(Pokeathlon.ENTRANTS) { 1.0 }, round + 1L) } ?: return
    Soft("Practice: ${event.label}")
    val scored = result
    if (scored == null) {
        Play(model, game, event, course, team, null, false) { result = (game.performance * 100).roundToInt() }
    } else {
        Text("You played it at $scored of 100.", style = MaterialTheme.typography.bodyLarge)
        PixelButton("Again", { round++ }, Modifier.fillMaxWidth(), Module.WORLD.look.accent, main = true)
    }
}

private class Athletes(val walk: List<Strip?>, val hop: List<Strip?>, val rivals: List<Strip?>)

private suspend fun athlete(form: Int, shiny: Boolean, action: SpriteAction): Strip? {
    val animation = actionAnimation(form, shiny, action) ?: animations()[form] ?: return null
    return sheet(animation.sheetName(shiny && animation.hasShiny))?.let { Strip(animation, it) }
}

@Composable
private fun Play(model: AppModel, game: AthlonGame, event: AthlonEvent, course: Course, team: List<OwnedPokemon>, run: AthlonRun?, paused: Boolean, finish: () -> Unit) {
    var frame by remember(game) { mutableIntStateOf(0) }
    var count by remember(game) { mutableIntStateOf(3) }
    val done by rememberUpdatedState(finish)
    val held by rememberUpdatedState(paused)
    LaunchedEffect(game) {
        while (count > 0) {
            delay(700)
            count--
        }
        var last = 0L
        while (!game.done) {
            withFrameNanos { now ->
                if (last != 0L && !held) game.step((now - last) / 1_000_000_000.0)
                last = now
                frame++
            }
        }
        done()
    }
    val court by produceState<ImageBitmap?>(null, event) { value = decodeAsset("files/athlon/${courtNames.getValue(event)}.png") }
    val rivalSpecies = remember(run) { run?.rivals?.mapNotNull { name -> Pokeathlon.rivals.firstOrNull { it.name == name }?.species?.first() } ?: listOf(53, 18, 162) }
    val cast by produceState<Athletes?>(null, team, rivalSpecies) {
        value = Athletes(
            team.map { athlete(it.shownForm.id, it.isShiny, SpriteAction.WALK_SIDE) },
            team.map { athlete(it.shownForm.id, it.isShiny, SpriteAction.HOP) },
            rivalSpecies.map { athlete(Dex.defaultForm(it).id, false, SpriteAction.WALK_SIDE) },
        )
    }
    val now = frame
    val seconds = if (model.stillMotion()) 0f else game.time.toFloat()
    val heat = remember(run) { run?.let { Pokeathlon.rivalHeat(it) } }
    val projected = (game.performance / game.progress.coerceAtLeast(0.2)).coerceAtMost(1.0)
    val mine = team.mapIndexed { i, p -> Pokeathlon.score(course, p, projected, p.id in (run?.fed ?: emptySet())) }.sum()
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Text(if (count > 0) "Get ready, $count" else status(game), style = MaterialTheme.typography.bodyMedium)
        Text("${game.left} s", style = MaterialTheme.typography.bodyMedium)
    }
    val touch = if (game is SnowGame) Modifier.pointerInput(game) {
        detectTapGestures { spot -> if (count == 0) game.throwAt(spot.x.toDouble() / size.width, spot.y.toDouble() / size.height) }
    } else Modifier
    Canvas(Modifier.fillMaxWidth().aspectRatio(4f / 3f).border(Sizes.Line, Pixel.Ink).clipToBounds().then(touch).semantics { contentDescription = "${event.label} court, ${status(game)}" }) {
        if (now < 0) return@Canvas
        val picture = court
        val all = cast
        val scale = (size.width / 170f).roundToInt().coerceAtLeast(1)
        if (picture != null) ground(picture, game)
        if (all != null) {
            val lead = heat?.map { ((it - mine) / 1_200f).coerceIn(-0.2f, 0.7f) } ?: listOf(0.1f, 0f, -0.1f)
            scene(game, all, lead, seconds, scale)
        }
    }
    if (heat != null) Soft("${PLACES[heat.count { it > mine }]} place")
    if (game is LampGame) PixelBar(game.charge / 3f, Modifier.fillMaxWidth(), Pixel.Yellow)
    Controls(game, count == 0 && !paused)
    Soft(event.help)
    Team(team, game.energy.map { it.toFloat() }, game.active, (game as? RelayGame)?.next ?: -1) { game.swap(it) }
}

private fun status(game: AthlonGame): String = when (game) {
    is HurdleGame -> "Hurdle ${game.passed + 1}, ${game.cleared} of ${HurdleGame.CLEARS} cleared"
    is RelayGame -> "Lap ${game.lap}" + if (game.lap <= RelayGame.LAPS) " of ${RelayGame.LAPS}" else ""
    is SmashGame -> "${game.blocks.toInt()} blocks, rhythm x${game.rhythm}"
    is SnowGame -> "${game.hits} hits" + if (game.dazed > 0.0) ", dazed" else ""
    is LampGame -> "${game.points} points" + if (game.held != null) ", height ${game.charge} of 3" else ""
}

private fun DrawScope.ground(picture: ImageBitmap, game: AthlonGame) {
    val whole = IntSize(size.width.roundToInt(), size.height.roundToInt())
    if (game !is HurdleGame) {
        drawImage(picture, IntOffset.Zero, IntSize(picture.width, picture.height), IntOffset.Zero, whole, filterQuality = FilterQuality.None)
        return
    }
    val window = picture.width / 2
    val from = (game.distance * 90).toInt() % picture.width
    val first = minOf(window, picture.width - from)
    val split = (size.width * first / window).roundToInt()
    drawImage(picture, IntOffset(from, 0), IntSize(first, picture.height), IntOffset.Zero, IntSize(split, whole.height), filterQuality = FilterQuality.None)
    if (first < window) drawImage(picture, IntOffset.Zero, IntSize(window - first, picture.height), IntOffset(split, 0), IntSize(whole.width - split, whole.height), filterQuality = FilterQuality.None)
}

private fun DrawScope.mine(x: Float, y: Float) {
    val half = size.width * 0.035f
    val top = y + size.height * 0.025f
    val arrow = Path().apply {
        moveTo(x, top)
        lineTo(x + half, top + half * 1.3f)
        lineTo(x - half, top + half * 1.3f)
        close()
    }
    drawPath(arrow, Pixel.Yellow)
    drawPath(arrow, Pixel.Outline, style = Stroke(size.width / 130f))
}

private fun DrawScope.hurdle(x: Float, y: Float) {
    val width = size.width * 0.08f
    val height = size.height * 0.13f
    val leg = size.width * 0.016f
    drawRect(Pixel.Outline, Offset(x, y - height), Size(leg, height))
    drawRect(Pixel.Outline, Offset(x + width - leg, y - height), Size(leg, height))
    drawRect(Color.White, Offset(x, y - height), Size(width, height * 0.3f))
    drawRect(Pixel.Red, Offset(x + width * 0.33f, y - height), Size(width * 0.34f, height * 0.3f))
    drawRect(Pixel.Outline, Offset(x, y - height), Size(width, height * 0.3f), style = Stroke(size.width / 250f))
}

private fun DrawScope.run(strip: Strip?, seconds: Float, x: Float, y: Float, scale: Int, left: Boolean = false) {
    if (strip != null) stand(strip, seconds, x, y, scale, mirror = !left)
}

private fun DrawScope.ball(x: Float, y: Float, radius: Float) {
    drawCircle(Pixel.Outline, radius + size.width / 160f, Offset(x, y))
    drawCircle(Color.White, radius, Offset(x, y))
}

private fun DrawScope.scene(game: AthlonGame, cast: Athletes, lead: List<Float>, seconds: Float, scale: Int) {
    val w = size.width
    val h = size.height
    val active = game.active
    when (game) {
        is HurdleGame -> {
            val at = w * 0.2f
            val lanes = listOf(0.3f, 0.5f, 0.7f, 0.9f)
            lanes.forEachIndexed { lane, y ->
                val x = if (lane == 3) at else at + w * lead.getOrElse(lane) { 0f }
                val hurdle = x + w * 0.6f * game.gap.toFloat()
                hurdle(hurdle, h * y + h * 0.03f)
                if (lane == 3) {
                    drawRect(Pixel.Green, Offset(at, h * y + h * 0.04f), Size(w * 0.6f * game.window.toFloat(), h * 0.025f))
                    val lift = if (game.air > 0.0) sin(PI * game.air / HurdleGame.AIR).toFloat() * h * 0.14f else 0f
                    mine(x, h * y)
                    run(cast.walk.getOrNull(active), seconds, x, h * y - lift, scale)
                } else run(cast.rivals.getOrNull(lane), seconds, x, h * y - if (game.gap < 0.2) h * 0.08f else 0f, scale)
            }
        }
        is RelayGame -> {
            val cx = w * 164f / 256f
            val cy = h * 0.5f
            val radius = w * 74f / 256f
            fun spot(around: Double): Offset {
                val angle = PI / 2 + around * 2 * PI
                return Offset(cx + radius * cos(angle).toFloat(), (cy + radius * sin(angle).toFloat()).coerceAtLeast(h * 0.22f))
            }
            drawArc(Pixel.Yellow, 90f - 360f * RelayGame.ZONE.toFloat(), 360f * RelayGame.ZONE.toFloat(), false, Offset(cx - radius, cy - radius), Size(radius * 2, radius * 2), style = Stroke(w * 0.05f))
            lead.forEachIndexed { i, ahead ->
                val p = spot((game.around + ahead + 1.0) % 1.0)
                run(cast.rivals.getOrNull(i), seconds, p.x, p.y, scale, left = p.y > cy)
            }
            val p = spot(game.around)
            mine(p.x, p.y)
            run(cast.walk.getOrNull(active), seconds, p.x, p.y, scale + 1, left = p.y > cy)
            run(cast.walk.getOrNull(game.next), 0f, w * 0.14f, h * 0.88f, scale)
        }
        is SmashGame -> {
            val height = h * 0.055f
            repeat(7 - game.hits % 7) { i ->
                val golden = game.gold && i == 6 - game.hits % 7
                val top = Offset(w * 0.54f, h * 0.84f - (i + 1) * height)
                drawRect(if (golden) Pixel.Yellow else Pixel.Gray, top, Size(w * 0.18f, height))
                drawRect(Pixel.Outline, top, Size(w * 0.18f, height), style = Stroke(w / 200f))
            }
            mine(w * 0.4f, h * 0.8f)
            val swinging = game.sinceHit < HOP
            run((if (swinging) cast.hop else cast.walk).getOrNull(active), if (swinging && seconds > 0f) game.sinceHit.toFloat() else 0f, w * 0.4f, h * 0.8f, scale + 1)
            cast.rivals.forEachIndexed { i, rival -> run(rival, seconds, w * (0.3f + 0.2f * i), h * (0.4f - 0.02f * lead.getOrElse(i) { 0f }), scale) }
        }
        is SnowGame -> {
            repeat(SnowGame.RIVALS) { i ->
                val x = w * game.rivalAt(i).toFloat()
                val y = h * game.rivalDepth(i).toFloat()
                run(cast.rivals.getOrNull(i), if (game.stunned[i] > 0.0) 0f else seconds, x, y, scale, left = i % 2 == 0)
                if (game.stunned[i] > 0.0) ball(x, y - h * 0.06f, w * 0.015f)
            }
            val at = w * (0.5f + 0.28f * game.lane)
            mine(at, h * 0.88f)
            run(cast.walk.getOrNull(active), if (game.dazed > 0.0) 0f else seconds, at, h * 0.88f, scale + 1)
            game.ball?.let {
                val gone = 1f - (it.flight / SnowGame.FLIGHT).toFloat()
                ball(at + (w * it.x.toFloat() - at) * gone, h * 0.82f + (h * it.y.toFloat() - h * 0.82f) * gone, w * 0.022f)
            }
            game.incoming?.let {
                val near = (1f - game.warning.toFloat()).coerceIn(0f, 1f)
                val x = w * (0.5f + 0.28f * it)
                drawOval(Pixel.Red, Offset(x - w * 0.08f, h * 0.9f), Size(w * 0.16f, h * 0.05f), style = Stroke(w / 90f))
                ball(x, h * (0.3f + 0.55f * near), w * (0.015f + 0.03f * near))
            }
        }
        is LampGame -> {
            fun level(n: Int): Float = h * (0.82f - 0.22f * n)
            game.lamps.forEach {
                val centre = Offset(w * (0.12f + 0.76f * it.at.toFloat()), level(it.level))
                drawCircle(Pixel.Outline, w * 0.045f, centre)
                drawCircle(Pixel.Yellow, w * 0.035f, centre)
            }
            val lift = if (game.air > 0.0) sin(PI * game.air / LampGame.AIR).toFloat() else 0f
            val top = level(game.height.coerceAtLeast(1))
            mine(w * 0.5f, h * 0.86f)
            val jumping = game.air > 0.0
            run((if (jumping) cast.hop else cast.walk).getOrNull(active), if (jumping && seconds > 0f) (LampGame.AIR - game.air).toFloat() else 0f, w * 0.5f, h * 0.86f - (h * 0.86f - top) * lift, scale + 1)
            cast.rivals.forEachIndexed { i, rival -> run(rival, seconds, w * listOf(0.14f, 0.3f, 0.84f)[i % 3], h * (0.9f - 0.02f * lead.getOrElse(i) { 0f }), scale) }
        }
    }
}

@Composable
private fun Controls(game: AthlonGame, live: Boolean) {
    val accent = Module.WORLD.look.accent
    when (game) {
        is HurdleGame -> {
            PixelButton("Jump", { if (live) game.jump() }, Modifier.fillMaxWidth(), accent, main = true)
            PixelButton(if (game.sprinting) "Stop sprinting" else "Sprint: faster, costs energy", { game.sprint() }, Modifier.fillMaxWidth(), Pixel.InkSoft)
        }
        is RelayGame -> PixelButton(if (game.inZone) "Pass now" else "Pass", { if (live) game.pass() }, Modifier.fillMaxWidth(), if (game.inZone) accent else Pixel.InkSoft, main = game.inZone)
        is SmashGame -> PixelButton("Smash", { if (live) game.smash() }, Modifier.fillMaxWidth(), accent, main = true)
        is SnowGame -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Dodge left", { if (live) game.dodge(-1) }, Modifier.weight(1f), Pixel.InkSoft)
            PixelButton("Dodge right", { if (live) game.dodge(1) }, Modifier.weight(1f), Pixel.InkSoft)
        }
        is LampGame -> {
            val ready by rememberUpdatedState(live)
            Box(
                Modifier.fillMaxWidth().heightIn(min = Sizes.SpriteS).background(accent).border(Sizes.Line, Pixel.Ink).padding(Spacing.S)
                    .pointerInput(game) {
                        detectTapGestures(onPress = {
                            if (ready) game.press()
                            tryAwaitRelease()
                            game.release()
                        })
                    }
                    .semantics {
                        role = Role.Button
                        onClick("Jump") {
                            if (ready) {
                                game.press()
                                game.release()
                            }
                            true
                        }
                    },
                contentAlignment = Alignment.Center,
            ) { Text("Hold, then let go to jump", style = MaterialTheme.typography.bodyLarge, color = Color.White) }
        }
    }
}

@Composable
private fun Team(team: List<OwnedPokemon>, energy: List<Float>, active: Int, next: Int, pick: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
        team.forEachIndexed { i, p ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                val edge = if (i == active) Module.WORLD.look.accent else if (i == next) Pixel.Yellow else Pixel.Border
                Box(Modifier.border(if (i == active || i == next) Sizes.Line * 2 else Sizes.Line, edge).clickable(enabled = active >= 0, onClickLabel = "Play ${p.nickname}", role = Role.Button) { pick(i) }) { OwnedFace(p) }
                PixelBar(energy[i], Modifier.width(app.pokeplan.ui.pagePortraitSize()), if (energy[i] > 0.25f) Pixel.Green else Pixel.Red)
            }
        }
    }
}
