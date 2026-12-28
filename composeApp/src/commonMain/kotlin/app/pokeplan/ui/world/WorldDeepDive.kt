package app.pokeplan.ui.world

import app.pokeplan.ui.launcher.floorImage
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.drawText
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.pokeplan.app.world.diveSave
import app.pokeplan.app.world.diveCamp
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Sfx
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.aspectRatio
import app.pokeplan.ui.AnimatedSprite
import androidx.compose.foundation.background
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.decodeAsset
import app.pokeplan.ui.launcher.Autotile
import app.pokeplan.ui.launcher.FloorTrap
import app.pokeplan.ui.launcher.TownCell
import app.pokeplan.ui.launcher.TownMap
import app.pokeplan.ui.launcher.TownTiles
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.rememberRunningSeconds
import app.pokeplan.ui.screens.LocalReduceMotion
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.world.DeepDive
import app.pokeplan.world.DiveSnare
import app.pokeplan.world.DiveKind
import app.pokeplan.world.DiveHit
import app.pokeplan.world.grid.REGULAR
import app.pokeplan.world.DiveUpgrade
import app.pokeplan.world.DiveSkill
import app.pokeplan.world.DiveProgress
import app.pokeplan.world.DiveRoom
import app.pokeplan.world.DiveNote
import app.pokeplan.world.DiveSpot
import app.pokeplan.world.DiveState
import app.pokeplan.world.DiveStarters
import app.pokeplan.world.DiveStatus
import app.pokeplan.world.DiveDoor
import app.pokeplan.world.DiveEvents
import app.pokeplan.world.DiveFloors
import app.pokeplan.world.DivePerks
import app.pokeplan.world.DiveRun
import app.pokeplan.world.DiveUnit
import app.pokeplan.ui.battle.MoveEffect
import app.pokeplan.ui.battle.moveEffect
import app.pokeplan.world.DiveMoves
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val STAIRS_AT = 27
private const val CARPET_AT = 30
private const val TILES_ACROSS = 11
private const val KEEPER = -99
private const val LAST_FRAME = 0.001f
private const val GROUND_DIM = 0.22f
private const val REPEAT_MILLIS = 220L
private const val FRAME_MILLIS = 16L
private const val SAVE_TURNS = 5
private const val CONTROLS_SHARE = 0.45f
private const val BOX_CLEAR = 0.2f
private const val ROOM_WIDE = 542
private const val ROOM_TALL = 340
private const val GUILD_MASTER = 40
private const val MASTER_SIZE = 0.34f
private const val MASTER_DOWN = 0.1f

private enum class CampSection(val title: String) { UPGRADES("Upgrades"), SKILLS("IQ skills"), PARTNERS("Partners") }

private val LOUD = setOf(DiveNote.HOUSE, DiveNote.SHOP_THIEF, DiveNote.SHOP_SHORT, DiveNote.BOSS_FIRST, DiveNote.SURVIVED, DiveNote.HUNGRY, DiveNote.STARVING)
private const val TREASURE_BOX = "pmd2-067"

private val DiveKind.title: String get() = when (this) {
    DiveKind.APPLE -> "Apple"
    DiveKind.PEBBLE -> "Geo Pebble"
    DiveKind.TREASURE -> "Treasure"
    DiveKind.POKE -> "Poké"
    DiveKind.GUMMI -> "Gummi"
}

private val DiveKind.icon: String get() = when (this) {
    DiveKind.APPLE -> "pmd2-021"
    DiveKind.PEBBLE -> "pmd2-033"
    DiveKind.TREASURE -> TREASURE_BOX
    DiveKind.POKE -> app.pokeplan.world.PmdArt.POKE_COIN
    DiveKind.GUMMI -> "pmd2-045"
}

private val DiveSnare.tile: Int get() = when (this) {
    DiveSnare.POISON -> FloorTrap.POISON.tile
    DiveSnare.WARP -> FloorTrap.WARP.tile
    DiveSnare.SLUMBER -> FloorTrap.SLUMBER.tile
    DiveSnare.TRIP -> FloorTrap.TRIP.tile
}

