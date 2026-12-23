package app.pokeplan.app.ai

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import kotlinx.datetime.LocalDate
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
import app.pokeplan.app.plan.addEvent

class PlanTargetsTest {

    private fun store(): GameStore {
        val clock = FakeClock(LocalDateTime(2026, 11, 7, 18, 0).toInstant(TimeZone.UTC).toEpochMilliseconds())
        return GameStore(MemoryStorage(), clock, TimeZone.UTC, Random(7)).also { it.start("Tester", 25) }
    }

    private fun GameStore.events() = planTargets(this).single { it.id == "plan.event" }

    private fun change(text: String) = """{"pokelife":1,"items":[$text]}"""

    @Test
    fun anEventIsAddedUndoneAndNotAddedTwice() {
        val s = store()
        val values = mapOf("title" to "Dentist", "date" to "2026-11-10", "time" to "09:30", "minutes" to "45", "place" to "Clinic")
        val added = s.events().add(values)
        val e = s.data.events.single()
        assertEquals(LocalTime(9, 30), e.start)
        assertEquals(45, e.minutes)
        assertEquals("Clinic", e.location)
        assertFailsWith<AiRefused> { s.events().add(values) }
        assertTrue(assertNotNull(added.undo)())
        assertTrue(s.data.events.isEmpty())
    }

    @Test
    fun anEventWithoutATimeLastsAllDay() {
        val s = store()
        s.events().add(mapOf("title" to "Trip", "date" to "2026-11-10", "lastDate" to "2026-11-12"))
        val e = s.data.events.single()
        assertTrue(e.allDay)
        assertEquals(LocalDate(2026, 11, 12), e.lastDay)
        assertFailsWith<AiRefused> { s.events().check(mapOf("title" to "Back", "date" to "2026-11-10", "lastDate" to "2026-11-09")) }
    }

    @Test
    fun anExportedEventIsChangedOnlyWhileItIsAsExported() {
        val s = store()
        val id = s.addEvent("Dentist", LocalDate(2026, 11, 10), LocalTime(9, 30), 60).id
        val file = change("""{"op":"update","to":"plan.event","id":"$id","was":{"date":"2026-11-10"},"fields":{"date":"2026-11-11"}}""")
        val proposal = AiAnswers.preview(s, planTargets(s), file).single()
        assertEquals(null, proposal.problem)
        AiAnswers.apply(s, planTargets(s), listOf(proposal)) {}
        assertEquals(LocalDate(2026, 11, 11), s.data.events.single().day)
        assertEquals("You changed it after the export.", AiAnswers.preview(s, planTargets(s), file).single().problem)
    }
}
