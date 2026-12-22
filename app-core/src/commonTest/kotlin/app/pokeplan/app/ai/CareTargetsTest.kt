package app.pokeplan.app.ai

import app.pokeplan.app.GameStore
import app.pokeplan.app.care.CareStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CareTargetsTest {

    private val utc = TimeZone.UTC
    private val monday = LocalDateTime(2026, 10, 19, 9, 0).toInstant(utc).toEpochMilliseconds()

    private fun care(): CareStore {
        val clock = FakeClock(monday)
        val game = GameStore(MemoryStorage(), clock, utc, Random(7))
        game.start("Sophia", 25)
        return CareStore(MemoryStorage(), clock, game, utc, rng = Random(3))
    }

    @Test
    fun aRoutineIsAddedUndoneAndRefusedWhenAlreadyThere() {
        val care = care()
        val target = careTargets { care }.single { it.id == "care.routine" }
        val values = mapOf("name" to "Stretch", "days" to "Mon, wednesday fri", "time" to "09:30")

        target.check(values)
        assertTrue(care.data.routines.isEmpty())

        val added = target.add(values)
        val routine = care.data.routines.single()
        assertEquals("Stretch", routine.title)
        assertEquals(LocalTime(9, 30), routine.time)
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), routine.days)
        assertFailsWith<AiRefused> { target.add(mapOf("name" to "stretch")) }
        assertEquals(1, care.data.routines.size)

        assertTrue(assertNotNull(added.undo).invoke())
        assertTrue(care.data.routines.isEmpty())
    }

    private fun game() = GameStore(MemoryStorage(), FakeClock(monday), utc, Random(7)).also { it.start("Sophia", 25) }

    private fun item(id: String, was: String, fields: String) =
        """{"op":"update","to":"care.routine","id":"$id","was":{$was},"fields":{$fields}}"""

    private fun file(vararg items: String) = """{"pokelife":1,"items":[${items.joinToString(",")}]}"""

    @Test
    fun anExportedRoutineIsChangedOnceAndUndone() {
        val care = care()
        val game = game()
        val targets = careTargets { care }
        val routine = care.addRoutine("Stretch", LocalTime(9, 30), setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY))
        care.archiveRoutine(care.addRoutine("Old one").id)

        val export = AiAnswers.export(game, "about", tasks = false, others = targets.mapNotNull { it.edits })
        assertTrue("\"name\":\"Stretch\",\"days\":\"mon, fri\",\"time\":\"09:30\"" in export, export)
        assertTrue("Old one" !in export)

        val text = file(item(routine.id, """"days":"mon, fri","time":"09:30"""", """"days":null,"time":"10:00""""))
        val proposed = AiAnswers.preview(game, targets, text).single()
        assertEquals(null, proposed.problem)
        assertEquals(routine, care.data.routines.first { it.id == routine.id }, "a preview writes nothing")

        val done = AiAnswers.apply(game, targets, listOf(proposed)).single()
        assertEquals(AiOutcome.CHANGED, done.outcome)
        assertEquals("CARE", done.module)
        val changed = care.data.routines.first { it.id == routine.id }
        assertEquals(LocalTime(10, 0), changed.time)
        assertTrue(changed.days.isEmpty())
        // The same file again no longer matches.
        assertEquals("You changed it after the export.", AiAnswers.preview(game, targets, text).single().problem)

        assertTrue(assertNotNull(done.undo).invoke())
        assertEquals(routine, care.data.routines.first { it.id == routine.id })
    }

    @Test
    fun aChangeThatTakesAnotherNameOrNamesNoWasIsRefused() {
        val care = care()
        val routine = care.addRoutine("Stretch")
        care.addRoutine("Walk")
        val targets = careTargets { care }
        val refused = AiAnswers.preview(
            game(), targets,
            file(
                item(routine.id, """"name":"Stretch"""", """"name":"walk""""),
                item(routine.id, "", """"name":"Yoga""""),
                item("gone", """"name":"Stretch"""", """"name":"Yoga""""),
            ),
        )
        assertTrue(refused.all { it.problem != null }, refused.toString())
        assertEquals(listOf("Stretch", "Walk"), care.data.routines.map { it.title })
    }
}
