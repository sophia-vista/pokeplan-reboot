package app.pokeplan.ui.plan

import app.pokeplan.ui.theme.GroupLine
import app.pokeplan.ui.theme.GroupBox
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import app.pokeplan.plan.DayTimeline
import app.pokeplan.plan.PlanSuggestions
import app.pokeplan.plan.Suggestion
import app.pokeplan.plan.Task
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.Spacing
import kotlinx.datetime.LocalDate
import app.pokeplan.app.plan.acceptSuggestions

/**
 * Optional planning suggestions (PLAN 3.4A): "Suggest times" in the calendar's menu proposes a free hour for each task in the tray, using only
 * the gaps between what is already on the day. Nothing is scheduled until the player accepts a row (or all of them).
 */
@Composable
internal fun PlanSuggestionsBox(model: AppModel, candidates: List<Task>, plan: DayTimeline.Plan, day: LocalDate, close: () -> Unit) {
    if (candidates.isEmpty()) return
    val store = model.store
    fun suggest() = PlanSuggestions.suggest(
        candidates, plan.blocks.map { it.startMinute until it.endMinute } + plan.events.map { it.startMinute until it.endMinute }, day, store.now,
    )
    val shown = remember(day) { suggest() }
    val byId = candidates.associateBy { it.id }
    val rows = shown.filter { it.taskId in byId }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (rows.isEmpty()) Text("No free time found.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        if (rows.isNotEmpty()) GroupBox { rows.forEachIndexed { i, s ->
            if (i > 0) GroupLine()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${clock(s.start)}, ${byId.getValue(s.taskId).title}", Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Text("${s.minutes} min", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                PixelIconButton("check", "Plan ${byId.getValue(s.taskId).title} at ${clock(s.start)}", { store.acceptSuggestions(listOf(s)) }, Pixel.Green)
            }
        } }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (rows.size > 1) PixelButton("Plan all", { store.acceptSuggestions(rows) }, color = Pixel.Tone, compact = true, main = true)
            PixelButton(if (rows.isEmpty()) "Close" else "Dismiss", close, color = Pixel.InkSoft, compact = true)
        }
    }
}
