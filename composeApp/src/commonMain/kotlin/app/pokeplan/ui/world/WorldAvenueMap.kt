package app.pokeplan.ui.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.BitmapCache
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.PlainItemIcon
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.decodeAsset
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.quietClickable
import app.pokeplan.world.Avenue
import app.pokeplan.world.AvenueDay
import app.pokeplan.world.AvenueKeeper
import app.pokeplan.world.AvenueKind
import app.pokeplan.world.AvenueRegular
import app.pokeplan.world.AvenueShop
import app.pokeplan.world.wished
import kotlin.math.abs

private const val MAP_WIDTH = 336
private const val MAP_HEIGHT = 536
private const val LOT_WIDTH = 112
private const val LOT_HEIGHT = 150
private const val ROW_HEIGHT = 168
private const val FIRST_ROW = 24
private const val RIGHT_DROP = 12
private const val FRONT_LEFT_EDGE = 104
private const val FRONT_RIGHT_EDGE = 232
private const val KEEPER_LEFT = 112f
private const val KEEPER_RIGHT = 224f
private const val KEEPER_DOWN = 122f
private const val PLATE_DOWN = 6
private const val CHIP_DOWN = 96f
private const val SHOP_DOWN = 100f
private const val AISLE = 168f
private const val STAND_LEFT = 130f
private const val STAND_RIGHT = 206f
private const val WALK_SPEED = 110f
private const val PAUSE_SECONDS = 0.9f
private const val STEP_SECONDS = 0.18f
private const val SHOPPER = 32
private const val BACK_STEP = 1
private val SIDE_STEPS = intArrayOf(4, 5, 4, 6)
private const val GOOD = 24f
private const val REGULAR_WIDE = 48
private const val REGULAR_TALL = 64

private val SHOPPERS = listOf("backpacker_f", "gentleman", "lass", "hiker", "dancer", "cyclist_m", "lady", "backpacker_m")

private val avenueArt = BitmapCache(4 * 1024 * 1024)

private fun rowTop(lot: Int): Int = FIRST_ROW + ROW_HEIGHT * (lot / 2) + if (lot % 2 == 1) RIGHT_DROP else 0

private fun lotLeft(lot: Int): Int = if (lot % 2 == 0) 0 else MAP_WIDTH - LOT_WIDTH

private fun regularFoot(regular: AvenueRegular): Float = rowTop(regular.ordinal * 2) + SHOP_DOWN

private fun frontName(shop: AvenueShop): String = "avenue/${shop.kind.name.lowercase()}_${shop.level}"

@Composable
private fun rememberAvenueArt(shops: Map<Int, AvenueShop>): Map<String, ImageBitmap> {
    val names = remember(shops.values.map { it.kind to it.level }.toSet()) {
        (shops.values.map(::frontName) + "avenue/hall" + SHOPPERS.map { "avenue/shopper_$it" } + AvenueKind.entries.flatMap { k -> k.goods.map { "items/${it.item}" } }).toSet()
    }
    val art by produceState(names.mapNotNull { n -> avenueArt[n]?.let { n to it } }.toMap(), names) {
        value = names.mapNotNull { name -> (avenueArt[name] ?: decodeAsset("files/$name.png")?.also { avenueArt[name] = it })?.let { name to it } }.toMap()
    }
    return art
}

@Composable
private fun rememberKeepers(shops: Map<Int, AvenueShop>, shiny: Set<AvenueKeeper>): Map<AvenueKeeper, Strip> {
    val wanted = shops.values.map { it.keeper }.toSet()
    val strips by produceState(emptyMap<AvenueKeeper, Strip>(), wanted, shiny) {
        value = wanted.mapNotNull { keeper -> strip(Dex.defaultForm(keeper.species).id, SpriteAction.IDLE, keeper in shiny)?.let { keeper to it } }.toMap()
    }
    return strips
}

private fun DrawScope.pixels(image: ImageBitmap, x: Float, y: Float, width: Int = image.width, height: Int = image.height, source: Int = 0) =
    drawImage(image, IntOffset(source, 0), IntSize(width, height), IntOffset(x.toInt(), y.toInt()), IntSize(width, height), filterQuality = FilterQuality.None)

