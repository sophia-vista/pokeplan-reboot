package app.pokeplan.app.ai

object AiNames {
    enum class Mode { NONE, MASKED, FULL }

    class Listing(val lines: List<String>, val leftOut: Int)

    private val KINDS = listOf("account" to "Accounts", "category" to "Categories", "list" to "Lists", "person" to "People")

    fun mask(name: String, shown: Int = 1): String = name.trim().split(Regex("\\s+")).joinToString(" ") { word ->
        if (word.length <= shown + 1) word.take(shown.coerceAtMost(1)) + "***" else word.take(shown) + "***" + word.last()
    }

    fun match(choices: List<Pair<String, String>>, raw: String): String? {
        choices.firstOrNull { it.first == raw }?.let { return it.first }
        choices.filter { it.second.equals(raw, ignoreCase = true) }.singleOrNull()?.let { return it.first }
        if ("***" !in raw) return null
        return (1..2).firstNotNullOfOrNull { shown -> choices.filter { mask(it.second, shown).equals(raw, ignoreCase = true) }.singleOrNull()?.first }
    }

    fun listing(targets: List<AiTarget>, mode: Mode): Listing {
        if (mode == Mode.NONE) return Listing(emptyList(), 0)
        var leftOut = 0
        val lines = KINDS.mapNotNull { (key, heading) ->
            val names = targets.flatMap { t -> t.fields.filter { it.key == key }.flatMap { it.choices() } }.map { it.second }.distinctBy { it.lowercase() }
            val shown = if (mode == Mode.FULL) names else {
                val once = names.groupingBy { mask(it).lowercase() }.eachCount()
                val twice = names.groupingBy { mask(it, 2).lowercase() }.eachCount()
                names.mapNotNull { name ->
                    when {
                        once.getValue(mask(name).lowercase()) == 1 -> mask(name)
                        twice.getValue(mask(name, 2).lowercase()) == 1 -> mask(name, 2)
                        else -> null
                    }
                }.also { leftOut += names.size - it.size }
            }
            if (shown.isEmpty()) null else "$heading: ${shown.joinToString(", ")}"
        }
        return Listing(lines, leftOut)
    }
}
