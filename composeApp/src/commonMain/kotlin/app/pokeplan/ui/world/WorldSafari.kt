package app.pokeplan.ui.world

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.pokeplan.core.pokemon.Items
import app.pokeplan.app.world.safariCamp
import app.pokeplan.app.world.safariEgg
import kotlinx.coroutines.delay
import app.pokeplan.world.SafariJob
import app.pokeplan.world.SafariIdle
import app.pokeplan.app.world.safariIdle
import app.pokeplan.app.world.safariNextDay
import app.pokeplan.app.world.safariSave
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.theme.onFill
import app.pokeplan.link.LinkRules
import kotlin.random.Random
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.rememberRunningSeconds
import app.pokeplan.ui.screens.LocalBuddy
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.Safari
import app.pokeplan.world.SafariBooks
import app.pokeplan.world.SafariDay
import app.pokeplan.world.SafariPark
import app.pokeplan.world.SafariPlace
import app.pokeplan.world.SafariResident
import app.pokeplan.world.SafariWish
import app.pokeplan.world.SafariWishKind
import app.pokeplan.world.SafariWorker
import kotlin.math.roundToInt

private const val TICK_MILLIS = 100
private const val SAVE_MILLIS = 10_000
private const val MONEY = "\u20BD"
private const val FAST = 2
private const val FRIEND_DAYS = 3

private enum class SafariStep { LOOK, MOVE, CHANGE }