private fun DrawScope.front(image: ImageBitmap, lot: Int) {
    val top = rowTop(lot) + minOf(10, LOT_HEIGHT + 6 - image.height)
    if (lot % 2 == 0) {
        val x = (FRONT_LEFT_EDGE - image.width).coerceAtLeast(0)
        scale(-1f, 1f, Offset(x + image.width / 2f, 0f)) { pixels(image, x.toFloat(), top.toFloat()) }
    } else pixels(image, FRONT_RIGHT_EDGE.toFloat(), top.toFloat())
}

private enum class ShopperFacing { STILL, UP, LEFT, RIGHT }

private class Walker(val x: Float, val y: Float, val look: Int, val item: String, val sold: Boolean?, val beat: Float, val facing: ShopperFacing)

private fun walkers(day: AvenueDay, seconds: Float, still: Boolean): List<Walker> = day.shoppers.mapIndexedNotNull { i, shopper ->
    val shop = day.shops[shopper.lot] ?: return@mapIndexedNotNull null
    val at = shopper.at / 1000f
    val arrive = at - PAUSE_SECONDS
    val door = rowTop(shopper.lot) + SHOP_DOWN
    val stand = if (shopper.lot % 2 == 0) STAND_LEFT else STAND_RIGHT
    val lane = AISLE + (shopper.look % 5 - 2) * 8f
    val side = abs(stand - lane)
    val up = MAP_HEIGHT + SHOPPER - door
    val sold = day.results.getOrNull(i)?.let { it.sold != null }
    val goods = shop.goods[shopper.good.coerceIn(shop.goods.indices)].item
    fun walker(x: Float, y: Float, facing: ShopperFacing = ShopperFacing.STILL) = Walker(x, y, shopper.look, goods, sold, i * 0.07f, facing)
    val toShop = if (stand < lane) ShopperFacing.LEFT else ShopperFacing.RIGHT
    val toAisle = if (stand < lane) ShopperFacing.RIGHT else ShopperFacing.LEFT
    if (still) return@mapIndexedNotNull if (seconds in arrive - PAUSE_SECONDS..at + PAUSE_SECONDS) walker(stand, door) else null
    val begin = arrive - (up + side) / WALK_SPEED
    val leave = at
    when {
        seconds < begin -> null
        seconds < arrive -> {
            val gone = (seconds - begin) * WALK_SPEED
            if (gone < up) walker(lane, MAP_HEIGHT + SHOPPER - gone, ShopperFacing.UP) else walker(lane + (stand - lane) * ((gone - up) / side.coerceAtLeast(1f)), door, toShop)
        }
        seconds < leave -> walker(stand, door)
        else -> {
            val gone = (seconds - leave) * WALK_SPEED
            if (gone < side) walker(stand + (lane - stand) * gone / side.coerceAtLeast(1f), door, toAisle)
            else (door - (gone - side)).takeIf { it > -SHOPPER }?.let { walker(lane, it, ShopperFacing.UP) }
        }
    }
}

private fun DrawScope.shopper(image: ImageBitmap, walker: Walker, step: Int) {
    val frame = when (walker.facing) {
        ShopperFacing.STILL -> 0
        ShopperFacing.UP -> step % 2 * BACK_STEP
        ShopperFacing.LEFT, ShopperFacing.RIGHT -> SIDE_STEPS[step % SIDE_STEPS.size]
    }
    val x = walker.x - SHOPPER / 2
    val draw = { pixels(image, x, walker.y - SHOPPER, SHOPPER, SHOPPER, frame * SHOPPER) }
    if (walker.facing == ShopperFacing.RIGHT) scale(-1f, 1f, Offset(x.toInt() + SHOPPER / 2f, 0f)) { draw() } else draw()
}

