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
import androidx.compose.ui.Modifier
import app.pokeplan.app.world.safariAdvance
import app.pokeplan.app.world.safariCamp
import app.pokeplan.app.world.safariConvert
import app.pokeplan.app.world.safariDesignate
import app.pokeplan.app.world.safariEgg
import app.pokeplan.app.world.safariEvolve
import app.pokeplan.app.world.safariGates
import app.pokeplan.app.world.safariIdle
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
import app.pokeplan.world.SafariAdmission
import app.pokeplan.world.SafariCare
import app.pokeplan.world.SafariFamilies
import app.pokeplan.world.SafariIdle
import kotlinx.coroutines.delay

@Composable
internal fun SafariView(model: AppModel, onBack: () -> Unit) {
    var converted by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) { converted = model.store.safariConvert() }
    when (converted) {
        null -> Unit
        false -> SectionScaffold("Safari Zone", null, onBack = onBack, color = Module.WORLD.look.header, region = true) {
            Text("The saved park could not be converted. Your park has not been changed.")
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
        val before = expected.animals.map { it.copy(happyMillis = 0) }
        val after = current?.animals?.map { it.copy(happyMillis = 0) }
        if (before != after) { note = "The family changed. Please choose again."; return }
        note = null
        action()
    }
    fun idle(change: (app.pokeplan.world.SafariPark, Long) -> app.pokeplan.world.SafariPark) {
        act { model.store.safariIdle(change) }
        wall = model.store.nowMillis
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
        "Safari Zone", if (live.open) "Gates open · ${live.guests} guests" else "Gates closed",
        onBack = onBack, color = Module.WORLD.look.header, trailing = { ParkPurse(park) }, scroll = false, region = true,
    ) {
        Column(Modifier.fillMaxSize()) {
            if (park.stars >= Safari.ZONE_STARS[Safari.PLOTS / Safari.ZONE_PLOTS]) PixelChoice(
                (0 until Safari.PAGES).toList<Int?>(), page, { Safari.PAGE_NAMES[it ?: 0] },
                { page = it ?: 0; selected = null; changing = false }, Modifier.padding(Spacing.S), key = Module.WORLD.look.accent,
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
                    } else {
                        selected = if (plot == from) null else plot
                        changing = false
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
                }
            } else {
                Column(
                    Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    if (plot == null) {
                        PixelChoice(
                            SafariAdmission.entries.map { it as SafariAdmission? }, live.admission,
                            { when (it) { SafariAdmission.SAFARI -> "Safari"; SafariAdmission.PREMIUM -> "Premium"; else -> "Visit" } },
                            { admission -> if (admission != null) act { model.store.safariGates(live.open, admission) } },
                            key = Module.WORLD.look.accent,
                        )
                        Text("Ticket ${app.pokeplan.world.SafariContinuous.ticket(park, live.admission)}", style = MaterialTheme.typography.bodyMedium)
                        live.lastCatch?.let { Text("A guest caught ${Dex.species(it).name}", style = MaterialTheme.typography.bodyMedium) }
                        live.lastPrize?.let { Text("A park prize went to your Bag", style = MaterialTheme.typography.bodyMedium) }
                        if (live.lastMew) Text("Mew joined you!", style = MaterialTheme.typography.bodyMedium)
                        PixelButton(if (live.open) "Close the gates" else "Open the gates",
                            { act { model.store.safariGates(!live.open, live.admission) } },
                            Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, enabled = families.isNotEmpty(), main = true)
                        park.egg?.let { PixelButton("Take the egg", { act { model.store.safariEgg() } }, Modifier.fillMaxWidth(), color = Pixel.InkSoft) }
                        if (park.lastNet > 0) SafariAway(park, wall, note,
                            onCollect = { note = null; idle(SafariIdle::collect) },
                            onSheet = { sheet = it }, continuous = true)
                    } else {
                        val family = families[plot]
                        note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
                        Text(park.plots[plot]?.place?.label ?: "Empty plot", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            PixelButton(if (moving) "Cancel move" else "Move", { moving = !moving }, Modifier.weight(1f), color = Pixel.InkSoft, compact = true, enabled = park.plots[plot] != null)
                            PixelButton("Change", { changing = true }, Modifier.weight(1f), color = Pixel.InkSoft, compact = true)
                        }
                        if (family != null) {
                            Text("${family.animals.size} / ${SafariFamilies.capacity(park.level(park.plots.getValue(plot).place))} residents", style = MaterialTheme.typography.bodyMedium)
                            SafariCare.entries.forEach { care ->
                                val value = when (care) {
                                    SafariCare.FEED -> family.fed
                                    SafariCare.CLEAN -> family.clean
                                    SafariCare.CARE -> family.cared
                                    SafariCare.ENRICH -> family.enriched
                                }
                                FactRow(care.name.lowercase().replaceFirstChar { it.uppercase() }, value = "$value / 3", action = "Care".takeIf { value < 3 },
                                    onClick = if (value < 3) ({ act { model.store.safariTend(plot, care) } }) else null)
                            }
                            family.animals.forEachIndexed { index, animal ->
                                val name = Dex.species(animal.species).name
                                val note = if (animal.founder || animal.shiny) "Protected" else if (animal.available) "Available for Safari" else "Protected"
                                FactRow(name, note, action = if (animal.founder || animal.shiny) null else if (animal.available) "Protect" else "Offer",
                                    onClick = if (animal.founder || animal.shiny) null else ({ actOnFamily(plot, family) { model.store.safariDesignate(plot, index, !animal.available) } }))
                                if (animal.happyMillis >= SafariFamilies.EVOLUTION_INTERVAL) Dex.evolutionsFrom(animal.species).distinctBy { it.to }.forEach { evolution ->
                                    PixelButton("Evolve to ${Dex.species(evolution.to).name}", { actOnFamily(plot, family) { model.store.safariEvolve(plot, index, evolution.to) } }, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
                                }
                            }
                            if (park.egg?.plot == plot) PixelButton("Take the egg", { act { model.store.safariEgg() } }, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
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
        null -> Unit
    }
}
