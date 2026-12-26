package app.pokeplan.ui.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.pokeplan.app.world.rescueSave
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.decodeAsset
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.rememberRunningSeconds
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.world.RescueBase
import app.pokeplan.world.RescueJob
import app.pokeplan.world.RescueSkill
import app.pokeplan.world.RescueState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class Place(val label: String) { GATHER("Gather"), BATTLE("Battle"), BASE("Base") }

private const val TICK_MILLIS = 200L
private const val SAVE_TICKS = 25
private const val REPEAT_MILLIS = 160L
private const val TILE = 24
private val STAGE_PICTURES = listOf("basic", "construction", "final")
private val BASES = listOf("pikachu", "bulbasaur", "charmander", "squirtle", "eevee", "machop", "chikorita", "cyndaquil", "totodile", "treecko", "torchic", "mudkip", "psyduck", "meowth", "cubone", "skitty")
private val FLOOR_TILES = listOf("apple-woods", "tiny-woods", "lush-prairie")
private val FOES = listOf(19, 41, 23, 27, 74, 92, 66, 104, 111, 95)
private val BOSS_FOES = listOf(143, 130, 149)

internal fun short(n: Double): String {
    val units = listOf("", "K", "M", "B", "T")
    var v = n
    var u = 0
    while (v >= 1000 && u < units.lastIndex) { v /= 1000; u++ }
    val whole = v >= 100 || v == v.toInt().toDouble() || (u == 0 && v >= 10)
    return if (whole) "${v.toInt()}${units[u]}" else "${(v * 10).toInt() / 10.0}${units[u]}"
}

private class Scene(val walk: Map<Int, Strip>, val hop: Map<Int, Strip>, val foes: Map<Int, Strip>, val hurt: Map<Int, Strip>)

