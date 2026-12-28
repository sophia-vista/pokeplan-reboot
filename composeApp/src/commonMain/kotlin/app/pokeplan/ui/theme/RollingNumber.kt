package app.pokeplan.ui.theme

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import app.pokeplan.ui.PixelGlide
import app.pokeplan.ui.rememberGlide

private class RolledFrom(var text: String, var shown: String = text)

internal fun rollMillis(turning: Int): Int = PixelGlide.DIGIT_MS + PixelGlide.DIGIT_GAP_MS * (turning - 1).coerceAtLeast(0)

@Composable
fun RollingNumber(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    val seen = remember { RolledFrom(text) }
    val from = remember(text) { seen.shown.also { seen.shown = text } }
    val old = from.padStart(text.length)
    val same = old.length == text.length
    val turning = if (same) text.indices.filter { text[it] != old[it] && text[it].isDigit() } else emptyList()
    val whole = rollMillis(turning.size)
    val glide = rememberGlide(text, whole)
    if (!glide.moving || turning.isEmpty()) { Text(text, modifier, style = style, maxLines = 1); return }
    Row(modifier.clearAndSetSemantics { this.text = AnnotatedString(text) }) {
        text.forEachIndexed { i, digit ->
            val place = turning.indexOf(i)
            if (place < 0) Text(digit.toString(), style = style, maxLines = 1)
            else RollingDigit(old[i].toString(), digit.toString(), style) {
                val begins = PixelGlide.DIGIT_GAP_MS * (turning.size - 1 - place)
                PixelGlide.Out.transform(((glide.progress * whole - begins) / PixelGlide.DIGIT_MS).coerceIn(0f, 1f))
            }
        }
    }
}

@Composable
private fun RollingDigit(old: String, new: String, style: TextStyle, turned: () -> Float) {
    Layout({ Text(old, style = style, maxLines = 1); Text(new, style = style, maxLines = 1) }, Modifier.clipToBounds()) { parts, constraints ->
        val (was, now) = parts.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        layout(now.width, now.height) {
            val up = PixelGlide.snap(now.height * turned(), PixelGlide.artPixel(this@Layout))
            was.place(0, -up)
            now.place(0, now.height - up)
        }
    }
}
