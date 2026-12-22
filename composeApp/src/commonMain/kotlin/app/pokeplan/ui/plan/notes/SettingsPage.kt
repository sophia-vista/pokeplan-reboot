package app.pokeplan.ui.plan.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.pokeplan.app.notes.NotesStore
import app.pokeplan.kit.plural
import app.pokeplan.plan.GoalExport
import app.pokeplan.plan.notes.NoteSort
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.ToggleRow

@Composable
internal fun NotesSettingsPage(model: AppModel, store: NotesStore) {
    val s = model.notesData.settings
    NotePage("Notes settings", { model.notesAt = NotesAt.Listing }) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            FormLabel("Notes")
            PixelDropdown(
                NoteSort.entries, s.sort, { when (it) { NoteSort.EDITED -> "Last edited"; NoteSort.CREATED -> "Date made"; NoteSort.TITLE -> "Title"; null -> "" } },
                { v -> if (v != null) store.settings(s.copy(sort = v)) }, Modifier.fillMaxWidth(), label = "Sort by",
            )
            ToggleRow("Cards side by side", s.grid, detail = "Off shows one note on each row") { store.settings(s.copy(grid = it)) }
            ToggleRow("Open ready to type", s.openToType, detail = "Notes with a quiz or hidden answers always open to read") { store.settings(s.copy(openToType = it)) }
            FormLabel("Quizzes")
            PixelDropdown(listOf(0, 5, 10, 20), s.perRun, { if (it == 0) "All" else "$it" }, { v -> if (v != null) store.settings(s.copy(perRun = v)) }, Modifier.fillMaxWidth(), label = "Questions in a run")
            ToggleRow("Shuffle questions", s.shuffleQuestions) { store.settings(s.copy(shuffleQuestions = it)) }
            ToggleRow("Shuffle choices", s.shuffleChoices) { store.settings(s.copy(shuffleChoices = it)) }
            ToggleRow("Show each answer", s.showAnswers, detail = "Off shows the missed answers at the end") { store.settings(s.copy(showAnswers = it)) }
            ToggleRow("Ask AI for multiple choice only", s.choiceOnly, detail = "Changes the text from Copy format for AI") { store.settings(s.copy(choiceOnly = it)) }
            val goals = model.data.goals
            if (goals.isNotEmpty() && model.notesData.notes.none { it.title == GoalExport.TITLE }) {
                FormLabel("Old goals")
                PixelButton("Copy ${plural(goals.size, "goal")} to a note", { store.saveGoals(goals) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
            }
        }
    }
}
