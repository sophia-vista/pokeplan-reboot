package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.LevelPlan
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.PartyIds
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LevelUpManyTest {
    private val clock = FakeClock()

    private fun store(candies: Int, levels: List<Int>, storage: MemoryStorage = MemoryStorage()): GameStore {
        val base = GameStore(MemoryStorage(), clock, TimeZone.UTC, Random(1)).also { it.start("Red", 4) }.data
        val first = base.player.pokemon.single()
        val more = levels.mapIndexed { i, level -> first.copy(id = "m$i", level = level, inParty = false, partyId = PartyIds.PLAN) }
        val data = base.copy(player = base.player.copy(pokemon = base.player.pokemon + more, inventory = base.player.inventory.let { bag -> bag.remove(Items.RARE_CANDY, bag[Items.RARE_CANDY]) }.add(Items.RARE_CANDY, candies)))
        storage.save(GameStore.json.encodeToString(AppData.serializer(), data))
        return GameStore(storage, clock, TimeZone.UTC, Random(2))
    }

    private fun GameStore.candies() = data.player.inventory[Items.RARE_CANDY]
    private fun GameStore.mon(id: String): OwnedPokemon = data.player.pokemon.first { it.id == id }
    private fun GameStore.plan(level: Int, vararg ids: String) = LevelPlan.of(data.player.pokemon, ids.toSet(), level)

    @Test
    fun everyChosenOneRisesAndTheShownCandiesAreSpent() {
        val s = store(500, listOf(5, 9, 14, 30))
        val plan = s.plan(20, "m0", "m1", "m2", "m3")
        val done = assertNotNull(s.levelUpMany(plan))
        assertEquals(500 - plan.candies, s.candies())
        assertEquals(listOf(20, 20, 20, 30), listOf("m0", "m1", "m2", "m3").map { s.mon(it).level })
        assertEquals(3, done.raises.size)
        assertEquals(done.candies, done.raises.sumOf { s.mon(it.after.id).totalCandies - it.before.totalCandies })
    }

    @Test
    fun theExactNumberOfCandiesIsEnoughAndOneLessChangesNothing() {
        val price = store(0, listOf(5, 9)).plan(20, "m0", "m1").candies
        val enough = store(price, listOf(5, 9))
        assertNotNull(enough.levelUpMany(enough.plan(20, "m0", "m1")))
        assertEquals(0, enough.candies())
        val short = store(price - 1, listOf(5, 9))
        val before = short.data
        assertNull(short.levelUpMany(short.plan(20, "m0", "m1")))
        assertEquals(before, short.data)
    }

    @Test
    fun nothingHappensWhenThePriceShownIsNoLongerTrue() {
        val s = store(500, listOf(5, 9))
        val shown = s.plan(20, "m0", "m1")
        assertTrue(s.feedRareCandy("m0", 1) > 0)
        val before = s.data
        assertNull(s.levelUpMany(shown))
        assertNull(s.levelUpMany(s.plan(5, "m0", "m1")))
        assertEquals(before, s.data)
    }

    @Test
    fun undoGivesEveryCandyAndLevelBackOnce() {
        val s = store(500, listOf(5, 9, 14))
        val before = s.data.player
        val done = assertNotNull(s.levelUpMany(s.plan(20, "m0", "m1", "m2")))
        assertFalse(s.undoFeed("m0"), "the single undo does not take back a group")
        assertTrue(s.undoLevelUps(done))
        assertEquals(before.pokemon, s.data.player.pokemon)
        assertEquals(before.inventory, s.data.player.inventory)
        assertFalse(s.undoLevelUps(done))
        assertEquals(500, s.candies())
    }

    @Test
    fun undoIsRefusedOnceOneOfThemChangedOrLeft() {
        val renamed = store(500, listOf(5, 9))
        val first = assertNotNull(renamed.levelUpMany(renamed.plan(20, "m0", "m1")))
        renamed.rename("m1", "Sparky")
        val after = renamed.data
        assertFalse(renamed.undoLevelUps(first))
        assertEquals(after, renamed.data)

        val sent = store(500, listOf(5, 9))
        val second = assertNotNull(sent.levelUpMany(sent.plan(20, "m0", "m1")))
        assertTrue(sent.transfer("m1"))
        assertFalse(sent.undoLevelUps(second))
        assertEquals(20, sent.mon("m0").level)
    }

    @Test
    fun aGroupOfOneCanBeUndoneFromEitherPlace() {
        val s = store(500, listOf(5))
        val done = assertNotNull(s.levelUpMany(s.plan(9, "m0")))
        assertTrue(s.undoFeed("m0"))
        assertFalse(s.undoLevelUps(done))
        assertEquals(5, s.mon("m0").level)
    }

    @Test
    fun aLevelNeverEvolvesAnyone() {
        val s = store(2_000, listOf(5, 9))
        val species = s.data.player.pokemon.map { it.speciesId }
        assertNotNull(s.levelUpMany(s.plan(60, "m0", "m1")))
        assertEquals(species, s.data.player.pokemon.map { it.speciesId })
        assertTrue(s.data.player.pokemon.all { it.evolutions.isEmpty() })
    }

    @Test
    fun candiesSpentElsewhereMeanwhileAreNotSpentTwice() {
        val storage = MemoryStorage(shareKey = "level-up-many")
        val price = store(0, listOf(5, 9)).plan(20, "m0", "m1").candies
        val here = store(price, listOf(5, 9), storage)
        val there = GameStore(storage, clock, TimeZone.UTC, Random(3))
        val shown = here.plan(20, "m0", "m1")
        assertEquals(1, there.feedRareCandy(there.data.player.buddyId!!, 1))
        assertNull(here.levelUpMany(shown))
        assertEquals(price - 1, here.candies())
        assertEquals(5, here.mon("m0").level)
    }

    @Test
    fun hundredsAtOnceAreAllRaisedAndAllUndone() {
        val s = store(9_999, List(800) { if (it % 2 == 0) 20 else 40 })
        val before = s.data.player
        val twenties = before.pokemon.filter { it.level == 20 }.map { it.id }.toTypedArray()
        val done = assertNotNull(s.levelUpMany(s.plan(25, *twenties)))
        assertEquals(400, done.raises.size)
        assertEquals(400, s.data.player.pokemon.count { it.level == 25 })
        assertTrue(s.undoLevelUps(done))
        assertEquals(before.pokemon, s.data.player.pokemon)
    }
}
