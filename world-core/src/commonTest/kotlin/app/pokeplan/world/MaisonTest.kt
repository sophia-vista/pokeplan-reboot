package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

class MaisonTest {
    private val hour = 3_600_000L
    private val start = 500 * 86_400_000L
    private val fresh = Maison.start(41, start)

    private fun owned(id: String, species: Int): OwnedPokemon =
        Hatching.create(id, HatchOption(species, Dex.defaultForm(species).identifier), OwnedPokemon.PARTY_SIZE, 0L, 60, Random(species)).copy(level = 5)

    private fun copy(id: String, species: Int): MaisonMon = MaisonTeams.copy(owned(id, species), Dex.defaultForm(species))

    @Test
    fun awayTimeStopsAtEightHours() {
        val eight = Maison.settle(fresh, start + 8 * hour, away = true)
        val month = Maison.settle(fresh, start + 700 * hour, away = true)
        assertEquals(48, eight.fought)
        assertEquals(eight.fought, month.fought)
        assertEquals(eight.away, month.away)
        assertEquals(Maison.AWAY_MILLIS, month.away?.millis)
        assertTrue(month.next > month.at && month.next - month.at <= Maison.ARRIVAL_MILLIS)
    }

    @Test
    fun aClockSetBackEarnsNothingAndTheSameHoursAreNotPaidTwice() {
        val played = Maison.settle(fresh, start + 3 * hour)
        val back = Maison.settle(played, start + hour)
        assertEquals(played, back)
        assertEquals(played, Maison.settle(back, start + 3 * hour))
        assertEquals(fresh, Maison.settle(fresh, start - hour))
        assertTrue(Maison.settle(back, start + 4 * hour).fought > played.fought)
    }

    @Test
    fun aClockFarAheadHoldsTheMaisonForEightHoursAtMost() {
        val ahead = Maison.cheer(Maison.settle(fresh, start + 365 * 24 * hour))
        val back = Maison.settle(ahead, start + hour)
        assertEquals(ahead.fought, back.fought)
        assertEquals(ahead.bp, back.bp)
        assertEquals(start + 9 * hour, back.at)
        assertEquals(back, Maison.settle(back, start + 9 * hour))
        val later = Maison.settle(back, start + 10 * hour)
        assertTrue(later.fought > back.fought)
        assertEquals(Maison.CHEERS, later.cheers)
    }

    @Test
    fun twoReturnsWithoutCollectingAddUp() {
        val once = Maison.settle(fresh, start + 8 * hour, away = true)
        val twice = Maison.settle(once, start + 20 * hour, away = true)
        assertEquals(16 * hour, twice.away?.millis)
        assertEquals(96, twice.away?.challengers)
    }

    @Test
    fun theSameTimeAlwaysPlaysTheSameWay() {
        val once = Maison.settle(fresh, start + 6 * hour)
        var steps = fresh
        for (i in 1..360) steps = Maison.settle(steps, start + i * 60_000L)
        assertEquals(once, steps)
        assertEquals(once, Maison.settle(once, start + 6 * hour))
        val saved = Json.decodeFromString(MaisonState.serializer(), Json.encodeToString(MaisonState.serializer(), once))
        assertEquals(once, saved)
        assertNotEquals(once, Maison.settle(Maison.start(42, start), start + 6 * hour))
    }

    @Test
    fun awayPointsWaitToBeCollected() {
        val away = Maison.settle(fresh, start + 8 * hour, away = true)
        val report = away.away!!
        assertEquals(0, away.bp)
        assertEquals(report.challengers, report.turnedBack + report.broke)
        assertTrue(report.bp >= report.broke * Maison.LOSS_PAY, "a loss still pays")
        val collected = Maison.collect(away)
        assertEquals(report.bp, collected.bp)
        assertNull(collected.away)
        assertEquals(collected, Maison.collect(collected))
        assertEquals(collected.bp, Maison.settle(fresh, start + 8 * hour).bp)
    }

