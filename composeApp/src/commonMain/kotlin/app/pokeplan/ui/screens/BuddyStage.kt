package app.pokeplan.ui.screens

import app.pokeplan.ui.NpcStrip
import androidx.compose.ui.unit.Dp
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.DialogueShape

import app.pokeplan.ui.theme.PixelShape
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalDensity
import app.pokeplan.ui.StatusKind
import app.pokeplan.ui.StatusIcon
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pokeplan.app.BuddyEvent
import app.pokeplan.app.BuddyEventNow
import app.pokeplan.app.ReactionIcon
import app.pokeplan.ui.ReactionMark
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.Emotion
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.SceneImage
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.hasAction
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Spacing
import kotlinx.coroutines.delay

class StageStride(
    val size: Dp,
    val walking: SpriteAction?,
    val mirror: Boolean,
    val tucked: Boolean,
    val veil: () -> Float,
    val place: Density.(feet: Dp) -> IntOffset,
    val under: () -> Int,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BuddyStage(
    buddy: OwnedPokemon, scene: String, darkness: Float, progress: Float, event: BuddyEventNow?,
    calm: Boolean, resting: Boolean,
    onPet: (avoid: ReactionIcon?) -> ReactionIcon, onOpen: () -> Unit, onHaptic: () -> Unit,
    onEvent: () -> Unit,
    celebrated: Long, onCelebrated: (Long) -> Unit,
    guests: List<StageGuest> = emptyList(),
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    /** Fills the box it is given and has no frame of its own: the Home header is drawn over it. */
    flush: Boolean = false,
    /** Set to put the scene and the buddy on one pixel grid of this many screen pixels; [drop] is [SceneImage]'s. */
    pixel: Int? = null,
    drop: Int = 0,
    /** A page's own stage height, over the three usual ones. */
    height: androidx.compose.ui.unit.Dp? = null,
    /** The name and level in the corner; a page with a scene of its own leaves it off, so the place is seen whole. */
    plate: Boolean = true,
    keep: Float = 1f,
    stride: StageStride? = null,
) {
    val stageHeight = height ?: if (pixel != null) 208.dp else if (compact) 112.dp else 248.dp
    val spriteSize = stride?.size ?: if (compact) 72.dp else 144.dp
    val low = keep < 1f
    val shop = KEPT_SHOPS[scene]
    val feet = if (shop != null) maxOf(0.dp, with(LocalDensity.current) { ((pixel ?: 1) * shop.leadFeet).toDp() } - SPRITE_GROUND) else if (height != null) (if (scene == "base-today") HOUSE_FEET else if (scene in FRONT_SCENES) FRONT_FEET else (stageHeight - spriteSize) / 2) else if (compact) 24.dp else 34.dp
    var taps by remember { mutableIntStateOf(0) }
    var reaction by remember { mutableStateOf<ReactionIcon?>(null) }
    var longReaction by remember { mutableStateOf(false) }
    var reactionId by remember { mutableIntStateOf(0) }
    val hop = remember { Animatable(0f) }
    var lastReaction by remember { mutableStateOf<ReactionIcon?>(null) }
    var action by remember { mutableStateOf(SpriteAction.IDLE) }
    var face by remember { mutableStateOf<Emotion?>(null) }

    fun react(icon: ReactionIcon, move: SpriteAction = SpriteAction.HOP, emotion: Emotion? = null, long: Boolean = false) {
        lastReaction = icon
        reaction = icon
        longReaction = long
        face = emotion
        action = if (resting) SpriteAction.IDLE else move
        reactionId++
    }
    LaunchedEffect(reactionId) {
        if (reactionId == 0) return@LaunchedEffect
        if (!calm && !resting && !hasAction(buddy.shownForm.id, buddy.isShiny, action, cosmetic = CosmeticForms.artKey(buddy))) {
            hop.animateTo(-16f, tween(110))
            hop.animateTo(0f, tween(150))
        }
        delay(if (longReaction) 3_800 else 2_200)
        reaction = null
        face = null
    }
    var wasResting by remember { mutableStateOf(resting) }
    LaunchedEffect(resting) {
        if (wasResting && !resting && !calm) { action = SpriteAction.WAKE; reactionId++ }
        wasResting = resting
    }
    LaunchedEffect(event?.atMillis) {
        if (event == null || event.atMillis <= celebrated) return@LaunchedEffect
        onCelebrated(event.atMillis)
        onEvent()
        react(event.event.icon, emotion = event.event.emotion(), long = event.event == BuddyEvent.SHINY)
    }

    // Species without an animation drift up and down very slowly so the scene is never frozen. The value is read in the
    // offset lambda below (layout), not in composition: otherwise the whole stage would recompose every frame.
    val drift = if (calm || resting) null else rememberInfiniteTransition().animateFloat(
        0f, 1f, infiniteRepeatable(tween(2_600, easing = app.pokeplan.ui.Ease.InOut), RepeatMode.Reverse),
    )

    val moved = if (stride == null) Modifier else Modifier.offset { stride.place(this, feet) }
    val walk = stride?.walking?.takeIf { !resting }
    val shape = if (flush) androidx.compose.ui.graphics.RectangleShape else PixelShape
    Box(modifier.fillMaxWidth().height(stageHeight).clip(shape).then(if (flush) Modifier else Modifier.border(Sizes.Hairline, Pixel.Border, shape))) {
        SceneImage(scene, Modifier.matchParentSize(), darkness, scale = pixel, drop = drop, keep = keep)
        if (stride != null) Canvas(Modifier.matchParentSize()) { drawRect(Pixel.Scrim, alpha = stride.veil()) }
        val leadX = shop?.leadX ?: 0.dp
        val grid = pixel?.let { with(LocalDensity.current) { (24 * it).toDp() to (5 * it).toDp() } }
        Canvas(Modifier.align(Alignment.BottomCenter).then(moved).offset(x = leadX).padding(bottom = feet + 6.dp).size(grid?.first ?: if (low) 40.dp else Sizes.SpriteM, grid?.second ?: if (low) 10.dp else 12.dp)) {
            val rows = floatArrayOf(0.55f, 0.85f, 1f, 0.85f, 0.55f)
            val rowHeight = size.height / rows.size
            rows.forEachIndexed { i, share ->
                drawRect(Pixel.Scrim.copy(alpha = 0.25f), Offset((size.width - size.width * share) / 2, i * rowHeight), Size(size.width * share, rowHeight))
            }
        }
        guests.take(2).forEachIndexed { i, guest ->
            StageGuestSprite(guest, calm, Modifier.align(Alignment.BottomCenter).padding(bottom = if (compact) feet else 60.dp).offset(x = if (i == 0) (-108).dp else 108.dp))
        }
        val scenePixel = with(LocalDensity.current) { (pixel ?: 1).toDp() }
        if (shop != null) AnimatedSprite(
            Dex.defaultForm(shop.species).id, false, shop.name, Modifier.align(Alignment.BottomCenter).offset(x = scenePixel * shop.x).padding(bottom = scenePixel * shop.feet),
            size = spriteSize, ground = 0.dp, animate = !calm, fixedScale = pixel,
        )
        shop?.partner?.let {
            NpcStrip(it.art, "Purple ${shop.name}", it.ticks, pixel ?: 1, !calm, Modifier.align(Alignment.BottomCenter).offset(x = scenePixel * it.x).padding(bottom = scenePixel * shop.feet))
        }
        val pet = {
            onHaptic()
            react(onPet(lastReaction))
        }
        val press = remember { MutableInteractionSource() }
        val contentDescriptionWithProgress = "${buddy.nickname}, level ${buddy.level}, ${(progress * 100).toInt()} percent to the next level"
        AnimatedSprite(
            buddy.shownForm.id, buddy.isShiny, if (stride == null) "${buddy.nickname}, level ${buddy.level}" else contentDescriptionWithProgress,
            Modifier.align(Alignment.BottomCenter).then(moved).offset(x = leadX).padding(bottom = feet)
                .offset {
                    val bob = if (calm || resting) 0f else -3f * (drift?.value ?: 0f)
                    IntOffset(0, (hop.value + bob).dp.roundToPx())
                }
                .then(
                    if (stride == null) Modifier.clickable(interactionSource = press, indication = null, onClickLabel = "Pet ${buddy.nickname}", role = Role.Button, onClick = pet)
                    else Modifier.combinedClickable(interactionSource = press, indication = null, onClickLabel = "Open ${buddy.nickname}", role = Role.Button, onLongClickLabel = "Pet ${buddy.nickname}", onLongClick = pet, onClick = onOpen),
                ),
            size = spriteSize, animate = !calm, fixedScale = pixel, keepScale = stride != null, shadow = false, featured = true, scene = true,
            mirror = walk != null && stride?.mirror == true,
            action = if (resting) SpriteAction.SLEEP else walk ?: if (action == SpriteAction.IDLE && scene == "base-shopping") SpriteAction.IDLE_UP else action, actionKey = reactionId, onActionDone = { action = SpriteAction.IDLE }, cosmetic = CosmeticForms.artKey(buddy),
        )

        if (resting) StatusIcon(StatusKind.SLEEP, pixel ?: (3 * LocalDensity.current.density).roundToInt(), Modifier.align(Alignment.BottomCenter).then(moved).padding(bottom = feet + spriteSize * 0.72f).offset(x = 40.dp), loop = true, animate = !calm)
        if (buddy.isShiny && !calm && !resting) ShinyGlints(Modifier.align(Alignment.BottomCenter).then(moved).padding(bottom = feet).size(spriteSize))

        if (plate && stride == null) Column(
            Modifier.align(Alignment.BottomStart).then(if (compact) Modifier.fillMaxWidth(PLATE_SHARE).wrapContentWidth(Alignment.Start) else Modifier).padding(Spacing.S).clip(PixelShape).background(Pixel.Scrim.copy(alpha = 0.6f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Open ${buddy.nickname}", role = Role.Button, onClick = onOpen)
                .defaultMinSize(minHeight = Spacing.Target)
                .padding(horizontal = Spacing.M, vertical = Spacing.S)
                .semantics(mergeDescendants = true) { contentDescription = contentDescriptionWithProgress },
            verticalArrangement = Arrangement.Center,
        ) {
            // Short stage: the level goes under the name, so a long name stays beside the Pokémon and not over it.
            if (compact) {
                Text(buddy.nickname, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text("Lv. ${buddy.level}", style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
            } else Text("${buddy.nickname}  Lv. ${buddy.level}", style = MaterialTheme.typography.labelMedium, color = Color.White)
        }

        val mark = if (stride != null) Modifier.align(Alignment.BottomCenter).then(moved).padding(bottom = feet + spriteSize / 2) else if (height != null) Modifier.align(Alignment.BottomCenter).padding(bottom = minOf(feet + spriteSize, stageHeight - 40.dp)) else Modifier.align(Alignment.Center).padding(bottom = if (compact) 64.dp else 150.dp)
        AnimatedVisibility(reaction != null && (face == null || stride?.tucked == true), mark, enter = fadeIn() + scaleIn(initialScale = 0.5f), exit = fadeOut()) {
            reaction?.let { ReactionMark(it, Modifier.semantics { contentDescription = "reaction" }, size = 40.dp, animate = !calm) }
        }
        // On the short stage the name plate fills the left side, so the face goes to the right and never covers it.
        AnimatedVisibility(face != null && stride?.tucked != true, Modifier.align(if (compact && stride == null) Alignment.TopEnd else Alignment.TopStart)
            .then(if (stride == null) Modifier.padding(Spacing.S) else Modifier.offset { IntOffset(0, stride.under()) }.padding(horizontal = Spacing.Page, vertical = Spacing.S)), enter = fadeIn() + scaleIn(initialScale = 0.7f), exit = fadeOut()) {
            Box {
                Portrait(buddy.shownForm.id, buddy.isShiny, "${buddy.nickname} is delighted", emotion = face ?: Emotion.HAPPY, size = pixel?.let { with(LocalDensity.current) { (40 * it).toDp() + 4.dp } } ?: 64.dp, cosmetic = CosmeticForms.artKey(buddy))
                reaction?.let { ReactionMark(it, Modifier.align(Alignment.BottomEnd).offset(8.dp, 6.dp), size = 28.dp, animate = !calm) }
            }
        }
    }
}

/** How much of the short stage the name plate may take: the Pokémon stands in the middle. */
private const val PLATE_SHARE = 0.38f

private val FRONT_SCENES = setOf("fa-boulder-cave", "base-recipes", "base-chores", "fa-healing-forest")
private val FRONT_FEET = 16.dp
private val SPRITE_GROUND = 12.dp
private val HOUSE_FEET = 28.dp

private class KeptShop(val species: Int, val name: String, val x: Int, val feet: Int, val leadX: Dp, val leadFeet: Int, val partner: Partner? = null)

private class Partner(val art: String, val x: Int, val ticks: List<Int>)

private val KEPT_SHOPS = mapOf(
    "base-stock" to KeptShop(115, "Kangaskhan", -2, 45, 76.dp, 9),
    "base-shopping" to KeptShop(352, "Kecleon", -12, 70, 0.dp, 35, Partner("kecleon-purple", 12, listOf(40, 2, 6, 2))),
)

private fun BuddyEvent.emotion() = when (this) {
    BuddyEvent.DONE -> Emotion.HAPPY
    BuddyEvent.HATCHED -> Emotion.JOYOUS
    BuddyEvent.SHINY -> Emotion.INSPIRED
}

@Composable
private fun ShinyGlints(modifier: Modifier = Modifier) {
    val loop by rememberInfiniteTransition().animateFloat(0f, 1f, infiniteRepeatable(tween(7_200, easing = androidx.compose.animation.core.LinearEasing)))
    val glints = remember { listOf(Triple(0.22f, 0.30f, 0.00f), Triple(0.78f, 0.22f, 0.27f), Triple(0.68f, 0.62f, 0.52f), Triple(0.30f, 0.70f, 0.77f)) }
    Canvas(modifier) {
        glints.forEach { (x, y, start) ->
            val local = (loop - start + 1f) % 1f
            if (local < 0.18f) {
                val k = local / 0.18f
                val power = kotlin.math.sin(k * 3.1415927f)
                val c = Offset(size.width * x, size.height * y)
                fun star(r: Float) = Path().apply {
                    moveTo(c.x, c.y - r)
                    quadraticTo(c.x, c.y, c.x + r, c.y)
                    quadraticTo(c.x, c.y, c.x, c.y + r)
                    quadraticTo(c.x, c.y, c.x - r, c.y)
                    quadraticTo(c.x, c.y, c.x, c.y - r)
                    close()
                }
                val r = size.minDimension * 0.11f * (0.4f + power)
                drawPath(star(r * 1.3f), Color(0xFFFFB300).copy(alpha = power.coerceIn(0f, 1f) * 0.85f))
                drawPath(star(r), Color(0xFFFFFBE0).copy(alpha = power.coerceIn(0f, 1f)))
            }
        }
    }
}
