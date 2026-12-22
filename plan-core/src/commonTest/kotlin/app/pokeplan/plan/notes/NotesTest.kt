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
        for (i in quiz.indices) s = s.goTo(i).let { it.answer(if (it.current is Question.Typed) Response.Text(" virtual  private cloud ") else Response.Truth(false)) }
        s = s.finish()
        assertEquals(1, s.right)
        assertTrue(s.missed.single() is Question.TrueFalse)
    }

    @Test
    fun questionsAreSkippedAndTakenInAnyOrder() {
        val quiz = (1..4).map { Question.TrueFalse("q$it", true) }
        val open = QuizSession(quiz)
        assertTrue(!open.finish().finished, "nothing answered is nothing to score")
        var s = open.goTo(2).answer(Response.Truth(true)).goTo(0).answer(Response.Truth(false))
        assertEquals(2, s.unanswered)
        assertEquals(listOf(false, null, true, null), quiz.indices.map(s::isRight))
        assertEquals(s, s.answer(Response.Truth(true)), "a marked answer is final")
        assertEquals(listOf("q1"), s.missed.map { it.q })
        s = s.finish()
        assertEquals(1, s.right)
        assertEquals(listOf("q1", "q2", "q4"), s.missed.map { it.q }, "a question left open counts as missed")
        assertEquals(s, s.goTo(1).answer(Response.Truth(true)).goTo(0), "a finished run takes no more answers")
    }

    @Test
    fun anAnswerCanBeChangedWhileMarksAreHeldBack() {
        val s = QuizSession(listOf(Question.TrueFalse("a", true)), showAnswers = false).answer(Response.Truth(false)).answer(Response.Truth(true))
        assertEquals(1, s.finish().right)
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

    private val twoQuizzes = "Intro\n```quiz\n{\"title\": \"T\", \"level\": 3, \"questions\": [{\"type\": \"truefalse\", \"q\": \"A\", \"answer\": true, \"tag\": \"x\"}]}\n```\nMiddle  \n```quiz\n{\"questions\": [{\"type\": \"typed\", \"q\": \"B\", \"answer\": \"b\"}, {\"type\": \"typed\", \"q\": \"C\", \"answer\": \"c\"}]}\n```\nEnd"

    private fun questions(body: String) = (Quizzes.of(body) as QuizRead.Ok).quiz.questions

    @Test
    fun aQuestionIsChangedInItsOwnBlockAndTheRestStays() {
        val changed = Quizzes.edited(twoQuizzes, 0, Question.TrueFalse("A2", false, "why"))!!
        assertEquals(listOf("A2", "B", "C"), questions(changed).map { it.q })
        assertTrue("\"level\"" in changed && "\"tag\"" in changed && changed.startsWith("Intro\n") && "\nMiddle  \n" in changed && changed.endsWith("\nEnd"))
        assertEquals(twoQuizzes.substringAfter("Middle"), changed.substringAfter("Middle"))
    }

    @Test
    fun everyKindOfQuestionIsReadBackTheSame() {
        val all = listOf(
            Question.Choice("One \"right\"?", listOf("a", "b", "c"), setOf("b"), "because"), Question.Choice("Two?", listOf("a", "b", "c"), setOf("a", "c")),
            Question.TrueFalse("T?", false), Question.Typed("Type?", listOf("x", "y")), Question.Matching("Match", listOf("a" to "1", "b" to "2")),
        )
        val body = all.foldIndexed("Text") { i, b, q -> Quizzes.edited(b, i, q)!! }
        assertEquals(all, questions(body))
        assertTrue(body.startsWith("Text\n\n```quiz"))
    }

    @Test
    fun deletingTheLastQuestionTakesTheBlockAway() {
        val one = Quizzes.edited(twoQuizzes, 0, null)!!
        assertEquals(listOf("B", "C"), questions(one).map { it.q })
        assertTrue("\"title\"" !in one)
        assertEquals("Hi", Quizzes.edited("Hi\n```quiz\n{\"questions\": [{\"type\": \"typed\", \"q\": \"B\", \"answer\": \"b\"}]}\n```", 0, null))
        assertEquals(null, Quizzes.edited(twoQuizzes, 3, null))
    }

    @Test
    fun aQuestionThatCannotBeAnsweredIsNotSaved() {
        assertTrue(Quizzes.problem(Question.Choice("Q", listOf("a", "b"), emptySet())) != null)
        assertTrue(Quizzes.problem(Question.Choice("Q", listOf("a"), setOf("a"))) != null)
        assertTrue(Quizzes.problem(Question.Typed(" ", listOf("a"))) != null)
        assertEquals(null, Quizzes.edited(twoQuizzes, 0, Question.Typed("Q", listOf(" "))))
    }

    @Test
    fun aNoteWithoutATypeIsAReviewerOnlyWithAQuizOrHiddenAnswer() {
        assertEquals(NoteType.PLAIN, Note("a", body = "- [ ] milk").shownType)
        assertEquals(NoteType.REVIEWER, Note("a", body = twoQuizzes).shownType)
        assertEquals(NoteType.REVIEWER, Note("a", body = "<details><summary>Q</summary>\nA\n</details>").shownType)
        assertEquals(NoteType.REFERENCE, Note("a", body = twoQuizzes, type = NoteType.REFERENCE).shownType)
        assertEquals(1 to 2, Note("a", body = "- [x] a\n- [ ] b\nc").ticks)
    }

    @Test
    fun aTypeTravelsInTheFile() {
        val file = NoteFormat.write(Note("a", "T", "x", type = NoteType.CHECKLIST))
        assertEquals(NoteType.CHECKLIST, (NoteFormat.read("t.md", file) as NoteFormat.Read.Ok).note.type)
        assertTrue("type:" !in NoteFormat.write(Note("a", "T", "x")))
        assertEquals(null, (NoteFormat.read("t.md", "---\ntype: something\n---\nx") as NoteFormat.Read.Ok).note.type)
    }
}
