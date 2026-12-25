package app.pokeplan.ui.world

import app.pokeplan.ui.rememberCachedImage
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.drawPixelDisc
import app.pokeplan.ui.theme.drawPixelRing

import androidx.compose.foundation.Canvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.FilterQuality
import app.pokeplan.ui.launcher.drawInnerCorners
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.orNull
import app.pokeplan.ui.rememberRunningSeconds
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.onScreen
import app.pokeplan.ui.CacheBudget
import app.pokeplan.ui.BitmapCache
import app.pokeplan.ui.theme.DialogueShape
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.dialogueBox
import androidx.compose.ui.draw.clip
import app.pokeplan.ui.theme.Spacing
import org.jetbrains.compose.resources.decodeToImageBitmap
import pokeplan.composeapp.generated.resources.Res
import kotlin.math.max
import kotlin.math.min

private val worldArt = BitmapCache(CacheBudget.WORLD_ART)

@Composable
internal fun squareImage() = rememberCachedImage(worldArt, "map:pokemon-square") { orNull { Res.readBytes("files/maps/pokemon-square.png").decodeToImageBitmap() } }


@Composable
internal fun WorldPicture(name: String, modifier: Modifier = Modifier, crop: Boolean = false, top: Boolean = false, anchorY: Float? = null) {
    val image = rememberCachedImage(worldArt, name) { orNull { Res.readBytes(if (name.startsWith("map:")) "files/maps/${name.removePrefix("map:")}.png" else "files/world/$name.png").decodeToImageBitmap() } }
    Canvas(modifier) {
        val picture = image ?: return@Canvas
        val cover = if (crop) max(size.width / picture.width, size.height / picture.height) else min(size.width / picture.width, size.height / picture.height)
        val scale = if (cover >= 1f) kotlin.math.floor(cover).coerceAtLeast(1f).let { if (crop) kotlin.math.ceil(cover) else it } else cover
        val w = (picture.width * scale).toInt()
        val h = (picture.height * scale).toInt()
        val srcW = if (w > size.width) (size.width / scale).toInt().coerceAtMost(picture.width) else picture.width
        val srcH = if (h > size.height) (size.height / scale).toInt().coerceAtMost(picture.height) else picture.height
        val dstW = (srcW * scale).toInt()
        val dstH = (srcH * scale).toInt()
        val ay = anchorY ?: if (top) 0f else 1f
        drawImage(
            picture,
            srcOffset = IntOffset((picture.width - srcW) / 2, ((picture.height - srcH) * ay).toInt()), srcSize = IntSize(srcW, srcH),
            dstOffset = IntOffset(((size.width - dstW) / 2).toInt(), if (crop) ((size.height - dstH) * ay).toInt() else ((size.height - dstH) / 2).toInt()), dstSize = IntSize(dstW, dstH),
            filterQuality = if (scale >= 1f) FilterQuality.None else FilterQuality.Medium,
        )
    }
}

private val partnerLines: Map<String, List<Int>> = mapOf(
    "bulbasaur" to listOf(1, 2, 3), "charmander" to listOf(4, 5, 6), "squirtle" to listOf(7, 8, 9), "pikachu" to listOf(172, 25, 26),
    "meowth" to listOf(52, 53, 863), "psyduck" to listOf(54, 55), "machop" to listOf(66, 67, 68), "cubone" to listOf(104, 105, 105),
    "eevee" to listOf(133, 134, 135, 136, 196, 197, 470, 471, 700), "chikorita" to listOf(152, 153, 154), "cyndaquil" to listOf(155, 156, 157),
    "totodile" to listOf(158, 159, 160), "treecko" to listOf(252, 253, 254), "torchic" to listOf(255, 256, 257), "mudkip" to listOf(258, 259, 260),
    "skitty" to listOf(300, 301),
)

@Composable
internal fun WorldBanner(name: String, title: String, subtitle: String? = null, sky: Color = Color(0xFFBFE3F2), height: Dp = 132.dp, top: Boolean = false) {
    Box(Modifier.fillMaxWidth().height(height).border(Sizes.Line, Pixel.Ink).background(sky).clipToBounds()) {
        WorldPicture(name, Modifier.fillMaxSize(), crop = true, top = top)
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC1B2230)))).padding(horizontal = Spacing.M, vertical = Spacing.S)) {
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFE3EEF5))
            }
        }
    }
}

