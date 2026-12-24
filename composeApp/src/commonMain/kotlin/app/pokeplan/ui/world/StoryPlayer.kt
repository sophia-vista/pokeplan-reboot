package app.pokeplan.ui.world

import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.launcher.drawInnerCorners
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateValueAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.CryVoice
import app.pokeplan.ui.Emotion
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.SceneImage
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.isGroundMap
import app.pokeplan.ui.orNull
import app.pokeplan.ui.rememberScene
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.world.story.Act
import app.pokeplan.world.story.Actor
import app.pokeplan.world.story.BUDDY
import app.pokeplan.world.story.Pose
import app.pokeplan.world.story.StoryText
import app.pokeplan.world.story.Tint
import app.pokeplan.world.story.Voice
import app.pokeplan.world.story.Expression
import app.pokeplan.world.story.Facing
import app.pokeplan.world.story.SceneEvent
import app.pokeplan.world.story.SceneState
import app.pokeplan.world.story.SceneType
import app.pokeplan.world.story.StoryChoice
import app.pokeplan.world.story.StoryEpisode
import app.pokeplan.world.story.StoryScene
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.decodeToImageBitmap
import pokeplan.composeapp.generated.resources.Res
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.label
import app.pokeplan.app.world.worldEpisodeDone
import app.pokeplan.app.world.worldSceneDone
import app.pokeplan.app.world.worldStoryProgress

internal val SpeakerColor = Color(0xFFFFE27A)

private const val GRID_COLUMNS = 10
private const val GRID_ROWS = 6

private const val PAUSE_MILLIS = 380L

private const val WAKE_MILLIS = 900L

/** What the characters are doing right now besides standing where the script put them: walking, a hop or a spin, asleep; and how fast the camera moves. */
private class Motion {
    val walking = mutableStateMapOf<String, Facing>()
    val acting = mutableStateMapOf<String, SpriteAction>()
    var cameraMillis by mutableStateOf(500)

    fun clear() { walking.clear(); acting.clear() }

    fun action(a: Actor): SpriteAction = walking[a.id]?.let { actionOf(it) } ?: acting[a.id] ?: if (a.pose == Pose.SLEEP) SpriteAction.SLEEP else SpriteAction.IDLE
}

private fun tintColor(t: Tint): Color = when (t) {
    Tint.NONE -> Color.Transparent
    Tint.DAWN -> Color(0xFFFFC08A).copy(alpha = 0.22f)
    Tint.DUSK -> Color(0xFFE0804A).copy(alpha = 0.28f)
    Tint.NIGHT -> Color(0xFF0B1030).copy(alpha = 0.5f)
    Tint.DREAD -> Color(0xFF6A0010).copy(alpha = 0.32f)
    Tint.STORM -> Color(0xFF2A3A44).copy(alpha = 0.38f)
    Tint.DREAM -> Color(0xFF9A7AE0).copy(alpha = 0.28f)
}

private class Face(val formId: Int, val shiny: Boolean, val name: String, val cosmetic: String? = null)

private fun faceOf(model: AppModel, scene: StoryScene, who: String): Face? {
    val c = scene.cast.firstOrNull { it.id == who } ?: return null
    if (c.isBuddy) {
        val b: OwnedPokemon = model.data.player.buddy ?: model.data.player.pokemon.firstOrNull() ?: return null
        return Face(b.form.id, b.isShiny, b.nickname, CosmeticForms.artKey(b))
    }
    val species = c.speciesId ?: return null
    return Face(Dex.defaultForm(species).id, false, c.displayName)
}

private fun speakerName(model: AppModel, scene: StoryScene, who: String?): String? = who?.let { faceOf(model, scene, it)?.name }

private fun fill(model: AppModel, text: String): String =
    text.replace("{buddy}", (model.data.player.buddy ?: model.data.player.pokemon.firstOrNull())?.nickname ?: "your buddy").replace("{player}", model.data.trainerName)

