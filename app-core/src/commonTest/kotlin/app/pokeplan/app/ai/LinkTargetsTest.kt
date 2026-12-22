package app.pokeplan.app.ai

import app.pokeplan.app.GameStore
import app.pokeplan.app.link.LinkStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LinkTargetsTest {

    private fun link(): LinkStore {
        val clock = FakeClock(LocalDateTime(2026, 11, 7, 18, 0).toInstant(TimeZone.UTC).toEpochMilliseconds())
        val game = GameStore(MemoryStorage(), clock, TimeZone.UTC, Random(7))
        game.start("Sophia", 25)
        return LinkStore(MemoryStorage(), clock, game, TimeZone.UTC, rng = Random(3))
    }

    private fun LinkStore.target(id: String) = linkTargets { this }.single { it.id == id }

    @Test
    fun aMemoryIsAddedUndoneAndNotAddedTwice() {
        val s = link()
        val ana = assertNotNull(s.addPerson("Ana").record)
        val t = s.target("link.memory")
        val values = mapOf("title" to "Lunch", "text" to "Ramen", "date" to "2026-11-01", "person" to "Ana")
        val added = t.add(values)
        assertEquals(listOf(ana.id), s.data.memories.single().personIds)
        assertFailsWith<AiRefused> { t.add(values) }
        assertTrue(assertNotNull(added.undo)())
        assertTrue(s.data.memories.isEmpty())
    }

    @Test
    fun aDateIsAddedUndoneAndRefusesABadDay() {
        val s = link()
        val t = s.target("link.date")
        assertFailsWith<AiRefused> { t.check(mapOf("title" to "Recital", "date" to "2026-02-30")) }
        val added = t.add(mapOf("title" to "Recital", "date" to "2027-01-04"))
        assertEquals(4, s.data.dates.single().day)
        assertTrue(assertNotNull(added.undo)())
        assertTrue(s.data.dates.isEmpty())
    }

    @Test
    fun aFollowUpIsAddedUndoneAndRefusesAnUnknownPerson() {
        val s = link()
        val t = s.target("link.followup")
        assertFailsWith<AiRefused> { t.add(mapOf("title" to "Call back", "person" to "Nobody")) }
        assertTrue(s.data.followUps.isEmpty())
        val added = t.add(mapOf("title" to "Call back", "day" to "2026-11-10"))
        assertEquals(1, s.data.followUps.size)
        assertTrue(assertNotNull(added.undo)())
        assertTrue(s.data.followUps.isEmpty())
    }
}
