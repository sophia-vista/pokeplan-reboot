package app.pokeplan.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.ui.rememberScene
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

internal class EvolutionPlace(val area: String, val x: Int, val y: Int) {
    companion object {
        val Neutral = EvolutionPlace("fa-wild-plains", 228, 192)

        fun of(type: PokemonType?): EvolutionPlace = when (type) {
            PokemonType.FIRE -> EvolutionPlace("fa-scorched-plains", 228, 205)
            PokemonType.WATER -> EvolutionPlace("fa-shallow-beach", 276, 178)
            PokemonType.GRASS -> EvolutionPlace("fa-energetic-forest", 240, 228)
            PokemonType.ELECTRIC -> EvolutionPlace("fa-thunder-meadow", 228, 184)
            PokemonType.ICE -> EvolutionPlace("fa-frigid-cavern", 240, 196)
            PokemonType.FIGHTING -> EvolutionPlace("fa-mt-discipline", 240, 190)
            PokemonType.POISON -> EvolutionPlace("fa-poison-swamp", 342, 204)
            PokemonType.GROUND -> EvolutionPlace("fa-furnace-desert", 228, 222)
            PokemonType.FLYING -> EvolutionPlace("fa-sky-blue-plains", 140, 204)
            PokemonType.PSYCHIC -> EvolutionPlace("fa-ancient-relic", 240, 220)
            PokemonType.BUG -> EvolutionPlace("fa-secretive-forest", 228, 222)
            PokemonType.ROCK -> EvolutionPlace("fa-boulder-cave", 76, 196)
            PokemonType.GHOST -> EvolutionPlace("fa-darkness-ridge", 228, 150)
            PokemonType.DRAGON -> EvolutionPlace("fa-dragon-cave", 228, 214)
            PokemonType.DARK -> EvolutionPlace("fa-mt-moonview", 150, 170)
            PokemonType.STEEL -> EvolutionPlace("fa-power-plant", 240, 214)
            PokemonType.FAIRY -> EvolutionPlace("fa-beau-plains", 240, 222)
            else -> Neutral
        }
    }
}

private const val PLACE_ZOOM = 3f
private const val GROUND = 0.55f

@Composable
internal fun PlaceBackdrop(place: EvolutionPlace, content: @Composable BoxWithConstraintsScope.(ground: Dp, pixel: Int) -> Unit) {
    val image = rememberScene(place.area)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        if (image == null) {
            content(maxHeight * GROUND, (PLACE_ZOOM * density.density).roundToInt())
            return@BoxWithConstraints
        }
        val zoom = max((PLACE_ZOOM * density.density).roundToInt(), max(ceil(width.toFloat() / image.width).toInt(), ceil(height.toFloat() / image.height).toInt()))
        val wide = ceil(width.toFloat() / zoom).toInt().coerceAtMost(image.width)
        val tall = ceil(height.toFloat() / zoom).toInt().coerceAtMost(image.height)
        val left = (place.x - wide / 2).coerceIn(0, image.width - wide)
        val top = (place.y - (tall * GROUND).toInt()).coerceIn(0, image.height - tall)
        Canvas(Modifier.fillMaxSize()) {
            drawImage(image, IntOffset(left, top), IntSize(wide, tall), IntOffset.Zero, IntSize(wide * zoom, tall * zoom), filterQuality = FilterQuality.None)
        }
        content(with(density) { ((place.y - top) * zoom).toDp() }, zoom)
    }
}
