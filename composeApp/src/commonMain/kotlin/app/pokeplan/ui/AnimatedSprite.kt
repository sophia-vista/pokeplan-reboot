package app.pokeplan.ui

import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.compose.resources.decodeToImageBitmap
import res.Res
import kotlin.math.min

internal class Animation(val dir: String, val art: Int, val frames: Int, val width: Int, val height: Int, val times: IntArray, val hasShiny: Boolean, private val groundRow: String? = null) {
    val ground: Ground by lazy { groundRow?.let { Ground.of(it, dir) } ?: Ground.under(width) }

    val tall: Int get() = height + ground.raised.coerceAtLeast(0)

    fun sizeIn(scenePixel: Int): Pair<Int, Int> =
        if (dir.startsWith("pmd")) width to height else width * halfPixel(scenePixel) / scenePixel to height * halfPixel(scenePixel) / scenePixel

    fun sheetName(shiny: Boolean) = if (shiny && hasShiny) "$dir/$art-shiny" else "$dir/$art"

    fun shows(shiny: Boolean) = dir.startsWith("pmd") && (!shiny || hasShiny)
}

private var animations: Map<Int, Animation>? = null
private val sheets = BitmapCache(CacheBudget.SPRITE_SHEETS)

private var groundRows: Map<Int, String>? = null

private suspend fun groundRows(): Map<Int, String> = groundRows ?: withContext(Dispatchers.Default) {
    orNull { Ground.rows(Res.readBytes("files/pmd/ground.tsv").decodeToString()) } ?: emptyMap()
}.also { groundRows = it }

private suspend fun table(dir: String, file: String): Map<Int, Animation> {
    val grounds = if (dir.startsWith("pmd")) groundRows() else emptyMap()
    val rows = withContext(Dispatchers.Default) {
        orNull {
            Res.readBytes("files/$dir/$file").decodeToString().lines().filter { it.isNotBlank() }.associate { line ->
                val c = line.split('\t')
                val id = c[0].toInt()
                id to Animation(dir, id, c[1].toInt(), c[2].toInt(), c[3].toInt(), c[4].split(',').map { it.toInt() }.toIntArray(), c[5] == "1", grounds[id])
            }
        } ?: emptyMap()
    }
    return if (dir.startsWith("pmd")) rows.withStandins(standins()) else rows
}

private val tablesLock = Mutex()

internal suspend fun animations(): Map<Int, Animation> {
    animations?.let { return it }
    return tablesLock.withLock {
        animations ?: run {
            variantIds()
            cosmeticArt()
            (table("animated", "animated.tsv") + table("pmd", "pmd.tsv")).also { animations = it }
        }
    }
}

internal data class HeadPoints(val front: HeadPoint?, val side: HeadPoint?, val away: HeadPoint?)

private var headPoints: Map<Int, HeadPoints>? = null

internal suspend fun headPoints(): Map<Int, HeadPoints> {
    headPoints?.let { return it }
    val sheets = listOf(animations(), actionTable(SpriteAction.IDLE_SIDE), actionTable(SpriteAction.IDLE_UP))
    val read = withContext(Dispatchers.Default) {
        orNull {
            Res.readBytes("files/pmd/heads.tsv").decodeToString().lines().filter { it.isNotBlank() }.associate { line ->
                val c = line.split('\t')
                val id = c[0].toInt()
                fun at(view: Int): HeadPoint? {
                    val dx2 = c.getOrNull(1 + 2 * view)?.toIntOrNull() ?: return null
                    val up = c.getOrNull(2 + 2 * view)?.toIntOrNull() ?: return null
                    val sheet = sheets[view][id] ?: return null
                    return HeadPoint(dx2, up).aboveGround(sheet.width, sheet.ground)
                }
                id to HeadPoints(at(0), at(1), at(2))
            }
        } ?: emptyMap()
    }.withStandins(standins())
    headPoints = read
    return read
}

internal fun loadedHeadPoints(): Map<Int, HeadPoints>? = headPoints

private var credits: Map<Int, String>? = null

suspend fun spriteCredit(formId: Int, cosmetic: String? = null): String? {
    val id = creditedId(formId, cosmetic) ?: return null
    val all = credits ?: withContext(Dispatchers.Default) {
        orNull {
            Res.readBytes("files/pmd/credits.tsv").decodeToString().lines().filter { '\t' in it }.associate { line ->
                line.substringBefore('\t').toInt() to line.substringAfter('\t')
            }
        } ?: emptyMap()
    }.withStandins(standins()).also { credits = it }
    return all[id]
}

