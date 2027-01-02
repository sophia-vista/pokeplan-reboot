package app.pokeplan.ui.world

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.IntOffset
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.SpriteAction
import app.pokeplan.ui.launcher.Autotile
import app.pokeplan.ui.launcher.TownCell
import app.pokeplan.ui.launcher.alternatesFit
import app.pokeplan.ui.launcher.floorImage
import app.pokeplan.ui.launcher.townMap
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.world.Dungeons
import app.pokeplan.world.WorldLayer
import app.pokeplan.world.floor.FloorGenerator
import kotlin.math.ceil

internal class RegionFace(val place: String, val legend: Int, val team: List<Int>, val tiles: String = dungeonTiles(place))

internal fun regionFace(layer: WorldLayer): RegionFace = when (layer) {
    WorldLayer.RESCUE -> RegionFace("sky-tower", 384, listOf(25, 133), "rr-35")
    WorldLayer.EXPLORERS -> RegionFace("temporal-tower", 483, listOf(390, 252), "ex-045")
    WorldLayer.KANTO -> RegionFace("cerulean-cave", 150, listOf(1, 4, 7))
    WorldLayer.JOHTO -> RegionFace("tin-tower", 250, listOf(152, 155, 158))
    WorldLayer.HOENN -> RegionFace("sky-pillar", 384, listOf(252, 255, 258))
    WorldLayer.SINNOH -> RegionFace("distortion-world", 487, listOf(387, 390, 393))
    WorldLayer.UNOVA -> RegionFace("giant-chasm", 646, listOf(495, 498, 501))
    WorldLayer.KALOS -> RegionFace("terminus-cave", 718, listOf(650, 653, 656))
    WorldLayer.ALOLA -> RegionFace("ultra-megalopolis", 800, listOf(722, 725, 728))
    WorldLayer.GALAR -> RegionFace("energy-plant", 890, listOf(810, 813, 816))
    WorldLayer.PALDEA -> RegionFace("socarrat-trail", 1007, listOf(906, 909, 912))
    WorldLayer.HISUI -> RegionFace("temple-of-sinnoh", 493, listOf(722, 155, 501))
}

@Composable
internal fun RegionBanner(layer: WorldLayer, still: Boolean) {
    val face = remember(layer) { regionFace(layer) }
    val ground = floorImage(face.tiles)
    val walls = floorImage("${face.tiles}-auto")
    val fits = remember(ground) { ground?.let(::alternatesFit) }
    val seed = layer.ordinal
    val room = remember(layer) { FloorGenerator.hall(COLS, ROWS, seed.toLong()).townMap() }
    val label = remember(layer) { "${Dex.species(face.legend).name} in ${Dungeons.byId(face.place)?.name}" }
    val cast = remember(layer) {
        val middle = WIDE / 2
        val places = if (face.team.size == 2) listOf(middle - 20 to 106, middle + 20 to 106) else listOf(middle - 36 to 104, middle to 110, middle + 36 to 104)
        listOf(SceneSpot(Dex.defaultForm(face.legend).id, false, "", middle, LEGEND_FEET)) +
            face.team.zip(places) { id, (x, y) -> SceneSpot(Dex.defaultForm(id).id, false, "", x, y, action = SpriteAction.IDLE_UP) }
    }
    Box(Modifier.fillMaxWidth().border(Sizes.Line, Pixel.Ink).clearAndSetSemantics { contentDescription = label; role = Role.Image }) {
        GameScene(null, null, WIDE, HIGH, cast, still, backdrop = { scale ->
            if (ground != null && walls != null && fits != null) {
                val tile = ATLAS_TILE * scale
                val left = (size.width.toInt() - COLS * tile) / 2
                val top = (size.height.toInt() - ROWS * tile) / 2
                for (y in 0 until ROWS) for (x in 0 until COLS) {
                    val wall = room.at(x, y) == TownCell.WALL
                    val (across, down) = if (wall) Autotile.piece(room, x, y, seed) else room.atlas(x, y, seed).let { if (fits[it.first]) it else 0 to it.second }
                    drawTile(if (wall) walls else ground, across, down, IntOffset(left + x * tile, top + y * tile), tile)
                }
            }
        }) { wide -> ceil(wide / WIDE.toFloat()).toInt() }
    }
}

private const val COLS = 11
private const val ROWS = 5
private const val WIDE = COLS * ATLAS_TILE
private const val HIGH = ROWS * ATLAS_TILE
private const val LEGEND_FEET = 72
