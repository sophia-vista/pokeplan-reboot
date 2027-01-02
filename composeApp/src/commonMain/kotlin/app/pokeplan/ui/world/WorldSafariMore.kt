package app.pokeplan.ui.world

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.pokeplan.app.world.safariAutoOffer
import app.pokeplan.app.world.safariPass
import app.pokeplan.app.world.safariProtectAll
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.theme.ContentGroup
import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.ToggleRow
import app.pokeplan.world.Safari
import app.pokeplan.world.SafariCare
import app.pokeplan.world.SafariContinuous
import app.pokeplan.world.SafariCourier
import app.pokeplan.world.SafariFamilies
import app.pokeplan.world.SafariFamily
import app.pokeplan.world.SafariIdle
import app.pokeplan.world.SafariKeepsake
import app.pokeplan.world.SafariLive
import app.pokeplan.world.SafariPark
import app.pokeplan.world.SafariPass
import app.pokeplan.world.SafariPlace
import app.pokeplan.world.SafariReport
import kotlin.math.roundToInt

internal fun happyKinds(park: SafariPark): Int = Safari.homes(park).filter { Safari.mood(park, it) >= Safari.HAPPY }.mapNotNull { park.plots.getValue(it).resident }.distinct().size

private fun income(park: SafariPark, families: Map<Int, SafariFamily>, live: SafariLive): String = "${safariMoney(SafariContinuous.incomePerMinute(park, families, live))} a minute"

@Composable
internal fun MoreSheet(park: SafariPark, families: Map<Int, SafariFamily>, live: SafariLive, now: Long, onOpen: (SafariSheet) -> Unit, onClose: () -> Unit) = NavSheet("Safari Zone", onClose) {
    val back = SafariCourier.entries.count { SafariIdle.left(park, it, now) == 0L }
    GroupBox {
        FactRow("Income", value = income(park, families, live), chevron = true) { onOpen(SafariSheet.INCOME) }
        FactRow("Moving out", value = if (live.safariPass) "On" else "Off", chevron = true) { onOpen(SafariSheet.PASS) }
        FactRow("Helpers", value = "+${SafariContinuous.staffBonus(park)}%", chevron = true) { onOpen(SafariSheet.STAFF) }
        FactRow("Couriers", value = if (back > 0) "$back back" else "", chevron = true) { onOpen(SafariSheet.COURIERS) }
        FactRow("Album", value = "${park.album.size} of ${SafariKeepsake.entries.size}", chevron = true) { onOpen(SafariSheet.ALBUM) }
        FactRow("Field Guide", value = "${SafariFamilies.guideSpecies.count { it in park.discovered }} of ${SafariFamilies.guideSpecies.size}", chevron = true) { onOpen(SafariSheet.GUIDE) }
        FactRow("Mew", value = if (park.mew) "Joined you" else "${happyKinds(park)} of ${Safari.PERFECT_RESIDENTS}", chevron = true) { onOpen(SafariSheet.MEW) }
    }
}

@Composable
internal fun IncomeSheet(park: SafariPark, families: Map<Int, SafariFamily>, live: SafariLive, onClose: () -> Unit) = NavSheet("Income", onClose) {
    val guests = (SafariContinuous.guestsPerMinute(park, families) * 10).roundToInt()
    ContentGroup {
        BookLine("Visitors a minute", "${guests / 10}.${guests % 10}")
        BookLine("Entry", safariMoney(Safari.ticket(park)))
        if (park.plots.values.any { it.place == SafariPlace.STALL }) BookLine("Food stalls", safariMoney(SafariContinuous.lunches(park)))
        if (park.rides.isNotEmpty()) BookLine("Rides", safariMoney(SafariContinuous.rides(park)))
        if (live.safariPass) BookLine("Thank-you gifts", "${safariMoney(SafariPass.price(park, families))} from ${SafariPass.demandPercent(park, families)}%")
        BookLine("Helper bonus", "+${SafariContinuous.staffBonus(park)}%")
        BookLine("Total", income(park, families, live), true)
    }
}

