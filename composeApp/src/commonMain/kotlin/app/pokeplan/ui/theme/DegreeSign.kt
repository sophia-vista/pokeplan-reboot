package app.pokeplan.ui.theme

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

fun degreeSafe(text: String): AnnotatedString = buildAnnotatedString {
    append(text)
    text.forEachIndexed { i, c -> if (c == '°') addStyle(SpanStyle(fontWeight = FontWeight.Normal), i, i + 1) }
}
