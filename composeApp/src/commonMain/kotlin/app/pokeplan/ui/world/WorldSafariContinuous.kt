package app.pokeplan.ui.world

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.pokeplan.app.world.safariAdvance
import app.pokeplan.app.world.safariCamp
import app.pokeplan.app.world.safariCare
import app.pokeplan.app.world.safariConvert
import app.pokeplan.app.world.safariDismissPrizes
import app.pokeplan.app.world.safariDismissReport
import app.pokeplan.app.world.safariEgg
import app.pokeplan.app.world.safariGates
import app.pokeplan.app.world.safariGrant
import app.pokeplan.app.world.safariIdle
import app.pokeplan.app.world.safariSettleAway
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.Items
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.rememberRunningSeconds
import app.pokeplan.ui.screens.LocalBuddy
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.Safari
import app.pokeplan.world.SafariComforts
import app.pokeplan.world.SafariContinuous
import app.pokeplan.world.SafariIdle
import app.pokeplan.world.SafariLive
import app.pokeplan.world.SafariPark
import app.pokeplan.world.SafariProgress
import app.pokeplan.world.SafariWish
import app.pokeplan.world.SafariWishKind
import kotlinx.coroutines.delay

private const val MINUTE = 60_000L
private const val FLUSH_MILLIS = 10_000L

@Composable
internal fun SafariView(model: AppModel, onBack: () -> Unit) {
    var converted by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) { converted = model.store.safariConvert() }
    when (converted) {
        null -> Unit
        false -> SectionScaffold("Safari Zone", null, onBack = onBack, color = Module.WORLD.look.header) {
            Text("Your saved park could not be converted.")
        }
        true -> ContinuousSafari(model, onBack)
    }
}

