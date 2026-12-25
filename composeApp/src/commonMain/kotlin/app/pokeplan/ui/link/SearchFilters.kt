package app.pokeplan.ui.link

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.PixelKey
import app.pokeplan.link.HitKind
import app.pokeplan.link.LinkRules
import app.pokeplan.link.SearchFilter
import app.pokeplan.link.SearchStatus
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.ChoiceChip
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing

private val accent get() = ModuleAccent.LINK.accent

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchFilters(model: AppModel, filter: SearchFilter, onChange: (SearchFilter) -> Unit) {
    val data = model.linkData
    val active = buildList<Pair<String, SearchFilter>> {
        filter.kinds.forEach { k -> add(k.plural to filter.copy(kinds = filter.kinds - k)) }
        filter.category?.let { add(it to filter.copy(category = null)) }
        data.people.firstOrNull { it.id == filter.personId }?.let { add(LinkRules.displayName(it) to filter.copy(personId = null)) }
        data.eras.firstOrNull { it.id == filter.eraId }?.let { add(it.title to filter.copy(eraId = null)) }
        filter.year?.let { add(it.toString() to filter.copy(year = null)) }
        filter.status?.let { add(it.label to filter.copy(status = null)) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        ActiveChips(active.map { (label, without) -> label to { onChange(without) } })
        Accordion("More filters") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    HitKind.entries.forEach { k ->
                        ChoiceChip(k.plural, k in filter.kinds, { onChange(filter.copy(kinds = if (k in filter.kinds) filter.kinds - k else filter.kinds + k)) }, key = accent)
                    }
                }
                val categories = LinkRules.categories(data)
                if (categories.isNotEmpty()) PixelDropdown(listOf<String?>(null) + categories, filter.category, { it ?: "Any category" }, { onChange(filter.copy(category = it)) }, Modifier.fillMaxWidth(), key = accent, label = "Category")
                if (data.people.isNotEmpty()) PersonPicker(data.people.filter { !it.archived || it.id == filter.personId }, filter.personId, "Anyone") { onChange(filter.copy(personId = it)) }
                val eras = data.eras
                if (eras.isNotEmpty()) PixelDropdown(listOf<String?>(null) + eras.map { it.id }, filter.eraId, { id -> eras.firstOrNull { it.id == id }?.title ?: "Any chapter" }, { onChange(filter.copy(eraId = it)) }, Modifier.fillMaxWidth(), key = accent, label = "Chapter")
                val years = LinkRules.memoryYears(data)
                if (years.isNotEmpty()) PixelDropdown(listOf<Int?>(null) + years, filter.year, { it?.toString() ?: "Any year" }, { onChange(filter.copy(year = it)) }, Modifier.fillMaxWidth(), key = accent, label = "Year")
                PixelDropdown(listOf<SearchStatus?>(null) + SearchStatus.entries, filter.status, { it?.label ?: "Any status" }, { onChange(filter.copy(status = it)) }, Modifier.fillMaxWidth(), key = accent, label = "Date or follow-up")
            }
        }
        if (!filter.isEmpty) PixelButton("Clear filters", { onChange(SearchFilter()) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveChips(chips: List<Pair<String, () -> Unit>>) {
    if (chips.isEmpty()) return
    PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        chips.forEach { (label, remove) ->
            PixelKey(remove, Modifier.semantics { contentDescription = "Remove $label" }, key = accent, selected = true, compact = true) { look ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = look.ink)
                    Glyph("close", look.ink, size = 12.dp)
                }
            }
        }
    }
}

@Composable
internal fun TimelineFilters(model: AppModel, filter: app.pokeplan.link.TimelineFilter, onChange: (app.pokeplan.link.TimelineFilter) -> Unit) {
    val data = model.linkData
    val active = buildList<Pair<String, app.pokeplan.link.TimelineFilter>> {
        data.people.firstOrNull { it.id == filter.personId }?.let { add(LinkRules.displayName(it) to filter.copy(personId = null)) }
        data.eras.firstOrNull { it.id == filter.eraId }?.let { add(it.title to filter.copy(eraId = null)) }
        filter.fromYear?.let { add("From $it" to filter.copy(fromYear = null)) }
        filter.toYear?.let { add("To $it" to filter.copy(toYear = null)) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        ActiveChips(active.map { (label, without) -> label to { onChange(without) } })
        Accordion("More filters") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                val people = data.people.filter { p -> data.memories.any { p.id in it.personIds } }
                if (people.isNotEmpty()) PersonPicker(people, filter.personId, "Anyone") { onChange(filter.copy(personId = it)) }
                if (data.eras.isNotEmpty()) PixelDropdown(listOf<String?>(null) + data.eras.map { it.id }, filter.eraId, { id -> data.eras.firstOrNull { it.id == id }?.title ?: "Any chapter" }, { onChange(filter.copy(eraId = it)) }, Modifier.fillMaxWidth(), key = accent, label = "Chapter")
                val years = LinkRules.memoryYears(data)
                if (years.isNotEmpty()) {
                    PixelDropdown(listOf<Int?>(null) + years.sorted(), filter.fromYear, { it?.toString() ?: "Any year" }, { onChange(filter.copy(fromYear = it)) }, Modifier.fillMaxWidth(), key = accent, label = "From")
                    PixelDropdown(listOf<Int?>(null) + years, filter.toYear, { it?.toString() ?: "Any year" }, { onChange(filter.copy(toYear = it)) }, Modifier.fillMaxWidth(), key = accent, label = "To")
                }
            }
        }
        if (!filter.isEmpty) PixelButton("Clear filters", { onChange(app.pokeplan.link.TimelineFilter()) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}
