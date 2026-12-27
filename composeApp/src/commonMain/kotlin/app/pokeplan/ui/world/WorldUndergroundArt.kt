package app.pokeplan.ui.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.DigTool
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.pokeplan.ui.BitmapCache
import app.pokeplan.ui.SceneImage
import app.pokeplan.ui.decodeAsset
import app.pokeplan.ui.itemPath
import app.pokeplan.ui.rememberCachedImage
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.world.DigCave
import app.pokeplan.world.DigFind
import kotlin.math.ceil

private const val SMALL_ICON = 40
private const val FLOOR_PIXELS = 24
private const val FLOOR_ROW = 3
private const val FLOOR_KINDS = 3
private const val TILE_SCALE = 2
private const val NIGHT_SHADE = 0.25f

private val digArt = BitmapCache(2 * 1024 * 1024)

internal class DigArt(val image: ImageBitmap, val from: IntOffset, val size: IntSize, val units: IntSize)

internal suspend fun loadDig(name: String): ImageBitmap? = digArt[name] ?: decodeAsset("files/underground/$name.png")?.also { digArt[name] = it }

internal suspend fun findArt(find: DigFind): DigArt? {
    if (!find.bag) return loadDig(find.art)?.let { whole(it) }
    val image = digArt[find.art] ?: decodeAsset(itemPath(find.item))?.also { digArt[find.art] = it } ?: return null
    val map = image.toPixelMap()
    var left = map.width
    var top = map.height
    var right = 0
    var bottom = 0
    for (y in 0 until map.height) for (x in 0 until map.width) if (map[x, y].alpha > 0f) {
        left = minOf(left, x); top = minOf(top, y); right = maxOf(right, x + 1); bottom = maxOf(bottom, y + 1)
    }
    if (right <= left) return whole(image)
    val size = IntSize(right - left, bottom - top)
    val scale = if (image.width < SMALL_ICON) 2 else 1
    return DigArt(image, IntOffset(left, top), size, IntSize(size.width * scale, size.height * scale))
}

private fun whole(image: ImageBitmap) = DigArt(image, IntOffset.Zero, IntSize(image.width, image.height), IntSize(image.width, image.height))

@Composable
private fun DigImage(art: DigArt?, size: Dp, known: Boolean) {
    if (art == null) Box(Modifier.size(size))
    else Image(BitmapPainter(art.image, art.from, art.size, FilterQuality.None), null, Modifier.size(size), colorFilter = if (known) null else ColorFilter.tint(Pixel.Border))
}

@Composable
internal fun DigPicture(find: DigFind, size: Dp, known: Boolean = true) {
    val art by produceState<DigArt?>(null, find) { value = findArt(find) }
    DigImage(art, size, known)
}

@Composable
internal fun DigPicture(name: String, size: Dp) {
    val image = rememberCachedImage(digArt, name) { loadDig(name) }
    DigImage(image?.let(::whole), size, true)
}

@Composable
internal fun ToolPicture(tool: DigTool, size: Dp) {
    when (tool) {
        DigTool.PICK -> DigPicture("button_pick", size)
        DigTool.HAMMER -> DigPicture("button_hammer", size)
        DigTool.DRILL, DigTool.DOWSER -> ItemIcon(tool.art, size = size, description = null)
    }
}

@Composable
internal fun SphereCount(count: Int) {
    Row(
        Modifier.semantics(mergeDescendants = true) { contentDescription = "$count spheres" },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        DigPicture(DigFind.SMALL_PRISM, Sizes.IconS)
        Text("$count", style = MaterialTheme.typography.titleMedium, color = Pixel.Yellow)
    }
}

@Composable
internal fun CaveBackdrop(cave: DigCave, modifier: Modifier) {
    when (cave) {
        DigCave.EARTH -> SceneImage("dampcave", modifier)
        DigCave.ICE -> SceneImage("icecave", modifier)
        DigCave.LAVA -> SceneImage("volcanocave", modifier)
        DigCave.FOSSIL_BED -> SceneImage("desert", modifier)
        DigCave.CRYSTAL -> CaveFloor("crystal-cave", modifier)
        DigCave.RUINS -> CaveFloor("concealed-ruins", modifier)
    }
}

@Composable
private fun CaveFloor(tiles: String, modifier: Modifier) {
    val sheet = floorSheet(tiles)
    Canvas(modifier) {
        val image = sheet ?: return@Canvas
        val tile = FLOOR_PIXELS * TILE_SCALE
        for (y in 0 until ceil(size.height / tile).toInt()) for (x in 0 until ceil(size.width / tile).toInt()) {
            val kind = (x * 7 + y * 13) % (FLOOR_KINDS * 3)
            val column = if (kind < FLOOR_KINDS) kind else 0
            drawImage(image, IntOffset(column * FLOOR_PIXELS, FLOOR_ROW * FLOOR_PIXELS), IntSize(FLOOR_PIXELS, FLOOR_PIXELS), IntOffset(x * tile, y * tile), IntSize(tile, tile), filterQuality = FilterQuality.None)
        }
        if (Pixel.dark) drawRect(Pixel.Night.copy(alpha = NIGHT_SHADE))
    }
}

@Composable
private fun floorSheet(name: String): ImageBitmap? = rememberCachedImage(digArt, name) { decodeAsset("files/tiles/$name.png") }
