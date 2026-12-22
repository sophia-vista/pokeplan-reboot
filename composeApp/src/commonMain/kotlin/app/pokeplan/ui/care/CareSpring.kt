package app.pokeplan.ui.care

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import app.pokeplan.ui.SceneImage
import kotlin.math.roundToInt

/** CARE's lead stage on Today (`assets/scenes/spring.png`). */
internal const val CARE_SPRING = "spring"

/** Art pixels hidden below the short stages, so the pool stays in view. */
internal const val SPRING_SHORT = 80

/** Calm's place: the Hot Spring of Explorers (`assets/sky-maps/P02P01A.png`). */
private const val CALM_SPRING = "map:sky-p02p01a"

/** Art pixels cut off the bottom of Calm's scene, so the pool sits in the middle. */
internal const val CALM_DROP = 100

@Composable
internal fun SpringScene(modifier: Modifier, pixel: Int, darkness: Float = 0f) = SceneImage(CALM_SPRING, modifier, darkness, scale = pixel, drop = CALM_DROP)

/** Screen pixels for one art pixel on CARE's stages: a scene and every Pokémon on it use the same. */
@Composable
internal fun springPixel(): Int = (LocalDensity.current.density * 2f).roundToInt().coerceAtLeast(2)
