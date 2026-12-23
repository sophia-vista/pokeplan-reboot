package app.pokeplan.integrations

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class RecordLink(val a: RecordRef, val b: RecordRef) {
    operator fun contains(ref: RecordRef) = ref == a || ref == b

    fun other(ref: RecordRef): RecordRef? = when (ref) { a -> b; b -> a; else -> null }
}

object Links {
    const val MAX = 12

    private val refOrder = compareBy<RecordRef>({ it.module }, { it.id })

    fun order(x: RecordRef, y: RecordRef): RecordLink = if (refOrder.compare(x, y) <= 0) RecordLink(x, y) else RecordLink(y, x)

    fun of(links: List<RecordLink>, ref: RecordRef): List<RecordRef> = links.mapNotNull { it.other(ref) }

    fun idsOf(links: List<RecordLink>, ref: RecordRef, module: String): List<String> = of(links, ref).filter { it.module == module }.map { it.id }

    fun count(links: List<RecordLink>, ref: RecordRef) = links.count { ref in it }

    fun canLink(links: List<RecordLink>, x: RecordRef, y: RecordRef): Boolean =
        x != y && x.id.isNotBlank() && y.id.isNotBlank() && x.module.isNotBlank() && y.module.isNotBlank() &&
            order(x, y) !in links && count(links, x) < MAX && count(links, y) < MAX

    fun add(links: List<RecordLink>, x: RecordRef, y: RecordRef): List<RecordLink> = if (canLink(links, x, y)) links + order(x, y) else links

    fun remove(links: List<RecordLink>, x: RecordRef, y: RecordRef): List<RecordLink> = links - order(x, y)

    fun removeAll(links: List<RecordLink>, ref: RecordRef): List<RecordLink> = links.filterNot { ref in it }

    fun prune(links: List<RecordLink>, live: Map<String, (String) -> Boolean>): List<RecordLink> {
        val kept = links.filter { l -> listOf(l.a, l.b).all { r -> live[r.module]?.invoke(r.id) ?: true } }
        return if (kept.size == links.size) links else kept
    }
}

sealed interface RecordLabel {
    data class Found(val text: String, val day: LocalDate? = null) : RecordLabel

    data object Missing : RecordLabel

    data class Unavailable(val name: String) : RecordLabel
}

data class LinkEntry(
    val id: String, val label: String, val day: LocalDate? = null,
    val archived: Boolean = false,
)

class LinkSource(
    val readable: () -> Boolean,
    val entries: () -> List<LinkEntry>,
    val exists: ((String) -> Boolean)? = null,
)

class LinkDirectory(private val sources: Map<String, LinkSource>) {
    fun readable(module: String): Boolean = sources[module]?.readable?.invoke() == true

    fun label(ref: RecordRef): RecordLabel {
        val source = sources[ref.module]
        if (source == null || !source.readable()) return RecordLabel.Unavailable(genericName(ref.module))
        val e = source.entries().firstOrNull { it.id == ref.id } ?: return RecordLabel.Missing
        return RecordLabel.Found(if (e.archived) "${e.label} (archived)" else e.label, e.day)
    }

    fun candidates(module: String, query: String = "", exclude: Set<String> = emptySet(), limit: Int = 30): List<LinkEntry> {
        val source = sources[module]?.takeIf { it.readable() } ?: return emptyList()
        val q = query.trim()
        return source.entries()
            .filter { !it.archived && it.id !in exclude && (q.isEmpty() || it.label.contains(q, ignoreCase = true)) }
            .sortedWith(compareByDescending<LinkEntry> { it.day }.thenBy { it.label })
            .take(limit)
    }

    fun live(): Map<String, (String) -> Boolean> = sources.filterValues { it.readable() }.mapValues { (_, s) ->
        val ids = s.entries().map { it.id }.toSet()
        val exists = s.exists
        val check: (String) -> Boolean = { id -> id in ids || exists?.invoke(id) == true }
        check
    }

    companion object {
        fun genericName(module: String): String = when (module) {
            RecordRef.MEMORY -> "a LINK memory"
            RecordRef.EVENT -> "a PLAN event"
            RecordRef.GOAL -> "a PLAN goal"
            RecordRef.JOURNAL -> "a CARE entry"
            RecordRef.BILL -> "a MINT record"
            RecordRef.CHORE -> "a BASE chore"
            RecordRef.ACTIVITY -> "a HEAL record"
            else -> "a record"
        }
    }
}
