package app.pokeplan.ui.world

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.pokeplan.app.world.avenueCamp
import app.pokeplan.app.world.avenueNextDay
import app.pokeplan.app.world.avenueSave
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.PlainItemIcon
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.rememberRunningSeconds
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.Avenue
import app.pokeplan.world.AvenueBooks
import app.pokeplan.world.AvenueDay
import app.pokeplan.world.AvenueKeeper
import app.pokeplan.world.AvenueKind
import app.pokeplan.world.AvenuePrice
import app.pokeplan.world.AvenueShop
import app.pokeplan.world.AvenueState
import app.pokeplan.world.AvenueTrend

private const val TICK_MILLIS = 100
private const val SAVE_MILLIS = 10_000
private const val FAST_MILLIS = 12_000
private const val LOW_STOCK = 2
private const val SHEET_SHARE = 0.56f
private const val LARGE_TEXT = 1.25f
private const val BOOKS_SHARE = 0.72f

private enum class AvenueStep { LOOK, CHOOSE, MOVE }

@Composable
internal fun AvenueView(model: AppModel, onBack: () -> Unit) {
    var state by remember {
        model.store.avenueCamp { it }
        mutableStateOf(model.data.world.avenue)
    }
    var day by remember { mutableStateOf(model.data.world.avenueDay) }
    var selected by remember { mutableStateOf(state.shops.keys.minOrNull()) }
    var step by remember { mutableStateOf(AvenueStep.LOOK) }
    val latest by rememberUpdatedState(day)
    val still = model.stillMotion()
    val foreground = rememberInForeground()
    val rushing = day != null && day?.books == null
    val clock = rememberRunningSeconds(foreground && (rushing || !still))
    val openedAt = remember { mutableFloatStateOf(-(day?.millis ?: 0) / 1000f) }
    val scroll = rememberScrollState()

    fun change(edit: (AvenueState) -> AvenueState) {
        val before = state
        model.store.avenueCamp(edit)
        state = model.data.world.avenue
        if (state != before) model.tap(if (state.money < before.money) Sfx.ITEM_GET else Sfx.SELECT)
    }
    fun keep(now: AvenueDay) {
        day = model.store.avenueSave(now)
        state = model.data.world.avenue
    }
    fun leaveStep() {
        step = AvenueStep.LOOK
        if (selected !in state.shops) selected = state.shops.keys.minOrNull()
    }
    fun act(edit: (AvenueDay) -> AvenueDay) {
        val now = day ?: return
        val next = edit(now)
        if (next == now) return
        model.haptic()
        model.tap(Sfx.SELECT)
        keep(next)
    }

    LaunchedEffect(foreground) { if (!foreground) latest?.let(::keep) }
    LaunchedEffect(Unit) {
        snapshotFlow { clock.value }.collect { seconds ->
            val now = day?.takeIf { it.books == null } ?: return@collect
            val gone = ((seconds - openedAt.floatValue) * 1000).toInt() - now.millis
            if (gone < TICK_MILLIS) return@collect
            val next = Avenue.tick(now, gone)
            if (next.results.drop(now.results.size).any { it.sold == null }) model.haptic()
            when {
                next.over -> { keep(next); model.tap(Sfx.MISSION_SUCCESS) }
                next.millis / SAVE_MILLIS != now.millis / SAVE_MILLIS -> keep(next)
                else -> day = next
            }
        }
    }
    DisposableEffect(Unit) {
        model.playing = true
        onDispose { model.playing = false; latest?.let { model.store.avenueSave(it) } }
    }

    val now = day
    val open = now?.takeIf { it.books == null }
    val books = now?.books
    val shops = open?.shops ?: state.shops
    val money = open?.money ?: state.money
    val subtitle = if (open != null) "Day ${open.day}   Shoppers ${open.results.size} of ${open.shoppers.size}" else "Day ${now?.day ?: state.day}   Rank ${state.rank}"
    SectionScaffold("Join Avenue", subtitle, onBack = onBack, color = Module.WORLD.look.header, trailing = { AvenuePurse(money) }, scroll = false) {
        if (step != AvenueStep.LOOK) UpTo { leaveStep() }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val tall = maxHeight
            Column(Modifier.fillMaxSize()) {
                if (open != null) DayBar(open.millis / Avenue.RUSH_MILLIS.toFloat()) else if (books == null) TrendLine(state)
                AvenueMap(
                    shops, state.shiny, open, clock, { clock.value - openedAt.floatValue }, still,
                    books != null, selected.takeIf { books == null }, step == AvenueStep.MOVE, LOW_STOCK, scroll, Modifier.fillMaxWidth().weight(1f),
                ) { lot ->
                    model.tap(Sfx.CURSOR)
                    val from = selected
                    when {
                        books != null -> Unit
                        open != null -> if (lot in open.shops) selected = lot
                        step == AvenueStep.MOVE && from != null -> {
                            change { Avenue.move(it, from, lot) }
                            selected = lot
                            step = AvenueStep.LOOK
                        }
                        else -> {
                            selected = lot
                            step = if (lot in state.shops) AvenueStep.LOOK else AvenueStep.CHOOSE
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(Sizes.Frame).background(Module.WORLD.look.accent))
                val lot = selected
                val sheet = Modifier.fillMaxWidth().heightIn(max = tall * if (books != null || step == AvenueStep.CHOOSE) BOOKS_SHARE else SHEET_SHARE)
                    .verticalScroll(rememberScrollState()).padding(horizontal = Spacing.L, vertical = Spacing.M)
                Column(sheet, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    when {
                        books != null -> Books(now, books, state) {
                            model.store.avenueNextDay()
                            day = null
                            model.tap(Sfx.SELECT)
                        }
                        open != null -> if (lot != null) open.shops[lot]?.let { shop ->
                            RushSheet(open, lot, shop, { act { Avenue.restock(it, lot) } }) { price -> act { Avenue.reprice(state, it, lot, price) } }
                        }
                        step == AvenueStep.CHOOSE && lot != null -> Choices(state, lot, { leaveStep() }, { step = AvenueStep.MOVE }) { edit ->
                            val before = state
                            change(edit)
                            if (state != before) step = AvenueStep.LOOK
                        }
                        else -> {
                            val shop = lot?.let { state.shops[it] }
                            if (step == AvenueStep.MOVE) {
                                Text("Tap the new spot", style = MaterialTheme.typography.bodyLarge)
                                PixelButton("Stay here", { step = AvenueStep.LOOK }, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
                            } else if (lot != null && shop != null) MorningSheet(
                                state, lot, shop, { step = AvenueStep.CHOOSE },
                                { by -> change { Avenue.stock(it, lot, by) } }, { price -> change { Avenue.price(it, lot, price) } },
                            )
                            val ready = state.shops.values.any { it.stock > 0 } || state.money < Avenue.FLOOR
                            if (step != AvenueStep.MOVE) PixelButton(
                                if (ready) "Open day" else "Buy stock first", {
                                    openedAt.floatValue = clock.value
                                    model.tap(Sfx.SELECT)
                                    keep(Avenue.openDay(state, model.store.nowMillis))
                                },
                                Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, enabled = ready, main = true,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun amount(value: Int): String {
    val digits = kotlin.math.abs(value).toString().reversed().chunked(3).joinToString(",").reversed()
    return if (value < 0) "-$digits" else digits
}

@Composable
private fun largeText(): Boolean = LocalDensity.current.fontScale >= LARGE_TEXT

private fun needs(price: Int): String = "Needs ${amount(price + Avenue.FLOOR)}"

private fun name(keeper: AvenueKeeper): String = Dex.species(keeper.species).name

private fun knacks(keeper: AvenueKeeper): String = keeper.knacks.joinToString(", ") { it.label }

private fun trendItem(trend: AvenueTrend): String = trend.kind?.goods?.first()?.item ?: if (trend == AvenueTrend.PAYDAY) "amulet-coin" else "potion"

@Composable
private fun AvenuePurse(money: Int) {
    Column(Modifier.semantics(mergeDescendants = true) { contentDescription = "${amount(money)} avenue money" }, horizontalAlignment = Alignment.End) {
        Text(amount(money), style = MaterialTheme.typography.titleMedium, color = Pixel.Yellow)
        if (!largeText()) Text("avenue money", style = MaterialTheme.typography.bodySmall, color = Color.White)
    }
}

@Composable
private fun TrendLine(state: AvenueState) {
    val trend = Avenue.trend(state.seed, state.day)
    Row(
        Modifier.fillMaxWidth().padding(Spacing.S).border(Sizes.Line, Pixel.Border).background(Pixel.Panel).padding(Spacing.S).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        PlainItemIcon(trendItem(trend), size = Sizes.IconS, description = null)
        Text(trend.words, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink)
        Text("Next: ${Avenue.hint(state.seed, state.day).hint}?", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@Composable
private fun DayBar(part: Float) {
    Box(Modifier.fillMaxWidth().padding(Spacing.S).height(Spacing.M).background(Pixel.Shade).semantics { contentDescription = "Open, ${(part * 100).toInt()} percent of the day" }) {
        Box(Modifier.fillMaxWidth(part.coerceIn(0f, 1f)).height(Spacing.M).background(Pixel.Green))
    }
}

@Composable
private fun PriceKeys(shop: AvenueShop, onPrice: (AvenuePrice) -> Unit) {
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        AvenuePrice.entries.forEach { price ->
            val on = shop.price == price
            Box(
                Modifier.weight(1f).fillMaxHeight().defaultMinSize(minHeight = Spacing.Target)
                    .background(if (on) Pixel.Gold.copy(alpha = 0.22f) else Pixel.Panel).border(Sizes.Line, if (on) Pixel.Gold else Pixel.Border)
                    .clickable(role = Role.Button) { onPrice(price) }.semantics(mergeDescendants = true) { selected = on }.padding(Spacing.S),
                contentAlignment = Alignment.Center,
            ) { Text("${price.label} ${shop.good.price(price)}", style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink, textAlign = TextAlign.Center) }
        }
    }
}

@Composable
private fun SheetHead(title: String, right: String, color: Color = Pixel.InkSoft) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Text(right, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

@Composable
private fun MorningSheet(state: AvenueState, lot: Int, shop: AvenueShop, onChange: () -> Unit, onStock: (Int) -> Unit, onPrice: (AvenuePrice) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        val helped = Avenue.helpers(state, lot)
        val rivals = Avenue.rivals(state, lot)
        val beside = if (rivals > 0) ". A rival next door" else if (helped > 0) ". Good neighbours" else ""
        Column(Modifier.weight(1f)) {
            Text("${shop.kind.label}, level ${shop.level}", style = MaterialTheme.typography.titleMedium)
            Text("${name(shop.keeper)} ${knacks(shop.keeper)}$beside", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        PixelButton("Change", onChange, color = Pixel.InkSoft, compact = true)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PlainItemIcon(shop.good.item, size = Sizes.IconL, description = shop.good.label)
        Column(Modifier.weight(1f)) {
            Text("${if (largeText()) "" else "Stock "}${shop.stock} of ${shop.capacity}", style = MaterialTheme.typography.titleMedium)
            Text("${shop.good.label}, ${shop.cost} each", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        PixelButton("-", { onStock(-Avenue.STEP) }, Modifier.width(Spacing.Target + Spacing.M).semantics { contentDescription = "Buy less" }, color = Pixel.InkSoft, enabled = shop.stock > 0, compact = true)
        PixelButton("+", { onStock(Avenue.STEP) }, Modifier.width(Spacing.Target + Spacing.M).semantics { contentDescription = "Buy more" }, color = Pixel.InkSoft, enabled = shop.stock < shop.capacity && state.money >= shop.cost, compact = true)
    }
    PriceKeys(shop, onPrice)
}

private fun status(day: AvenueDay, lot: Int, shop: AvenueShop): Pair<String, Boolean?> {
    val recent = day.shoppers.take(day.results.size).withIndex().filter { (i, s) -> s.lot == lot && s.at > day.millis - FAST_MILLIS && day.results[i].sold != null }
    val refused = day.shoppers.take(day.results.size).withIndex().filter { (i, s) -> s.lot == lot && s.at > day.millis - FAST_MILLIS && day.results[i].sold == null }
    return when {
        shop.stock == 0 -> "Sold out" to false
        recent.size >= 2 -> "Selling fast" to true
        refused.size >= 2 -> "Too dear for some" to false
        else -> "Open" to null
    }
}

@Composable
private fun RushSheet(day: AvenueDay, lot: Int, shop: AvenueShop, onRestock: () -> Unit, onPrice: (AvenuePrice) -> Unit) {
    val (words, good) = status(day, lot, shop)
    SheetHead(shop.kind.label, words, if (good == true) Pixel.Green else if (good == false) Pixel.Warning else Pixel.InkSoft)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PlainItemIcon(shop.good.item, size = Sizes.IconL, description = shop.good.label)
        Text(if (largeText()) "×${shop.stock}" else "${shop.stock} left", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        val count = Avenue.restockCount(day, lot)
        val coming = day.coming(lot)
        val label = when {
            count > 0 -> "Restock $count for ${count * shop.cost}"
            coming > 0 -> "$coming coming"
            shop.stock >= shop.capacity -> "Shelf full"
            else -> "No money"
        }
        PixelButton(label, onRestock, color = Module.WORLD.look.accent, enabled = count > 0, compact = true)
    }
    PriceKeys(shop, onPrice)
}

@Composable
private fun KeeperFace(state: AvenueState, keeper: AvenueKeeper) =
    Portrait(Dex.defaultForm(keeper.species).id, keeper in state.shiny, "", size = pagePortraitSize())

@Composable
private fun Choices(state: AvenueState, lot: Int, onClose: () -> Unit, onMove: () -> Unit, onPick: ((AvenueState) -> AvenueState) -> Unit) {
    val shop = state.shops[lot]
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(shop?.kind?.label ?: "Which shop?", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        PixelButton("Close", onClose, color = Pixel.InkSoft, compact = true)
    }
    if (shop == null) {
        val price = Avenue.lotPrice(state) ?: return
        val why = when {
            state.rank < Avenue.lotRank(state) -> "At rank ${Avenue.lotRank(state)}"
            Avenue.free(state).isEmpty() -> "Hire a keeper first"
            !Avenue.affords(state, price) -> needs(price)
            else -> null
        }
        AvenueKind.entries.forEach { kind ->
            val keeper = Avenue.keeperOf(kind).takeIf { it in Avenue.free(state) } ?: Avenue.free(state).firstOrNull()
            val good = kind.goods.first()
            FactRow(
                kind.label, "${good.label}${keeper?.let { ". ${name(it)} ${knacks(it)}" }.orEmpty()}",
                lead = { PlainItemIcon(good.item, size = Sizes.IconL, description = null) },
                action = "Open ${amount(price)}".takeIf { why == null }, value = why.orEmpty(),
                onClick = if (why == null) ({ onPick { Avenue.open(it, lot, kind) } }) else null,
            )
        }
        return
    }
    Avenue.levelPrice(shop)?.let { price ->
        val ranked = state.rank >= Avenue.levelRank(shop)
        val ready = ranked && Avenue.affords(state, price - shop.stock * shop.cost)
        val next = shop.kind.goods[shop.level]
        FactRow(
            "Level ${shop.level + 1}", "${next.label}. Shelf ${Avenue.CAPACITY[shop.level]}, pay ${Avenue.PAY[shop.level]}",
            action = "Build ${amount(price)}".takeIf { ready }, value = if (ready) "" else if (ranked) needs(price - shop.stock * shop.cost) else "At rank ${Avenue.levelRank(shop)}",
            onClick = if (ready) ({ onPick { Avenue.upgrade(it, lot) } }) else null,
        )
    }
    FactRow("Move this shop", "Same kind next door hurts", chevron = true, onClick = onMove)
    WorldHead("Keeper")
    AvenueKeeper.entries.forEach { keeper ->
        val hired = keeper in state.hired
        val here = keeper == shop.keeper
        val elsewhere = state.shops.values.any { it.keeper == keeper }
        val ready = hired || Avenue.canHire(state, keeper)
        FactRow(
            name(keeper), knacks(keeper).replaceFirstChar { it.uppercase() },
            lead = { KeeperFace(state, keeper) },
            action = "Hire ${amount(keeper.price)}".takeIf { !hired && ready },
            value = if (here) "Works here" else if (hired) (if (elsewhere) "Swap" else "Put here") else if (ready) "" else if (state.rank < keeper.rank) "At rank ${keeper.rank}" else needs(keeper.price),
            onClick = if (!here && ready) ({ onPick { Avenue.assign(it, lot, keeper) } }) else null,
        )
    }
}

@Composable
private fun Books(day: AvenueDay, books: AvenueBooks, state: AvenueState, onNext: () -> Unit) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text("The avenue is closed", style = MaterialTheme.typography.titleMedium)
        Text("${books.sold} of ${books.shoppers} shoppers bought", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
    BookLine("Rank points", "+${books.points}")
    books.rank?.let { rank ->
        Text("The avenue is rank $rank now!", style = MaterialTheme.typography.bodyLarge, color = Pixel.Green)
        Avenue.unlocks(rank).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Green) }
    }
    BookLine("Sales", "+${amount(books.sales)}")
    if (books.stock > 0) BookLine("Stock bought", amount(-books.stock)) else if (books.stock < 0) BookLine("Stock sold back", "+${amount(-books.stock)}")
    if (books.pay != 0) BookLine("Keeper pay", amount(-books.pay))
    if (books.spoiled > 0) BookLine("Spoiled goods, ${books.spoiled}", "worth ${amount(books.spoiledWorth)}")
    BookLine("Today", if (books.net > 0) "+${amount(books.net)}" else amount(books.net), true)
    if (books.help > 0) BookLine("Help from the neighbours", "+${amount(books.help)}")
    PixelButton("Plan day ${state.day}", onNext, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
}

@Composable
private fun BookLine(label: String, value: String, total: Boolean = false) {
    val style = if (total) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge
    Row(Modifier.semantics(mergeDescendants = true) {}) {
        Text(label, Modifier.weight(1f), style = style)
        Text(value, style = style)
    }
}