@Composable
private fun ContinuousSafari(model: AppModel, onBack: () -> Unit) {
    val world = model.data.world
    val park = world.safari
    val families = world.safariFamilies ?: return
    val live = world.safariLive ?: return
    val foreground = rememberInForeground()
    val still = model.stillMotion()
    val clock = rememberRunningSeconds(foreground)
    val counted = remember { mutableFloatStateOf(clock.value) }
    val scroll = rememberScrollState()
    var page by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var changing by remember { mutableStateOf(false) }
    var moving by remember { mutableStateOf(false) }
    var wall by remember { mutableLongStateOf(model.store.nowMillis) }
    var sheet by remember { mutableStateOf<SafariSheet?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    val buddy = LocalBuddy.current?.let { it.shownForm.id to it.isShiny }
    val friend = remember(park.seed, park.day) { friendVisit(model, park) }

    fun flush() {
        val elapsed = ((clock.value - counted.floatValue) * 1000).toLong()
        if (elapsed > 0) model.store.safariAdvance(elapsed, active = true)
        counted.floatValue = clock.value
    }
    fun act(action: () -> Unit) { flush(); action() }
    fun idle(change: (SafariPark, Long) -> SafariPark) {
        act { model.store.safariIdle(change) }
        wall = model.store.nowMillis
    }
    fun leavePlot() {
        selected = null
        changing = false
        moving = false
    }

    GameSession(model, foreground, save = ::flush, leave = ::flush, awake = {
        model.store.safariSettleAway()
        while (true) {
            idle { current, _ -> current }
            delay(MINUTE)
        }
    })
    LaunchedEffect(clock) {
        snapshotFlow { clock.value }.collect { seconds ->
            val current = model.store.data.world.safariLive ?: return@collect
            val elapsed = ((seconds - counted.floatValue) * 1000).toLong()
            if (elapsed >= FLUSH_MILLIS || current.open && elapsed >= SafariContinuous.interval(model.store.data.world.safari, model.store.data.world.safariFamilies.orEmpty(), true) - current.arrivalMillis) flush()
        }
    }

    SectionScaffold(
        "Safari Zone", if (live.open) "Gates open" else "Gates closed",
        onBack = onBack, color = Module.WORLD.look.header, trailing = { ParkPurse(park) }, scroll = false,
    ) {
        Column(Modifier.fillMaxSize()) {
            WishStrip(SafariProgress(park, families, live)) { act { model.store.safariGrant() } }
            if (park.stars >= Safari.ZONE_STARS[Safari.PLOTS / Safari.ZONE_PLOTS]) PixelChoice(
                (0 until Safari.PAGES).toList<Int?>(), page, { Safari.PAGE_NAMES[it ?: 0] },
                { page = it ?: 0 }, Modifier.padding(Spacing.S), key = Module.WORLD.look.accent,
            )
            val shown = remember(park, page) { Safari.page(park, page) }
            val locks = (0 until Safari.PLOTS).filter { !Safari.isOpen(park, page * Safari.PLOTS + it) }
                .associateWith { Safari.zoneStars(page * Safari.PLOTS + it) }
            SafariMap(
                shown, families.filterKeys { it / Safari.PLOTS == page }.mapKeys { it.key % Safari.PLOTS }, clock, still, buddy, friend.takeIf { page == 0 },
                selected?.takeIf { moving && it / Safari.PLOTS == page }?.rem(Safari.PLOTS), moving, scroll, Modifier.fillMaxWidth().weight(1f),
                onPlot = { local ->
                    val plot = page * Safari.PLOTS + local
                    val from = selected
                    val ask = live.ask?.takeIf { it.left != null && park.plots[plot]?.resident == it.resident }
                    if (moving && from != null) {
                        act { model.store.safariCamp { Safari.swap(it, from, plot) } }
                        leavePlot()
                    } else if (ask != null) {
                        model.haptic()
                        act { model.store.safariCare(SafariComforts::help) }
                    } else {
                        selected = plot
                        changing = park.plots[plot] == null
                    }
                },
                onBuddy = { model.haptic() },
                gifts = if (page == 0) List(SafariIdle.gifts(park, wall)) { SafariIdle.giver(park, it) } else emptyList(),
                onGift = {
                    val gift = "${Dex.species(SafariIdle.giver(park, 0)).name} left a ${SafariIdle.keepsake(park).label}"
                    idle { current, now -> SafariIdle.take(current, now) }
                    gift
                },
                locks = locks, page = page, pages = Safari.homes(park).map { it / Safari.PLOTS }.distinct(), open = live.open, guests = live.guests, ask = live.ask,
            )
            Column(Modifier.fillMaxWidth().padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                if (moving) {
                    Text("Tap its new place.", style = MaterialTheme.typography.bodyLarge)
                    PixelButton("Cancel", ::leavePlot, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
                } else {
                    ParkNews(park, live, { act { model.store.safariDismissPrizes() } }) { act { model.store.safariEgg() } }
                    live.ask?.let { ask ->
                        AskBox(park, ask, { act { model.store.safariCare(SafariComforts::send) } }) {
                            act { model.store.safariCare(SafariComforts::join) }
                            park.plots.entries.firstOrNull { it.value.resident == ask.resident }?.let { page = it.key / Safari.PLOTS }
                        }
                    }
                    ParkGoals(park, SafariContinuous.incomePerMinute(park, families, live))
                    val back = SafariIdle.parcelWaits(park, wall)
                    GameFoot(if (back) "Parcel!" else "More", { sheet = if (back) SafariSheet.COURIERS else SafariSheet.MORE }) { modifier ->
                        PixelButton(
                            if (live.open) "Close the gates" else if (families.isEmpty()) "Add a resident to open" else "Open the gates", { act { model.store.safariGates(!live.open) } },
                            modifier, color = if (live.open) Pixel.InkSoft else Module.WORLD.look.accent, enabled = live.open || families.isNotEmpty(), main = !live.open,
                        )
                    }
                }
            }
        }
    }
    val plot = selected
    val report = live.lastReport
    val close = { sheet = null }
    if (plot != null && !moving) {
        if (changing) NavSheet("Choose a resident", ::leavePlot) {
            SafariChoices(park, plot) { edit -> act { model.store.safariCamp(edit) }; leavePlot() }
        } else HomeSheet(model, plot, ::flush, onMove = { moving = true }, onChange = { changing = true }, onClose = ::leavePlot)
    } else if (sheet == null && !moving && report != null && (report.earned > 0 || report.births > 0 || report.caught.isNotEmpty())) {
        ReportSheet(report) { act { model.store.safariDismissReport() } }
    } else when (sheet) {
        SafariSheet.MORE -> MoreSheet(park, families, live, wall, { sheet = it }, close)
        SafariSheet.INCOME -> IncomeSheet(park, families, live, close)
        SafariSheet.PASS -> PassSheet(model, ::flush, close)
        SafariSheet.STAFF -> StaffSheet(park, close)
        SafariSheet.MEW -> MewSheet(park, close)
        SafariSheet.COURIERS -> CourierSheet(park, wall, note, { note = null; sheet = null },
            send = { courier, hours -> note = null; idle { current, now -> SafariIdle.send(current, courier, hours, now) } },
            welcome = { courier ->
                val card = SafariIdle.postcard(park, courier)
                idle { current, now -> SafariIdle.receive(current, courier, now) }
                note = "A courier brought a ${card.label}"
            },
        )
        SafariSheet.ALBUM -> AlbumSheet(park, close)
        SafariSheet.GUIDE -> GuideSheet(park, close)
        null -> Unit
    }
}

private fun wishText(wish: SafariWish): String = when (wish.kind) {
    SafariWishKind.MEET -> "meet ${Dex.species(wish.resident?.species ?: Safari.MEW_SPECIES).name}"
    SafariWishKind.NEAR -> "${wish.place?.let(::safariNear).orEmpty()} beside ${wish.near?.let(::safariNear).orEmpty()}"
    SafariWishKind.HAPPY -> if (wish.count == 1) "1 happy home" else "${wish.count} happy homes"
}

@Composable
private fun WishStrip(progress: SafariProgress, onGrant: () -> Unit) {
    val waits = SafariContinuous.wishWaits(progress)
    val wait = (SafariContinuous.CLOCK_MILLIS - progress.live.clockMillis + MINUTE - 1) / MINUTE
    Row(
        Modifier.fillMaxWidth().background(Pixel.Panel).padding(horizontal = Spacing.L, vertical = Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text(if (waits) "Wish: ${wishText(progress.park.wish)}" else "Next wish in $wait min", style = MaterialTheme.typography.bodyLarge)
            if (waits) Text("Pays ${safariMoney(Safari.wishPays(progress.park))} and 1 star point", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
        if (waits) PixelButton("Grant", onGrant, color = Pixel.Green, main = true, enabled = Safari.met(progress.park))
    }
}

@Composable
private fun ParkNews(park: SafariPark, live: SafariLive, onPrizes: () -> Unit, onEgg: () -> Unit) {
    val prize = live.lastPrize?.let { Items.name(it) }
    if (live.lastMew || prize != null) FactRow(
        if (live.lastMew) "Mew joined you!" else "Park prize: $prize", if (prize != null) "${if (live.lastMew) "$prize and " else ""}3 Sweet Berries, in your Bag" else "",
        action = "OK", onClick = onPrizes,
    )
    park.egg?.let { egg -> FactRow("An egg from ${Dex.species(egg.resident.species).name}", action = "Take", onClick = onEgg) }
    Safari.event(park)?.let { Text(it.line, style = MaterialTheme.typography.bodyMedium, color = Pixel.Green) }
}

@Composable
private fun ParkGoals(park: SafariPark, income: Int) {
    val homes = Safari.homes(park).size
    BookLine("${safariMoney(income)} a minute", "Happy homes ${homes - Safari.unhappy(park)} of $homes")
    val next = Safari.STAR_FAME.firstOrNull { it > park.fame }
    if (next != null) SafariGauge("Next star", "${park.fame} of $next", park.fame / next.toFloat())
    else if (!park.mew) SafariGauge("Mew", "${happyKinds(park)} of ${Safari.PERFECT_RESIDENTS}", happyKinds(park) / Safari.PERFECT_RESIDENTS.toFloat())
}
