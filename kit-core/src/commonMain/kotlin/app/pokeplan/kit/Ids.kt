package app.pokeplan.kit

import kotlin.random.Random

fun newId(nowMillis: Long, rng: Random): String = "${nowMillis.toString(36)}-${rng.nextInt(Int.MAX_VALUE).toString(36)}"
