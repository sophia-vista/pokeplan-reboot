package app.pokeplan.ui.world

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import app.pokeplan.app.world.safariCamp
import app.pokeplan.app.world.safariCare
import app.pokeplan.app.world.safariDesignate
import app.pokeplan.app.world.safariEgg
import app.pokeplan.app.world.safariEvolve
import app.pokeplan.app.world.safariOfferExtras
import app.pokeplan.app.world.safariWelcome
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.Safari
import app.pokeplan.world.SafariAnimal
import app.pokeplan.world.SafariComforts
import app.pokeplan.world.SafariContinuous
import app.pokeplan.world.SafariFamilies
import app.pokeplan.world.SafariFamily
import app.pokeplan.world.SafariNeed
import app.pokeplan.world.SafariPark
import app.pokeplan.world.SafariPlace
import app.pokeplan.world.SafariResident

private const val MINUTE_MILLIS = 60_000L
private const val KEY_SHARE = 2.2f

internal fun safariNear(place: SafariPlace): String = when (place) {
    SafariPlace.TALL_GRASS, SafariPlace.WOODS, SafariPlace.ROCKS -> place.label.lowercase()
    else -> "a ${place.label.lowercase()}"
}

@Composable
internal fun SafariGauge(label: String, value: String, part: Float) =
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        BookLine(label, value)
        PixelBar(part)
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HomeSheet(model: AppModel, plot: Int, flush: () -> Unit, onMove: () -> Unit, onChange: () -> Unit, onClose: () -> Unit) {
    val park = model.data.world.safari
    val here = park.plots[plot] ?: return
    val resident = here.resident
    val family = model.data.world.safariFamilies?.get(plot)
    var listing by remember(plot) { mutableStateOf(false) }
    var note by remember(plot) { mutableStateOf<String?>(null) }
    var need by remember(plot) { mutableStateOf<SafariNeed?>(null) }

    fun edit(change: (SafariPark) -> SafariPark) { flush(); model.store.safariCamp(change) }
    fun care(change: (SafariPark) -> SafariPark) { flush(); model.store.safariCare { it.copy(park = change(it.park)) } }
    fun onFamily(expected: SafariFamily, action: () -> Unit) {
        flush()
        val same = SafariFamilies.roster(model.store.data.world.safariFamilies?.get(plot)) == SafariFamilies.roster(expected)
        note = if (same) null else "The family changed. Please choose again."
        if (same) action()
    }

    if (resident == null || family == null || family.animals.isEmpty()) {
        NavSheet(here.place.label, onClose) { HomeKeys(park, here.place, onMove, onChange) { edit { Safari.improve(it, here.place) } } }
        return
    }
    val name = Dex.species(Safari.species(park, resident)).name
    if (listing) {
        NavSheet("$name family", { listing = false }) { FamilyList(model, plot, family, note, flush, ::onFamily) }
        return
    }
    when (need) {
        SafariNeed.MEALS -> return MealSheet(park, plot, resident, { taste -> care { SafariComforts.serve(it, resident, taste) } }) { need = null }
        SafariNeed.HOME, SafariNeed.PLAY -> return ThingsSheet(park, plot, resident, need == SafariNeed.PLAY, ::care) { need = null }
        else -> Unit
    }
    NavSheet("$name's home", onClose) {
        val mood = Safari.mood(park, plot)
        note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning) }
        ResidentVoice(park, plot, resident)
        FactRow("Happiness, $mood of ${Safari.MOOD_MOST}", trail = { MoodBar(mood) })
        SafariNeeds(park, plot, resident) { need = it }
        Picnic(model, plot) { care { SafariComforts.picnic(it, plot) } }
        val capacity = SafariFamilies.most(park.level(here.place))
        GroupBox("Family, ${family.animals.size} of $capacity", trail = "+${SafariContinuous.familyPercent(family)}% visitors") {
            FactRow(SafariFamilies.missing(family)?.let { "${Dex.species(it).name} completes the line" } ?: "Line complete", chevron = true, below = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    SafariFamilies.faces(family).forEach { (animal, count) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AnimalFace(animal)
                            if (count > 1) Text("×$count", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        }
                    }
                }
            }, onClick = { listing = true })
            NextEvolution(family, { listing = true }) { index, to -> onFamily(family) { model.store.safariEvolve(plot, index, to) } }
            NextEgg(model, plot, family) { flush(); model.store.safariEgg() }
            if (resident in Safari.RIDERS) {
                val offered = resident in park.rides
                val ready = Safari.canAddRides(park, resident)
                FactRow(
                    "Rides", if (offered && !Safari.offersRides(park, resident)) "Needs ${Safari.HAPPY} happiness" else "${safariMoney(Safari.RIDE_FARE)} a visitor",
                    action = "Offer ${safariMoney(Safari.RIDE_PRICE)}".takeIf { ready },
                    value = if (offered) "On" else if (ready) "" else if (park.stars < Safari.RIDE_STARS) "At ${Safari.RIDE_STARS} stars" else safariMoney(Safari.RIDE_PRICE),
                    onClick = if (ready) ({ edit { Safari.addRides(it, resident) } }) else null,
                )
            }
            RegionalVisitors(park, here.place, family) { form -> onFamily(family) { model.store.safariWelcome(plot, form) } }
        }
        HomeKeys(park, here.place, onMove, onChange) { edit { Safari.improve(it, here.place) } }
    }
}