internal fun dungeonEntrance(dungeonId: String): String? = when (dungeonId) {
    "tiny-woods" -> "map:tiny-woods-entry"
    "thunderwave-cave" -> "map:thunderwave-cave-entry"
    "mt-steel" -> "map:mt-steel-entry"
    "glacier-palace" -> "map:mt-freeze-entry"
    "sky-tower" -> "map:sky-tower-entry"
    "frosty-forest" -> "map:frosty-forest-entry"
    "beach-cave" -> "map:sky-d01p11a"
    else -> null
}

private val tileAtlases = BitmapCache(CacheBudget.TILES)
private val layouts = mutableMapOf<Pair<Int, Int>, app.pokeplan.ui.launcher.TownMap>()

internal fun dungeonTiles(dungeonId: String): String = when (dungeonId) {
    "tiny-woods" -> "tiny-woods"
    "thunderwave-cave" -> "thunderwave-cave"
    "mt-steel" -> "mt-steel"
    "waterfall-cave" -> "waterfall-cave"
    "glacier-palace" -> "ex-082"
    "ancient-ruins" -> "wish-cave"
    "sky-tower" -> "sky-tower"
    "temporal-tower" -> "temporal-tower"
    "beach-cave" -> "beach-cave"
    "drenched-bluff" -> "drenched-bluff"
    "crystal-cave" -> "crystal-cave"
    "hidden-land" -> "ex-042"
    "frosty-forest" -> "rr-36"
    "viridian-forest", "pinwheel-forest" -> "ex-011"
    "ilex-forest" -> "rr-20"
    "petalburg-woods" -> "rr-26"
    "eterna-forest", "santalune-forest" -> "ex-037"
    "mt-moon" -> "rr-28"
    "meteor-falls", "wellspring-cave" -> "ex-004"
    "rock-tunnel", "mt-mortar", "oreburgh-mine", "connecting-cave" -> "rr-05"
    "pokemon-tower", "sky-pillar", "hallowed-tower" -> "ex-134"
    "power-plant" -> "rr-42"
    "seafoam-islands" -> "rr-47"
    "shoal-cave", "twist-mountain", "frost-cavern" -> "rr-15"
    "mt-ember", "mt-chimney" -> "rr-46"
    "burned-tower" -> "ex-068"
    "victory-road", "victory-road-hoenn", "victory-road-sinnoh", "iron-island", "victory-road-unova", "victory-road-kalos" -> "rr-40"
    "cerulean-cave" -> "rr-16"
    "cave-of-origin" -> "rr-18"
    "sprout-tower" -> "rr-08"
    "tin-tower" -> "rr-13"
    "union-cave", "dalizapa-passage" -> "ex-130"
    "ruins-of-alph" -> "rr-07"
    "slowpoke-well" -> "rr-30"
    "whirl-islands" -> "ex-051"
    "seafloor-cavern" -> "ex-052"
    "granite-cave", "galar-mine-2" -> "ex-103"
    "wayward-cave" -> "rr-31"
    "old-chateau", "relic-castle" -> "rr-17"
    "mt-coronet" -> "rr-24"
    "spear-pillar", "temple-of-sinnoh" -> "rr-12"
    "distortion-rift", "turnback-cave" -> "ex-056"
    "distortion-world" -> "ex-136"
    "chargestone-cave" -> "ex-024"
    "dragonspiral-tower" -> "ex-046"
    "n-castle" -> "ex-047"
    "giant-chasm" -> "ex-137"
    "glittering-cave" -> "ex-086"
    "grande-vallee-way", "vast-poni-canyon" -> "ex-108"
    "pokemon-village" -> "ex-065"
    "lysandre-labs", "energy-plant", "zero-lab" -> "ex-144"
    "terminus-cave" -> "ex-122"
    "verdant-cavern" -> "ex-040"
    "brooklet-hill", "casseroya-lake" -> "ex-096"
    "lush-jungle" -> "ex-044"
    "wela-volcano-park" -> "ex-123"
    "mount-lanakila" -> "ex-141"
    "ancient-poni-path" -> "rr-37"
    "aether-paradise" -> "ex-076"
    "ultra-megalopolis" -> "ex-054"
    "wild-area", "obsidian-fieldlands" -> "ex-090"
    "galar-mine" -> "ex-102"
    "glimwood-tangle" -> "ex-128"
    "dusty-bowl" -> "ex-085"
    "route-10" -> "ex-143"
    "giants-seat" -> "ex-132"
    "slumbering-weald" -> "ex-010"
    "tagtree-thicket" -> "ex-105"
    "alfornada-cavern" -> "ex-022"
    "asado-desert" -> "ex-017"
    "glaseado-mountain" -> "ex-088"
    "socarrat-trail" -> "rr-44"
    "area-zero" -> "ex-080"
    "crimson-mirelands" -> "ex-020"
    "cobalt-coastlands" -> "ex-006"
    "celestica-ruins" -> "ex-050"
    "coronet-highlands" -> "ex-032"
    "alabaster-icelands" -> "ex-139"
    else -> "world-abyss"
}

