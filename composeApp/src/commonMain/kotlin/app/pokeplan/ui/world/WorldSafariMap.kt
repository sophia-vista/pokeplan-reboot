package app.pokeplan.ui.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.BitmapCache
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.decodeAsset
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.Safari
import app.pokeplan.world.SafariDay
import app.pokeplan.world.SafariJob
import app.pokeplan.world.SafariPark
import app.pokeplan.world.SafariPlace
import app.pokeplan.world.SafariTrouble
import app.pokeplan.world.SafariWorker
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private const val CELL = 16
private const val MAP_WIDTH = 360
private const val MAP_HEIGHT = 576
private const val MAP_EDGE = 4
private const val HOME_WIDTH = 9
private const val HOME_HEIGHT = 6
private const val AISLE = 184f
private const val GATE = 590f
private const val GUEST_SPEED = 46f
private const val GUEST_CELL = 16
private const val ARRIVE_SECONDS = 24f
private const val STAY_SECONDS = 6f
private const val BUBBLE_SECONDS = 3f
private const val RESIDENT_SPEED = 20f
private const val STROLL_SECONDS = 5.5f
private const val STEP_SECONDS = 0.16f
private const val GO_SECONDS = 2f
private const val DONE_SECONDS = 3f
private const val BACK_SECONDS = 4f
private const val SHINY_PULL = 3
private const val DIM = 0.55f
private const val TREES = 44

private val LOOKS = listOf("youngster", "lass", "hiker", "little_girl", "camper", "picnicker", "bug_catcher", "beauty", "rich_boy", "old_man_1")
private val FACINGS = listOf(SpriteAction.IDLE, SpriteAction.WALK_SIDE, SpriteAction.WALK_DOWN, SpriteAction.WALK_UP)

private val safariArt = BitmapCache(6 * 1024 * 1024)

private data class MonKey(val species: Int, val shiny: Boolean, val facing: SpriteAction)

private class Pose(val x: Float, val y: Float, val dx: Float = 0f, val dy: Float = 0f) {
    val moving: Boolean get() = dx != 0f || dy != 0f
    val facing: SpriteAction get() = if (!moving) SpriteAction.IDLE else if (abs(dx) >= abs(dy)) SpriteAction.WALK_SIDE else if (dy > 0) SpriteAction.WALK_DOWN else SpriteAction.WALK_UP
}

private class Stop(val from: Float, val until: Float, val plot: Int, val x: Float, val y: Float, val asks: Boolean)

private class Route(private val points: List<Triple<Float, Float, Float>>, val stops: List<Stop>) {
    fun at(seconds: Float): Pose? {
        if (seconds < points.first().third || seconds > points.last().third) return null
        val next = points.indexOfFirst { it.third >= seconds }.coerceAtLeast(1)
        val (ax, ay, a) = points[next - 1]
        val (bx, by, b) = points[next]
        val part = if (b > a) (seconds - a) / (b - a) else 1f
        return Pose(ax + (bx - ax) * part, ay + (by - ay) * part, bx - ax, by - ay)
    }

    fun still(seconds: Float): Pose? = if (seconds < points.first().third) null else (stops.firstOrNull { seconds < it.until } ?: stops.last()).let { Pose(it.x, it.y) }
}

private fun left(plot: Int): Int = if (plot % 2 == 0) 1 else 13
private fun top(plot: Int): Int = 3 + 8 * (plot / 2)
private fun middle(plot: Int): Float = (left(plot) + HOME_WIDTH / 2f) * CELL
private fun lane(plot: Int): Float = (top(plot) + HOME_HEIGHT) * CELL + 20f

