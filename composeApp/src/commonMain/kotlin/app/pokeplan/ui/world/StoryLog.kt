package app.pokeplan.ui.world

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing

internal data class LoggedLine(val name: String?, val text: String)

internal fun autoAdvanceMillis(length: Int): Long = 1500L + 45L * length

@Composable
internal fun StoryLog(lines: List<LoggedLine>, background: Color = Color.Black.copy(alpha = 0.94f), ink: Color = Color.White, onClose: () -> Unit) {
    app.pokeplan.ui.BackHandler { onClose() }
    Column(
        Modifier.fillMaxSize().background(background)
            .clickable(remember { MutableInteractionSource() }, indication = null) {}
            .safeDrawingPadding().padding(Spacing.M),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        Row(Modifier.widthIn(max = 520.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Log", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = ink)
            PixelButton("Close", onClose, color = Pixel.InkSoft, compact = true)
        }
        LazyColumn(
            Modifier.weight(1f).widthIn(max = 520.dp).fillMaxWidth(),
            state = rememberLazyListState(initialFirstVisibleItemIndex = (lines.size - 1).coerceAtLeast(0)),
            verticalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            items(lines) { line ->
                Text(
                    buildAnnotatedString {
                        line.name?.let { withStyle(SpanStyle(color = SpeakerColor)) { append("$it: ") } }
                        append(line.text)
                    },
                    style = MaterialTheme.typography.bodyLarge, color = ink,
                )
            }
        }
    }
}
