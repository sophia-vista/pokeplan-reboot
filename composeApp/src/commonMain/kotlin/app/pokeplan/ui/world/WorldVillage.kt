package app.pokeplan.ui.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import app.pokeplan.app.world.villageSave
import app.pokeplan.app.world.villageStart
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.battle.BattleSounds
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.rememberRunningSeconds
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.quietClickable
import app.pokeplan.world.Village
import app.pokeplan.world.VillageDefender
import app.pokeplan.world.VillagePhase
import app.pokeplan.world.VillagePoint
import app.pokeplan.world.VillageRun
import app.pokeplan.world.VillageStand
import app.pokeplan.world.VillageState
import app.pokeplan.world.VillageWalker
import kotlin.math.abs

private const val MON_BOX = 48
private const val FEET = 8
private const val MOST_OWED = 1.0
private const val LOOK_AHEAD = 6.0
private const val POST_RADIUS = 16f
private const val BAR_WIDE = 24f
private const val BAR_HIGH = 4f
private const val BAR_LIFT = 34f
private const val DOUBLE = 2
private const val ABOVE_ALL = 10_000f
private const val STARS = 3

@Composable
internal fun VillageView(model: AppModel, onBack: () -> Unit) {
    var village by remember { mutableStateOf(model.data.world.village) }
    var run by remember { mutableStateOf(village.run) }
    var post by remember { mutableStateOf<Int?>(null) }
    var paused by remember { mutableStateOf(run?.phase == VillagePhase.FIGHT) }
    var pace by remember { mutableIntStateOf(1) }
    val foreground = rememberInForeground()
    val still = model.stillMotion()
    val fighting = run?.phase == VillagePhase.FIGHT
    val running = fighting && !paused && foreground
    val clock = rememberRunningSeconds(running)

    fun keep(next: VillageRun) {
        village = model.store.villageSave(next)
    }

    fun change(next: VillageRun, sound: Sfx) {
        model.tap(sound)
        run = next
        keep(next)
    }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var counted = clock.value
        var owed = 0.0
        snapshotFlow { clock.value }.collect { now ->
            owed = (owed + (now - counted) * pace).coerceAtMost(MOST_OWED)
            counted = now
            var next = run ?: return@collect
            var moved = false
            while (owed >= Village.STEP && next.phase == VillagePhase.FIGHT) {
                next = Village.tick(next)
                owed -= Village.STEP
                moved = true
            }
            if (moved) {
                BattleSounds.of(run, next)?.let { model.tap(it) }
                run = next
                if (next.phase != VillagePhase.FIGHT) keep(next)
            }
        }
    }
    GameSession(model, foreground, save = {
        run?.let { keep(it) }
        if (run?.phase == VillagePhase.FIGHT) paused = true
    }, leave = { run?.let { model.store.villageSave(it) } })

    val subtitle = run?.let { "Jubilife Village   Wave ${it.wave} of ${Village.WAVES}" } ?: "Jubilife Village"
    SectionScaffold("Village Defence", subtitle, onBack = onBack, color = Module.WORLD.look.header, trailing = { VillagePurse(run, village) }, scroll = false, region = true) {
        if (post != null) UpTo { post = null }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            val playing = run?.takeIf { !it.over }
            VillageMap(run, post, still, held = fighting && paused) { picked ->
                if (playing != null && playing.phase != VillagePhase.BOOST) {
                    model.tap(Sfx.CURSOR)
                    post = picked
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.L, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                val now = run
                val chosen = post
                when {
                    now == null || now.over -> Ending(now, village) {
                        model.tap(Sfx.SELECT)
                        village = model.store.villageStart()
                        run = village.run
                        post = null
                        paused = false
                    }
                    now.phase == VillagePhase.BOOST -> Boosts(now) { boost ->
                        post = null
                        change(Village.pick(now, boost), Sfx.ITEM_GET)
                    }
                    chosen != null -> {
                        val stand = now.at(chosen)
                        if (stand == null) Recruits(now, chosen) { kind ->
                            change(Village.place(now, kind, chosen), Sfx.SELECT)
                            post = null
                        } else Stationed(now, stand, onTrain = { change(Village.train(now, chosen), Sfx.ITEM_GET) }, onSendBack = {
                            change(Village.sendBack(now, chosen), Sfx.SELECT)
                            post = null
                        })
                        PixelButton("Back to the village", { post = null }, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
                    }
                    now.phase == VillagePhase.PLAN -> {
                        Briefing(now)
                        PixelButton("Start wave ${now.wave}", {
                            paused = false
                            change(Village.begin(now), Sfx.WAVE)
                        }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, enabled = now.stands.isNotEmpty(), main = true)
                    }
                    else -> {
                        Fight(now)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            PixelButton(if (paused) "Go on" else "Pause", { model.tap(Sfx.CURSOR); paused = !paused }, Modifier.weight(1f), color = Module.WORLD.look.accent, main = true)
                            PixelButton(if (pace == 1) "Double speed" else "Normal speed", { model.tap(Sfx.CURSOR); pace = if (pace == 1) DOUBLE else 1 }, Modifier.weight(1f), color = Pixel.InkSoft)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VillagePurse(run: VillageRun?, village: VillageState) {
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Purse("${run?.supplies ?: Village.START_SUPPLIES}", "supplies")
        Stars(village.stars)
    }
}

@Composable
private fun Stars(count: Int) {
    Row(Modifier.semantics(mergeDescendants = true) { contentDescription = "$count of $STARS stars" }, horizontalArrangement = Arrangement.spacedBy(Spacing.Tight)) {
        repeat(STARS) { Glyph("star", if (it < count) Pixel.Yellow else Pixel.InkSoft, size = Sizes.IconS) }
    }
}

private fun formOf(run: VillageRun, kind: VillageDefender): Int =
    if (kind == VillageDefender.GUEST) run.guestForm else Dex.defaultForm(kind.species).id

private fun shinyOf(run: VillageRun, kind: VillageDefender): Boolean = kind == VillageDefender.GUEST && run.guestShiny

private fun facing(dx: Double, dy: Double, side: SpriteAction, up: SpriteAction, down: SpriteAction): SpriteAction =
    if (abs(dx) >= abs(dy)) side else if (dy < 0) up else down

@Composable
private fun VillageMap(run: VillageRun?, picked: Int?, still: Boolean, held: Boolean, onPost: (Int) -> Unit) {
    val plate = gamePicture("hisui/village")
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f).clipToBounds().background(Pixel.Shade)) {
        val wide = constraints.maxWidth
        val unit = wide / Village.MAP.toFloat()
        val scale = (wide / Village.MAP).coerceAtLeast(1) + 1
        fun at(point: VillagePoint) = Offset(point.x.toFloat() * unit, point.y.toFloat() * unit)
        plate?.let { Image(it, "Jubilife Village", Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.High) }
        Canvas(Modifier.fillMaxSize()) {
            Village.posts.forEachIndexed { i, point ->
                val taken = run?.at(i) != null
                drawCircle(Pixel.Outline.copy(alpha = if (taken) 0.25f else 0.55f), POST_RADIUS * unit, at(point))
                drawCircle(if (i == picked) Pixel.Yellow else Color.White, POST_RADIUS * unit, at(point), style = Stroke(2 * unit))
            }
            val stand = picked?.let { run?.at(it) }
            if (run != null && stand != null) drawCircle(Color.White, Village.reach(run, stand.kind).toFloat() * unit, at(Village.posts[stand.post]), style = Stroke(2 * unit))
        }
        Village.posts.forEachIndexed { i, point ->
            val here = at(point)
            val half = (POST_RADIUS * unit * 1.5f).toInt()
            val who = run?.at(i)?.kind?.label ?: "free"
            Box(
                Modifier.offset(pixelsDp(here.x.toInt() - half), pixelsDp(here.y.toInt() - half)).size(pixelsDp(half * 2))
                    .zIndex(ABOVE_ALL).quietClickable { onPost(i) }.semantics { contentDescription = "Post ${i + 1}, $who" },
            )
        }
        if (run != null) {
            run.stands.forEach { stand -> key(stand.post, stand.kind) { StandSprite(run, stand, at(Village.posts[stand.post]), scale, still || held) } }
            run.walkers.forEach { walker -> key(run.wave, walker.id) { FoeSprite(walker, at(Village.spot(walker.gone)), scale, still || held) } }
            Canvas(Modifier.fillMaxSize().zIndex(ABOVE_ALL - 1)) {
                run.walkers.forEach { walker ->
                    val here = at(Village.spot(walker.gone))
                    val left = here.x - BAR_WIDE / 2 * unit
                    val top = here.y - BAR_LIFT * unit
                    drawRect(Pixel.Outline, Offset(left, top), Size(BAR_WIDE * unit, BAR_HIGH * unit))
                    drawRect(Pixel.Green, Offset(left, top), Size(BAR_WIDE * unit * (walker.hp / walker.full).toFloat().coerceIn(0f, 1f), BAR_HIGH * unit))
                }
            }
        }
    }
}

@Composable
private fun StandSprite(run: VillageRun, stand: VillageStand, at: Offset, scale: Int, still: Boolean) {
    var rested by remember { mutableIntStateOf(stand.strikes) }
    val from = Village.posts[stand.post]
    val dx = stand.aimX - from.x
    val dy = stand.aimY - from.y
    val striking = run.phase == VillagePhase.FIGHT && stand.strikes > rested
    val action = if (striking) facing(dx, dy, SpriteAction.ATTACK_SIDE, SpriteAction.ATTACK_UP, SpriteAction.ATTACK) else SpriteAction.IDLE
    val box = MON_BOX * scale
    Box(Modifier.offset(pixelsDp(at.x.toInt() - box / 2), pixelsDp(at.y.toInt() - box + FEET * scale)).zIndex(at.y)) {
        AnimatedSprite(
            formOf(run, stand.kind), shinyOf(run, stand.kind), "${stand.kind.label}, level ${stand.level}", size = pixelsDp(box),
            animate = !still, ground = pixelsDp(0), action = action, actionKey = stand.strikes, onActionDone = { rested = stand.strikes },
            fixedScale = scale, mirror = striking && abs(dx) >= abs(dy) && dx < 0,
        )
    }
}

@Composable
private fun FoeSprite(walker: VillageWalker, at: Offset, scale: Int, still: Boolean) {
    val here = Village.spot(walker.gone)
    val next = Village.spot(walker.gone + LOOK_AHEAD)
    val dx = next.x - here.x
    val dy = next.y - here.y
    val box = MON_BOX * scale
    Box(Modifier.offset(pixelsDp(at.x.toInt() - box / 2), pixelsDp(at.y.toInt() - box + FEET * scale)).zIndex(at.y)) {
        AnimatedSprite(
            Dex.defaultForm(walker.kind.species).id, false, walker.kind.label, size = pixelsDp(box), animate = !still, ground = pixelsDp(0),
            action = facing(dx, dy, SpriteAction.WALK_SIDE, SpriteAction.WALK_UP, SpriteAction.WALK_DOWN),
            fixedScale = scale, mirror = abs(dx) >= abs(dy) && dx < 0,
        )
    }
}

private fun coming(wave: Int): String = Village.wave(wave).joinToString { (foe, count) -> if (count == 1) foe.label else "$count ${foe.label}" }

@Composable
private fun Briefing(run: VillageRun) {
    GamePanel(Modifier.fillMaxWidth()) {
        Text("Next: ${coming(run.wave)}", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
        BookLine("Gate", "${run.gate} of ${Village.GATE}")
        Text("Tap a post to place or train.", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
    }
}

@Composable
private fun Fight(run: VillageRun) {
    GamePanel(Modifier.fillMaxWidth()) {
        Text(coming(run.wave), style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
        BookLine("Gate", "${run.gate} of ${Village.GATE}")
        val left = Village.size(run.wave) - run.sent + run.walkers.size
        BookLine("Still coming", "$left")
        PixelBar(1f - left / Village.size(run.wave).toFloat(), label = "Wave, $left still coming")
    }
}

@Composable
private fun Recruits(run: VillageRun, post: Int, onPick: (VillageDefender) -> Unit) {
    Text("Who takes post ${post + 1}?", style = MaterialTheme.typography.titleLarge, color = Pixel.Ink)
    val free = Village.placeable(run)
    if (free.isEmpty()) Text("Everyone has a post already.", style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
    free.forEach { kind ->
        val price = if (kind.cost == 0) "Free" else if (run.supplies >= kind.cost) "${kind.cost} supplies" else "Needs ${kind.cost} supplies"
        GamePokemonRow(formOf(run, kind), shinyOf(run, kind), kind.label, "$price, ${kind.knack}") { onPick(kind) }
    }
}

@Composable
private fun Stationed(run: VillageRun, stand: VillageStand, onTrain: () -> Unit, onSendBack: () -> Unit) {
    GamePanel(Modifier.fillMaxWidth()) {
        Text("${stand.kind.label}, level ${stand.level}", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
        Text(stand.kind.knack, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        BookLine("Hits", "${Village.hit(run, stand).toInt()}")
        BookLine("Reaches", "${Village.reach(run, stand.kind).toInt()}")
    }
    if (stand.level < Village.LEVELS) {
        val cost = Village.trainingCost(stand)
        PixelButton("Train, $cost supplies", onTrain, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, enabled = run.supplies >= cost, main = true)
    }
    if (Village.canSendBack(run)) PixelButton("Send back, +${Village.spent(stand)} supplies", onSendBack, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
}

@Composable
private fun Boosts(run: VillageRun, onPick: (app.pokeplan.world.VillageBoost) -> Unit) {
    Text("Wave ${run.wave} held. Pick one boost.", style = MaterialTheme.typography.titleLarge, color = Pixel.Ink)
    Village.offers(run).forEach { boost ->
        PixelButton("${boost.label}: ${boost.does}", { onPick(boost) }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, maxLines = 2)
    }
}

@Composable
private fun Ending(run: VillageRun?, village: VillageState, onStart: () -> Unit) {
    GamePanel(Modifier.fillMaxWidth()) {
        val title = when (run?.phase) {
            VillagePhase.WON -> "The village held"
            VillagePhase.LOST -> "The gate fell on wave ${run?.wave}"
            else -> "Wild Pokémon are on the road"
        }
        Text(title, style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
        if (run != null && run.phase == VillagePhase.WON) Stars(Village.stars(run))
        BookLine("Most waves held", "${village.best} of ${Village.WAVES}")
        BookLine("Villages saved", "${village.wins}")
    }
    PixelButton(if (run == null) "Start the defence" else "Defend again", onStart, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
}