private fun emotionOf(e: Expression): Emotion = when (e) {
    Expression.HAPPY -> Emotion.HAPPY; Expression.JOYOUS -> Emotion.JOYOUS; Expression.INSPIRED -> Emotion.INSPIRED
    Expression.DETERMINED -> Emotion.DETERMINED; Expression.SURPRISED -> Emotion.SURPRISED
    Expression.WORRIED -> Emotion.WORRIED; Expression.SAD -> Emotion.SAD; Expression.ANGRY -> Emotion.ANGRY; Expression.TEARY -> Emotion.TEARY
    Expression.NORMAL -> Emotion.NORMAL
}

@Composable
internal fun StoryPlayer(model: AppModel, episode: StoryEpisode, onClose: () -> Unit, fromStart: Boolean = false) {
    var index by remember(episode.key) { mutableStateOf(if (fromStart) 0 else (model.data.world.storyResume[episode.key] ?: 0).coerceIn(0, episode.scenes.lastIndex)) }
    var flags by remember(episode.key) { mutableStateOf(model.data.world.storyFlags) }
    val scene = episode.scenes.getOrNull(index)
    if (scene == null) { LaunchedEffect(episode.key) { model.store.worldEpisodeDone(episode.key, flags); onClose() }; return }
    val log = remember(episode.key) { mutableStateListOf<LoggedLine>() }
    var logOpen by remember(episode.key) { mutableStateOf(false) }
    val auto = model.data.settings.storyAutoAdvance
    app.pokeplan.ui.BackHandler { onClose() }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        androidx.compose.runtime.key(scene.id) {
            SceneRunner(model, scene, flags, Modifier.fillMaxSize(), log, { logOpen }, header = { skip ->
                Column(Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.6f)).safeDrawingPadding().padding(horizontal = Spacing.M, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Column(Modifier.fillMaxWidth()) {
                        Text(episode.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text("${scene.title}, ${index + 1} of ${episode.scenes.size}", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S, Alignment.End)) {
                        PixelButton("Log", { logOpen = true }, color = Pixel.InkSoft, compact = true)
                        PixelButton(if (auto) "Auto: on" else "Auto: off", { model.store.changeSettings { it.copy(storyAutoAdvance = !auto) } }, color = if (auto) Pixel.Blue else Pixel.InkSoft, compact = true)
                        PixelButton("Skip", skip, color = Pixel.InkSoft, compact = true)
                    }
                }
            }) { newFlags ->
                flags = newFlags
                model.store.worldSceneDone(scene.id)
                if (index + 1 < episode.scenes.size) model.store.worldStoryProgress(episode.key, index + 1, newFlags)
                index++
            }
        }
        if (logOpen) StoryLog(log) { logOpen = false }
    }
}