@Composable
internal fun TileBox(dungeonId: String, walkers: List<TileWalker>, animate: Boolean, modifier: Modifier = Modifier, framed: Boolean = true, cropped: Boolean = false, content: @Composable () -> Unit = {}) {
    val tiles = dungeonTiles(dungeonId)
    val atlas = rememberCachedImage(tileAtlases, tiles) { orNull { Res.readBytes("files/tiles/$tiles.png").decodeToImageBitmap() } }
    val alternates = remember(atlas) { atlas?.let { app.pokeplan.ui.launcher.alternatesFit(it) } ?: booleanArrayOf(true, false, false) }
    var onScreen by remember { mutableStateOf(true) }
    val foreground = rememberInForeground()
    val seconds by rememberRunningSeconds(animate && onScreen && foreground)
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth().onScreen { onScreen = it }) {
        val stripWidth = if (framed) maxWidth - FRAME * 2 else maxWidth
        val widthPx = with(density) { stripWidth.toPx() }
        val pixel = (widthPx / (TILE_PX * 8)).toInt().coerceAtLeast(1)
        val tilePx = TILE_PX * pixel
        val tile = with(density) { tilePx.toDp() }
        Box(if (framed) Modifier.fillMaxWidth().dialogueBox(fill = Color(0xFF141C28)).clip(DialogueShape) else Modifier.fillMaxWidth().height(tile * (STRIP_ROWS + if (cropped) 2 else 3))) {
            Box(Modifier.matchParentSize().then(if (framed) Modifier.padding(start = FRAME, end = FRAME, top = FRAME - Spacing.Tight, bottom = FRAME - Spacing.Tight) else Modifier).clipToBounds()) {
                Canvas(Modifier.fillMaxSize()) {
                    val image = atlas ?: return@Canvas drawRect(Color(0xFF2A2A2A))
                    val cols = (size.width / tilePx).toInt() + 2
                    val rows = (size.height / tilePx).toInt() + 2
                    val travelled = (seconds * 36f).toInt() / pixel * pixel
                    val scroll = travelled % tilePx
                    val scrollTiles = travelled / tilePx
                    fun put(ax: Int, ay: Int, x: Int, y: Int) =
                        drawImage(image, IntOffset(ax * TILE_PX, ay * TILE_PX), IntSize(TILE_PX, TILE_PX), IntOffset(x, y), IntSize(tilePx, tilePx), filterQuality = FilterQuality.None)
                    val seed = dungeonId.hashCode()
                    val fit = alternates
                    val map = layouts.getOrPut(seed to rows) { app.pokeplan.ui.launcher.DungeonFloorLayout.build(40, rows, seed, STRIP_ROWS) }
                    for (r in 0 until rows) for (c in -1..cols) {
                        val x = c * tilePx - scroll
                        val scrolled = (((c + scrollTiles) % 40) + 40) % 40
                        val (ax, ay) = map.atlas(scrolled, r, seed).let { t -> if (t.second == 3 && !fit[t.first]) 0 to 3 else t }
                        put(ax, ay, x, r * tilePx)
                        map.innerCorners(scrolled, r).let { corners -> if (corners != 0) drawInnerCorners(image, corners, x, r * tilePx, TILE_PX, pixel) }
                    }
                    drawRect(Color(0xB3141C28), Offset(0f, (STRIP_ROWS + 3) * tilePx.toFloat()), Size(size.width, size.height))
                }
                val shown = walkers.take(4)
                val size = tile * 1.5f
                val step = tile * 1.3f
                val left = ((stripWidth - (step * (shown.size - 1) + size)) / 2).coerceAtLeast(0.dp)
                shown.forEachIndexed { i, p ->
                    val order = shown.size - 1 - i
                    val feet = tile * (if (i % 2 == 0) 2.2f else 2.9f)
                    Box(Modifier.offset(x = left + step * order, y = feet - size)) {
                        if (p.sample) app.pokeplan.ui.Sprite(p.formId, p.shiny, p.name, size = size, silhouette = Color.Black.copy(alpha = 0.85f), cosmetic = p.cosmetic)
                        else app.pokeplan.ui.AnimatedSprite(p.formId, p.shiny, p.name, size = size, animate = animate, ground = 0.dp, action = app.pokeplan.ui.SpriteAction.WALK_SIDE, cosmetic = p.cosmetic)
                    }
                }
            }
            if (framed) Column(Modifier.padding(start = Spacing.BoxX + Spacing.S, end = Spacing.BoxX + Spacing.S, top = FRAME - Spacing.Tight + tile * (STRIP_ROWS + 3) + Spacing.L, bottom = Spacing.BoxY + Spacing.M)) { onWall(content) }
        }
    }
}