@Composable
private fun Picnic(model: AppModel, plot: Int, onStart: () -> Unit) {
    val park = model.data.world.safari
    val ready = SafariComforts.canPicnic(park, plot) && model.data.world.safariLive?.open == true
    val wait = park.picnicMillis - if (SafariComforts.picnicking(park)) SafariComforts.PICNIC_REST else 0
    FactRow(
        "Picnic", "Twice the visitors for 2 min", action = "Start".takeIf { ready }, onClick = onStart.takeIf { ready },
        value = when {
            ready -> ""
            SafariComforts.picnicking(park) -> "On now"
            park.picnicMillis > 0 -> "In ${(wait + MINUTE_MILLIS - 1) / MINUTE_MILLIS} min"
            Safari.mood(park, plot) < Safari.HAPPY -> "At ${Safari.HAPPY} happiness"
            else -> "When the gates open"
        },
    )
}

@Composable
private fun AnimalFace(animal: SafariAnimal) = Portrait(animal.look.id, animal.shiny, animal.name, size = pagePortraitSize())

@Composable
private fun RegionalVisitors(park: SafariPark, place: SafariPlace, family: SafariFamily, onWelcome: (String) -> Unit) {
    val level = park.level(place)
    val visitors = SafariFamilies.visitors(family)
    if (visitors.isNotEmpty() && level < Safari.LEVEL_MOST) {
        FactRow("Regional visitor", visitors.first().name, value = "At the nicest home")
        return
    }
    visitors.forEach { form ->
        val room = SafariFamilies.canWelcome(family, level, form.identifier)
        val ready = room && park.money >= SafariFamilies.VISITOR_PRICE
        FactRow(
            form.name, "Regional visitor", lead = { Portrait(form.id, false, form.name, size = pagePortraitSize()) },
            action = "Invite ${safariMoney(SafariFamilies.VISITOR_PRICE)}".takeIf { ready },
            value = if (ready) "" else if (room) safariMoney(SafariFamilies.VISITOR_PRICE) else "No room",
            onClick = if (ready) ({ onWelcome(form.identifier) }) else null,
        )
    }
}

@Composable
private fun HomeKeys(park: SafariPark, place: SafariPlace, onMove: () -> Unit, onChange: () -> Unit, onImprove: () -> Unit) {
    val cost = Safari.levelPrice(park, place)
    val stars = Safari.levelStars(park, place)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (cost != null) PixelButton(
            "Nicer ${place.label.lowercase()} ${if (park.stars < stars) "at $stars ${if (stars == 1) "star" else "stars"}" else safariMoney(cost)}", onImprove,
            Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true, enabled = park.stars >= stars && park.money >= cost,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Move", onMove, Modifier.weight(1f), color = Pixel.InkSoft)
            PixelButton("Change", onChange, Modifier.weight(1f), color = Pixel.InkSoft)
        }
    }
}

@Composable
private fun NextEvolution(family: SafariFamily, onList: () -> Unit, onEvolve: (Int, Int) -> Unit) {
    val here = family.animals.filter { it.form == null }.map { it.species }
    val (index, animal) = family.animals.withIndex().filter { SafariFamilies.stages(it.value).isNotEmpty() }
        .maxWithOrNull(compareBy({ one -> SafariFamilies.stages(one.value).any { it !in here } }, { it.value.happyMillis })) ?: return
    val name = animal.name
    if (animal.happyMillis < SafariFamilies.EVOLUTION_INTERVAL) {
        SafariGauge("$name can evolve", minutes(animal.happyMillis, SafariFamilies.EVOLUTION_INTERVAL), animal.happyMillis / SafariFamilies.EVOLUTION_INTERVAL.toFloat())
        return
    }
    val forms = SafariFamilies.stages(animal)
    val only = forms.singleOrNull()
    PixelButton(if (only != null) "Evolve $name to ${Dex.species(only).name}" else "Evolve $name", { if (only != null) onEvolve(index, only) else onList() }, Modifier.fillMaxWidth(), color = Pixel.Green)
}

