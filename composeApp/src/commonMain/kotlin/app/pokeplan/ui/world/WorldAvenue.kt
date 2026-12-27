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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import app.pokeplan.app.world.avenueAway
import app.pokeplan.app.world.avenueCamp
import app.pokeplan.app.world.avenueNextDay
import app.pokeplan.app.world.avenueSave
import app.pokeplan.app.world.avenueServe
import app.pokeplan.core.pokemon.Items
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
import app.pokeplan.world.AvenueAway
import app.pokeplan.world.AVENUE_CARD_STAMPS
import app.pokeplan.world.AvenueRegular
import app.pokeplan.world.AvenueServed
import app.pokeplan.world.exclusive
import app.pokeplan.world.fills
import app.pokeplan.world.greet
import app.pokeplan.world.holder
import app.pokeplan.world.wished
import app.pokeplan.world.add
import app.pokeplan.world.enlarge
import app.pokeplan.world.lasts
import app.pokeplan.world.roomPrice
import app.pokeplan.world.stockUp
import app.pokeplan.world.stockUpAll
import app.pokeplan.world.AvenueBooks
import app.pokeplan.world.AvenueDay
import app.pokeplan.world.AvenueResult
import app.pokeplan.world.AvenueKeeper
import app.pokeplan.world.AvenueKind
import app.pokeplan.world.AvenuePrice
import app.pokeplan.world.AvenueShop
import app.pokeplan.world.AvenueState
import app.pokeplan.world.AvenueTrend

private const val TICK_MILLIS = 100
private const val SAVE_MILLIS = 10_000
private const val FAST_MILLIS = 12_000
private const val LOW_STOCK = 1
private const val SHEET_SHARE = 0.56f
private const val LARGE_SHEET_SHARE = 0.66f
private const val LARGE_TEXT = 1.25f
private const val BOOKS_SHARE = 0.72f

private const val RAN_OUT_SHOWN = 5

private enum class AvenueStep { LOOK, CHOOSE, MOVE }