@Composable
private fun SceneRunner(model: AppModel, scene: StoryScene, startFlags: Set<String>, modifier: Modifier, log: MutableList<LoggedLine>, logOpen: () -> Boolean, header: @Composable (skip: () -> Unit) -> Unit, onEnd: (Set<String>) -> Unit) {
    val still = model.stillMotion()
    var state by remember(scene.id) { mutableStateOf(SceneState.start(scene, startFlags)) }
    var question by remember(scene.id) { mutableStateOf<SceneEvent.Choice?>(null) }
    val answers = remember(scene.id) { Channel<StoryChoice>(Channel.CONFLATED) }
    var shake by remember(scene.id) { mutableStateOf(0f) }
    var flash by remember(scene.id) { mutableStateOf(0f) }
    val positions = remember(scene.id) { mutableStateMapOf<String, Offset>() }
    val motion = remember(scene.id) { Motion() }
    var toneMillis by remember(scene.id) { mutableStateOf(600) }
    var shown by remember(scene.id) { mutableStateOf("") }
    var typing by remember(scene.id) { mutableStateOf(false) }
    var fast by remember(scene.id) { mutableStateOf(false) }
    var skipped by remember(scene.id) { mutableStateOf(false) }
    var blackout by remember(scene.id) { mutableStateOf(0f) }
    val taps = remember(scene.id) { Channel<Unit>(Channel.CONFLATED) }

    LaunchedEffect(scene.id, skipped) {
        if (skipped) { val end = SceneState.finalOf(scene, state.flags); state = end; positions.clear(); motion.clear(); blackout = 0f; onEnd(end.flags); return@LaunchedEffect }
        fun buddyOf() = model.data.player.buddy ?: model.data.player.pokemon.firstOrNull()
        fun speciesOf(who: String): Int? = faceSpecies(scene, who) ?: if (who == app.pokeplan.world.story.BUDDY) buddyOf()?.speciesId else null
        fun voiceSeed(who: String): String = if (who == app.pokeplan.world.story.BUDDY) buddyOf()?.id ?: who else who
        var lineNo = 0
        val criedAt = mutableMapOf<String, Int>()
        if (!still) StoryCues.opening(scene).forEach { model.effect(it) }
        fun record(who: String?, text: String) { log.add(LoggedLine(who?.let { speakerName(model, scene, it) }?.let { fill(model, it) }, text)) }
        suspend fun awaitAdvance(length: Int) = coroutineScope {
            val timer = launch {
                snapshotFlow { model.data.settings.storyAutoAdvance && !logOpen() }.collectLatest { on -> if (on) { delay(autoAdvanceMillis(length)); taps.trySend(Unit) } }
            }
            taps.receive()
            timer.cancel()
        }
        suspend fun runEvent(e: SceneEvent) {
            when (e) {
                is SceneEvent.Show -> { state = state.apply(e); positions[e.who] = Offset(e.x, e.y) }
                is SceneEvent.Move -> state.actors[e.who]?.let { a ->
                    var cur = positions[e.who] ?: Offset(a.x, a.y)
                    for (p in e.path) {
                        val to = Offset(p.first, p.second)
                        val facing = SceneState.facingOf(cur.x to cur.y, p, state.actors[e.who]?.facing ?: a.facing)
                        state = state.apply(SceneEvent.Face(e.who, facing)); motion.walking[e.who] = facing
                        if (still) positions[e.who] = to
                        else Animatable(cur, Offset.VectorConverter).animateTo(to, tween((hypot(to.x - cur.x, to.y - cur.y) * e.millisPerCell).toInt().coerceAtLeast(1), easing = LinearEasing)) { positions[e.who] = value }
                        cur = to
                    }
                    motion.walking.remove(e.who)
                    state = state.apply(e)
                }
                is SceneEvent.Say -> {
                    val said = e.expression
                    val who = e.who
                    lineNo++
                    if (who != null && said != null) {
                        val before = state.actors[who]?.expression
                        val species = speciesOf(who)
                        if (species != null && StoryCues.cries(before, said) && lineNo - (criedAt[who] ?: -StoryCues.CRY_COOLDOWN_LINES) >= StoryCues.CRY_COOLDOWN_LINES) {
                            criedAt[who] = lineNo
                            model.cry(species, CryVoice.of(voiceSeed(who), said, StoryCues.distance(scene, state.actors[who])))
                            if (!still) delay(StoryCues.CRY_LEAD_MILLIS)
                        } else StoryCues.expression(before, said)?.let { model.effect(it) }
                    }
                    state = state.apply(e)
                    val parsed = StoryText.parse(fill(model, e.text))
                    val full = parsed.text
                    record(who, full)
                    val step = when (e.voice) { Voice.SAY -> 24L; Voice.THINK -> 30L; Voice.SHOUT -> 14L; Voice.WHISPER -> 38L }
                    typing = true; fast = false; shown = ""
                    for (i in 1..full.length) { if (fast || still) break; shown = full.take(i); delay(step); if (i in parsed.pauses && !fast) delay(PAUSE_MILLIS) }
                    shown = full; typing = false
                    awaitAdvance(full.length)
                    model.tap(app.pokeplan.ui.Sfx.CURSOR)
                }
                is SceneEvent.Together -> coroutineScope { e.events.forEach { launch { runEvent(it) } } }
                is SceneEvent.Pose -> {
                    val was = state.actors[e.who]?.pose
                    state = state.apply(e)
                    if (was == Pose.SLEEP && e.pose == Pose.STAND && !still) { motion.acting[e.who] = SpriteAction.WAKE; delay(WAKE_MILLIS); motion.acting.remove(e.who) }
                }
                is SceneEvent.Act -> state.actors[e.who]?.let { a ->
                    if (e.act == Act.NOD || e.act == Act.SHAKE) {
                        if (!still) {
                            val at = positions[e.who] ?: Offset(a.x, a.y)
                            val d = 0.16f
                            val way = if (e.act == Act.NOD) listOf(Offset(at.x, at.y + d), at, Offset(at.x, at.y + d), at) else listOf(Offset(at.x + d, at.y), Offset(at.x - d, at.y), Offset(at.x + d, at.y), at)
                            var cur = at
                            for (to in way) { Animatable(cur, Offset.VectorConverter).animateTo(to, tween(e.act.millis / way.size, easing = LinearEasing)) { positions[e.who] = value }; cur = to }
                        }
                    } else {
                        motion.acting[e.who] = when (e.act) { Act.HOP -> SpriteAction.HOP; Act.SPIN -> SpriteAction.ROTATE; Act.BREATHE -> SpriteAction.DEEP_BREATH; else -> SpriteAction.POSE }
                        if (!still) delay(e.act.millis.toLong())
                        motion.acting.remove(e.who)
                    }
                }
                is SceneEvent.Camera -> { motion.cameraMillis = e.millis; state = state.apply(e); if (!still) delay(e.millis.toLong()) }
                is SceneEvent.Tone -> { toneMillis = e.millis; state = state.apply(e); if (!still) delay(e.millis.toLong()) }
                is SceneEvent.Wait -> if (!still) delay(e.millis.toLong())
                is SceneEvent.Fade -> { val target = if (e.toBlack) 1f else 0f; if (still) blackout = target else Animatable(blackout).animateTo(target, tween(e.millis)) { blackout = value }; state = state.apply(e) }
                is SceneEvent.Emote -> { state = state.apply(e); StoryCues.emote(e.mark)?.let { model.effect(it) }; if (!still) delay(700); state = state.apply(SceneEvent.Emote(e.who, "")) }
                SceneEvent.End -> { state = state.apply(e) }
                is SceneEvent.Shake -> if (!still) { model.effect(StoryCues.shake(e.millis)); for (k in 0 until e.millis / 50) { shake = if (k % 2 == 0) 6f else -6f; delay(50) }; shake = 0f }
                is SceneEvent.Flash -> if (!still) { model.effect(StoryCues.flash()); flash = 1f; Animatable(1f).animateTo(0f, tween(450)) { flash = value } }
                is SceneEvent.Cry -> {
                    val voice = CryVoice.of(voiceSeed(e.who), state.actors[e.who]?.expression, StoryCues.distance(scene, state.actors[e.who]))
                    (speciesOf(e.who) ?: buddyOf()?.speciesId)?.let { model.cry(it, voice) }
                }
                is SceneEvent.Sound -> runCatching { app.pokeplan.ui.Sfx.valueOf(e.name) }.getOrNull()?.let { model.effect(it) }
                is SceneEvent.Choice -> {
                    e.prompt?.let { state = state.apply(SceneEvent.Say(null, it)); shown = fill(model, it); record(null, shown) }
                    question = e
                    val picked = answers.receive()
                    question = null
                    record(BUDDY, fill(model, picked.label))
                    state = state.choose(e, picked)
                }
                is SceneEvent.Branch -> if (e.flag in state.flags) for (n in e.events) runEvent(n)
                else -> state = state.apply(e)
            }
        }
        for (e in scene.events) runEvent(e)
        onEnd(state.flags)
    }

    BoxWithConstraints(modifier) {
    val widthPx = maxWidth.value * LocalDensity.current.density
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "Continue", role = androidx.compose.ui.semantics.Role.Button) { if (typing) fast = true else if (question == null) taps.trySend(Unit) }) {
            when {
                scene.type == SceneType.DIALOGUE -> DialogueView(model, scene, state, still)
                onMap(scene) -> if (scene.type == SceneType.CINEMATIC) Box(Modifier.fillMaxSize().offset(x = shake.dp)) { CinematicView(model, scene, state, positions, motion, still) }
                else StageView(model, scene, state, positions, motion, still)
                else -> {
                    Backdrop(scene, if (scene.type == SceneType.CINEMATIC) 0.3f else 0.1f)
                    Box(Modifier.align(Alignment.Center).offset(x = shake.dp).fillMaxWidth().aspectRatio(GRID_COLUMNS.toFloat() / GRID_ROWS)) {
                        if (scene.type == SceneType.CINEMATIC) CinematicView(model, scene, state, positions, motion, still)
                        else StageView(model, scene, state, positions, motion, still)
                    }
                }
            }
            val tinted by animateColorAsState(tintColor(state.tint), if (still) snap() else tween(toneMillis))
            if (tinted.alpha > 0f) Box(Modifier.fillMaxSize().background(tinted))
            if (flash > 0f) Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = flash)))
            if (blackout > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = blackout)))
        }
        Box(Modifier.align(Alignment.TopCenter)) { header { skipped = true } }
        Column(Modifier.align(Alignment.BottomCenter).widthIn(max = 520.dp).fillMaxWidth().safeDrawingPadding().padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        question?.let { q ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                q.options.forEach { o -> PixelButton(o.label, { answers.trySend(o) }, Modifier.fillMaxWidth(), Pixel.Blue, compact = true) }
            }
        }
        val line = state.line
        val boxPixel = app.pokeplan.ui.launcher.townScale(widthPx)
        val speaker = line?.who?.let { who -> state.actors[who] }
        val face = speaker?.let { faceOf(model, scene, it.id) }
        app.pokeplan.ui.launcher.PmdBox(boxPixel, Modifier.fillMaxWidth().heightIn(min = 112.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
            if (face != null) Portrait(face.formId, face.shiny, face.name, emotion = emotionOf(line.expression ?: speaker.expression), size = pagePortraitSize(), framed = true, cosmetic = face.cosmetic)
            Column(Modifier.weight(1f)) {
            val name = line?.who?.let { speakerName(model, scene, it) }?.let { fill(model, it) }
            val voice = line?.voice ?: Voice.SAY
            Text(
                androidx.compose.ui.text.buildAnnotatedString {
                    if (name != null) { pushStyle(androidx.compose.ui.text.SpanStyle(color = SpeakerColor)); append("$name: "); pop() }
                    append(if (line != null) shown else "")
                },
                Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                style = when (voice) {
                    Voice.SHOUT -> MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                    Voice.THINK -> MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic)
                    Voice.WHISPER -> MaterialTheme.typography.bodyMedium
                    Voice.SAY -> MaterialTheme.typography.bodyLarge
                },
                color = when (voice) { Voice.THINK -> Color(0xFFBFD8FF); Voice.WHISPER -> Color.White.copy(alpha = 0.72f); else -> Color.White },
            )
            Text(if (line != null && !typing && question == null) "▼" else " ", Modifier.fillMaxWidth().semantics { contentDescription = if (line != null && !typing && question == null) "Tap to continue" else "" }, textAlign = androidx.compose.ui.text.style.TextAlign.End, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.6f))
            }
            }
        }
        }
    }
    }
}

