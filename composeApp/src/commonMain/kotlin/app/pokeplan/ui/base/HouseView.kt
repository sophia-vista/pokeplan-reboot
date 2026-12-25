package app.pokeplan.ui.base

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.pokeplan.base.House
import app.pokeplan.base.HouseStage
import app.pokeplan.core.pokemon.CosmeticForms
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.ui.AnimatedSprite
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.LocalReduceMotion
import app.pokeplan.ui.screens.SectionGroup
import app.pokeplan.ui.rememberScene
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import kotlin.math.ceil
import kotlin.math.roundToInt
import app.pokeplan.app.chooseHouse
import app.pokeplan.app.housePoints
import app.pokeplan.app.moduleEvent

private class Crop(val left: Int, val top: Int, val width: Int, val height: Int)

private class Stand(val x: Int, val y: Int)

private val OUTSIDE = Crop(96, 96, 360, 200)
private val INSIDE = Crop(72, 96, 336, 304)
private val THUMB = Crop(212, 128, 128, 88)
private val FRONT = listOf(Stand(276, 284))
private val FLOOR = listOf(Stand(240, 340), Stand(188, 312), Stand(292, 312), Stand(208, 264), Stand(272, 264), Stand(240, 296))
private const val SPRITE_BOX_PX = 48

private val designs: Map<String, String> get() = House.DESIGNS.associateWith { it.replaceFirstChar(Char::uppercase) }

private fun art(design: String, stage: HouseStage, inside: Boolean): String =
    "world:team-base-${if (inside) "inside-" else ""}$design-${stage.art}"

internal fun houseStageOf(model: AppModel, design: String): HouseStage =
    if (model.data.houses.size > 1) HouseStage.FINISHED else House.stage(model.store.housePoints())

@Composable
private fun HousePicture(name: String, crop: Crop, party: List<OwnedPokemon>, stands: List<Stand>, description: String, modifier: Modifier = Modifier) {
    val image = rememberScene(name)
    val calm = LocalReduceMotion.current
    BoxWithConstraints(modifier.fillMaxWidth().semantics { contentDescription = description }, contentAlignment = Alignment.TopCenter) {
        val density = LocalDensity.current
        val available = with(density) { maxWidth.toPx() }
        val s = ceil(available / crop.width).toInt().coerceAtLeast(1)
        val width = (available / s).toInt().coerceAtMost(crop.width)
        val left = crop.left + (crop.width - width) / 2
        fun px(artPixels: Int) = with(density) { (artPixels * s).toDp() }
        Box(Modifier.size(px(width), px(crop.height)).clipToBounds()) {
            Canvas(Modifier.size(px(width), px(crop.height))) {
                image?.let {
                    drawImage(
                        it, srcOffset = IntOffset(left, crop.top), srcSize = IntSize(width, crop.height),
                        dstOffset = IntOffset.Zero, dstSize = IntSize(width * s, crop.height * s), filterQuality = FilterQuality.None,
                    )
                }
            }
            party.zip(stands).sortedBy { it.second.y }.forEach { (mon, at) ->
                AnimatedSprite(
                    mon.shownForm.id, mon.isShiny, mon.nickname,
                    Modifier.offset { IntOffset((at.x - left - SPRITE_BOX_PX / 2) * s, (at.y - crop.top - SPRITE_BOX_PX) * s) },
                    size = px(SPRITE_BOX_PX), animate = !calm, ground = 0.dp, fixedScale = s, cosmetic = CosmeticForms.artKey(mon),
                )
            }
        }
    }
}

@Composable
internal fun HouseOutside(model: AppModel, openPokemon: (String) -> Unit, onOpen: () -> Unit) {
    val design = model.data.house
    if (design == null) {
        app.pokeplan.ui.screens.ModuleLeadStage(model, app.pokeplan.ui.screens.Module.BASE, model.data.player.baseLead, model.store.moduleEvent(app.pokeplan.app.GameStore.BASE_LOG_PREFIX), openPokemon = openPokemon)
        return
    }
    val stage = houseStageOf(model, design)
    val lead = model.data.player.baseLead
    HousePicture(
        art(design, stage, false), OUTSIDE, listOfNotNull(lead), FRONT,
        "${designs[design]} house, ${stage.label.lowercase()}. Opens the inside",
        Modifier.clickable(onClickLabel = "Go inside", onClick = onOpen),
    )
}

@Composable
internal fun HouseLine(model: AppModel, onOpen: () -> Unit) {
    val label = when {
        model.data.house == null -> "Choose your house"
        model.data.houses.size < House.allowed(model.store.housePoints()) -> "Choose a new house"
        else -> return
    }
    Column {
        app.pokeplan.ui.screens.Rule()
        app.pokeplan.ui.screens.RecordRow(label, trail = { app.pokeplan.ui.Glyph("chevron-right", app.pokeplan.ui.theme.Pixel.InkSoft, size = app.pokeplan.ui.theme.Spacing.L) }, onClick = onOpen)
    }
}

@Composable
internal fun HouseView(model: AppModel) {
    val points = model.store.housePoints()
    val owned = model.data.houses
    val standing = model.data.house
    if (standing != null) {
        val stage = houseStageOf(model, standing)
        val party = model.data.player.partyOf(PartyIds.BASE)
        HousePicture(
            art(standing, stage, true), INSIDE, party, FLOOR,
            "Inside the ${designs[standing]} house" + if (party.isNotEmpty()) ", ${party.joinToString { it.nickname }}" else "",
        )
    }
    val next = House.nextAt(points)
    val goal = when {
        points < House.BUILDING_AT -> "to the building site"
        points < House.FINISHED_AT -> "to the finished house"
        else -> "to another house"
    }
    if (next != null) Text("$points of $next points $goal", style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
    val open = owned.size < House.allowed(points) || points < House.FINISHED_AT
    val shown = if (open) House.DESIGNS else owned
    SectionGroup {
        Text(
            when {
                owned.isEmpty() -> "Choose your house"
                owned.size < House.allowed(points) -> "Choose a new house"
                else -> "Your houses"
            },
            style = MaterialTheme.typography.titleMedium,
        )
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            shown.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    pair.forEach { design -> HouseTile(design, design == standing, Modifier.weight(1f)) { model.store.chooseHouse(design); model.haptic() } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f).height(1.dp))
                }
            }
        }
    }
}

@Composable
private fun HouseTile(design: String, standing: Boolean, modifier: Modifier, onPick: () -> Unit) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        HousePicture(
            art(design, HouseStage.FINISHED, false), THUMB, emptyList(), emptyList(), "${designs[design]} house",
            Modifier.clickable(onClickLabel = "Stand this house", onClick = onPick),
        )
        PixelButton(designs.getValue(design), onPick, Modifier.fillMaxWidth(), if (standing) Pixel.Ink else Pixel.InkSoft, compact = true, main = standing)
    }
}