private fun routes(park: SafariPark, day: SafariDay): List<Route> {
    val open = park.plots.entries.flatMap { (plot, here) -> List(if (here.resident in park.shiny) SHINY_PULL else 1) { plot } }
    return List(day.guests + 1) { i ->
        val random = Random(day.seed * 37 + i)
        var now = i * ARRIVE_SECONDS / (day.guests + 1)
        val aisle = AISLE + random.nextInt(-14, 15)
        val points = mutableListOf(Triple(aisle, GATE, now))
        val stops = mutableListOf<Stop>()
        fun go(x: Float, y: Float) {
            val (px, py, _) = points.last()
            now += hypot(x - px, y - py) / GUEST_SPEED
            points += Triple(x, y, now)
        }
        open.shuffled(random).distinct().take(3).forEach { plot ->
            val y = lane(plot) + random.nextInt(-6, 7)
            go(aisle, y)
            val x = (left(plot) + 1) * CELL + random.nextInt((HOME_WIDTH - 2) * CELL).toFloat()
            go(x, y)
            stops += Stop(now, now + STAY_SECONDS, plot, x, y, random.nextInt(5) < 2)
            now += STAY_SECONDS
            points += Triple(x, y, now)
            go(aisle, y)
        }
        go(aisle, GATE)
        Route(points, stops)
    }
}

private fun along(from: Offset, to: Offset, part: Float): Pose {
    val points = if (abs(from.y - to.y) < CELL) listOf(from, to) else listOf(from, Offset(AISLE, from.y), Offset(AISLE, to.y), to)
    val legs = points.zipWithNext { a, b -> hypot(b.x - a.x, b.y - a.y) }
    var left = legs.sum() * part.coerceIn(0f, 1f)
    legs.forEachIndexed { i, leg ->
        if (left <= leg && leg > 0f) {
            val a = points[i]
            val b = points[i + 1]
            return Pose(a.x + (b.x - a.x) * left / leg, a.y + (b.y - a.y) * left / leg, b.x - a.x, b.y - a.y)
        }
        left -= leg
    }
    return Pose(to.x, to.y)
}

private fun spotOf(t: SafariTrouble): Offset = when (t.job) {
    SafariJob.MEAL -> Offset(middle(t.plot), (top(t.plot) + HOME_HEIGHT) * CELL + 6f)
    SafariJob.QUEUE -> Offset(middle(t.plot), (top(t.plot) + 5) * CELL + 8f)
    SafariJob.TIDY, SafariJob.WANDER -> Offset((left(t.plot) + 1) * CELL + t.spot * 1.1f, lane(t.plot))
}

private fun markOf(t: SafariTrouble): Offset = when (t.job) {
    SafariJob.MEAL -> Offset(middle(t.plot), (top(t.plot) + 1f) * CELL)
    SafariJob.QUEUE -> Offset((left(t.plot) + 2.6f) * CELL, (top(t.plot) + 2.9f) * CELL)
    SafariJob.TIDY -> spotOf(t) - Offset(0f, 26f)
    SafariJob.WANDER -> spotOf(t) - Offset(0f, 42f)
}

private fun baseOf(worker: SafariWorker, park: SafariPark): Offset {
    val stall = park.plots.filterValues { it.place == SafariPlace.STALL }.keys.minOrNull()
    return when (worker) {
        SafariWorker.CHANSEY -> if (stall != null) Offset((left(stall) + 1.6f) * CELL, (top(stall) + 5) * CELL + 10f) else Offset(AISLE + 16f, lane(6))
        SafariWorker.MACHOP -> Offset(AISLE + 14f, lane(4))
        SafariWorker.GROWLITHE -> Offset(AISLE - 34f, lane(2))
    }
}

private fun workerPose(worker: SafariWorker, park: SafariPark, day: SafariDay, seconds: Float, still: Boolean): Pose {
    val base = baseOf(worker, park)
    val job = day.troubles.firstOrNull { it.job.worker == worker && day.helping(it) } ?: return Pose(base.x, base.y)
    val spent = seconds - (job.sentAt ?: 0) / 1000f
    val target = spotOf(job)
    return when {
        still -> Pose(target.x, target.y)
        spent < GO_SECONDS -> along(base, target, spent / GO_SECONDS)
        spent < DONE_SECONDS -> Pose(target.x, target.y)
        else -> along(target, base, (spent - DONE_SECONDS) / (Safari.WORK_MILLIS / 1000f - DONE_SECONDS))
    }
}

