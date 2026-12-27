package app.pokeplan.ui.world

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.pokeplan.app.world.digCamp
import app.pokeplan.app.world.digSave
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.decodeAsset
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.rememberCachedImage
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.screens.LocalReduceMotion
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.ModuleTabs
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.DigFind
import app.pokeplan.world.DigHelper
import app.pokeplan.world.DigNote
import app.pokeplan.world.DigProgress
import app.pokeplan.world.DigSort
import app.pokeplan.world.DigSpot
import app.pokeplan.world.DigState
import app.pokeplan.world.DigStatus
import app.pokeplan.world.DigTool
import app.pokeplan.world.DigUpgrade
import app.pokeplan.world.Underground
import kotlin.math.roundToInt

private const val CELL = 16
private const val FLOOR_TILE = 6
private const val SAVE_HITS = 6
private const val GLIMPSE = 0.45f
private const val SHAKE_MILLIS = 40
private const val SWING_MILLIS = 220
private const val LOW_WALL = 0.3f

private enum class DigTab(val label: String) { HELPERS("Helpers"), UPGRADES("Upgrades"), FINDS("Finds") }

private val digArt = app.pokeplan.ui.BitmapCache(2 * 1024 * 1024)

private suspend fun loadDig(name: String): ImageBitmap? = decodeAsset("files/underground/$name.png")

@Composable
private fun rememberDig(name: String): ImageBitmap? = rememberCachedImage(digArt, name) { loadDig(name) }

