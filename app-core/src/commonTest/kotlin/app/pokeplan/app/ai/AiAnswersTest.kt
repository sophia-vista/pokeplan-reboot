package app.pokeplan.app.ai

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import kotlin.random.Random
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import app.pokeplan.app.plan.addTask
import app.pokeplan.app.plan.deleteTask
import app.pokeplan.app.plan.updateTask

class AiAnswersTest {
    private fun store() = GameStore(MemoryStorage(), { 1_700_000_000_000L }, TimeZone.UTC, Random(5)).also { it.start("Red", 25) }

    private fun targets(s: GameStore) = listOf(AiAnswers.planTask(s))
    private fun preview(s: GameStore, text: String) = AiAnswers.preview(s, targets(s), text)
    private fun apply(s: GameStore, text: String): List<AiChange> {
        val all = preview(s, text)
        val refused = all.filter { it.problem != null }.map { AiChange(it.title, AiOutcome.LEFT_OUT, it.problem!!) }
        return AiAnswers.apply(s, targets(s), all) + refused
    }

    private fun mine(s: GameStore) = s.data.tasks.filter { !it.tutorial }

    private fun file(vararg items: String) = """{"pokelife":1,"items":[${items.joinToString(",")}]}"""
    private fun add(fields: String) = """{"op":"add","to":"plan.task","fields":{$fields}}"""
    private fun update(id: String, was: String, fields: String) = """{"op":"update","to":"plan.task","id":"$id","was":{$was},"fields":{$fields}}"""

    @Test fun addsAndUndoes() {
        val s = store()
        val r = apply(s, "```json\n" + file(add(""""title":"Dentist","planned":"2027-01-04","time":"09:30"""")) + "\n```")
        assertEquals(AiOutcome.ADDED, r.single().outcome)
        assertEquals("09:30", mine(s).single().plannedTime.toString())
        assertTrue(r.single().undo!!())
        assertFalse(mine(s).single().isOpen)
    }

    @Test fun aSecondCopyIsLeftOut() {
        val s = store()
        val f = file(add(""""title":"Dentist""""))
        apply(s, f)
        assertEquals(AiOutcome.LEFT_OUT, apply(s, f).single().outcome)
        assertEquals(1, mine(s).size)
    }

    @Test fun changesOnlyWhatStillMatches() {
        val s = store()
        val id = s.addTask("Dentist").id
        val f = file(update(id, """"title":"Dentist"""", """"title":"Call the dentist""""))
        val done = apply(s, f).single()
        assertEquals(AiOutcome.CHANGED, done.outcome)
        assertEquals(AiOutcome.LEFT_OUT, apply(s, f).single().outcome)
        assertTrue(done.undo!!())
        assertEquals("Dentist", mine(s).single().title)
    }

    @Test fun previewWritesNothingAndOnlyTickedItemsApply() {
        val s = store()
        val id = s.addTask("Dentist").id
        val all = preview(s, file(add(""""title":"A""""), add(""""title":"B""""), update(id, "", """"done":true""")))
        assertEquals(listOf("Dentist"), mine(s).map { it.title })
        assertTrue(all.last().sensitive)
        AiAnswers.apply(s, targets(s), listOf(all[1]))
        assertEquals(listOf("Dentist", "B"), mine(s).map { it.title })
        assertTrue(mine(s).first().isOpen)
        AiAnswers.apply(s, targets(s), listOf(all[2]))
        assertFalse(s.data.tasks.first { it.id == id }.isOpen)
    }

    @Test fun aChangeIsCheckedAgainWhenApplied() {
        val s = store()
        val id = s.addTask("Dentist").id
        val all = preview(s, file(update(id, """"title":"Dentist"""", """"title":"Call"""")))
        s.updateTask(s.data.tasks.first { it.id == id }.copy(title = "Mine now"))
        assertEquals(AiOutcome.LEFT_OUT, AiAnswers.apply(s, targets(s), all).single().outcome)
    }

    @Test fun oneBadItemDoesNotStopTheRest() {
        val s = store()
        val r = apply(
            s,
            file(
                add(""""title":"A","reward":"CANDY""""), add(""""title":"B","time":"09:00""""),
                add(""""title":"C","planned":"soon""""), add(""""title":"D""""),
            ),
        )
        assertEquals(listOf(AiOutcome.ADDED, AiOutcome.LEFT_OUT, AiOutcome.LEFT_OUT, AiOutcome.LEFT_OUT), r.map { it.outcome })
        assertEquals("D", mine(s).single().title)
    }

    @Test fun dueTakesADateAndTime() {
        val s = store()
        assertEquals(AiOutcome.ADDED, apply(s, file(add(""""title":"Tax","due":"2027-01-04T17:00""""))).single().outcome)
        assertEquals("2027-01-04T17:00", mine(s).single().due.toString())
    }

    @Test fun onlyATaskAlreadyThereCanBeMarkedDone() {
        assertEquals(AiOutcome.LEFT_OUT, apply(store(), file(add(""""title":"A","done":true"""))).single().outcome)
    }

    @Test fun promptListsWhatAFieldTakes() {
        val s = store()
        val prompt = AiAnswers.prompt(listOf(AiAnswers.planTask(s)))
        assertTrue("rank (E, D, C, B, A)" in prompt, prompt)
        s.data.lists.forEach { assertTrue(it.name !in prompt, "a list name is in the prompt") }
    }

    @Test fun refusesWhatIsNotAnAnswerFile() {
        val s = store()
        assertFalse(AiAnswers.looksLike("Buy milk"))
        assertEquals(AiOutcome.LEFT_OUT, apply(s, "{\"pokelife\":2}").single().outcome)
        assertTrue(mine(s).isEmpty())
    }

    @Test fun theExportHoldsOpenTasksAndNoListNames() {
        val s = store()
        s.addTask("Dentist")
        val gone = s.addTask("Old").id
        s.deleteTask(gone)
        val out = AiAnswers.export(s, "")
        assertTrue("Dentist" in out)
        assertFalse("\"Old\"" in out)
        s.data.lists.forEach { assertFalse("\"name\":\"${it.name}\"" in out) }
    }
}
