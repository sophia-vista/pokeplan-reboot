package app.pokeplan.ui.care

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import app.pokeplan.ui.SceneImage
import kotlin.math.roundToInt

internal const val CARE_SPRING = "spring"

internal const val SPRING_SHORT = 80

private const val CALM_SPRING = "map:sky-p02p01a"

internal const val CALM_DROP = 100

@Composable
internal fun SpringScene(modifier: Modifier, pixel: Int, drop: Int = CALM_DROP) = SceneImage(CALM_SPRING, modifier, scale = pixel, drop = drop)

@Composable
internal fun springPixel(): Int = (LocalDensity.current.density * 2f).roundToInt().coerceAtLeast(2)