    @Test
    fun aSpeciesLeadsOneLineOnly() {
        val singles = listOf(copy("a", 448), copy("b", 681))
        val set = Maison.setTeam(fresh, MaisonLine.SINGLES, singles)
        assertEquals(singles, set.team(MaisonLine.SINGLES))
        assertEquals(set, Maison.setTeam(set, MaisonLine.DOUBLES, listOf(copy("c", 448))))
        assertEquals(set, Maison.setTeam(set, MaisonLine.DOUBLES, listOf(copy("c", 445), copy("d", 445))))
        assertEquals(set, Maison.setTeam(set, MaisonLine.SINGLES, List(4) { copy("$it", 440 + it) }))
        val all = MaisonLine.entries.flatMap { MaisonTeams.filled(set, it) }
        assertEquals(MaisonLine.entries.sumOf { it.size }, all.size)
        assertEquals(all.size, all.map { it.species }.distinct().size)
        val rentalsFirst = Maison.setTeam(fresh, MaisonLine.ROTATION, listOf(copy("z", Maison.RENTALS.first())))
        val filled = MaisonLine.entries.flatMap { MaisonTeams.filled(rentalsFirst, it) }.map { it.species }
        assertEquals(filled.size, filled.distinct().size)
    }

    @Test
    fun aNewTeamStartsItsRunAgainAndKeepsTheRecord() {
        val run = fresh.copy(streaks = mapOf(MaisonLine.SINGLES to 9), best = mapOf(MaisonLine.SINGLES to 9))
        val changed = Maison.setTeam(run, MaisonLine.SINGLES, listOf(copy("a", 448)))
        assertEquals(0, changed.streak(MaisonLine.SINGLES))
        assertEquals(9, changed.best(MaisonLine.SINGLES))
        val kept = changed.copy(streaks = mapOf(MaisonLine.SINGLES to 3))
        assertEquals(kept, Maison.setTeam(kept, MaisonLine.SINGLES, kept.team(MaisonLine.SINGLES)))
    }

    @Test
    fun linesOpenOnARunAndSuperOnALongOne() {
        assertEquals(listOf(MaisonLine.SINGLES), MaisonLine.entries.filter { Maison.open(fresh, it) })
        val opened = fresh.copy(best = mapOf(MaisonLine.SINGLES to Maison.OPEN_STREAK))
        assertTrue(Maison.open(opened, MaisonLine.DOUBLES))
        assertTrue(!Maison.open(opened, MaisonLine.TRIPLES))
        assertEquals(opened, Maison.setSuper(opened, MaisonLine.SINGLES, true))
        val long = opened.copy(best = mapOf(MaisonLine.SINGLES to Maison.SUPER_STREAK))
        val on = Maison.setSuper(long, MaisonLine.SINGLES, true)
        assertTrue(Maison.running(on, MaisonLine.SINGLES))
        assertTrue(Maison.toughness(on, MaisonLine.SINGLES) > Maison.toughness(long, MaisonLine.SINGLES))
    }

    @Test
    fun finalFormsOfABranchingLineAreAChoice() {
        val eevee = owned("e", 133)
        assertEquals(8, MaisonTeams.finals(eevee).map { it.speciesId }.distinct().size)
        assertEquals(listOf(94), MaisonTeams.finals(owned("g", 92)).map { it.speciesId })
        assertEquals(listOf(448), MaisonTeams.finals(owned("l", 448)).map { it.speciesId })
        assertTrue(!MaisonTeams.eligible(owned("m", 150)))
        assertEquals(5, eevee.level)
        val moves = MaisonMoves.best(Dex.defaultForm(94))
        assertEquals(4, moves.size)
        assertTrue(moves.any { it.type == PokemonType.GHOST })
    }

    @Test
    fun aPickerShowsEachFinalFormOnceStrongestFirst() {
        val copies = MaisonTeams.copies(listOf(owned("a", 92), owned("b", 94), owned("c", 448), owned("m", 150)))
        assertEquals(setOf(94, 448), copies.map { it.first().species }.toSet())
        assertEquals(listOf("a", "b"), copies.first { it.first().species == 94 }.map { it.owned })
        val totals = copies.map { MaisonTeams.total(it.first().info) }
        assertEquals(totals.sortedDescending(), totals)
    }

    @Test
    fun aTeamTakesASpeciesOnceAndAPokemonOnce() {
        val same = listOf(copy("a", 94), copy("b", 94))
        assertEquals("a", MaisonTeams.next(same, emptyList())?.owned)
        assertNull(MaisonTeams.next(same, listOf(copy("z", 94))))
        val eevee = owned("e", 133)
        val forms = MaisonTeams.finals(eevee).map { MaisonTeams.copy(eevee, it) }
        assertNull(MaisonTeams.next(listOf(forms[1]), listOf(forms[0])))
    }

