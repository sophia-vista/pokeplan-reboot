package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.HatchOption
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.pokemon.Hatching
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue

class MaisonBotTest {
    private enum class Plan { RENTALS, STRONG, ONE_TYPE, ONE_REGION, NEVER_EVOLVE, WEEKLY_THEME, VARIED }

    private class Run(var bp: Long = 0, var earned: Long = 0, var maxedDay: Int = 0, var diancieDay: Int = 0, val trophyDays: MutableList<Int> = mutableListOf(), var state: MaisonState = MaisonState())

    private val day = 86_400_000L

    private fun roster(seed: Int): List<OwnedPokemon> {
        val random = Random(seed)
        val pool = (1..1025).filter { !Dex.species(it).isSpecial }
        return pool.shuffled(random).take(220).mapIndexed { i, species -> owned("r$i", species) }
    }

    private fun teamFor(plan: Plan, state: MaisonState, line: MaisonLine, roster: List<OwnedPokemon>, now: Long): List<MaisonMon> {
        fun of(pick: (OwnedPokemon) -> Boolean) = MaisonTeams.suggest(state, line, roster.filter(pick))
        return when (plan) {
            Plan.RENTALS -> emptyList()
            Plan.VARIED -> teamFor(listOf(Plan.ONE_TYPE, Plan.ONE_REGION, Plan.STRONG, Plan.NEVER_EVOLVE)[line.ordinal], state, line, roster, now)
            Plan.STRONG -> of { true }
            Plan.WEEKLY_THEME -> MaisonTeams.suggest(state, line, roster, Maison.theme(now))
            Plan.ONE_TYPE -> PokemonType.entries.map { type -> MaisonTeams.suggest(state, line, roster.filter { p -> MaisonTeams.finals(p).any { type in it.types } }, type) }
                .filter { it.size == line.size && MaisonTeams.common(it) != null }.maxByOrNull { team -> team.sumOf { MaisonTeams.total(it.info) } } ?: of { true }
            Plan.ONE_REGION -> (1..9).map { gen -> of { Dex.species(it.speciesId).generation == gen && MaisonTeams.finals(it).all { f -> Dex.species(f.speciesId).generation == gen } } }
                .filter { it.size == line.size }.maxByOrNull { team -> team.sumOf { MaisonTeams.total(it.info) } } ?: of { true }
            Plan.NEVER_EVOLVE -> of { MaisonTeams.neverEvolves(it.speciesId) }
        }
    }

    private fun play(plan: Plan, seed: Int, superOn: Boolean): Run {
        val roster = roster(seed)
        val run = Run()
        var state = Maison.start(seed * 1_000L + 7, day * 400)
        var now = day * 400
        var trophies = 0
        for (turn in 1..200) {
            now += day / 2
            state = Maison.settle(state, now, away = true)
            run.earned += state.away?.bp ?: 0
            state = Maison.collect(state)
            val dayNumber = (turn + 1) / 2
            for (line in MaisonLine.entries) {
                if (!Maison.open(state, line)) continue
                val first = state.team(line).isEmpty()
                val weekly = plan == Plan.WEEKLY_THEME && turn % 14 == 1
                if (first || weekly) state = Maison.setTeam(state, line, teamFor(plan, state, line, roster, now))
                if (superOn && Maison.superOpen(state, line)) state = Maison.setSuper(state, line, state.superBest(line) < Maison.LINE_TROPHY)
            }
            while (true) {
                val next = MaisonUpgrade.entries.mapNotNull { u -> Maison.price(state, u)?.let { u to it } }.minByOrNull { it.second }
                if (next == null || next.second > state.bp) break
                state = Maison.buy(state, next.first)
            }
            if (run.maxedDay == 0 && MaisonUpgrade.entries.all { Maison.price(state, it) == null }) run.maxedDay = dayNumber
            if (Maison.trophies(state) > trophies) {
                repeat(Maison.trophies(state) - trophies) { run.trophyDays += dayNumber }
                trophies = Maison.trophies(state)
            }
            if (run.diancieDay == 0 && Maison.diancieDue(state)) run.diancieDay = dayNumber
        }
        run.state = state
        return run
    }

    private fun owned(id: String, species: Int): OwnedPokemon =
        Hatching.create(id, HatchOption(species, Dex.defaultForm(species).identifier), OwnedPokemon.PARTY_SIZE, 0L, 60, Random(species)).copy(level = 5)

    @Test
    fun aHundredDaysWithEveryKindOfTeam() {
        val earned = mutableMapOf<Plan, Long>()
        for (plan in Plan.entries) {
            val runs = (1..3).map { play(plan, it, superOn = true) }
            earned[plan] = runs.sumOf { it.earned } / runs.size
            println(
                "$plan bp/day=${earned.getValue(plan) / 100} upgradesDay=${runs.map { it.maxedDay }} diancieDay=${runs.map { it.diancieDay }} trophies=${runs.map { Maison.trophies(it.state) }} " +
                    "best=${MaisonLine.entries.map { l -> runs.maxOf { it.state.best(l) } }} super=${MaisonLine.entries.map { l -> runs.maxOf { it.state.superBest(l) } }} " +
                    "style=${MaisonStyle.entries.map { s -> runs.map { it.state.styleBest(s) } }}",
            )
        }
        val styled = listOf(Plan.STRONG, Plan.ONE_TYPE, Plan.ONE_REGION, Plan.NEVER_EVOLVE, Plan.WEEKLY_THEME, Plan.VARIED).map { earned.getValue(it) }
        assertTrue(styled.max() < styled.min() * 14 / 10, "no team style runs away with the points: $earned")
        assertTrue(earned.getValue(Plan.RENTALS) < styled.min(), "your own Pokémon beat rentals: $earned")
    }
}
