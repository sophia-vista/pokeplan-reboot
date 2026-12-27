package app.pokeplan.ui.world

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.pokeplan.app.world.digCamp
import app.pokeplan.app.world.digSave
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.screens.LocalReduceMotion
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.DigCave
import app.pokeplan.world.DigFind
import app.pokeplan.world.DigHelper
import app.pokeplan.world.DigNote
import app.pokeplan.world.DigProgress
import app.pokeplan.world.DigSort
import app.pokeplan.world.DigSpot
import app.pokeplan.world.DigState
import app.pokeplan.world.DigStatus
import app.pokeplan.world.DigTool
import app.pokeplan.world.DigTunnel
import app.pokeplan.world.Underground
import app.pokeplan.world.Museum
import app.pokeplan.world.DeepSeam
import app.pokeplan.ui.screens.UpTo
import kotlin.math.roundToInt

private const val CELL = 16
private const val FLOOR_TILE = 6
private const val SAVE_HITS = 6
private const val SHAKE_MILLIS = 40
private const val SWING_MILLIS = 220
private const val LOW_WALL = 0.3f
private const val SHADE = 0.3f
private const val GLIMPSE = 0.55f
private const val CRACKS = 5
private const val CRACK_ALPHA = 0.4f
private const val LARGE_FONT = 1.2f

internal enum class DigPage(val title: String) { WALL("Underground"), CAMP("Underground"), MUSEUM("Museum"), SEAM("Deep seam"), BASE("Secret base") }

@Composable
internal fun UndergroundView(model: AppModel, onBack: () -> Unit, menu: @Composable () -> Unit) {
    var state by remember { mutableStateOf(model.data.world.dig) }
    var progress by remember { mutableStateOf(model.data.world.digProgress) }
    var page by remember { mutableStateOf(if (state?.status?.let { it == DigStatus.FALLEN } != false) DigPage.CAMP else DigPage.WALL) }
    var aiming by remember { mutableStateOf<DigHelper?>(null) }
    var last by remember { mutableStateOf<DigSpot?>(null) }
    var hits by remember { mutableStateOf(0) }
    var woke by remember { mutableStateOf(false) }
    val latest by rememberUpdatedState(state)
    fun keep(run: DigState) {
        val slept = !progress.giant
        state = model.store.digSave(run)
        progress = model.data.world.digProgress
        if (slept && progress.giant) { woke = true; model.confirmFeel(Sfx.UNLOCK) }
    }
    val foreground = rememberInForeground()
    LaunchedEffect(foreground) { if (!foreground) latest?.let(::keep) }
    DisposableEffect(Unit) {
        model.playing = true
        onDispose { model.playing = false; latest?.let { model.store.digSave(it) } }
    }

    fun take(next: DigState) {
        val old = state
        if (next == old) return
        state = next
        hits++
        when (next.note) {
            DigNote.CLEARED -> model.tap(Sfx.MISSION_SUCCESS)
            DigNote.FOUND -> { model.haptic(); model.tap(Sfx.ITEM_GET) }
            DigNote.FALLEN -> { model.haptic(); model.tap(Sfx.STORY_RUMBLE) }
            DigNote.ROCK, DigNote.HELPED -> model.haptic()
            else -> Unit
        }
        if (next.haul.size != old?.haul?.size || next.status != old.status || next.wall != old.wall || hits % SAVE_HITS == 0) keep(next)
    }

    fun strike(at: DigSpot) {
        val now = state?.takeIf { it.status == DigStatus.DIGGING } ?: return
        val helper = aiming
        last = at
        aiming = null
        take(if (helper != null) Underground.help(now, helper, at) else Underground.hit(now, progress, at))
    }

    fun call(helper: DigHelper) {
        val now = state ?: return
        if (Underground.aims(helper)) aiming = if (aiming == helper) null else helper else take(Underground.help(now, helper))
    }

    fun change(next: (DigProgress) -> DigProgress) {
        model.store.digCamp(next)
        progress = model.data.world.digProgress
        model.tap(Sfx.SELECT)
    }

    fun enter(run: DigState) {
        last = null
        woke = false
        take(run)
        page = DigPage.WALL
    }

    val now = state
    val wall = now?.takeIf { page == DigPage.WALL }
    val large = LocalDensity.current.fontScale > LARGE_FONT
    SectionScaffold(
        page.title, digLine(page, wall, progress), onBack = onBack, color = Pixel.Night, scroll = false, region = true,
        trailing = { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) { if (!large) SphereCount(progress.spheres); menu() } },
        headFoot = if (wall == null && !large) null else ({
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                if (large) SphereCount(progress.spheres)
                wall?.let { run ->
                    val share = run.holds.toFloat() / run.holdsMax
                    PixelBar(share, color = if (share < LOW_WALL) Pixel.Red else Pixel.Green, label = "Wall strength")
                }
            }
        }),
    ) {
        if (page == DigPage.MUSEUM || page == DigPage.SEAM || page == DigPage.BASE) UpTo { page = DigPage.CAMP }
        when {
            wall != null -> DigWall(
                wall, last, hits, aiming, progress, woke, onStrike = ::strike, onCall = ::call,
                onTool = { tool -> state = wall.copy(tool = tool); aiming = null; model.tap(Sfx.CURSOR) },
                onNext = { choice -> last = null; take(Underground.next(wall, progress, choice)) },
                onCamp = { keep(wall); page = DigPage.CAMP },
            )
            page == DigPage.MUSEUM -> DigMuseum(progress)
            page == DigPage.SEAM -> DigSeam(progress) { mods -> enter(Underground.dive(progress, model.store.nowMillis, mods)) }
            page == DigPage.BASE -> DigBase(progress, ::change)
            else -> DigCamp(
                progress, now?.takeIf { it.status != DigStatus.FALLEN },
                onDig = { enter(Underground.start(progress, model.store.nowMillis)) },
                onResume = { page = DigPage.WALL },
                onOpen = { page = it },
                onChange = ::change,
            )
        }
    }
}

