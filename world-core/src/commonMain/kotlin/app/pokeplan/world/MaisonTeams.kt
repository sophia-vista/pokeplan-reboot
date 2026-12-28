package app.pokeplan.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.core.dex.FormInfo
import app.pokeplan.core.dex.MoveCategory
import app.pokeplan.core.dex.MoveInfo
import app.pokeplan.core.dex.PokemonType
import app.pokeplan.core.dex.TypeChart
import app.pokeplan.core.pokemon.EvolutionRules
import app.pokeplan.core.pokemon.OwnedPokemon
import kotlinx.serialization.Serializable

@Serializable
data class MaisonMon(val form: String, val shiny: Boolean = false, val owned: String = "") {
    val info: FormInfo get() = Dex.form(form) ?: Dex.defaultForm(Maison.RENTALS.first())
    val species: Int get() = info.speciesId
    val rental: Boolean get() = owned.isEmpty()
}

object MaisonMoves {
    const val MOST = 4
    private const val LEAST_POWER = 40
    private const val MOST_POWER = 100
    private const val LEAST_ACCURACY = 85
    private const val TACKLE = "tackle"

    private val skipped = setOf(
        "self-destruct", "explosion", "dream-eater", "focus-punch", "future-sight", "last-resort", "snore", "belch", "hyper-beam", "giga-impact",
        "solar-beam", "solar-blade", "skull-bash", "sky-attack", "sky-drop", "meteor-beam", "electro-shot", "blast-burn", "frenzy-plant",
        "hydro-cannon", "rock-wrecker", "roar-of-time", "prismatic-laser", "eternabeam", "synchronoise", "fling", "natural-gift", "spit-up",
        "fake-out", "first-impression", "burn-up", "double-shock", "steel-beam", "mind-blown", "misty-explosion",
    )

    private val cache = mutableMapOf<String, List<MoveInfo>>()

    fun best(form: FormInfo): List<MoveInfo> = cache.getOrPut(form.identifier) {
        val physical = form.stats.attack >= form.stats.spAttack
        val usable = Dex.learnset(form).all.mapNotNull { Dex.move(it) }.filter {
            it.category != MoveCategory.STATUS && (it.power ?: 0) in LEAST_POWER..MOST_POWER && (it.accuracy ?: 100) >= LEAST_ACCURACY && it.identifier !in skipped
        }
        fun worth(move: MoveInfo): Double = (move.power ?: 0) * (if (move.type in form.types) 1.5 else 1.0) *
            (if (move.category == MoveCategory.PHYSICAL) form.stats.attack else form.stats.spAttack) * (if ((move.category == MoveCategory.PHYSICAL) == physical) 1.0 else 0.8)
        val ranked = usable.sortedWith(compareByDescending<MoveInfo> { worth(it) }.thenBy { it.id })
        val varied = ranked.distinctBy { it.type }.take(MOST)
        (varied + ranked.filter { it !in varied }).take(MOST).ifEmpty { listOfNotNull(Dex.move(TACKLE)) }
    }
}

object MaisonTeams {
    fun eligible(p: OwnedPokemon): Boolean = !Dex.species(p.speciesId).isSpecial

    fun finals(p: OwnedPokemon): List<FormInfo> = EvolutionRules.finals(Dex.form(p.formIdentifier) ?: Dex.defaultForm(p.speciesId)).filter { !Dex.species(it.speciesId).isSpecial }

    fun copy(p: OwnedPokemon, form: FormInfo): MaisonMon = MaisonMon(form.identifier, p.isShiny, p.id)

    fun copies(roster: List<OwnedPokemon>): List<List<MaisonMon>> =
        roster.filter(::eligible).flatMap { p -> finals(p).map { copy(p, it) } }.groupBy { it.form to it.shiny }.values.sortedByDescending { total(it.first().info) }

    fun next(same: List<MaisonMon>, draft: List<MaisonMon>): MaisonMon? =
        same.firstOrNull { one -> draft.none { it.species == one.species || it.owned == one.owned } }

    fun total(form: FormInfo): Int = form.stats.run { hp + attack + defense + spAttack + spDefense + speed }

    fun species(state: MaisonState, except: MaisonLine? = null): Set<Int> =
        state.teams.filterKeys { it != except }.values.flatten().map { it.species }.toSet()

    fun filled(state: MaisonState, line: MaisonLine): List<MaisonMon> {
        val used = species(state).toMutableSet()
        var out = emptyList<MaisonMon>()
        for (at in MaisonLine.entries) {
            val own = state.team(at)
            val rest = Maison.RENTALS.asSequence().filter { it !in used }.take(at.size - own.size).toList()
            used += rest
            if (at == line) out = own + rest.map { MaisonMon(Dex.defaultForm(it).identifier) }
        }
        return out
    }

    fun styles(line: MaisonLine, team: List<MaisonMon>): Set<MaisonStyle> {
        if (team.size < line.size || team.any { it.rental }) return emptySet()
        return MaisonStyle.entries.filter { meets(it, team) }.toSet()
    }

    private fun meets(style: MaisonStyle, team: List<MaisonMon>): Boolean = when (style) {
        MaisonStyle.ONE_TYPE -> common(team) != null
        MaisonStyle.ONE_REGION -> team.map { Dex.species(it.species).generation }.distinct().size == 1
        MaisonStyle.NEVER_EVOLVE -> team.all { neverEvolves(it.species) }
    }

    fun common(team: List<MaisonMon>): PokemonType? = team.firstOrNull()?.info?.types?.firstOrNull { type -> team.all { type in it.info.types } }

    fun neverEvolves(species: Int): Boolean = Dex.species(species).evolvesFrom == null && Dex.evolutionsFrom(species).isEmpty()

    fun themeMatches(team: List<MaisonMon>, theme: PokemonType): Int = team.count { theme in it.info.types }

    fun counters(mon: MaisonMon, type: PokemonType): Boolean = MaisonMoves.best(mon.info).any { TypeChart.multiplier(it.type, listOf(type)) > 1.0 }

    fun suggest(state: MaisonState, line: MaisonLine, roster: List<OwnedPokemon>, theme: PokemonType? = null): List<MaisonMon> {
        val used = species(state, line).toMutableSet()
        val pool = roster.filter(::eligible).flatMap { p -> finals(p).map { p to it } }
        val team = mutableListOf<Pair<OwnedPokemon, FormInfo>>()
        while (team.size < line.size) {
            val next = pool.filter { (p, f) -> f.speciesId !in used && team.none { it.first.id == p.id } }.maxByOrNull { (_, f) ->
                total(f) + (if (theme != null && theme in f.types) THEME_WEIGHT else 0) - SAME_TYPE_COST * team.sumOf { (_, other) -> f.types.count { it in other.types } }
            } ?: break
            used += next.second.speciesId
            team += next
        }
        return team.map { (p, f) -> copy(p, f) }
    }

    private const val THEME_WEIGHT = 60
    private const val SAME_TYPE_COST = 40
}
