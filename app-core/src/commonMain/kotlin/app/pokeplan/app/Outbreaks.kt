package app.pokeplan.app

import app.pokeplan.app.life.ModuleLoops
import app.pokeplan.app.special.SpecialFinds
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.reward.OutbreakTier
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.core.reward.outbreakFound
import app.pokeplan.kit.newId

private const val OUTBREAK_PAID_KEPT = 500

internal fun GameStore.withOutbreak(d: AppData, module: LifeModule, tier: OutbreakTier, key: String): AppData {
    if (key in d.outbreakPaid) return d
    val paid = d.copy(outbreakPaid = (d.outbreakPaid + key).takeLast(OUTBREAK_PAID_KEPT))
    if (d.outbreaks.count { it.module == module } >= RewardEngine.MAX_PENDING_OUTBREAKS) return paid
    val found = RewardEngine.outbreakFound(d.player, module, tier, newId(), nowMillis, rng)
    val outbreak = found.outbreak ?: return paid
    return SpecialFinds.found(paid.copy(player = found.state, outbreaks = paid.outbreaks + outbreak), module, 1, rng)
}

internal fun outbreakSource(module: LifeModule?): String = (module?.let { ModuleLoops.of(it).logPrefix }.orEmpty()) + "Outbreak"

internal fun GameStore.openHealOutbreak(kind: String) {
    if (!earns(LifeModule.HEAL)) return
    val key = "heal:goal:$kind:${weekStart.toEpochDays()}"
    if (key in data.outbreakPaid) return
    update { withOutbreak(it, LifeModule.HEAL, OutbreakTier.GREAT, key) }
}
