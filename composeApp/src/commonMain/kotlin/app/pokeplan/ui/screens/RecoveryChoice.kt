package app.pokeplan.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelTheme
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
fun RecoveryChoice(olderFromMillis: Long?, onRetry: () -> Unit, onOlder: () -> Unit, onFresh: () -> Unit, darkTheme: Boolean = isSystemInDarkTheme()) = StartupQuestion("Your data could not be opened", darkTheme) {
    Text("It was damaged, and no backup on this phone could be opened.", style = MaterialTheme.typography.bodyMedium) // copy-ok: warning or legal
    if (olderFromMillis != null) {
        Text("Older files from ${date(olderFromMillis)} are here.", style = MaterialTheme.typography.bodyMedium)
        Text("They miss everything done since.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    }
    Text("If you saved a backup file, start fresh and restore it from Settings.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) // copy-ok: warning or legal
    Text("Nothing is deleted either way.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    PixelButton("Try again", onRetry, Modifier.fillMaxWidth(), Pixel.Green)
    if (olderFromMillis != null) PixelButton("Use the older data", onOlder, Modifier.fillMaxWidth(), Pixel.InkSoft)
    PixelButton("Start fresh", onFresh, Modifier.fillMaxWidth(), Pixel.InkSoft)
}

@Composable
internal fun StartupQuestion(title: String, darkTheme: Boolean, content: @Composable ColumnScope.() -> Unit) {
    PixelTheme(darkTheme) {
        Box(Modifier.fillMaxSize().background(Pixel.Paper).safeDrawingPadding(), contentAlignment = Alignment.Center) {
            TextBox(Modifier.padding(Spacing.L)) {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    PixelTitle(title, maxLines = 3)
                    content()
                }
            }
        }
    }
}

private fun date(millis: Long): String = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault()).date.let { app.pokeplan.ui.AppFormats.date(it) }