private fun minutes(done: Long, of: Long): String = "${done / MINUTE_MILLIS} of ${of / MINUTE_MILLIS} min"

@Composable
private fun NextEgg(model: AppModel, plot: Int, family: SafariFamily, onTake: () -> Unit) {
    val park = model.data.world.safari
    val needed = SafariContinuous.eggMillis(park, plot)
    val egg = park.egg
    val left = Safari.eggsLeft(park, model.store.today.toEpochDays().toLong())
    when {
        egg?.plot == plot -> PixelButton("Take the egg", onTake, Modifier.fillMaxWidth(), color = Pixel.Green)
        egg != null -> FactRow("Next egg", value = "One waits in another home")
        left == 0 -> FactRow("Next egg", value = "Tomorrow")
        else -> {
            val done = minOf(family.animals.maxOf { SafariFamilies.eggProgress(it) }, needed)
            SafariGauge("Next egg, $left left today", minutes(done, needed), done / needed.toFloat())
        }
    }
}

@Composable
private fun FamilyList(model: AppModel, plot: Int, family: SafariFamily, note: String?, flush: () -> Unit, onFamily: (SafariFamily, () -> Unit) -> Unit) {
    var pending by remember(plot, SafariFamilies.roster(family)) { mutableStateOf<Int?>(null) }
    note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning) }
    GroupBox {
        family.animals.forEachIndexed { index, animal ->
            val name = animal.name
            val free = SafariFamilies.canOffer(family, index)
            val forms = SafariFamilies.stages(animal)
            val detail = when {
                animal.available -> "May move out"
                forms.isNotEmpty() && animal.happyMillis < SafariFamilies.EVOLUTION_INTERVAL -> "Evolves in ${(SafariFamilies.EVOLUTION_INTERVAL - animal.happyMillis + MINUTE_MILLIS - 1) / MINUTE_MILLIS} min"
                else -> ""
            }
            FactRow(
                name, detail, lead = { AnimalFace(animal) },
                action = if (!free) null else if (animal.available) "Keep" else "Let go",
                value = if (free) "" else if (animal.founder) "Founder" else if (animal.shiny) "Shiny" else if (animal.form != null) "Regional" else "Last of its stage",
                onClick = when {
                    !free -> null
                    animal.available -> ({ onFamily(family) { model.store.safariDesignate(plot, index, false) } })
                    else -> ({ pending = index })
                },
            )
            if (pending == index) {
                Text("$name won't come back once moved.", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelButton("Let $name go", { pending = null; onFamily(family) { model.store.safariDesignate(plot, index, true) } }, Modifier.weight(KEY_SHARE), color = Module.WORLD.look.accent)
                    PixelButton("Cancel", { pending = null }, Modifier.weight(1f), color = Pixel.InkSoft)
                }
            }
            if (animal.happyMillis >= SafariFamilies.EVOLUTION_INTERVAL) forms.forEach { to ->
                PixelButton("Evolve to ${Dex.species(to).name}", { onFamily(family) { model.store.safariEvolve(plot, index, to) } }, Modifier.fillMaxWidth(), color = Pixel.Green)
            }
        }
    }
    ExtraOffers(model, plot, flush)
}

@Composable
internal fun ExtraOffers(model: AppModel, plot: Int?, flush: () -> Unit) {
    fun scope() = model.store.data.world.safariFamilies.orEmpty().filterKeys { plot == null || it == plot }
    val families = model.data.world.safariFamilies.orEmpty().filterKeys { plot == null || it == plot }
    val preview = families.mapValues { SafariFamilies.roster(it.value) }
    var reviewing by remember(plot, preview) { mutableStateOf(false) }
    val extras = families.values.flatMap { family ->
        SafariFamilies.offerExtras(family).animals.filterIndexed { i, animal -> animal.available && !family.animals[i].available }
    }
    if (extras.isEmpty()) return
    if (!reviewing) {
        PixelButton("${if (plot == null) "See spares in the park" else "See spares here"} (${extras.size})", { reviewing = true }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent)
        return
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(extras.groupingBy { it.species }.eachCount().entries.joinToString { (id, count) -> "${Dex.species(id).name} × $count" })
        Text("They won't come back once moved.", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelButton("Let ${extras.size} go", {
                flush()
                if (scope().mapValues { SafariFamilies.roster(it.value) } == preview) model.store.safariOfferExtras(plot)
                reviewing = false
            }, Modifier.weight(1f), color = Module.WORLD.look.accent)
            PixelButton("Cancel", { reviewing = false }, Modifier.weight(1f), color = Pixel.InkSoft)
        }
    }
}
