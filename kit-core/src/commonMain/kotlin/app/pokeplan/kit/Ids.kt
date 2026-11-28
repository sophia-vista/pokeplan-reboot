package app.pokeplan.kit

import kotlin.random.Random

/** A new record id: the time and a random number in base 36. Every store (GameStore and the module stores) minted its own wrapper of this. */
fun newId(nowMillis: Long, rng: Random): String = "${nowMillis.toString(36)}-${rng.nextInt(Int.MAX_VALUE).toString(36)}"
