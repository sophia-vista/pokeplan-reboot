package app.pokeplan.ui.plan.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.pokeplan.plan.notes.NoteField
import app.pokeplan.plan.notes.NoteFieldKind
import app.pokeplan.plan.notes.NoteFields
import app.pokeplan.plan.notes.NoteType
import app.pokeplan.ui.AppFormats
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.SettingLine
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.ToggleRow

private fun shown(field: NoteField, value: String?): String = when {
    value.isNullOrBlank() -> ""
    field.kind == NoteFieldKind.DATE -> NoteFields.date(value)?.let(AppFormats::date).orEmpty()
    field.kind == NoteFieldKind.CHOICE -> value.takeIf { it in field.choices }.orEmpty()
    else -> value
}

internal fun fieldSummary(type: NoteType, values: Map<String, String>): String {
    val all = NoteFields.of(type)
    val choice = all.firstOrNull { it.kind == NoteFieldKind.CHOICE }?.let { shown(it, values[it.key]) }.orEmpty()
    val date = all.filter { it.kind == NoteFieldKind.DATE }.firstNotNullOfOrNull { f -> shown(f, values[f.key]).takeIf { it.isNotEmpty() }?.let { "${f.label} $it" } }.orEmpty()
    return listOf(choice, date).filter { it.isNotEmpty() }.joinToString(", ")
}

@Composable
internal fun NoteFieldLines(model: AppModel, type: NoteType, values: Map<String, String>, counting: Set<String>, set: (String, String) -> Unit, count: (String, Boolean) -> Unit) {
    val all = NoteFields.of(type)
    if (all.isEmpty()) return
    var editing by remember(type) { mutableStateOf<NoteField?>(null) }
    Column(Modifier.fillMaxWidth().padding(bottom = Spacing.M)) {
        HorizontalDivider(color = Pixel.Border)
        all.forEach { field ->
            SettingLine(field.label, shown(field, values[field.key]), { editing = field }, placeholder = "Not set", end = true)
            if (field.counts && shown(field, values[field.key]).isNotEmpty()) ToggleRow(
                "Countdown to ${field.key}", field.key in counting, Modifier.padding(vertical = Spacing.S), detail = "Shows the title in Events",
            ) { count(field.key, it) }
        }
    }
    editing?.let { field ->
        val done = { editing = null }
        NavSheet(field.label, done) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                when (field.kind) {
                    NoteFieldKind.CHOICE -> field.choices.forEach { c -> SheetRow(c, selected = values[field.key] == c) { set(field.key, c); done() } }
                    NoteFieldKind.DATE -> PixelDateField(
                        NoteFields.date(values[field.key]), model.store.today, ModuleAccent.PLAN.accent,
                        { picked -> set(field.key, picked?.toString().orEmpty()) }, noneLabel = "None",
                    )
                    NoteFieldKind.TEXT -> PixelField(values[field.key].orEmpty(), { set(field.key, it.take(NoteFields.MAX_TEXT).replace("\n", " ")) }, Modifier.fillMaxWidth(), placeholder = field.label, singleLine = true)
                }
                if (field.kind != NoteFieldKind.CHOICE) PixelButton("Done", done, Modifier.fillMaxWidth())
            }
        }
    }
}
