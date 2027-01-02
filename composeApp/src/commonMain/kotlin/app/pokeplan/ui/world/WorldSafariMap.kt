package app.pokeplan.ui.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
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
import app.pokeplan.ui.Portrait
import androidx.compose.foundation.layout.width
import kotlinx.coroutines.delay
import app.pokeplan.world.ParkVisitor
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.padding
import app.pokeplan.ui.BitmapCache
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.decodeAsset
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.Safari
import app.pokeplan.world.SafariCourier
import app.pokeplan.world.SafariDay
import app.pokeplan.world.SafariFamily
import app.pokeplan.world.SafariJob
import app.pokeplan.world.SafariPark
import app.pokeplan.world.SafariPlace
import app.pokeplan.world.SafariResident
import app.pokeplan.world.SafariTrouble
import app.pokeplan.world.SafariWorker
import kotlin.math.abs
import kotlin.math.hypot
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
private const val GUEST_BACK = 1
private const val ANIMATION_SECONDS = 0.27f
private const val ARRIVE_SPEED = 110f
private const val FILE_SECONDS = 0.45f
private const val WADE = 6f
private const val EMOTE_SECONDS = 2.5f
private const val BUDDY_KEY = 7919L
private const val FRIEND_KEY = 3571L
private const val SAID_MILLIS = 3_000L
private const val UNHAPPY = 2
private const val FIT_LEAST = 0.8f
private const val LEAVE_SPEED = 60f
private const val RIDE_LIFT = 14f

internal class SafariGuestFriend(val species: Int, val from: String)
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

private val GUEST_DOWN = listOf(3, 0, 4, 0)
private val GUEST_UP = listOf(5, 1, 6, 1)
private val GUEST_SIDE = listOf(7, 2, 8, 2)
private val EMOTES = listOf("alert", "smile", "wonder")

private val safariArt = BitmapCache(12 * 1024 * 1024)

private data class MonKey(val species: Int, val shiny: Boolean, val facing: SpriteAction)

private class Pose(val x: Float, val y: Float, val dx: Float = 0f, val dy: Float = 0f) {
    val moving: Boolean get() = dx != 0f || dy != 0f
    val facing: SpriteAction get() = if (!moving) SpriteAction.IDLE else if (abs(dx) >= abs(dy)) SpriteAction.WALK_SIDE else if (dy > 0) SpriteAction.WALK_DOWN else SpriteAction.WALK_UP
}

private class Stop(val from: Float, val until: Float, val plot: Int, val x: Float, val y: Float, val asks: Boolean)

private class Route(private val points: List<Triple<Float, Float, Float>>, val stops: List<Stop>) {
    val ends: Float get() = points.last().third

    fun at(seconds: Float): Pose? {
        if (seconds < points.first().third || seconds > points.last().third) return null
        val next = points.indexOfFirst { it.third >= seconds }.coerceAtLeast(1)
        val (ax, ay, a) = points[next - 1]
        val (bx, by, b) = points[next]
        val part = if (b > a) (seconds - a) / (b - a) else 1f
        return Pose(ax + (bx - ax) * part, ay + (by - ay) * part, bx - ax, by - ay)
    }

    fun still(seconds: Float): Pose? = if (stops.isEmpty() || seconds < points.first().third) null else (stops.firstOrNull { seconds < it.until } ?: stops.last()).let { Pose(it.x, it.y) }
}

private fun left(plot: Int): Int = if (plot % 2 == 0) 1 else 13
private fun top(plot: Int): Int = 3 + 8 * (plot / 2)
private fun middle(plot: Int): Float = (left(plot) + HOME_WIDTH / 2f) * CELL
private fun lane(plot: Int): Float = (top(plot) + HOME_HEIGHT) * CELL + 20f

private fun route(park: SafariPark, random: Random, start: Float): Route {
    val open = park.plots.entries.flatMap { (plot, here) -> List(if (here.resident in park.shiny) SHINY_PULL else 1) { plot } }
    var now = start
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
    return Route(points, stops)
}

private fun routes(park: SafariPark, day: SafariDay): List<Route> =
    List(day.guests + 1) { i -> route(park, Random(day.seed * 37 + i), i * ARRIVE_SECONDS / (day.guests + 1)) }

private fun plotAt(at: Offset): Int? = (0 until Safari.PLOTS).firstOrNull { plot ->
    at.x >= left(plot) * CELL && at.x < (left(plot) + HOME_WIDTH) * CELL && at.y >= top(plot) * CELL && at.y < (top(plot) + HOME_HEIGHT) * CELL
}

