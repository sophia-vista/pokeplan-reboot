package app.pokeplan.ui.plan.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import app.pokeplan.app.notes.NotesStore
import app.pokeplan.kit.plural
import app.pokeplan.plan.notes.Note
import app.pokeplan.plan.notes.Question
import app.pokeplan.plan.notes.QuizRead
import app.pokeplan.plan.notes.Quizzes
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.ui.screens.NavSheet
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.ui.screens.SettingLine
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TickButton

internal enum class QuestionKind(val label: String) { CHOICE("One or more right answers"), TRUE_FALSE("True or false"), TYPED("Typed answer"), MATCHING("Matching") }

/** The boxes of one question as typed. Every kind keeps its own, so changing the kind and back loses nothing. */
internal data class QuestionDraft(
    val kind: QuestionKind = QuestionKind.CHOICE,
    val q: String = "",
    val choices: List<Pair<String, Boolean>> = listOf("" to false, "" to false),
    val truth: Boolean = true,
    val accepted: List<String> = listOf(""),
    val pairs: List<Pair<String, String>> = listOf("" to "", "" to ""),
    val explain: String = "",
) {
    fun question(): Question = when (kind) {
        QuestionKind.CHOICE -> {
            val filled = choices.map { it.first.trim() to it.second }.filter { it.first.isNotEmpty() }
            Question.Choice(q.trim(), filled.map { it.first }, filled.filter { it.second }.map { it.first }.toSet(), explain.trim())
        }
        QuestionKind.TRUE_FALSE -> Question.TrueFalse(q.trim(), truth, explain.trim())
        QuestionKind.TYPED -> Question.Typed(q.trim(), accepted.map { it.trim() }.filter { it.isNotEmpty() }, explain.trim())
        QuestionKind.MATCHING -> Question.Matching(q.trim(), pairs.map { it.first.trim() to it.second.trim() }.filter { it.first.isNotEmpty() || it.second.isNotEmpty() }, explain.trim())
    }

    /** What stands in the way of saving, in the player's words, and whether it belongs to the question box or the answers. */
    fun problem(): Pair<Boolean, String>? {
        val made = question()
        // Reading a quiz drops a repeated answer without a word, so it is caught here.
        if (made is Question.Choice && made.choices.distinct().size != made.choices.size) return false to "Two answers are the same."
        if (made is Question.Matching && made.pairs.any { it.first.isEmpty() || it.second.isEmpty() }) return false to "Fill both sides of each pair."
        val why = Quizzes.problem(made) ?: return null
        return when {
            made.q.isBlank() -> true to "Write the question."
            made is Question.Choice && made.choices.size < 2 -> false to "Write at least two different answers."
            made is Question.Choice -> false to "Tick the box of a right answer."
            made is Question.Typed -> false to "Write an answer."
            made is Question.Matching -> false to "Write at least two pairs with different left sides."
            else -> false to why
        }
    }

    companion object {
        fun of(question: Question): QuestionDraft = when (question) {
            is Question.Choice -> QuestionDraft(QuestionKind.CHOICE, question.q, question.choices.map { it to (it in question.answers) }, explain = question.explain)
            is Question.TrueFalse -> QuestionDraft(QuestionKind.TRUE_FALSE, question.q, truth = question.answer, explain = question.explain)
            is Question.Typed -> QuestionDraft(QuestionKind.TYPED, question.q, accepted = question.accepted, explain = question.explain)
            is Question.Matching -> QuestionDraft(QuestionKind.MATCHING, question.q, pairs = question.pairs, explain = question.explain)
        }
    }
}

private fun questionsOf(body: String): List<Question> = (Quizzes.of(body) as? QuizRead.Ok)?.quiz?.questions.orEmpty()

/** A draft belongs to one question as it was, so it never lands on another one after a delete. */
private fun draftKey(id: String, original: Question?) = "$id/${original?.hashCode() ?: "new"}"

private fun kindWords(question: Question) = QuestionDraft.of(question).kind.label

