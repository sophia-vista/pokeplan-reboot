package app.pokeplan.app

import app.pokeplan.app.testing.FakeClock
import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.Shop
import app.pokeplan.core.reward.CareEvent
import app.pokeplan.core.reward.CareKind
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.RewardEngine
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.plan.addTask
import app.pokeplan.app.plan.completeTask

class GenerousEconomyTest {

    private val utc = TimeZone.UTC
    private val clock = FakeClock(LocalDateTime(2026, 10, 19, 9, 0).toInstant(utc).toEpochMilliseconds())
    private val s = GameStore(MemoryStorage(), clock, utc, Random(3)).also { it.start("Ash", 25) }

    private fun candies() = s.data.player.inventory[Items.RARE_CANDY]

    @Test
    fun routinesFillTheHoneyTreeAndBreaksAndSkillsFillTheHotSpring() {
        val spring = app.pokeplan.core.life.PokemonMethod.HOT_SPRING
        val owned = s.data.player.pokemon.size
        s.care(CareEvent(CareKind.ROUTINE, clock.millis))
        assertEquals(0, s.methodProgress(spring))
        assertEquals(1, s.methodProgress(app.pokeplan.core.life.PokemonMethod.HONEY_TREE))
        s.care(CareEvent(CareKind.CALM_BREAK, clock.millis))
        assertEquals(1, s.methodProgress(spring))
        s.care(CareEvent(CareKind.SKILL, clock.millis))
        assertEquals(2, s.methodProgress(spring))
        s.care(CareEvent(CareKind.CALM_BREAK, clock.millis))
        assertEquals(0, s.methodProgress(spring))
        val waiting = s.encounters(app.pokeplan.core.life.LifeModule.CARE).map { it.method }
        assertEquals(4, waiting.count { it == spring })
        assertEquals(1, waiting.count { it == app.pokeplan.core.life.PokemonMethod.HONEY_TREE })
        assertEquals(5, waiting.size)
        assertEquals(owned, s.data.player.pokemon.size, "nothing joins until it is met")
    }

    @Test
    fun writingOnThreeDaysBringsOneDreamerAndADayCountsOnce() {
        val dream = app.pokeplan.core.life.PokemonMethod.DREAM_WORLD
        fun write(id: String) = s.kept(app.pokeplan.core.reward.KeptEvent(id, app.pokeplan.core.reward.KeptModule.CARE, clock.millis))
        write("a"); write("b")
        assertEquals(1, s.methodProgress(dream), "two records on one day count once")
        assertEquals(1, s.encounters(app.pokeplan.core.life.LifeModule.CARE).size)
        clock.advanceDays(1); write("c")
        clock.advanceDays(1); write("d")
        assertEquals(List(4) { dream }, s.encounters(app.pokeplan.core.life.LifeModule.CARE).map { it.method })
        assertEquals(0, s.methodProgress(dream))
    }

    @Test
    fun careMomentsPayRareCandies() {
        val before = candies()
        s.care(CareEvent(CareKind.ROUTINE, clock.millis))
        assertEquals(before + RewardEngine.CARE_CANDIES.getValue(CareKind.ROUTINE), candies())
    }

    @Test
    fun coinsBuyRareCandiesAtTheShop() {
        val task = s.addTask("Write", app.pokeplan.plan.Rank.A, planned = s.today)
        clock.millis += 3 * 60 * 60_000L
        s.completeTask(task.id)
        clock.millis += 20_000L
        s.tick()
        val coins = s.data.player.coins
        val before = candies()
        val n = s.martBuy(Items.RARE_CANDY, 1_000_000)
        assertTrue(n > 0)
        assertEquals(coins / Shop.COINS_PER_RARE_CANDY, n, "as many as the coins allow")
        assertEquals(before + n, candies())
        assertEquals(coins % Shop.COINS_PER_RARE_CANDY, s.data.player.coins)
        assertEquals(0, s.martBuy(Items.RARE_CANDY, 1), "nothing left to spend")
    }
}
