package app.pokeplan.ui.world

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.Emotion
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.PlainItemIcon
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.quietClickable
import app.pokeplan.world.Safari
import app.pokeplan.world.SafariAsk
import app.pokeplan.world.SafariComforts
import app.pokeplan.world.SafariNeed
import app.pokeplan.world.SafariPark
import app.pokeplan.world.SafariResident
import app.pokeplan.world.SafariTaste
import app.pokeplan.world.SafariThing
import app.pokeplan.world.SafariWorker

private const val MINUTE = 60_000L
private const val ACROSS = 3
private const val ACROSS_WIDE = 2
private const val HALF = 0.5f

private val SafariTaste.item: String get() = "berry-${name.lowercase()}"

private fun left(millis: Long): String = "${(millis + MINUTE - 1) / MINUTE} min left"

@Composable
internal fun HelperVoice(park: SafariPark, worker: SafariWorker, line: String, below: @Composable () -> Unit = {}) {
    val species = Safari.species(park, worker)
    ShopVoice(Dex.defaultForm(species).id, Dex.species(species).name, line, below = below)
}

@Composable
internal fun AskBox(park: SafariPark, ask: SafariAsk, onSend: () -> Unit, onJoin: () -> Unit) {
    val name = Dex.species(Safari.species(park, ask.resident)).name
    val helper = Dex.species(Safari.species(park, ask.kind.worker)).name
    HelperVoice(park, ask.kind.worker, SafariVoice.asks(ask, name)) {
        if (ask.left == null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Answer("You go, $helper", Modifier.weight(1f), onSend)
            Answer("I'll help", Modifier.weight(1f), onJoin)
        }
    }
}

@Composable
private fun Answer(label: String, modifier: Modifier, onClick: () -> Unit) = Row(
    modifier.defaultMinSize(minHeight = Spacing.Target).quietClickable(onClick = onClick).semantics(mergeDescendants = true) { role = Role.Button },
    horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically,
) {
    Glyph("chevron-right", Pixel.Danger, size = Sizes.IconS)
    Text(label, style = MaterialTheme.typography.bodyLarge)
}

@Composable
internal fun SafariNeeds(park: SafariPark, plot: Int, resident: SafariResident, onOpen: (SafariNeed) -> Unit) = GroupBox {
    val comfort = SafariComforts.of(park, resident)
    val great = SafariComforts.great(park, plot)
    val friend = Dex.species(resident.friend.species)
    SafariNeed.entries.forEach { need ->
        val on = need in great
        val detail = when (need) {
            SafariNeed.MEALS -> comfort.meal?.takeIf { comfort.mealMillis > 0 }?.let { "${it.label}${if (on) ", a favourite" else ""}, ${left(comfort.mealMillis)}" } ?: "Chansey's usual"
            SafariNeed.HOME -> "${SafariComforts.liked(park, resident)} of ${SafariComforts.slots(park, resident)} things it likes"
            SafariNeed.FRIENDS -> if (Safari.hasFriend(park, plot)) "${friend.name} lives next door" else if (on) "The whole family is here" else "Misses ${friend.name}"
            SafariNeed.PLAY -> comfort.toy?.let { if (on) "${it.label}, ${left(comfort.toyMillis)}" else "Tired of the ${it.label.lowercase()}" } ?: "Nothing to play with"
        }
        val part = when (need) {
            SafariNeed.MEALS -> comfort.mealMillis / SafariComforts.MEAL_MILLIS.toFloat()
            SafariNeed.HOME -> SafariComforts.liked(park, resident) / SafariComforts.slots(park, resident).toFloat()
            SafariNeed.FRIENDS -> if (on) 1f else HALF
            SafariNeed.PLAY -> comfort.toyMillis / SafariComforts.TOY_MILLIS.toFloat()
        }
        FactRow(
            need.label, detail, chevron = need != SafariNeed.FRIENDS,
            lead = {
                when (need) {
                    SafariNeed.MEALS -> PlainItemIcon((comfort.meal ?: SafariTaste.SWEET).item, size = Sizes.IconL)
                    SafariNeed.HOME -> SafariArt((comfort.things.firstOrNull() ?: SafariThing.BLUE_TENT).art, Sizes.IconL)
                    SafariNeed.FRIENDS -> Portrait(Dex.defaultForm(friend.id).id, false, "", size = Sizes.IconL)
                    SafariNeed.PLAY -> SafariArt((comfort.toy ?: SafariThing.TIRE).art, Sizes.IconL)
                }
            },
            trail = { Text(if (on) "Great" else "Fine", style = MaterialTheme.typography.bodyMedium, color = if (on) Pixel.Green else Pixel.InkSoft) },
            below = { PixelBar(part) },
            onClick = if (need == SafariNeed.FRIENDS) null else ({ onOpen(need) }),
        )
    }
}

internal val SafariNeed.label: String get() = when (this) {
    SafariNeed.MEALS -> "Meals"
    SafariNeed.HOME -> "Home"
    SafariNeed.FRIENDS -> "Friends"
    SafariNeed.PLAY -> "Play"
}

@Composable
internal fun ResidentVoice(park: SafariPark, plot: Int, resident: SafariResident, line: String = SafariVoice.says(park, plot, resident)) {
    val species = Safari.species(park, resident)
    ShopVoice(Dex.defaultForm(species).id, Dex.species(species).name, line, SafariVoice.mood(Safari.mood(park, plot)), resident in park.shiny)
}