internal data class TileWalker(val formId: Int, val shiny: Boolean, val name: String, val sample: Boolean = false, val cosmetic: String? = null)

@Composable
private fun onWall(content: @Composable () -> Unit) {
    val t = MaterialTheme.typography
    val white = Color.White
    val soft = Color(0xFFE3EEF5)
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides white) {
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme,
            typography = t.copy(titleSmall = t.titleSmall.copy(color = white), bodyLarge = t.bodyLarge.copy(color = white), bodyMedium = t.bodyMedium.copy(color = soft)),
        ) { content() }
    }
}

private val FRAME = 8.dp

private const val TILE_PX = 24
private const val STRIP_ROWS = 2

internal fun campTiles(level: Int): String = when {
    level >= 4 -> "apple-woods"
    level >= 2 -> "lush-prairie"
    else -> "tiny-woods"
}

@Composable
internal fun CampYard(level: Int, residents: List<TileWalker>, animate: Boolean) {
    val tiles = campTiles(level)
    val atlas = rememberCachedImage(tileAtlases, tiles) { orNull { Res.readBytes("files/tiles/$tiles.png").decodeToImageBitmap() } }
    var onScreen by remember { mutableStateOf(true) }
    val foreground = rememberInForeground()
    val seconds = rememberRunningSeconds(animate && onScreen && foreground)
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth().onScreen { onScreen = it }) {
        val inner = maxWidth - FRAME * 2
        val pixel = (with(density) { inner.toPx() } / (TILE_PX * 8)).toInt().coerceAtLeast(1)
        val tilePx = TILE_PX * pixel
        val tile = with(density) { tilePx.toDp() }
        Box(Modifier.fillMaxWidth().height(tile * (YARD_ROWS) + FRAME * 2 - 4.dp).dialogueBox(fill = Color(0xFF141C28)).clip(DialogueShape)) {
            Box(Modifier.matchParentSize().padding(start = FRAME, end = FRAME, top = FRAME - Spacing.Tight, bottom = FRAME - Spacing.Tight).clipToBounds()) {
                Canvas(Modifier.fillMaxSize()) {
                    val image = atlas ?: return@Canvas drawRect(Color(0xFF2A2A2A))
                    fun put(ax: Int, ay: Int, x: Int, y: Int) =
                        drawImage(image, IntOffset(ax * TILE_PX, ay * TILE_PX), IntSize(TILE_PX, TILE_PX), IntOffset(x, y), IntSize(tilePx, tilePx), filterQuality = FilterQuality.None)
                    for (r in 0..YARD_ROWS) for (c in 0..(size.width / tilePx).toInt() + 1) {
                        put(if (r == 0) 1 else 0, if (r == 0) 2 else 3, c * tilePx, r * tilePx)
                    }
                }
                val spriteSize = tile * 1.5f
                residents.take(8).forEachIndexed { i, p ->
                    val speed = 0.35f + (i * 7 % 5) * 0.08f
                    val phase = i * 1.7f
                    val span = (inner - spriteSize).value.coerceAtLeast(1f)
                    val feet = tile * (1.5f + (i % 3) * 0.95f)
                    val facingLeft by remember(animate, speed, phase) { derivedStateOf { animate && kotlin.math.cos(seconds.value * speed + phase) < 0f } }
                    Box(Modifier.offset { IntOffset((span / 2f * (1f + kotlin.math.sin(seconds.value * speed + phase))).dp.roundToPx(), (feet - spriteSize).roundToPx()) }) {
                        app.pokeplan.ui.AnimatedSprite(p.formId, p.shiny, p.name, size = spriteSize, animate = animate, ground = 0.dp, action = app.pokeplan.ui.SpriteAction.WALK_SIDE, mirror = facingLeft, cosmetic = p.cosmetic)
                    }
                }
            }
        }
    }
}

