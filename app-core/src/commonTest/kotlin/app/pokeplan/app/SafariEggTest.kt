package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.world.safariCamp
import app.pokeplan.app.world.safariAdvance
import app.pokeplan.app.world.safariConvert
import app.pokeplan.app.world.safariEgg
import app.pokeplan.app.world.safariNextDay
import app.pokeplan.app.world.safariSave
import app.pokeplan.world.Safari
import app.pokeplan.world.SafariDay
import app.pokeplan.world.SafariEgg
import app.pokeplan.world.SafariResident
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.TimeZone

class SafariEggTest {
    private val week = 7 * 86_400_000L
    private var now = 1_700_000_000_000L
    private val storage = MemoryStorage()
    private fun store() = GameStore(storage, { now }, TimeZone.UTC, Random(5))

    private fun GameStore.play(): SafariDay {
        val day = safariSave(Safari.tick(Safari.open(data.world.safari, nowMillis), Safari.OPEN_MILLIS))
        safariNextDay()
        return day
    }

    private fun GameStore.owned() = data.player.pokemon.size

    @Test
    fun continuousParkGivesSixEggsADayWithoutRaisingTheShinyChance() {
        val s = store().also { it.start("Red", 25) }
        assertTrue(s.safariConvert())
        val pity = s.data.player.copy(pokemon = emptyList(), caught = emptySet())
        fun GameStore.eggs(): Int {
            var taken = 0
            repeat(60) { safariAdvance(60_000L, active = true); if (safariEgg() != null) taken++ }
            return taken
        }
        assertEquals(6, s.eggs())
        assertEquals(pity, s.data.player.copy(pokemon = emptyList(), caught = emptySet()))
        val reloaded = store()
        assertEquals(0, reloaded.eggs())
        now += 86_400_000L
        assertEquals(6, reloaded.eggs())
    }

    @Test
    fun aThreeStarDayAddsBerriesOnceAlongsideThePrize() {
        val s = store().also { it.start("Red", 25) }
        val grass = app.pokeplan.world.SafariPlace.TALL_GRASS
        s.safariCamp { park ->
            park.copy(plots = mapOf(0 to app.pokeplan.world.SafariPlot(grass, SafariResident.NIDORAN_M),
                1 to app.pokeplan.world.SafariPlot(grass, SafariResident.NIDORAN_F)), levels = mapOf(grass to 1),
                care = listOf(SafariResident.NIDORAN_M, SafariResident.NIDORAN_F).associateWith { app.pokeplan.world.SafariComfort(things = setOf(app.pokeplan.world.SafariThing.RED_PLANT), toy = app.pokeplan.world.SafariThing.TIRE, toyMillis = 60_000) })
        }
        val before = s.data.player.inventory
        val over = Safari.tick(Safari.open(s.data.world.safari, now), Safari.OPEN_MILLIS).copy(troubles = emptyList())
        val prize = assertNotNull(s.safariSave(over).books?.prize)
        s.safariSave(over)
        assertEquals(before[prize] + 1, s.data.player.inventory[prize])
        assertEquals(before["berry-sweet"] + 3, s.data.player.inventory["berry-sweet"])
    }

    @Test
    fun aDayPaysOnceHoweverOftenItIsSaved() {
        val s = store().also { it.start("Red", 25); it.safariCamp { p -> p } }
        val over = Safari.tick(Safari.open(s.data.world.safari, now), Safari.OPEN_MILLIS)
        val paid = s.safariSave(over)
        val park = s.data.world.safari
        assertNotNull(paid.books)
        assertEquals(paid, s.safariSave(over))
        assertEquals(paid, s.safariSave(paid))
        s.safariNextDay()
        s.safariSave(over)
        assertEquals(park, s.data.world.safari)
        assertNull(s.data.world.safariDay)
    }

    @Test
    fun theParkGivesOneEggAWeekOfTheBaseForm() {
        val s = store().also { it.start("Red", 25); it.safariCamp { p -> Safari.swap(p.copy(seed = 3, care = mapOf(SafariResident.DODUO to app.pokeplan.world.SafariComfort(things = setOf(app.pokeplan.world.SafariThing.PRETTY_FLOWERS)))), 3, 1) } }
        val before = s.owned()
        repeat(6) { s.play() }
        assertEquals(before, s.owned())
        val hatched = s.safariEgg()
        assertEquals(SafariResident.DODUO.species, hatched?.speciesId)
        assertEquals(Origin.How.SAFARI_EGG, s.data.origins[hatched?.id]?.how)
        assertNull(s.safariEgg())
        repeat(10) { s.play(); s.safariEgg() }
        assertEquals(before + 1, s.owned())
        val again = store()
        repeat(4) { again.play(); again.safariEgg() }
        assertEquals(before + 1, again.owned())
        now -= week
        repeat(4) { again.play(); again.safariEgg() }
        assertEquals(before + 1, again.owned())
        now += 2 * week
        repeat(4) { again.play(); again.safariEgg() }
        assertEquals(before + 2, again.owned())
        again.safariCamp { it.copy(egg = SafariEgg(SafariResident.NIDORINA, 1, 0)) }
        assertEquals(29, again.safariEgg()?.speciesId)
    }
}
