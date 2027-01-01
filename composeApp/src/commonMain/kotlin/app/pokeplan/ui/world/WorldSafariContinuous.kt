package app.pokeplan.ui.world

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.pokeplan.app.world.safariAdvance
import app.pokeplan.app.world.safariCamp
import app.pokeplan.app.world.safariConvert
import app.pokeplan.app.world.safariDesignate
import app.pokeplan.app.world.safariDismissReport
import app.pokeplan.app.world.safariEgg
import app.pokeplan.app.world.safariEvolve
import app.pokeplan.app.world.safariGates
import app.pokeplan.app.world.safariIdle
import app.pokeplan.app.world.safariPass
import app.pokeplan.app.world.safariSettleAway
import app.pokeplan.app.world.safariTend
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.rememberRunningSeconds
import app.pokeplan.ui.screens.LocalBuddy
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.Safari
import app.pokeplan.world.SafariCare
import app.pokeplan.world.SafariContinuous
import app.pokeplan.world.SafariCourier
import app.pokeplan.world.SafariFamilies
import app.pokeplan.world.SafariIdle
import app.pokeplan.world.SafariPass
import kotlinx.coroutines.delay

@Composable
internal fun SafariView(model: AppModel, onBack: () -> Unit) {
    var converted by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) {
        val ok = model.store.safariConvert()
        if (ok) model.store.safariSettleAway()
        converted = ok
    }
    when (converted) {
        null -> Unit
        false -> SectionScaffold("Safari Zone", null, onBack = onBack, color = Module.WORLD.look.header, region = true) {
            Text("Your saved park could not be converted.")
        }
        true -> ContinuousSafari(model, onBack)
    }
}

