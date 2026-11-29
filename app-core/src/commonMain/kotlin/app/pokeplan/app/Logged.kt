package app.pokeplan.app

import app.pokeplan.core.reward.Reward

/** What a store's "log a record" call returns: the saved record, or why it was refused, plus what it paid. */
data class Logged<T>(val record: T?, val refused: String? = null, val rewards: List<Reward> = emptyList())
