package app.pokeplan.app

import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.base.House
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.app.life.LifeLedger
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.kit.newId
import app.pokeplan.core.reward.baseFill
import app.pokeplan.core.reward.base
import app.pokeplan.app.GameStore.Companion.BASE_LOG_PREFIX
import app.pokeplan.app.GameStore.Companion.BASE_PLOTS_SOURCE
import app.pokeplan.app.GameStore.Companion.KEPT_PAID_KEPT
import app.pokeplan.app.GameStore.Companion.ROCK_DIG_DAYS
import app.pokeplan.app.GameStore.Companion.keptKey

internal fun GameStore.fillBase(recordId: String): List<Reward> {
    if (!data.onboarded || !earns(LifeModule.BASE)) return emptyList()
    val key = keptKey("base:fill:$recordId")
    var paid = emptyList<Reward>()
    update { d ->
        if (key in d.keptPaid) return@update d.also { paid = emptyList() }
        val outcome = RewardEngine.baseFill(d.player)
        paid = outcome.rewards
        log(BASE_LOG_PREFIX + "Quick fill", outcome.rewards, d.copy(player = outcome.state, keptPaid = (d.keptPaid + key).takeLast(KEPT_PAID_KEPT)))
    }
    return paid
}

internal fun GameStore.cookBase(recipeId: String) {
    if (!data.onboarded || !earns(LifeModule.BASE)) return
    val key = keptKey("base:cook:$recipeId:$streakDay")
    if (key in data.keptPaid) return
    update { d -> if (key in d.keptPaid) d else LifeLedger.advance(d.copy(keptPaid = (d.keptPaid + key).takeLast(KEPT_PAID_KEPT)), PokemonMethod.POKEBLOCK, 1, nowMillis, rng) { newId() } }
}

fun GameStore.rockDays(): Int = data.counters[Counters.ROCK_DAYS] ?: 0

internal fun GameStore.restockBase() {
    if (!data.onboarded || !earns(LifeModule.BASE)) return
    val day = streakDay
    val today = day.toEpochDays().toInt()
    if (data.counters[Counters.ROCK_LAST_DAY] == today) return
    update { d ->
        if (d.counters[Counters.ROCK_LAST_DAY] == today) return@update d
        val count = (d.counters[Counters.ROCK_DAYS] ?: 0) + 1
        val next = d.copy(counters = d.counters + (Counters.ROCK_DAYS to count % ROCK_DIG_DAYS) + (Counters.ROCK_LAST_DAY to today))
        if (count < ROCK_DIG_DAYS) return@update next
        val all = Items.fossils.keys.toList()
        val lacked = all.filter { d.player.inventory[it] == 0 && Items.fossils.getValue(it) !in d.player.caught }
        val fossil = lacked.ifEmpty { all }.random(rng)
        log(BASE_LOG_PREFIX + "Rock digging", listOf(Reward.ItemDrop(fossil, 1)), next.copy(player = next.player.copy(inventory = next.player.inventory.add(fossil, 1)), rockFind = RockFind(fossil, day)))
    }
}

internal fun GameStore.noteWritten(nowMillis: Long) {
    val day = LifeLedger.gameDay(nowMillis, zone)
    if (!data.onboarded || !earns(LifeModule.PLAN) || day in data.noteDays) return
    update { if (day in it.noteDays) it else LifeLedger.advance(it.copy(noteDays = it.noteDays + day), PokemonMethod.UNOWN, 1, nowMillis, rng) { newId() } }
}

internal fun GameStore.foundForHeal(method: PokemonMethod) {
    if (!earns(LifeModule.HEAL)) return
    update { LifeLedger.advance(it, method, 1, nowMillis, rng) { newId() } }
}

fun GameStore.linkEggMeter(): Int = data.counters[Counters.LINK_EGG_METER] ?: 0

fun GameStore.setLinkLead(id: String): Boolean {
    val p = pokemon(id)
    if (!p.inParty || p.partyId != PartyIds.LINK) return false
    update { d -> d.copy(player = d.player.copy(linkLeadId = id)) }
    return true
}

fun GameStore.housePoints(): Int = data.counters[Counters.HOUSE_POINTS] ?: 0

internal fun GameStore.firstHouse(points: Int) {
    if (points <= 0 || Counters.HOUSE_POINTS in data.counters) return
    update { d -> if (Counters.HOUSE_POINTS in d.counters) d else d.copy(counters = d.counters + (Counters.HOUSE_POINTS to points)) }
}

fun GameStore.grantHouse(points: Int, houses: List<String>, standing: String?) {
    update { d -> d.copy(counters = d.counters + (Counters.HOUSE_POINTS to points), houses = houses, house = standing) }
}

fun GameStore.chooseHouse(design: String): Boolean {
    if (House.choose(data.houses, housePoints(), design) == null) return false
    return commit { d ->
        val owned = House.choose(d.houses, housePoints(), design)
        if (owned == null) d to false else d.copy(houses = owned, house = design) to true
    }
}

internal fun GameStore.plotBerries(flavor: String, count: Int): Boolean {
    if (!data.onboarded || flavor !in app.pokeplan.base.Plots.FLAVORS || count <= 0) return false
    val berry = Items.berry(flavor)
    update { d ->
        val (bag, overflow) = d.player.inventory.addCapped(berry, count)
        log(BASE_PLOTS_SOURCE, listOf(Reward.ItemDrop(berry, count - overflow)), d.copy(player = d.player.copy(inventory = bag, coins = d.player.coins + overflow)), seen = true)
    }
    return true
}

fun GameStore.homeEggMeter(): Int = data.counters[Counters.HOME_EGG_METER] ?: 0

fun GameStore.setBaseLead(id: String): Boolean {
    val p = pokemon(id)
    if (!p.inParty || p.partyId != PartyIds.BASE) return false
    update { d -> d.copy(player = d.player.copy(baseLeadId = id)) }
    return true
}

fun GameStore.mintEggMeter(): Int = data.counters[Counters.MINT_EGG_METER] ?: 0

fun GameStore.setMintLead(id: String): Boolean {
    val p = pokemon(id)
    if (!p.inParty || p.partyId != PartyIds.MINT) return false
    update { d -> d.copy(player = d.player.copy(mintLeadId = id)) }
    return true
}

fun GameStore.setHealLead(id: String): Boolean {
    val p = pokemon(id)
    if (!p.inParty || p.partyId != PartyIds.HEAL) return false
    update { d -> d.copy(player = d.player.copy(healLeadId = id)) }
    return true
}
