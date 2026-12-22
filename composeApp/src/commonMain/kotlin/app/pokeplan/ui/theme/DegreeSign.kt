package app.pokeplan.ui.theme

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

/**
 * The "°" of the bold game font is broken (it draws with stray dots), so that one character takes the regular weight.
 * The words are unchanged. Use it on any bold text that can hold a temperature.
 */
fun degreeSafe(text: String): AnnotatedString = buildAnnotatedString {
    append(text)
    text.forEachIndexed { i, c -> if (c == '°') addStyle(SpanStyle(fontWeight = FontWeight.Normal), i, i + 1) }
}