@Composable
private fun DialogueView(model: AppModel, scene: StoryScene, state: SceneState, still: Boolean) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cell = maxWidth / GRID_COLUMNS
        val onStage = state.actors.values.toList().take(2)
        if (onMap(scene)) {
            val spots = onStage.indices.map { Offset(if (it == 0) 3.6f else 6.4f, 3.6f) }
            MapStage(scene.background, spots, null, still) { map ->
                onStage.forEachIndexed { i, a ->
                    val face = faceOf(model, scene, a.id) ?: return@forEachIndexed
                    Box(Modifier.offset { map.feet(spots[i].x, spots[i].y) - IntOffset(map.box / 2, map.box) }.size(map.dp(map.box))) {
                        AnimatedSprite(face.formId, face.shiny, face.name, size = map.dp(map.box), animate = !still, ground = 0.dp, mirror = i == 1, fixedScale = map.pixel, cosmetic = face.cosmetic)
                    }
                }
            }
        } else {
            SceneImage(scene.background, Modifier.fillMaxSize(), darkness = 0.1f)
            onStage.forEachIndexed { i, a ->
                val face = faceOf(model, scene, a.id) ?: return@forEachIndexed
                val size = cell * 2.4f
                Box(Modifier.offset(x = cell * (if (i == 0) 3.0f else 7.0f) - size / 2, y = maxHeight * 0.66f - size)) {
                    AnimatedSprite(face.formId, face.shiny, face.name, size = size, animate = !still, ground = 0.dp, mirror = i == 1, cosmetic = face.cosmetic)
                }
            }
        }
    }
}

