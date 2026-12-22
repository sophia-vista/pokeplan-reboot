package app.pokeplan.kit

fun plural(n: Int, word: String, many: String = word + "s"): String = if (n == 1) "1 $word" else "$n $many"