@Composable
internal fun LegacySafariView(model: AppModel, onBack: () -> Unit) {
    var park by remember { mutableStateOf(model.data.world.safari) }
    var day by remember { mutableStateOf(model.data.world.safariDay) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var page by remember { mutableStateOf(0) }
    var step by remember { mutableStateOf(SafariStep.LOOK) }
    val still = model.stillMotion()
    val foreground = rememberInForeground()
    val open = day?.books == null && day != null
    val clock = rememberRunningSeconds(foreground && (open || !still))
    val scroll = rememberScrollState()
    var pace by remember { mutableStateOf(1) }
    val countedAt = remember { mutableFloatStateOf(0f) }
    val friend = remember(park.day, park.seed) { friendVisit(model, park) }
    val buddy = LocalBuddy.current?.let { it.shownForm.id to it.isShiny }
    var wall by remember { mutableStateOf(model.store.nowMillis) }
    var note by remember { mutableStateOf<String?>(null) }
    var sheet by remember { mutableStateOf<SafariSheet?>(null) }

    fun change(edit: (SafariPark) -> SafariPark) {
        model.store.safariCamp(edit)
        park = model.data.world.safari
    }
    fun idle(sound: Sfx?, edit: (SafariPark, Long) -> SafariPark) {
        model.store.safariIdle(edit)
        park = model.data.world.safari
        wall = model.store.nowMillis
        sound?.let { model.haptic(); model.tap(it) }
    }
    fun keep(now: SafariDay) {
        day = model.store.safariSave(now)
        park = model.data.world.safari
    }
    fun send(index: Int) {
        val now = day ?: return
        val next = Safari.send(now, index)
        if (next == now) return
        model.haptic()
        model.tap(Sfx.SELECT)
        keep(next)
    }

    GameSession(model, foreground, save = { day?.let(::keep) }, leave = { day?.let { model.store.safariSave(it) } }) {
        while (true) { idle(null) { p, _ -> p }; delay(AWAY_REFRESH) }
    }
    LaunchedEffect(day?.books?.egg) { if (day?.books?.egg != null) park.egg?.let { page = it.plot / Safari.PLOTS } }
    LaunchedEffect(Unit) {
        snapshotFlow { clock.value }.collect { seconds ->
            val now = day?.takeIf { it.books == null } ?: return@collect
            val passed = ((seconds - countedAt.floatValue) * 1000).toInt()
            if (passed < 0 || pace == 0) countedAt.floatValue = seconds
            val gone = passed * pace
            if (gone < TICK_MILLIS) return@collect
            countedAt.floatValue = seconds
            val next = Safari.tick(now, gone)
            if (next.troubles.count(next::waits) > now.troubles.count(now::waits)) { model.haptic(); model.tap(Sfx.CURSOR) }
            when {
                next.over -> { keep(next); model.tap(Sfx.MISSION_SUCCESS) }
                next.millis / SAVE_MILLIS != now.millis / SAVE_MILLIS -> keep(next)
                else -> day = next
            }
        }
    }

    val count = day?.takeIf { it.books == null }?.let { now -> "Helped ${now.troubles.count { it.sentAt != null }} of ${now.troubles.size}" }
        ?: "Guests ${day?.guests ?: Safari.guests(park)}"
    SectionScaffold("Safari Zone", "Day ${day?.day ?: park.day}   $count", onBack = onBack, color = Module.WORLD.look.header, trailing = { ParkPurse(park) }, scroll = false, region = true) {
        if (selected != null) UpTo { if (step == SafariStep.LOOK) selected = null else step = SafariStep.LOOK }
        Column(Modifier.fillMaxSize()) {
            val now = day
            if (now != null && open) DayBar(now.millis / Safari.OPEN_MILLIS.toFloat())
            if (park.stars >= Safari.ZONE_STARS[Safari.PLOTS / Safari.ZONE_PLOTS]) PixelChoice(
                (0 until Safari.PAGES).toList<Int?>(), page, { shown -> Safari.PAGE_NAMES[shown ?: 0] + waitingOn(day, shown ?: 0) },
                { shown -> page = shown ?: 0; model.tap(Sfx.CURSOR) }, Modifier.padding(horizontal = Spacing.S, vertical = Spacing.XS), key = Module.WORLD.look.accent,
            )
            val marked = selected ?: park.egg?.plot?.takeIf { now?.books?.egg != null }
            val shownPark = remember(park, page) { Safari.page(park, page) }
            val locks = (0 until Safari.PLOTS).filter { !Safari.isOpen(park, page * Safari.PLOTS + it) }.associateWith { Safari.zoneStars(page * Safari.PLOTS + it) }
            key(page) {
                SafariMap(
                    shownPark, now?.let { Safari.page(it, page) }, clock, { (day?.millis ?: 0) / 1000f + if (day?.books == null) (clock.value - countedAt.floatValue).coerceIn(0f, TICK_MILLIS / 1000f) * pace else 0f }, still, buddy, friend.takeIf { page == 0 }, marked?.takeIf { it / Safari.PLOTS == page }?.rem(Safari.PLOTS), step == SafariStep.MOVE, scroll,
                    Modifier.fillMaxWidth().weight(1f),
                    onPlot = { local ->
                        val plot = page * Safari.PLOTS + local
                        val from = selected
                        model.tap(Sfx.CURSOR)
                        if (step == SafariStep.MOVE && from != null) {
                            change { Safari.swap(it, from, plot) }
                            step = SafariStep.LOOK
                            selected = plot
                        } else {
                            selected = if (plot == from) null else plot
                            step = if (plot in park.plots) SafariStep.LOOK else SafariStep.CHANGE
                        }
                    },
                    onBuddy = { model.haptic(); model.tap(Sfx.SELECT) },
                    onTrouble = { if (pace > 0) send(it) },
                    gifts = if (page == 0) List(SafariIdle.gifts(park, wall)) { SafariIdle.giver(park, it) } else emptyList(),
                    onGift = {
                        val gift = SafariIdle.keepsake(park)
                        val from = Dex.species(SafariIdle.giver(park, 0)).name
                        val coins = SafariIdle.giftPays(park)
                        note = "$from left a ${gift.label}" + if (coins > 0) " and ${safariMoney(coins)}" else ""
                        idle(Sfx.ITEM_GET, SafariIdle::take)
                    },
                    locks = locks,
                    page = page,
                )
            }
            Box(Modifier.fillMaxWidth().height(Sizes.Frame).background(Module.WORLD.look.accent))
            val plot = selected
            when {
                now == null && plot != null && step == SafariStep.CHANGE -> SafariChoices(park, plot, Modifier.weight(CHOICES_SHARE), { selected = null; step = SafariStep.LOOK }) { edit ->
                    val before = park
                    change(edit)
                    model.tap(if (park.money < before.money) Sfx.ITEM_GET else Sfx.SELECT)
                    if (park.levels == before.levels) { step = SafariStep.LOOK; if (plot !in park.plots) selected = null }
                }
                now == null -> Column(Modifier.fillMaxWidth().padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    if (plot != null) HomeSheet(
                        park, plot, step == SafariStep.MOVE,
                        onMove = { step = if (step == SafariStep.MOVE) SafariStep.LOOK else SafariStep.MOVE },
                        onChange = { step = SafariStep.CHANGE },
                        onEgg = { model.store.safariEgg(); park = model.data.world.safari; selected = null },
                        onGrow = { park.plots[plot]?.resident?.let { r -> change { Safari.grow(it, r) }; model.haptic(); model.tap(Sfx.ITEM_GET) } },
                        onRides = { park.plots[plot]?.resident?.let { r -> change { Safari.addRides(it, r) }; model.haptic(); model.tap(Sfx.ITEM_GET) } },
                    )
                    if (plot == null) {
                        Safari.event(park)?.let { Text(it.line, style = MaterialTheme.typography.bodyLarge) }
                        WishLine(park)
                        PerfectLine(park)
                        if (park.lastNet > 0) SafariAway(park, wall, note, { note = null; idle(Sfx.ITEM_GET, SafariIdle::collect) }, { sheet = it; model.tap(Sfx.CURSOR) })
                        PixelButton("Open the gates", {
                            selected = null
                            countedAt.floatValue = clock.value
                            pace = 1
                            keep(Safari.open(park, model.store.nowMillis))
                        }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, enabled = Safari.canOpen(park), main = true)
                    }
                }
                now?.books != null -> Books(now, now.books!!, park, Modifier.weight(CHOICES_SHARE, fill = false)) {
                    model.store.safariNextDay()
                    day = null
                    model.tap(Sfx.SELECT)
                }
                now != null -> Column(Modifier.fillMaxWidth().padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        SafariWorker.entries.filter { it != SafariWorker.PIDGEY || now.troubles.any { t -> t.job == SafariJob.ORDER } }.forEach { worker ->
                            val next = Safari.next(now, worker)
                            WorkerKey(Safari.species(park, worker), worker.job, now.busy(worker), next >= 0 && pace > 0, still, Modifier.weight(1f)) { send(next) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        PixelButton(if (pace == 0) "Go on" else "Pause", { pace = if (pace == 0) 1 else 0; model.tap(Sfx.CURSOR) }, Modifier.weight(1f), color = Pixel.InkSoft, compact = true)
                        PixelButton(if (pace == FAST) "Normal speed" else "Double speed", { pace = if (pace == FAST) 1 else FAST; model.tap(Sfx.CURSOR) }, Modifier.weight(1f), color = Pixel.InkSoft, compact = true)
                    }
                }
            }
        }
    }
    when (sheet) {
        SafariSheet.COURIERS -> CourierSheet(
            park, wall, note, { sheet = null },
            send = { courier, hours -> note = null; idle(Sfx.SELECT) { p, at -> SafariIdle.send(p, courier, hours, at) } },
            welcome = { courier ->
                val before = Dex.species(SafariIdle.species(park, courier)).name
                val card = SafariIdle.postcard(park, courier)
                val coins = SafariIdle.reward(park, courier)
                idle(Sfx.ITEM_GET) { p, at -> SafariIdle.receive(p, courier, at) }
                val after = Dex.species(SafariIdle.species(park, courier)).name
                note = if (after != before) "$before grew into $after!" else "$before brought a ${card.label}" + if (coins > 0) " and ${safariMoney(coins)}" else ""
            },
        )
        SafariSheet.ALBUM -> AlbumSheet(park) { sheet = null }
        SafariSheet.GUIDE -> GuideSheet(park) { sheet = null }
        null -> Unit
    }
}

private const val AWAY_REFRESH = 30_000L
private const val PERFECT_FROM = 3
private const val CHOICES_SHARE = 1.4f

private fun waitingOn(day: SafariDay?, page: Int): String {
    val now = day?.takeIf { it.books == null } ?: return ""
    val count = now.troubles.count { it.plot / Safari.PLOTS == page && now.waits(it) }
    return if (count > 0) " $count" else ""
}

@Composable
private fun PerfectLine(park: SafariPark) {
    if (park.mew || park.stars < PERFECT_FROM) return
    val unhappy = Safari.unhappy(park)
    Text(
        "Perfect: ${park.stars}/${Safari.STAR_FAME.size} stars, ${Safari.working(park)}/${Safari.PERFECT_RESIDENTS} working, ${Safari.nicest(park)}/${SafariPlace.homes.size} homes" + if (unhappy > 0) ", $unhappy unhappy" else "",
        style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
    )
}

private fun name(resident: SafariResident): String = Dex.species(resident.species).name

private fun name(park: SafariPark, resident: SafariResident): String = Dex.species(Safari.species(park, resident)).name

internal fun friendVisit(model: AppModel, park: SafariPark): SafariGuestFriend? {
    val random = Random(park.seed * 211 + park.day)
    if (!model.link.safariOn || random.nextInt(FRIEND_DAYS) != 0) return null
    val person = model.linkData.people.filter { !it.isMe && !it.archived && model.link.safariPool(it.id).isNotEmpty() }.randomOrNull(random) ?: return null
    return SafariGuestFriend(model.link.safariPool(person.id).first().speciesId, LinkRules.displayName(person))
}

private fun the(place: SafariPlace): String = "the ${place.label.lowercase()}"

private fun words(wish: SafariWish): String = when (wish.kind) {
    SafariWishKind.MEET -> "Wish: meet ${wish.resident?.let(::name)}"
    SafariWishKind.NEAR -> "Wish: ${wish.place?.let(::the)} near ${wish.near?.let(::the)}"
    SafariWishKind.HAPPY -> if (wish.count == 1) "Wish: a happy home" else "Wish: ${wish.count} happy homes"
}

private fun feeling(park: SafariPark, plot: Int, resident: SafariResident): String = when {
    Safari.hasFoe(park, plot) -> "Noisy neighbour: ${the(resident.foe)}"
    !Safari.hasFriend(park, plot) -> "Misses ${name(resident.friend)} next door"
    park.level(resident.home) == 0 -> "Would enjoy a nicer home"
    else -> "Loves working here"
}

internal fun safariMoney(value: Int): String {
    val digits = kotlin.math.abs(value).toString().reversed().chunked(3).joinToString(",").reversed()
    return if (value < 0) "-$MONEY$digits" else "$MONEY$digits"
}

@Composable
internal fun ParkPurse(park: SafariPark) {
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Purse(safariMoney(park.money), "park money")
        StarRow(park.stars, "${park.stars} of ${Safari.STAR_FAME.size} park stars", Pixel.Yellow, Color.White)
    }
}

@Composable
private fun StarRow(stars: Int, spoken: String, on: Color, off: Color, of: Int = Safari.STAR_FAME.size) {
    Row(Modifier.semantics(mergeDescendants = true) { contentDescription = spoken }) {
        repeat(of) { i -> SafariStar(if (i < stars) on else off, Spacing.L, Modifier.padding(Spacing.Tight).alpha(if (i < stars) 1f else FAINT)) }
    }
}

private const val FAINT = 0.35f

@Composable
private fun WishLine(park: SafariPark) {
    val met = Safari.met(park)
    Row(Modifier.semantics(mergeDescendants = true) { if (met) contentDescription = words(park.wish) + ", ready" }, horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        Text("${words(park.wish)}, ${safariMoney(Safari.wishPays(park))}", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        if (met) Glyph("check", Pixel.Green, size = Sizes.IconS)
    }
}

@Composable
private fun MoodBar(mood: Int) {
    Row(Modifier.semantics { contentDescription = "Mood $mood of ${Safari.MOOD_MOST}" }, horizontalArrangement = Arrangement.spacedBy(Spacing.Tight)) {
        repeat(Safari.MOOD_MOST) { i -> Box(Modifier.size(Spacing.L, Spacing.S).background(if (i >= mood) Pixel.Border else if (mood >= Safari.HAPPY) Pixel.Green else Pixel.Warning)) }
    }
}

@Composable
private fun ResidentFace(park: SafariPark, resident: SafariResident) =
    Portrait(Dex.defaultForm(Safari.species(park, resident)).id, resident in park.shiny, "", size = pagePortraitSize())

@Composable
private fun HomeSheet(park: SafariPark, plot: Int, moving: Boolean, onMove: () -> Unit, onChange: () -> Unit, onEgg: () -> Unit, onGrow: () -> Unit, onRides: () -> Unit) {
    val here = park.plots[plot] ?: return
    val resident = here.resident
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
        if (resident != null) {
            ResidentFace(park, resident)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    Text(name(park, resident), style = MaterialTheme.typography.titleMedium)
                    if (resident in park.shiny) SafariStar(Pixel.Gold, Spacing.L, Modifier.semantics { contentDescription = "Shiny" })
                    MoodBar(Safari.mood(park, plot))
                }
                Text("Likes ${name(resident.friend)}, avoids ${the(resident.foe)}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                Text(feeling(park, plot, resident), style = MaterialTheme.typography.bodyMedium, color = if (Safari.hasFoe(park, plot)) Pixel.Warning else if (Safari.mood(park, plot) == Safari.MOOD_MOST) Pixel.Green else Pixel.InkSoft)
                if (resident.grows != null && resident !in park.grown && !Safari.canGrow(park, resident)) Text("${park.happyDays[resident] ?: 0}/${Safari.GROW_DAYS} happy days to grow up", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        } else Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            Text(here.place.label, style = MaterialTheme.typography.titleMedium)
            Text(if (here.place == SafariPlace.STALL) "Chansey serves lunch here" else "Brings 2 more guests a day", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
    if (moving) Text("Tap the new spot", style = MaterialTheme.typography.bodyLarge)
    if (park.egg?.plot == plot && !moving) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        ItemIcon("mystery-egg", size = Sizes.IconL, description = null)
        PixelButton("Take the egg home", onEgg, Modifier.weight(1f), color = Pixel.Green)
    }
    if (resident != null && !moving && Safari.canGrow(park, resident)) PixelButton("Let ${name(park, resident)} grow up", onGrow, Modifier.fillMaxWidth(), color = Pixel.Green)
    if (resident != null && !moving && resident in Safari.RIDERS) when {
        resident in park.rides -> Text("Gives rides to guests while happy", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        park.stars < Safari.RIDE_STARS -> Text("Rides at ${Safari.RIDE_STARS} stars", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        else -> PixelButton("Offer rides ${safariMoney(Safari.RIDE_PRICE)}", onRides, Modifier.fillMaxWidth(), color = Pixel.InkSoft, enabled = Safari.canAddRides(park, resident))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelButton(if (moving) "Stay here" else "Move", onMove, Modifier.weight(1f), color = Pixel.InkSoft)
        if (!moving) PixelButton("Change", onChange, Modifier.weight(1f), color = Pixel.InkSoft)
    }
}

@Composable
internal fun SafariChoices(park: SafariPark, plot: Int, modifier: Modifier, onClose: () -> Unit, onPick: ((SafariPark) -> SafariPark) -> Unit) {
    val here = park.plots[plot]
    fun price(cost: Int, stars: Int): String = if (park.stars < stars) "At $stars ${if (stars == 1) "star" else "stars"}" else "$cost"
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.L, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            Text("Choose a resident", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            PixelButton("Close", onClose, color = Pixel.InkSoft, compact = true)
        }
        here?.place?.let { place ->
            Safari.levelPrice(park, place)?.let { cost ->
                val ready = park.money >= cost && park.stars >= Safari.levelStars(park, place)
                FactRow("Nicer ${place.label.lowercase()}", "Lifts the mood there", action = "Improve $cost".takeIf { ready }, value = if (ready) "" else price(cost, Safari.levelStars(park, place)), onClick = if (ready) ({ onPick { Safari.improve(it, place) } }) else null)
            }
        }
        val team = park.team.filter { it != here?.resident }
        val owned = park.team.map { it.line }.toSet()
        val (unlocked, locked) = SafariResident.invitations.filterNot { it in owned }.partition { park.stars >= it.stars }
        val (readyNow, saving) = unlocked.partition { park.money >= it.price }
        val (placed, free) = team.partition { resident -> park.plots.values.any { it.resident == resident } }
        @Composable
        fun Member(resident: SafariResident, value: String) =
            FactRow(name(park, resident), likes(resident), lead = { ResidentFace(park, resident) }, value = value, below = { MoodBar(Safari.moodAt(park, resident, plot)) }, onClick = { onPick { Safari.settleIn(it, resident, plot) } })
        if (free.isNotEmpty()) WorldHead("Owned, ready to settle")
        free.forEach { Member(it, "Settle in") }
        if (placed.isNotEmpty()) WorldHead("Owned, in another habitat")
        placed.forEach { Member(it, "Move here") }
        if (here != null) PixelButton("Leave it free", { onPick { Safari.clear(it, plot) } }, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
        WorldHead("Attractions")
        SafariPlace.entries.filter { !it.home && it != here?.place }.forEach { place ->
            val have = park.built[place] ?: 0
            if (have > 0) FactRow(place.label, value = if (park.plots.values.count { it.place == place } < have) "Settle in" else "Move here", onClick = { onPick { Safari.setUp(it, place, plot) } })
            Safari.placePrice(park, place)?.let { cost ->
                val ready = park.money >= cost && park.stars >= place.stars
                FactRow(if (have > 0) "Another ${place.label.lowercase()}" else place.label, if (place == SafariPlace.STALL) "Guests buy lunch" else "Draws more guests", action = "Build $cost".takeIf { ready }, value = if (ready) "" else price(cost, place.stars), onClick = if (ready) ({ onPick { Safari.build(it, place, plot) } }) else null)
            }
        }
        @Composable
        fun Invitations(title: String, residents: List<SafariResident>, ready: Boolean = false) {
            if (residents.isEmpty()) return
            WorldHead(title)
            residents.forEach { resident ->
                val cost = safariMoney(resident.price)
                FactRow(name(resident), "${resident.home.label}, likes ${name(resident.friend)}",
                    lead = { ResidentFace(park, resident) }, below = { MoodBar(Safari.moodAt(park, resident, plot)) },
                    action = "Invite $cost".takeIf { ready }, value = if (ready) "" else cost,
                    onClick = if (ready) ({ onPick { Safari.invite(it, resident, plot) } }) else null)
            }
        }
        Invitations("Invite now", readyNow, true)
        Invitations("Save up", saving)
        locked.groupBy { it.stars }.forEach { (stars, residents) ->
            Invitations("Unlock at $stars ${if (stars == 1) "star" else "stars"}", residents)
        }
    }
}

private fun likes(resident: SafariResident): String = "Likes ${name(resident.friend)}"

@Composable
private fun WorkerKey(species: Int, job: String, busy: Boolean, needed: Boolean, still: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val state = if (busy) "Busy" else job
    Column(
        modifier.semantics(mergeDescendants = true) { contentDescription = "${Dex.species(species).name}, $state" }
            .border(Sizes.Line, if (needed && !busy) Module.WORLD.look.accent else Pixel.Border).background(if (needed && !busy) Module.WORLD.look.accent else Pixel.Panel)
            .clickable(enabled = needed && !busy, role = Role.Button, onClick = onClick).padding(Spacing.S),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        AnimatedSprite(Dex.defaultForm(species).id, false, "", Modifier.alpha(if (busy) FAINT + FAINT else 1f), size = Sizes.SpriteM, animate = !still, fixedScale = (LocalDensity.current.density * 2).roundToInt())
        Text(state, style = MaterialTheme.typography.bodyMedium, color = if (busy) Pixel.InkSoft else if (needed) onFill(Module.WORLD.look.accent) else Pixel.Ink)
    }
}

@Composable
private fun Books(day: SafariDay, books: SafariBooks, park: SafariPark, modifier: Modifier, onNext: () -> Unit) {
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("The gates are closed", style = MaterialTheme.typography.titleMedium)
                Text("${day.guests} guests, helped ${books.helped} of ${books.troubles}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            StarRow(books.rating, "Day rating ${books.rating} of ${Safari.RATING_MOST}", Pixel.Gold, Pixel.InkSoft, Safari.RATING_MOST)
        }
        books.egg?.let { resident ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                ItemIcon("mystery-egg", size = Sizes.IconL, description = null)
                Text("${name(resident)} left you an egg!", style = MaterialTheme.typography.bodyLarge, color = Pixel.Green)
            }
        }
        books.prize?.let { item ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                ItemIcon(item, size = Sizes.IconL, description = null)
                Text("Three stars: ${Items.name(item)} for your Bag!", style = MaterialTheme.typography.bodyLarge, color = Pixel.Green)
            }
        }
        day.books?.evolved?.forEach { worker ->
            val stage = Safari.stage(park, worker)
            val now = Dex.species(worker.stages[stage]).name
            Text(if (worker.stages[stage] != worker.stages[stage - 1]) "${Dex.species(worker.stages[stage - 1]).name} grew into $now!" else "$now works faster now!", style = MaterialTheme.typography.bodyLarge, color = Pixel.Green)
        }
        if (books.mew) Text("${Dex.species(Safari.MEW_SPECIES).name} joined your PC!", style = MaterialTheme.typography.bodyLarge, color = Pixel.Green)
        books.star?.let { Text("The park has $it ${if (it == 1) "star" else "stars"} now!", style = MaterialTheme.typography.bodyLarge, color = Pixel.Green) }
        listOf("Tickets" to books.tickets, "Food stall" to books.stalls, "Rides" to books.rides, "Shiny resident" to books.shiny, "Wish granted" to books.wish, "Meals and pay" to -books.pay, "Upkeep" to -books.upkeep)
            .filter { it.second != 0 }.forEach { (label, amount) -> BookLine(label, if (amount > 0) "+$amount" else "$amount") }
        BookLine("Today", if (books.net > 0) "+${safariMoney(books.net)}" else "${books.net}", true)
        if (books.rating < Safari.RATING_MOST) Text("Tip: help more, keep homes happy", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        PixelButton("Plan day ${park.day}", onNext, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
    }
}
