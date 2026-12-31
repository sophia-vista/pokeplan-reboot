package app.pokeplan.ui.world

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.ItemIcon
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.Safari
import app.pokeplan.world.SafariCourier
import app.pokeplan.world.SafariIdle
import app.pokeplan.world.SafariKeepsake
import app.pokeplan.world.SafariPark
import app.pokeplan.world.SafariResident

internal enum class SafariSheet { COURIERS, ALBUM, GUIDE }

private const val MINUTE = 60_000L

private fun courierName(park: SafariPark, courier: SafariCourier): String = Dex.species(SafariIdle.species(park, courier)).name

private fun hours(count: Int): String = if (count == 1) "1 hour" else "$count hours"

private fun wait(millis: Long): String {
    val minutes = (millis + MINUTE - 1) / MINUTE
    return if (minutes >= 60) "${minutes / 60} h ${minutes % 60} min" else "$minutes min"
}

@Composable
internal fun SafariAway(park: SafariPark, now: Long, note: String?, onCollect: () -> Unit, onSheet: (SafariSheet) -> Unit, continuous: Boolean = false) {
    val takings = SafariIdle.takings(park, now)
    note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Green) }
    if (takings > 0) PixelButton("Collect ${safariMoney(takings)}", onCollect, Modifier.fillMaxWidth(), color = Pixel.Green, compact = true)
    else if (SafariIdle.room(park) == 0) Text(if (continuous) "Welcome more guests to earn more" else "Play a day to earn more", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    val back = SafariCourier.entries.any { SafariIdle.left(park, it, now) == 0L }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelButton(if (back) "Courier is back!" else "Couriers", { onSheet(SafariSheet.COURIERS) }, Modifier.weight(1f), color = if (back) Pixel.Green else Pixel.InkSoft, compact = true)
        PixelButton("Album", { onSheet(SafariSheet.ALBUM) }, Modifier.weight(1f), color = Pixel.InkSoft, compact = true)
    }
}

@Composable
private fun SheetBody(content: @Composable () -> Unit) =
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) { content() }

@Composable
internal fun CourierSheet(
    park: SafariPark, now: Long, note: String?, onClose: () -> Unit, send: (SafariCourier, Int) -> Unit, welcome: (SafariCourier) -> Unit,
) = NavSheet("Couriers", onClose) {
    SheetBody {
        note?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = Pixel.Green) }
        SafariCourier.entries.forEach { courier ->
            val name = courierName(park, courier)
            val face: @Composable () -> Unit = { Portrait(Dex.defaultForm(SafariIdle.species(park, courier)).id, false, "", size = pagePortraitSize()) }
            val left = SafariIdle.left(park, courier, now)
            when {
                park.stars < courier.stars -> FactRow(name, "Joins at ${courier.stars} stars", lead = face)
                left == null -> {
                    FactRow(name, "Ready to deliver", lead = face)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        courier.percents.keys.forEach { count ->
                            PixelButton(hours(count), { send(courier, count) }, Modifier.weight(1f), color = Module.WORLD.look.accent, compact = true)
                        }
                    }
                }
                left > 0 -> FactRow(name, "Back in ${wait(left)}", lead = face)
                else -> {
                    FactRow(name, "Back with a parcel", lead = face)
                    PixelButton("Welcome $name back", { welcome(courier) }, Modifier.fillMaxWidth(), color = Pixel.Green)
                }
            }
        }
        Text(if (SafariIdle.room(park) == 0) "Money is full today. Postcards still come." else "Longer trips pay more", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
}

@Composable
internal fun AlbumSheet(park: SafariPark, onClose: () -> Unit) = NavSheet("Album", onClose) {
    SheetBody {
        Text("${park.album.size} of ${SafariKeepsake.entries.size} found", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        if (park.album.isEmpty()) Text("Couriers and visitors bring keepsakes", style = MaterialTheme.typography.bodyLarge)
        SafariKeepsake.entries.filter { it in park.album }.forEach { keepsake ->
            FactRow(keepsake.label, "From ${Dex.species(park.album.getValue(keepsake)).name}", lead = { ItemIcon(keepsake.item, size = Sizes.IconL, description = null) })
        }
    }
}

@Composable
internal fun GuideSheet(park: SafariPark, onClose: () -> Unit) = NavSheet("Field Guide", onClose) {
    SheetBody {
        val species = (SafariResident.entries.map { it.species } + SafariResident.entries.mapNotNull { it.grows } + Safari.MEW_SPECIES).distinct()
        val found = species.count { it in park.discovered }
        Text("$found of ${species.size} sightings", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        species.forEach { id ->
            FactRow(Dex.species(id).name, if (id in park.discovered) "Seen in your park" else "Not seen yet")
        }
    }
}