enum class SpriteAction(internal val folder: String?, internal val plays: Int, internal val stand: SpriteAction? = null) {
    IDLE(null, 0), SLEEP("sleep", 0), HOP("hop", 1),
    EAT("eat", 3, stand = HOP),
    WALK_DOWN("walk-down", 0), WALK_SIDE("walk-side", 0), WALK_UP("walk-up", 0),
    WALK_DIAG_DOWN("walk-diag-down", 0, stand = WALK_DOWN), WALK_DIAG_UP("walk-diag-up", 0, stand = WALK_UP),
    IDLE_SIDE("idle-side", 0), IDLE_UP("idle-up", 0),
    HURT("hurt", 1, stand = HOP), HURT_SIDE("hurt-side", 1, stand = HOP),
    ROTATE("rotate", 2, stand = HOP), WAKE("wake", 1, stand = HOP), POSE("pose", 1, stand = HOP), DEEP_BREATH("deep-breath", 1), ATTACK("attack", 1, stand = HOP), ATTACK_SIDE("attack-side", 1, stand = HOP), ATTACK_UP("attack-up", 1, stand = HOP),
}

private val actionTables = mutableMapOf<SpriteAction, Map<Int, Animation>>()

private suspend fun actionTable(action: SpriteAction): Map<Int, Animation> {
    val folder = action.folder ?: return emptyMap()
    return actionTables[action] ?: table("pmd/$folder", "$folder.tsv").also { actionTables[action] = it }
}

internal suspend fun actionAnimation(formId: Int, shiny: Boolean, action: SpriteAction): Animation? {
    if (action.folder == null) return null
    return actionTable(action)[formId]?.takeIf { !shiny || it.hasShiny } ?: action.stand?.let { actionAnimation(formId, shiny, it) }
}

suspend fun hasAction(formId: Int, shiny: Boolean, action: SpriteAction, cosmetic: String? = null): Boolean {
    if (action == SpriteAction.IDLE) return true
    val look = look(formId, shiny, cosmetic)
    return look.still == null && actionAnimation(look.formId, shiny, action) != null
}

internal fun loadedAnimations(): Map<Int, Animation>? = animations

internal fun loadedSheet(name: String): ImageBitmap? = sheets[name]

private val decoding = mutableMapOf<String, CompletableDeferred<ImageBitmap?>>()

internal suspend fun sheet(name: String): ImageBitmap? {
    sheets[name]?.let { return it }
    decoding[name]?.let { return it.await() }
    val pending = CompletableDeferred<ImageBitmap?>()
    decoding[name] = pending
    return try {
        val image = withContext(Dispatchers.Default) { orNull { Res.readBytes("files/$name.png").decodeToImageBitmap() } }
        sheets[name] = image
        pending.complete(image)
        image
    } catch (e: Throwable) {
        pending.complete(null)
        throw e
    } finally {
        decoding.remove(name)
    }
}

private class Picked(val formId: Int, val shiny: Boolean, val action: SpriteAction, val animation: Animation?, val sheet: ImageBitmap?)

