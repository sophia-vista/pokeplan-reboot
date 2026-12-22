package app.pokeplan.app.ai

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import kotlin.random.Random
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AiAnswersTest {
    private fun store() = GameStore(MemoryStorage(), { 1_700_000_000_000L }, TimeZone.UTC, Random(5)).also { it.start("Red", 25) }

    private fun mine(s: GameStore) = s.data.tasks.filter { !it.tutorial }

    private fun file(vararg items: String) = """{"pokelife":1,"items":[${items.joinToString(",")}]}"""
    private fun add(fields: String) = """{"op":"add","to":"plan.task","fields":{$fields}}"""
    private fun update(id: String, was: String, fields: String) = """{"op":"update","to":"plan.task","id":"$id","was":{$was},"fields":{$fields}}"""

    @Test fun addsAndUndoes() {
        val s = store()
        val r = AiAnswers.apply(s, "```json\n" + file(add(""""title":"Dentist","planned":"2027-01-04","time":"09:30"""")) + "\n```")
        assertEquals(AiOutcome.ADDED, r.single().outcome)
        assertEquals("09:30", mine(s).single().plannedTime.toString())
        assertTrue(AiAnswers.undo(s, r.single()))
        assertFalse(mine(s).single().isOpen)
    }

    @Test fun aSecondCopyIsLeftOut() {
        val s = store()
        val f = file(add(""""title":"Dentist""""))
        AiAnswers.apply(s, f)
        assertEquals(AiOutcome.LEFT_OUT, AiAnswers.apply(s, f).single().outcome)
        assertEquals(1, mine(s).size)
    }

    @Test fun changesOnlyWhatStillMatches() {
        val s = store()
        val id = s.addTask("Dentist").id
        val f = file(update(id, """"title":"Dentist"""", """"title":"Call the dentist""""))
        val done = AiAnswers.apply(s, f).single()
        assertEquals(AiOutcome.CHANGED, done.outcome)
        // The same file again: the title is no longer what it was.
        assertEquals(AiOutcome.LEFT_OUT, AiAnswers.apply(s, f).single().outcome)
        assertTrue(AiAnswers.undo(s, done))
        assertEquals("Dentist", mine(s).single().title)
    }

    @Test fun doneWaitsForAYes() {
        val s = store()
        val id = s.addTask("Dentist").id
        val r = AiAnswers.apply(s, file(update(id, "", """"done":true"""))).single()
        assertTrue(r.asksDone)
        assertTrue(mine(s).single().isOpen)
    }

    @Test fun oneBadItemDoesNotStopTheRest() {
        val s = store()
        val r = AiAnswers.apply(
            s,
            file(
                add(""""title":"A","reward":"CANDY""""), add(""""title":"B","time":"09:00""""),
                add(""""title":"C","planned":"soon""""), add(""""title":"D""""),
            ),
        )
        assertEquals(listOf(AiOutcome.LEFT_OUT, AiOutcome.LEFT_OUT, AiOutcome.LEFT_OUT, AiOutcome.ADDED), r.map { it.outcome })
        assertEquals("D", mine(s).single().title)
    }

    @Test fun refusesWhatIsNotAnAnswerFile() {
        val s = store()
        assertFalse(AiAnswers.looksLike("Buy milk"))
        assertEquals(AiOutcome.LEFT_OUT, AiAnswers.apply(s, "{\"pokelife\":2}").single().outcome)
        assertTrue(mine(s).isEmpty())
    }

    @Test fun theExportHoldsOpenTasksAndNoListNames() {
        val s = store()
        s.addTask("Dentist")
        val gone = s.addTask("Old").id
        s.deleteTask(gone)
        val out = AiAnswers.export(s)
        assertTrue("Dentist" in out)
        assertFalse("\"Old\"" in out)
        s.data.lists.forEach { assertFalse("\"name\":\"${it.name}\"" in out) }
    }
}
