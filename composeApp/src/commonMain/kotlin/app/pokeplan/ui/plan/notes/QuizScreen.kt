package app.pokeplan.ui.plan.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.Glyph
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.pokeplan.app.notes.NotesStore
import app.pokeplan.plan.notes.NotesSettings
import app.pokeplan.plan.notes.Question
import app.pokeplan.plan.notes.QuizRead
import app.pokeplan.plan.notes.QuizSession
import app.pokeplan.plan.notes.Quizzes
import app.pokeplan.plan.notes.Response
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelKey
import app.pokeplan.ui.theme.Spacing

/** One run of a note's quiz: a question at a time, and an overview to jump from. A run lives here only: leaving forgets it. */
@Composable
internal fun QuizScreen(model: AppModel, store: NotesStore, id: String, overview: Boolean) {
    val body = store.note(id)?.body.orEmpty()
    val questions = remember(id) { (Quizzes.of(body) as? QuizRead.Ok)?.quiz?.questions.orEmpty() }
    if (questions.isEmpty()) return NotePage("Quiz", { model.notesBack() }) { Text("No quiz here", Modifier.padding(Spacing.Page)) }
    val settings = store.data.settings
    var session by remember(id) { mutableStateOf(QuizSession.start(questions, settings)) }
    var run by remember(id) { mutableStateOf(0) }
    // Typed or picked but not checked yet, so moving to another question loses nothing.
    var drafts by remember(id) { mutableStateOf(mapOf<Int, Response>()) }
    fun go(to: Int) { session = session.goTo(to); model.notesAt = NotesAt.Quizzing(id) }
    fun list() { model.notesAt = NotesAt.Quizzing(id, overview = true) }
    fun start(from: List<Question>, with: NotesSettings) { session = QuizSession.start(from, with); drafts = emptyMap(); run++; model.notesAt = NotesAt.Quizzing(id) }
    fun finish() { session = session.finish(); list() }
    if (session.finished) LaunchedEffect(run) { model.rewarded(store.quizFinished(id, session.answers.size)) }

    if (overview) {
        return NotePage(
            if (session.finished) "Score" else "Overview", { if (session.finished) model.notesAt = NotesAt.Reading(id) else model.notesBack() },
            bottom = {
                PageFoot {
                    if (session.finished) {
                        PixelButton("Start again", { start(questions, settings) }, Modifier.weight(1f), Pixel.InkSoft)
                        PixelButton("Done", { model.notesAt = NotesAt.Reading(id) }, Modifier.weight(1f), main = true)
                    } else PixelButton(if (session.answers.isEmpty() || session.unanswered == 0) "Finish" else "Finish, ${session.unanswered} left open", ::finish, Modifier.weight(1f), enabled = session.answers.isNotEmpty(), main = true)
                }
            },
        ) {
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = Spacing.Page), contentPadding = PaddingValues(vertical = Spacing.M)) {
                item {
                    Column(Modifier.padding(bottom = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        val total = session.questions.size
                        val open = session.unanswered
                        Text(if (session.finished) "${session.right} of $total right" else "${session.answers.size} of $total answered", style = MaterialTheme.typography.titleMedium)
                        val marks = when {
                            session.finished -> if (open > 0) "$open not answered" else ""
                            session.showAnswers && session.answers.isNotEmpty() -> "${session.right} right, ${session.missed.size} not quite, $open to go"
                            else -> "$open to go"
                        }
                        if (marks.isNotEmpty()) Text(marks, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        if (session.finished && session.missed.isNotEmpty()) PixelButton("Retry the ${session.missed.size} missed", { start(session.missed, settings.copy(perRun = 0)) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
                    }
                }
                items(session.questions.indices.chunked(NUMBERS_IN_ROW)) { row ->
                    Row(Modifier.fillMaxWidth().padding(bottom = Spacing.S), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        row.forEach { i -> NumberKey(i, session.state(i, i in drafts), session.mark(i), i in session.answers, here = i == session.at && !session.finished, Modifier.weight(1f)) { go(i) } }
                        repeat(NUMBERS_IN_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                val listed = session.questions.indices.filter { session.finished || it in session.answers }
                item {
                    Text(if (session.finished) "All questions" else "Answered", Modifier.padding(top = Spacing.M), style = MaterialTheme.typography.titleSmall)
                    if (listed.isEmpty()) Text("Nothing answered yet. Tap a number to go to a question.", Modifier.padding(top = Spacing.S), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
                items(listed) { i ->
                    val q = session.questions[i]
                    val lines = listOfNotNull(
                        session.answers[i]?.let { "Your answer: ${words(it)}" },
                        if (session.marked(i) && session.isRight(i) != true) "Right answer: ${q.answerText}" else null,
                    )
                    OverviewRow(i, q.q, session.state(i, false), session.mark(i), here = false, lines) { go(i) }
                }
            }
        }
    }

    val at = session.at
    val question = session.current
    val given = session.response
    val marked = session.marked()
    val last = at == session.questions.lastIndex
    NotePage(
        "Quiz", { if (session.finished) list() else model.notesBack() },
        actions = { PixelButton(if (session.finished) "Score" else "Overview", ::list, color = Pixel.InkSoft, compact = true) },
        bottom = {
            PageFoot {
                PixelButton("Previous", { go(at - 1) }, Modifier.weight(1f), Pixel.InkSoft, enabled = at > 0)
                val name = when {
                    session.finished -> if (last) "Score" else "Next"
                    last -> if (session.unanswered == 0) "See the score" else "Overview"
                    given == null -> "Skip"
                    else -> "Next"
                }
                // The full colour only once there is an answer, so Check keeps it until then.
                val on = { if (!last) go(at + 1) else if (session.finished || session.unanswered > 0) list() else finish() }
                if (given == null) PixelButton(name, on, Modifier.weight(1f), Pixel.InkSoft) else PixelButton(name, on, Modifier.weight(1f), main = true)
            }
        },
    ) {
        key(run, at) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.Page, vertical = Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
                Text("Question ${at + 1} of ${session.questions.size}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                PixelBar(session.answers.size / session.questions.size.toFloat(), Modifier.fillMaxWidth(), Pixel.Blue)
                Text(question.q, style = MaterialTheme.typography.titleMedium)
                // Choice and true-or-false keep their rows once marked; the others give way to the answer in words.
                val rows = question is Question.Choice || question is Question.TrueFalse
                if (!marked || rows) Ask(question, if (marked) given else drafts[at] ?: given, marked, { drafts = drafts + (at to it) }) { r ->
                    session = session.answer(r)
                    drafts = drafts - at
                    if (!session.showAnswers) { if (last) list() else go(at + 1) }
                }
                if (marked) {
                    val right = session.isRight(at)
                    Text(
                        when (right) { true -> "Right"; false -> "Not quite"; null -> "Not answered" },
                        style = MaterialTheme.typography.titleSmall, color = when (right) { true -> Pixel.Green; false -> Pixel.Warning; null -> Pixel.InkSoft },
                    )
                    if (!rows) {
                        if (right == false) Text("Your answer: ${words(given)}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                        Text(question.answerText, style = MaterialTheme.typography.bodyLarge)
                    }
                    if (question.explain.isNotBlank()) Text(question.explain, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

private const val NUMBERS_IN_ROW = 6

/** Right or wrong where that may be shown already, else null. */
private fun QuizSession.mark(i: Int): Boolean? = if (marked(i)) isRight(i) else null

private fun QuizSession.state(i: Int, started: Boolean): String = when {
    mark(i) == true -> "Right"
    mark(i) == false -> "Not quite"
    i in answers -> "Answered"
    started -> "Started, not checked"
    else -> "Not answered"
}

/** One question's number, to jump to it. Filled once answered; a tick or a cross says how it went, so colour is never the only sign. */
@Composable
private fun NumberKey(i: Int, state: String, right: Boolean?, answered: Boolean, here: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val tone = when {
        right == true -> Pixel.Green
        right == false -> Pixel.Danger
        answered || here -> Pixel.Blue
        else -> Pixel.InkSoft
    }
    PixelKey(onClick, modifier.semantics { contentDescription = "Question ${i + 1}, $state" + if (here) ", open now" else "" }, key = tone, selected = answered, fill = true, horizontal = Spacing.XS) { look ->
        Column(Modifier.fillMaxWidth().heightIn(min = 36.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("${i + 1}", style = MaterialTheme.typography.titleSmall, color = look.ink, maxLines = 1, softWrap = false)
            if (right != null) Glyph(if (right) "check" else "close", look.ink, size = 12.dp)
        }
    }
}

private fun words(given: Response?): String = when (given) {
    is Response.Picked -> given.choices.joinToString(", ")
    is Response.Truth -> if (given.value) "True" else "False"
    is Response.Text -> given.value
    is Response.Pairs -> given.chosen.entries.joinToString("\n", prefix = "\n") { "${it.key}: ${it.value}" }
    else -> ""
}

/** The same questions as cards to turn, with the same way to move about. */
@Composable
internal fun CardsScreen(model: AppModel, store: NotesStore, id: String, overview: Boolean) {
    val body = store.note(id)?.body.orEmpty()
    val questions = remember(id) { (Quizzes.of(body) as? QuizRead.Ok)?.quiz?.questions.orEmpty() }
    if (questions.isEmpty()) return NotePage("Flashcards", { model.notesBack() }) { Text("No quiz here", Modifier.padding(Spacing.Page)) }
    var deck by remember(id) { mutableStateOf(if (store.data.settings.shuffleQuestions) questions.shuffled() else questions) }
    var at by remember(id) { mutableStateOf(0) }
    var turned by remember(id) { mutableStateOf(false) }
    fun go(to: Int) { at = to; turned = false; model.notesAt = NotesAt.Cards(id) }
    if (overview) {
        return NotePage("Overview", { model.notesBack() }, bottom = { PageFoot { PixelButton("Shuffle", { deck = deck.shuffled(); go(0) }, Modifier.weight(1f), Pixel.InkSoft) } }) {
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = Spacing.Page), contentPadding = PaddingValues(vertical = Spacing.M)) {
                itemsIndexed(deck) { i, q -> OverviewRow(i, q.q, null, null, here = i == at, emptyList()) { go(i) } }
            }
        }
    }
    val card = deck[at]
    NotePage(
        "Flashcards", { model.notesBack() },
        actions = { PixelButton("Overview", { model.notesAt = NotesAt.Cards(id, overview = true) }, color = Pixel.InkSoft, compact = true) },
        bottom = {
            PageFoot {
                PixelButton("Previous", { go(at - 1) }, Modifier.weight(1f), Pixel.InkSoft, enabled = at > 0)
                if (at < deck.lastIndex) PixelButton("Next", { go(at + 1) }, Modifier.weight(1f), main = true)
                else PixelButton("Done", { model.notesAt = NotesAt.Reading(id) }, Modifier.weight(1f), main = true)
            }
        },
    ) {
        key(at) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.Page, vertical = Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
                Text("Card ${at + 1} of ${deck.size}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                Column(Modifier.fillMaxWidth().heightIn(min = 160.dp).clickable(onClickLabel = "Turn the card") { turned = !turned }, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text(card.q, style = MaterialTheme.typography.titleMedium)
                    if (turned) {
                        Text(card.answerText, style = MaterialTheme.typography.bodyLarge)
                        if (card.explain.isNotBlank()) Text(card.explain, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    } else Text("Tap to turn", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
            }
        }
    }
}

/** One question in an overview: its number and words, where it stands in words and a sign, and a tap to go there. */
@Composable
private fun OverviewRow(i: Int, words: String, state: String?, right: Boolean?, here: Boolean, lines: List<String>, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().semantics { selected = here }.clickable(role = Role.Button, onClickLabel = "Go to this question", onClick = onClick)) {
        Row(Modifier.fillMaxWidth().padding(vertical = Spacing.M), horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text("${i + 1}. $words", style = if (here) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (state != null) Text(state, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft) }
            }
            if (right != null) Glyph(if (right) "check" else "close", if (right) Pixel.Green else Pixel.Danger, size = 16.dp)
        }
        HorizontalDivider(color = Pixel.Border)
    }
}

/** [given] is the answer or the draft of one. Once [marked] the rows show what was right and what was picked, and take no more taps. */
@Composable
private fun Ask(question: Question, given: Response?, marked: Boolean, draft: (Response) -> Unit, answer: (Response) -> Unit) {
    when (question) {
        is Question.Choice -> {
            val several = question.answers.size > 1
            val picked = (given as? Response.Picked)?.choices.orEmpty()
            if (several && !marked) Text("Pick all that apply", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            question.choices.forEachIndexed { i, c ->
                AnswerRow(('A' + i).toString(), c, c in picked, if (!marked) null else c in question.answers) {
                    if (several) draft(Response.Picked(if (c in picked) picked - c else picked + c)) else answer(Response.Picked(setOf(c)))
                }
            }
            if (several && !marked) PixelButton("Check", { answer(Response.Picked(picked)) }, Modifier.fillMaxWidth(), enabled = picked.isNotEmpty(), main = true)
        }
        is Question.TrueFalse -> listOf(true, false).forEachIndexed { i, v ->
            AnswerRow(('A' + i).toString(), if (v) "True" else "False", (given as? Response.Truth)?.value == v, if (!marked) null else question.answer == v) { answer(Response.Truth(v)) }
        }
        is Question.Typed -> {
            var text by remember { mutableStateOf((given as? Response.Text)?.value.orEmpty()) }
            PixelField(text, { text = it; draft(Response.Text(it)) }, Modifier.fillMaxWidth(), placeholder = "Your answer", singleLine = true)
            PixelButton("Check", { answer(Response.Text(text)) }, Modifier.fillMaxWidth(), enabled = text.isNotBlank(), main = true)
        }
        is Question.Matching -> {
            val rights = remember { question.pairs.map { it.second }.distinct().shuffled() }
            val chosen = (given as? Response.Pairs)?.chosen.orEmpty()
            question.pairs.forEach { (left, _) ->
                PixelDropdown(rights, chosen[left], { it ?: "Choose" }, { r -> if (r != null) draft(Response.Pairs(chosen + (left to r))) }, Modifier.fillMaxWidth(), label = left, lines = ANSWER_LINES)
            }
            PixelButton("Check", { answer(Response.Pairs(chosen)) }, Modifier.fillMaxWidth(), enabled = chosen.size == question.pairs.size, main = true)
        }
    }
}

private const val ANSWER_LINES = 12

/**
 * One lettered choice, left-aligned and as tall as its words. Before the answer ([right] is null) a picked row is filled; after it
 * the right one is green with a tick and a wrong pick red with a cross, so colour is never the only sign.
 */
@Composable
private fun AnswerRow(letter: String, text: String, picked: Boolean, right: Boolean?, onClick: () -> Unit) {
    val tone = when {
        right == true -> Pixel.Green
        right == false && picked -> Pixel.Danger
        right == null && picked -> Pixel.Blue
        else -> Pixel.InkSoft
    }
    PixelKey(if (right == null) onClick else null, Modifier.fillMaxWidth(), key = tone, selected = tone != Pixel.InkSoft, fill = true) { look ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
            Text(letter, style = MaterialTheme.typography.titleSmall, color = look.ink)
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = look.ink)
            if (right == true) Glyph("check", look.ink, size = 16.dp, description = "Right answer")
            if (right == false && picked) Glyph("close", look.ink, size = 16.dp, description = "Your answer, wrong")
        }
    }
}
