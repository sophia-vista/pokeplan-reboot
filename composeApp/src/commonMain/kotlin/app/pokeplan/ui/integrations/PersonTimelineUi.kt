package app.pokeplan.ui.integrations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.pokeplan.integrations.PersonTimeline
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.short
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing

/**
 * A person's timeline (REP-122): what is directly tied to them, newest first: the memories they are in, the events they are on, their dates
 * and their open follow-ups. It reads only LINK's records and the people tied to PLAN events; it does not follow links on to bills or
 * chores (that would surprise). A memory or event opens at the record.
 */
@Composable
internal fun PersonTimeline(model: AppModel, personId: String) {
    val state = listOf(model.linkData, model.data, model.integrationData)
    val items = remember(personId, state) { personTimelineItems(model, personId) }
    if (items.size < 2) return
    var all by remember(personId) { mutableStateOf(false) }
    FieldLabel("Timeline")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        (if (all) items else items.take(PersonTimeline.SHOWN)).forEach { i ->
            val ref = i.ref
            RecordRow(i.title, listOf(i.day.short(), when (i.kind) { "memory" -> "memory"; "event" -> "event"; "date" -> "date"; "follow" -> "follow-up"; else -> "" }).filter { it.isNotBlank() }.joinToString(" · "),
                onClick = ref?.let { r -> { openRecord(model, r) } }, onClickLabel = "Open")
        }
        if (!all && items.size > PersonTimeline.SHOWN) PixelButton("Show all ${items.size}", { all = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}
