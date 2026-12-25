package app.pokeplan.app.heal

import app.pokeplan.app.GameStore
import app.pokeplan.app.World
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.core.reward.HealEvent
import app.pokeplan.core.reward.HealKind
import app.pokeplan.heal.DoseStatus
import app.pokeplan.heal.HealthNote
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import app.pokeplan.app.encounters
import app.pokeplan.app.methodProgress

class HealMethodsTest {
    private val utc = TimeZone.UTC
    private val clock = FakeClock(LocalDateTime(2026, 11, 14, 21, 0).toInstant(utc).toEpochMilliseconds())
    private val game = GameStore(MemoryStorage(), clock, utc, Random(7)).also { it.start("Sophia", 25) }
    private val heal = HealStore(MemoryStorage(), clock, game as World, utc, rng = Random(3))
    private fun progress(m: PokemonMethod) = game.methodProgress(m)
    private fun waiting(m: PokemonMethod) = game.encounters(LifeModule.HEAL).count { it.method == m }

    @Test fun aSecondDrinkOfTheDayAndAnUndoneOneCastNoSecondLine() {
        val before = heal.data
        heal.logDrink(250)
        heal.logDrink(250)
        assertEquals(2, progress(PokemonMethod.FISHING_ROD))
        heal.restore(before)
        heal.logDrink(250)
        assertEquals(2, progress(PokemonMethod.FISHING_ROD))
    }

    @Test fun threeNightsBringOnePokemonAndTheSameNightCountsOnce() {
        val day = 86_400_000L
        val woke = clock.millis - 14 * 3_600_000L
        heal.logSleep(woke - 8 * 3_600_000L, woke)
        heal.logSleep(woke - 3_600_000L, woke)
        assertEquals(2, progress(PokemonMethod.POKEMON_SLEEP))
        for (ago in 1..2) heal.logSleep(woke - ago * day - 8 * 3_600_000L, woke - ago * day)
        assertEquals(1, progress(PokemonMethod.POKEMON_SLEEP))
        assertEquals(2, waiting(PokemonMethod.POKEMON_SLEEP))
        heal.logSleep(woke - 20 * day - 8 * 3_600_000L, woke - 20 * day)
        assertEquals(1, progress(PokemonMethod.POKEMON_SLEEP))
        assertEquals(2, waiting(PokemonMethod.POKEMON_SLEEP))
    }

    @Test fun fiveRecordsADayBringTheNursesEggWhicheverWayADoseWent() {
        val m = heal.addMedication("Vitamin", times = listOf(LocalTime(8, 0), LocalTime(20, 0))).record!!
        heal.logDose(m.id, heal.today, LocalTime(8, 0), DoseStatus.TAKEN)
        heal.logDose(m.id, heal.today, LocalTime(20, 0), DoseStatus.SKIPPED)
        assertEquals(2, progress(PokemonMethod.POKEMON_CENTER))
        assertEquals(1, waiting(PokemonMethod.POKEMON_CENTER))
        repeat(6) { heal.saveHealthNote(HealthNote("", heal.today, "note $it")) }
        assertEquals(2, waiting(PokemonMethod.POKEMON_CENTER))
        assertEquals(2, progress(PokemonMethod.POKEMON_CENTER))
    }

    @Test fun everyTwoThousandStepsMovesTheSafariWalk() {
        repeat(3) { game.heal(HealEvent("steps-$it", HealKind.STEPS, clock.millis, "s")) }
        assertEquals(7, progress(PokemonMethod.SAFARI_ZONE))
        assertEquals(0, progress(PokemonMethod.POKE_RADAR))
        assertEquals(0, waiting(PokemonMethod.SAFARI_ZONE))
        game.heal(HealEvent("steps-3", HealKind.STEPS, clock.millis, "s"))
        assertEquals(0, progress(PokemonMethod.SAFARI_ZONE))
        assertEquals(1, waiting(PokemonMethod.SAFARI_ZONE))
    }

    @Test fun nothingCountsWithRewardsOff() {
        heal.setFieldResearch(false)
        heal.logDrink(250)
        assertEquals(0, progress(PokemonMethod.FISHING_ROD))
    }
}
