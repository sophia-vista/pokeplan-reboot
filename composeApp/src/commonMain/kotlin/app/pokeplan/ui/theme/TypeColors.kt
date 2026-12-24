package app.pokeplan.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import app.pokeplan.core.dex.PokemonType

private fun plateColor(type: PokemonType): Color = when (type) {
    PokemonType.BUG -> Color(0xFF91C12F)
    PokemonType.DARK -> Color(0xFF5A5465)
    PokemonType.DRAGON -> Color(0xFF0B6DC3)
    PokemonType.ELECTRIC -> Color(0xFFF4D23C)
    PokemonType.FAIRY -> Color(0xFFEC8FE6)
    PokemonType.FIGHTING -> Color(0xFFCE416B)
    PokemonType.FIRE -> Color(0xFFFF9D55)
    PokemonType.FLYING -> Color(0xFF8FA9DE)
    PokemonType.GHOST -> Color(0xFF5269AD)
    PokemonType.GRASS -> Color(0xFF63BC5A)
    PokemonType.GROUND -> Color(0xFFD97845)
    PokemonType.ICE -> Color(0xFF73CEC0)
    PokemonType.NORMAL -> Color(0xFF919AA2)
    PokemonType.POISON -> Color(0xFFAA6BC8)
    PokemonType.PSYCHIC -> Color(0xFFFA7179)
    PokemonType.ROCK -> Color(0xFFC5B78C)
    PokemonType.STEEL -> Color(0xFF5A8EA2)
    PokemonType.WATER -> Color(0xFF5090D6)
}

internal fun typeWash(type: PokemonType): Color = lerp(plateColor(type), Color.White, 0.55f)
