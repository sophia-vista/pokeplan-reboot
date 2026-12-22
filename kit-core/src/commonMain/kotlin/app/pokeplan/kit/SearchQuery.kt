package app.pokeplan.kit

class SearchQuery private constructor(val text: String) {
    val isEmpty: Boolean get() = text.isEmpty()

    fun matchesAny(vararg parts: String?): Boolean = text.isNotEmpty() && parts.any { it != null && it.lowercase().contains(text) }

    fun matchesAny(parts: Iterable<String?>): Boolean = text.isNotEmpty() && parts.any { it != null && it.lowercase().contains(text) }

    companion object {
        fun of(raw: String): SearchQuery = SearchQuery(raw.trim().lowercase())
    }
}