private const val MAP_TILE = 24
private const val SPRITE_BOX = MAP_TILE * 3

private const val STAGE_CELL = 40f

private const val SPRITE_MIDDLE = 20f

private class StageGrid(val cell: Float, private val x0: Float, private val y0: Float) {
    fun mapX(x: Float) = x0 + x * cell
    fun mapY(y: Float) = y0 + y * cell

    companion object {
        fun of(mapWidth: Int, mapHeight: Int): StageGrid {
            val cell = min(STAGE_CELL, min(mapWidth / GRID_COLUMNS.toFloat(), mapHeight / GRID_ROWS.toFloat()))
            return StageGrid(cell, (mapWidth - cell * GRID_COLUMNS) / 2, (mapHeight - cell * GRID_ROWS) / 2)
        }
    }
}

private class MapScope(val pixel: Int, private val originX: Int, private val originY: Int, private val grid: StageGrid, private val density: Float) {
    val box: Int = SPRITE_BOX * pixel

    fun feet(x: Float, y: Float) = IntOffset((grid.mapX(x).roundToInt() - originX) * pixel, (grid.mapY(y).roundToInt() - originY) * pixel)

    fun dp(px: Int): Dp = (px / density).dp
}

private fun onMap(scene: StoryScene) = scene.dungeonId == null && isGroundMap(scene.background)

