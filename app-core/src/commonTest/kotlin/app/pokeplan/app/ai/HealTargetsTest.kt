package app.pokeplan.app.ai

import app.pokeplan.app.GameStore
import app.pokeplan.app.heal.HealStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.heal.ActivityType
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class HealTargetsTest {

    private val utc = TimeZone.UTC
    private val clock = FakeClock(LocalDateTime(2026, 11, 7, 18, 0).toInstant(utc).toEpochMilliseconds())
    private val game = GameStore(MemoryStorage(), clock, utc, Random(7)).also { it.start("Sophia", 25) }
    private val heal = HealStore(MemoryStorage(), clock, game, utc, rng = Random(3))
    private val targets = healTargets({ heal }, { clock.millis }, utc)

    private fun target(id: String) = targets.single { it.id == id }

    @Test
    fun waterIsAddedOnceAndUndone() {
        val water = target("heal.water")
        val added = water.add(mapOf("amount" to "250"))
        assertEquals(250, heal.data.hydration.single().ml)
        assertFailsWith<AiRefused> { water.add(mapOf("amount" to "250")) }
        assertEquals(true, added.undo?.invoke())
        assertTrue(heal.data.hydration.isEmpty())
    }

    @Test
    fun aPaperBecomesAHealthNoteAndIsNoKindForAnAiAnswer() {
        val note = healNoteTarget { heal }
        val added = note.add(mapOf("text" to "City Eye Clinic\nNext check in one year", "date" to "2026-11-06"))
        assertEquals("City Eye Clinic\nNext check in one year", heal.data.healthNotes.single().text)
        assertFailsWith<AiRefused> { note.check(mapOf("text" to "x".repeat(501))) }
        assertFailsWith<AiRefused> { note.check(mapOf("text" to "x", "date" to "2026-11-08")) }
        assertEquals(true, added.undo?.invoke())
        assertTrue(heal.data.healthNotes.isEmpty())
        assertTrue(targets.none { it.id == note.id })
    }

    @Test
    fun weightIsAddedAndUndoneAndNeverAheadOfTime() {
        val weight = target("heal.weight")
        val added = weight.add(mapOf("value" to "68,4", "unit" to "kg", "date" to "2026-11-06"))
        assertEquals(68.4, heal.data.measurements.single().value)
        assertFailsWith<AiRefused> { weight.check(mapOf("value" to "68", "date" to "2026-11-08")) }
        assertEquals(true, added.undo?.invoke())
        assertTrue(heal.data.measurements.isEmpty())
    }

    @Test
    fun aNightStartsTheEveningBeforeAndIsUndone() {
        val sleep = target("heal.sleep")
        val added = sleep.add(mapOf("asleep" to "23:00", "woke" to "07:00"))
        assertEquals(480, heal.data.sleep.single().minutes)
        assertFailsWith<AiRefused> { sleep.check(mapOf("asleep" to "17:00", "woke" to "19:00")) }
        assertEquals(true, added.undo?.invoke())
        assertTrue(heal.data.sleep.isEmpty())
    }

    @Test
    fun anActivityIsAddedAndUndone() {
        val activity = target("heal.activity")
        val added = activity.add(mapOf("type" to "Walk", "minutes" to "30", "km" to "2.5", "note" to "Park"))
        val record = heal.data.activities.single()
        assertEquals(ActivityType.WALK, record.type)
        assertEquals(2500, record.distanceMeters)
        assertFailsWith<AiRefused> { activity.check(mapOf("type" to "Walk", "minutes" to "0")) }
        assertEquals(true, added.undo?.invoke())
        assertTrue(heal.data.activities.isEmpty())
    }

    @Test
    fun aMealIsAddedOnceWithUnknownFiguresLeftUnknownAndUndoTakesTheNewFoodToo() {
        val meal = target("heal.meal")
        val added = meal.add(mapOf("meal" to "LUNCH", "food" to "Pancit", "kcal" to "380"))
        assertEquals(listOf("Pancit"), heal.data.foods.map { it.name })
        assertEquals(380.0, heal.data.meals.single().perPortion[app.pokeplan.heal.Nutrient.KCAL])
        assertNull(heal.data.meals.single().perPortion[app.pokeplan.heal.Nutrient.PROTEIN])
        assertFailsWith<AiRefused> { meal.add(mapOf("meal" to "LUNCH", "food" to "pancit")) }
        assertTrue(added.undo!!.invoke())
        assertTrue(heal.data.meals.isEmpty() && heal.data.foods.isEmpty())
    }
}
