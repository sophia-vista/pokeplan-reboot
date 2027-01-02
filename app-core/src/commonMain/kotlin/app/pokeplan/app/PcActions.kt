package app.pokeplan.app

import app.pokeplan.core.pokemon.Items
import app.pokeplan.core.pokemon.OwnedPokemon
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.pokemon.Transfer
import app.pokeplan.core.pokemon.TransferQuote
import app.pokeplan.core.pokemon.TransferBlock
import app.pokeplan.core.reward.Reward
import app.pokeplan.app.GameStore.Companion.TRANSFER_SOURCE
import kotlinx.datetime.LocalDate

fun GameStore.transferBlock(id: String): TransferBlock? = blockOf(data, pokemon(id))

private fun blockOf(d: AppData, p: OwnedPokemon): TransferBlock? {
    return Transfer.block(p, p.id == d.player.buddyId || p.id == d.player.planLead?.id || p.id == d.player.careLead?.id || p.id == d.player.healLead?.id || p.id == d.player.mintLead?.id || p.id == d.player.baseLead?.id || p.id == d.player.linkLead?.id, if (p.partyId == PartyIds.PLAN) d.player.party.size else OwnedPokemon.PARTY_SIZE)
}

fun GameStore.canTransfer(id: String): Boolean = data.player.pokemon.any { it.id == id } && transferBlock(id) == null && id !in data.favorites && Places.movable(data, id)

fun GameStore.transferMany(ids: Collection<String>): Int {
    if (ids.none { canTransfer(it) }) return 0
    return commit { start ->
        var d = start
        var sent = 0
        ids.distinct().forEach { id -> transferred(d, id, today)?.let { d = it; sent++ } }
        if (sent > 1) {
            val candies = d.player.inventory[Items.RARE_CANDY] - start.player.inventory[Items.RARE_CANDY]
            val poke = d.player.coins - start.player.coins
            d = log(TRANSFER_SOURCE, listOfNotNull(Reward.ItemDrop(Items.RARE_CANDY, candies).takeIf { candies > 0 }, Reward.Poke(poke).takeIf { poke > 0 }), d, seen = true)
        }
        d to sent
    }
}

private val GAME_ORIGINS = setOf(Origin.How.RESCUE_BASE, Origin.How.DEEP_DIVE, Origin.How.CHALLENGER, Origin.How.SAFARI_EGG)

fun AppData.transferQuote(p: OwnedPokemon): TransferQuote = Transfer.quote(p, origins[p.id]?.how in GAME_ORIGINS)

fun GameStore.rememberPcView(view: PcView) {
    val kept = view.copy(search = "")
    if (data.settings.pcView != kept) update { it.copy(settings = it.settings.copy(pcView = kept)) }
}

fun GameStore.setPcHighlight(highlight: PcHighlight) = update { it.copy(settings = it.settings.copy(pcHighlight = highlight)) }

private fun transferred(before: AppData, id: String, today: LocalDate): AppData? {
    val p = before.player.pokemon.firstOrNull { it.id == id } ?: return null
    if (blockOf(before, p) != null || id in before.favorites || !Places.movable(before, id)) return null
    val quote = before.transferQuote(p)
    val d = Places.vacate(before, id)
    var (bag, overflow) = d.player.inventory.addCapped(Items.RARE_CANDY, quote.rareCandies)
    quote.returnedItem?.let { item -> bag.addCapped(item, 1).let { (b, over) -> bag = b; overflow += over } }
    val candies = bag[Items.RARE_CANDY] - d.player.inventory[Items.RARE_CANDY]
    val poke = quote.coins + overflow
    return d.copy(player = d.player.copy(
        pokemon = d.player.pokemon.filter { it.id != id }, inventory = bag, coins = d.player.coins + poke,
    ), battleBox = d.battleBox - id, origins = d.origins - id, transfers = d.transfers.add(today, before.origins[id], candies, poke))
}

fun GameStore.transfer(id: String): Boolean {
    if (!canTransfer(id)) return false
    return commit { d -> transferred(d, id, today)?.let { it to true } ?: (d to false) }
}