@Composable
private fun MapStage(
    background: String, actorsAt: List<Offset>, speakerAt: Offset?, still: Boolean, modifier: Modifier = Modifier.fillMaxSize(),
    darkness: Float = 0.1f, zoom: Int = 0, camera: Pair<Float, Float>? = null, cameraMillis: Int = 500, content: @Composable BoxScope.(MapScope) -> Unit,
) {
    val image = rememberScene(background)
    BoxWithConstraints(modifier.clipToBounds()) {
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        if (image == null) { Box(Modifier.fillMaxSize().background(Color(0xFF8FCB7F))); return@BoxWithConstraints }
        val pixel = max(max((w / 256f).roundToInt(), ceil(w / image.width.toFloat()).toInt()), ceil(h / image.height.toFloat()).toInt()).coerceAtLeast(1) + zoom
        val viewW = ceil(w / pixel.toFloat()).toInt().coerceAtMost(image.width)
        val viewH = ceil(h / pixel.toFloat()).toInt().coerceAtMost(image.height)
        val grid = remember(image) { StageGrid.of(image.width, image.height) }
        fun mapAt(p: Offset) = Offset(grid.mapX(p.x), grid.mapY(p.y) - SPRITE_MIDDLE)
        val points = actorsAt.map(::mapAt)
        val target = when {
            camera != null -> mapAt(Offset(camera.first, camera.second))
            points.isEmpty() -> Offset(image.width / 2f, image.height / 2f)
            else -> {
                val left = points.minOf { it.x }; val right = points.maxOf { it.x }; val top = points.minOf { it.y }; val bottom = points.maxOf { it.y }
                if (right - left + SPRITE_BOX <= viewW * 0.85f && bottom - top + SPRITE_BOX <= viewH * 0.85f) Offset((left + right) / 2, (top + bottom) / 2)
                else speakerAt?.let(::mapAt) ?: Offset(points.sumOf { it.x.toDouble() }.toFloat() / points.size, points.sumOf { it.y.toDouble() }.toFloat() / points.size)
            }
        }
        val look by animateValueAsState(target, Offset.VectorConverter, animationSpec = if (still) snap() else tween(cameraMillis))
        val originX = (look.x - viewW / 2f).roundToInt().coerceIn(0, image.width - viewW)
        val originY = (look.y - viewH / 2f).roundToInt().coerceIn(0, image.height - viewH)
        Canvas(Modifier.fillMaxSize()) {
            val src = IntSize(viewW, viewH)
            drawImage(image, IntOffset(originX, originY), src, IntOffset.Zero, IntSize(src.width * pixel, src.height * pixel), filterQuality = FilterQuality.None)
            if (darkness > 0f) drawRect(Pixel.Night.copy(alpha = darkness.coerceIn(0f, 1f)))
        }
        content(MapScope(pixel, originX, originY, grid, LocalDensity.current.density))
    }
}

