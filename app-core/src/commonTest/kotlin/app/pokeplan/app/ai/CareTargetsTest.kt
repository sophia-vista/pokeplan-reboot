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
}