@Composable
internal fun AvenueMap(
    shops: Map<Int, AvenueShop>, shiny: Set<AvenueKeeper>, day: AvenueDay?, clock: State<Float>, dayTime: () -> Float, still: Boolean,
    closed: Boolean, selected: Int?, moving: Boolean, lowAt: Int, scroll: ScrollState, modifier: Modifier,
    regulars: Map<AvenueRegular, String>, picked: AvenueRegular?, onRegular: (AvenueRegular) -> Unit, onLot: (Int) -> Unit,
) {
    val art = rememberAvenueArt(shops)
    val keepers = rememberKeepers(shops, shiny)
    BoxWithConstraints(modifier.clipToBounds().background(Pixel.AvenueFloor)) {
        val unit = maxWidth / MAP_WIDTH
        val unitPx = with(LocalDensity.current) { unit.toPx() }
        LaunchedEffect(selected, scroll.viewportSize, scroll.maxValue) {
            val lot = selected ?: return@LaunchedEffect
            if (scroll.viewportSize == 0) return@LaunchedEffect
            val untouched = scroll.value == 0
            val top = (rowTop(lot) * unitPx).toInt()
            val bottom = ((rowTop(lot) + LOT_HEIGHT) * unitPx).toInt()
            val wanted = if (bottom - scroll.viewportSize > scroll.value) bottom - scroll.viewportSize else if (untouched || top < scroll.value) top else return@LaunchedEffect
            val to = wanted.coerceIn(0, scroll.maxValue)
            if (untouched || still) scroll.scrollTo(to) else scroll.animateScrollTo(to)
        }
        Box(Modifier.fillMaxWidth().verticalScroll(scroll)) {
            Canvas(Modifier.size(unit * MAP_WIDTH, unit * MAP_HEIGHT)) {
                val seconds = dayTime()
                withTransform({ scale(unitPx, unitPx, Offset.Zero) }) {
                    art["avenue/hall"]?.let { pixels(it, 0f, 0f) }
                    shops.keys.sorted().forEach { lot -> art[frontName(shops.getValue(lot))]?.let { front(it, lot) } }
                    if (selected != null) drawRect(
                        Pixel.Yellow, Offset(lotLeft(selected) + 1f, rowTop(selected) + 1f), Size(LOT_WIDTH - 2f, LOT_HEIGHT - 2f), style = Stroke(2.5f),
                    )
                    shops.forEach { (lot, shop) ->
                        keepers[shop.keeper]?.let { s ->
                            val left = lot % 2 == 0
                            val x = if (left) KEEPER_LEFT else KEEPER_RIGHT
                            stand(s, if (still) 0f else clock.value + lot * 0.3f, x, rowTop(lot) + KEEPER_DOWN - s.animation.height * 0.25f, 1)
                        }
                    }
                    regulars.forEach { (regular, wish) ->
                        val foot = regularFoot(regular)
                        art["avenue/shopper_${regular.look}"]?.let { pixels(it, AISLE - SHOPPER / 2, foot - SHOPPER, SHOPPER, SHOPPER) }
                        art["items/$wish"]?.let { bubble(it, AISLE, foot - SHOPPER, null) }
                        if (regular == picked) drawRect(
                            Pixel.Yellow, Offset(AISLE - REGULAR_WIDE / 2, foot - REGULAR_TALL), Size(REGULAR_WIDE.toFloat(), REGULAR_TALL + 2f), style = Stroke(2.5f),
                        )
                    }
                    if (day != null) {
                        val walking = walkers(day, seconds, still).sortedBy { it.y }
                        walking.forEach { w ->
                            art["avenue/shopper_${SHOPPERS[w.look % SHOPPERS.size]}"]?.let { image ->
                                shopper(image, w, ((seconds + w.beat) / STEP_SECONDS).toInt())
                            }
                        }
                        walking.forEach { w -> art["items/${w.item}"]?.let { bubble(it, w.x, w.y - SHOPPER, w.sold) } }
                    }
                }
            }
            for (lot in 0 until Avenue.LOTS) LotKey(lot, shops[lot], day != null || closed, moving, unit) { onLot(lot) }
            shops.forEach { (lot, shop) -> StockChip(lot, shop, day, lowAt, unit) }
            regulars.forEach { (regular, wish) ->
                val wants = Avenue.wished(wish)?.let { "wants ${it.label}" } ?: "no wish today"
                Box(
                    Modifier.offset(unit * (AISLE - REGULAR_WIDE / 2), unit * (regularFoot(regular) - REGULAR_TALL)).size(unit * REGULAR_WIDE, unit * REGULAR_TALL)
                        .semantics { contentDescription = "${regular.label} regular, $wants" }.quietClickable { onRegular(regular) },
                )
            }
            shops.forEach { (lot, shop) ->
                if (shop.keeper in shiny) SafariStar(
                    Pixel.Yellow, unit * 12,
                    Modifier.offset(unit * ((if (lot % 2 == 0) KEEPER_LEFT else KEEPER_RIGHT) - 6), unit * (rowTop(lot) + KEEPER_DOWN - 40))
                        .semantics { contentDescription = "Shiny ${Dex.species(shop.keeper.species).name}" },
                )
            }
        }
    }
}

