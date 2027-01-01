package app.pokeplan.ui.world

import androidx.compose.runtime.CompositionLocalProvider
import app.pokeplan.ui.theme.LocalInBox
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.pokeplan.app.world.pelagoAct
import app.pokeplan.app.world.pelagoCollect
import app.pokeplan.app.world.pelagoPlay
import app.pokeplan.app.world.pelagoSettle
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.pokemon.Items
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.PlainItemIcon
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.rememberInForeground
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.quietClickable
import app.pokeplan.world.Isle
import app.pokeplan.world.Pelago
import app.pokeplan.world.PelagoHaul
import app.pokeplan.world.PelagoState
import kotlinx.coroutines.delay

private const val PLATE_WIDE = 320
private const val PLATE_HIGH = 240
private const val SPRITE_EXTRA = 2
private const val TICK_MILLIS = 60_000L
private const val ACROSS = 4
private const val FACES = 2

private enum class PelagoStep { ISLE, RESIDENTS, GROW }

private val spots = mapOf(
    Isle.BEANS to listOf(70 to 170, 250 to 165, 105 to 205, 215 to 205, 60 to 120, 262 to 115, 160 to 215, 110 to 130),
    Isle.BERRIES to listOf(90 to 196, 160 to 214, 232 to 190, 125 to 176, 200 to 218, 62 to 160, 258 to 156, 165 to 185),
    Isle.CAVE to listOf(72 to 184, 242 to 160, 250 to 196, 112 to 212, 40 to 204, 206 to 218, 100 to 160, 276 to 180),
    Isle.TRAINING to listOf(120 to 92, 220 to 96, 70 to 130, 258 to 140, 170 to 84, 46 to 170, 272 to 180, 110 to 130),
    Isle.SPRING to listOf(130 to 196, 208 to 170, 90 to 150, 240 to 204, 70 to 110, 180 to 214, 110 to 100, 270 to 140),
)

private fun Isle.plate(grown: Boolean) = "pelago/" + if (this == Isle.TRAINING && grown) "training_grown" else name.lowercase()

