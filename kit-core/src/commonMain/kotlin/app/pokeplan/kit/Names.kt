package app.pokeplan.kit

object Names {
    fun tidy(raw: String, max: Int): String = raw.trim().take(max)

    fun isTaken(name: String, existing: Iterable<String>): Boolean = existing.any { it.equals(name, ignoreCase = true) }

    fun addTo(list: List<String>, raw: String, max: Int): List<String> {
        val n = tidy(raw, max)
        return if (n.isEmpty() || isTaken(n, list)) list else list + n
    }

    fun distinct(parts: Iterable<String>, max: Int = Int.MAX_VALUE, limit: Int = Int.MAX_VALUE): List<String> =
        parts.map { tidy(it, max) }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.take(limit)
}