internal fun diveCell(square: Char): TownCell = when (square) {
    DiveFloors.GROUND -> TownCell.GROUND
    DiveFloors.WATER -> TownCell.WATER
    else -> TownCell.WALL
}

private fun zoom(width: Float): Int = (width / (TILES_ACROSS * ATLAS_TILE)).roundToInt().coerceAtLeast(1)

private class DiveCast(val strips: Map<Pair<Int, SpriteAction>, Strip>)

private val POSES = listOf(
    SpriteAction.WALK_DOWN, SpriteAction.WALK_SIDE, SpriteAction.WALK_UP, SpriteAction.ATTACK, SpriteAction.ATTACK_SIDE, SpriteAction.ATTACK_UP, SpriteAction.HURT, SpriteAction.HURT_SIDE,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DeepDiveView(model: AppModel, onBack: () -> Unit) {
    var progress by remember { mutableStateOf(model.data.world.diveProgress) }
    fun fresh(hero: Int): DiveState {
        val seed = model.store.nowMillis
        val made = DiveFloors.make(seed, 1, before = model.data.world.diveProgress.lastStart)
        return DeepDive.start(made.map, made.stairs, seed, hero, model.data.world.diveProgress, made.shop, made.house, made.rooms)
    }
    var state by remember { mutableStateOf(model.data.world.dive?.let { DeepDive.prepared(it) }) }
    var before by remember { mutableStateOf(state) }
    var camp by remember { mutableStateOf(state?.let { it.status != DiveStatus.PLAYING } ?: true) }
    var picking by remember { mutableStateOf(false) }
    var mapSize by remember { mutableStateOf(DiveMapSize.CORNER) }
    var listing by remember { mutableStateOf(false) }
    fun change(edit: (DiveProgress) -> DiveProgress) {
        model.store.diveCamp(edit)
        progress = model.data.world.diveProgress
    }
    fun keep(run: DiveState) {
        val saved = model.store.diveSave(run)
        progress = model.data.world.diveProgress
        if (saved != run && state == run) state = saved
    }
    LaunchedEffect(Unit) { state?.takeIf { it != model.data.world.dive }?.let(::keep) }
    val foreground = rememberInForeground()
    GameSession(model, foreground, save = { state?.let(::keep) }, leave = { state?.let { model.store.diveSave(it) } })

    fun take(next: DiveState) {
        val old = state
        if (next == old) return
        before = old
        state = next
        when {
            next.status == DiveStatus.CLEARED || (next.atStairs && next.floor == DiveRun.WIN_FLOOR && old?.atStairs == false) -> model.tap(Sfx.MISSION_SUCCESS)
            next.note == DiveNote.BEAT -> { model.haptic(); model.tap(Sfx.ITEM_GET) }
            next.note == DiveNote.HIT || next.note == DiveNote.HURT -> model.haptic()
            next.note == DiveNote.HOUSE || next.note == DiveNote.SHOP_THIEF -> { model.haptic(); model.tap(Sfx.SURPRISE) }
            next.note == DiveNote.SHOP_PAID -> model.tap(Sfx.ITEM_GET)
        }
        if (old == null || next.floor != old.floor || next.bosses != old.bosses || next.status != DiveStatus.PLAYING || next.turn % SAVE_TURNS == 0) keep(next)
    }

    fun toward(target: DiveSpot) {
        val now = state ?: return
        if (target == now.hero.spot) take(DeepDive.wait(now))
        else DeepDive.next(now, target)?.let { take(DeepDive.step(now, it)) }
    }

    fun deeper(door: DiveDoor) {
        val now = state?.takeIf { it.atStairs } ?: return
        model.tap(Sfx.STAIRS_DOWN)
        val made = DiveFloors.make(now.seed, now.floor + 1, door, now.after)
        take(DeepDive.descend(now, made.map, made.stairs, made.shop, made.house, made.rooms, door))
    }

    val inside = state?.takeIf { !camp && !picking }
    SectionScaffold(
        "Guild Expedition", inside?.let(::diveLine), onBack = onBack, color = Module.WORLD.look.header, scroll = false, region = true,
        trailing = { inside?.let { DivePurse(it) } },
        note = if (inside == null) app.pokeplan.ui.theme.HeaderNote() else app.pokeplan.ui.theme.HeaderNote(inside.belly <= DeepDive.PECKISH, "Show your upgrades") { listing = !listing },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
        val tall = maxHeight
        Column(Modifier.fillMaxSize().padding(horizontal = Spacing.S, vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            val now = state
            if (picking && progress.offer.isNotEmpty()) {
                DiveStarterPick(progress.offer, onPick = { species ->
                    change(DiveStarters::taken)
                    take(fresh(species))
                    before = null
                    picking = false
                    camp = false
                }, onBack = { picking = false })
                return@Column
            }
            if (camp || now == null) {
                DiveCamp(progress, onDive = { change { DiveStarters.offer(it, model.store.nowMillis) }; picking = true }, onChange = { change(it); model.tap(Sfx.SELECT) })
                return@Column
            }
            DiveHealth(now.hero)
            now.allies.forEach { DiveHealth(it.unit) }
            val playing = now.status == DiveStatus.PLAYING
            val picking = playing && DivePerks.waiting(now)
            val asked = DiveEvents.waiting(now)
            val choosing = picking || asked != null || (playing && now.atStairs) || listing
            Box(Modifier.fillMaxWidth().weight(1f)) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                        DiveScene(now, before, Modifier.fillMaxSize(), mapSize, { mapSize = mapSize.next() }, ::toward)
                        if (playing && !choosing && now.note != DiveNote.NONE) {
                            val width = constraints.maxWidth.toFloat()
                            val tile = zoom(width) * ATLAS_TILE
                            val down = constraints.maxHeight.toFloat() / tile
                            val low = now.hero.spot.y - diveCamera(now, width / tile, down).y > down * BOX_CLEAR
                            DiveSays(message(now), now.note in LOUD, Modifier.align(if (low) Alignment.TopCenter else Alignment.BottomCenter).padding(Spacing.XS))
                        }
                    }
                    Column(Modifier.fillMaxWidth().heightIn(max = tall * CONTROLS_SHARE).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        if (playing && now.owed.isNotEmpty() && now.shop?.contains(now.hero.spot) == true) {
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                                Text("To pay: ${DeepDive.tab(now)}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                PixelButton("Put it back", { state?.let { take(DeepDive.putBack(it)) } }, color = Pixel.InkSoft, compact = true)
                            }
                        }
                        when {
                        now.status != DiveStatus.PLAYING -> TextBox {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                Text(ending(now), style = MaterialTheme.typography.titleMedium)
                                Text("Kept ${now.treasure} treasure, ${now.gummis} ${if (now.gummis == 1) "Gummi" else "Gummis"}.", style = MaterialTheme.typography.bodyMedium)
                                PixelButton("Back to camp", { camp = true }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent)
                            }
                        }
                        else -> {
                            val attacks = DeepDive.attacks(now)
                            MoveKeys(attacks.size) { slot, modifier ->
                                val attack = attacks[slot]
                                val left = now.pp.getOrElse(slot) { 0 }
                                val reach = DeepDive.targets(now, slot).isNotEmpty()
                                MoveKey(
                                    attack.name, attack.type, modifier, uses = "$left", tag = attack.range.title, ready = left > 0 && reach,
                                    state = if (left == 0) "Used up" else if (reach) "" else "No target", enabled = left > 0,
                                ) { state?.let { take(DeepDive.cast(it, slot)) } }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                now.bag.forEachIndexed { slot, kind ->
                                    DiveBagKey(kind.icon, if (kind == DiveKind.APPLE) "Eat Apple" else "Throw Pebble") { state?.let { take(DeepDive.use(it, slot)) } }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                    PixelButton("Attack", { state?.let { take(DeepDive.swing(it)) } }, color = Module.WORLD.look.accent, compact = true)
                                    PixelButton("Wait", { state?.let { take(DeepDive.wait(it)) } }, color = Pixel.InkSoft, compact = true)
                                    PixelButton("Map", { mapSize = mapSize.next() }, color = Pixel.InkSoft, compact = true)
                                }
                            }
                        }
                        }
                    }
                }
                if (choosing) {
                    Column(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Pixel.Paper).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Spacing.S),
                    ) {
                        when {
                            listing -> DivePerkList(now) { listing = false }
                            picking -> {
                                DiveSays(message(now), true)
                                DivePerkPick(now) { perk -> model.tap(Sfx.SELECT); state?.let { take(DivePerks.pick(it, perk)); state?.let(::keep) } }
                            }
                            asked != null -> {
                                DiveSays(message(now), true)
                                DiveAskPick(now, asked) { at -> model.tap(Sfx.SELECT); state?.let { take(DiveEvents.choose(it, at)); state?.let(::keep) } }
                            }
                            else -> {
                                DiveSays(message(now), true)
                                DiveDoors(now, ::deeper, { state?.let { take(DeepDive.leave(it)) } }, { state?.let { take(DeepDive.stay(it)) } })
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

private fun ending(state: DiveState): String = when (state.status) {
    DiveStatus.CLEARED -> "You won the expedition on B${state.floor}F!"
    DiveStatus.LEFT -> "You left on B${state.floor}F."
    else -> "${name(state.hero)} fainted on B${state.floor}F."
}

private fun name(unit: DiveUnit): String = Dex.species(unit.species).name

private fun message(state: DiveState): String {
    val who = if (state.noteSpecies > 0) Dex.species(state.noteSpecies).name else ""
    return when (state.note) {
        DiveNote.HIT -> "You hit $who."
        DiveNote.HURT -> "$who hit you."
        DiveNote.BEAT -> "$who fainted."
        DiveNote.PARTNER_DOWN -> "$who fainted. Back next floor."
        DiveNote.STAIRS -> if (state.floor == DiveRun.WIN_FLOOR) "Expedition won! Go on, or finish here." else "You found the stairs. Where next?"
        DiveNote.HUNGRY -> "Your belly is rumbling."
        DiveNote.STARVING -> "Starving! Eat an Apple."
        DiveNote.NONE -> "Find the stairs."
        DiveNote.SHOP_WELCOME -> "Welcome! Welcome! ♪"
        DiveNote.SHOP_TAB -> "Added to your tab."
        DiveNote.SHOP_PAID -> "Thank you! So very much! ♪"
        DiveNote.SHOP_SHORT -> "You don't seem to have enough money."
        DiveNote.SHOP_THIEF -> "My precious merchandise! Catch that thief!"
        DiveNote.SHOP_RETURNED -> "You put it back."
        DiveNote.HOUSE -> "It's a Monster House!"
        DiveNote.FOUND -> "You picked something up."
        DiveNote.BAG_FULL -> "Your bag is full."
        DiveNote.ATE -> "The Apple restored health."
        DiveNote.THREW -> "The Pebble hit $who."
        DiveNote.NO_TARGET -> "No foe is close enough."
        DiveNote.POISON -> "A Poison Trap!"
        DiveNote.WARP -> "A Warp Trap!"
        DiveNote.SLUMBER -> "A Slumber Trap! You dozed off."
        DiveNote.TRIP -> "You tripped and dropped something."
        DiveNote.BOSS_FIRST -> "Beat the boss first."
        DiveNote.LEVEL -> "You grew a level!"
        DiveNote.SURVIVED -> "You held on!"
        DiveNote.NO_PP -> "That move is used up."
        DiveNote.SUPER -> "Super effective on $who!"
        DiveNote.RESISTED -> "$who barely felt it."
        DiveNote.AILMENT -> "$who is suffering."
        DiveNote.EVOLVED -> "You evolved into $who!"
        DiveNote.JOINED -> "$who joined you!"
        DiveNote.VAULT -> "A room full of treasure!"
        DiveNote.EVENT -> "Something is here."
    }
}

@Composable
private fun DiveScene(state: DiveState, before: DiveState?, modifier: Modifier, mapSize: DiveMapSize, resizeMap: () -> Unit, toward: (DiveSpot) -> Unit) {
    val mapNow by rememberUpdatedState(mapSize)
    val resize by rememberUpdatedState(resizeMap)
    val reduce = LocalReduceMotion.current
    val foreground = rememberInForeground()
    val clock = rememberRunningSeconds(!reduce && foreground)
    val atlas = floorImage(DiveRun.places[state.dungeon].tiles)
    val walls = floorImage("${DiveRun.places[state.dungeon].tiles}-auto")
    val things = floorImage("floor-traps")
    val icons by produceState(emptyMap<DiveKind, ImageBitmap>()) {
        value = DiveKind.entries.mapNotNull { kind -> decodeAsset("files/pmditems/${kind.icon}.png")?.let { kind to it } }.toMap()
    }
    val species = DiveRun.places[state.dungeon].let { listOf(state.hero.species, DeepDive.KECLEON) + state.allies.map { a -> a.unit.species } + it.foes + it.boss + state.foes.map { foe -> foe.species } }.distinct()
    val cast by produceState<DiveCast?>(null, species) {
        value = DiveCast(species.flatMap { n -> POSES.mapNotNull { a -> strip(Dex.defaultForm(n).id, a)?.let { (n to a) to it } } }.toMap())
    }
    val known = (listOf(REGULAR) + state.moves + state.allies.flatMap { it.moves } + (DiveRun.places[state.dungeon].let { it.foes + it.boss } + DeepDive.KECLEON).map(DiveMoves::signature)).toSet()
    val effects by produceState(emptyMap<Int, MoveEffect>(), known) { value = known.mapNotNull { move -> moveEffect(move)?.let { move to it } }.toMap() }
    val play = remember(state.turn, state.floor) {
        val acts = state.acts.filter { act -> DeepDive.visible(state, act.from) || act.hits.any { DeepDive.visible(state, it.spot) } }
        divePlay(if (reduce) emptyList() else acts) { effects[it]?.millis ?: 0 }
    }
    val clockwork = remember(play) { Animatable(if (reduce) play.total.toFloat() else 0f) }
    LaunchedEffect(clockwork) { clockwork.animateTo(play.total.toFloat(), tween(play.total, easing = LinearEasing)) }
    val busy by rememberUpdatedState { clockwork.value < play.total }
    val scope = rememberCoroutineScope()
    val act by rememberUpdatedState(toward)
    val latest by rememberUpdatedState(state)
    val measure = rememberTextMeasurer()
    val small = MaterialTheme.typography.labelMedium
    val loud = MaterialTheme.typography.titleMedium
    val map = remember(state.map) {
        TownMap(state.map.first().length, state.map.size, state.map.flatMap { row -> row.map(::diveCell) }.toTypedArray())
    }
    Canvas(
        modifier.border(2.dp, Pixel.Ink).clipToBounds()
            .semantics {
                val wares = state.items.filter { it.price > 0 }.joinToString(", ") { "${it.kind.title} ${it.price}" }
                contentDescription = if (wares.isEmpty()) "The dungeon floor" else "The dungeon floor. For sale: $wares"
                customActions = listOf("Step up" to (0 to -1), "Step down" to (0 to 1), "Step left" to (-1 to 0), "Step right" to (1 to 0)).map { (label, way) ->
                    CustomAccessibilityAction(label) { act(DiveSpot(latest.hero.spot.x + way.first, latest.hero.spot.y + way.second)); true }
                } + CustomAccessibilityAction("Change map size") { resize(); true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val tile = zoom(size.width.toFloat()) * ATLAS_TILE
                    val seen = diveCamera(latest, size.width.toFloat() / tile, size.height.toFloat() / tile)
                    val hero = latest.hero.spot
                    val dx = (seen.x + (down.position.x - size.width / 2f) / tile).roundToInt() - hero.x
                    val dy = (seen.y + (down.position.y - size.height / 2f) / tile).roundToInt() - hero.y
                    act(DiveSpot(hero.x + dx, hero.y + dy))
                    val held = scope.launch {
                        while (true) {
                            delay(REPEAT_MILLIS)
                            while (busy()) delay(FRAME_MILLIS)
                            val from = latest.hero.spot
                            act(DiveSpot(from.x + dx, from.y + dy))
                        }
                    }
                    waitForUpOrCancellation()
                    held.cancel()
                }
            },
    ) {
        val pixel = zoom(size.width)
        val tile = ATLAS_TILE * pixel
        val at = clockwork.value.roundToInt()
        val t = play.glide(at)
        val old = before?.takeIf { it.floor == state.floor }
        fun eased(unit: DiveUnit, was: DiveUnit?): Offset {
            val from = was?.spot ?: unit.spot
            return Offset(from.x + (unit.spot.x - from.x) * t, from.y + (unit.spot.y - from.y) * t)
        }
        val across = size.width / tile
        val down = size.height / tile
        val aim = diveCamera(state, across, down)
        val from = old?.let { diveCamera(it, across, down) } ?: aim
        val camera = Offset(from.x + (aim.x - from.x) * t, from.y + (aim.y - from.y) * t)
        val middle = DiveSpot(camera.x.roundToInt(), camera.y.roundToInt())
        fun place(spot: Offset) = Offset(size.width / 2 + (spot.x - camera.x) * tile, size.height / 2 + (spot.y - camera.y) * tile)
        drawRect(Pixel.Outline)
        val image = atlas ?: return@Canvas
        val reachX = (size.width / tile / 2).toInt() + 2
        val reachY = (size.height / tile / 2).toInt() + 2
        val seed = state.stairs.x * 31 + state.stairs.y
        val wide = state.map.first().length
        fun known(x: Int, y: Int) = x in 0 until wide && y in state.map.indices && y * wide + x in state.seen
        for (y in (middle.y - reachY)..(middle.y + reachY)) for (x in (middle.x - reachX)..(middle.x + reachX)) {
            if (!known(x, y)) continue
            val corner = place(Offset(x - 0.5f, y - 0.5f))
            val dest = IntOffset(corner.x.roundToInt(), corner.y.roundToInt())
            if (map.at(x, y) != TownCell.GROUND) {
                val (ax, ay) = Autotile.piece(map, x, y, seed)
                walls?.let { drawTile(it, ax, ay, dest, tile) }
            } else {
                val (ax, ay) = map.atlas(x, y, seed)
                drawTile(image, ax, ay, dest, tile)
            }
            if (state.shop?.contains(DiveSpot(x, y)) == true && DeepDive.open(state.map, DiveSpot(x, y))) things?.let {
                drawTile(it, CARPET_AT, 0, dest, tile)
            }
            if (x == state.stairs.x && y == state.stairs.y) things?.let {
                drawTile(it, STAIRS_AT, 0, dest, tile)
            }
        }
        drawRect(Pixel.Outline, alpha = GROUND_DIM)
        state.traps.filter { it.seen && known(it.spot.x, it.spot.y) }.forEach { trap ->
            val corner = place(Offset(trap.spot.x - 0.5f, trap.spot.y - 0.5f))
            things?.let { drawTile(it, trap.kind.tile, 0, IntOffset(corner.x.roundToInt(), corner.y.roundToInt()), tile) }
        }
        state.items.filter { known(it.spot.x, it.spot.y) }.forEach { item ->
            val middle = place(Offset(item.spot.x.toFloat(), item.spot.y.toFloat()))
            icons[item.kind]?.let {
                val wide = it.width * pixel * 2 / 3
                val high = it.height * pixel * 2 / 3
                drawImage(it, IntOffset.Zero, IntSize(it.width, it.height), IntOffset(middle.x.roundToInt() - wide / 2, middle.y.roundToInt() - high / 2), IntSize(wide, high), filterQuality = FilterQuality.None)
            }
        }
        val strips = cast?.strips ?: return@Canvas
        val now = clock.value
        val units = buildList {
            add(state.hero to old?.hero)
            state.allies.forEachIndexed { i, a ->
                val was = old?.allies?.getOrNull(i)?.unit
                if (a.unit.hp > 0 || (was != null && was.hp > 0 && !play.gone(-1 - i, at))) add(a.unit.copy(id = -1 - i) to was)
            }
            state.foes.filter { DeepDive.visible(state, it.spot) }.forEach { foe -> add(foe to old?.foes?.firstOrNull { it.id == foe.id }) }
            fallen(state, old).filter { !play.gone(it.id, at) }.forEach { add(it.copy(hp = 0) to it) }
            state.keeper?.takeIf { DeepDive.visible(state, it) }?.let { add(DiveUnit(DeepDive.KECLEON, it, 1, 1, KEEPER) to null) }
        }
        val hurt = ArrayList<Triple<Offset, DiveHit, Float>>()
        units.sortedBy { it.first.spot.y }.forEach { (unit, was) ->
            val moved = was?.let { DiveSpot(unit.spot.x - it.spot.x, unit.spot.y - it.spot.y) } ?: DiveSpot(0, 0)
            val foe = unit.id > 0
            val beat = play.acting(unit.id, at)
            val struck = play.struck(unit.id, at)
            val toHero = DiveSpot(state.hero.spot.x - unit.spot.x, state.hero.spot.y - unit.spot.y)
            val way = when {
                beat != null -> beat.act.way
                struck != null -> struck.first.act.way.let { DiveSpot(-it.x, -it.y) }
                moved != DiveSpot(0, 0) -> moved
                foe -> toHero
                else -> DiveSpot(0, 1)
            }
            val steady = strips[unit.species to walking(way)] ?: strips[unit.species to SpriteAction.WALK_DOWN]
            val pose = if (struck != null) strips[unit.species to flinching(way)] else if (beat != null) strips[unit.species to attacking(way)] else null
            val point = place(eased(unit, was))
            val since = (at - (struck?.first?.hurtAt ?: beat?.start ?: 0)) / 1000f
            (pose ?: steady)?.let {
                stand(it, if (pose == null) now + unit.id * 0.3f else since.coerceAtMost(it.animation.times.sum() / 1000f - LAST_FRAME), point.x, point.y, if (unit.boss) pixel * 2 else pixel, mirror = way.x < 0)
            }
            struck?.let { (at, hit) -> hurt += Triple(point, hit, since * 1000f / (at.end - at.hurtAt)) }
            val mark = if (unit.asleep) "Zz" else unit.ailment?.title
            if (mark != null) label(measure, mark, small, point.x, point.y - tile * 0.95f, Pixel.Outline)
            val health = play.health(unit.id, at, was?.hp ?: unit.hp, unit.hp)
            if (foe && health < unit.maxHp) {
                val width = tile * 0.8f
                drawRect(Pixel.Outline, Offset(point.x - width / 2, point.y - tile * 0.7f), Size(width, 6.dp.toPx()))
                drawRect(Pixel.GateTake, Offset(point.x - width / 2 + 1, point.y - tile * 0.7f + 1), Size((width - 2) * health / unit.maxHp, 6.dp.toPx() - 2))
            }
        }
        play.beats.forEach { beat ->
            val millis = beat.effect(at) ?: return@forEach
            val effect = effects[beat.act.move] ?: return@forEach
            beat.act.hits.forEach { hit ->
                val unit = units.firstOrNull { it.first.id == hit.id } ?: return@forEach
                val point = place(eased(unit.first, unit.second))
                moveEffect(effect, millis, point.x, point.y, pixel)
            }
        }
        hurt.forEach { (point, hit, share) -> damage(measure, "-${hit.damage}", loud, point.x, point.y - tile * (1f + share * 0.3f)) }
        state.items.filter { it.price > 0 && known(it.spot.x, it.spot.y) }.forEach { item ->
            val bottom = place(Offset(item.spot.x.toFloat(), item.spot.y + 0.5f))
            val text = measure.measure("${item.price}", small.copy(fontSize = small.fontSize / maxOf(1f, fontScale)))
            val corner = Offset(bottom.x - text.size.width / 2f, bottom.y - text.size.height)
            drawRect(Pixel.Outline, corner - Offset(Spacing.Tight.toPx(), 0f), Size(text.size.width + Spacing.Tight.toPx() * 2, text.size.height.toFloat()))
            drawText(text, Color.White, corner)
        }
        diveMap(state, mapSize, place(Offset(state.hero.spot.x.toFloat(), state.hero.spot.y.toFloat())))
        if (state.floor == 1 && state.turn == 0) label(measure, "Tap where you want to go", small, size.width / 2, size.height - 20.dp.toPx(), Pixel.Outline)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiveCamp(progress: DiveProgress, onDive: () -> Unit, onChange: ((DiveProgress) -> DiveProgress) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        GuildScene()
        DiveSays("Ready to explore? Yoomtah!", false, Modifier.fillMaxWidth())
        PixelButton("Start expedition", onDive, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
            ItemIcon(DiveKind.TREASURE.icon, size = Sizes.Icon, description = "Treasure")
            Text("${progress.treasure}", style = MaterialTheme.typography.titleMedium)
            ItemIcon(DiveKind.GUMMI.icon, size = Sizes.Icon, description = "IQ")
            Text("IQ ${progress.iq}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(
                if (progress.deepest > 0) "Best B${progress.deepest}F" else "Beat floor 15 to win.",
                style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
            )
        }
        var opened by remember { mutableStateOf<CampSection?>(null) }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            CampSection.entries.forEach { section ->
                PixelButton("${section.title}  ${if (opened == section) "-" else "+"}", { opened = if (opened == section) null else section }, Modifier.weight(1f), color = if (opened == section) Pixel.Blue else Pixel.InkSoft, compact = true)
            }
        }
        if (opened == CampSection.PARTNERS) {
            Text("Offered on your next expedition.", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
            DiveStarters.partners.forEach { species ->
                val joined = species in progress.unlocked
                GamePokemonRow(Dex.defaultForm(species).id, false, Dex.species(species).name, if (joined) "Joined" else "${DiveStarters.PRICE} treasure", picked = joined) {
                    onChange { DiveStarters.unlock(it, species) }
                }
            }
        }
        if (opened == CampSection.SKILLS) Text("${DeepDive.SKILLS_ON} skills at once", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        CampSection.entries.forEach { section ->
            if (section == CampSection.UPGRADES && opened == section) DiveUpgrade.entries.forEach { upgrade ->
            val price = DeepDive.price(progress, upgrade)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${upgrade.title}, ${DeepDive.rank(progress, upgrade)} of ${upgrade.most}", style = MaterialTheme.typography.bodyLarge)
                    Text(upgrade.does, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                }
                if (price != null) PixelButton("Buy $price", { onChange { DeepDive.buy(it, upgrade) } }, color = if (progress.treasure >= price) Module.WORLD.look.accent else Pixel.InkSoft, compact = true)
            }
        }
            val active = DeepDive.active(progress)
            if (section == CampSection.SKILLS && opened == section) DiveSkill.entries.forEach { skill ->
            val known = progress.iq >= skill.iq
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(skill.title, style = MaterialTheme.typography.bodyLarge)
                    Text(if (known) skill.does else "Needs IQ ${skill.iq}", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
                }
                if (known) PixelButton(if (skill in active) "On" else "Off", { onChange { DeepDive.toggle(it, skill) } }, color = if (skill in active) Module.WORLD.look.accent else Pixel.InkSoft, compact = true)
            }
        }
        }
    }
}


@Composable
private fun GuildScene() {
    val room by produceState<ImageBitmap?>(null) { value = decodeAsset("files/world/guild-room.png") }
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(ROOM_WIDE.toFloat() / ROOM_TALL)) {
        val art = room ?: return@BoxWithConstraints
        Canvas(Modifier.fillMaxSize()) {
            drawImage(art, IntOffset.Zero, IntSize(ROOM_WIDE, ROOM_TALL), IntOffset.Zero, IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.None)
        }
        AnimatedSprite(
            Dex.defaultForm(GUILD_MASTER).id, false, "Wigglytuff",
            Modifier.align(Alignment.Center).offset(y = maxHeight * MASTER_DOWN), size = maxHeight * MASTER_SIZE,
        )
    }
}