@Composable
internal fun PelagoView(model: AppModel, onBack: () -> Unit) {
    var state by remember { mutableStateOf(model.store.pelagoSettle()) }
    var isle by remember { mutableStateOf(Isle.BEANS) }
    var step by remember { mutableStateOf(PelagoStep.ISLE) }
    var gift by remember { mutableStateOf<String?>(null) }
    val foreground = rememberInForeground()
    val still = model.stillMotion()
    LaunchedEffect(foreground) {
        while (foreground) {
            state = model.store.pelagoSettle()
            delay(TICK_MILLIS)
        }
    }
    val subtitle = if (step == PelagoStep.GROW) "Grow ${isle.label}" else "${isle.label}   ${isle.short}"
    SectionScaffold("Poké Pelago", subtitle, onBack = onBack, color = Module.WORLD.look.header, trailing = { Beans(state.beans) }, scroll = false, region = true) {
        if (step != PelagoStep.ISLE) UpTo { step = PelagoStep.ISLE }
        when (step) {
            PelagoStep.RESIDENTS -> Residents(state, isle) { species ->
                model.tap(Sfx.SELECT)
                state = model.store.pelagoAct { if (species in it.on(isle)) Pelago.remove(it, isle, species) else Pelago.place(it, isle, species) }
            }
            PelagoStep.ISLE, PelagoStep.GROW -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                val growing = step == PelagoStep.GROW
                IsleScene(isle, isle in state.grown || growing, state.on(isle), still)
                Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.L, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    val pick = { next: Isle ->
                        model.tap(Sfx.CURSOR)
                        isle = next
                        gift = null
                        step = PelagoStep.ISLE
                    }
                    if (growing) {
                        GrowPanel(state, isle) { model.tap(Sfx.ITEM_GET); state = model.store.pelagoAct { Pelago.grow(it, isle) }; step = PelagoStep.ISLE }
                        PixelButton("Back to the isle", { step = PelagoStep.ISLE }, Modifier.fillMaxWidth(), color = Pixel.InkSoft)
                        Strip(state, isle, pick)
                    } else {
                        Strip(state, isle, pick)
                        if (!state.waiting.empty) {
                            Waiting(state.waiting)
                            PixelButton("Collect all", {
                                model.tap(Sfx.ITEM_GET)
                                model.store.pelagoCollect()
                                state = model.store.pelagoSettle()
                            }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
                        } else {
                            About(state, isle)
                        }
                        gift?.let { Text(it, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink, textAlign = TextAlign.Center) }
                        PixelButton(playWords(state, isle), {
                            val got = model.store.pelagoPlay(isle)
                            model.tap(if (got.empty) Sfx.SELECT else Sfx.ITEM_GET)
                            gift = words(got)
                            state = model.store.pelagoSettle()
                        }, Modifier.fillMaxWidth(), color = Pixel.InkSoft, enabled = Pelago.canPlay(state, isle), maxLines = 2)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            PixelButton("Residents", { step = PelagoStep.RESIDENTS }, Modifier.weight(1f), color = Pixel.InkSoft)
                            PixelButton(if (isle in state.grown) "Grown" else "Grow", { step = PelagoStep.GROW }, Modifier.weight(1f), color = Pixel.InkSoft, enabled = isle !in state.grown)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Beans(count: Int) = Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
    Bean()
    Purse("$count", "Poké Beans")
}

@Composable
private fun IsleScene(isle: Isle, grown: Boolean, residents: List<Int>, still: Boolean) {
    val here = spots.getValue(isle).zip(residents).map { (spot, species) -> SceneSpot(Dex.defaultForm(species).id, false, nameOf(species), spot.first, spot.second) }
    GameScene(gamePicture(isle.plate(grown)), isle.label, PLATE_WIDE, PLATE_HIGH, here, still) { wide -> (wide / PLATE_WIDE).coerceAtLeast(1) + SPRITE_EXTRA }
}

@Composable
private fun Strip(state: PelagoState, picked: Isle, onPick: (Isle) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        Isle.entries.forEach { isle ->
            Column(
                Modifier.weight(1f).pickFrame(isle == picked).quietClickable { onPick(isle) }.semantics(mergeDescendants = true) { selected = isle == picked; contentDescription = isle.label }.padding(Spacing.Tight),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().aspectRatio(PLATE_WIDE / PLATE_HIGH.toFloat())) {
                    gamePicture(isle.plate(isle in state.grown))?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                }
                Text(isle.short, style = MaterialTheme.typography.bodySmall, color = Pixel.Ink, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun Waiting(haul: PelagoHaul) {
    var named by remember(haul) { mutableStateOf("") }
    val gathered = buildList {
        if (haul.beans > 0) add(null to haul.beans)
        haul.items.forEach { (item, count) -> add(item to count) }
    }
    GamePanel(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                    Text("Gathered in ${haul.hours} h", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
                    if (named.isNotEmpty()) Text(named, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
                haul.newcomers.take(FACES).forEach { species ->
                    val words = "${nameOf(species)} washed ashore"
                    Box(Modifier.quietClickable(onClickLabel = "Say the name") { named = words }) {
                        Portrait(Dex.defaultForm(species).id, false, words, size = pagePortraitSize())
                    }
                }
                if (haul.newcomers.size > FACES) Text("+${haul.newcomers.size - FACES}", style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
            }
            EvenGrid(gathered.size, if (wideText()) ACROSS - 1 else ACROSS) { at, modifier ->
                val (item, count) = gathered[at]
                val words = item?.let(Items::name) ?: "Poké Beans"
                Row(
                    modifier.heightIn(min = Spacing.Target).quietClickable(onClickLabel = "Say the name") { named = words }.clearAndSetSemantics { contentDescription = "$words, $count" },
                    horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item == null) Bean() else PlainItemIcon(item, size = Sizes.Icon)
                    Text("+$count", style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Bean() {
    gamePicture("pelago/bean")?.let { Image(it, null, Modifier.size(Sizes.Icon), filterQuality = FilterQuality.None) }
}

@Composable
private fun About(state: PelagoState, isle: Isle) {
    val here = state.on(isle)
    GamePanel(Modifier.fillMaxWidth()) {
        Text(isle.does, style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
        BookLine("Residents", "${here.size} of ${Pelago.seats(state, isle)}")
        if (here.isNotEmpty()) Text(here.joinToString { nameOf(it) }, style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft)
        if (state.waiting.hours >= Pelago.STORE_HOURS) Text("The isles are full. Collect first.", style = MaterialTheme.typography.bodySmall, color = Pixel.Gold)
    }
}

private fun playWords(state: PelagoState, isle: Isle): String {
    val left = Pelago.turns(state, isle)
    val verb = when (isle) {
        Isle.BEANS -> "Pick beans from the stalk"
        Isle.BERRIES -> "Shake the berry tree"
        Isle.CAVE -> "Dig in the wall"
        Isle.TRAINING -> "Cheer them on"
        Isle.SPRING -> "Call from the spring"
    }
    return when {
        left == 0 -> "$verb, none left for now"
        !Pelago.canPlay(state, isle) -> "Place a Pokémon here first"
        else -> "$verb, $left left"
    }
}

private fun words(gift: PelagoHaul): String = when {
    gift.beans > 0 -> "+${gift.beans} Poké Beans"
    gift.items.isNotEmpty() -> "${Items.name(gift.items.keys.first())} is in your Bag"
    gift.newcomers.isNotEmpty() -> "${nameOf(gift.newcomers.first())} washed ashore"
    else -> "Nothing this time"
}

@Composable
private fun GrowPanel(state: PelagoState, isle: Isle, onBuild: () -> Unit) {
    GamePanel(Modifier.fillMaxWidth()) {
        Text("Stage 2: more places", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
        BookLine("Residents", "${Pelago.SEATS} to ${Pelago.GROWN_SEATS}")
        BookLine("Cost", "${Pelago.GROW_BEANS} beans")
        BookLine("You have", "${state.beans} beans")
    }
    PixelButton("Build", onBuild, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, enabled = Pelago.canGrow(state, isle), main = true)
}

@Composable
private fun Residents(state: PelagoState, isle: Isle, onTap: (Int) -> Unit) {
    val here = state.on(isle)
    val ordered = remember(isle, state.met) { state.met.sortedByDescending { it in here } }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = Spacing.L), contentPadding = PaddingValues(vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        item { Text("Who lives here? ${here.size} of ${Pelago.seats(state, isle)}", style = MaterialTheme.typography.titleLarge, color = Pixel.Ink) }
        item { Text("${state.met.size} of ${Pelago.natives.size} Alolan Pokémon met", style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft) }
        items(ordered, key = { it }) { species ->
            val away = Isle.entries.firstOrNull { it != isle && species in state.on(it) }
            val note = when {
                species in here -> "Living here"
                away != null -> "On ${away.label}"
                else -> Dex.defaultForm(species).types.joinToString { it.name.lowercase().replaceFirstChar(Char::uppercase) }
            }
            CompositionLocalProvider(LocalInBox provides true) { GamePokemonRow(Dex.defaultForm(species).id, false, nameOf(species), note, picked = species in here) { onTap(species) } }
        }
    }
}

private fun nameOf(species: Int): String = Dex.species(species).name
