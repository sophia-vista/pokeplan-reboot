package app.pokeplan.ui

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import app.pokeplan.ui.theme.Pixel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import res.Res
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.min

private val cache = BitmapCache(CacheBudget.STILL_SPRITES)

internal inline fun <T> orNull(block: () -> T): T? = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    null
}

internal suspend fun decodeAsset(path: String): ImageBitmap? = withContext(Dispatchers.Default) {
    orNull { Res.readBytes(path).decodeToImageBitmap() }
}

internal fun itemPath(itemId: String): String = if (itemId.startsWith("pmd2-")) "files/pmditems/$itemId.png" else "files/items/$itemId.png"

internal fun lureArt(lure: app.pokeplan.core.pokemon.LureSpec): String = when (lure.kind) {
    app.pokeplan.core.pokemon.LureKind.TYPE -> "max-lure"
    app.pokeplan.core.pokemon.LureKind.REGION -> if (lure.sure) "max-lure" else "lure"
    app.pokeplan.core.pokemon.LureKind.RARITY -> if (lure.sure) "max-lure" else "super-lure"
    app.pokeplan.core.pokemon.LureKind.SHINY -> "sparkling-stone"
    app.pokeplan.core.pokemon.LureKind.SPECIAL -> "enigmatic-card"
}

@Composable
fun ItemIcon(itemId: String, modifier: Modifier = Modifier, size: Dp = 32.dp, description: String? = app.pokeplan.core.pokemon.Items.name(itemId)) {
    if (itemId.startsWith("mega-stone-")) {
        val form = app.pokeplan.core.pokemon.Items.megaStoneForm(itemId)
        if (form != null) {
            Sprite(form.id, false, description ?: app.pokeplan.core.pokemon.Items.name(itemId), modifier, size)
            return
        }
    }
    app.pokeplan.core.pokemon.FormRoutes.formItem(itemId)?.let { item ->
        val form = item.forms.values.firstNotNullOfOrNull { app.pokeplan.core.dex.Dex.form(it) }
        if (form != null) {
            Sprite(form.id, false, description ?: item.name, modifier, size)
            return
        }
    }
    val lure = app.pokeplan.core.pokemon.Lures.specOf(itemId)
    if (lure != null && !(lure.kind == app.pokeplan.core.pokemon.LureKind.TYPE && !lure.sure)) {
        LureIcon(lure, description, modifier, size)
        return
    }
    PlainItemIcon(itemId, modifier, size, description)
}

@Composable
internal fun PlainItemIcon(itemId: String, modifier: Modifier = Modifier, size: Dp = 32.dp, description: String? = null) {
    val path = itemPath(itemId)
    val bitmap = rememberCachedImage(cache, path) { decodeAsset(path) }
    Box(modifier.size(size)) {
        bitmap?.let { WholePixelImage(it, description, size) }
    }
}

@Composable
private fun LureIcon(lure: app.pokeplan.core.pokemon.LureSpec, description: String?, modifier: Modifier, size: Dp) {
    val path = itemPath(lureArt(lure))
    val bitmap = rememberCachedImage(cache, path) { decodeAsset(path) }
    Box(modifier.size(size), contentAlignment = androidx.compose.ui.Alignment.BottomEnd) {
        bitmap?.let { WholePixelImage(it, description, size) }
        if (lure.kind == app.pokeplan.core.pokemon.LureKind.TYPE) TypePlate(app.pokeplan.core.dex.PokemonType.valueOf(lure.value), width = size)
    }
}

@Composable
fun RibbonIcon(name: String, description: String?, modifier: Modifier = Modifier, size: Dp = 40.dp, earned: Boolean = true) {
    val path = "files/ribbons/$name.png"
    val bitmap = rememberCachedImage(cache, path) { decodeAsset(path) }
    Box(modifier.size(size)) {
        bitmap?.let {
            Image(
                it, description, Modifier.size(size), contentScale = ContentScale.Fit, filterQuality = FilterQuality.None,
                colorFilter = if (earned) null else ColorFilter.tint(Pixel.Border, BlendMode.SrcIn),
            )
        }
    }
}

@Composable
fun Glyph(name: String, tint: Color, modifier: Modifier = Modifier, size: Dp = 24.dp, description: String? = null) {
    val path = "files/pixelarticons/$name.png"
    val bitmap = rememberCachedImage(cache, path) { decodeAsset(path) }
    Box(modifier.size(size)) {
        bitmap?.let { Image(it, description, Modifier.size(size), contentScale = ContentScale.Fit, filterQuality = FilterQuality.None, colorFilter = ColorFilter.tint(tint)) }
    }
}

