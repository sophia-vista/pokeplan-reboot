package app.pokeplan.ui.plan.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import app.pokeplan.app.notes.NotesStore
import app.pokeplan.plan.notes.Question
import app.pokeplan.plan.notes.QuizRead
import app.pokeplan.plan.notes.QuizSession
import app.pokeplan.plan.notes.Quizzes
import app.pokeplan.plan.notes.Response
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing

/** The quiz shell, and the same questions as flashcards. A run lives here only: leaving forgets it. */
@Composable
internal fun QuizScreen(model: AppModel, store: NotesStore, id: String, cards: Boolean) {
    val body = store.note(id)?.body.orEmpty()
    val quiz = remember(body) { (Quizzes.of(body) as? QuizRead.Ok)?.quiz }
    NotePage(if (cards) "Flashcards" else "Quiz", { model.notesAt = NotesAt.Reading(id) }) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.L)) {
            if (quiz == null) Text("No quiz here") else if (cards) Flashcards(model, id, quiz.questions) else Run(model, store, id, quiz.questions)
        }
    }
}

@Composable
private fun Flashcards(model: AppModel, id: String, questions: List<Question>) {
    var deck by remember { mutableStateOf(questions.shuffled()) }
    var at by remember { mutableStateOf(0) }
    var turned by remember { mutableStateOf(false) }
    val card = deck[at.coerceIn(deck.indices)]
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        Text("Card ${at + 1} of ${deck.size}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        Column {
            Column(Modifier.fillMaxWidth().heightIn(min = 160.dp).clickable(onClickLabel = "Turn the card") { turned = !turned }, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(card.q, style = MaterialTheme.typography.titleMedium)
                if (turned) {
                    Text(card.answerText, style = MaterialTheme.typography.bodyLarge)
                    if (card.explain.isNotBlank()) Text(card.explain, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                } else Text("Tap to turn", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Back", { at--; turned = false }, Modifier.weight(1f), Pixel.InkSoft, enabled = at > 0, compact = true)
            PixelButton("Next", { at++; turned = false }, Modifier.weight(1f), enabled = at < deck.lastIndex, compact = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Shuffle", { deck = deck.shuffled(); at = 0; turned = false }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Done", { model.notesAt = NotesAt.Reading(id) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
private fun Run(model: AppModel, store: NotesStore, id: String, questions: List<Question>) {
    var session by remember { mutableStateOf(QuizSession.start(questions)) }
    val question = session.current
    if (question == null) {
        LaunchedEffect(Unit) { model.rewarded(store.quizFinished(session.questions.size)) }
        Column {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text("${session.right} of ${session.questions.size} right", style = MaterialTheme.typography.titleMedium)
                if (session.missed.isNotEmpty()) PixelButton("Retry the ${session.missed.size} missed", { session = QuizSession.start(session.missed) }, Modifier.fillMaxWidth())
                PixelButton("Start again", { session = QuizSession.start(questions) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
                PixelButton("Done", { model.notesAt = NotesAt.Reading(id) }, Modifier.fillMaxWidth(), Pixel.InkSoft)
            }
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        Text("Question ${session.at + 1} of ${session.questions.size}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        Column {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(question.q, style = MaterialTheme.typography.titleMedium)
                val given = session.response
                if (given == null) key(session.at, question) { Ask(question) { session = session.answer(it) } }
                else {
                    val right = question !in session.missed
                    Text(if (right) "Right" else "Not quite", style = MaterialTheme.typography.titleSmall, color = if (right) Pixel.Green else Pixel.Warning)
                    Text(question.answerText, style = MaterialTheme.typography.bodyLarge)
                    if (question.explain.isNotBlank()) Text(question.explain, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    PixelButton(if (session.at == session.questions.lastIndex) "See the score" else "Next", { session = session.next() }, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Ask(question: Question, answer: (Response) -> Unit) {
    when (question) {
        is Question.Choice -> {
            val several = question.answers.size > 1
            var picked by remember { mutableStateOf(setOf<String>()) }
            if (several) Text("Pick all that apply", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            question.choices.forEach { c ->
                PixelButton(
                    if (c in picked) "✓ $c" else c,
                    { if (several) picked = if (c in picked) picked - c else picked + c else answer(Response.Picked(setOf(c))) },
                    Modifier.fillMaxWidth(), if (c in picked) Pixel.Blue else Pixel.InkSoft,
                )
            }
            if (several) PixelButton("Check", { answer(Response.Picked(picked)) }, Modifier.fillMaxWidth(), enabled = picked.isNotEmpty())
        }
        is Question.TrueFalse -> Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("True", { answer(Response.Truth(true)) }, Modifier.weight(1f))
            PixelButton("False", { answer(Response.Truth(false)) }, Modifier.weight(1f))
        }
        is Question.Typed -> {
            var text by remember { mutableStateOf("") }
            PixelField(text, { text = it }, Modifier.fillMaxWidth(), placeholder = "Your answer", singleLine = true)
            PixelButton("Check", { answer(Response.Text(text)) }, Modifier.fillMaxWidth(), enabled = text.isNotBlank())
        }
        is Question.Matching -> {
            val rights = remember { question.pairs.map { it.second }.distinct().shuffled() }
            var chosen by remember { mutableStateOf(mapOf<String, String>()) }
            question.pairs.forEach { (left, _) ->
                PixelDropdown(rights, chosen[left], { it ?: "Choose" }, { r -> if (r != null) chosen = chosen + (left to r) }, Modifier.fillMaxWidth(), label = left)
            }
            PixelButton("Check", { answer(Response.Pairs(chosen)) }, Modifier.fillMaxWidth(), enabled = chosen.size == question.pairs.size)
        }
    }
}
