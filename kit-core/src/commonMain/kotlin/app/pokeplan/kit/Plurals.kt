package app.pokeplan.kit

/** "1 day" or "3 days": [n] with [word], or with [many] when the plural is not just an added "s" ("1 candy", "2 candies"). */
fun plural(n: Int, word: String, many: String = word + "s"): String = if (n == 1) "1 $word" else "$n $many"
