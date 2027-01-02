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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.pokeplan.core.dex.Dex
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
import app.pokeplan.world.SafariAsk
import app.pokeplan.world.SafariComforts
import app.pokeplan.world.SafariCourier
import app.pokeplan.world.SafariFamilies
import app.pokeplan.world.SafariFamily
import app.pokeplan.world.SafariPark
import app.pokeplan.world.SafariPlace
import app.pokeplan.world.SafariResident
import app.pokeplan.world.SafariThing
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
private const val ANIMATION_SECONDS = 0.27f
private const val ARRIVE_SPEED = 110f
private const val FILE_SECONDS = 0.45f
private const val WADE = 6f
private const val EMOTE_SECONDS = 2.5f
private const val BUDDY_KEY = 7919L
private const val FRIEND_KEY = 3571L
private const val SAID_MILLIS = 3_000L
private const val FIT_LEAST = 0.8f
private const val LEAVE_SPEED = 60f
private const val RIDE_LIFT = 14f
private const val RIDE_SPEED = 30f
private const val RIDE_MARGIN = 14f
private const val RIDE_LANE = 4.8f
private const val BEHIND_TOP = 30f
private const val BEHIND_SHARE = 0.3f

internal class SafariGuestFriend(val species: Int, val from: String)
private const val GUEST_GAP = 18f
private const val CROWD_MOST = 12
private const val CROWD_START = 3L
private const val ROUND_GAP = 20f
private const val STAY_SECONDS = 6f
private const val RESIDENT_SPEED = 20f
private const val STROLL_SECONDS = 5.5f
private const val SHINY_PULL = 3
private const val DIM = 0.55f
private const val TREES = 44

private val CALLERS = listOf(25, 39, 52, 175, 194, 1, 35, 4, 172, 7)
private val FACINGS = listOf(SpriteAction.IDLE, SpriteAction.WALK_SIDE, SpriteAction.WALK_DOWN, SpriteAction.WALK_UP)

private val THING_SPOTS = listOf(1.8f, 4.5f, 7.2f)
private const val TOY_SPOT = 0.9f
private val EMOTES = listOf("alert", "smile", "wonder")

private val safariArt = BitmapCache(12 * 1024 * 1024)

private data class MonKey(val species: Int, val shiny: Boolean, val facing: SpriteAction)

private class Pose(val x: Float, val y: Float, val dx: Float = 0f, val dy: Float = 0f) {
    val moving: Boolean get() = dx != 0f || dy != 0f
    val facing: SpriteAction get() = if (!moving) SpriteAction.IDLE else if (abs(dx) >= abs(dy)) SpriteAction.WALK_SIDE else if (dy > 0) SpriteAction.WALK_DOWN else SpriteAction.WALK_UP
}

private class Stop(val from: Float, val until: Float, val plot: Int, val x: Float, val y: Float)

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
        stops += Stop(now, now + STAY_SECONDS, plot, x, y)
        now += STAY_SECONDS
        points += Triple(x, y, now)
        go(aisle, y)
    }
    go(aisle, GATE)
    return Route(points, stops)
}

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

internal class SafariGuest(val id: Long, val since: Float)

internal class SafariCrowd {
    private var seen: Long? = null
    private var here: List<SafariGuest> = emptyList()

