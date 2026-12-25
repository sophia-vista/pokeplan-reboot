package app.pokeplan.ui.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import app.pokeplan.plan.Rank
import app.pokeplan.plan.TaskFilter
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.RankBadge
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.app.plan.activeLists

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskFilterBox(model: AppModel, filter: TaskFilter, onChange: (TaskFilter) -> Unit, filtering: Boolean, onFiltering: (Boolean) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            PixelField(
                filter.query, { onChange(filter.copy(query = it)) }, Modifier.weight(1f), singleLine = true,
                placeholder = "Search",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )
            PixelButton("Filter", { onFiltering(!filtering) }, compact = true)
        }
        if (filtering) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            val lists = model.store.activeLists
            if (lists.isNotEmpty()) {
                FieldLabel("List")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    (lists.map { it.id to it.name } + (TaskFilter.INBOX to "No list")).forEach { (id, name) ->
                        TabButton(name, filter.listId == id, { onChange(filter.copy(listId = if (filter.listId == id) null else id)) })
                    }
                }
            }
            FieldLabel("Difficulty")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
                Rank.entries.forEach { r -> RankBadge(r, selected = filter.rank == r, onClick = { onChange(filter.copy(rank = if (filter.rank == r) null else r)) }) }
            }
        }
        // With the panel shut, the list and difficulty filters stay on screen as keys that remove them.
        if (!filtering && (filter.listId != null || filter.rank != null)) FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            filter.listId?.let { id -> TabButton((model.store.activeLists.firstOrNull { it.id == id }?.name ?: "No list") + " ×", true, { onChange(filter.copy(listId = null)) }) }
            filter.rank?.let { r -> TabButton("Rank ${r.name} ×", true, { onChange(filter.copy(rank = null)) }) }
        }
        if (filter.isNarrowed) PixelButton("Clear all", { onChange(TaskFilter()) }, color = Pixel.InkSoft, compact = true)
    }
}