@Composable
fun AnimatedSprite(
    formId: Int, shiny: Boolean, description: String, modifier: Modifier = Modifier, size: Dp = 144.dp,
    animate: Boolean = true, ground: Dp = 12.dp,
    action: SpriteAction = SpriteAction.IDLE, actionKey: Int = 0, onActionDone: () -> Unit = {},
    fixedScale: Int? = null,
    mirror: Boolean = false,
    cosmetic: String? = null,
    soak: Boolean = false,
    keepScale: Boolean = false,
    keepHead: Boolean = false,
    alignFeet: Boolean = false,
    featured: Boolean = false,
    scene: Boolean = false,
    flash: () -> Float = { 0f },
    lift: Density.() -> Float = { 0f },
    keepIn: Boolean = fixedScale == null && !scene,
) {
    val moving = animate && !app.pokeplan.ui.screens.LocalReduceMotion.current
    val ripple = if (soak) rememberRipple(moving) else null
    val screenPixel = rememberScreenPixel()
    val scenePixel = fixedScale ?: if (scene) with(LocalDensity.current) { scenePixel((size - ground).toPx(), screenPixel, featured) } else null
    val look = rememberLook(formId, shiny, cosmetic)
    if (look == null) {
        Box(modifier.size(size).semantics { contentDescription = description })
        return
    }
    if (look.still != null) {
        if (scenePixel != null) StillOnGround(formId, shiny, description, modifier, size, ground, scenePixel, soak, flash, lift, cosmetic)
        else Sprite(formId, shiny, description, modifier, size, cosmetic = cosmetic)
        return
    }
    val id = look.formId
    val animation by produceState(loadedAnimations()?.get(id), id) { value = animations()[id] }
    val idle = animation?.takeIf { !it.dir.startsWith("pmd") || it.shows(shiny) }
    val refused = animation != null && idle == null
    val name = idle?.sheetName(shiny)
    val sheet by produceState<Pair<String, ImageBitmap?>?>(name?.let { n -> sheets[n]?.let { n to it } }, name) {
        if (name != null && value?.first != name) value = name to sheet(name)
    }
    val loaded = sheet?.takeIf { it.first == name }
    val idleImage = loaded?.second
    val picked by produceState<Picked?>(null, id, shiny, action) {
        val a = actionAnimation(id, shiny, action)
        value = Picked(id, shiny, action, a, a?.let { sheet(it.sheetName(shiny)) })
    }
    val current = picked?.takeIf { it.formId == id && it.shiny == shiny && it.action == action }
    val special = current?.takeIf { it.animation != null && it.sheet != null }
    val done by rememberUpdatedState(onActionDone)
    LaunchedEffect(current, actionKey, refused) {
        if (current != null && (special == null || refused) && action.plays > 0) done()
    }

    if (idle != null && loaded == null) {
        Box(modifier.size(size).semantics { contentDescription = description })
        return
    }
    if (idle == null || idleImage == null) {
        if (scenePixel != null) StillOnGround(formId, shiny, description, modifier, size, ground, scenePixel, soak, flash, lift, cosmetic)
        else Sprite(formId, shiny, description, modifier, size, cosmetic = cosmetic)
        return
    }
    val a = special?.animation ?: idle
    val image = special?.sheet ?: idleImage
    var frame by remember(id) { mutableIntStateOf(0) }
    val foreground = rememberInForeground()
    LaunchedEffect(a, moving, actionKey, foreground) {
        val oneOff = special != null && action.plays > 0
        frame = 0
        if (!moving) {
            if (oneOff) done()
            return@LaunchedEffect
        }
        if (!foreground) return@LaunchedEffect
        var i = 0
        var loops = 0
        while (true) {
            frame = i
            delay(a.times[i].toLong())
            i = (i + 1) % a.frames
            if (i == 0 && oneOff && ++loops == action.plays) done()
        }
    }
    val waterline = remember(image, a, soak) { if (soak) waterline(image, a.width, a.height) else null }
    val headroom = remember(image, a, keepHead) { if (keepHead) headroom(image, a.width, a.height) else 0 }
    val feet = remember(image, a, alignFeet) { if (alignFeet) feetRows(image, a.width, a.height, a.frames) else IntArray(0) }
    val older = !idle.dir.startsWith("pmd")
    Canvas(modifier.size(size).semantics { contentDescription = description }) {
        val box = if (keepScale) size.toPx() - ground.toPx() else min(this.size.width, this.size.height - ground.toPx())
        val scale = if (older && scenePixel != null) olderPixel(scenePixel, box, idle.width, idle.height) else fixedScale ?: pixelScale(box, idle, screenPixel, featured, scene)
        val grid = if (fixedScale != null) scale else 1
        val line = (this.size.height - ground.toPx()).toInt() / grid * grid
        val middle = (this.size.width / 2).toInt() / grid * grid
        val centre = if (keepIn && !older) standingCentre(this.size.width.toInt(), idle.width, idle.ground, scale) else middle
        val foot = if (older) olderFooting(a.width, a.height, centre, line, scale, scenePixel ?: scale)
        else footing(a.ground, a.height, frame, centre, line, scale, if (keepIn) (this.size.height - line).toInt() else Int.MAX_VALUE)
        val left = foot.left
        val base = if (alignFeet) line - feet[frame.coerceAtMost(a.frames - 1)] * scale else foot.top
        val lower = if (keepHead) (-headroom * scale - base).coerceAtLeast(0) else if (keepIn) (-base).coerceIn(0, (this.size.height - line).toInt()) else 0
        val top = base + lower
        val above = waterline ?: a.height
        val sunk = if (soak) (this.size.height - ground.toPx()).toInt() / scale * scale - above * scale - top else 0
        ripple?.let { rippleAt(it, (this.size.width / 2).toInt(), (this.size.height - ground.toPx()).toInt(), if (older) scenePixel ?: scale else scale) }
        val raised = lift().toInt()
        withTransform({ if (mirror) scale(-1f, 1f, Offset(middle.toFloat(), 0f)) }) {
            if (!soak && (!older || scenePixel != null)) {
                val dark = if (older) olderShadow(idle.width, scale, scenePixel ?: scale) else idle.ground.shadow
                spriteShadow(dark, foot.shadowX, foot.shadowY + lower, if (older) scenePixel ?: scale else scale)
            }
            flashed(flash()) { alpha, filter ->
                drawImage(
                    image,
                    srcOffset = IntOffset(frame.coerceAtMost(a.frames - 1) * a.width, 0), srcSize = IntSize(a.width, above),
                    dstOffset = IntOffset(left, top + sunk - raised), dstSize = IntSize(a.width * scale, above * scale),
                    alpha = alpha, colorFilter = filter, filterQuality = FilterQuality.None,
                )
            }
        }
    }
}

