package app.pokeplan.app

import app.pokeplan.core.reward.Reward

/** The reward log and the ledger notes: what a save keeps about what it paid. Pure `AppData` in, `AppData` out. */
internal object RewardLog {
    const val LOG_SIZE = 50
    const val LEDGER_NOTES_KEPT = 50

    /** Adds one entry to the log, and the origin of each Pokémon that hatched in it. */
    fun add(d: AppData, nowMillis: Long, source: String, rewards: List<Reward>, seen: Boolean = false, origin: Origin? = null, help: String? = null): AppData {
        val joined = rewards.filterIsInstance<Reward.Hatched>()
            .associate { it.pokemon.id to (origin ?: Origin(Origin.How.TASK_EGG, d.settings.region.open)) }
        return d.copy(rewardLog = (d.rewardLog + RewardEntry(nowMillis, source, rewards, seen, help = help)).takeLast(LOG_SIZE), origins = d.origins + joined)
    }

    /** A ledger note of what [after] paid over [before] (coins and items), or [after] unchanged when nothing moved. */
    fun noted(before: AppData, after: AppData, id: String, module: String, ref: String, kind: String, at: Long, extraPoke: Int = 0): AppData {
        val poke = (after.player.coins - before.player.coins + extraPoke).toLong()
        val items = (before.player.inventory.counts.keys + after.player.inventory.counts.keys)
            .associateWith { (after.player.inventory[it] - before.player.inventory[it]).toLong() }.filterValues { it != 0L }
        if (poke == 0L && items.isEmpty()) return after
        return after.copy(ledgerNotes = (after.ledgerNotes + LedgerNote(id, module.uppercase(), ref, kind, at, poke, items)).takeLast(LEDGER_NOTES_KEPT))
    }
}