@Composable
fun Sprite(formId: Int, shiny: Boolean, description: String, modifier: Modifier = Modifier, size: Dp = 96.dp, silhouette: Color? = null, cosmetic: String? = null, featured: Boolean = false) {
    val look = rememberLook(formId, shiny, cosmetic)
    if (look == null) {
        Box(modifier.size(size))
        return
    }
    if (look.still != null) {
        val variant = loadedCosmeticArt()
        val name = "cosmetic/${look.still}" + if (shiny && variant?.get(look.still) == true) "-shiny" else ""
        val bitmap = rememberCachedImage(cache, name) { decodeAsset("files/$name.png") }
        Box(modifier.size(size)) {
            bitmap?.let {
                Image(
                    it, description, Modifier.size(size), contentScale = ContentScale.Fit, filterQuality = FilterQuality.None,
                    colorFilter = silhouette?.let { c -> ColorFilter.tint(c, BlendMode.SrcIn) },
                )
            }
        }
        return
    }
    val id = look.formId
    val pmd by produceState(loadedAnimations()?.get(id), id) { value = animations()[id] }
    val a = pmd?.takeIf { it.shows(shiny) }
    val frame = key(a, shiny) { produceState(a?.let { loadedSheet(it.sheetName(shiny)) }) { value = a?.let { sheet(it.sheetName(shiny)) } }.value }
    val screenPixel = rememberScreenPixel()
    if (a != null && frame != null) {
        Canvas(modifier.size(size).semantics { contentDescription = description }) {
            val scale = pixelScale(min(this.size.width, this.size.height), a, screenPixel, featured)
            val w = a.width * scale
            val h = a.height * scale
            if (silhouette == null) spriteShadow(this.size.width / 2f, ((this.size.height - h) / 2).toInt() + h.toFloat(), a.width, scale)
            drawImage(
                frame, srcOffset = IntOffset.Zero, srcSize = IntSize(a.width, a.height),
                dstOffset = IntOffset(((this.size.width - w) / 2).toInt(), ((this.size.height - h) / 2).toInt()), dstSize = IntSize(w, h),
                filterQuality = FilterQuality.None, colorFilter = silhouette?.let { c -> ColorFilter.tint(c, BlendMode.SrcIn) },
            )
        }
        return
    }
    val name = if (shiny) "$formId-shiny" else "$formId"
    val bitmap = rememberCachedImage(cache, name) { decodeAsset("files/sprites/$name.png") }
    Box(modifier.size(size)) {
        bitmap?.let {
            WholePixelImage(it, description, size, silhouette)
        }
    }
}

private const val SPILL = 1.1f

internal fun wholeScale(boxPx: Float, artPx: Int): Float {
    val exact = boxPx / artPx
    if (exact < 1f) return exact
    val nearest = kotlin.math.round(exact)
    return if (nearest * artPx <= boxPx * SPILL) nearest else kotlin.math.floor(exact)
}

@Composable
private fun WholePixelImage(bitmap: ImageBitmap, description: String?, size: Dp, silhouette: Color? = null) {
    val labelled = if (description == null) Modifier else Modifier.semantics {
        contentDescription = description
        role = Role.Image
    }
    Canvas(Modifier.size(size).then(labelled)) {
        val scale = wholeScale(min(this.size.width, this.size.height), maxOf(bitmap.width, bitmap.height))
        val w = (bitmap.width * scale).toInt()
        val h = (bitmap.height * scale).toInt()
        drawImage(
            bitmap, dstOffset = IntOffset(((this.size.width - w) / 2).toInt(), ((this.size.height - h) / 2).toInt()), dstSize = IntSize(w, h),
            filterQuality = FilterQuality.None, colorFilter = silhouette?.let { c -> ColorFilter.tint(c, BlendMode.SrcIn) },
        )
    }
}

private var cosmeticArt: Map<String, Boolean>? = null

internal suspend fun cosmeticArt(): Map<String, Boolean> {
    cosmeticArt?.let { return it }
    val read = withContext(Dispatchers.Default) {
        orNull {
            Res.readBytes("files/cosmetic/manifest.tsv").decodeToString().lines().filter { '\t' in it }.associate { line ->
                line.substringBefore('\t') to line.substringAfter('\t').split(',').contains("shiny")
            }
        } ?: emptyMap()
    }
    cosmeticArt = read
    return read
}

internal fun loadedCosmeticArt(): Map<String, Boolean>? = cosmeticArt

@Composable
internal fun NpcStrip(name: String, description: String, ticks: List<Int>, pixel: Int, animate: Boolean, modifier: Modifier = Modifier) {
    val path = "files/npc/$name.png"
    val image = rememberCachedImage(cache, path) { decodeAsset(path) } ?: return
    var frame by remember(name) { mutableIntStateOf(0) }
    LaunchedEffect(name, animate) {
        frame = 0
        while (animate) {
            delay(ticks[frame] * 1000L / 60)
            frame = (frame + 1) % ticks.size
        }
    }
    val width = image.width / ticks.size
    val (w, h) = with(LocalDensity.current) { (width * pixel).toDp() to (image.height * pixel).toDp() }
    Canvas(modifier.size(w, h).semantics { contentDescription = description }) {
        drawImage(
            image, srcOffset = IntOffset(frame * width, 0), srcSize = IntSize(width, image.height),
            dstSize = IntSize(width * pixel, image.height * pixel), filterQuality = FilterQuality.None,
        )
    }
}

@Composable
fun TypePlate(type: app.pokeplan.core.dex.PokemonType, modifier: Modifier = Modifier, width: Dp = 72.dp) {
    val path = "files/types/${type.name.lowercase()}.png"
    val bitmap = rememberCachedImage(cache, path) { decodeAsset(path) }
    bitmap?.let {
        Image(it, type.label, modifier.size(width, width * it.height / it.width), contentScale = ContentScale.FillWidth, filterQuality = FilterQuality.None)
    }
}