/** A note's questions as rows, and the key that adds one. */
@Composable
internal fun QuestionList(model: AppModel, id: String) {
    val back = { model.notesBack() }
    val note = model.notesData.notes.firstOrNull { it.id == id && !it.trashed }
    if (note == null) return NotePage("Quiz questions", back) { Text("That note is gone", Modifier.padding(Spacing.Page)) }
    val read = remember(note.body) { Quizzes.of(note.body) }
    val questions = questionsOf(note.body)
    NotePage(
        "Quiz questions", back,
        bottom = {
            if (read !is QuizRead.Bad) PageFoot { PixelButton("Add a question", { model.notesAt = NotesAt.Asking(id, questions.size) }, Modifier.weight(1f), main = true) }
        },
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.Page, vertical = Spacing.S)) {
            if (read is QuizRead.Bad) Text(read.problem, Modifier.padding(vertical = Spacing.M), style = MaterialTheme.typography.bodyLarge, color = Pixel.Warning)
            else if (questions.isEmpty()) Text("No questions yet", Modifier.padding(vertical = Spacing.M), style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
            questions.forEachIndexed { i, q ->
                Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Change this question") { model.notesAt = NotesAt.Asking(id, i) }) {
                    Column(Modifier.padding(vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                        Text("${i + 1}. ${q.q}", style = MaterialTheme.typography.bodyLarge)
                        val unsaved = model.questionDrafts[draftKey(id, q)].let { it != null && it != QuestionDraft.of(q) }
                        Text(kindWords(q) + if (unsaved) ", changes not saved" else "", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                    HorizontalDivider(color = Pixel.Border)
                }
            }
            if (model.questionDrafts[draftKey(id, null)] != null) Text(
                "A new question is waiting under Add a question.", Modifier.padding(vertical = Spacing.M), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
            )
        }
    }
}

/** One question, changed in place. What is typed is kept while the app runs, until it is saved or deleted. */
@Composable
internal fun QuestionPage(model: AppModel, store: NotesStore, id: String, at: Int) {
    val back = { model.notesBack() }
    val note = model.notesData.notes.firstOrNull { it.id == id && !it.trashed }
    if (note == null) return NotePage("Question", back) { Text("That note is gone", Modifier.padding(Spacing.Page)) }
    val questions = questionsOf(note.body)
    val original = remember(id, at) { questionsOf(store.note(id)?.body.orEmpty()).getOrNull(at) }
    val key = draftKey(id, original)
    val blank = original?.let(QuestionDraft::of) ?: QuestionDraft()
    var draft by remember(id, at) { mutableStateOf(model.questionDrafts[key] as? QuestionDraft ?: blank) }
    var error by remember(id, at) { mutableStateOf<Pair<Boolean, String>?>(null) }
    var picking by remember { mutableStateOf(false) }
    fun put(to: QuestionDraft) {
        draft = to
        error = null
        if (to == blank) model.questionDrafts.remove(key) else model.questionDrafts[key] = to
    }

    /** True once the question is in the note; an untouched new page is nothing to save. */
    fun save(): Boolean {
        if (draft == blank) return true
        draft.problem()?.let { error = it; return false }
        val now = store.note(id) ?: return false
        val body = Quizzes.edited(now.body, if (original == null) Int.MAX_VALUE else at, draft.question())
        if (body == null || body.length > Note.MAX_BODY) { error = false to "This note has no room for more."; return false }
        model.rewarded(store.write(now.copy(body = body)))
        model.questionDrafts.remove(key)
        return true
    }

    fun delete() {
        val kept = draft
        model.questionDrafts.remove(key)
        model.notesAt = NotesAt.Questions(id)
        if (original == null) {
            if (kept != blank) model.offerUndo("Question thrown away") { model.questionDrafts[key] = kept }
            return
        }
        val before = store.note(id) ?: return
        val body = Quizzes.edited(before.body, at, null) ?: return
        store.write(before.copy(body = body))
        // Put back through import, which never pays; it is left alone if the note has changed since.
        model.offerUndo("Question deleted") { store.note(id)?.takeIf { it.body == body }?.let { store.import(it.copy(body = before.body), replace = true) } }
    }

    NotePage(
        "Question", back, subtitle = "${at + 1} of ${maxOf(questions.size, at + 1)}",
        actions = { PixelButton("Done", { if (save()) model.notesAt = NotesAt.Questions(id) }, color = Pixel.InkSoft, compact = true) },
        bottom = {
            PageFoot {
                PixelButton("Delete", ::delete, Modifier.weight(1f), Pixel.InkSoft)
                PixelButton("Next question", {
                    // A new page with nothing typed stays where it is.
                    if (save()) {
                        val count = questionsOf(store.note(id)?.body.orEmpty()).size
                        model.notesAt = NotesAt.Asking(id, minOf(at + 1, count))
                    }
                }, Modifier.weight(1f), main = true)
            }
        },
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.Page, vertical = Spacing.M), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
            val several = draft.choices.count { it.second } > 1
            SettingLine("Kind", if (draft.kind != QuestionKind.CHOICE) draft.kind.label else if (several) "Several right answers" else "One right answer", { picking = true })
            PixelField(draft.q, { put(draft.copy(q = it)) }, Modifier.fillMaxWidth(), label = "Question", error = error?.takeIf { it.first }?.second)
            val wrong = error?.takeIf { !it.first }?.second
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                when (draft.kind) {
                    QuestionKind.CHOICE -> {
                        FormLabel("Answers. Tap the box of each right one")
                        draft.choices.forEachIndexed { i, (words, right) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                                TickButton("Answer ${i + 1} is right", { put(draft.copy(choices = draft.choices.set(i, words to !right))) }, Pixel.Green, done = right)
                                PixelField(words, { put(draft.copy(choices = draft.choices.set(i, it to right))) }, Modifier.weight(1f), placeholder = "Answer ${i + 1}")
                                if (draft.choices.size > 2) Remove("Remove answer ${i + 1}") { put(draft.copy(choices = draft.choices.without(i))) }
                            }
                        }
                        Add("Add an answer") { put(draft.copy(choices = draft.choices + ("" to false))) }
                    }
                    QuestionKind.TRUE_FALSE -> {
                        FormLabel("The right answer")
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                            listOf(true, false).forEach { v -> Column(Modifier.weight(1f)) { SheetRow(if (v) "True" else "False", selected = draft.truth == v) { put(draft.copy(truth = v)) } } }
                        }
                    }
                    QuestionKind.TYPED -> {
                        FormLabel("Accepted answers. The first one is shown")
                        draft.accepted.forEachIndexed { i, words ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                                PixelField(words, { put(draft.copy(accepted = draft.accepted.set(i, it))) }, Modifier.weight(1f), placeholder = "Answer")
                                if (draft.accepted.size > 1) Remove("Remove answer ${i + 1}") { put(draft.copy(accepted = draft.accepted.without(i))) }
                            }
                        }
                        Add("Add an answer") { put(draft.copy(accepted = draft.accepted + "")) }
                    }
                    QuestionKind.MATCHING -> {
                        FormLabel("Pairs that belong together")
                        draft.pairs.forEachIndexed { i, (left, right) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                                PixelField(left, { put(draft.copy(pairs = draft.pairs.set(i, it to right))) }, Modifier.weight(1f), placeholder = "Left ${i + 1}")
                                PixelField(right, { put(draft.copy(pairs = draft.pairs.set(i, left to it))) }, Modifier.weight(1f), placeholder = "Right ${i + 1}")
                                if (draft.pairs.size > 2) Remove("Remove pair ${i + 1}") { put(draft.copy(pairs = draft.pairs.without(i))) }
                            }
                        }
                        Add("Add a pair") { put(draft.copy(pairs = draft.pairs + ("" to ""))) }
                    }
                }
                if (wrong != null) Text(wrong, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
            }
            PixelField(draft.explain, { put(draft.copy(explain = it)) }, Modifier.fillMaxWidth(), label = "Why (shown after answering)")
        }
    }
    if (picking) NavSheet("Kind", { picking = false }) {
        QuestionKind.entries.forEach { k -> SheetRow(k.label, selected = draft.kind == k) { picking = false; put(draft.copy(kind = k)) } }
    }
}

private fun <T> List<T>.set(at: Int, value: T) = mapIndexed { i, old -> if (i == at) value else old }
private fun <T> List<T>.without(at: Int) = filterIndexed { i, _ -> i != at }

@Composable
private fun Remove(name: String, onClick: () -> Unit) = PixelIconButton("close", name, onClick, Pixel.InkSoft)

@Composable
private fun Add(text: String, onClick: () -> Unit) = PixelButton(text, onClick, color = Pixel.InkSoft, compact = true)