private fun strollPoint(plot: Int, who: Int, of: Int, slot: Int): Offset {
    val random = Random(plot * 7_919 + who * 104_729 + slot * 31)
    val share = (HOME_WIDTH - 2) * CELL / of
    val x = (left(plot) + 1) * CELL + share * who + 12 + random.nextInt(share - 20)
    val y = (top(plot) + 2) * CELL + 10 + random.nextInt((HOME_HEIGHT - 3) * CELL - 8)
    return Offset(x.toFloat(), y.toFloat())
}

private fun homePoint(plot: Int, who: Int, of: Int): Offset {
    val wide = (HOME_WIDTH - 2) * CELL
    val x = (left(plot) + 1) * CELL + wide * (who + 0.5f) / of
    return Offset(x, (top(plot) + (if (who % 2 == 0) 2.6f else 4.4f)) * CELL)
}

private fun stroll(plot: Int, who: Int, of: Int, seconds: Float, still: Boolean): Pose {
    if (still) return homePoint(plot, who, of).let { Pose(it.x, it.y) }
    val time = seconds + who * 1.9f + plot * 0.7f
    val slot = (time / STROLL_SECONDS).toInt()
    val from = if (slot == 0) homePoint(plot, who, of) else strollPoint(plot, who, of, slot - 1)
    val to = strollPoint(plot, who, of, slot)
    val length = hypot(to.x - from.x, to.y - from.y)
    val part = (time - slot * STROLL_SECONDS) * RESIDENT_SPEED / length.coerceAtLeast(1f)
    return if (part >= 1f) Pose(to.x, to.y) else Pose(from.x + (to.x - from.x) * part, from.y + (to.y - from.y) * part, to.x - from.x, to.y - from.y)
}

private fun crowd(draw: Int): Int = if (draw <= 3) 3 else 2

private fun homeArt(park: SafariPark, plot: Int): String = park.plots[plot]?.place?.let { place ->
    if (place.home) "${place.name.lowercase()}_${park.level(place)}" else place.name.lowercase()
} ?: "empty"

@Composable
private fun rememberSafariArt(park: SafariPark): Map<String, ImageBitmap> {
    val names = remember(park.plots, park.levels) { (0 until Safari.PLOTS).map { "safari/" + homeArt(park, it) }.toSet() + "safari/park" + LOOKS.map { "safari/guest_$it" } + "items/mystery-egg" + "items/leftovers" + "items/moomoo-milk" }
    val art by produceState(names.mapNotNull { n -> safariArt[n]?.let { n to it } }.toMap(), names) {
        value = names.mapNotNull { name -> (safariArt[name] ?: decodeAsset("files/$name.png")?.also { safariArt[name] = it })?.let { name to it } }.toMap()
    }
    return art
}

@Composable
private fun rememberMons(park: SafariPark, buddy: Pair<Int, Boolean>?): Map<MonKey, Strip> {
    val wanted = remember(park.plots, park.shiny, buddy) {
        (park.plots.values.mapNotNull { it.resident }.map { Dex.defaultForm(it.species).id to (it in park.shiny) } +
            SafariWorker.entries.map { Dex.defaultForm(it.species).id to false } + listOfNotNull(buddy)).distinct()
    }
    val strips by produceState(emptyMap<MonKey, Strip>(), wanted) {
        value = wanted.flatMap { (id, shiny) -> FACINGS.mapNotNull { facing -> strip(id, facing, shiny)?.let { MonKey(id, shiny, facing) to it } } }.toMap()
    }
    return strips
}

private fun DrawScope.pixels(image: ImageBitmap, x: Float, y: Float) =
    drawImage(image, IntOffset.Zero, IntSize(image.width, image.height), IntOffset(x.toInt(), y.toInt()), IntSize(image.width, image.height), filterQuality = FilterQuality.None)

private fun DrawScope.onFoot(s: Strip, seconds: Float, x: Float, y: Float, mirror: Boolean) = stand(s, seconds, x.toInt().toFloat(), y.toInt() - s.animation.height * 0.25f, 1, mirror = mirror)