private fun digLine(page: DigPage, wall: DigState?, progress: DigProgress): String = when {
    wall != null -> listOfNotNull(
        if (wall.deep) "Seam wall ${wall.wall}" else "Wall ${wall.wall}",
        wall.cave.label.takeIf { wall.cave != DigCave.EARTH },
        "${wall.haul.size} found",
    ).joinToString("   ")
    page == DigPage.MUSEUM -> "${Museum.exhibits.count { Museum.complete(progress, it) }} of ${Museum.exhibits.size} skeletons"
    page == DigPage.BASE -> "Your own corner"
    progress.best == 0 -> "No wall cleared yet"
    else -> "Best: wall ${progress.best}"
}

@Composable
private fun DigWall(
    state: DigState, last: DigSpot?, hits: Int, aiming: DigHelper?, progress: DigProgress, woke: Boolean,
    onStrike: (DigSpot) -> Unit, onCall: (DigHelper) -> Unit, onTool: (DigTool) -> Unit, onNext: (Int) -> Unit, onCamp: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = Spacing.S, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Box(Modifier.fillMaxWidth().weight(1f).border(Sizes.Line, Pixel.Outline).clipToBounds(), contentAlignment = Alignment.Center) {
            CaveBackdrop(state.cave, Modifier.matchParentSize())
            Box(Modifier.padding(Spacing.M)) { DigBoard(state, last, hits, onStrike) }
        }
        Text(
            when {
                aiming != null -> "Tap where ${name(aiming)} should strike."
                woke -> "Regigigas woke! It is in your PC."
                state.deep && DeepSeam.giantStirs(progress) -> "Something huge stirs. Clear wall ${DeepSeam.GIANT_WALL}."
                else -> message(state)
            },
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
        )
        when (state.status) {
            DigStatus.DIGGING -> {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    val owned = DigTool.entries.filter(progress::has)
                    owned.forEach { tool -> ToolKey(tool, tool == state.tool && aiming == null, owned.size > 2, Modifier.weight(1f)) { onTool(tool) } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    state.crew.forEach { helper -> HelperKey(helper, helper !in state.used, aiming == helper, state.wall, Modifier.weight(1f)) { onCall(helper) } }
                }
            }
            DigStatus.CLEARED -> {
                state.tunnels.forEachIndexed { i, tunnel -> TunnelKey(tunnel, i == 0) { onNext(i) } }
                PixelButton("Back to camp", onCamp, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
            }
            DigStatus.FALLEN -> PixelButton("Back to camp", onCamp, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
        }
    }
}

private fun name(helper: DigHelper): String = Dex.species(helper.species).name

private fun message(state: DigState): String {
    val left = state.buried.count { !it.found }
    return when (state.note) {
        DigNote.CLEARED -> "Wall cleared! Pick the next tunnel."
        DigNote.FALLEN -> "The wall fell. You keep ${state.haul.size} finds."
        DigNote.FOUND -> "You dug up ${state.haul.last().label}! $left left."
        DigNote.ROCK -> "Clang! That is solid rock."
        else -> if (state.cave == DigCave.EARTH) "$left still buried here." else "$left still buried. ${state.cave.catch}."
    }
}

@Composable
private fun DigBoard(state: DigState, last: DigSpot?, hits: Int, onStrike: (DigSpot) -> Unit) {
    val reduce = LocalReduceMotion.current
    val finds = remember(state.seed, state.wall) { state.buried.map { it.find }.distinct() }
    val names = remember(state.seed, state.wall) { state.rocks.map { it.rock.art } + listOf("wall", "tool_pick", "tool_hammer", "cracks", "sparkle") }
    val art by produceState(emptyMap<String, ImageBitmap>(), names) {
        value = names.distinct().mapNotNull { name -> loadDig(name)?.let { name to it } }.toMap()
    }
    val buried by produceState(emptyMap<DigFind, DigArt>(), finds) {
        value = finds.mapNotNull { find -> findArt(find)?.let { find to it } }.toMap()
    }
    val swing = remember { Animatable(0f) }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(hits) {
        if (last == null) return@LaunchedEffect
        swing.snapTo(1f)
        if (!reduce && state.tool == DigTool.HAMMER) for (push in listOf(1f, -1f, 0f)) shake.animateTo(push, tween(SHAKE_MILLIS))
        swing.animateTo(0f, tween(SWING_MILLIS))
    }
    val strike by rememberUpdatedState(onStrike)
    val left = state.buried.count { !it.found }
    val glint = Module.WORLD.look.accent
    Canvas(
        Modifier.aspectRatio(Underground.WIDTH / Underground.HEIGHT.toFloat()).border(Sizes.Line, Pixel.Outline).clipToBounds()
            .semantics { contentDescription = "Wall ${state.wall}, $left finds still buried" }
            .pointerInput(Unit) {
                detectTapGestures(onPress = { at ->
                    val cell = size.width / Underground.WIDTH.toFloat()
                    strike(DigSpot((at.x / cell).toInt().coerceIn(0, Underground.WIDTH - 1), (at.y / cell).toInt().coerceIn(0, Underground.HEIGHT - 1)))
                })
            },
    ) {
        val cell = size.width / Underground.WIDTH
        val wall = art["wall"] ?: return@Canvas
        translate(left = shake.value * cell / 8) {
            fun each(draw: (DigSpot) -> Unit) { for (y in 0 until Underground.HEIGHT) for (x in 0 until Underground.WIDTH) draw(DigSpot(x, y)) }
            fun tile(at: DigSpot, index: Int) = picture(wall, IntOffset(index * CELL, 0), IntSize(CELL, CELL), at.x.toFloat(), at.y.toFloat(), IntSize(CELL, CELL), cell)
            fun whole(image: ImageBitmap, at: DigSpot) = picture(image, IntOffset.Zero, IntSize(image.width, image.height), at.x.toFloat(), at.y.toFloat(), IntSize(image.width, image.height), cell)
            each { tile(it, FLOOR_TILE) }
            state.rocks.forEach { stone -> art[stone.rock.art]?.let { whole(it, stone.at) } }
            state.buried.forEach { b ->
                buried[b.find]?.let { a ->
                    val x = b.at.x + (b.find.rows.maxOf { it.length } * CELL - a.units.width) / 2f / CELL
                    val y = b.at.y + (b.find.rows.size * CELL - a.units.height) / 2f / CELL
                    picture(a.image, a.from, a.size, x, y, a.units, cell)
                }
            }
            each { at ->
                val depth = Underground.layer(state, at)
                if (depth > 0) tile(at, FLOOR_TILE - depth)
                val shade = Pixel.Night.copy(alpha = SHADE)
                if (at.y > 0 && Underground.layer(state, DigSpot(at.x, at.y - 1)) > depth) drawRect(shade, Offset(at.x * cell, at.y * cell), Size(cell, cell / 5))
                if (at.x > 0 && Underground.layer(state, DigSpot(at.x - 1, at.y)) > depth) drawRect(shade, Offset(at.x * cell, at.y * cell), Size(cell / 6, cell))
            }
            art["cracks"]?.let { cracks ->
                val worn = 1f - state.holds.toFloat() / state.holdsMax
                repeat((worn * CRACKS).toInt()) { i ->
                    picture(cracks, IntOffset.Zero, IntSize(cracks.width, cracks.height), Underground.WIDTH - (i + 1) * 2.75f, 0f, IntSize(cracks.width, cracks.height), cell, CRACK_ALPHA)
                }
            }
            state.buried.filter { it.shown && !it.found }.forEach { b ->
                val wide = b.find.rows.maxOf { it.length }
                val tall = b.find.rows.size
                drawRect(glint, Offset(b.at.x * cell, b.at.y * cell), Size(wide * cell, tall * cell), style = Stroke(Sizes.Line.toPx()))
                buried[b.find]?.let { a ->
                    val x = b.at.x + (wide * CELL - a.units.width) / 2f / CELL
                    val y = b.at.y + (tall * CELL - a.units.height) / 2f / CELL
                    picture(a.image, a.from, a.size, x, y, a.units, cell, GLIMPSE, ColorFilter.tint(glint))
                }
            }
            art["sparkle"]?.let { spark ->
                state.buried.filter { it.shown && !it.found }.forEach { b ->
                    val x = b.at.x + b.find.rows.maxOf { it.length } / 2f - 0.5f
                    val y = b.at.y + b.find.rows.size / 2f - 0.5f
                    picture(spark, IntOffset(0, CELL), IntSize(CELL, CELL), x, y, IntSize(CELL, CELL), cell)
                }
            }
            if (last != null && swing.value > 0f) art[state.tool.art]?.let { whole(it, last) }
        }
    }
}

private fun DrawScope.picture(image: ImageBitmap, from: IntOffset, size: IntSize, x: Float, y: Float, units: IntSize, cell: Float, alpha: Float = 1f, filter: ColorFilter? = null) {
    val left = (x * cell).roundToInt()
    val top = (y * cell).roundToInt()
    val right = ((x + units.width / CELL.toFloat()) * cell).roundToInt()
    val bottom = ((y + units.height / CELL.toFloat()) * cell).roundToInt()
    drawImage(image, from, size, IntOffset(left, top), IntSize(right - left, bottom - top), alpha = alpha, colorFilter = filter, filterQuality = FilterQuality.None)
}

@Composable
private fun ToolKey(tool: DigTool, on: Boolean, many: Boolean, modifier: Modifier, pick: () -> Unit) {
    val roomy = !many && LocalDensity.current.fontScale <= LARGE_FONT
    val key = modifier.semantics(mergeDescendants = true) { selected = on; stateDescription = tool.detail }.clickable(role = Role.Button, onClick = pick)
    KeyFrame(on, key) {
        if (many) Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            ToolPicture(tool, Sizes.IconL)
            Text(tool.label, style = MaterialTheme.typography.bodySmall)
        } else {
            ToolPicture(tool, Sizes.IconL)
            Column {
                Text(tool.label, style = MaterialTheme.typography.bodyMedium)
                if (roomy) Text(tool.detail, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            }
        }
    }
}

@Composable
private fun HelperKey(helper: DigHelper, ready: Boolean, on: Boolean, wall: Int, modifier: Modifier, call: () -> Unit) {
    KeyFrame(on, modifier.semantics { selected = on }.clickable(enabled = ready, role = Role.Button, onClick = call)) {
        AnimatedSprite(Dex.defaultForm(helper.species).id, false, "", size = Sizes.SpriteS, ground = 0.dp, fixedScale = 2, action = if (ready) SpriteAction.IDLE else SpriteAction.ATTACK, actionKey = wall)
        Column {
            Text(helper.move, style = MaterialTheme.typography.bodyMedium, color = if (ready) Pixel.Ink else Pixel.InkSoft, maxLines = 2)
            Text(if (ready) name(helper) else "Next wall", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft, maxLines = 1)
        }
    }
}

@Composable
private fun TunnelKey(tunnel: DigTunnel, main: Boolean, go: () -> Unit) {
    val detail = listOfNotNull("Rocky, more finds".takeIf { tunnel.rocky }, tunnel.cave.catch.takeIf { it.isNotEmpty() }).joinToString(". ")
    KeyFrame(main, Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = go).semantics(mergeDescendants = true) {}) {
        Box(Modifier.size(Sizes.SpriteS).clipToBounds(), contentAlignment = Alignment.Center) {
            CaveBackdrop(tunnel.cave, Modifier.matchParentSize())
            DigPicture(emblem(tunnel.sort), Sizes.IconL)
        }
        Column {
            Text("${tunnel.cave.label}: ${tunnel.sort.label} ahead", style = MaterialTheme.typography.bodyLarge)
            if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        }
    }
}

private fun emblem(sort: DigSort): DigFind = when (sort) {
    DigSort.SPHERE -> DigFind.LARGE_PRISM
    DigSort.STONE -> DigFind.FIRE_STONE
    DigSort.FOSSIL -> DigFind.HELIX
    DigSort.PLATE -> DigFind.FLAME_PLATE
    DigSort.TREASURE -> DigFind.HEART_SCALE
}

@Composable
internal fun KeyFrame(on: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    Row(
        modifier.border(Sizes.Line, if (on) Module.WORLD.look.accent else Pixel.Border).background(Pixel.Panel).padding(Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}