@Composable
internal fun AvenueView(model: AppModel, onBack: () -> Unit, opened: AvenueRegular? = null) {
    val entered = remember {
        val away = model.store.avenueAway()
        val today = model.store.today.toEpochDays().toInt()
        model.store.avenueCamp { Avenue.greet(it, today) }
        away
    }
    var away by remember { mutableStateOf(entered.takeIf { it.sold > 0 && opened == null }) }
    var regular by remember { mutableStateOf(opened) }
    var served by remember { mutableStateOf<AvenueServed?>(null) }
    var state by remember { mutableStateOf(model.data.world.avenue) }
    var day by remember { mutableStateOf(model.data.world.avenueDay) }
    var selected by remember { mutableStateOf(state.shops.keys.minOrNull()) }
    var step by remember { mutableStateOf(AvenueStep.LOOK) }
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

    fun comeBack() {
        val since = model.store.avenueAway()
        val today = model.store.today.toEpochDays().toInt()
        model.store.avenueCamp { Avenue.greet(it, today) }
        state = model.data.world.avenue
        if (since.sold > 0) away = since
    }

    fun give(who: AvenueRegular) {
        val done = model.store.avenueServe(who) ?: return
        state = model.data.world.avenue
        served = done
        model.tap(if (done.item != null) Sfx.MISSION_SUCCESS else Sfx.ITEM_GET)
    }

    GameSession(model, foreground, save = { day?.let(::keep) }, leave = { day?.let { model.store.avenueSave(it) } }) { comeBack() }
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

    val now = day
    val open = now?.takeIf { it.books == null }
    val books = now?.books
    val shops = open?.shops ?: state.shops
    val money = open?.money ?: state.money
    val date = model.store.today.toEpochDays().toInt()
    val subtitle = if (open != null) "Rush Hour   Shoppers ${open.results.size} of ${open.shoppers.size}" else "Rank ${state.rank}"
    SectionScaffold("Join Avenue", subtitle, onBack = onBack, color = Module.WORLD.look.header, trailing = { Purse(amount(money), "avenue money") }, scroll = false, region = true) {
        if (step != AvenueStep.LOOK) UpTo { leaveStep() }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val tall = maxHeight
            Column(Modifier.fillMaxSize()) {
                if (open != null) DayBar(open.millis / Avenue.RUSH_MILLIS.toFloat()) else if (books == null) TrendLine(state.seed, date)
                AvenueMap(
                    shops, state.shiny, open, clock, { clock.value - openedAt.floatValue }, still,
                    books != null, selected.takeIf { books == null && (open != null || regular == null) }, step == AvenueStep.MOVE, LOW_STOCK, scroll, Modifier.fillMaxWidth().weight(1f),
                    if (open == null && books == null && step != AvenueStep.MOVE) AvenueRegular.entries.associateWith { state.card(it).wish } else emptyMap(),
                    regular,
                    { who ->
                        model.tap(Sfx.CURSOR)
                        regular = who
                        served = null
                        away = null
                        step = AvenueStep.LOOK
                    },
                ) { lot ->
                    model.tap(Sfx.CURSOR)
                    regular = null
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
                val summary = away?.takeIf { open == null && books == null && step == AvenueStep.LOOK }
                val share = if (summary != null || books != null || step == AvenueStep.CHOOSE) BOOKS_SHARE else if (largeText()) LARGE_SHEET_SHARE else SHEET_SHARE
                Column(Modifier.fillMaxWidth().heightIn(max = tall * share).padding(horizontal = Spacing.L, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        when {
                            books != null -> Books(now, books, state) {
                                model.store.avenueNextDay()
                                day = null
                                model.tap(Sfx.SELECT)
                            }
                            open != null -> if (lot != null) open.shops[lot]?.let { shop ->
                                RushSheet(open, lot, shop, { good -> act { Avenue.restock(it, lot, good) } }) { price -> act { Avenue.reprice(state, it, lot, price) } }
                            }
                            summary != null -> AwaySheet(state, summary, state.doubled != date)
                            step == AvenueStep.CHOOSE && lot != null -> Choices(state, lot, { leaveStep() }, { step = AvenueStep.MOVE }) { edit ->
                                val before = state
                                change(edit)
                                if (state != before) step = AvenueStep.LOOK
                            }
                            step == AvenueStep.MOVE -> {
                                Text("Tap the new spot", style = MaterialTheme.typography.bodyLarge)
                                PixelButton("Stay here", { step = AvenueStep.LOOK }, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
                            }
                            regular != null -> regular?.let { who ->
                                val full = Avenue.fills(state, who) && model.data.player.inventory.addCapped(Avenue.exclusive(state, who), 1).second > 0
                                RegularSheet(state, who, served?.takeIf { it.regular == who }, full) { give(who) }
                            }
                            else -> if (lot != null) state.shops[lot]?.let { shop ->
                                ShopSheet(
                                    state, lot, shop, date, { step = AvenueStep.CHOOSE },
                                    { good, by -> change { Avenue.add(it, lot, good, by) } }, { price -> change { Avenue.price(it, lot, price) } },
                                )
                            }
                        }
                    }
                    if (summary != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            PixelButton(
                                "Stock up all", { change { Avenue.stockUpAll(it) }; away = null }, Modifier.weight(1f),
                                color = Pixel.InkSoft, enabled = Avenue.stockUpAll(state) != state,
                            )
                            PixelButton("Done", { away = null; model.tap(Sfx.SELECT) }, Modifier.weight(1f), color = Module.WORLD.look.accent, main = true)
                        }
                    } else if (books == null && open == null && step == AvenueStep.LOOK) {
                        val ready = state.shops.values.any { it.worth > 0 } || state.money < Avenue.FLOOR
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            val shop = lot?.takeIf { regular == null }?.let { state.shops[it] }
                            if (lot != null && shop != null) {
                                PixelButton(
                                    "Stock up", { change { Avenue.stockUp(it, lot) } }, Modifier.weight(1f),
                                    color = Pixel.InkSoft, enabled = Avenue.stockUp(state, lot) != state,
                                )
                                Avenue.roomPrice(shop)?.let { price ->
                                    PixelButton(
                                        "Bigger room", { change { Avenue.enlarge(it, lot) } }, Modifier.weight(1f),
                                        color = Pixel.InkSoft, enabled = Avenue.affords(state, price),
                                    )
                                }
                            }
                            PixelButton(
                                if (ready) "Rush Hour" else "Buy stock first", {
                                    comeBack()
                                    openedAt.floatValue = clock.value
                                    model.tap(Sfx.SELECT)
                                    keep(Avenue.openDay(state, model.store.nowMillis, date))
                                },
                                Modifier.weight(1f), color = Module.WORLD.look.accent, enabled = ready, main = true,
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
    return if (value < 0) "-₽$digits" else "₽$digits"
}

@Composable
private fun largeText(): Boolean = LocalDensity.current.fontScale >= LARGE_TEXT

private fun needs(price: Int): String = "Needs ${amount(price + Avenue.FLOOR)}"

private fun name(keeper: AvenueKeeper): String = Dex.species(keeper.species).name

private fun knacks(keeper: AvenueKeeper): String = keeper.knacks.joinToString(", ") { it.label }

private fun trendItem(trend: AvenueTrend): String = trend.good ?: if (trend == AvenueTrend.PAYDAY) "amulet-coin" else "potion"

@Composable
private fun TrendLine(seed: Long, date: Int) {
    val trend = Avenue.trend(seed, date)
    Row(
        Modifier.fillMaxWidth().padding(Spacing.S).border(Sizes.Line, Pixel.Border).background(Pixel.Panel).padding(Spacing.S).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        PlainItemIcon(trendItem(trend), size = Sizes.IconS, description = null)
        Text(trend.words, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink)
        Text("Next: ${Avenue.hint(seed, date).hint}?", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@Composable
private fun PriceKeys(shop: AvenueShop, onPrice: (AvenuePrice) -> Unit) {
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        AvenuePrice.entries.forEach { price ->
            val on = shop.price == price
            Box(
                Modifier.weight(1f).fillMaxHeight().defaultMinSize(minHeight = Spacing.Target)
                    .pickFrame(on)
                    .clickable(role = Role.Button) { onPrice(price) }.semantics(mergeDescendants = true) { selected = on }.padding(Spacing.S),
                contentAlignment = Alignment.Center,
            ) { Text(price.label, style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink, textAlign = TextAlign.Center) }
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
private fun ShopSheet(state: AvenueState, lot: Int, shop: AvenueShop, date: Int, onChange: () -> Unit, onStock: (Int, Int) -> Unit, onPrice: (AvenuePrice) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        val helped = Avenue.helpers(state, lot)
        val rivals = Avenue.rivals(state, lot)
        val beside = if (rivals > 0) ". A rival next door" else if (helped > 0) ". Good neighbours" else ""
        val lasts = Avenue.lasts(state, lot, date)?.let { ". Stock lasts about $it h" } ?: ". Nothing to sell"
        Column(Modifier.weight(1f)) {
            Text("${shop.kind.label}, level ${shop.level}", style = MaterialTheme.typography.titleMedium)
            Text("${name(shop.keeper)} ${knacks(shop.keeper)}$beside$lasts", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        PixelButton("Change", onChange, color = Pixel.InkSoft, compact = true)
    }
    PriceKeys(shop, onPrice)
    val wants = Avenue.wants(shop, Avenue.trend(state.seed, date))
    shop.goods.forEachIndexed { good, kind ->
        val held = shop.stock(good) + shop.kept(good)
        val most = shop.capacity + shop.room
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PlainItemIcon(kind.item, size = Sizes.IconL, description = null)
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                Text(kind.label, style = MaterialTheme.typography.bodyLarge)
                if (wants[good] > 1.0 / wants.size + 0.01) Text("Wanted today", style = MaterialTheme.typography.bodyMedium, color = Pixel.Green)
                Text("Costs ${amount(shop.cost(good))}, sells ${amount(kind.price(shop.price))}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            PixelButton("-", { onStock(good, -1) }, Modifier.width(Spacing.Target).semantics { contentDescription = "Buy less ${kind.label}" }, color = Pixel.InkSoft, enabled = held > 0, compact = true)
            Text(
                "$held/$most", Modifier.semantics { contentDescription = "$held of $most ${kind.label} in stock" },
                style = MaterialTheme.typography.titleMedium, color = if (held == 0) Pixel.Warning else Pixel.Ink,
            )
            PixelButton("+", { onStock(good, 1) }, Modifier.width(Spacing.Target).semantics { contentDescription = "Buy more ${kind.label}" }, color = Pixel.InkSoft, enabled = held < most && state.money >= shop.cost(good), compact = true)
        }
    }
    Avenue.roomPrice(shop)?.let { price ->
        val more = Avenue.ROOM[shop.storeroom + 1] - Avenue.ROOM[shop.storeroom]
        Text("Bigger room: $more more each, ${amount(price)}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

private fun status(day: AvenueDay, lot: Int, shop: AvenueShop): Pair<String, Boolean?> {
    val seen = day.shoppers.take(day.results.size).withIndex().filter { (_, s) -> s.lot == lot && s.at > day.millis - FAST_MILLIS }
    val sold = seen.count { day.results[it.index].sold != null }
    val dear = seen.count { day.results[it.index] == AvenueResult.COSTLY }
    val low = day.lowest(lot)
    return when {
        shop.stock(low) == 0 && day.coming(lot, low) == 0 -> "${shop.goods[low].label} sold out" to false
        dear >= 2 -> "Too dear for some" to false
        sold >= 2 -> "Selling fast" to true
        else -> "Open" to null
    }
}

@Composable
private fun RushSheet(day: AvenueDay, lot: Int, shop: AvenueShop, onRestock: (Int) -> Unit, onPrice: (AvenuePrice) -> Unit) {
    val (words, good) = status(day, lot, shop)
    SheetHead(shop.kind.label, words, if (good == true) Pixel.Green else if (good == false) Pixel.Warning else Pixel.InkSoft)
    shop.goods.indices.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            pair.forEach { RestockTile(day, lot, shop, it, Modifier.weight(1f)) { onRestock(it) } }
            if (pair.size == 1) Box(Modifier.weight(1f))
        }
    }
    PriceKeys(shop, onPrice)
}

@Composable
private fun RestockTile(day: AvenueDay, lot: Int, shop: AvenueShop, good: Int, modifier: Modifier, onClick: () -> Unit) {
    val kind = shop.goods[good]
    val held = shop.stock(good)
    val count = Avenue.restockCount(day, lot, good)
    val coming = day.coming(lot, good)
    val label = when {
        count > 0 -> "+$count ${amount(count * shop.cost(good))}"
        coming > 0 -> "$coming coming"
        held >= shop.capacity -> "Full"
        else -> "No money"
    }
    val edge = if (held == 0 && coming == 0) Pixel.Warning else if (count > 0) Module.WORLD.look.accent else Pixel.Border
    Row(
        modifier.defaultMinSize(minHeight = Spacing.Target).background(Pixel.Panel).border(Sizes.Line, edge)
            .clickable(enabled = count > 0, role = Role.Button, onClickLabel = "Restock") { onClick() }
            .semantics(mergeDescendants = true) { contentDescription = "${kind.label}, $held left, $label" }.padding(Spacing.S),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        PlainItemIcon(kind.item, size = Sizes.IconL, description = null)
        Column {
            Text("×$held", style = MaterialTheme.typography.titleMedium, color = if (held == 0) Pixel.Warning else Pixel.Ink)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = if (count > 0) Pixel.Ink else Pixel.InkSoft)
        }
    }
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
            val goods = kind.goods.take(2)
            FactRow(
                kind.label, "${goods.joinToString(", ") { it.label }}${keeper?.let { ". ${name(it)} ${knacks(it)}" }.orEmpty()}",
                lead = { PlainItemIcon(goods.first().item, size = Sizes.IconL, description = null) },
                action = "Open ${amount(price)}".takeIf { why == null }, value = why.orEmpty(),
                onClick = if (why == null) ({ onPick { Avenue.open(it, lot, kind) } }) else null,
            )
        }
        return
    }
    Avenue.levelPrice(shop)?.let { price ->
        val ranked = state.rank >= Avenue.levelRank(shop)
        val ready = ranked && Avenue.affords(state, price - shop.worth)
        val next = shop.kind.goods[shop.level + 1]
        FactRow(
            "Level ${shop.level + 1}", "Adds ${next.label}. Shelves of ${Avenue.CAPACITY[shop.level]}",
            action = "Build ${amount(price)}".takeIf { ready }, value = if (ready) "" else if (ranked) needs(price - shop.worth) else "At rank ${Avenue.levelRank(shop)}",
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
        Text("Rush Hour is over", style = MaterialTheme.typography.titleMedium)
        Text("${books.sold} of ${books.shoppers} shoppers bought", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
    BookLine(if (books.doubled) "Rank points, doubled" else "Rank points", "+${books.points}")
    Text(
        Avenue.toNextRank(state)?.let { "$it to rank ${state.rank + 1}" } ?: "The top rank",
        style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
    )
    books.rank?.let { rank ->
        Text("The avenue is rank $rank now!", style = MaterialTheme.typography.bodyLarge, color = Pixel.Green)
        Avenue.unlocks(rank).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Green) }
    }
    BookLine("Sales", "+${amount(books.sales)}")
    if (books.stock > 0) BookLine("Stock bought", amount(-books.stock)) else if (books.stock < 0) BookLine("Stock sold back", "+${amount(-books.stock)}")
    if (books.pay != 0) BookLine("Keepers' share", amount(-books.pay))
    BookLine("This rush", if (books.net > 0) "+${amount(books.net)}" else amount(books.net), true)
    if (books.help > 0) BookLine("Help from the neighbours", "+${amount(books.help)}")
    PixelButton("Done", onNext, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
}

@Composable
private fun RegularSheet(state: AvenueState, regular: AvenueRegular, served: AvenueServed?, bagFull: Boolean, onGive: () -> Unit) {
    val card = state.card(regular)
    SheetHead("${regular.label}, a regular", "${card.stamps} of $AVENUE_CARD_STAMPS stamps")
    served?.let { done ->
        Text("Stamped. +${amount(done.pay)}", style = MaterialTheme.typography.bodyLarge, color = Pixel.Green)
        done.item?.let { Text("Card full! ${Items.name(it)} is in your Bag.", style = MaterialTheme.typography.bodyLarge, color = Pixel.Green) }
    }
    val good = Avenue.wished(card.wish)
    if (good == null) Soft("A new wish comes another day.") else {
        val held = Avenue.holder(state, good.item) != null
        FactRow(
            good.label, if (bagFull) "Make room in your Bag first" else if (held) "Pays ${amount(good.fair)}, less the keeper's share" else "None in stock",
            lead = { PlainItemIcon(good.item, size = Sizes.IconL, description = null) },
            action = "Give".takeIf { held && !bagFull },
            onClick = if (held && !bagFull) onGive else null,
        )
    }
    val prize = Items.name(Avenue.exclusive(state, regular))
    FactRow(
        "Full card", "A keepsake, and $prize for your Bag",
        lead = { PlainItemIcon(regular.keepsake, size = Sizes.IconL, description = null) },
        value = if (card.full > 0) "${Items.name(regular.keepsake)} ×${card.full}" else "",
    )
}

@Composable
private fun AwaySheet(state: AvenueState, away: AvenueAway, double: Boolean) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text("While you were away", style = MaterialTheme.typography.titleMedium)
        Text(
            "${if (away.hours > 0) "${away.hours} ${if (away.hours == 1) "hour" else "hours"}. " else ""}Your keepers kept selling.",
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
        )
    }
    BookLine("Sales, ${away.sold} ${if (away.sold == 1) "good" else "goods"}", "+${amount(away.sales)}")
    BookLine("Keepers' share", amount(-away.cut))
    BookLine("Added to your purse", amount(away.sales - away.cut), true)
    BookLine("Rank points", "+${away.points}")
    away.rank?.let { rank ->
        Text("The avenue is rank $rank now!", style = MaterialTheme.typography.bodyLarge, color = Pixel.Green)
        Avenue.unlocks(rank).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Green) }
    }
    val gone = away.ranOut.mapNotNull { state.shops[it.lot]?.goods?.getOrNull(it.good) }.distinct()
    if (gone.isNotEmpty()) {
        Row(
            Modifier.semantics(mergeDescendants = true) { contentDescription = "Ran out: ${gone.joinToString(", ") { it.label }}" },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Text("Ran out", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            gone.take(RAN_OUT_SHOWN).forEach { PlainItemIcon(it.item, size = Sizes.IconL, description = null) }
        }
    }
    if (double) Text("Double rank points this Rush Hour.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
}
