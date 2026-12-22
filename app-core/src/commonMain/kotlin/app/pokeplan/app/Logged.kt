package app.pokeplan.app

import app.pokeplan.core.reward.Reward

data class Logged<T>(val record: T?, val refused: String? = null, val rewards: List<Reward> = emptyList())
