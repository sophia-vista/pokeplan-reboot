package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.plan.notes.Note
import app.pokeplan.plan.notes.NoteLink
import app.pokeplan.plan.notes.NoteLinkKind
import app.pokeplan.plan.notes.NoteType
import app.pokeplan.plan.notes.QuizRead
import app.pokeplan.plan.notes.Quizzes
import app.pokeplan.ui.plan.notes.NotesAt
import app.pokeplan.ui.plan.notes.NotesFullScreen
import app.pokeplan.ui.plan.notes.notesBack
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.PlanSection
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import app.pokeplan.app.plan.addTask
import app.pokeplan.app.markRewardsSeen
import org.junit.Rule

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class NotesPageTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }

    private val body = "Plain words\n> a quote\n| a | b |\n|---|---|\n```js\nlet x = 1\n```\n- [ ] Watch\n<details><summary>Who patches?</summary>\nThe customer.\n</details>\n~~old~~ [link](x)\n"

    private fun model() = AppModel(GameStore(MemoryStorage(), clock).also { it.start("Tester", 25); it.markRewardsSeen() }, noteFiles = null, notesStorage = MemoryStorage()).also {
        it.module = Module.PLAN
        it.planSection = PlanSection.NOTES
        it.openNotes()!!.import(Note("n1", "Cloud", body, "Work"), replace = false)
    }

    private class Page(val scene: ImageComposeScene) {
        private var nanos = 0L
        fun settle() = repeat(30) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(8) }
        private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
        private fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
        private fun SemanticsNode.words() = config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
        fun shows(word: String) = nodes().any { word in it.words() }
        fun tap(word: String) { nodes().first { SemanticsActions.OnClick in it.config && word in it.words() }.config[SemanticsActions.OnClick].action!!.invoke(); settle() }
        private fun field(text: String) = nodes().first { it.config.getOrNull(SemanticsProperties.EditableText)?.text == text }
        fun focus(text: String) { field(text).config[SemanticsActions.RequestFocus].action!!.invoke(); settle() }
        fun type(old: String, new: String) { field(old).config[SemanticsActions.SetText].action!!.invoke(AnnotatedString(new)); settle() }
    }

    private fun page(model: AppModel, standalone: Boolean = false, block: (Page) -> Unit) {
        val scene = ImageComposeScene(width = 540, height = 1200, density = Density(1.5f, 1f)) {
            PixelTheme {
                Box(Modifier.fillMaxSize().background(Pixel.Paper)) {
                    if (standalone) UtilityScreen(model, UtilityApp.NOTES) {} else NotesFullScreen(model)
                }
            }
        }
        try { block(Page(scene).also { it.settle() }) } finally { scene.close() }
    }

    private fun AppModel.note() = notesData.notes.single()

    @Test
    fun insideANoteTheMenuHoldsOnlyWhatTheNoteOffers() {
        val m = model()
        page(m) { s ->
            s.tap("Cloud")
            s.tap("More")
            assertTrue(s.shows("Folder and tags") && s.shows("Delete"))
            assertTrue(listOf("Today", "Tasks", "Events", "Settings").none { s.shows(it) })
        }
    }

    @Test
    fun aCertificationStartsFromTheMenuAndItsExamCountsDown() {
        val m = model()
        page(m) { s ->
            s.tap("Menu")
            s.tap("New from a type")
            s.tap("Certification")
            assertTrue(s.shows("Exam date, Not set") && s.shows("Expires, Not set"))
            s.tap("Status, Not set")
            s.tap("Booked")
            s.tap("Back")
        }
        val note = m.notesData.notes.single { it.type == NoteType.CERTIFICATION }
        assertEquals(mapOf("status" to "Booked"), note.fields)

        val store = m.openNotes()!!
        store.write(note.copy(title = "Cloud Practitioner", fields = note.fields + ("exam date" to "2027-03-12"), counting = setOf("exam date")))
        assertEquals(listOf("Cloud Practitioner"), m.store.data.dayCounts.map { it.title })
        store.trash(note.id)
        assertEquals(1, m.store.data.dayCounts.size)
        store.emptyTrash()
        assertEquals(emptyList(), m.store.data.dayCounts)
    }

    @Test
    fun aTaskIsLinkedFromTheMenuAndUnlinked() {
        val m = model().also { it.notesAt = NotesAt.Reading("n1") }
        val task = m.store.addTask("Read chapter two").id
        page(m) { s ->
            s.tap("More")
            s.tap("Link a task or event")
            s.tap("Read chapter two, Task")
            assertEquals(listOf(NoteLink(NoteLinkKind.TASK, task)), m.note().links)
            assertTrue(s.shows("Read chapter two, Task"))
            s.tap("Unlink")
            assertEquals(emptyList(), m.note().links)
        }
    }

    @Test
    fun standaloneNotesOpensALinkedTask() {
        val m = model()
        m.module = null
        m.planSection = null
        m.notesAt = NotesAt.Reading("n1")
        val task = m.store.addTask("Read chapter two").id
        m.notes!!.link("n1", NoteLink(NoteLinkKind.TASK, task))
        page(m, standalone = true) { s ->
            s.tap("Read chapter two, Task")
            assertEquals(task, m.openTaskId)
            assertTrue(s.shows("Task"))
        }
    }

    @Test
    fun closingAnOlderEditorKeepsTheOtherWindowsChanges() {
        val m = model().also { it.notesAt = NotesAt.Reading("n1") }
        page(m) { s ->
            s.focus("Plain words")
            s.type("Plain words", "First window")
            s.tap("Done")
            m.notes!!.write(m.note().copy(body = "Second window"))
            s.tap("Back")
        }
        assertEquals("Second window", m.note().body)
        assertEquals(1, m.notesData.notes.size)
    }

    @Test
    fun conflictingEditsKeepBothVersions() {
        val m = model()
        val original = m.note()
        val store = m.notes!!
        store.write(original.copy(body = "Other edit"))
        val result = store.saveEdit(original.copy(body = "Local edit"), original)
        assertTrue(result.copied)
        assertEquals("Other edit", store.note(original.id)?.body)
        assertEquals("Local edit", result.saved?.body)
        assertEquals(2, m.notesData.notes.size)
    }

    @Test
    fun readingAndLeavingWritesNothing() {
        val m = model().also { it.notesAt = NotesAt.Reading("n1") }
        val before = m.note()
        page(m) { s ->
            assertTrue(s.shows("More"))
            assertTrue(!s.shows("Done"))
            s.tap("Back")
            assertEquals(NotesAt.Listing, m.notesAt)
        }
        assertEquals(before, m.note())
    }

    @Test
    fun aTapOnTheTextStartsWritingAndDoneEndsIt() {
        val m = model().also { it.notesAt = NotesAt.Reading("n1") }
        page(m) { s ->
            s.focus("Plain words")
            assertTrue(s.shows("Done") && s.shows("Bold") && !s.shows("More"))
            s.type("Plain words", "Plain words, more")
            s.tap("Done")
            assertTrue(s.shows("More") && !s.shows("Bold"))
        }
        assertEquals(body.replace("Plain words", "Plain words, more"), m.note().body)
    }

    @Test
    fun checksAndHiddenAnswersTakeTheirOwnTap() {
        val m = model().also { it.notesAt = NotesAt.Reading("n1") }
        page(m) { s ->
            s.tap("Tap to see the answer")
            assertTrue(s.shows("Hide the answer"))
            s.tap("Tick Watch")
            assertTrue(!s.shows("Done"), "neither starts writing")
            s.tap("Back")
        }
        assertEquals(body.replace("- [ ] Watch", "- [x] Watch"), m.note().body)
    }

    @Test
    fun aHiddenAnswerTurnedIntoALineKeepsItsAnswer() {
        val m = model().also { it.notesAt = NotesAt.Reading("n1") }
        page(m) { s ->
            s.focus("Who patches?")
            s.tap("Hidden answer")
            s.tap("Back")
        }
        assertTrue("- [ ] Watch\nWho patches?\nThe customer.\n~~old~~" in m.note().body, m.note().body)
    }

    @Test
    fun aTapUnderTheTextAddsNoLineUntilSomethingIsTyped() {
        val m = model().also { it.notesAt = NotesAt.Reading("n1") }
        val before = m.note()
        page(m) { s ->
            s.tap("Keep writing")
            s.tap("Done")
            s.tap("Back")
        }
        assertEquals(before.body, m.note().body)
    }

    @Test
    fun theListShowsRowsAndTheMenuHoldsTheRest() {
        val m = model()
        m.notes!!.pin("n1", true)
        page(m) { s ->
            assertTrue(s.shows("Pinned") && s.shows("Plain words") && s.shows("All") && s.shows("Work") && s.shows("New note"))
            s.tap("Menu")
            listOf("All notes", "Archive", "Trash", "Last edited", "Title", "Copy format for AI", "Today", "Tasks").forEach { assertTrue(s.shows(it), it) }
            s.tap("Archive")
            assertTrue(s.shows("Nothing here") && !s.shows("New note"))
            s.tap("Back")
            assertTrue(s.shows("New note"), "Back leaves the Archive before it leaves Notes")
            assertEquals(PlanSection.NOTES, m.planSection)
        }
    }

    private val quiz = "Words\n\n```quiz\n{\"questions\": [{\"type\":\"typed\",\"q\":\"Capital?\",\"answer\":[\"Lima\"]}]}\n```"

    private fun reviewer() = model().also { it.notes!!.import(Note("n1", "Cloud", quiz, "Work"), replace = true) }

    @Test
    fun onlyAReviewerOffersStudyAndTheTypeKeepsTheWords() {
        val m = reviewer().also { it.notesAt = NotesAt.Reading("n1") }
        page(m) { s ->
            assertTrue(s.shows("Study, 1 question"))
            s.tap("More")
            s.tap("Reference")
            assertTrue(!s.shows("Study, 1 question"))
            s.focus("Words")
            s.type("Words", "Words, more")
            s.tap("Done")
        }
        assertEquals(NoteType.REFERENCE, m.note().type)
        assertEquals(quiz.replace("Words", "Words, more"), m.note().body)
    }

    @Test
    fun aQuestionIsChangedAndUnsavedTextSurvivesBack() {
        val m = reviewer().also { it.notesAt = NotesAt.Asking("n1", 0) }
        page(m) { s ->
            s.type("Capital?", "")
            s.tap("Done")
            assertTrue(s.shows("Write the question."))
            s.type("", "Capital of Peru?")
            s.tap("Back")
            assertEquals(quiz, m.note().body, "Back saves nothing")
            s.tap("1. Capital?")
            s.tap("Done")
        }
        assertEquals(listOf("Capital of Peru?"), (Quizzes.of(m.note().body) as QuizRead.Ok).quiz.questions.map { it.q })
    }

    @Test
    fun aDeletedQuestionComesBackWithUndo() {
        val m = reviewer().also { it.notesAt = NotesAt.Asking("n1", 0) }
        page(m) { s ->
            s.tap("Delete")
            assertEquals(null, Quizzes.of(m.note().body))
            m.undoItem!!.undo()
            s.settle()
        }
        assertEquals(quiz, m.note().body)
    }

    private fun quizzing(showAnswers: Boolean = true) = model().also { m ->
        val three = (1..3).joinToString(",") { "{\"type\":\"truefalse\",\"q\":\"Q$it\",\"answer\":true}" }
        m.notes!!.import(Note("n1", "Cloud", "```quiz\n{\"questions\":[$three]}\n```", "Work"), replace = true)
        m.notes!!.settings(m.notesData.settings.copy(shuffleQuestions = false, showAnswers = showAnswers))
        m.notesAt = NotesAt.Quizzing("n1")
    }

    @Test
    fun aQuizIsSkippedJumpedAndScoredFromItsOverview() {
        val m = quizzing()
        page(m) { s ->
            s.tap("Skip")
            assertTrue(s.shows("Question 2 of 3"))
            s.tap("False")
            s.tap("Overview")
            assertTrue(s.shows("1 of 3 answered") && s.shows("0 right, 1 not quite, 2 to go") && s.shows("Your answer: False") && s.shows("Right answer: True"))
            assertTrue(!s.shows("1. Q1"), "only answered questions are listed")
            m.notesBack(); s.settle()
            assertTrue(s.shows("Question 2 of 3"), "Back from the overview keeps the run")
            s.tap("Overview")
            s.tap("Question 1, Not answered")
            assertTrue(s.shows("Question 1 of 3"))
            s.tap("True")
            s.tap("Overview")
            s.tap("Finish, 1 left open")
            assertTrue(s.shows("1 of 3 right") && s.shows("1 not answered") && s.shows("3. Q3"))
            s.tap("Retry the 2 missed")
            assertTrue(s.shows("Question 1 of 2") && s.shows("Q2"))
        }
    }

    @Test
    fun heldBackAnswersShowNoMarkUntilTheEndAndCanChange() {
        val m = quizzing(showAnswers = false)
        page(m) { s ->
            s.tap("False")
            s.tap("Overview")
            assertTrue(s.shows("Question 1, Answered") && !s.shows("Not quite") && !s.shows("Right answer: True"))
            s.tap("Question 1, Answered")
            s.tap("True")
            s.tap("True")
            s.tap("True")
            assertTrue(s.shows("3 of 3 answered"), "the last answer opens the overview")
            s.tap("Finish")
            assertTrue(s.shows("3 of 3 right"))
        }
    }
}