    @Test
    fun aStyleNeedsAWholeTeamOfYourOwn() {
        val ghosts = listOf(copy("a", 94), copy("b", 609), copy("c", 709))
        assertTrue(MaisonStyle.ONE_TYPE in MaisonTeams.styles(MaisonLine.SINGLES, ghosts))
        assertTrue(MaisonTeams.styles(MaisonLine.SINGLES, ghosts.take(2)).isEmpty())
        assertTrue(MaisonTeams.styles(MaisonLine.SINGLES, ghosts.take(2) + MaisonMon(Dex.defaultForm(429).identifier)).isEmpty())
        assertEquals(setOf(MaisonStyle.ONE_REGION), MaisonTeams.styles(MaisonLine.SINGLES, listOf(copy("a", 448), copy("b", 445), copy("c", 468))))
        assertTrue(MaisonStyle.NEVER_EVOLVE in MaisonTeams.styles(MaisonLine.SINGLES, listOf(copy("a", 359), copy("b", 701), copy("c", 479))))
    }

    @Test
    fun themeAndRegularChallengersPayMore() {
        val state = Maison.setTeam(fresh, MaisonLine.SINGLES, listOf(copy("a", 94), copy("b", 609), copy("c", 709)))
        val team = state.team(MaisonLine.SINGLES)
        val ghostWeek = generateSequence(start) { it + 7 * 86_400_000L }.first { Maison.theme(it) == PokemonType.GHOST }
        val dullWeek = generateSequence(start) { it + 7 * 86_400_000L }.first { Maison.theme(it) !in team.flatMap { m -> m.info.types } }
        assertEquals(100 + 30 + Maison.THEME_PERCENT, Maison.percent(state, MaisonLine.SINGLES, team, 0, ghostWeek))
        assertEquals(130, Maison.percent(state, MaisonLine.SINGLES, team, 0, dullWeek))
        val regular = (0..400).filter { Maison.regular(state.seed, it) != null }
        assertTrue(regular.all { it % Maison.REGULAR_EVERY == Maison.REGULAR_EVERY - 1 })
        val countered = regular.first { i -> team.count { MaisonTeams.counters(it, Maison.regular(state.seed, i)!!) } >= 2 }
        assertEquals(130 + Maison.REGULAR_PERCENT, Maison.percent(state, MaisonLine.SINGLES, team, countered, dullWeek))
        val announced = Maison.regular(state.seed, countered)!!
        assertTrue(Maison.challengers(state, MaisonLine.SINGLES, countered).all { announced in it.types })
    }

    @Test
    fun cheersRunOutAndComeBackAndMegaNeedsAFullCharge() {
        var state = fresh
        repeat(Maison.CHEERS) { state = Maison.cheer(state) }
        assertEquals(0, state.cheers)
        assertEquals(Maison.CHEERS, state.fought)
        assertEquals(state, Maison.cheer(state))
        assertEquals(1, Maison.settle(state, start + Maison.CHEER_REFILL).cheers)
        assertEquals(Maison.CHEERS, Maison.settle(state, start + 8 * hour).cheers)
        assertEquals(fresh, Maison.mega(fresh, MaisonLine.SINGLES))
        val armed = Maison.mega(fresh.copy(charge = Maison.CHARGE), MaisonLine.SINGLES)
        assertEquals(MaisonLine.SINGLES, armed.mega)
        assertEquals(0, armed.charge)
        assertNull(Maison.cheer(armed).mega)
        assertNotEquals(null, Maison.mega(copy("a", 448)))
    }

    @Test
    fun upgradesCostPointsAndStopAtTheTop() {
        assertEquals(fresh, Maison.buy(fresh, MaisonUpgrade.CORRIDOR))
        var state = fresh.copy(bp = 1_000_000)
        repeat(10) { state = Maison.buy(state, MaisonUpgrade.CORRIDOR) }
        assertEquals(MaisonUpgrade.CORRIDOR.prices.size, state.level(MaisonUpgrade.CORRIDOR))
        assertEquals(1_000_000 - MaisonUpgrade.CORRIDOR.prices.sum(), state.bp)
        assertEquals(6 * 60_000L, Maison.interval(state))
    }

    @Test
    fun diancieWaitsForTheWholeWall() {
        val full = fresh.copy(
            superBest = MaisonLine.entries.associateWith { Maison.LINE_TROPHY },
            styleBest = MaisonStyle.entries.associateWith { Maison.STYLE_TROPHY },
        )
        assertTrue(Maison.diancieDue(full))
        assertTrue(!Maison.diancieDue(full.copy(diancie = true)))
        assertTrue(!Maison.diancieDue(full.copy(styleBest = emptyMap())))
        assertEquals(Maison.TROPHIES, Maison.trophies(full))
    }
}
