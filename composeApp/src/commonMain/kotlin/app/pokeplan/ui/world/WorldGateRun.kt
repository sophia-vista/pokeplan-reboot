package app.pokeplan.ui.world

import app.pokeplan.ui.footing
import app.pokeplan.ui.spriteShadow
import app.pokeplan.ui.launcher.floorImage
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.Animation
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.actionAnimation
import app.pokeplan.ui.animations
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.rememberRunningSeconds
import app.pokeplan.ui.sheet
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.GateRun
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val ROW_SECONDS = 1.7f
private const val ROW_GAP = 0.42f
private const val SWARM_AT = 0.74f
private const val BOSS_AT = 0.2f
private const val BOSS_DISTANCE = GateRun.ROWS + 1.6f
private const val CHARGE_SECONDS = 2.6f
private const val POP_SECONDS = 0.7f
private const val SHOWN_MOST = 36
private const val TILES_ACROSS = 13
private const val WALLS = 2
private const val TILES = "apple-woods"
private val WILD = listOf(19, 41, 23, 92, 27, 74)
private val FRIENDS = listOf(25, 133, 1, 4, 7, 39)
private val BOSSES = listOf(143, 149, 130, 248, 68, 376)
private const val SPINNER = 35

internal class Strip(val animation: Animation, val sheet: ImageBitmap) {
    private val total = animation.times.sum().coerceAtLeast(1)

    fun frame(seconds: Float): Int {
        var left = (seconds * 1000f).toLong().mod(total.toLong()).toInt()
        for (i in 0 until animation.frames) {
            left -= animation.times[i]
            if (left < 0) return i
        }
        return 0
    }
}

private class Cast(val walk: Map<Int, Strip>, val wild: Map<Int, Strip>, val spin: Strip?, val boss: Strip?, val hurt: Strip?)

internal suspend fun strip(id: Int, action: SpriteAction, shiny: Boolean = false): Strip? {
    val animation = actionAnimation(id, shiny, action) ?: animations()[id] ?: return null
    return sheet(animation.sheetName(shiny))?.let { Strip(animation, it) }
}

internal fun DrawScope.stand(s: Strip, seconds: Float, x: Float, y: Float, scale: Int, alpha: Float = 1f, mirror: Boolean = false) {
    val a = s.animation
    val w = a.width * scale
    val h = a.height * scale
    val frame = s.frame(seconds)
    val foot = footing(a.ground, a.height, frame, x.roundToInt(), (y + h * 0.25f).roundToInt(), scale)
    scale(if (mirror) -1f else 1f, 1f, Offset(x.roundToInt().toFloat(), y)) {
        spriteShadow(a.ground.shadow, foot.shadowX, foot.shadowY, scale, alpha)
        drawImage(
            s.sheet, IntOffset(frame * a.width, 0), IntSize(a.width, a.height), IntOffset(foot.left, foot.top), IntSize(w, h),
            alpha = alpha, filterQuality = FilterQuality.None,
        )
    }
}

internal fun DrawScope.label(measure: TextMeasurer, text: String, style: TextStyle, x: Float, y: Float, fill: Color, alpha: Float = 1f) {
    val out = measure.measure(text, style)
    val pad = 8.dp.toPx()
    val w = out.size.width + pad * 2
    val h = out.size.height + pad / 2
    val step = pad / 4
    val corner = Offset((x - w / 2).roundToInt().toFloat(), (y - h / 2).roundToInt().toFloat())
    drawRect(fill, corner + Offset(step, 0f), Size(w - step * 2, step), alpha = alpha)
    drawRect(fill, corner + Offset(0f, step), Size(w, h - step * 2), alpha = alpha)
    drawRect(fill, corner + Offset(step, h - step), Size(w - step * 2, step), alpha = alpha)
    drawText(out, Color.White, Offset(x - out.size.width / 2f, y - out.size.height / 2f), alpha = alpha)
}

private fun gateText(gate: GateRun.Gate) = when (gate) {
    is GateRun.Gate.Add -> "+${gate.n}"
    is GateRun.Gate.Times -> "×${gate.n}"
    is GateRun.Gate.Take -> "−${gate.n}"
}