private fun toLane(from: Offset): List<Offset> = plotAt(from)?.let { plot ->
    listOf(from, Offset(middle(plot), (top(plot) + HOME_HEIGHT - 1) * CELL - 2f), Offset(middle(plot), lane(plot)))
} ?: listOf(from)

private fun trail(from: Offset, to: Offset): List<Offset> {
    if (plotAt(from) != null && plotAt(from) == plotAt(to)) return listOf(from, to)
    val out = toLane(from)
    val back = toLane(to).reversed()
    val a = out.last()
    val b = back.first()
    return if (abs(a.y - b.y) < CELL) out + back else out + Offset(AISLE, a.y) + Offset(AISLE, b.y) + back
}

private fun length(points: List<Offset>): Float = points.zipWithNext { a, b -> hypot(b.x - a.x, b.y - a.y) }.sum()

private fun along(from: Offset, to: Offset, part: Float): Pose {
    val points = trail(from, to)
    var left = length(points) * part.coerceIn(0f, 1f)
    points.zipWithNext().forEach { (a, b) ->
        val leg = hypot(b.x - a.x, b.y - a.y)
        if (left <= leg && leg > 0f) return Pose(a.x + (b.x - a.x) * left / leg, a.y + (b.y - a.y) * left / leg, b.x - a.x, b.y - a.y)
        left -= leg
    }
    return Pose(to.x, to.y)
}

internal class Walk(val from: Offset, val since: Float)

internal class SafariArrivals {
    private var page: Int? = null
    private var seen: Map<SafariResident, Int>? = null
    private var walks: Map<SafariResident, Walk> = emptyMap()

    fun see(page: Int, park: SafariPark, now: Float): Map<SafariResident, Walk> {
        if (this.page != page) {
            this.page = page
            seen = null
            walks = emptyMap()
        }
        val homes = park.plots.mapNotNull { (plot, here) -> here.resident?.let { it to plot } }.toMap()
        seen?.let { before ->
            walks = walks.filterKeys { it in homes } + homes.filter { (resident, plot) -> before[resident] != plot }.map { (resident, _) ->
                resident to Walk(before[resident]?.let { homePoint(it, 0, 1) } ?: Offset(AISLE, GATE), now)
            }
        }
        seen = homes
        return walks
    }
}

private fun resting(plot: Int, who: Int, of: Int, walk: Walk?, seconds: Float, still: Boolean): Pose? {
    if (walk == null || still) return stroll(plot, who, of, seconds, still)
    val home = homePoint(plot, who, of)
    val spent = seconds - walk.since - who * FILE_SECONDS
    val takes = length(trail(walk.from, home)) / ARRIVE_SPEED
    return when {
        spent < 0f -> null
        spent < takes -> along(walk.from, home, spent / takes)
        else -> stroll(plot, who, of, spent - takes, false)
    }
}

private fun spotOf(t: SafariTrouble): Offset = when (t.job) {
    SafariJob.MEAL, SafariJob.ORDER -> Offset(middle(t.plot), (top(t.plot) + HOME_HEIGHT) * CELL + 6f)
    SafariJob.QUEUE -> Offset(middle(t.plot), (top(t.plot) + 5) * CELL + 8f)
    SafariJob.TIDY, SafariJob.WANDER -> Offset((left(t.plot) + 1) * CELL + t.spot * 1.1f, lane(t.plot))
}

private fun markOf(t: SafariTrouble): Offset = when (t.job) {
    SafariJob.MEAL -> Offset(middle(t.plot), (top(t.plot) + 1f) * CELL)
    SafariJob.ORDER -> Offset((left(t.plot) + 1.5f) * CELL, (top(t.plot) + 2f) * CELL)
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
        SafariWorker.PIDGEY -> if (stall != null) Offset((left(stall) + 3.4f) * CELL, (top(stall) + 5) * CELL + 12f) else Offset(AISLE, lane(0))
    }
}

private fun move(worker: SafariWorker, from: Offset, to: Offset, part: Float): Pose {
    if (worker != SafariWorker.PIDGEY) return along(from, to, part)
    val gone = part.coerceIn(0f, 1f)
    return Pose(from.x + (to.x - from.x) * gone, from.y + (to.y - from.y) * gone, to.x - from.x, to.y - from.y)
}

private val GIFT_SPOTS = listOf(Offset(AISLE - 16f, GATE - 62f), Offset(AISLE + 18f, lane(2) + 2f), Offset(AISLE - 18f, lane(4) + 2f))