private fun DrawScope.guest(image: ImageBitmap, pose: Pose, seconds: Float) {
    val step = if (pose.moving) listOf(1, 0, 2, 0)[(seconds / STEP_SECONDS).toInt() % 4] else 0
    drawImage(image, IntOffset(step * GUEST_CELL, 0), IntSize(GUEST_CELL, image.height), IntOffset(pose.x.toInt() - GUEST_CELL / 2, pose.y.toInt() - image.height), IntSize(GUEST_CELL, image.height), filterQuality = FilterQuality.None)
}

private fun DrawScope.bubble(x: Float, y: Float, width: Float, height: Float, picture: DrawScope.(Float, Float) -> Unit) {
    val w = width + 4
    val h = height + 4
    val x0 = (x - w / 2).coerceIn(MAP_EDGE + 1f, MAP_EDGE + MAP_WIDTH - w - 1).toInt().toFloat()
    val y0 = (y - h).toInt().toFloat()
    drawRect(Pixel.Outline, Offset(x0 - 1, y0 - 1), Size(w + 2, h + 2))
    drawRect(Color.White, Offset(x0, y0), Size(w, h))
    drawRect(Color.White, Offset(x.toInt() - 2f, y0 + h), Size(4f, 1f))
    drawRect(Color.White, Offset(x.toInt() - 1f, y0 + h + 1), Size(2f, 1f))
    picture(x0 + w / 2, y0 + h - 2)
}

