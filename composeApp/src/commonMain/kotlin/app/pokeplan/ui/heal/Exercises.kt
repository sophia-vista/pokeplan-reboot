package app.pokeplan.ui.heal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import app.pokeplan.heal.ExerciseLine
import app.pokeplan.heal.HealRules
import app.pokeplan.ui.screens.ChoiceChip
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.ui.theme.DecimalField
import app.pokeplan.ui.theme.DigitsField
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing

/** One exercise line while it is being typed: every part is text until it is saved (HEAL.md 4.3, as built: a finished workout logged afterwards). */
internal data class ExerciseDraft(val name: String = "", val sets: String = "", val reps: String = "", val load: String = "", val minutes: String = "")

internal fun List<ExerciseLine>.toDrafts(): List<ExerciseDraft> = map { e ->
    ExerciseDraft(e.name, e.sets?.toString().orEmpty(), e.reps?.toString().orEmpty(), e.load?.let { HealRules.format(it) }.orEmpty(), e.minutes?.toString().orEmpty())
}

internal fun List<ExerciseDraft>.toLines(unit: String): List<ExerciseLine> = map { d ->
    ExerciseLine(d.name, d.sets.toIntOrNull(), d.reps.toIntOrNull(), d.load.replace(',', '.').toDoubleOrNull(), unit, d.minutes.toIntOrNull())
}

/** The editor for a workout's exercises: up to [HealRules.EXERCISES_MAX] lines; a name suggests names the player used before (no built-in library). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExercisesEditor(drafts: SnapshotStateList<ExerciseDraft>, unit: String, usedNames: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FormLabel("Exercises (optional)")
        drafts.forEachIndexed { i, d ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                    PixelField(
                        d.name, { drafts[i] = d.copy(name = it.take(HealRules.EXERCISE_NAME_MAX)) }, Modifier.weight(1f), singleLine = true, label = "Exercise ${i + 1}",
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                    PixelButton("Remove", { drafts.removeAt(i) }, color = Pixel.InkSoft, compact = true)
                }
                val typed = d.name.trim()
                val suggestions = if (typed.isEmpty()) emptyList() else usedNames.filter { it.startsWith(typed, ignoreCase = true) && !it.equals(typed, ignoreCase = true) }.take(4)
                if (suggestions.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    suggestions.forEach { n -> ChoiceChip(n, false, { drafts[i] = d.copy(name = n) }, key = ModuleAccent.HEAL.accent) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    DigitsField(d.sets, { drafts[i] = d.copy(sets = it) }, 2, Modifier.weight(1f), label = "Sets")
                    DigitsField(d.reps, { drafts[i] = d.copy(reps = it) }, 3, Modifier.weight(1f), label = "Reps")
                    DecimalField(d.load, { drafts[i] = d.copy(load = it) }, 6, Modifier.weight(1f), label = "Load ($unit)")
                    DigitsField(d.minutes, { drafts[i] = d.copy(minutes = it) }, 3, Modifier.weight(1f), label = "Min")
                }
            }
        }
        if (drafts.size < HealRules.EXERCISES_MAX) PixelButton("Add an exercise", { drafts.add(ExerciseDraft()) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}