private fun workerPose(worker: SafariWorker, park: SafariPark, day: SafariDay, seconds: Float, still: Boolean): Pose {
    val pace = day.workMillis(worker) / Safari.WORK_MILLIS.toFloat()
    val base = baseOf(worker, park)
    val job = day.troubles.firstOrNull { it.job.worker == worker && day.helping(it) }?.takeIf { it.plot >= 0 } ?: return Pose(base.x, base.y)
    val spent = seconds - (job.sentAt ?: 0) / 1000f
    val target = spotOf(job)
    return when {
        still -> Pose(target.x, target.y)
        spent < GO_SECONDS * pace -> move(worker, base, target, spent / (GO_SECONDS * pace))
        spent < DONE_SECONDS * pace -> Pose(target.x, target.y)
        else -> move(worker, target, base, (spent - DONE_SECONDS * pace) / (day.workMillis(worker) / 1000f - DONE_SECONDS * pace))
    }
}

internal fun strollPoint(plot: Int, who: Int, of: Int, slot: Int): Offset {
    val random = Random(plot * 7_919 + who * 104_729 + slot * 31)
    val rows = if (of > 3) 2 else 1
    val columns = (of + rows - 1) / rows
    val share = (HOME_WIDTH - 2) * CELL / columns
    val depth = ((HOME_HEIGHT - 3) * CELL - 8) / rows
    val x = (left(plot) + 1) * CELL + share * (who % columns) + 10 + random.nextInt((share - 20).coerceAtLeast(1))
    val y = (top(plot) + 2) * CELL + 10 + depth * (who / columns) + random.nextInt(depth)
    return Offset(x.toFloat(), y.toFloat())
}

private fun homePoint(plot: Int, who: Int, of: Int): Offset {
    if (of > 3) return strollPoint(plot, who, of, -1)
    val wide = (HOME_WIDTH - 2) * CELL
    val x = (left(plot) + 1) * CELL + wide * (who + 0.5f) / of
    return Offset(x, (top(plot) + (if (who % 2 == 0) 2.6f else 4.4f)) * CELL)
}

private fun stroll(plot: Int, who: Int, of: Int, seconds: Float, still: Boolean): Pose {
    if (still) return homePoint(plot, who, of).let { Pose(it.x, it.y) }
    val time = (seconds - who * 0.4f).coerceAtLeast(0f)
    val slot = (time / STROLL_SECONDS).toInt()
    val from = if (slot == 0) homePoint(plot, who, of) else strollPoint(plot, who, of, slot - 1)
    val to = strollPoint(plot, who, of, slot)
    val length = hypot(to.x - from.x, to.y - from.y)
    val part = (time - slot * STROLL_SECONDS) * RESIDENT_SPEED / length.coerceAtLeast(1f)
    return if (part >= 1f) Pose(to.x, to.y) else Pose(from.x + (to.x - from.x) * part, from.y + (to.y - from.y) * part, to.x - from.x, to.y - from.y)
}

private fun crowd(draw: Int): Int = if (draw <= 3) 3 else 2

private fun formOf(park: SafariPark, resident: SafariResident): Int = Dex.defaultForm(Safari.species(park, resident)).id

private fun formOf(park: SafariPark, worker: SafariWorker): Int = Dex.defaultForm(Safari.species(park, worker)).id

private val MEW_SPOT = Offset(AISLE, 74f)

private fun visitorSpot(park: SafariPark, visitor: ParkVisitor): Offset? = when (visitor) {
    ParkVisitor.MEW -> MEW_SPOT
    ParkVisitor.SNORLAX -> Offset(AISLE, lane(2) + 4f)
    ParkVisitor.DITTO -> Safari.homes(park).firstOrNull()?.let { Offset((left(it) + 1.5f) * CELL, (top(it) + HOME_HEIGHT - 1) * CELL - 2f) }
}

private fun visitorPose(park: SafariPark, visitor: ParkVisitor, leaving: Float?): Pose? {
    val spot = visitorSpot(park, visitor) ?: return null
    if (leaving == null) return Pose(spot.x, spot.y)
    val gone = leaving * LEAVE_SPEED
    return when (visitor) {
        ParkVisitor.MEW -> if (spot.y - gone > 0f) Pose(spot.x, spot.y - gone, 0f, -1f) else null
        ParkVisitor.SNORLAX -> if (spot.y + gone < GATE) Pose(spot.x, spot.y + gone, 0f, 1f) else null
        ParkVisitor.DITTO -> Pose(spot.x, spot.y)
    }
}

private class Sight(val park: SafariPark, val visitor: ParkVisitor?, val foundAt: Float?)

private fun homeArt(park: SafariPark, plot: Int): String = park.plots[plot]?.place?.let { place ->
    if (place.home) "${place.name.lowercase()}_${park.level(place)}" else place.name.lowercase()
} ?: "empty"