private fun actionOf(move: Facing?) = when (move) {
    Facing.UP -> SpriteAction.WALK_UP; Facing.DOWN -> SpriteAction.WALK_DOWN; Facing.LEFT, Facing.RIGHT -> SpriteAction.WALK_SIDE; null -> SpriteAction.IDLE
}

private fun spotsOf(state: SceneState, positions: Map<String, Offset>): List<Offset> = state.actors.values.map { positions[it.id] ?: Offset(it.x, it.y) }

@Composable
private fun MapActors(model: AppModel, scene: StoryScene, state: SceneState, positions: Map<String, Offset>, motion: Motion, map: MapScope, still: Boolean, big: Boolean = false) {
    state.actors.values.sortedBy { positions[it.id]?.y ?: it.y }.forEach { a ->
        val face = faceOf(model, scene, a.id) ?: return@forEach
        val scale = if (big && a.id.startsWith("big_")) 2 else 1
        val boxPx = map.box * scale
        val move = motion.walking[a.id]
        Box(Modifier.offset { (positions[a.id] ?: Offset(a.x, a.y)).let { at -> map.feet(at.x, at.y) } - IntOffset(boxPx / 2, boxPx) }.size(map.dp(boxPx))) {
            AnimatedSprite(
                face.formId, face.shiny, face.name, size = map.dp(boxPx), animate = !still, ground = 0.dp, action = motion.action(a),
                mirror = move == Facing.LEFT, fixedScale = map.pixel * scale,
            )
            a.emote?.let { Text(it, Modifier.align(Alignment.BottomCenter).offset(y = -map.dp(map.pixel * 44 * scale)), style = MaterialTheme.typography.headlineMedium, color = Color(0xFFFFD33D)) }
        }
    }
}