@Composable
private fun SafariTile(name: String, note: String, on: Boolean, modifier: Modifier, onClick: () -> Unit, icon: @Composable () -> Unit) = Column(
    modifier.defaultMinSize(minHeight = Spacing.Target).pickFrame(on).quietClickable(onClick = onClick)
        .semantics(mergeDescendants = true) { selected = on; role = Role.Button }.padding(Spacing.S),
    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS),
) {
    icon()
    Text(name, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    Text(note, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.Center)
}

@Composable
internal fun MealSheet(park: SafariPark, plot: Int, resident: SafariResident, onServe: (SafariTaste) -> Unit, onClose: () -> Unit) = NavSheet("Meals", onClose) {
    val comfort = SafariComforts.of(park, resident)
    val favourite = SafariComforts.favourite(park, resident)
    var picked by remember(resident) { mutableStateOf(if (favourite in comfort.tried) favourite else SafariTaste.entries.first { it !in comfort.tried }) }
    var served by remember(resident) { mutableStateOf(false) }
    if (served) ResidentVoice(park, plot, resident, SafariVoice.tasted(park, resident)) else HelperVoice(park, SafariWorker.CHANSEY, SafariVoice.COOK)
    EvenGrid(SafariTaste.entries.size, if (wideText()) ACROSS_WIDE else ACROSS) { at, modifier ->
        val taste = SafariTaste.entries[at]
        SafariTile(taste.label, if (taste !in comfort.tried) "Not tried" else if (taste == favourite) "Favourite" else "Not keen", taste == picked, modifier, { picked = taste }) {
            PlainItemIcon(taste.item, size = Sizes.IconL)
        }
    }
    PixelButton(
        "Share a ${picked.label} meal ${safariMoney(SafariComforts.MEAL_PRICE)}", { onServe(picked); served = true }, Modifier.fillMaxWidth(),
        color = Module.WORLD.look.accent, main = true, enabled = SafariComforts.canServe(park, resident, picked),
    )
}

@Composable
internal fun ThingsSheet(park: SafariPark, plot: Int, resident: SafariResident, toys: Boolean, onChange: ((SafariPark) -> SafariPark) -> Unit, onClose: () -> Unit) =
    NavSheet("${Dex.species(Safari.species(park, resident)).name}'s things", onClose) {
        val comfort = SafariComforts.of(park, resident)
        var picked by remember(resident) {
            mutableStateOf(
                if (toys) SafariThing.toys.firstOrNull { it in park.things && it != comfort.toy } ?: SafariThing.toys.first { it !in park.things }
                else SafariThing.decor.filter { SafariComforts.likes(resident, it) && it !in comfort.things }.minByOrNull { it.price } ?: SafariThing.decor.first(),
            )
        }
        ResidentVoice(park, plot, resident, SafariVoice.hope(park, resident, if (toys) SafariNeed.PLAY else SafariNeed.HOME).takeIf { (if (toys) SafariNeed.PLAY else SafariNeed.HOME) !in SafariComforts.great(park, plot) } ?: SafariVoice.says(park, plot, resident))

        @Composable
        fun Shelf(things: List<SafariThing>) = EvenGrid(things.size, if (wideText()) ACROSS_WIDE else ACROSS) { at, modifier ->
            val thing = things[at]
            val note = when {
                thing in comfort.things -> if (SafariComforts.likes(resident, thing)) "Loves it" else "Out now"
                thing.toy && thing == comfort.toy -> if (comfort.toyMillis > 0) "Playing" else "Tired of it"
                thing !in park.things -> safariMoney(thing.price)
                thing.toy -> "Ready"
                SafariComforts.likes(resident, thing) -> "Likes it"
                else -> "Not its style"
            }
            SafariTile(thing.label, note, thing == picked, modifier, { picked = thing }) { SafariArt(thing.art, Sizes.IconL) }
        }
        if (toys) {
            WorldHead("Toy")
            Shelf(SafariThing.toys)
        } else {
            WorldHead("Around the home, ${comfort.things.size} of ${SafariComforts.slots(park, resident)}")
            val (liked, others) = SafariThing.decor.partition { SafariComforts.likes(resident, it) }
            Shelf(liked + others)
        }
        val thing = picked
        val owned = thing in park.things
        val out = thing in comfort.things
        val ready = if (!owned) park.money >= thing.price else if (thing.toy) SafariComforts.canPlay(park, resident, thing) else out || SafariComforts.canPlace(park, resident, thing)
        val label = when {
            !owned -> "Get ${thing.label} ${safariMoney(thing.price)}"
            thing.toy -> if (thing == comfort.toy) "Pick another toy" else "Play with the ${thing.label.lowercase()}"
            out -> "Put away"
            else -> if (ready) "Put out" else "No room"
        }
        PixelButton(label, {
            onChange { now ->
                val have = SafariComforts.buy(now, thing)
                if (thing.toy) SafariComforts.play(have, resident, thing) else if (out) SafariComforts.putAway(have, resident, thing) else SafariComforts.place(have, resident, thing)
            }
        }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true, enabled = ready)
    }