private fun grassy(art: String): Boolean = art.startsWith("tall_grass") || art.startsWith("woods")

@Composable
private fun rememberSafariArt(park: SafariPark): Map<String, ImageBitmap> {
    val names = remember(park.plots, park.levels) {
        val homes = (0 until Safari.PLOTS).map { homeArt(park, it) }.toSet()
        homes.map { "safari/$it" }.toSet() + homes.filter(::grassy).map { "safari/${it}_front" } + "safari/park" +
            LOOKS.map { "safari/guest_$it" } + EMOTES.map { "safari/emote_$it" } + "items/mystery-egg" + "items/leftovers" + "items/moomoo-milk"
    }
    val art by produceState(names.mapNotNull { n -> safariArt[n]?.let { n to it } }.toMap(), names) {
        value = names.mapNotNull { name -> (safariArt[name] ?: decodeAsset("files/$name.png")?.also { safariArt[name] = it })?.let { name to it } }.toMap()
    }
    return art
}

@Composable
private fun rememberMons(park: SafariPark, buddy: Pair<Int, Boolean>?, extras: List<Int>, families: Map<Int, SafariFamily>?): Map<MonKey, Strip> {
    val wanted = remember(park.plots, park.shiny, park.grown, park.jobs, buddy, extras, families) {
        (park.plots.values.mapNotNull { it.resident }.map { formOf(park, it) to (it in park.shiny) } +
            SafariWorker.entries.map { formOf(park, it) to false } + extras.map { Dex.defaultForm(it).id to false } +
            families.orEmpty().values.flatMap { family -> family.animals.map { Dex.defaultForm(it.species).id to it.shiny } } + listOfNotNull(buddy)).distinct()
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
    val step = (seconds / STEP_SECONDS).toInt() % 4
    val frame = when (pose.facing) {
        SpriteAction.WALK_DOWN -> GUEST_DOWN[step]
        SpriteAction.WALK_UP -> GUEST_UP[step]
        SpriteAction.WALK_SIDE -> GUEST_SIDE[step]
        else -> GUEST_BACK
    }
    val x = pose.x.toInt()
    scale(if (pose.facing == SpriteAction.WALK_SIDE && pose.dx > 0) -1f else 1f, 1f, Offset(x.toFloat(), pose.y)) {
        drawImage(image, IntOffset(frame * GUEST_CELL, 0), IntSize(GUEST_CELL, image.height), IntOffset(x - GUEST_CELL / 2, pose.y.toInt() - image.height), IntSize(GUEST_CELL, image.height), filterQuality = FilterQuality.None)
    }
}

private fun DrawScope.plotArt(image: ImageBitmap, plot: Int, seconds: Float) {
    val wide = HOME_WIDTH * CELL
    val frame = (seconds / ANIMATION_SECONDS).toInt() % (image.width / wide).coerceAtLeast(1)
    drawImage(image, IntOffset(frame * wide, 0), IntSize(wide, image.height), IntOffset(left(plot) * CELL, top(plot) * CELL), IntSize(wide, image.height), filterQuality = FilterQuality.None)
}

private fun DrawScope.grassRow(image: ImageBitmap, plot: Int, row: Int) =
    drawImage(image, IntOffset(0, row * CELL), IntSize(image.width, CELL), IntOffset(left(plot) * CELL, (top(plot) + row) * CELL), IntSize(image.width, CELL), filterQuality = FilterQuality.None)

private fun wading(park: SafariPark, pose: Pose): Boolean {
    val plot = plotAt(Offset(pose.x, pose.y)) ?: return false
    if (park.plots[plot]?.place != SafariPlace.POND) return false
    val x = pose.x / CELL - left(plot)
    val y = pose.y / CELL - top(plot)
    return x >= 1f && x <= HOME_WIDTH - 1f && y >= 1.5f && y <= HOME_HEIGHT - 2f
}

private fun buddyMood(park: SafariPark, plot: Int): String = when (park.plots[plot]?.place) {
    SafariPlace.LOOKOUT, SafariPlace.PHOTO -> "wonder"
    SafariPlace.STALL, SafariPlace.POND -> "alert"
    else -> "smile"
}

private fun buddyPose(route: Route, seconds: Float, still: Boolean): Pose? {
    return if (still) route.still(seconds) else route.at(seconds % route.ends)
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
    buddy: Pair<Int, Boolean>?, visit: Route, walks: Map<SafariResident, Walk>, greeted: Float, clock: Float, seconds: Float, still: Boolean,
    friend: SafariGuestFriend?, friendTour: Route, sight: Sight, gifts: List<Int>, riders: Set<SafariResident>,
    families: Map<Int, SafariFamily>?, liveRoutes: List<Route>,
) {
    val moving = if (still) 0f else clock
    art["safari/park"]?.let { pixels(it, 0f, 0f) }
    for (plot in 0 until Safari.PLOTS) art["safari/" + homeArt(park, plot)]?.let { plotArt(it, plot, moving) }
    val layers = mutableListOf<Pair<Float, () -> Unit>>()
    for (plot in 0 until Safari.PLOTS) art["safari/${homeArt(park, plot)}_front"]?.let { cover ->
        for (row in 1 until HOME_HEIGHT - 1) layers += (top(plot) + row + 1f) * CELL to { grassRow(cover, plot, row) }
    }
    var emote: Pair<Pose, String>? = null
    fun mon(id: Int, shiny: Boolean, pose: Pose, beat: Float) {
        val strip = mons[MonKey(id, shiny, pose.facing)] ?: mons[MonKey(id, shiny, SpriteAction.IDLE)] ?: return
        layers += pose.y to {
            clipRect(bottom = if (wading(park, pose)) pose.y - WADE else MAP_HEIGHT.toFloat(), left = 0f, top = 0f, right = MAP_WIDTH + 2f * MAP_EDGE) {
                onFoot(strip, if (still) 0f else clock + beat, pose.x, pose.y, pose.facing == SpriteAction.WALK_SIDE && pose.dx < 0)
            }
        }
    }
    fun item(name: String, x: Float, y: Float) { art["items/$name"]?.let { layers += y to { pixels(it, x - it.width / 2f, y - it.height * 0.85f) } } }

    val away = day?.troubles?.filter { it.job == SafariJob.WANDER && (day.waits(it) || day.helping(it)) }.orEmpty()
    park.plots.forEach { (plot, here) ->
        val resident = here.resident
        if (resident != null && families != null) {
            val animals = families[plot]?.animals.orEmpty()
            animals.forEachIndexed { who, animal ->
                resting(plot, who, animals.size, walks[resident].takeIf { who == 0 }, clock, still)?.let { pose ->
                    mon(Dex.defaultForm(animal.species).id, animal.shiny, pose, who * 0.4f)
                }
            }
        } else if (resident != null) {
            val form = formOf(park, resident)
            val many = crowd(Safari.draw(park, resident))
            val out = away.firstOrNull { it.plot == plot }
            repeat(many) { who -> if (who > 0 || out == null) resting(plot, who, many, walks[resident], clock, still)?.let { pose ->
                mon(form, resident in park.shiny, pose, who * 0.4f)
                if (who == many - 1 && day != null && resident in riders) art["safari/guest_${LOOKS[(plot + park.day) % LOOKS.size]}"]?.let { image ->
                    layers += pose.y + 0.5f to { guest(image, Pose(pose.x, pose.y - RIDE_LIFT, pose.dx, pose.dy), seconds) }
                }
            } }
            if (out != null) {
                val at = spotOf(out)
                val door = homePoint(plot, 0, many)
                val spent = out.sentAt?.let { seconds - it / 1000f } ?: 0f
                mon(form, resident in park.shiny, if (still || spent < GO_SECONDS) Pose(at.x, at.y) else along(at, door, (spent - GO_SECONDS) / (BACK_SECONDS - GO_SECONDS)), 0f)
            }
        }
        if (here.place == SafariPlace.STALL) item("moomoo-milk", (left(plot) + 6.6f) * CELL, (top(plot) + 5) * CELL + 8f)
    }
    park.egg?.let { item("mystery-egg", middle(it.plot), (top(it.plot) + 5) * CELL + 12f) }
    if (day == null) {
        liveRoutes.forEachIndexed { i, route ->
            val time = (clock + i * ARRIVE_SECONDS) % route.ends
            val pose = (if (still) route.still(time) else route.at(time)) ?: return@forEachIndexed
            art["safari/guest_${LOOKS[i % LOOKS.size]}"]?.let { image -> layers += pose.y to { guest(image, pose, clock) } }
        }
        if (buddy != null && park.plots.isNotEmpty()) buddyPose(visit, clock, still)?.let { pose ->
            mon(buddy.first, buddy.second, pose, 0f)
            val stop = visit.stops.firstOrNull { clock % visit.ends in it.from..it.from + EMOTE_SECONDS }
            if (clock - greeted in 0f..EMOTE_SECONDS) emote = pose to "smile" else if (stop != null && !still) emote = pose to buddyMood(park, stop.plot)
        }
        if (park.plots.values.any { it.place == SafariPlace.STALL }) {
            baseOf(SafariWorker.CHANSEY, park).let { mon(formOf(park, SafariWorker.CHANSEY), false, Pose(it.x, it.y), 0f) }
            if (SafariCourier.PIDGEY !in park.trips) baseOf(SafariWorker.PIDGEY, park).let { mon(formOf(park, SafariWorker.PIDGEY), false, Pose(it.x, it.y), 0.3f) }
        }
        gifts.forEachIndexed { i, species -> mon(Dex.defaultForm(species).id, false, Pose(GIFT_SPOTS[i].x, GIFT_SPOTS[i].y), i * 0.5f) }
    } else {
        SafariWorker.entries.filter { it != SafariWorker.PIDGEY || day.troubles.any { t -> t.job == SafariJob.ORDER } }.forEach { worker ->
            val pose = workerPose(worker, park, day, seconds, still)
            mon(formOf(park, worker), false, pose, 0f)
            if (worker == SafariWorker.PIDGEY && pose.dx != 0f) item("moomoo-milk", pose.x, pose.y + 6f)
        }
        day.troubles.filter { it.plot >= 0 }.filter { day.waits(it) || day.helping(it) && seconds - (it.sentAt ?: 0) / 1000f < DONE_SECONDS }.forEach { t ->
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
                if (buddy != null) {
                    mon(buddy.first, buddy.second, pose, 0f)
                    val stop = route.stops.firstOrNull { seconds in it.from..it.from + EMOTE_SECONDS }
                    if (clock - greeted in 0f..EMOTE_SECONDS) emote = pose to "smile" else if (stop != null) emote = pose to buddyMood(park, stop.plot)
                }
                return@forEachIndexed
            }
            art["safari/guest_${LOOKS[(day.seed % LOOKS.size).toInt().let { abs(it) + i } % LOOKS.size]}"]?.let { image -> layers += pose.y to { guest(image, pose, seconds + i * 0.1f) } }
        }
    }
    friend?.let { guest -> buddyPose(friendTour, clock, still)?.let { mon(Dex.defaultForm(guest.species).id, false, it, 0.2f) } }
    sight.visitor?.let { visitor ->
        visitorPose(park, visitor, sight.foundAt?.let { clock - it })?.let { pose ->
            val disguise = if (visitor == ParkVisitor.DITTO && sight.foundAt == null) Safari.homes(park).firstOrNull()?.let { park.plots.getValue(it).resident } else null
            mon(disguise?.let { formOf(park, it) } ?: Dex.defaultForm(visitor.species).id, false, pose, 0.6f)
        }
    }
    layers.sortedBy { it.first }.forEach { it.second() }
    if (day == null) Safari.homes(park).filter { Safari.mood(park, it) < UNHAPPY }.forEach { plot ->
        art["safari/emote_wonder"]?.let { pixels(it, left(plot) * CELL + 2f, top(plot) * CELL + 2f) }
    }
    if (day == null) gifts.indices.forEach { i ->
        art["safari/emote_smile"]?.let { pixels(it, GIFT_SPOTS[i].x - it.width / 2f, GIFT_SPOTS[i].y - 40f) }
    }
    emote?.let { (pose, mood) -> art["safari/emote_$mood"]?.let { pixels(it, pose.x - it.width / 2f, pose.y - 40f) } }
    if (day != null) routes.dropLast(1).forEach { route ->
        val stop = route.stops.firstOrNull { it.asks && seconds in it.from..it.from + BUBBLE_SECONDS } ?: return@forEach
        val here = park.plots[stop.plot] ?: return@forEach
        val y = stop.y - 25f
        val resident = here.resident
        if (resident != null) mons[MonKey(formOf(park, resident), resident in park.shiny, SpriteAction.IDLE)]?.let { s ->
            bubble(stop.x, y, s.animation.width.toFloat(), s.animation.height.toFloat()) { x, foot -> onFoot(s, 0f, x, foot, false) }
        } else if (here.place == SafariPlace.STALL) art["items/moomoo-milk"]?.let { milk ->
            bubble(stop.x, y, 16f, 24f) { x, foot -> pixels(milk, x - milk.width / 2f, foot - milk.height + 3) }
        }
    }
}