private const val YARD_ROWS = 5

internal enum class MarkerState { OPEN, CLEARED, LOCKED, EXPLORING }

internal data class MapMarker(val id: String, val x: Int, val y: Int, val state: MarkerState, val guardian: Boolean = false, val forYou: Boolean = false)

private fun mapScale(widthPx: Float, pictureW: Float, markers: List<MapMarker>, margin: Float): Float {
    if (widthPx < pictureW) return widthPx / pictureW
    val fill = kotlin.math.ceil(widthPx / pictureW)
    val left = (widthPx - pictureW * fill) / 2f
    val shown = markers.all { left + it.x * fill in margin..widthPx - margin }
    return if (shown) fill else kotlin.math.floor(widthPx / pictureW)
}

@Composable
internal fun WorldMapPicture(stage: Int, markers: List<MapMarker>, selected: String?, onSelect: (String) -> Unit, mapName: String? = null, pictureW: Float = MAP_W, pictureH: Float = MAP_H) {
    val name = mapName ?: "map-${stage.coerceIn(1, 8)}"
    val image = rememberCachedImage(worldArt, name) { orNull { Res.readBytes(if (name.startsWith("map:")) "files/maps/${name.removePrefix("map:")}.png" else "files/world/$name.png").decodeToImageBitmap() } }
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val widthPx = with(density) { maxWidth.toPx() }
        val scale = mapScale(widthPx, pictureW, markers, with(density) { 12.dp.toPx() })
        val drawnW = pictureW * scale
        val left = (widthPx - drawnW) / 2f
        val heightDp = with(density) { (pictureH * scale).toDp() }
        Canvas(
            Modifier.fillMaxWidth().height(heightDp).border(Sizes.Line, Pixel.Ink).clipToBounds()
                .semantics { contentDescription = "World map with ${markers.size} dungeons: ${markers.count { it.state == MarkerState.CLEARED }} cleared, ${markers.count { it.state == MarkerState.OPEN }} open, ${markers.count { it.state == MarkerState.EXPLORING }} being explored, ${markers.count { it.forYou }} with a job or trial. The list below has every dungeon." }
                .pointerInput(markers, scale, left) {
                    detectTapGestures { tap ->
                        val reach = 24.dp.toPx()
                        markers.minByOrNull { m -> (left + m.x * scale - tap.x).let { dx -> (m.y * scale - tap.y).let { dy -> dx * dx + dy * dy } } }?.let { m ->
                            val dx = left + m.x * scale - tap.x
                            val dy = m.y * scale - tap.y
                            if (dx * dx + dy * dy <= reach * reach) onSelect(m.id)
                        }
                    }
                },
        ) {
            val picture = image ?: return@Canvas drawRect(Color(0xFFD9A05B))
            drawImage(picture, dstOffset = IntOffset(left.toInt(), 0), dstSize = IntSize((pictureW * scale).toInt(), (pictureH * scale).toInt()), filterQuality = if (scale >= 1f) FilterQuality.None else FilterQuality.Medium)
            val r = max(5.dp.toPx(), 3.5f * scale)
            val ink = Color(0xFF1B2230)
            for (m in markers) {
                val c = Offset(left + m.x * scale, m.y * scale)
                val fill = when (m.state) { MarkerState.OPEN -> Color(0xFFFFD33D); MarkerState.CLEARED -> Color(0xFF4CAF50); MarkerState.LOCKED -> Color(0xFF8E8E93); MarkerState.EXPLORING -> Color(0xFF4A90E2) }
                if (m.id == selected) drawPixelDisc(Color.White, c, r + 6.dp.toPx())
                if (m.guardian) drawPixelRing(Color(0xFFE53935), c, r + 4.dp.toPx(), 2.dp.toPx())
                when (m.state) {
                    MarkerState.OPEN -> {
                        val d = Path().apply { moveTo(c.x, c.y - r - 2.dp.toPx()); lineTo(c.x + r + 2.dp.toPx(), c.y); lineTo(c.x, c.y + r + 2.dp.toPx()); lineTo(c.x - r - 2.dp.toPx(), c.y); close() }
                        drawPath(d, ink)
                        val inner = Path().apply { moveTo(c.x, c.y - r); lineTo(c.x + r, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r, c.y); close() }
                        drawPath(inner, fill)
                    }
                    MarkerState.CLEARED -> {
                        drawPixelDisc(ink, c, r + 2.dp.toPx()); drawPixelDisc(fill, c, r)
                        val tick = Path().apply { moveTo(c.x - r * 0.5f, c.y); lineTo(c.x - r * 0.1f, c.y + r * 0.45f); lineTo(c.x + r * 0.55f, c.y - r * 0.4f) }
                        drawPath(tick, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
                    }
                    MarkerState.LOCKED -> {
                        drawRect(ink, Offset(c.x - r - 2.dp.toPx(), c.y - r - 2.dp.toPx()), androidx.compose.ui.geometry.Size((r + 2.dp.toPx()) * 2, (r + 2.dp.toPx()) * 2))
                        drawRect(fill, Offset(c.x - r, c.y - r), androidx.compose.ui.geometry.Size(r * 2, r * 2))
                    }
                    MarkerState.EXPLORING -> {
                        drawPixelDisc(ink, c, r + 2.dp.toPx()); drawPixelDisc(fill, c, r)
                        val arrow = Path().apply { moveTo(c.x - r * 0.3f, c.y - r * 0.5f); lineTo(c.x + r * 0.55f, c.y); lineTo(c.x - r * 0.3f, c.y + r * 0.5f); close() }
                        drawPath(arrow, Color.White)
                    }
                }
                if (m.forYou) {
                    val corner = Offset(c.x + r + 2.dp.toPx(), c.y - r - 2.dp.toPx())
                    drawPixelDisc(ink, corner, 5.dp.toPx())
                    drawPixelDisc(Pixel.Red, corner, 3.dp.toPx())
                }
            }
        }
    }
}

