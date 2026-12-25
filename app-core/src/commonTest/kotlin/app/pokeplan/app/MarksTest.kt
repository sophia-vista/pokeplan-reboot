package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.Region
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.Nature
import app.pokeplan.core.reward.LifetimeMarks
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MarksTest {
    private val storage = MemoryStorage()

    private fun store() = GameStore(storage, FakeClock(1_800_000_000_000L), TimeZone.UTC, Random(7))

    private fun started() = store().also { it.start("Tester", 4) }

    private fun days(count: Int) = (0 until count).map { LocalDate(2026, 1, 1).plus(DatePeriod(days = it)) }.toSet()

    private fun GameStore.candy() = data.player.inventory[Items.LEVEL_CANDY]

    @Test
    fun pastProgressPaysEachMarkOnce() {
        val s = started()
        val candy = s.candy()
        s.update { it.copy(activeDays = days(100), player = it.player.copy(caught = (1..200).toSet())) }
        s.tick()
        s.tick()
        assertEquals(listOf("days-30", "days-100", "species-100", "species-200"), s.data.marksPaid)
        assertEquals(candy + 3, s.candy())
        assertEquals(1, s.data.player.inventory["lucky-egg"])
        val again = store()
        again.tick()
        assertEquals(s.data.marksPaid, again.data.marksPaid)
        assertEquals(candy + 3, again.candy())
    }

    @Test
    fun aCompletedModuleRegionPaysOnce() {
        val s = started()
        val region = Dex.regionDex(Region.CARE).map { it.id }.toSet()
        s.update { it.copy(player = it.player.copy(caught = region)) }
        s.tick()
        assertTrue("region-care" in s.data.marksPaid)
        val mints = s.data.player.inventory[Items.NATURE_MINT]
        s.update { it.copy(player = it.player.copy(caught = it.player.caught + 1)) }
        s.tick()
        assertEquals(mints, s.data.player.inventory[Items.NATURE_MINT])
    }

    @Test
    fun everyMarkNamesARealItemAndAnOwnId() {
        LifetimeMarks.all.forEach { assertNotNull(Items.get(it.itemId), it.id) }
        assertEquals(LifetimeMarks.all.size, LifetimeMarks.all.map { it.id }.toSet().size)
    }

    @Test
    fun aPokemonKeepsItsOriginalNatureAndEvolutions() {
        val s = started()
        val starter = s.data.player.pokemon.single()
        assertEquals(starter.nature, starter.originalNature)
        val changed = if (starter.nature == Nature.entries.first()) Nature.entries.last() else Nature.entries.first()
        s.grant(Items.SUPER_CANDY, 1)
        s.update { it.copy(player = it.player.copy(pokemon = listOf(starter.copy(level = 16).withNature(changed)))) }
        s.evolve(starter.id, s.evolutionOptions(starter.id).first { it.available })
        val after = store().data.player.pokemon.single()
        assertEquals(starter.nature, after.originalNature)
        assertEquals(changed, after.nature)
        assertEquals(listOf(4 to 5), after.evolutions.map { it.fromSpeciesId to it.toSpeciesId })
        assertEquals(1_800_000_000_000L, after.evolutions.single().atMillis)
    }
}