@Composable
internal fun SafariMap(
    park: SafariPark, day: SafariDay?, clock: State<Float>, dayTime: () -> Float, still: Boolean, buddy: Pair<Int, Boolean>?,
    friend: SafariGuestFriend?, selected: Int?, moving: Boolean, scroll: ScrollState, modifier: Modifier, onPlot: (Int) -> Unit, onBuddy: () -> Unit, onTrouble: (Int) -> Unit,
    gifts: List<Int> = emptyList(), onGift: () -> Unit = {}, locks: Map<Int, Int> = emptyMap(), page: Int,
    families: Map<Int, SafariFamily>? = null, liveGuests: Int = 0,
) {
    val art = rememberSafariArt(park)
    val visitor = remember(park.day, park.seed, page) { if (page == 0) Safari.visitor(park) else null }
    val riders = park.rides.filter { Safari.offersRides(park, it) }.toSet()
    var found by remember(park.day) { mutableStateOf<Float?>(null) }
    var said by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(said) { if (said != null) { delay(SAID_MILLIS); said = null } }
    val mons = rememberMons(park, buddy, listOfNotNull(friend?.species, visitor?.species) + gifts, families)
    val friendTour = remember(park.plots) { route(park, Random(park.seed * 31 + park.day + FRIEND_KEY), 0f) }
    val tours = remember(day?.seed) { day?.let { routes(park, it) }.orEmpty() }
    val liveRoutes = remember(park.plots, park.seed, liveGuests) {
        if (park.plots.isNotEmpty()) List(liveGuests.coerceIn(0, 3)) { route(park, Random(park.seed * 37 + it), 0f) } else emptyList()
    }
    val visit = remember(park.plots) { route(park, Random(park.seed * 31 + park.day + BUDDY_KEY), 0f) }
    val arrivals = remember { SafariArrivals() }
    val walks = remember(page, park.plots) { arrivals.see(page, park, Snapshot.withoutReadObservation { clock.value }) }
    var greeted by remember { mutableFloatStateOf(-EMOTE_SECONDS * 2) }
    val accent = Module.WORLD.look.accent
    BoxWithConstraints(modifier.clipToBounds().background(Pixel.Meadow)) {
        val wide = maxWidth / MAP_WIDTH
        val whole = maxHeight / (MAP_HEIGHT - TREES)
        val unit = if (day == null && selected == null && whole < wide && whole >= wide * FIT_LEAST) whole else wide
        val unitPx = with(LocalDensity.current) { unit.toPx() }
        LaunchedEffect(selected, scroll.viewportSize, scroll.maxValue) {
            val trees = (TREES * unitPx).toInt()
            val wanted = if (selected == null) trees else maxOf(trees, ((top(selected) + HOME_HEIGHT + 0.5f) * CELL * unitPx).toInt() - scroll.viewportSize)
            scroll.animateScrollTo(minOf(wanted, scroll.maxValue, if (selected == null) scroll.maxValue else (top(selected) * CELL * unitPx).toInt()))
        }
        Box(Modifier.align(Alignment.TopCenter).width(unit * MAP_WIDTH).verticalScroll(scroll)) {
            Canvas(Modifier.size(unit * MAP_WIDTH, unit * MAP_HEIGHT)) {
                val seconds = dayTime()
                withTransform({ scale(unitPx, unitPx, Offset.Zero); translate(-MAP_EDGE.toFloat(), 0f) }) {
                    park(park, day, art, mons, tours, buddy, visit, walks, greeted, clock.value, seconds, still, friend, friendTour, Sight(park, visitor, found), gifts, riders, families, liveRoutes)
                    for (plot in 0 until Safari.PLOTS) if (plot == selected || moving) drawRect(
                        accent, Offset(left(plot) * CELL.toFloat(), top(plot) * CELL.toFloat()), Size(HOME_WIDTH * CELL.toFloat(), HOME_HEIGHT * CELL.toFloat()),
                        alpha = if (plot == selected) 1f else DIM, style = Stroke(if (plot == selected) 2f else 1f),
                    )
                }
            }
            if (day == null) for (plot in 0 until Safari.PLOTS) PlotKey(park, plot, unit, locks[plot]) { onPlot(plot) }
            else day.troubles.forEachIndexed { i, t -> if (t.plot >= 0 && day.waits(t)) TroubleMark(park, t, unit, day.busy(t.job.worker)) { onTrouble(i) } }
            if (day == null) gifts.forEachIndexed { i, species ->
                WalkerKey("A gift from ${Dex.species(species).name}", unit, { Pose(GIFT_SPOTS[i].x, GIFT_SPOTS[i].y) }, onGift)
            }
            if (friend != null && park.plots.isNotEmpty()) WalkerKey("A visitor", unit, { buddyPose(friendTour, clock.value, still) }) { said = "Visiting from ${friend.from}" }
            if (visitor != null && found == null) visitorSpot(park, visitor)?.let { spot ->
                val name = if (visitor == ParkVisitor.DITTO) "Someone odd" else Dex.species(visitor.species).name
                WalkerKey(name, unit, { Pose(spot.x, spot.y) }) { found = clock.value; said = visitor.line }
            }
            if (buddy != null && park.plots.isNotEmpty()) WalkerKey("Your buddy", unit, { if (day == null) buddyPose(visit, clock.value, still) else tours.lastOrNull()?.let { if (still) it.still(dayTime()) else { clock.value; it.at(dayTime()) } } }) {
                greeted = clock.value
                onBuddy()
            }
            park.plots.forEach { (plot, here) ->
                if (here.resident in park.shiny) Box(
                    Modifier.offset(unit * ((left(plot) + HOME_WIDTH) * CELL - MAP_EDGE) - Sizes.IconS, unit * (top(plot) * CELL)).size(Sizes.IconS)
                        .background(Pixel.Outline).border(Sizes.Hairline, Pixel.Yellow).clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) { SafariStar(Pixel.Yellow, Spacing.L) }
            }
        }
        said?.let {
            Text(
                it, Modifier.align(Alignment.TopCenter).padding(Spacing.M).background(Pixel.Outline).border(Sizes.Line, Color.White).padding(Spacing.M),
                style = MaterialTheme.typography.bodyMedium, color = Color.White,
            )
        }
    }
}

