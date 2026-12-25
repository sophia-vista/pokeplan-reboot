package app.pokeplan.app

import app.pokeplan.core.pokemon.TeamGrowth
import app.pokeplan.core.pokemon.TeamRules
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.life.LifeModule
import kotlinx.datetime.LocalDate

internal fun GameStore.growPeopleTeams(people: Set<String>, earns: Boolean, today: LocalDate, milestones: (String, LocalDate, LocalDate) -> List<LocalDate>) {
    val day = today.toEpochDays().toLong()
    fun grown(d: AppData): Pair<Map<String, TeamGrowth>, Map<String, Int>> {
        var growth = d.teamGrowth
        var gains = emptyMap<String, Int>()
        for (person in people) {
            val partyId = PartyIds.person(person)
            val old = growth[person]
            if (d.player.partyOf(partyId).isEmpty()) continue
            if (old == null || !earns || !earns(LifeModule.LINK)) {
                if (old == null || day > old.day) growth = growth + (person to (old?.let { TeamRules.thisWeek(it.copy(day = day), day) } ?: TeamRules.start(day)))
                continue
            }
            val reached = milestones(person, LocalDate.fromEpochDays(old.day.toInt()), today).map { it.toEpochDays().toLong() }.toSet()
            val (next, points) = TeamRules.settle(old, day, reached)
            if (next != old) growth = growth + (person to next)
            if (points > 0) gains = gains + (partyId to points)
        }
        return growth to gains
    }
    if (grown(data).first != data.teamGrowth) update { d -> grown(d).let { (growth, gains) -> teamsGiven(d, growth, gains) } }
}

internal fun GameStore.rememberWithTeams(people: List<String>, today: LocalDate) {
    if (!earns(LifeModule.LINK)) return
    val day = today.toEpochDays().toLong()
    fun grown(d: AppData): Pair<Map<String, TeamGrowth>, Map<String, Int>> {
        var growth = d.teamGrowth
        var gains = emptyMap<String, Int>()
        for (person in people) {
            val partyId = PartyIds.person(person)
            val old = growth[person] ?: continue
            if (d.player.partyOf(partyId).isEmpty()) continue
            val (next, points) = TeamRules.memory(old, day)
            growth = growth + (person to next)
            if (points > 0) gains = gains + (partyId to points)
        }
        return growth to gains
    }
    if (grown(data).first != data.teamGrowth) update { d -> grown(d).let { (growth, gains) -> teamsGiven(d, growth, gains) } }
}

private fun GameStore.teamsGiven(d: AppData, growth: Map<String, TeamGrowth>, gains: Map<String, Int>): AppData = d.copy(
    teamGrowth = growth,
    player = d.player.copy(pokemon = d.player.pokemon.map { p -> p.partyId?.takeIf { p.inParty }?.let(gains::get)?.let { p.gainXp(it, partnerLevel(p, d)) } ?: p }),
)

internal fun GameStore.joinPersonTeam(personId: String, pokemonId: String, today: LocalDate): Boolean {
    val partyId = PartyIds.person(personId)
    val empty = data.player.partyOf(partyId).isEmpty()
    if (!setInParty(pokemonId, true, partyId)) return false
    if (empty || personId !in data.teamGrowth) {
        val day = today.toEpochDays().toLong()
        update { d ->
            val next = d.teamGrowth[personId]?.let { TeamRules.thisWeek(it.copy(day = day), day) } ?: TeamRules.start(day)
            d.copy(teamGrowth = d.teamGrowth + (personId to next))
        }
    }
    return true
}

internal fun GameStore.dropPeopleTeams(people: Collection<String>) {
    val parties = people.map(PartyIds::person).toSet()
    fun members(d: AppData) = d.player.pokemon.filter { it.inParty && it.partyId in parties }.map { it.id }
    if (members(data).isEmpty() && people.none { it in data.teamGrowth }) return
    update { d -> members(d).fold(d) { acc, id -> Places.vacate(acc, id) }.copy(teamGrowth = d.teamGrowth - people.toSet()) }
}
