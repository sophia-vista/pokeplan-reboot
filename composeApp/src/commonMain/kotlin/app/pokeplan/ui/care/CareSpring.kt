package app.pokeplan.ui.care

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt

/** CARE's place: the Lavaridge hot spring (`assets/scenes/spring.png`). */
internal const val CARE_SPRING = "spring"

/** Art pixels hidden below the short stages, so the pool stays in view. */
internal const val SPRING_SHORT = 80

/** Screen pixels for one art pixel on CARE's stages: the spring and every Pokémon on it use the same. */
@Composable
internal fun springPixel(): Int = (LocalDensity.current.density * 2f).roundToInt().coerceAtLeast(2)