internal inline fun flashed(flash: Float, paint: (alpha: Float, filter: ColorFilter?) -> Unit) {
    paint(1f, null)
    if (flash > 0f) paint(flash, WhiteFlash)
}

internal val WhiteFlash = ColorFilter.tint(Color.White, BlendMode.SrcIn)

private const val SOAKED_UNDER = 0.3f

private fun headroom(sheet: ImageBitmap, width: Int, height: Int): Int {
    val pixels = IntArray(width * height)
    sheet.readPixels(pixels, width = width, height = height)
    return (0 until height).firstOrNull { y -> (0 until width).any { x -> pixels[y * width + x] ushr 24 != 0 } } ?: 0
}

private fun feetRows(sheet: ImageBitmap, width: Int, height: Int, frames: Int): IntArray {
    val pixels = IntArray(sheet.width * sheet.height)
    sheet.readPixels(pixels)
    return IntArray(frames) { frame -> feetRow(pixels, width, height, sheet.width, frame * width) }
}

internal fun feetRow(pixels: IntArray, width: Int, height: Int, stride: Int = width, from: Int = 0): Int =
    (height - 1 downTo 0).firstOrNull { y -> (from until from + width).any { x -> pixels[y * stride + x] ushr 24 != 0 } }?.plus(1) ?: height

internal fun soaked(top: Int, bottom: Int): Int = bottom - ((bottom - top) * SOAKED_UNDER).toInt()

private fun waterline(sheet: ImageBitmap, width: Int, height: Int): Int {
    val pixels = IntArray(width * height)
    sheet.readPixels(pixels, width = width, height = height)
    val drawn = (0 until height).filter { y -> (0 until width).any { x -> pixels[y * width + x] ushr 24 != 0 } }
    if (drawn.isEmpty()) return height
    return soaked(drawn.first(), drawn.last() + 1)
}

internal fun DrawScope.rippleAt(ripple: DrawScope.(IntOffset, Int) -> Unit, x: Int, y: Int, pixel: Int) =
    ripple(IntOffset((x / pixel - RIPPLE_CENTRE_X) * pixel, (y / pixel - RIPPLE_CENTRE_Y) * pixel), pixel)

private const val RIPPLE_WIDTH = 64
private const val RIPPLE_HEIGHT = 40
private const val RIPPLE_CENTRE_X = 32
private const val RIPPLE_CENTRE_Y = 24
private const val RIPPLE_FRAMES = 3
private const val RIPPLE_MILLIS = 200L

private val ripples = BitmapCache(CacheBudget.SPRITE_SHEETS)

@Composable
internal fun rememberRipple(animate: Boolean): (DrawScope.(IntOffset, Int) -> Unit)? {
    val image = rememberCachedImage(ripples, "ripple") { orNull { Res.readBytes("files/water/ripple.png").decodeToImageBitmap() } }
    var frame by remember { mutableIntStateOf(0) }
    val foreground = rememberInForeground()
    LaunchedEffect(animate, foreground) {
        while (animate && foreground) {
            delay(RIPPLE_MILLIS)
            frame = (frame + 1) % RIPPLE_FRAMES
        }
    }
    val shown = image ?: return null
    return { at, scale ->
        drawImage(
            shown, srcOffset = IntOffset(frame * RIPPLE_WIDTH, 0), srcSize = IntSize(RIPPLE_WIDTH, RIPPLE_HEIGHT),
            dstOffset = at, dstSize = IntSize(RIPPLE_WIDTH * scale, RIPPLE_HEIGHT * scale), filterQuality = FilterQuality.None,
        )
    }
}