@Composable
internal fun UndergroundView(model: AppModel, onBack: () -> Unit, menu: @Composable () -> Unit) {
    var state by remember { mutableStateOf(model.data.world.dig) }
    var progress by remember { mutableStateOf(model.data.world.digProgress) }
    var camp by remember { mutableStateOf(state?.status?.let { it == DigStatus.FALLEN } ?: true) }
    var aiming by remember { mutableStateOf<DigHelper?>(null) }
    var last by remember { mutableStateOf<DigSpot?>(null) }
    var hits by remember { mutableStateOf(0) }
    val latest by rememberUpdatedState(state)
    fun keep(run: DigState) {
        state = model.store.digSave(run)
        progress = model.data.world.digProgress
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

    SectionScaffold("Underground", null, onBack = onBack, color = Module.WORLD.look.header, trailing = menu, scroll = false, region = true) {
        val now = state
        if (camp || now == null) {
            DigCamp(
                progress, now?.takeIf { it.status != DigStatus.FALLEN },
                onDig = { last = null; take(Underground.start(progress, model.store.nowMillis)); camp = false },
                onResume = { camp = false },
                onChange = { change -> model.store.digCamp(change); progress = model.data.world.digProgress; model.tap(Sfx.SELECT) },
            )
        } else {
            DigWall(
                now, last, hits, aiming, onStrike = ::strike, onCall = ::call,
                onTool = { tool -> state = now.copy(tool = tool); aiming = null; model.tap(Sfx.CURSOR) },
                onNext = { choice -> last = null; take(Underground.next(now, progress, choice)) },
                onCamp = { keep(now); camp = true },
            )
        }
    }
}

@Composable
private fun DigWall(
    state: DigState, last: DigSpot?, hits: Int, aiming: DigHelper?,
    onStrike: (DigSpot) -> Unit, onCall: (DigHelper) -> Unit, onTool: (DigTool) -> Unit, onNext: (Int) -> Unit, onCamp: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = Spacing.S, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            Text("Wall ${state.wall}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            state.haul.takeLast(4).forEach { DigPicture(it.art, Sizes.IconS) }
            Text("${state.haul.size} found", style = MaterialTheme.typography.bodyMedium)
        }
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { DigBoard(state, last, hits, onStrike) }
        val share = state.holds.toFloat() / state.holdsMax
        PixelBar(share, color = if (share < LOW_WALL) Pixel.Red else Pixel.Green, label = "Wall strength")
        Text(if (aiming != null) "Tap where ${name(aiming)} should strike." else message(state), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        when (state.status) {
            DigStatus.DIGGING -> {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    DigTool.entries.forEach { tool -> ToolKey(tool, tool == state.tool && aiming == null, Modifier.weight(1f)) { onTool(tool) } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    state.crew.forEach { helper -> HelperKey(helper, helper !in state.used, aiming == helper, Modifier.weight(1f)) { onCall(helper) } }
                }
            }
            DigStatus.CLEARED -> {
                state.tunnels.forEachIndexed { i, tunnel ->
                    PixelButton("${tunnel.sort.label} ahead" + if (tunnel.rocky) ": rocky, more finds" else "", { onNext(i) }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = i == 0)
                }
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
        else -> "$left still buried here."
    }
}

@Composable
private fun DigBoard(state: DigState, last: DigSpot?, hits: Int, onStrike: (DigSpot) -> Unit) {
    val reduce = LocalReduceMotion.current
    val names = remember(state.seed, state.wall) { state.buried.map { it.find.art } + state.rocks.map { it.rock.art } + listOf("wall", "tool_pick", "tool_hammer") }
    val art by produceState(emptyMap<String, ImageBitmap>(), names) {
        value = names.distinct().mapNotNull { name -> (digArt[name] ?: loadDig(name)?.also { digArt[name] = it })?.let { name to it } }.toMap()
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
            fun tile(at: DigSpot, index: Int) = picture(wall, IntOffset(index * CELL, 0), IntSize(CELL, CELL), at, cell)
            fun whole(image: ImageBitmap, at: DigSpot, alpha: Float = 1f) = picture(image, IntOffset.Zero, IntSize(image.width, image.height), at, cell, alpha)
            each { tile(it, FLOOR_TILE) }
            state.rocks.forEach { stone -> art[stone.rock.art]?.let { whole(it, stone.at) } }
            state.buried.forEach { b -> art[b.find.art]?.let { whole(it, b.at) } }
            each { at -> Underground.layer(state, at).let { if (it > 0) tile(at, FLOOR_TILE - it) } }
            state.buried.filter { it.shown && !it.found }.forEach { b -> art[b.find.art]?.let { whole(it, b.at, GLIMPSE) } }
            if (last != null && swing.value > 0f) art["tool_${state.tool.name.lowercase()}"]?.let { whole(it, last) }
        }
    }
}

private fun DrawScope.picture(image: ImageBitmap, from: IntOffset, size: IntSize, at: DigSpot, cell: Float, alpha: Float = 1f) {
    val left = (at.x * cell).roundToInt()
    val top = (at.y * cell).roundToInt()
    val right = ((at.x + size.width / CELL.toFloat()) * cell).roundToInt()
    val bottom = ((at.y + size.height / CELL.toFloat()) * cell).roundToInt()
    drawImage(image, from, size, IntOffset(left, top), IntSize(right - left, bottom - top), alpha = alpha, filterQuality = FilterQuality.None)
}

@Composable
private fun DigPicture(name: String, size: Dp, known: Boolean = true) {
    val image = rememberDig(name)
    if (image == null) Box(Modifier.size(size))
    else Image(image, null, Modifier.size(size), colorFilter = if (known) null else ColorFilter.tint(Pixel.Border), filterQuality = FilterQuality.None)
}

@Composable
private fun ToolKey(tool: DigTool, on: Boolean, modifier: Modifier, pick: () -> Unit) {
    KeyFrame(on, modifier.semantics { selected = on }.clickable(role = Role.Button, onClick = pick)) {
        DigPicture("tool_${tool.name.lowercase()}", Sizes.IconL)
        Column {
            Text(tool.label, style = MaterialTheme.typography.bodyMedium)
            Text(if (tool == DigTool.PICK) "Small, gentle" else "Wide, rough", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        }
    }
}

@Composable
private fun HelperKey(helper: DigHelper, ready: Boolean, on: Boolean, modifier: Modifier, call: () -> Unit) {
    KeyFrame(on, modifier.semantics { selected = on }.clickable(enabled = ready, role = Role.Button, onClick = call)) {
        Portrait(Dex.defaultForm(helper.species).id, false, "", size = Sizes.IconL)
        Column {
            Text(helper.move, style = MaterialTheme.typography.bodyMedium, color = if (ready) Pixel.Ink else Pixel.InkSoft, maxLines = 2)
            Text(if (ready) name(helper) else "Next wall", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft, maxLines = 1)
        }
    }
}

@Composable
private fun KeyFrame(on: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    Row(
        modifier.border(Sizes.Line, if (on) Module.WORLD.look.accent else Pixel.Border).background(Pixel.Panel).padding(Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DigCamp(progress: DigProgress, open: DigState?, onDig: () -> Unit, onResume: () -> Unit, onChange: ((DigProgress) -> DigProgress) -> Unit) {
    var tab by remember { mutableStateOf(DigTab.HELPERS) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            Text(if (progress.best == 0) "No wall cleared yet" else "Best: wall ${progress.best}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            DigPicture(DigFind.SMALL_PRISM.art, Sizes.IconS)
            Text("${progress.spheres}", Modifier.semantics { contentDescription = "${progress.spheres} spheres" }, style = MaterialTheme.typography.titleMedium)
        }
        if (open != null) PixelButton("Go on at wall ${open.wall}", onResume, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
        PixelButton(if (open != null) "Start over at wall 1" else "Start digging", onDig, Modifier.fillMaxWidth(), color = if (open != null) Pixel.InkSoft else Module.WORLD.look.accent, main = open == null)
        ModuleTabs(DigTab.entries.map { it.label }, tab.ordinal, Module.WORLD.look.accent) { tab = DigTab.entries[it] }
        when (tab) {
            DigTab.HELPERS -> Column {
                Text("${progress.crew.size} of ${Underground.CREW} going", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                DigHelper.entries.forEach { helper ->
                    val joined = helper in Underground.joined(progress)
                    val going = helper in progress.crew
                    FactRow(
                        "${name(helper)}: ${helper.move}", if (joined) helper.detail else "Joins after wall ${helper.wall}",
                        lead = { Portrait(Dex.defaultForm(helper.species).id, false, "", size = pagePortraitSize()) },
                        value = if (going) "Going" else "", onClick = if (joined) ({ onChange { Underground.swap(it, helper) } }) else null,
                    )
                }
            }
            DigTab.UPGRADES -> Column {
                DigUpgrade.entries.forEach { upgrade ->
                    val level = progress.level(upgrade)
                    val price = Underground.price(progress, upgrade)
                    Row(Modifier.padding(vertical = Spacing.S), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${upgrade.label}, $level of ${upgrade.max}", style = MaterialTheme.typography.bodyLarge)
                            Text(upgrade.detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        }
                        if (level < upgrade.max) PixelButton("Buy $price", { onChange { Underground.buy(it, upgrade) } }, color = Module.WORLD.look.accent, enabled = progress.spheres >= price, compact = true)
                    }
                }
            }
            DigTab.FINDS -> Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                DigSort.entries.forEach { sort ->
                    val all = DigFind.entries.filter { it.sort == sort }
                    WorldHead("${sort.label}, ${all.count { it in progress.finds }} of ${all.size}")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        all.forEach { find ->
                            val count = progress.finds[find] ?: 0
                            Column(Modifier.semantics(mergeDescendants = true) { contentDescription = if (count > 0) "${find.label}, $count" else "Not found yet" }, horizontalAlignment = Alignment.CenterHorizontally) {
                                DigPicture(find.art, Sizes.SpriteS, count > 0)
                                Text(if (count > 0) "$count" else "-", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
    }
}