private fun awayTime(millis: Long): String {
    val minutes = millis / 60_000
    return if (minutes >= 60) "${minutes / 60} h ${minutes % 60} min" else "$minutes min"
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
    val roster = SafariFamilies.roster(selected?.let { families[it] })
    var pendingOffer by remember(selected, roster) { mutableStateOf<Int?>(null) }
    var wall by remember { mutableStateOf(model.store.nowMillis) }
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
    fun actOnFamily(plot: Int, expected: app.pokeplan.world.SafariFamily, action: () -> Unit) {
        flush()
        val current = model.store.data.world.safariFamilies?.get(plot)
        val before = SafariFamilies.roster(expected)
        val after = SafariFamilies.roster(current)
        if (before != after) { note = "The family changed. Please choose again."; return }
        note = null
        action()
    }
    fun idle(change: (app.pokeplan.world.SafariPark, Long) -> app.pokeplan.world.SafariPark) {
        act { model.store.safariIdle(change) }
        wall = model.store.nowMillis
    }
    fun closePanel() {
        selected = null
        changing = false
        moving = false
        pendingOffer = null
        note = null
    }

    GameSession(model, foreground, save = ::flush, leave = ::flush, awake = {
        while (true) {
            idle { current, _ -> current }
            delay(60_000)
        }
    })
    LaunchedEffect(clock) {
        snapshotFlow { clock.value }.collect { if (it - counted.floatValue >= 10f) flush() }
    }

    SectionScaffold(
        "Safari Zone", if (live.open) "Gates open, ${live.guests} guests" else "Gates closed",
        onBack = onBack, color = Module.WORLD.look.header, trailing = { ParkPurse(park) }, scroll = false, region = true,
    ) {
        Column(Modifier.fillMaxSize()) {
            if (park.stars >= Safari.ZONE_STARS[Safari.PLOTS / Safari.ZONE_PLOTS]) PixelChoice(
                (0 until Safari.PAGES).toList<Int?>(), page, { Safari.PAGE_NAMES[it ?: 0] },
                { page = it ?: 0; closePanel() }, Modifier.padding(Spacing.S), key = Module.WORLD.look.accent,
            )
            val shown = remember(park, page) { Safari.page(park, page) }
            val locks = (0 until Safari.PLOTS).filter { !Safari.isOpen(park, page * Safari.PLOTS + it) }
                .associateWith { Safari.zoneStars(page * Safari.PLOTS + it) }
            SafariMap(
                shown, null, clock, { clock.value }, still, buddy, friend.takeIf { page == 0 },
                selected?.takeIf { it / Safari.PLOTS == page }?.rem(Safari.PLOTS), moving, scroll,
                Modifier.fillMaxWidth().weight(1f),
                onPlot = { local ->
                    val plot = page * Safari.PLOTS + local
                    val from = selected
                    if (moving && from != null) {
                        act { model.store.safariCamp { Safari.swap(it, from, plot) } }
                        moving = false
                        selected = plot
                        pendingOffer = null
                    } else {
                        selected = if (plot == from) null else plot
                        changing = false
                        pendingOffer = null
                    }
                },
                onBuddy = { model.haptic() }, onTrouble = {}, locks = locks, main = page == 0,
                families = families.filterKeys { it / Safari.PLOTS == page }.mapKeys { it.key % Safari.PLOTS },
                liveGuests = if (live.open) live.guests.coerceAtMost(3).toInt() else 0,
            )
            val plot = selected
            if (changing && plot != null) {
                SafariChoices(park, plot, Modifier.weight(1f), { changing = false }) { edit ->
                    act { model.store.safariCamp(edit) }
                    changing = false
                    pendingOffer = null
                    note = null
                }
            } else {
                Column(
                    Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    if (plot == null) {
                        live.lastReport?.let { report ->
                            WorldHead("Park report")
                            Text("${awayTime(report.millis)}, ${report.guests} guests", style = MaterialTheme.typography.bodyMedium)
                            Text("Earnings ${safariMoney(report.earned)}", style = MaterialTheme.typography.bodyLarge, color = Pixel.Green)
                            if (report.passGuests > 0) Text("Safari Pass sales ${report.passGuests}", style = MaterialTheme.typography.bodyMedium)
                            if (report.births > 0) Text("New residents ${report.births}", style = MaterialTheme.typography.bodyMedium)
                            if (report.caught.isNotEmpty()) Text("Caught ${report.caught.joinToString { Dex.species(it).name }}", style = MaterialTheme.typography.bodyMedium)
                            if (report.discoveries.isNotEmpty()) Text("New sightings ${report.discoveries.size}", style = MaterialTheme.typography.bodyMedium)
                            if (report.capped) Text("Away time cap reached.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                            PixelButton("Hide report", { act { model.store.safariDismissReport() } }, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
                        }
                        val nextFame = Safari.STAR_FAME.firstOrNull { it > park.fame }
                        Text(if (nextFame != null) "Reputation ${park.fame} / $nextFame" else "All stars reached.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        Text("Standard entry ${Safari.ticket(park)}", style = MaterialTheme.typography.bodyMedium)
                        Text("Safari Pass ${SafariPass.price(park, families)}", style = MaterialTheme.typography.bodyMedium)
                        Text("Pass demand ${SafariPass.demandPercent(park, families)}%, offered ${SafariPass.offered(families)}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        Text("Offers and stars raise the price and demand. Photo spots and lookouts raise demand.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        Text(if (live.safariPass) "Pass guests may catch offered residents." else "Safari Pass is optional.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        PixelButton(if (live.safariPass) "Turn Safari Pass off" else "Sell Safari Pass", { act { model.store.safariPass(!live.safariPass) } }, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
                        if (SafariPass.offered(families) == 0 && live.safariPass) Text("Offer eligible surplus to sell passes.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        Text(
                            when {
                                live.open -> "Guests arrive every 15 seconds."
                                families.isEmpty() -> "Add a resident to open."
                                else -> "Open the gates to earn."
                            },
                            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                        )
                        PixelButton(if (live.open) "Close the gates" else "Open the gates",
                            { act { model.store.safariGates(!live.open) } },
                            Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, enabled = live.open || families.isNotEmpty(), main = true)
                        Text("Staff cares for every habitat.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        Text("Staff bonus +${SafariContinuous.staffBonus(park)}%.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        Text("Away earns for up to ${SafariIdle.AWAY_MILLIS / SafariIdle.HOUR} hours.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        live.lastCatch?.let { Text("A guest caught ${Dex.species(it).name}", style = MaterialTheme.typography.bodyMedium) }
                        live.lastPrize?.let { Text("A park prize went to your Bag", style = MaterialTheme.typography.bodyMedium) }
                        if (live.lastMew) Text("Mew joined you!", style = MaterialTheme.typography.bodyMedium)
                        park.egg?.let { PixelButton("Take the egg", { act { model.store.safariEgg() } }, Modifier.fillMaxWidth(), color = Pixel.InkSoft) }
                        note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Green) }
                        val back = SafariCourier.entries.any { SafariIdle.left(park, it, wall) == 0L }
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            PixelButton(if (back) "Courier is back!" else "Couriers", { sheet = SafariSheet.COURIERS }, Modifier.weight(1f), color = if (back) Pixel.Green else Pixel.InkSoft, compact = true)
                            PixelButton("Album", { sheet = SafariSheet.ALBUM }, Modifier.weight(1f), color = Pixel.InkSoft, compact = true)
                            PixelButton("Guide", { sheet = SafariSheet.GUIDE }, Modifier.weight(1f), color = Pixel.InkSoft, compact = true)
                        }
                    } else {
                        val here = park.plots[plot]
                        val family = families[plot]
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            Text(here?.place?.label ?: "Empty plot", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            PixelButton("Close", { closePanel() }, color = Pixel.InkSoft, compact = true)
                        }
                        note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
                        if (moving) Text("Move to an empty plot.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        if (here == null) {
                            Text("No resident here yet.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                            PixelButton("Fill plot", { changing = true }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
                        } else if (family != null) {
                            val capacity = SafariFamilies.capacity(park.level(here.place))
                            Text("${family.animals.size} / $capacity residents", style = MaterialTheme.typography.bodyMedium)
                            val drop = ((SafariFamilies.CARE_INTERVAL - family.careMillis) / 60_000).coerceAtLeast(0)
                            Text("Next care drop in $drop min", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                            SafariCare.entries.forEach { care ->
                                val value = when (care) {
                                    SafariCare.FEED -> family.fed
                                    SafariCare.CLEAN -> family.clean
                                    SafariCare.CARE -> family.cared
                                    SafariCare.ENRICH -> family.enriched
                                }
                                val stage = Safari.stage(park, care.worker)
                                val jobs = park.jobs[care.worker] ?: 0
                                val worker = Dex.species(care.worker.stages[stage]).name
                                val detail = if (stage < Safari.STAGE_JOBS.size) "$worker $jobs/${Safari.STAGE_JOBS[stage]}" else "$worker trained"
                                FactRow(care.name.lowercase().replaceFirstChar { it.uppercase() }, detail = detail, value = "$value / 3", action = "Care".takeIf { value < 3 },
                                    onClick = if (value < 3) ({ act { model.store.safariTend(plot, care) } }) else null)
                            }
                            val happy = minOf(family.fed, family.clean, family.cared, family.enriched) >= SafariFamilies.CARE_GOOD
                            val breeding = when {
                                family.animals.size >= capacity -> "Habitat full."
                                !happy -> "Breeding paused."
                                else -> "Breeding ${family.breedingMillis / 60_000} / ${SafariFamilies.BREEDING_INTERVAL / 60_000} min"
                            }
                            Text(breeding, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                            WorldHead("Residents")
                            family.animals.forEachIndexed { index, animal ->
                                val name = Dex.species(animal.species).name
                                val evolutions = Dex.evolutionsFrom(animal.species).distinctBy { it.to }
                                val detail = when {
                                    animal.founder -> "Founder, protected."
                                    animal.shiny -> "Shiny, protected."
                                    animal.available -> "Offered for Safari."
                                    animal.happyMillis >= SafariFamilies.EVOLUTION_INTERVAL && evolutions.isNotEmpty() -> "Ready to evolve."
                                    evolutions.isNotEmpty() -> "Evolution ${animal.happyMillis / 60_000} / ${SafariFamilies.EVOLUTION_INTERVAL / 60_000} min"
                                    else -> "Protected."
                                }
                                FactRow(name, detail, action = if (animal.founder || animal.shiny) null else if (animal.available) "Protect" else "Offer",
                                    onClick = when {
                                        animal.founder || animal.shiny -> null
                                        animal.available -> ({ actOnFamily(plot, family) { model.store.safariDesignate(plot, index, false) } })
                                        else -> ({ pendingOffer = index; note = null })
                                    })
                                if (pendingOffer == index) {
                                    Text("$name leaves the park if caught.", style = MaterialTheme.typography.bodyMedium)
                                    Text("This cannot be undone.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                        PixelButton("Offer for Safari", {
                                            pendingOffer = null
                                            actOnFamily(plot, family) { model.store.safariDesignate(plot, index, true) }
                                        }, Modifier.weight(1f), color = Module.WORLD.look.accent, compact = true)
                                        PixelButton("Cancel", { pendingOffer = null }, Modifier.weight(1f), color = Pixel.InkSoft, compact = true)
                                    }
                                }
                                if (animal.happyMillis >= SafariFamilies.EVOLUTION_INTERVAL) evolutions.forEach { evolution ->
                                    PixelButton("Evolve to ${Dex.species(evolution.to).name}", { actOnFamily(plot, family) { model.store.safariEvolve(plot, index, evolution.to) } }, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
                                }
                            }
                            if (park.egg?.plot == plot) PixelButton("Take the egg", { act { model.store.safariEgg() } }, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
                        }
                        if (here != null) {
                            WorldHead("Manage habitat")
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                                if (!moving) PixelButton("Move home", { moving = true; pendingOffer = null }, Modifier.weight(1f), color = Pixel.InkSoft, compact = true)
                                else PixelButton("Cancel move", { moving = false }, Modifier.weight(1f), color = Pixel.InkSoft, compact = true)
                                PixelButton("Change habitat", { changing = true; pendingOffer = null }, Modifier.weight(1f), color = Pixel.InkSoft, compact = true)
                            }
                        }
                    }
                }
            }
        }
    }
    when (sheet) {
        SafariSheet.COURIERS -> CourierSheet(park, wall, note, { sheet = null },
            send = { courier, hours -> note = null; idle { current, now -> SafariIdle.send(current, courier, hours, now) } },
            welcome = { courier ->
                val card = SafariIdle.postcard(park, courier)
                idle { current, now -> SafariIdle.receive(current, courier, now) }
                note = "A courier brought a ${card.label}"
            },
        )
        SafariSheet.ALBUM -> AlbumSheet(park) { sheet = null }
        SafariSheet.GUIDE -> GuideSheet(park) { sheet = null }
        null -> Unit
    }
}