@Composable
internal fun RescueBaseView(model: AppModel, onBack: () -> Unit, menu: @Composable () -> Unit) {
    var state by remember { mutableStateOf(model.data.world.rescue) }
    var away by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var place by remember { mutableStateOf(Place.GATHER) }
    val foreground = rememberInForeground()
    val latest by rememberUpdatedState(state)
    fun settle() {
        val before = state
        val now = model.store.nowMillis
        state = RescueBase.tick(before, now)
        if (before.lastAt > 0 && now - before.lastAt >= RescueBase.AWAY_AFTER) away = (state.apples - before.apples) to (state.stones - before.stones)
    }
    LaunchedEffect(foreground) {
        if (!foreground) {
            model.store.rescueSave(state)
            return@LaunchedEffect
        }
        var ticks = 0
        while (true) {
            val stage = state.floor
            settle()
            if (state.floor > stage) model.tap(Sfx.STAIRS_DOWN)
            if (++ticks % SAVE_TICKS == 0) model.store.rescueSave(state)
            delay(TICK_MILLIS)
        }
    }
    DisposableEffect(Unit) { onDispose { model.store.rescueSave(latest) } }

    fun act(sound: Sfx?, change: (RescueState) -> RescueState) {
        val next = change(state)
        if (next == state) return
        state = next
        model.haptic()
        sound?.let { model.tap(it) }
    }

    SectionScaffold("Rescue Base", null, onBack = onBack, color = Module.WORLD.look.header, trailing = menu, scroll = false) {
        Column(Modifier.fillMaxSize().padding(horizontal = Spacing.S, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                Text("Apples ${short(state.apples)}  +${short(RescueBase.applesPerSecond(state))}/s", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("Stones ${short(state.stones)}", style = MaterialTheme.typography.titleMedium)
            }
            RescueScene(state, place) {
                if (place == Place.BATTLE) act(Sfx.SELECT) { RescueBase.hit(it) } else act(Sfx.CURSOR) { RescueBase.tapTree(it) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Place.entries.forEach { p -> PixelButton(p.label, { place = p }, Modifier.weight(1f), color = if (p == place) Pixel.Blue else Pixel.InkSoft, compact = true) }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                away?.let { (apples, stones) ->
                    TextBox {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                            Text("While you were away", style = MaterialTheme.typography.titleMedium)
                            Text("${short(apples)} Apples and ${short(stones)} Stones", style = MaterialTheme.typography.bodyMedium)
                            PixelButton("Nice", { away = null }, Modifier.fillMaxWidth(), compact = true)
                        }
                    }
                }
                if (place == Place.BASE) {
                    BuildCard(state) { act(Sfx.UNLOCK) { RescueBase.build(it) } }
                    RestartCard(state) { act(Sfx.EVOLUTION) { RescueBase.restart(it) }; model.store.rescueSave(state); place = Place.GATHER }
                    if (state.points > 0) Skills(state) { skill -> act(Sfx.LEARN) { RescueBase.learn(it, skill) } }
                }
                else Helpers(state, ::act)
            }
        }
    }
}

@Composable
private fun BuildCard(state: RescueState, build: () -> Unit) {
    val cost = RescueBase.buildCost(state)
    val boss = (state.stage + 1) * RescueBase.BOSS_EVERY
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Stage ${state.stage + 1} of ${RescueBase.STAGES}. The base makes everything ${listOf("1", "1.5", "2.25")[state.stage.coerceIn(0, 2)]} times as fast.", style = MaterialTheme.typography.bodyMedium)
        if (cost == null) Text("The base is finished.", style = MaterialTheme.typography.titleMedium)
        else {
            Text(if (state.floor > boss) "Building it makes everything 1.5 times faster." else "Beat the boss on floor $boss first.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PixelButton("Build for ${short(cost)} Stones", build, Modifier.fillMaxWidth(), color = if (RescueBase.canBuild(state)) Module.WORLD.look.accent else Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
private fun RestartCard(state: RescueState, restart: () -> Unit) {
    var sure by remember { mutableStateOf(false) }
    val gain = RescueBase.restartGain(state)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text("Prestige", style = MaterialTheme.typography.titleMedium)
        Text("Rescue Points ${state.points}. Each one makes everything 20% faster, for good.", style = MaterialTheme.typography.bodyMedium)
        if (gain == 0) Text("Beat the boss on floor ${RescueBase.RESTART_AFTER} to start a new team.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        else {
            Text("Start again for $gain points. Apples, Stones, helpers, floors and the base start over.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PixelButton(if (sure) "Yes, start a new team" else "Prestige: new Rescue Team", { if (sure) { sure = false; restart() } else sure = true }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, compact = true)
            if (sure) PixelButton("Keep this team", { sure = false }, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
private fun Skills(state: RescueState, learn: (RescueSkill) -> Unit) {
    Text("Skills, ${RescueBase.free(state)} points to spend", style = MaterialTheme.typography.titleMedium)
    RescueSkill.entries.forEach { skill ->
        val cost = RescueBase.skillCost(state, skill)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${skill.title}, ${RescueBase.skill(state, skill)} of ${skill.most}", style = MaterialTheme.typography.bodyLarge)
                Text(skill.does, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            }
            if (cost != null) PixelButton("Learn $cost", { learn(skill) }, color = if (RescueBase.free(state) >= cost) Module.WORLD.look.accent else Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
private fun Helpers(state: RescueState, act: (Sfx?, (RescueState) -> RescueState) -> Unit) {
    state.helpers.forEachIndexed { i, helper ->
        val species = RescueBase.roster[i].species
        val cost = RescueBase.levelCost(i, helper.level)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            Portrait(Dex.defaultForm(species).id, false, Dex.species(species).name, size = pagePortraitSize())
            Column(Modifier.weight(1f)) {
                Text("${Dex.species(species).name}, level ${helper.level}", style = MaterialTheme.typography.bodyLarge)
                val each = RescueBase.output(i, helper.level) * RescueBase.multiplier(state)
                Text(if (helper.job == RescueJob.GATHER) "${short(each)} Apples a second" else "${short(each * RescueBase.FIGHT)} damage a second", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                PixelButton(if (helper.job == RescueJob.GATHER) "Send to battle" else "Send to gather", {
                    act(Sfx.SELECT) { RescueBase.assign(it, i, if (helper.job == RescueJob.GATHER) RescueJob.BATTLE else RescueJob.GATHER) }
                }, compact = true, color = Pixel.InkSoft)
            }
            PixelButton("Level ${short(cost)}", { act(Sfx.LEVEL_UP) { RescueBase.level(it, i) } }, color = if (state.apples >= cost) Module.WORLD.look.accent else Pixel.InkSoft, compact = true)
        }
    }
    RescueBase.hireCost(state)?.let { cost ->
        val species = RescueBase.roster[state.helpers.size].species
        PixelButton("Meet ${Dex.species(species).name} for ${short(cost)} Apples", { act(Sfx.RECRUIT) { RescueBase.hire(it) } }, Modifier.fillMaxWidth(), color = if (state.apples >= cost) Module.WORLD.look.accent else Pixel.InkSoft, compact = true)
    }
}

@Composable
private fun RescueScene(state: RescueState, place: Place, tap: () -> Unit) {
    val reduce = app.pokeplan.ui.screens.LocalReduceMotion.current
    val foreground = rememberInForeground()
    val clock = rememberRunningSeconds(!reduce && foreground)
    val design = BASES[state.teams % BASES.size]
    val pictures by produceState<List<ImageBitmap?>>(emptyList(), design) { value = STAGE_PICTURES.map { decodeAsset("files/world/team-base-$design-$it.png") } }
    val tiles = FLOOR_TILES[((state.floor - 1) / RescueBase.BOSS_EVERY).coerceIn(0, FLOOR_TILES.lastIndex)]
    val atlas by produceState<ImageBitmap?>(null, tiles) { value = decodeAsset("files/tiles/$tiles.png") }
    val cast by produceState<Scene?>(null) {
        suspend fun all(species: List<Int>, action: SpriteAction) = species.mapNotNull { n -> strip(Dex.defaultForm(n).id, action)?.let { n to it } }.toMap()
        val team = RescueBase.roster.map { it.species }
        value = Scene(all(team, SpriteAction.WALK_SIDE), all(team, SpriteAction.HOP), all(FOES + BOSS_FOES, SpriteAction.WALK_DOWN), all(FOES + BOSS_FOES, SpriteAction.HURT))
    }
    var tappedAt by remember { mutableFloatStateOf(-10f) }
    var gained by remember { mutableStateOf("") }
    val measure = rememberTextMeasurer()
    val title = MaterialTheme.typography.titleLarge
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val press by rememberUpdatedState {
        gained = if (place == Place.BATTLE) "-${short(RescueBase.damagePerTap(state))}" else "+${short(RescueBase.applesPerTap(state))}"
        tappedAt = clock.value
        tap()
    }
    val name = if (place == Place.BATTLE) "Attack" else "Shake the tree for Apples"
    Canvas(
        Modifier.fillMaxWidth().height(280.dp).border(2.dp, Pixel.Ink).clipToBounds()
            .semantics { contentDescription = name; role = Role.Button; onClick(name) { press(); true } }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    val held = scope.launch { while (true) { press(); delay(REPEAT_MILLIS) } }
                    waitForUpOrCancellation()
                    held.cancel()
                }
            },
    ) {
        val now = clock.value
        val w = size.width
        val h = size.height
        val scale = (density * 1.6f).roundToInt().coerceAtLeast(1)
        val since = now - tappedAt
        val fresh = !reduce && since in 0f..0.5f
        val strips = cast
        if (place == Place.BATTLE) {
            val pixel = (w / (TILE * 9)).roundToInt().coerceAtLeast(1)
            val tile = TILE * pixel
            atlas?.let { image ->
                for (r in 0..(h / tile).toInt()) for (c in 0..(w / tile).toInt()) {
                    val mix = (r * 31 + c * 17) % 13
                    drawImage(image, IntOffset((if (mix == 3) 1 else if (mix == 8) 2 else 0) * TILE, 3 * TILE), IntSize(TILE, TILE), IntOffset(c * tile, r * tile), IntSize(tile, tile), filterQuality = FilterQuality.None)
                }
            }
            if (strips != null) {
                val floor = state.floor.coerceAtMost(RescueBase.FLOORS)
                val boss = RescueBase.isBoss(floor) && !RescueBase.cleared(state)
                val foe = if (boss) BOSS_FOES[(floor / RescueBase.BOSS_EVERY - 1).coerceIn(0, BOSS_FOES.lastIndex)] else FOES[floor % FOES.size]
                val struck = fresh && since < 0.15f
                (if (struck) strips.hurt[foe] ?: strips.foes[foe] else strips.foes[foe])?.let {
                    stand(it, now, w / 2 + if (struck) sin(now * 60f) * 4.dp.toPx() else 0f, h * 0.42f, if (boss) scale * 3 else scale * 2)
                }
                val left = (1.0 - state.damage / RescueBase.health(state.floor)).toFloat().coerceIn(0f, 1f)
                drawRect(Pixel.Outline, Offset(w * 0.2f, h * 0.52f), Size(w * 0.6f, 12.dp.toPx()))
                drawRect(Pixel.GateTake, Offset(w * 0.2f + 2, h * 0.52f + 2), Size((w * 0.6f - 4) * left, 12.dp.toPx() - 4))
                val fighters = state.helpers.indices.filter { state.helpers[it].job == RescueJob.BATTLE }
                fighters.forEachIndexed { at, i ->
                    val species = RescueBase.roster[i].species
                    strips.hop[species]?.let { stand(it, now + at * 0.25f, w * (at + 1) / (fighters.size + 1), h * 0.84f, scale * 3 / 2) }
                }
                label(measure, if (RescueBase.cleared(state)) "All floors cleared" else if (boss) "Boss, floor $floor" else "Floor $floor of ${RescueBase.FLOORS}", title, w / 2, 20.dp.toPx(), Pixel.Outline)
                if (fighters.isEmpty()) label(measure, "Send a helper to battle", title, w / 2, h * 0.75f, Pixel.Outline)
            }
        } else {
            pictures.getOrNull(state.stage.coerceAtMost(STAGE_PICTURES.lastIndex))?.let { image ->
                val zoom = maxOf(w / image.width, h / image.height).let { kotlin.math.ceil(it).toInt() }
                val dw = image.width * zoom
                val dh = image.height * zoom
                drawImage(image, IntOffset.Zero, IntSize(image.width, image.height), IntOffset(((w - dw) / 2).roundToInt(), ((h - dh) / 2).roundToInt()), IntSize(dw, dh), filterQuality = FilterQuality.None)
            }
            if (strips != null) {
                state.helpers.indices.filter { place == Place.BASE || state.helpers[it].job == RescueJob.GATHER }.forEach { i ->
                    val species = RescueBase.roster[i].species
                    val x = w * (0.5f + 0.36f * sin(now * (0.3f + i * 0.04f) + i * 1.9f))
                    strips.walk[species]?.let { stand(it, now + i * 0.3f, x, h * (0.45f + (i % 3) * 0.17f), scale) }
                }
                if (state.helpers.isEmpty()) label(measure, "Tap for Apples", title, w / 2, h * 0.85f, Pixel.Outline)
            }
        }
        if (fresh) label(measure, gained, title, w / 2 + (tappedAt * 97f % 60f - 30f) * density, h * 0.3f - since * 80.dp.toPx(), Pixel.GateAdd, 1f - since * 2f)
    }
}