private fun DrawScope.park(
    park: SafariPark, day: SafariDay?, art: Map<String, ImageBitmap>, mons: Map<MonKey, Strip>, routes: List<Route>,
    buddy: Pair<Int, Boolean>?, clock: Float, seconds: Float, still: Boolean,
) {
    art["safari/park"]?.let { pixels(it, 0f, 0f) }
    for (plot in 0 until Safari.PLOTS) art["safari/" + homeArt(park, plot)]?.let { pixels(it, left(plot) * CELL.toFloat(), top(plot) * CELL.toFloat()) }
    val layers = mutableListOf<Pair<Float, () -> Unit>>()
    fun mon(id: Int, shiny: Boolean, pose: Pose, beat: Float) {
        val strip = mons[MonKey(id, shiny, pose.facing)] ?: mons[MonKey(id, shiny, SpriteAction.IDLE)] ?: return
        layers += pose.y to { onFoot(strip, if (still) 0f else clock + beat, pose.x, pose.y, pose.facing == SpriteAction.WALK_SIDE && pose.dx < 0) }
    }
    fun item(name: String, x: Float, y: Float) { art["items/$name"]?.let { layers += y to { pixels(it, x - it.width / 2f, y - it.height * 0.85f) } } }

    val away = day?.troubles?.filter { it.job == SafariJob.WANDER && (day.waits(it) || day.helping(it)) }.orEmpty()
    park.plots.forEach { (plot, here) ->
        val resident = here.resident
        if (resident != null) {
            val form = Dex.defaultForm(resident.species).id
            val many = crowd(resident.draw)
            val out = away.firstOrNull { it.plot == plot }
            repeat(many) { who -> if (who > 0 || out == null) mon(form, resident in park.shiny, stroll(plot, who, many, clock, still), who * 0.4f) }
            if (out != null) {
                val at = spotOf(out)
                val door = Offset(middle(plot), (top(plot) + 5) * CELL - 4f)
                val spent = out.sentAt?.let { seconds - it / 1000f } ?: 0f
                mon(form, resident in park.shiny, if (still || spent < GO_SECONDS) Pose(at.x, at.y) else along(at, door, (spent - GO_SECONDS) / (BACK_SECONDS - GO_SECONDS)), 0f)
            }
        }
        if (here.place == SafariPlace.STALL) item("moomoo-milk", (left(plot) + 6.6f) * CELL, (top(plot) + 5) * CELL + 8f)
    }
    park.egg?.let { item("mystery-egg", middle(it.plot), (top(it.plot) + 5) * CELL + 12f) }
    if (day == null) {
        if (park.plots.values.any { it.place == SafariPlace.STALL }) baseOf(SafariWorker.CHANSEY, park).let { mon(Dex.defaultForm(SafariWorker.CHANSEY.species).id, false, Pose(it.x, it.y), 0f) }
    } else {
        SafariWorker.entries.forEach { mon(Dex.defaultForm(it.species).id, false, workerPose(it, park, day, seconds, still), 0f) }
        day.troubles.filter { day.waits(it) || day.helping(it) && seconds - (it.sentAt ?: 0) / 1000f < DONE_SECONDS }.forEach { t ->
            if (t.job == SafariJob.TIDY) spotOf(t).let { item("leftovers", it.x + 10f, it.y) }
            if (t.job == SafariJob.QUEUE) repeat(3) { i ->
                art["safari/guest_${LOOKS[(t.spot + i * 3) % LOOKS.size]}"]?.let { image ->
                    val y = (top(t.plot) + 4.9f) * CELL + i * 15f
                    layers += y to { guest(image, Pose((left(t.plot) + 3.5f) * CELL, y), seconds) }
                }
            }
        }
        routes.forEachIndexed { i, route ->
            val pose = (if (still) route.still(seconds) else route.at(seconds)) ?: return@forEachIndexed
            if (i == routes.lastIndex) {
                if (buddy != null) mon(buddy.first, buddy.second, pose, 0f)
                return@forEachIndexed
            }
            art["safari/guest_${LOOKS[(day.seed % LOOKS.size).toInt().let { abs(it) + i } % LOOKS.size]}"]?.let { image -> layers += pose.y to { guest(image, pose, seconds + i * 0.1f) } }
        }
    }
    layers.sortedBy { it.first }.forEach { it.second() }
    if (day != null) routes.dropLast(1).forEach { route ->
        val stop = route.stops.firstOrNull { it.asks && seconds in it.from..it.from + BUBBLE_SECONDS } ?: return@forEach
        val here = park.plots[stop.plot] ?: return@forEach
        val y = stop.y - 25f
        val resident = here.resident
        if (resident != null) mons[MonKey(Dex.defaultForm(resident.species).id, resident in park.shiny, SpriteAction.IDLE)]?.let { s ->
            bubble(stop.x, y, s.animation.width.toFloat(), s.animation.height.toFloat()) { x, foot -> onFoot(s, 0f, x, foot, false) }
        } else if (here.place == SafariPlace.STALL) art["items/moomoo-milk"]?.let { milk ->
            bubble(stop.x, y, 16f, 24f) { x, foot -> pixels(milk, x - milk.width / 2f, foot - milk.height + 3) }
        }
    }
}

