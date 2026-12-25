package app.pokeplan.ui.link

import app.pokeplan.ui.theme.PixelButton
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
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
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.LocalDate
import app.pokeplan.app.moduleEvent

internal enum class LinkPlaceArt(val scene: String, val height: Dp) {
    TODAY("link-today", Sizes.TodayScene), PEOPLE("link-people", Sizes.PageScene), MEMORIES("link-memories", Sizes.PageScene), REMINDERS("link-reminders", Sizes.PageScene),
}

@Composable
internal fun LinkScene(model: AppModel, place: LinkPlaceArt, openPokemon: (String) -> Unit) {
    ModuleLeadStage(
        model, Module.LINK, model.data.player.linkLead, model.store.moduleEvent(app.pokeplan.app.GameStore.LINK_LOG_PREFIX),
        scene = place.scene, height = place.height, openPokemon = openPokemon,
    )
}

@Composable
internal fun ShowMore(left: Int, onClick: () -> Unit) {
    if (left > 0) PixelButton("Show more ($left left)", onClick, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
}

@Composable
internal fun LinkLine(label: String, value: String = "", chevron: Boolean = true, onClick: (() -> Unit)? = null) {
    RecordRow(
        label,
        trail = {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
                if (value.isNotEmpty()) Text(value, Modifier.widthIn(max = 220.dp), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft, textAlign = TextAlign.End)
                if (onClick != null && chevron) Glyph("chevron-right", Pixel.InkSoft, size = 16.dp)
            }
        },
        onClick = onClick, onClickLabel = "Open $label", trailShare = 0.65f,
    )
}

@Composable
internal fun Heading(text: String, modifier: Modifier = Modifier) {
    app.pokeplan.ui.theme.SectionLabel(text, modifier.fillMaxWidth())
}

internal fun dayMonth(day: LocalDate): String = app.pokeplan.ui.AppFormats.dayMonth(day)

internal fun weekdayShort(day: LocalDate): String = day.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }

@Composable
internal fun LinkColumn(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) { content() }
}

@Composable
internal fun SearchHeading(text: String, onSearch: (() -> Unit)?, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        app.pokeplan.ui.theme.SectionLabel(text, Modifier.weight(1f))
        if (onSearch != null) Box(
            Modifier.defaultMinSize(minWidth = Spacing.Target, minHeight = Spacing.Target).clickable(onClickLabel = "Search", role = Role.Button, onClick = onSearch),
            contentAlignment = Alignment.CenterEnd,
        ) { Text("Search", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
    }
}