private fun DrawScope.bubble(icon: ImageBitmap, x: Float, foot: Float, sold: Boolean?) {
    val wide = GOOD + 6
    val tall = GOOD + 4
    val left = (x - wide / 2).coerceIn(1f, MAP_WIDTH - wide - 1)
    val top = foot - tall
    val edge = if (sold == null) Pixel.Outline else if (sold) Pixel.SoldOnArt else Pixel.LostOnArt
    drawRect(edge, Offset(left - 2, top - 2), Size(wide + 4, tall + 4))
    drawRect(Color.White, Offset(left, top), Size(wide, tall))
    drawRect(edge, Offset(x - 2, top + tall + 2), Size(4f, 2f))
    drawImage(icon, dstOffset = IntOffset((left + 3).toInt(), (top + 2).toInt()), dstSize = IntSize(GOOD.toInt(), GOOD.toInt()), filterQuality = FilterQuality.None)
}

@Composable
private fun LotKey(lot: Int, shop: AvenueShop?, rushing: Boolean, moving: Boolean, unit: Dp, onClick: () -> Unit) {
    if (shop == null && rushing) return
    val name = shop?.let { "${it.kind.label}, ${Dex.species(it.keeper.species).name}" } ?: "Free lot ${lot + 1}"
    Box(
        Modifier.offset(unit * lotLeft(lot), unit * rowTop(lot)).size(unit * LOT_WIDTH, unit * LOT_HEIGHT)
            .semantics { contentDescription = name }.clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (shop == null) Column(
            Modifier.padding(top = unit * PLATE_DOWN).background(Pixel.Outline.copy(alpha = 0.85f)).border(Sizes.Line, Color.White).padding(Spacing.M),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS),
        ) {
            Glyph("plus", Color.White)
            Text(if (moving) "Move here" else "Open a shop", style = MaterialTheme.typography.bodySmall, color = Color.White)
        }
    }
}

@Composable
private fun StockChip(lot: Int, shop: AvenueShop, day: AvenueDay?, lowAt: Int, unit: Dp) {
    val low = day?.lowest(lot) ?: shop.goods.indices.minBy { shop.stock(it) + shop.kept(it) }
    val good = shop.goods[low]
    val held = shop.stock(low) + if (day == null) shop.kept(low) else 0
    val out = held == 0
    val coming = day?.coming(lot, low) ?: 0
    val text = if (out) (if (coming > 0) "Soon" else "Out") else "×$held"
    val color = if (out) Pixel.LostOnArt else if (day != null && held <= lowAt) Pixel.Yellow else Color.White
    Row(
        Modifier.offset(unit * (if (lot % 2 == 0) 4 else MAP_WIDTH - 72), unit * (rowTop(lot) + CHIP_DOWN))
            .defaultMinSize(minWidth = unit * 68)
            .background(Pixel.Outline).border(Sizes.Line, if (out && coming == 0) Pixel.Yellow else Pixel.AvenueLine)
            .padding(horizontal = Spacing.S, vertical = Spacing.XS)
            .semantics(mergeDescendants = true) { contentDescription = "${shop.kind.label}, lowest stock $held ${good.label}" },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        PlainItemIcon(good.item, size = Sizes.IconS, description = null)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}