    fun see(open: Boolean, guests: Long, now: Float): List<SafariGuest> {
        val before = seen
        seen = guests
        if (before == null || guests - before !in 0..CROWD_START) {
            here = if (!open) emptyList() else (maxOf(1, guests - CROWD_START + 1)..guests).map { SafariGuest(it, now - (guests - it + 1) * GUEST_GAP) }
        } else here = (here + (before + 1..guests).map { SafariGuest(it, now) }).takeLast(CROWD_MOST)
        return here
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

private fun baseOf(worker: SafariWorker, park: SafariPark): Offset {
    val stall = park.plots.filterValues { it.place == SafariPlace.STALL }.keys.minOrNull()
    return when (worker) {
        SafariWorker.CHANSEY -> if (stall != null) Offset((left(stall) + 1.6f) * CELL, (top(stall) + 5) * CELL + 10f) else Offset(AISLE + 16f, lane(6))
        SafariWorker.MACHOP -> Offset(AISLE + 14f, lane(4))
        SafariWorker.GROWLITHE -> Offset(AISLE - 34f, lane(2))
        SafariWorker.PIDGEY -> if (stall != null) Offset((left(stall) + 3.4f) * CELL, (top(stall) + 5) * CELL + 12f) else Offset(AISLE, lane(0))
    }
}

private val GIFT_SPOTS = listOf(Offset(AISLE - 16f, GATE - 62f), Offset(AISLE + 18f, lane(2) + 2f), Offset(AISLE - 18f, lane(4) + 2f))

internal fun strollPoint(plot: Int, who: Int, of: Int, slot: Int): Offset {
    val random = Random(plot * 7_919 + who * 104_729 + slot * 31)
    val rows = if (of > 8) 3 else if (of > 3) 2 else 1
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

internal fun rideAt(plot: Int, seconds: Float): Pair<Offset, Boolean> {
    val from = (left(plot) + 1) * CELL + RIDE_MARGIN
    val wide = (HOME_WIDTH - 2) * CELL - 2 * RIDE_MARGIN
    val gone = (seconds * RIDE_SPEED).mod(2 * wide)
    return Offset(from + if (gone < wide) gone else 2 * wide - gone, (top(plot) + RIDE_LANE) * CELL) to (gone < wide)
}

internal fun behindRide(plot: Int, y: Float): Float = top(plot) * CELL + BEHIND_TOP + (y - (top(plot) + 2) * CELL) * BEHIND_SHARE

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
    val things = park.plots.values.mapNotNull { it.resident }.flatMap { resident -> SafariComforts.of(park, resident).let { it.things + listOfNotNull(it.toy) } }.toSet()
    val names = remember(park.plots, park.levels, things) {
        val homes = (0 until Safari.PLOTS).map { homeArt(park, it) }.toSet()
        homes.map { "safari/$it" }.toSet() + homes.filter(::grassy).map { "safari/${it}_front" } + "safari/park" +
            things.map { it.art } + EMOTES.map { "safari/emote_$it" } + "items/mystery-egg" + "items/moomoo-milk"
    }
    val art by produceState(names.mapNotNull { n -> safariArt[n]?.let { n to it } }.toMap(), names) {
        value = names.mapNotNull { name -> (safariArt[name] ?: decodeAsset("files/$name.png")?.also { safariArt[name] = it })?.let { name to it } }.toMap()
    }
    return art
}

@Composable
private fun rememberMons(park: SafariPark, buddy: Pair<Int, Boolean>?, extras: List<Int>, families: Map<Int, SafariFamily>): Map<MonKey, Strip> {
    val wanted = remember(park.plots, park.shiny, park.grown, park.jobs, buddy, extras, families) {
        (park.plots.values.mapNotNull { it.resident }.map { formOf(park, it) to (it in park.shiny) } +
            SafariWorker.entries.map { formOf(park, it) to false } + extras.map { Dex.defaultForm(it).id to false } +
            families.values.flatMap { family -> family.animals.map { it.look.id to it.shiny } } + listOfNotNull(buddy)).distinct()
    }
    val strips by produceState(emptyMap<MonKey, Strip>(), wanted) {
        value = wanted.flatMap { (id, shiny) -> FACINGS.mapNotNull { facing -> strip(id, facing, shiny)?.let { MonKey(id, shiny, facing) to it } } }.toMap()
    }
    return strips
}

private fun DrawScope.pixels(image: ImageBitmap, x: Float, y: Float) =
    drawImage(image, IntOffset.Zero, IntSize(image.width, image.height), IntOffset(x.toInt(), y.toInt()), IntSize(image.width, image.height), filterQuality = FilterQuality.None)

private fun DrawScope.onFoot(s: Strip, seconds: Float, x: Float, y: Float, mirror: Boolean) = stand(s, seconds, x.toInt().toFloat(), y.toInt() - s.animation.height * 0.25f, 1, mirror = mirror)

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

private fun DrawScope.park(
    park: SafariPark, families: Map<Int, SafariFamily>, art: Map<String, ImageBitmap>, mons: Map<MonKey, Strip>, crowd: List<Pair<SafariGuest, Route>>,
    rounds: Map<SafariWorker, Route>, buddy: Pair<Int, Boolean>?, visit: Route, walks: Map<SafariResident, Walk>, greeted: Float, clock: Float, still: Boolean,
    friend: SafariGuestFriend?, friendTour: Route, sight: Sight, gifts: List<Int>, riders: Set<SafariResident>, ask: SafariAsk?,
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
    fun caller(look: Long, pose: Pose, lift: Float = 0f) {
        val id = Dex.defaultForm(CALLERS[(look % CALLERS.size).toInt()]).id
        val strip = mons[MonKey(id, false, if (pose.moving) pose.facing else SpriteAction.WALK_UP)] ?: return
        layers += pose.y + lift / MAP_HEIGHT to {
            onFoot(strip, if (pose.moving && lift == 0f) moving else 0f, pose.x, pose.y - lift, pose.facing == SpriteAction.WALK_SIDE && pose.dx < 0)
        }
    }
    fun thing(thing: SafariThing, x: Float, y: Float) { art[thing.art]?.let { layers += y to { pixels(it, x - it.width / 2f, y - it.height) } } }

    park.plots.forEach { (plot, here) ->
        val resident = here.resident
        if (resident != null) {
            val comfort = SafariComforts.of(park, resident)
            comfort.things.forEachIndexed { i, it -> thing(it, (left(plot) + THING_SPOTS[i]) * CELL, (top(plot) + 1) * CELL + 6f) }
            comfort.toy?.let { thing(it, (left(plot) + TOY_SPOT) * CELL, (top(plot) + 5) * CELL + 14f) }
            val animals = families[plot]?.let(SafariFamilies::faces).orEmpty().map { it.first }
            animals.forEachIndexed { who, animal ->
                val rides = who == 0 && resident in riders
                val place = if (rides) rideAt(plot, if (still) 0f else clock).let { (at, right) -> Pose(at.x, at.y, if (right) 1f else -1f) }
                else resting(plot, who, animals.size, walks[resident].takeIf { who == 0 }, clock, still)
                    ?.let { if (who > 0 && resident in park.rides) Pose(it.x, behindRide(plot, it.y), it.dx, it.dy * BEHIND_SHARE) else it }
                place?.let { pose ->
                    mon(animal.look.id, animal.shiny, pose, who * 0.4f)
                    if (rides) caller(plot.toLong(), pose, RIDE_LIFT)
                }
            }
        }
        if (here.place == SafariPlace.STALL) item("moomoo-milk", (left(plot) + 6.6f) * CELL, (top(plot) + 5) * CELL + 8f)
    }
    park.egg?.let { item("mystery-egg", middle(it.plot), (top(it.plot) + 5) * CELL + 12f) }
    crowd.forEach { (guest, route) -> if (clock <= route.ends) (if (still) route.still(clock) else route.at(clock))?.let { caller(guest.id, it) } }
    if (buddy != null && park.plots.isNotEmpty()) buddyPose(visit, clock, still)?.let { pose ->
        mon(buddy.first, buddy.second, pose, 0f)
        val stop = visit.stops.firstOrNull { clock % visit.ends in it.from..it.from + EMOTE_SECONDS }
        if (clock - greeted in 0f..EMOTE_SECONDS) emote = pose to "smile" else if (stop != null && !still) emote = pose to buddyMood(park, stop.plot)
    }
    rounds.entries.forEachIndexed { i, (worker, route) -> buddyPose(route, clock + (i + 1) * ROUND_GAP, still)?.let { mon(formOf(park, worker), false, it, i * 0.2f) } }
    baseOf(SafariWorker.CHANSEY, park).let { mon(formOf(park, SafariWorker.CHANSEY), false, Pose(it.x, it.y), 0f) }
    if (SafariCourier.PIDGEY !in park.trips) baseOf(SafariWorker.PIDGEY, park).let { mon(formOf(park, SafariWorker.PIDGEY), false, Pose(it.x, it.y), 0.3f) }
    gifts.forEachIndexed { i, species -> mon(Dex.defaultForm(species).id, false, Pose(GIFT_SPOTS[i].x, GIFT_SPOTS[i].y), i * 0.5f) }
    friend?.let { guest -> buddyPose(friendTour, clock, still)?.let { mon(Dex.defaultForm(guest.species).id, false, it, 0.2f) } }
    sight.visitor?.let { visitor ->
        visitorPose(park, visitor, sight.foundAt?.let { clock - it })?.let { pose ->
            val disguise = if (visitor == ParkVisitor.DITTO && sight.foundAt == null) Safari.homes(park).firstOrNull()?.let { families[it]?.animals?.firstOrNull() } else null
            mon(Dex.defaultForm(disguise?.species ?: visitor.species).id, disguise?.shiny == true, pose, 0.6f)
        }
    }
    layers.sortedBy { it.first }.forEach { it.second() }
    Safari.homes(park).forEach { plot ->
        val resident = park.plots.getValue(plot).resident
        val thought = when {
            resident == ask?.resident -> "alert"
            resident == park.picnic && SafariComforts.picnicking(park) -> "smile"
            Safari.mood(park, plot) < Safari.HAPPY -> "wonder"
            else -> return@forEach
        }
        art["safari/emote_$thought"]?.let { pixels(it, left(plot) * CELL + 2f, top(plot) * CELL + 2f) }
    }
    gifts.indices.forEach { i ->
        art["safari/emote_smile"]?.let { pixels(it, GIFT_SPOTS[i].x - it.width / 2f, GIFT_SPOTS[i].y - 40f) }
    }
    emote?.let { (pose, mood) -> art["safari/emote_$mood"]?.let { pixels(it, pose.x - it.width / 2f, pose.y - 40f) } }
}

@Composable
internal fun SafariMap(
    park: SafariPark, families: Map<Int, SafariFamily>, clock: State<Float>, still: Boolean, buddy: Pair<Int, Boolean>?,
    friend: SafariGuestFriend?, selected: Int?, moving: Boolean, scroll: ScrollState, modifier: Modifier, onPlot: (Int) -> Unit, onBuddy: () -> Unit,
    gifts: List<Int>, onGift: () -> String, locks: Map<Int, Int>, page: Int, pages: List<Int>, open: Boolean, guests: Long, ask: SafariAsk?,
) {
    val art = rememberSafariArt(park)
    val visitor = remember(park.day, park.seed, page) { if (page == 0) Safari.visitor(park) else null }
    val riders = if (open) park.rides.filter { Safari.offersRides(park, it) }.toSet() else emptySet()
    var found by remember(park.day) { mutableStateOf<Float?>(null) }
    var said by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(said) { if (said != null) { delay(SAID_MILLIS); said = null } }
    val mons = rememberMons(park, buddy, listOfNotNull(friend?.species, visitor?.species) + gifts + CALLERS, families)
    val friendTour = remember(park.plots) { route(park, Random(park.seed * 31 + park.day + FRIEND_KEY), 0f) }
    val rounds = remember(park.plots) {
        if (park.plots.isEmpty()) emptyMap() else listOf(SafariWorker.MACHOP, SafariWorker.GROWLITHE).associateWith { route(park, Random(park.seed * 43 + it.ordinal), 0f) }
    }
    val crowd = remember { SafariCrowd() }
    val paths = remember { mutableMapOf<Pair<Long, Int>, Route>() }
    val strollers = remember(open, guests, page, pages) {
        val here = crowd.see(open, guests, Snapshot.withoutReadObservation { clock.value })
        paths.keys.retainAll { (id, _) -> here.any { it.id == id } }
        here.filter { pages.isNotEmpty() && pages[(it.id % pages.size).toInt()] == page }
            .map { guest -> guest to paths.getOrPut(guest.id to page) { route(park, Random(park.seed * 37 + guest.id), guest.since) } }
    }
    val visit = remember(park.plots) { route(park, Random(park.seed * 31 + park.day + BUDDY_KEY), 0f) }
    val arrivals = remember { SafariArrivals() }
    val walks = remember(page, park.plots) { arrivals.see(page, park, Snapshot.withoutReadObservation { clock.value }) }
    var greeted by remember { mutableFloatStateOf(-EMOTE_SECONDS * 2) }
    val accent = Module.WORLD.look.accent
    BoxWithConstraints(modifier.clipToBounds().background(Pixel.Meadow)) {
        val wide = maxWidth / MAP_WIDTH
        val whole = maxHeight / (MAP_HEIGHT - TREES)
        val unit = if (selected == null && whole < wide && whole >= wide * FIT_LEAST) whole else wide
        val unitPx = with(LocalDensity.current) { unit.toPx() }
        LaunchedEffect(selected, scroll.viewportSize, scroll.maxValue) {
            val trees = (TREES * unitPx).toInt()
            val wanted = if (selected == null) trees else maxOf(trees, ((top(selected) + HOME_HEIGHT + 0.5f) * CELL * unitPx).toInt() - scroll.viewportSize)
            scroll.animateScrollTo(minOf(wanted, scroll.maxValue, if (selected == null) scroll.maxValue else (top(selected) * CELL * unitPx).toInt()))
        }
        Box(Modifier.align(Alignment.TopCenter).width(unit * MAP_WIDTH).verticalScroll(scroll)) {
            Canvas(Modifier.size(unit * MAP_WIDTH, unit * MAP_HEIGHT)) {
                withTransform({ scale(unitPx, unitPx, Offset.Zero); translate(-MAP_EDGE.toFloat(), 0f) }) {
                    park(park, families, art, mons, strollers, rounds, buddy, visit, walks, greeted, clock.value, still, friend, friendTour, Sight(park, visitor, found), gifts, riders, ask)
                    for (plot in 0 until Safari.PLOTS) if (plot == selected || moving) drawRect(
                        accent, Offset(left(plot) * CELL.toFloat(), top(plot) * CELL.toFloat()), Size(HOME_WIDTH * CELL.toFloat(), HOME_HEIGHT * CELL.toFloat()),
                        alpha = if (plot == selected) 1f else DIM, style = Stroke(if (plot == selected) 2f else 1f),
                    )
                }
            }
            for (plot in 0 until Safari.PLOTS) PlotKey(park, plot, unit, locks[plot]) { onPlot(plot) }
            gifts.forEachIndexed { i, species ->
                WalkerKey("A gift from ${Dex.species(species).name}", unit, { Pose(GIFT_SPOTS[i].x, GIFT_SPOTS[i].y) }) { said = onGift() }
            }
            if (friend != null && park.plots.isNotEmpty()) WalkerKey("A visitor", unit, { buddyPose(friendTour, clock.value, still) }) { said = "Visiting from ${friend.from}" }
            if (visitor != null && found == null) visitorSpot(park, visitor)?.let { spot ->
                val name = if (visitor == ParkVisitor.DITTO) "Someone odd" else Dex.species(visitor.species).name
                WalkerKey(name, unit, { Pose(spot.x, spot.y) }) { found = clock.value; said = visitor.line }
            }
            if (buddy != null && park.plots.isNotEmpty()) WalkerKey("Your buddy", unit, { buddyPose(visit, clock.value, still) }) {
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
internal fun SafariStar(color: Color, size: Dp, modifier: Modifier = Modifier) = SafariArt("safari/star", size, modifier, ColorFilter.tint(color))

@Composable
internal fun SafariArt(name: String, size: Dp, modifier: Modifier = Modifier, tint: ColorFilter? = null) {
    val image by produceState(safariArt[name], name) { value = safariArt[name] ?: decodeAsset("files/$name.png")?.also { safariArt[name] = it } }
    Box(modifier.size(size)) {
        image?.let { Image(it, null, Modifier.fillMaxSize(), colorFilter = tint, filterQuality = FilterQuality.None) }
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
    val happiness = if (resident != null) ", happiness ${Safari.mood(park, plot)} of ${Safari.MOOD_MOST}" else ""
    val name = if (resident != null) "${Dex.species(Safari.species(park, resident)).name}'s home$happiness${if (park.egg?.plot == plot) ", with an egg" else ""}" else here?.place?.label ?: opensAt?.let { "Opens at $it stars" } ?: "Free plot"
    Box(
        Modifier.offset(unit * (left(plot) * CELL - MAP_EDGE), unit * (top(plot) * CELL)).size(unit * (HOME_WIDTH * CELL), unit * (HOME_HEIGHT * CELL))
            .semantics { contentDescription = name }.clickable(enabled = opensAt == null, interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (here == null) Box(Modifier.size(Spacing.Target).background(Pixel.Outline).border(Sizes.Line, Color.White), contentAlignment = Alignment.Center) { Glyph(if (opensAt == null) "plus" else "lock", Color.White) }
    }
}
