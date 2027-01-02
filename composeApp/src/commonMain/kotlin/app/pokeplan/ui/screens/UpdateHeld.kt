package app.pokeplan.ui.screens

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

enum class HeldReason { NO_ROOM, NO_COPY, FAILED }

data class HeldUpdate(val why: HeldReason, val missingBytes: Long? = null, val backupMillis: Long? = null)

@Composable
fun UpdateHeld(held: HeldUpdate, nowMillis: Long, onRetry: () -> Unit, onWithoutCopy: () -> Unit, onBackup: () -> Unit, darkTheme: Boolean = isSystemInDarkTheme()) {
    when (held.why) {
        HeldReason.NO_ROOM -> StartupQuestion("Free some space first", darkTheme) {
            Text(if (held.missingBytes != null) "This update changes how your data is stored. PokéLife copies it first, and there is no room for the copy." else "This update changes how your data is stored, and there is no room for it.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink) // copy-ok: warning or legal
            Text(held.missingBytes?.let { "Free about ${megabytes(it)} MB, then try again." } ?: "Free some space, then try again.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink) // copy-ok: warning or legal
            Text("Nothing was changed.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PixelButton("Try again", onRetry, Modifier.fillMaxWidth(), Pixel.Green)
            if (held.missingBytes != null) PixelButton("Go on without a copy", onWithoutCopy, Modifier.fillMaxWidth(), Pixel.InkSoft)
        }
        HeldReason.NO_COPY -> StartupQuestion("Your data could not be copied", darkTheme) {
            Text("This update changes how your data is stored. PokéLife copies it first, and that did not work.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink) // copy-ok: warning or legal
            Text("Restart the phone, then try again.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink)
            Text("Nothing was changed.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PixelButton("Try again", onRetry, Modifier.fillMaxWidth(), Pixel.Green)
            PixelButton("Go on without a copy", onWithoutCopy, Modifier.fillMaxWidth(), Pixel.InkSoft)
        }
        HeldReason.FAILED -> StartupQuestion("The update could not finish", darkTheme) {
            Text("Your data is as it was before the update.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink) // copy-ok: warning or legal
            Text("Try again, or wait for the next PokéLife update.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Ink) // copy-ok: warning or legal
            held.backupMillis?.let { Text("You can also go on from your last backup. It misses what you did since, but that stays on this phone and can come back later.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) } // copy-ok: warning or legal
            PixelButton("Try again", onRetry, Modifier.fillMaxWidth(), Pixel.Green)
            held.backupMillis?.let { PixelButton("Use backup from ${moment(it, nowMillis)}", onBackup, Modifier.fillMaxWidth(), Pixel.InkSoft, maxLines = 2) }
        }
    }
}

internal fun megabytes(bytes: Long): Long = maxOf(1L, (bytes + 1024 * 1024 - 1) / (1024 * 1024))

private fun moment(millis: Long, nowMillis: Long): String {
    val zone = TimeZone.currentSystemDefault()
    val at = Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone)
    val today = Instant.fromEpochMilliseconds(nowMillis).toLocalDateTime(zone).date
    return (if (at.date == today) "today" else AppFormats.date(at.date)) + ", " + AppFormats.time(at.time)
}
