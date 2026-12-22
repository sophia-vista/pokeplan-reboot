package app.pokeplan.app.ai

import app.pokeplan.app.GameStore
import app.pokeplan.app.base.BaseStore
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

class BaseTargetsTest {

    private val utc = TimeZone.UTC
    private val clock = FakeClock(LocalDateTime(2026, 11, 7, 18, 0).toInstant(utc).toEpochMilliseconds())
    private val game = GameStore(MemoryStorage(), clock, utc, Random(7)).also { it.start("Sophia", 25) }
    private val home = BaseStore(MemoryStorage(), clock, game, utc, rng = Random(3))
    private val targets = baseTargets { home }.associateBy { it.id }

    private fun target(id: String) = targets.getValue(id)

    @Test
    fun shoppingAddsUndoesAndRefusesADuplicate() {
        val t = target("base.shopping")
        val added = t.add(mapOf("name" to "Oat milk"))
        assertEquals(listOf("Oat milk"), home.data.restock.map { it.name })
        assertFailsWith<AiRefused> { t.check(mapOf("name" to "oat milk")) }
        assertTrue(assertNotNull(added.undo)())
        assertTrue(home.data.restock.isEmpty())
    }

    @Test
    fun choreAddsUndoesAndRefusesABadDay() {
        val t = target("base.chore")
        assertFailsWith<AiRefused> { t.check(mapOf("name" to "Water the plants", "day" to "tomorrow")) }
        assertTrue(home.data.chores.isEmpty())
        val added = t.add(mapOf("name" to "Water the plants", "day" to "2026-11-09", "repeat" to "weekly"))
        assertEquals("Water the plants", home.data.chores.single().title)
        assertTrue(assertNotNull(added.undo)())
        assertTrue(home.data.chores.isEmpty())
    }

    @Test
    fun supplyAddsUndoesAndRefusesABadQuantity() {
        val t = target("base.supply")
        assertFailsWith<AiRefused> { t.check(mapOf("name" to "Rice", "quantity" to "lots")) }
        assertTrue(home.data.supplies.isEmpty())
        val added = t.add(mapOf("name" to "Rice", "quantity" to "2.5", "unit" to "kg"))
        assertEquals(2500L, home.data.supplies.single().quantityMilli)
        assertTrue(assertNotNull(added.undo)())
        assertTrue(home.data.supplies.isEmpty())
    }
}