@Composable
internal fun PassSheet(model: AppModel, flush: () -> Unit, onClose: () -> Unit) = NavSheet("Moving out", onClose) {
    val world = model.data.world
    val families = world.safariFamilies.orEmpty()
    val live = world.safariLive ?: SafariLive()
    val animals = families.values.flatMap { it.animals }
    val offered = animals.filter { it.available }
    Text("Visiting families can offer a new home.", style = MaterialTheme.typography.bodyMedium)
    GroupBox {
        ToggleRow("Let spares move out", live.safariPass) { flush(); model.store.safariPass(it) }
        ToggleRow("Newborn spares may go", live.autoOffer) { flush(); model.store.safariAutoOffer(it) }
    }
    ContentGroup {
        BookLine("Thank-you gift", safariMoney(SafariPass.price(world.safari, families)))
        BookLine("Families who ask", "${SafariPass.demandPercent(world.safari, families)}%")
        BookLine("Staying", "${animals.size - offered.size}")
        BookLine("May move out", "${offered.size}")
        offered.groupingBy { it.species }.eachCount().forEach { (species, count) -> BookLine(Dex.species(species).name, "$count") }
        live.lastCatch?.let { BookLine("Last moved out", Dex.species(it).name) }
    }
    ExtraOffers(model, null, flush)
    if (live.autoOffer || offered.isNotEmpty() || world.safariSpareFamilies.values.any { family -> family.animals.any { it.available } }) {
        PixelButton("Keep everyone", { flush(); model.store.safariProtectAll() }, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
    }
}

@Composable
internal fun StaffSheet(park: SafariPark, onClose: () -> Unit) = NavSheet("Helpers", onClose) {
    GroupBox {
        SafariCare.entries.map { it.worker }.distinct().forEach { worker ->
            val stage = Safari.stage(park, worker)
            val form = worker.stages[stage]
            FactRow(
                Dex.species(form).name, SafariCare.entries.filter { it.worker == worker }.joinToString(" and ") { it.job },
                lead = { Portrait(Dex.defaultForm(form).id, false, "", size = pagePortraitSize()) },
                value = Safari.STAGE_JOBS.getOrNull(stage)?.let { "${park.jobs[worker] ?: 0} of $it jobs" } ?: "Trained",
            )
        }
    }
}

private val SafariCare.job: String get() = when (this) {
    SafariCare.FEED -> "Cooks"
    SafariCare.CLEAN -> "Tidies"
    SafariCare.CARE -> "Cares"
    SafariCare.ENRICH -> "Plays"
}

@Composable
internal fun MewSheet(park: SafariPark, onClose: () -> Unit) = NavSheet("Mew", onClose) {
    if (park.mew) Text("Mew lives with you now.", style = MaterialTheme.typography.bodyLarge)
    else ContentGroup {
        Text("Mew visits a perfect park.", style = MaterialTheme.typography.bodyLarge)
        BookLine("Stars", "${park.stars} of ${Safari.STAR_FAME.size}")
        BookLine("Happy kinds", "${happyKinds(park)} of ${Safari.PERFECT_RESIDENTS}")
        BookLine("Unhappy homes", "${Safari.unhappy(park)}")
        BookLine("Nicest homes", "${Safari.nicest(park)} of ${SafariPlace.homes.size}")
    }
}

@Composable
internal fun ReportSheet(report: SafariReport, onClose: () -> Unit) = NavSheet("While you were away", onClose) {
    val minutes = report.millis / 60_000
    ContentGroup {
        if (minutes > 0) BookLine("Time", if (minutes >= 60) "${minutes / 60} h ${minutes % 60} min" else "$minutes min")
        if (report.guests > 0) BookLine("Visitors", "${report.guests}")
        BookLine("Earned", safariMoney(report.earned))
        if (report.births > 0) BookLine("Born", "${report.births}")
        if (report.discoveries.isNotEmpty()) BookLine("New sightings", "${report.discoveries.size}")
        if (report.caught.isNotEmpty()) Text("Moved out: ${report.caught.joinToString { Dex.species(it).name }}", style = MaterialTheme.typography.bodyLarge)
    }
    if (report.capped) Text("Away time counts up to ${SafariIdle.AWAY_MILLIS / SafariIdle.HOUR} hours.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    PixelButton("Done", onClose, Modifier.fillMaxWidth(), main = true)
}
