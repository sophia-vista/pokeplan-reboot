package app.pokeplan.ui.link

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.pokeplan.kit.Calendars
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.ModuleLeadStage
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.LocalDate

/** Each LINK page has a place of its own (REP-191): the plain for Today, the square for People, the sunset, the post office. */
internal enum class LinkPlaceArt(val scene: String, val height: Dp) {
    TODAY("link-today", 208.dp), PEOPLE("link-people", 128.dp), MEMORIES("link-memories", 128.dp), REMINDERS("link-reminders", 128.dp),
}

@Composable
internal fun LinkScene(model: AppModel, place: LinkPlaceArt, openPokemon: (String) -> Unit) {
    ModuleLeadStage(
        model, Module.LINK, model.data.player.linkLead, model.store.moduleEvent(app.pokeplan.app.GameStore.LINK_LOG_PREFIX),
        scene = place.scene, height = place.height, openPokemon = openPokemon,
    )
}

/** One line of a page: what it is on the left, its value on the right, and a chevron when it opens something. */
@Composable
internal fun LinkLine(label: String, value: String = "", onClick: (() -> Unit)? = null) {
    RecordRow(
        label,
        trail = {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
                if (value.isNotEmpty()) Text(value, Modifier.widthIn(max = 220.dp), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.End)
                if (onClick != null) Glyph("chevron-right", Pixel.InkSoft, size = 16.dp)
            }
        },
        onClick = onClick, onClickLabel = "Open $label",
    )
}

/** A page heading with no box around what follows it. */
@Composable
internal fun Heading(text: String, modifier: Modifier = Modifier) {
    app.pokeplan.ui.theme.SectionLabel(text, modifier.fillMaxWidth())
}

/** "28 Dec": a day and month with no year and no weekday. */
internal fun dayMonth(day: LocalDate): String = "${day.dayOfMonth} ${Calendars.monthName(day.monthNumber, short = true)}"

internal fun weekdayShort(day: LocalDate): String = day.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }

@Composable
internal fun LinkColumn(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) { content() }
}
