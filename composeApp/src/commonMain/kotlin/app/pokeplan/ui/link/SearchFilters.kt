package app.pokeplan.ui.link

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.pokeplan.link.HitKind
import app.pokeplan.link.LinkRules
import app.pokeplan.link.SearchFilter
import app.pokeplan.link.SearchStatus
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.ChoiceChip
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.theme.FieldLabel
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing

private val accent get() = ModuleAccent.LINK.accent

/**
 * The search's filters (LINK.md 2.5): the kinds of record as keys that switch on and off, and under **Filters** the relationship category,
 * person, chapter, year and, for dates and follow-ups, open or done. Every one narrows the results and none stores anything.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchFilters(model: AppModel, filter: SearchFilter, onChange: (SearchFilter) -> Unit) {
    val data = model.linkData
    var open by remember { mutableStateOf(!filter.isEmpty && filter.copy(kinds = emptySet()) != SearchFilter()) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            HitKind.entries.forEach { k ->
                ChoiceChip(k.plural, k in filter.kinds, { onChange(filter.copy(kinds = if (k in filter.kinds) filter.kinds - k else filter.kinds + k)) }, key = accent)
            }
        }
        PixelButton(if (open) "Fewer filters" else "Filters", { open = !open }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        if (open) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            val categories = LinkRules.categories(data)
            if (categories.isNotEmpty()) PixelDropdown(listOf<String?>(null) + categories, filter.category, { it ?: "Any category" }, { onChange(filter.copy(category = it)) }, Modifier.fillMaxWidth(), key = accent, label = "Category")
            if (data.people.isNotEmpty()) PersonPicker(data.people, filter.personId) { onChange(filter.copy(personId = it)) }
            val eras = data.eras
            if (eras.isNotEmpty()) PixelDropdown(listOf<String?>(null) + eras.map { it.id }, filter.eraId, { id -> eras.firstOrNull { it.id == id }?.title ?: "Any chapter" }, { onChange(filter.copy(eraId = it)) }, Modifier.fillMaxWidth(), key = accent, label = "Chapter")
            val years = LinkRules.memoryYears(data)
            if (years.isNotEmpty()) PixelDropdown(listOf<Int?>(null) + years, filter.year, { it?.toString() ?: "Any year" }, { onChange(filter.copy(year = it)) }, Modifier.fillMaxWidth(), key = accent, label = "Year")
            PixelDropdown(listOf<SearchStatus?>(null) + SearchStatus.entries, filter.status, { it?.label ?: "Any status" }, { onChange(filter.copy(status = it)) }, Modifier.fillMaxWidth(), key = accent, label = "Date or follow-up")
        }
        if (!filter.isEmpty) PixelButton("Clear filters", { onChange(SearchFilter()) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

/**
 * The Memories timeline's filter: by a group of people (the group keys People uses, always on show, tap again to drop it), and under
 * **Filter the timeline** by a person who was there, by chapter and by a range of years. It narrows what the timeline lists and stores
 * nothing; **Clear filters** brings every memory back.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TimelineFilters(model: AppModel, filter: app.pokeplan.link.TimelineFilter, onChange: (app.pokeplan.link.TimelineFilter) -> Unit) {
    val data = model.linkData
    var open by remember { mutableStateOf(!filter.isEmpty) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        val groups = data.settings.groups.filter { g ->
            data.memories.any { m -> m.personIds.any { id -> data.people.firstOrNull { it.id == id }?.let { g.id in it.groupIds } == true } }
        }
        if (groups.isNotEmpty()) {
            FieldLabel("Groups")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                groups.forEach { g -> ChoiceChip(g.name, filter.groupId == g.id, { onChange(filter.copy(groupId = if (filter.groupId == g.id) null else g.id)) }, key = accent) }
            }
        }
        PixelButton(if (open) "Fewer filters" else "Filter the timeline", { open = !open }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        if (open) {
            val people = data.people.filter { p -> data.memories.any { p.id in it.personIds } }
            if (people.isNotEmpty()) PersonPicker(people, filter.personId) { onChange(filter.copy(personId = it)) }
            if (data.eras.isNotEmpty()) PixelDropdown(listOf<String?>(null) + data.eras.map { it.id }, filter.eraId, { id -> data.eras.firstOrNull { it.id == id }?.title ?: "Any chapter" }, { onChange(filter.copy(eraId = it)) }, Modifier.fillMaxWidth(), key = accent, label = "Chapter")
            val years = LinkRules.memoryYears(data)
            if (years.isNotEmpty()) {
                PixelDropdown(listOf<Int?>(null) + years.sorted(), filter.fromYear, { it?.toString() ?: "Any year" }, { onChange(filter.copy(fromYear = it)) }, Modifier.fillMaxWidth(), key = accent, label = "From")
                PixelDropdown(listOf<Int?>(null) + years, filter.toYear, { it?.toString() ?: "Any year" }, { onChange(filter.copy(toYear = it)) }, Modifier.fillMaxWidth(), key = accent, label = "To")
            }
            if (!filter.isEmpty) PixelButton("Clear filters", { onChange(app.pokeplan.link.TimelineFilter()) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
    }
}