private fun gateColor(gate: GateRun.Gate) = when (gate) {
    is GateRun.Gate.Add -> Pixel.GateAdd
    is GateRun.Gate.Times -> Pixel.GateTimes
    is GateRun.Gate.Take -> Pixel.GateTake
}

private fun shown(count: Int): Int = if (count <= 12) count else min(SHOWN_MOST, 12 + (count - 12) / 8)

@Composable
internal fun GateRunGame(model: AppModel, seed: Long, teamId: Int?, roundId: String, onDone: () -> Unit, startNow: Boolean = false) {
    key(seed) { GateRunRound(model, seed, teamId, roundId, onDone, startNow) }
}

@Composable
private fun GateRunRound(model: AppModel, seed: Long, teamId: Int?, roundId: String, onDone: () -> Unit, startNow: Boolean) {
    val reduce = app.pokeplan.ui.screens.LocalReduceMotion.current
    val members = model.data.world.teams.firstOrNull { it.id == teamId }?.members.orEmpty()
    val swarm = remember(seed) {
        members.mapNotNull { id -> model.data.player.pokemon.firstOrNull { it.id == id }?.form?.id }
            .ifEmpty { model.data.player.pokemon.take(3).map { it.form.id } }
            .ifEmpty { listOf(Dex.defaultForm(FRIENDS.first()).id) }
    }
    val bossSpecies = remember(seed) { BOSSES[(seed % BOSSES.size).toInt().let { abs(it) }] }
    val best = remember(seed) { GateRun.best(GateRun.start(seed).rows) }
    var run by remember { mutableStateOf(GateRun.start(seed)) }
    var target by remember { mutableIntStateOf(run.lane) }
    var started by remember { mutableStateOf(startNow) }
    var pop by remember { mutableStateOf<GateRun.Gate?>(null) }
    var popAt by remember { mutableFloatStateOf(0f) }
    var overAt by remember { mutableFloatStateOf(-1f) }
    var finished by remember { mutableStateOf(false) }
    val cast by produceState<Cast?>(null, seed) {
        val walk = swarm.distinct().mapNotNull { id -> strip(id, SpriteAction.WALK_UP)?.let { id to it } }.toMap()
        val wild = (WILD + FRIENDS).mapNotNull { n -> strip(Dex.defaultForm(n).id, SpriteAction.WALK_DOWN, n in WILD && app.pokeplan.app.passingShiny(seed * 1_009L + n))?.let { n to it } }.toMap()
        val boss = Dex.defaultForm(bossSpecies).id
        value = Cast(walk, wild, strip(Dex.defaultForm(SPINNER).id, SpriteAction.ROTATE), strip(boss, SpriteAction.WALK_DOWN, app.pokeplan.app.passingShiny(seed)), strip(boss, SpriteAction.HURT, app.pokeplan.app.passingShiny(seed)))
    }
    val atlas = floorImage(TILES)
    val foreground = rememberInForeground()
    val clock = rememberRunningSeconds(started && !reduce && !finished && foreground && cast != null)
    Stands(GateRun.points(run.count, best).takeIf { run.path.isNotEmpty() })

    fun advance(now: Float) {
        val gate = run.rows[run.path.size][target.takeIf { it in run.open } ?: run.lane]
        run = run.step(target.takeIf { it in run.open } ?: run.lane)
        target = run.lane
        pop = gate
        popAt = now
        model.haptic()
        model.tap(when (gate) { is GateRun.Gate.Add -> Sfx.ITEM_GET; is GateRun.Gate.Times -> Sfx.LEVEL_UP; is GateRun.Gate.Take -> Sfx.ERROR })
    }

    LaunchedEffect(Unit) {
        snapshotFlow { clock.value }.collect { now ->
            while (!run.over && now >= (run.path.size + 1) * ROW_SECONDS) advance(now)
            if (run.over && overAt < 0f) overAt = now
            if (!finished && overAt >= 0f && now - overAt >= CHARGE_SECONDS) {
                finished = true
                model.confirmFeel(Sfx.MISSION_SUCCESS)
            }
        }
    }
    if (reduce) LaunchedEffect(run.over) { if (run.over) finished = true }

    fun steer(lane: Int) {
        if (run.over || cast == null) return
        if (reduce) {
            if (lane in run.open) { target = lane; advance(0f) }
        } else {
            started = true
            target = lane.coerceIn(run.lane - 1, run.lane + 1)
        }
    }

    val x by androidx.compose.animation.core.animateFloatAsState(target.toFloat(), androidx.compose.animation.core.tween(if (reduce) 0 else 180))
    val measure = rememberTextMeasurer()
    val big = MaterialTheme.typography.headlineMedium
    val mid = MaterialTheme.typography.titleLarge
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Canvas(
            Modifier.fillMaxWidth().height(460.dp).border(2.dp, Pixel.Ink).clipToBounds()
                .semantics { contentDescription = "Gate Run, ${run.count} Pokémon, row ${run.path.size} of ${GateRun.ROWS}" }
                .pointerInput(reduce) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val side = size.width * WALLS / TILES_ACROSS
                        fun lane(at: Float) = ((at - side) / ((size.width - side * 2) / GateRun.LANES)).toInt().coerceIn(0, GateRun.LANES - 1)
                        steer(lane(down.position.x))
                        if (!reduce) while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull() ?: break
                            if (!change.pressed) break
                            steer(lane(change.position.x))
                            change.consume()
                        }
                    }
                },
        ) {
            val now = clock.value
            val w = size.width
            val h = size.height
            val pixel = (w / (ATLAS_TILE * TILES_ACROSS)).roundToInt().coerceAtLeast(1)
            val tile = ATLAS_TILE * pixel
            val gap = h * ROW_GAP
            val swarmY = h * SWARM_AT
            val stop = BOSS_DISTANCE - (SWARM_AT - BOSS_AT) / ROW_GAP
            val travel = if (reduce) min(run.path.size.toFloat(), stop) else min(now / ROW_SECONDS, stop)
            val side = w * WALLS / TILES_ACROSS
            val laneW = (w - side * 2) / GateRun.LANES
            fun centre(lane: Float) = side + laneW * (lane + 0.5f)
            val since = now - popAt
            val popping = !reduce && pop != null && since < POP_SECONDS
            val shake = if (popping && pop is GateRun.Gate.Take && since < 0.35f) sin(since * 70f) * 4.dp.toPx() else 0f
            val strips = cast
            translate(shake, 0f) {
                drawRect(Pixel.Trail)
                atlas?.let { image ->
                    fun put(ax: Int, ay: Int, px: Int, py: Int) =
                        drawTile(image, ax, ay, IntOffset(px, py), tile)
                    val rolled = (travel * gap).roundToInt()
                    val first = -(rolled / tile) - 1
                    val right = w.roundToInt() - tile * WALLS
                    for (r in first..first + (h / tile).toInt() + 2) {
                        val py = r * tile + rolled
                        var c = 0
                        while (c * tile < w) {
                            val mix = abs(r * 31 + c * 17) % 23
                            put(if (mix == 3) 1 else if (mix == 11) 2 else 0, 3, c * tile, py)
                            c++
                        }
                        for (d in 0 until WALLS) {
                            val edge = d == WALLS - 1
                            put(if (edge) 2 else 1, 1, d * tile, py)
                            put(if (edge) 0 else 1, 1, right + (WALLS - 1 - d) * tile, py)
                        }
                    }
                }
                if (strips != null) {
                    val scale = (density * 2f).roundToInt().coerceAtLeast(1)
                    for (row in run.path.size until GateRun.ROWS) {
                        val y = swarmY - (row + 1 - travel) * gap
                        if (y < -gap / 2 || y > swarmY + 4) continue
                        run.rows[row].forEachIndexed { lane, gate ->
                            val cx = centre(lane.toFloat())
                            val open = row > run.path.size || lane in run.open
                            val fill = gateColor(gate)
                            drawRect(fill, Offset(cx - laneW / 2 + 4, y - 18.dp.toPx()), Size(laneW - 8, 36.dp.toPx()), alpha = if (open) 0.35f else 0.15f)
                            val who = when (gate) {
                                is GateRun.Gate.Add -> strips.wild[FRIENDS[(row + lane) % FRIENDS.size]]
                                is GateRun.Gate.Take -> strips.wild[WILD[(row + lane) % WILD.size]]
                                is GateRun.Gate.Times -> strips.spin
                            }
                            val many = when (gate) { is GateRun.Gate.Add -> 1 + gate.n / 15; is GateRun.Gate.Take -> 1 + gate.n / 10; is GateRun.Gate.Times -> 1 }
                            if (who != null) repeat(min(many, 3)) { i ->
                                val dx = (i - (min(many, 3) - 1) / 2f) * laneW * 0.28f
                                stand(who, now + i * 0.2f, cx + dx, y, scale, if (open) 1f else 0.45f)
                            }
                            label(measure, gateText(gate), big, cx, y + 26.dp.toPx(), fill, if (open) 1f else 0.5f)
                        }
                    }
                    val bossY = swarmY - (BOSS_DISTANCE - travel) * gap
                    val charge = if (overAt < 0f || reduce) 0f else ((now - overAt - 0.5f) / (CHARGE_SECONDS - 0.9f)).coerceIn(0f, 1f)
                    val won = GateRun.points(run.count, best) >= 3
                    val beaten = won && (finished || charge >= 1f)
                    val hit = won && charge > 0.35f
                    (if (hit) strips.hurt ?: strips.boss else strips.boss)?.let {
                        val jolt = if (charge > 0.35f && charge < 1f) sin(now * 40f) * 3.dp.toPx() else 0f
                        stand(it, now, w / 2 + jolt, bossY + if (beaten) 10.dp.toPx() else 0f, scale * 2, if (beaten) 0.35f else 1f)
                    }
                    val visible = shown(run.count)
                    val lead = centre(x)
                    for (i in visible - 1 downTo 0) {
                        val who = strips.walk[swarm[i % swarm.size]] ?: strips.walk.values.firstOrNull() ?: continue
                        val ring = if (i == 0) 0 else 1 + (i - 1) / 6
                        val at = if (i == 0) 0 else (i - 1) % 6
                        val dx = if (i == 0) 0f else (at - 2.5f) * 27.dp.toPx() + (ring % 2) * 13.dp.toPx()
                        val dy = ring * 24.dp.toPx() + (at % 2) * 8.dp.toPx()
                        val join = if (popping && since < 0.3f && pop !is GateRun.Gate.Take) -sin(since / 0.3f * 3.14f) * 10.dp.toPx() else 0f
                        val rush = if (charge in 0.001f..0.999f) sin((charge * 3f + i * 0.13f) % 1f * 3.14f) else 0f
                        val px = (lead + dx).coerceIn(side, w - side)
                        stand(who, if (reduce) 0f else now + i * 0.11f, px + (w / 2 - px) * rush * 0.7f, swarmY + dy + join + (bossY + 40.dp.toPx() - swarmY - dy) * rush, scale)
                    }
                    if (charge == 0f) label(measure, "${run.count}", big, lead, swarmY - 56.dp.toPx(), Pixel.Outline)
                    label(measure, Dex.species(bossSpecies).name, mid, w / 2, bossY + 40.dp.toPx(), Pixel.Outline)
                }
                if (popping) pop?.let { gate ->
                    val popped = Offset(centre(x), swarmY - 90.dp.toPx() - since * 60.dp.toPx())
                    scale(1.2f + since * 0.8f, popped) { label(measure, gateText(gate), big, popped.x, popped.y, gateColor(gate), 1f - since / POP_SECONDS) }
                }
            }
            if (!started && !reduce && !run.over) label(measure, if (strips == null) "Getting ready" else "Touch a lane to run", mid, w / 2, h * 0.9f, Pixel.Outline)
        }
        if (finished) {
            val boss = Dex.species(bossSpecies).name
            Text("${run.count} of a possible $best. " + if (GateRun.points(run.count, best) >= 3) "$boss gave in." else "$boss stood firm.", style = MaterialTheme.typography.bodyMedium)
            ResultCard(model, roundId, teamId, GateRun.points(run.count, best), onDone)
        } else Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            listOf("Left", "Middle", "Right").forEachIndexed { lane, name ->
                PixelButton(name, { steer(lane) }, Modifier.weight(1f), color = if (lane == target) Pixel.Blue else Pixel.InkSoft, compact = true)
            }
        }
    }
}
