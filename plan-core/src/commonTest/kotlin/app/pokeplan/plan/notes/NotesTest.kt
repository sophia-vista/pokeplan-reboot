package app.pokeplan.plan.notes

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class NotesTest {
    private val body = "# Title\n\nSome **bold** text\n- a\n* b\n2) c\n- [x] done\n| a | b |\n|---|---|\n```kotlin\nval x = 1\n```\n<details><summary>Q?</summary>\nA\n</details>\n<details>\nopen"

    @Test
    fun readingAndWritingChangesNothing() = assertEquals(body, MarkdownBlocks.write(MarkdownBlocks.parse(body)))

    @Test
    fun editedBlocksAreRewritten() {
        val blocks = MarkdownBlocks.parse("- [ ] a\n<details><summary>Q</summary>\nA\n</details>")
        assertEquals("- [x] a", blocks[0].toggled().markdown())
        assertEquals("<details><summary>Q</summary>\nB\n</details>", blocks[1].withAnswer("B").markdown())
        assertEquals("## a", blocks[0].becomes(BlockKind.HEADING).markdown())
    }

    @Test
    fun inlineMarksAreHidden() {
        assertEquals("a bold and it 2 * 3 * 4", Inline.plain("a **bold** and *it* 2 * 3 * 4"))
    }

    @Test
    fun theExampleInTheFormatImportsAndRoundTrips() {
        val read = assertIs<NoteFormat.Read.Ok>(NoteFormat.read("x.md", NoteFormat.PROMPT.substringAfter("front matter:\n").substringBefore("The reviewer") + "```quiz" + NoteFormat.PROMPT.substringAfter("```quiz")))
        val quiz = assertIs<QuizRead.Ok>(Quizzes.of(read.note.body)).quiz
        assertEquals(5, quiz.questions.size)
        val again = assertIs<NoteFormat.Read.Ok>(NoteFormat.read("y.md", NoteFormat.write(read.note.copy(id = "n1"))))
        assertEquals(read.note.copy(id = "n1"), again.note)
    }

    @Test
    fun aBadQuizSaysWhichQuestion() {
        val bad = assertIs<QuizRead.Bad>(Quizzes.parse("""{"questions":[{"type":"truefalse","q":"a","answer":true},{"type":"choice","q":"b","choices":["x","y"],"answer":"z"}]}"""))
        assertEquals("Question 2: every answer must be one of the choices.", bad.problem)
        assertIs<NoteFormat.Read.Bad>(NoteFormat.read("n.md", "```quiz\nnope\n```"))
    }

    @Test
    fun aRunScoresAndRemembersTheMissedOnesOnlyInMemory() {
        val quiz = listOf(Question.TrueFalse("a", true), Question.Typed("b", listOf("Virtual Private Cloud")))
        var s = QuizSession.start(quiz, random = Random(1))
        while (!s.finished) {
            s = s.answer(if (s.current is Question.Typed) Response.Text(" virtual  private cloud ") else Response.Truth(false)).next()
        }
        assertEquals(1, s.right)
        assertTrue(s.missed.single() is Question.TrueFalse)
    }

    @Test
    fun settingsShapeARunTheListAndTheTextForAnAi() {
        val qs = (1..6).map { Question.TrueFalse("q$it", true) }
        assertEquals(qs.take(5), QuizSession.start(qs, NotesSettings(shuffleQuestions = false, perRun = 5)).questions)
        val notes = listOf(Note("a", title = "Beta", updatedAtMillis = 2), Note("b", title = "alpha", updatedAtMillis = 1))
        assertEquals(listOf("a", "b"), NotesData(notes).listed().map { it.id })
        assertEquals(listOf("b", "a"), NotesData(notes, settings = NotesSettings(sort = NoteSort.TITLE)).listed().map { it.id })
        val asked = NoteFormat.prompt(choiceOnly = true)
        val quiz = assertIs<QuizRead.Ok>(Quizzes.parse(asked.substringAfter("```quiz").substringBefore("```"))).quiz
        assertTrue(quiz.questions.all { it is Question.Choice })
    }
}