@Composable
private fun StageView(model: AppModel, scene: StoryScene, state: SceneState, positions: Map<String, Offset>, motion: Motion, still: Boolean) {
    if (onMap(scene)) {
        val speaker = state.line?.who?.let { who -> state.actors[who] }?.let { positions[it.id] ?: Offset(it.x, it.y) }
        MapStage(scene.background, spotsOf(state, positions), speaker, still, camera = state.camera, cameraMillis = motion.cameraMillis) { map ->
            state.items.forEach { (id, p) -> ItemIcon(id, Modifier.offset { map.feet(p.first, p.second) - IntOffset(map.box / 6, map.box / 3) }, size = map.dp(map.box / 3), description = null) }
            MapActors(model, scene, state, positions, motion, map, still)
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cell = maxWidth / GRID_COLUMNS
        state.items.forEach { (id, p) ->
            ItemIcon(id, Modifier.offset(x = cell * p.first - cell * 0.4f, y = cell * p.second - cell * 0.8f), size = cell * 0.8f, description = null)
        }
        state.actors.values.sortedBy { positions[it.id]?.y ?: it.y }.forEach { a ->
            val face = faceOf(model, scene, a.id) ?: return@forEach
            val at = positions[a.id] ?: Offset(a.x, a.y)
            val size = cell * 1.9f
            val move = motion.walking[a.id]
            Box(Modifier.offset(x = cell * at.x - size / 2, y = cell * at.y - size)) {
                AnimatedSprite(
                    face.formId, face.shiny, face.name, size = size, animate = !still, ground = 0.dp,
                    action = motion.action(a),
                    mirror = move == Facing.LEFT,
                )
                a.emote?.let { Text(it, Modifier.align(Alignment.TopCenter).offset(y = -(cell * 0.2f)), style = MaterialTheme.typography.headlineMedium, color = Color(0xFFFFD33D)) }
            }
        }
    }
}

@Composable
private fun Backdrop(scene: StoryScene, darkness: Float) {
    val dungeon = scene.dungeonId
    if (dungeon != null && (scene.type == SceneType.DUNGEON || scene.type == SceneType.CINEMATIC)) DungeonFloor(dungeon)
    else SceneImage(scene.background, Modifier.fillMaxSize(), darkness = darkness)
}

private const val FEET_TOP = 1.4f
private const val FEET_BOTTOM = 5.6f

internal fun storyFloor(width: Float, height: Float, tile: Int): IntRange {
    val cell = width / GRID_COLUMNS
    val top = (height - cell * GRID_ROWS) / 2
    val first = ((top + cell * FEET_TOP) / tile).toInt().coerceAtLeast(1)
    return first..((top + cell * FEET_BOTTOM) / tile).toInt().coerceAtLeast(first)
}

@Composable
private fun DungeonFloor(dungeonId: String) {
    val tiles = dungeonTiles(dungeonId)
    val atlas by produceState<ImageBitmap?>(null, tiles) { value = orNull { Res.readBytes("files/tiles/$tiles.png").decodeToImageBitmap() } }
    val tileSize = 24
    val alternates = remember(atlas) { atlas?.let { app.pokeplan.ui.launcher.alternatesFit(it) } ?: booleanArrayOf(true, false, false) }
    Canvas(Modifier.fillMaxSize()) {
        val image = atlas ?: return@Canvas drawRect(Color(0xFF2A2A2A))
        val pixel = (size.width / (tileSize * GRID_COLUMNS)).toInt().coerceAtLeast(1)
        val tilePx = tileSize * pixel
        val cols = (size.width / tilePx).toInt() + 2
        val rows = (size.height / tilePx).toInt() + 2
        fun put(ax: Int, ay: Int, x: Int, y: Int) =
            drawImage(image, IntOffset(ax * tileSize, ay * tileSize), IntSize(tileSize, tileSize), IntOffset(x, y), IntSize(tilePx, tilePx), filterQuality = FilterQuality.None)
        val seed = dungeonId.hashCode()
        val fit = alternates
        val floor = storyFloor(size.width, size.height, tilePx)
        val map = app.pokeplan.ui.launcher.DungeonFloorLayout.build(cols, rows, seed, floorRows = floor.last - floor.first + 1, firstFloor = floor.first)
        val shift = ((cols * tilePx - size.width) / 2).toInt() / pixel * pixel
        for (r in 0 until rows) for (c in 0 until cols) {
            val (ax, ay) = map.atlas(c, r, seed).let { t -> if (t.second == 3 && !fit[t.first]) 0 to 3 else t }
            put(ax, ay, c * tilePx - shift, r * tilePx)
            map.innerCorners(c, r).let { corners -> if (corners != 0) drawInnerCorners(image, corners, c * tilePx - shift, r * tilePx, tileSize, pixel) }
        }
    }
}

private fun faceSpecies(scene: StoryScene, who: String): Int? = scene.cast.firstOrNull { it.id == who }?.speciesId

@Composable
private fun CinematicView(model: AppModel, scene: StoryScene, state: SceneState, positions: Map<String, Offset>, motion: Motion, still: Boolean) {
    Box(Modifier.fillMaxSize()) {
        if (onMap(scene)) {
            MapStage(scene.background, spotsOf(state, positions), state.line?.who?.let { who -> state.actors[who] }?.let { positions[it.id] ?: Offset(it.x, it.y) }, still, darkness = 0.3f, zoom = 1, camera = state.camera, cameraMillis = motion.cameraMillis) { map ->
                MapActors(model, scene, state, positions, motion, map, still, big = true)
            }
        } else {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val cell = maxWidth / GRID_COLUMNS
                state.actors.values.sortedBy { positions[it.id]?.y ?: it.y }.forEach { a ->
                    val face = faceOf(model, scene, a.id) ?: return@forEach
                    val at = positions[a.id] ?: Offset(a.x, a.y)
                    val size = cell * if (a.id.startsWith("big_")) 4.6f else 2.2f
                    val move = motion.walking[a.id]
                    Box(Modifier.offset(x = cell * at.x - size / 2, y = cell * at.y - size)) {
                        AnimatedSprite(
                            face.formId, face.shiny, face.name, size = size, animate = !still, ground = 0.dp,
                            action = motion.action(a),
                            mirror = move == Facing.LEFT,
                        )
                    }
                }
            }
        }
    }
}
