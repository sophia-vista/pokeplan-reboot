package app.pokeplan.ui.world

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing

/** A place drawn on the square: its label and where its building stands, as fractions of the whole map. */
internal data class SquareSpot(val label: String, val x: Float, val y: Float, val open: () -> Unit)

/**
 * The game's own town square (Pokémon Square) with its places to tap. The same places are listed under it, so the labels
 * stay out of the screen reader's way.
 */
@Composable
internal fun TownSquare(spots: List<SquareSpot>) {
    Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).clipToBounds().clearAndSetSemantics {}) {
        SquarePicture(Modifier.fillMaxSize())
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val w = constraints.maxWidth
            val h = constraints.maxHeight
            spots.forEach { s ->
                Box(
                    // Centred on its building, kept inside the picture however large the text is.
                    Modifier.layout { measurable, c ->
                        val p = measurable.measure(c.copy(minWidth = 0, minHeight = 0))
                        layout(p.width, p.height) {
                            p.place((zoomed(s.x, FOCUS_X) * w - p.width / 2).toInt().coerceIn(0, (w - p.width).coerceAtLeast(0)), (zoomed(s.y, FOCUS_Y) * h - p.height / 2).toInt().coerceIn(0, (h - p.height).coerceAtLeast(0)))
                        }
                    }.defaultMinSize(minHeight = Spacing.Target).clickable(role = Role.Button, onClick = s.open),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(s.label, Modifier.background(Pixel.Panel).border(Sizes.Line, Pixel.Ink).padding(horizontal = Spacing.S, vertical = Spacing.XS), style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink)
                }
            }
        }
    }
}

/** The square drawn close on its plaza and the buildings round it, as the pages show it. */
@Composable
internal fun SquarePicture(modifier: Modifier) {
    Box(modifier.clipToBounds()) {
        WorldPicture("map:pokemon-square", Modifier.fillMaxSize().graphicsLayer { scaleX = ZOOM; scaleY = ZOOM; transformOrigin = TransformOrigin(FOCUS_X, FOCUS_Y) }, crop = true)
    }
}

private const val ZOOM = 1.4f
private const val FOCUS_X = 0.54f
private const val FOCUS_Y = 0.42f

/** Where a point of the whole picture lands once it is drawn close. */
private fun zoomed(at: Float, focus: Float) = focus + (at - focus) * ZOOM
