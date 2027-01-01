package app.pokeplan.app.special

import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.app.Origin
import app.pokeplan.app.grantIn
import app.pokeplan.core.dex.Dex
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.special.SpecialMeetings
import app.pokeplan.core.special.SpecialWay
import app.pokeplan.core.special.SpecialWays
import app.pokeplan.world.story.MythicalChapters

const val SPECIAL_SOURCE = "Special Pokémon"

private const val DAY_MILLIS = 24L * 60 * 60 * 1000

data class SpecialResult(val speciesId: Int, val shiny: Boolean, val joined: OwnedPokemon?)

internal fun GameStore.meetSpecial(d: AppData, speciesId: Int, form: String? = null, source: String = SPECIAL_SOURCE, chance: (Int) -> Double = SpecialMeetings::shinyChance): Pair<AppData, SpecialResult> {
    val identifier = form ?: Dex.defaultForm(speciesId).identifier
    val shiny = rng.nextDouble() < chance(d.player.metSinceShiny[speciesId] ?: 0)
    if (SpecialMeetings.joins(d.player.pokemon, speciesId, identifier, shiny)) {
        val (next, p) = grantIn(d, speciesId, source, Origin.How.SPECIAL, identifier, shiny)
        return next to SpecialResult(speciesId, shiny, p)
    }
    val player = d.player.copy(
        caught = d.player.caught + speciesId,
        met = d.player.met + (speciesId to (d.player.met[speciesId] ?: 0) + 1),
        metSinceShiny = d.player.metSinceShiny + (speciesId to (d.player.metSinceShiny[speciesId] ?: 0) + 1),
    )
    return d.copy(player = player) to SpecialResult(speciesId, shiny, null)
}

fun GameStore.meetWaiting(meetingId: String, speciesId: Int): SpecialResult? {
    fun open(d: AppData) = d.special.waiting.firstOrNull { it.id == meetingId && speciesId in it.speciesIds }
    if (open(data) == null) return null
    return commit { d ->
        if (open(d) == null) return@commit d to null
        val (met, result) = meetSpecial(d.copy(special = d.special.copy(waiting = d.special.waiting.filterNot { it.id == meetingId })), speciesId)
        SpecialFinds.sets(met) to result
    }
}

fun GameStore.useKeyItem(speciesId: Int): SpecialResult? {
    if (speciesId !in data.special.keys) return null
    return commit { d ->
        if (speciesId !in d.special.keys) return@commit d to null
        val (met, result) = meetSpecial(d.copy(special = d.special.copy(keys = d.special.keys - speciesId)), speciesId)
        SpecialFinds.sets(met) to result
    }
}

fun GameStore.pickRuin(id: String) = update { d ->
    if (SpecialWays.ruins.none { it.id == id } || d.special.ruin == id) d else d.copy(special = d.special.copy(ruin = id))
}

fun GameStore.settleSpecial() {
    if (!SpecialFinds.unlocked(data)) return
    fun settled(d: AppData) = SpecialFinds.sets(if (SpecialFinds.modules(d).isEmpty()) d else SpecialFinds.settledRoamer(d, rng))
    if (settled(data) !== data) update { settled(it) }
}

fun GameStore.onThisDayOpened() {
    if (!earns(LifeModule.LINK) || !SpecialFinds.unlocked(data) || data.special.pastDay == epochDay) return
    update { d ->
        if (d.special.pastDay == epochDay) d
        else SpecialFinds.points(d.copy(special = d.special.copy(pastDay = epochDay)), SpecialFinds.PAST, 1, rng)
    }
}

private fun GameStore.invitationsIn(d: AppData): List<Int> {
    if (nowMillis - d.world.invitationAt < SpecialWays.INVITATION_DAYS * DAY_MILLIS) return emptyList()
    return MythicalChapters.recruits.filter { it.joinFlag in d.world.storyFlags && it.speciesId in SpecialWays.invitations }.map { it.speciesId }
}

fun GameStore.invitationChoices(): List<Int> = invitationsIn(data)

fun GameStore.visitInvitation(speciesId: Int): SpecialResult? {
    if (speciesId !in invitationChoices()) return null
    return commit { d ->
        if (speciesId !in invitationsIn(d)) d to null
        else meetSpecial(d.copy(world = d.world.copy(invitationAt = nowMillis)), speciesId)
    }
}
