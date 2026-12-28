package app.pokeplan.app

import app.pokeplan.core.pokemon.Guardians
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.PerkSource
import app.pokeplan.core.pokemon.Perks

internal fun GameStore.pokemon(id: String): OwnedPokemon = data.player.pokemon.first { it.id == id }

internal fun GameStore.replace(p: OwnedPokemon) =
    update { d -> d.copy(player = d.player.copy(pokemon = d.player.pokemon.map { if (it.id == p.id) p else it })) }

fun GameStore.placeOf(id: String): Place = Places.of(data, id)

internal fun GameStore.moveTo(id: String, allowed: (AppData) -> Boolean = { true }, then: (AppData) -> AppData): Boolean {
    fun open(d: AppData) = Places.movable(d, id) && allowed(d)
    if (!open(data)) return false
    return commit { d ->
        if (!open(d)) d to false
        else then(Places.vacate(d, id)).let { r -> r.copy(player = Places.leads(r.player)) } to true
    }
}

fun GameStore.setBuddy(id: String): Boolean = moveTo(id) { d -> d.copy(player = d.player.copy(buddyId = id)) }

fun GameStore.rename(id: String, nickname: String) = update { d -> d.copy(player = d.player.copy(pokemon = d.player.pokemon.map { if (it.id == id) it.withNickname(nickname) else it })) }

fun GameStore.setInParty(id: String, inParty: Boolean, partyId: String = PartyIds.PLAN): Boolean {
    val p = pokemon(id)
    fun fits(d: AppData): Boolean {
        val member = d.player.pokemon.firstOrNull { it.id == id } ?: return false
        val staying = inParty && member.inParty && member.partyId == partyId
        if (inParty && !staying && d.player.partyOf(partyId).size >= OwnedPokemon.PARTY_SIZE) return false
        val leavingPlan = member.inParty && member.partyId == PartyIds.PLAN && !(inParty && partyId == PartyIds.PLAN)
        return !(leavingPlan && d.player.party.size <= 1)
    }
    if (!fits(data)) return false
    if (!inParty) return p.inParty && moveTo(id, ::fits) { it }
    return moveTo(id, ::fits) { d -> d.copy(player = d.player.copy(pokemon = d.player.pokemon.map { if (it.id == id) it.copy(inParty = true, partyId = partyId) else it })) }
}

fun GameStore.sendToPc(id: String): Boolean = when (val place = Places.of(data, id)) {
    Place.Pc, Place.Buddy -> false
    is Place.Party -> setInParty(id, false)
    else -> moveTo(id) { it }
}

fun GameStore.setPlanLead(id: String): Boolean {
    val p = pokemon(id)
    if (!p.inParty || p.partyId != PartyIds.PLAN) return false
    update { d -> d.copy(player = d.player.copy(planLeadId = id)) }
    return true
}

fun GameStore.setCareLead(id: String): Boolean {
    val p = pokemon(id)
    if (!p.inParty || p.partyId != PartyIds.CARE) return false
    update { d -> d.copy(player = d.player.copy(careLeadId = id)) }
    return true
}

val GameStore.guardianCandidates: List<OwnedPokemon> get() = data.player.pokemon.filter(Guardians::canBe)

fun GameStore.guardianOf(module: String): OwnedPokemon? = data.player.guardianOf(module)

fun GameStore.slotGuardian(id: String, module: String): Boolean {
    val p = pokemon(id)
    if (!Guardians.canBe(p) || module !in Guardians.MODULES) return false
    return moveTo(id) { d -> d.copy(player = d.player.copy(moduleGuardians = d.player.moduleGuardians - module + (module to id))) }
}

fun GameStore.unslotGuardian(module: String) = update { d -> d.copy(player = d.player.copy(moduleGuardians = d.player.moduleGuardians - module)) }

val GameStore.perkSources: List<PerkSource> get() = data.player.let { Perks.sources(it.planLead, it.party, listOfNotNull(it.guardianOf(PartyIds.PLAN)), it.buddy) }

val GameStore.careBuddy: OwnedPokemon? get() = data.player.careLead

fun GameStore.toggleBattleBox(id: String) = update { d ->
    when {
        id in d.battleBox -> d.copy(battleBox = d.battleBox - id)
        d.player.pokemon.any { it.id == id } -> d.copy(battleBox = d.battleBox + id)
        else -> d
    }
}

fun GameStore.isFavorite(id: String): Boolean = id in data.favorites

fun GameStore.toggleFavorite(id: String) = update { d -> d.copy(favorites = if (id in d.favorites) d.favorites - id else d.favorites + id) }
