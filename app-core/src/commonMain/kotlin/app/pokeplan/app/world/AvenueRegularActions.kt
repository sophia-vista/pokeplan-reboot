package app.pokeplan.app.world

import app.pokeplan.app.GameStore
import app.pokeplan.world.Avenue
import app.pokeplan.world.ShopPrize
import app.pokeplan.world.award
import app.pokeplan.world.AvenueRegular
import app.pokeplan.world.AvenueServed
import app.pokeplan.world.exclusive
import app.pokeplan.world.fills
import app.pokeplan.world.serve

fun GameStore.avenueServe(regular: AvenueRegular): AvenueServed? {
    val date = today.toEpochDays().toInt()
    return commit { d ->
        val avenue = d.world.avenue
        if (d.world.avenueDay?.let { it.books == null } == true) return@commit d to null
        if (Avenue.fills(avenue, regular) && d.player.inventory.addCapped(Avenue.exclusive(avenue, regular), 1).second > 0) return@commit d to null
        val (after, served) = Avenue.serve(avenue, regular, date)
        val item = served?.item
        val player = if (item == null) d.player else d.player.copy(inventory = d.player.inventory.addCapped(item, 1).first)
        val world = d.world.copy(avenue = after)
        val bonus = item != null && after.card(regular).full == 2
        d.copy(world = if (bonus) world.award(ShopPrize.TRADE) else world, player = player) to served
    }
}