@Composable
internal fun SafariStar(color: Color, size: Dp, modifier: Modifier = Modifier) {
    val star by produceState(safariArt["safari/star"]) { value = safariArt["safari/star"] ?: decodeAsset("files/safari/star.png")?.also { safariArt["safari/star"] = it } }
    Box(modifier.size(size)) {
        star?.let { Image(it, null, Modifier.fillMaxSize(), colorFilter = ColorFilter.tint(color), filterQuality = FilterQuality.None) }
    }
}

@Composable
private fun WalkerKey(label: String, unit: Dp, pose: () -> Pose?, onClick: () -> Unit) {
    Box(
        Modifier.offset {
            pose()?.let { IntOffset((unit * (it.x - MAP_EDGE) - Spacing.Target / 2).roundToPx(), (unit * it.y - Spacing.Target * 0.75f).roundToPx()) }
                ?: IntOffset(-Spacing.Target.roundToPx() * 2, 0)
        }.size(Spacing.Target).semantics { contentDescription = label }
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
    )
}

@Composable
private fun BoxScope.PlotKey(park: SafariPark, plot: Int, unit: Dp, opensAt: Int?, onClick: () -> Unit) {
    val here = park.plots[plot]
    val resident = here?.resident
    val unhappy = if (resident != null && Safari.mood(park, plot) < UNHAPPY) ", unhappy" else ""
    val name = if (resident != null) "${Dex.species(Safari.species(park, resident)).name}'s home$unhappy${if (park.egg?.plot == plot) ", with an egg" else ""}" else here?.place?.label ?: opensAt?.let { "Opens at $it stars" } ?: "Free plot"
    Box(
        Modifier.offset(unit * (left(plot) * CELL - MAP_EDGE), unit * (top(plot) * CELL)).size(unit * (HOME_WIDTH * CELL), unit * (HOME_HEIGHT * CELL))
            .semantics { contentDescription = name }.clickable(enabled = opensAt == null, interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (here == null) Box(Modifier.size(Spacing.Target).background(Pixel.Outline).border(Sizes.Line, Color.White), contentAlignment = Alignment.Center) { Glyph(if (opensAt == null) "plus" else "lock", Color.White) }
    }
}

@Composable
private fun TroubleMark(park: SafariPark, trouble: SafariTrouble, unit: Dp, busy: Boolean, onClick: () -> Unit) {
    val at = markOf(trouble)
    val who = park.plots[trouble.plot]?.resident?.takeIf { trouble.job != SafariJob.TIDY && trouble.job != SafariJob.QUEUE }?.let { ", " + Dex.species(it.species).name }.orEmpty()
    val x = (unit * (at.x - MAP_EDGE) - Spacing.Target / 2).coerceIn(0.dp, unit * MAP_WIDTH - Spacing.Target)
    val helper = Dex.defaultForm(Safari.species(park, trouble.job.worker)).id
    Box(
        Modifier.offset(x, unit * at.y - Spacing.Target / 2).size(Spacing.Target).semantics { contentDescription = trouble.job.label + who }
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.alpha(if (busy) DIM else 1f).background(Pixel.GateTake).padding(Spacing.Tight).clearAndSetSemantics {}) {
            Portrait(helper, false, "", size = Sizes.IconL, framed = false)
        }
    }
}