private const val MAP_W = 504f
private const val MAP_H = 336f


private val fxSheets = BitmapCache(CacheBudget.SMALL)

private val fxFrames = mapOf("hit" to Triple(72, 72, 24), "welcome" to Triple(64, 64, 24), "steam" to Triple(60, 60, 22), "sparkle" to Triple(24, 24, 24))

@Composable
internal fun FxBurst(name: String, key: Int, size: Dp, modifier: Modifier = Modifier, play: Boolean = true) {
    val (fw, fh, count) = fxFrames[name] ?: return
    val sheet = rememberCachedImage(fxSheets, name) { orNull { Res.readBytes("files/world/fx/$name.png").decodeToImageBitmap() } }
    var frame by remember { mutableStateOf(-1) }
    LaunchedEffect(key, play) {
        if (key == 0 || !play) { frame = -1; return@LaunchedEffect }
        for (i in 0 until count) { frame = i; kotlinx.coroutines.delay(50) }
        frame = -1
    }
    Canvas(modifier.size(size)) {
        val picture = sheet ?: return@Canvas
        if (frame < 0) return@Canvas
        val scale = min(this.size.width / fw, this.size.height / fh)
        val w = (fw * scale).toInt(); val h = (fh * scale).toInt()
        drawImage(picture, IntOffset(frame * fw, 0), IntSize(fw, fh), IntOffset(((this.size.width - w) / 2).toInt(), ((this.size.height - h) / 2).toInt()), IntSize(w, h), filterQuality = FilterQuality.None)
    }
}
