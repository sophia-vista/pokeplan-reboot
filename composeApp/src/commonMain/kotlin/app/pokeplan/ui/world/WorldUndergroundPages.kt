package app.pokeplan.ui.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.Portrait
import app.pokeplan.ui.pagePortraitSize
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.world.DeepSeam
import app.pokeplan.world.DigCave
import app.pokeplan.world.DigFind
import app.pokeplan.world.DigMod
import app.pokeplan.world.DigProgress
import app.pokeplan.world.Museum
import app.pokeplan.world.SecretBase
import kotlin.math.ceil

private const val FLOOR_SCALE = 3

@Composable
private fun DigPageColumn(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.M)) { content() }
}

@Composable
internal fun DigMuseum(progress: DigProgress) {
    DigPageColumn {
        Soft("Dig a fossil ${Museum.PIECES} times to stand up its skeleton. Each one pays ${Museum.REWARD} spheres.")
        Column {
            Museum.exhibits.forEach { exhibit ->
                val pieces = Museum.pieces(progress, exhibit)
                val needed = Museum.needed(exhibit)
                val done = pieces == needed
                FactRow(
                    Dex.species(exhibit.species).name, exhibit.fossils.joinToString(" and ") { it.label },
                    lead = {
                        if (done) Portrait(Dex.defaultForm(exhibit.species).id, false, "", size = pagePortraitSize())
                        else Box(Modifier.height(pagePortraitSize()), contentAlignment = Alignment.Center) { DigPicture(exhibit.fossils.first(), pagePortraitSize(), pieces > 0) }
                    },
                    value = if (done) "On show" else "$pieces of $needed",
                    below = { PixelBar(pieces.toFloat() / needed, color = Module.WORLD.look.accent) },
                )
            }
        }
    }
}

@Composable
internal fun DigSeam(progress: DigProgress, onDive: (Set<DigMod>) -> Unit) {
    var mods by remember { mutableStateOf(emptySet<DigMod>()) }
    DigPageColumn {
        Box(Modifier.fillMaxWidth().height(Sizes.SpriteS * 2).clipToBounds()) { CaveBackdrop(DigCave.LAVA, Modifier.matchParentSize()) }
        Soft("Walls as hard as wall ${DeepSeam.DEPTH + 1} from the start. Harder rules pay more spheres. Go as often as you like.")
        val (found, all) = DeepSeam.plates(progress)
        Text(
            when {
                progress.giant -> "Regigigas is awake."
                found == all -> "All $all Plates found. Something sleeps at wall ${DeepSeam.GIANT_WALL}."
                else -> "Plates found: $found of $all."
            },
            style = MaterialTheme.typography.bodyLarge,
        )
        Column {
            DigMod.entries.forEach { mod ->
                val on = mod in mods
                FactRow(
                    "${mod.label}, spheres +${mod.bonus}%", mod.detail, value = if (on) "On" else "Off",
                    onClick = { mods = if (on) mods - mod else mods + mod },
                )
            }
        }
        PixelButton("Go down", { onDive(mods) }, Modifier.fillMaxWidth(), color = Module.WORLD.look.accent, main = true)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DigBase(progress: DigProgress, onChange: ((DigProgress) -> DigProgress) -> Unit) {
    var spot by remember { mutableStateOf<Int?>(null) }
    DigPageColumn {
        Box(Modifier.fillMaxWidth().border(Sizes.Line, Pixel.Outline).clipToBounds()) {
            StoneFloor(Modifier.matchParentSize())
            Column(Modifier.fillMaxWidth().padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                repeat(SecretBase.ROWS) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        repeat(SecretBase.COLUMNS) { column ->
                            val here = row * SecretBase.COLUMNS + column
                            val find = progress.base[here]
                            Box(
                                Modifier.weight(1f).aspectRatio(1f)
                                    .border(Sizes.Line, if (spot == here) Module.WORLD.look.accent else Pixel.Border)
                                    .clickable(role = Role.Button) { spot = here.takeIf { it != spot } }
                                    .semantics { selected = spot == here; contentDescription = find?.label ?: "Empty spot ${here + 1}" },
                                contentAlignment = Alignment.Center,
                            ) { find?.let { DigPicture(it, Sizes.SpriteS) } }
                        }
                    }
                }
                Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(Spacing.L)) {
                    progress.crew.forEach { AnimatedSprite(Dex.defaultForm(it.species).id, false, Dex.species(it.species).name, size = Sizes.SpriteS, ground = 0.dp, fixedScale = 2) }
                }
            }
        }
        val at = spot
        if (at == null) Soft("Tap a spot, then pick something you dug up.")
        else {
            if (at in progress.base) PixelButton("Put it away", { onChange { SecretBase.place(it, at, null) } }, Modifier.fillMaxWidth(), color = Pixel.InkSoft, compact = true)
            val owned = DigFind.entries.filter { it in progress.finds }
            if (owned.isEmpty()) Soft("Nothing dug up yet.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                owned.forEach { find ->
                    Box(Modifier.clickable(role = Role.Button) { onChange { SecretBase.place(it, at, find) } }.semantics { contentDescription = find.label }) {
                        DigPicture(find, Sizes.SpriteS)
                    }
                }
            }
        }
    }
}

@Composable
private fun StoneFloor(modifier: Modifier) {
    val image by produceState<ImageBitmap?>(null) { value = loadDig("stone_floor") }
    Canvas(modifier) {
        val floor = image ?: return@Canvas
        val tile = floor.width * FLOOR_SCALE
        for (y in 0 until ceil(size.height / tile).toInt()) for (x in 0 until ceil(size.width / tile).toInt()) {
            drawImage(floor, IntOffset.Zero, IntSize(floor.width, floor.height), IntOffset(x * tile, y * tile), IntSize(tile, tile), filterQuality = FilterQuality.None)
        }
    }
}