@Composable
internal fun SafariMap(
    park: SafariPark, day: SafariDay?, clock: State<Float>, dayTime: () -> Float, still: Boolean, buddy: Pair<Int, Boolean>?,
    selected: Int?, moving: Boolean, scroll: ScrollState, modifier: Modifier, onPlot: (Int) -> Unit, onTrouble: (Int) -> Unit,
) {
    val art = rememberSafariArt(park)
    val mons = rememberMons(park, buddy)
    val walks = remember(day?.seed) { day?.let { routes(park, it) }.orEmpty() }
    val accent = Module.WORLD.look.accent
    BoxWithConstraints(modifier.clipToBounds().background(Pixel.Meadow)) {
        val unit = maxWidth / MAP_WIDTH
        val unitPx = with(LocalDensity.current) { unit.toPx() }
        LaunchedEffect(selected, scroll.viewportSize, scroll.maxValue) {
            val trees = (TREES * unitPx).toInt()
            val wanted = if (selected == null) trees else maxOf(trees, ((top(selected) + HOME_HEIGHT + 0.5f) * CELL * unitPx).toInt() - scroll.viewportSize)
            scroll.animateScrollTo(minOf(wanted, scroll.maxValue, if (selected == null) scroll.maxValue else (top(selected) * CELL * unitPx).toInt()))
        }
        Box(Modifier.fillMaxWidth().verticalScroll(scroll)) {
            Canvas(Modifier.size(unit * MAP_WIDTH, unit * MAP_HEIGHT)) {
                val seconds = dayTime()
                withTransform({ scale(unitPx, unitPx, Offset.Zero); translate(-MAP_EDGE.toFloat(), 0f) }) {
                    park(park, day, art, mons, walks, buddy, clock.value, seconds, still)
                    for (plot in 0 until Safari.PLOTS) if (plot == selected || moving) drawRect(
                        accent, Offset(left(plot) * CELL.toFloat(), top(plot) * CELL.toFloat()), Size(HOME_WIDTH * CELL.toFloat(), HOME_HEIGHT * CELL.toFloat()),
                        alpha = if (plot == selected) 1f else DIM, style = Stroke(if (plot == selected) 2f else 1f),
                    )
                }
            }
            if (day == null) for (plot in 0 until Safari.PLOTS) PlotKey(park, plot, unit) { onPlot(plot) }
            else day.troubles.forEachIndexed { i, t -> if (day.waits(t)) TroubleMark(park, t, unit, day.busy(t.job.worker)) { onTrouble(i) } }
            park.plots.forEach { (plot, here) ->
                if (here.resident in park.shiny) Box(
                    Modifier.offset(unit * ((left(plot) + HOME_WIDTH) * CELL - MAP_EDGE) - Sizes.IconS, unit * (top(plot) * CELL)).size(Sizes.IconS)
                        .background(Pixel.Outline).border(Sizes.Hairline, Pixel.Yellow).clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) { SafariStar(Pixel.Yellow, Spacing.L) }
            }
        }
    }
}

@Composable
internal fun SafariStar(color: Color, size: Dp, modifier: Modifier = Modifier) = Canvas(modifier.size(size)) {
    val middle = this.size.minDimension / 2
    val path = Path()
    repeat(10) { i ->
        val far = if (i % 2 == 0) middle else middle * 0.45f
        val turn = PI.toFloat() * (i / 5f - 0.5f)
        val x = middle + far * cos(turn)
        val y = middle + far * sin(turn)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

@Composable
private fun BoxScope.PlotKey(park: SafariPark, plot: Int, unit: Dp, onClick: () -> Unit) {
    val here = park.plots[plot]
    val resident = here?.resident
    val name = if (resident != null) "${Dex.species(resident.species).name}'s home${if (park.egg?.plot == plot) ", with an egg" else ""}" else here?.place?.label ?: "Free plot"
    Box(
        Modifier.offset(unit * (left(plot) * CELL - MAP_EDGE), unit * (top(plot) * CELL)).size(unit * (HOME_WIDTH * CELL), unit * (HOME_HEIGHT * CELL))
            .semantics { contentDescription = name }.clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (here == null) Box(Modifier.size(Spacing.Target).background(Pixel.Outline).border(Sizes.Line, Color.White), contentAlignment = Alignment.Center) { Glyph("plus", Color.White) }
    }
}

@Composable
private fun TroubleMark(park: SafariPark, trouble: SafariTrouble, unit: Dp, busy: Boolean, onClick: () -> Unit) {
    val at = markOf(trouble)
    val who = park.plots[trouble.plot]?.resident?.takeIf { trouble.job == SafariJob.MEAL || trouble.job == SafariJob.WANDER }?.let { ", " + Dex.species(it.species).name }.orEmpty()
    val x = (unit * (at.x - MAP_EDGE) - Spacing.Target / 2).coerceIn(0.dp, unit * MAP_WIDTH - Spacing.Target)
    Box(
        Modifier.offset(x, unit * at.y - Spacing.Target / 2).size(Spacing.Target).semantics { contentDescription = trouble.job.label + who }
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(Sizes.IconS).alpha(if (busy) DIM else 1f).background(Pixel.GateTake).border(Sizes.Line, Color.White), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.Tight)) {
                Box(Modifier.size(Spacing.XS, Spacing.S).background(Color.White))
                Box(Modifier.size(Spacing.XS).background(Color.White))
            }
        }
    }
}
