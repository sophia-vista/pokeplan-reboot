package app.pokeplan.app.link

import app.pokeplan.app.GameStore
import app.pokeplan.app.Place
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.TeamRules
import app.pokeplan.link.DateKind
import app.pokeplan.link.LinkKinds
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import app.pokeplan.app.grantPokemon
import app.pokeplan.app.placeOf
import app.pokeplan.app.sendToPc

class PersonTeamTest {
    private class MovingClock(var day: LocalDate) : app.pokeplan.app.storage.Clock {
        override fun nowMillis(): Long = day.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds() + 43_200_000
    }

    private class Setup(val clock: MovingClock, val game: GameStore, val link: LinkStore) {
        val person = link.addPerson("Ana Reyes").record!!.id
        val free = List(8) { game.grantPokemon(133, "test").also { game.sendToPc(it.id) }.id }
        fun later(days: Int) { clock.day = clock.day.plus(days, DateTimeUnit.DAY) }
        fun experience(id: String): Int = game.data.player.pokemon.first { it.id == id }.let { p -> p.level * 1000 + p.candyProgress * 20 + p.xp }
        fun earned() = game.data.teamGrowth.getValue(person).earned
    }

    private fun setup(): Setup {
        val clock = MovingClock(LocalDate(2026, 3, 2))
        val game = GameStore(MemoryStorage(), clock, TimeZone.UTC, Random(7))
        game.start("Sophia", 25)
        return Setup(clock, game, LinkStore(MemoryStorage(), clock, game, TimeZone.UTC, rng = Random(3)))
    }

    @Test
    fun aTeamHoldsSixAndAPokemonLeavesItsOldPlace() {
        val s = setup()
        s.free.take(6).forEach { assertTrue(s.link.joinTeam(s.person, it)) }
        assertFalse(s.link.joinTeam(s.person, s.free[6]), "six is full")
        assertEquals(Place.Party(PartyIds.person(s.person)), s.game.placeOf(s.free[0]))
        assertEquals(OwnedPokemon.PARTY_SIZE, s.game.data.player.partyOf(PartyIds.person(s.person)).size)
    }

    @Test
    fun aTeamGrowsByTheDayUpToTheWeeklyCapAndNothingIsPaidBackwards() {
        val s = setup()
        s.later(30)
        val id = s.free[0]
        val before = s.experience(id)
        s.link.joinTeam(s.person, id)
        s.link.settleTeams()
        assertEquals(before, s.experience(id), "days before joining pay nothing")
        s.later(3)
        s.link.settleTeams()
        assertEquals(3 * TeamRules.DAILY_XP, s.earned())
        repeat(10) { s.link.addMemory("Walk $it", personIds = listOf(s.person)) }
        assertEquals(TeamRules.WEEKLY_CAP_XP, s.earned())
    }

    @Test
    fun aMilestoneDateAddsItsBonus() {
        val s = setup()
        s.link.joinTeam(s.person, s.free[0])
        val tomorrow = s.clock.day.plus(1, DateTimeUnit.DAY)
        s.link.addDate(DateKind.MILESTONE, "Ten years", tomorrow.monthNumber, tomorrow.dayOfMonth, personId = s.person)
        s.later(1)
        s.link.settleTeams()
        assertEquals(TeamRules.DAILY_XP + TeamRules.MILESTONE_XP, s.earned())
    }

    @Test
    fun removingThePersonSendsTheTeamToThePc() {
        val s = setup()
        s.link.joinTeam(s.person, s.free[0])
        s.link.deletePerson(s.person, keepDates = false, keepFollowUps = false)
        assertEquals(Place.Pc, s.game.placeOf(s.free[0]))
        val other = s.link.addPerson("Ben").record!!.id
        s.link.joinTeam(other, s.free[1])
        s.link.erase(LinkKinds.PEOPLE)
        assertEquals(Place.Pc, s.game.placeOf(s.free[1]))
        assertTrue(s.game.data.teamGrowth.isEmpty())
    }
}
