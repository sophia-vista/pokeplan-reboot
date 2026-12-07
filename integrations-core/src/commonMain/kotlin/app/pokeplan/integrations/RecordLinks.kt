package app.pokeplan.integrations

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/**
 * Two records in two modules that the player tied together (REP-121; INTEGRATIONS_AND_PRIVACY 8.1A). Opaque ids only: nothing of
 * either record is copied here. The pair is stored in [Links.order], so (a, b) and (b, a) are one link and either end can read it.
 */
@Serializable
data class RecordLink(val a: RecordRef, val b: RecordRef) {
    operator fun contains(ref: RecordRef) = ref == a || ref == b

    /** The end that is not [ref]; null when [ref] is neither end. */
    fun other(ref: RecordRef): RecordRef? = when (ref) { a -> b; b -> a; else -> null }
}

/** Pure rules for the link list. Nothing here reads a module's data, pays, or reaches a reminder, widget or WORLD. */
object Links {
    /** At most this many links per record. */
    const val MAX = 12

    private val refOrder = compareBy<RecordRef>({ it.module }, { it.id })

    fun order(x: RecordRef, y: RecordRef): RecordLink = if (refOrder.compare(x, y) <= 0) RecordLink(x, y) else RecordLink(y, x)

    /** Every record linked to [ref], oldest link first. */
    fun of(links: List<RecordLink>, ref: RecordRef): List<RecordRef> = links.mapNotNull { it.other(ref) }

    /** The ids of the records of [module] linked to [ref]. */
    fun idsOf(links: List<RecordLink>, ref: RecordRef, module: String): List<String> = of(links, ref).filter { it.module == module }.map { it.id }

    fun count(links: List<RecordLink>, ref: RecordRef) = links.count { ref in it }

    /** True when [x] and [y] could be linked now: not blank, not the same record, not already linked, and neither end is full. */
    fun canLink(links: List<RecordLink>, x: RecordRef, y: RecordRef): Boolean =
        x != y && x.id.isNotBlank() && y.id.isNotBlank() && x.module.isNotBlank() && y.module.isNotBlank() &&
            order(x, y) !in links && count(links, x) < MAX && count(links, y) < MAX

    /** [links] with [x] and [y] tied together; unchanged when [canLink] says no. */
    fun add(links: List<RecordLink>, x: RecordRef, y: RecordRef): List<RecordLink> = if (canLink(links, x, y)) links + order(x, y) else links

    fun remove(links: List<RecordLink>, x: RecordRef, y: RecordRef): List<RecordLink> = links - order(x, y)

    /** Every link that has [ref] as an end, dropped (used when a record is discarded for good). */
    fun removeAll(links: List<RecordLink>, ref: RecordRef): List<RecordLink> = links.filterNot { ref in it }

    /**
     * Drops the links whose end is gone. [live] says, per module, whether a record still exists; **a module missing from the map
     * cannot be read right now (locked, keyless, still opening) and its links are kept**: a locked store reads as empty, so
     * dropping against it would delete every link into it.
     */
    fun prune(links: List<RecordLink>, live: Map<String, (String) -> Boolean>): List<RecordLink> {
        val kept = links.filter { l -> listOf(l.a, l.b).all { r -> live[r.module]?.invoke(r.id) ?: true } }
        return if (kept.size == links.size) links else kept
    }
}

/** What a link end shows on another module's screen. */
sealed interface RecordLabel {
    /** Its owner read it: [text] is a title or a generic name, [day] its date when it has one. Never an amount or a journal's text. */
    data class Found(val text: String, val day: LocalDate? = null) : RecordLabel

    /** Its module is readable and the record is not in it any more. */
    data object Missing : RecordLabel

    /** Its module is locked, still opening or off: nothing of it is read or shown beyond the generic [name]. */
    data class Unavailable(val name: String) : RecordLabel
}

/** One record a module offers to the pickers and the labels: an id, the label other screens show, and its day if any. */
data class LinkEntry(
    val id: String, val label: String, val day: LocalDate? = null,
    /** Kept but put away (an archived goal, bill or chore): it still exists, so its links stay and read "(archived)", but it is not offered to link to. */
    val archived: Boolean = false,
)

/** What a module hands the link layer: whether it can be read now, and its records. The layer reads nothing else of the module. */
class LinkSource(
    val readable: () -> Boolean,
    val entries: () -> List<LinkEntry>,
    /** Whether a record still exists, when that is wider than [entries] (a phone-calendar event is never in PLAN's own events). Null: it exists if it is listed. */
    val exists: ((String) -> Boolean)? = null,
)

/**
 * The link layer's only view of the modules (REP-121). Built by the app from each module's own store; this class is pure, so the
 * rules that matter (a locked module reads as unavailable and is never pruned against, a missing record is reported, a label is
 * only what the source gave) are tested without any module.
 */
class LinkDirectory(private val sources: Map<String, LinkSource>) {
    fun readable(module: String): Boolean = sources[module]?.readable?.invoke() == true

    fun label(ref: RecordRef): RecordLabel {
        val source = sources[ref.module]
        if (source == null || !source.readable()) return RecordLabel.Unavailable(genericName(ref.module))
        val e = source.entries().firstOrNull { it.id == ref.id } ?: return RecordLabel.Missing
        return RecordLabel.Found(if (e.archived) "${e.label} (archived)" else e.label, e.day)
    }

    /** The records of [module] to pick from, most recent first, matching [query] in the label; empty while it cannot be read. */
    fun candidates(module: String, query: String = "", exclude: Set<String> = emptySet(), limit: Int = 30): List<LinkEntry> {
        val source = sources[module]?.takeIf { it.readable() } ?: return emptyList()
        val q = query.trim()
        return source.entries()
            .filter { !it.archived && it.id !in exclude && (q.isEmpty() || it.label.contains(q, ignoreCase = true)) }
            .sortedWith(compareByDescending<LinkEntry> { it.day }.thenBy { it.label })
            .take(limit)
    }

    /** For [Links.prune]: only the modules that can be read are checked; the rest are left out and so never pruned. */
    fun live(): Map<String, (String) -> Boolean> = sources.filterValues { it.readable() }.mapValues { (_, s) ->
        val ids = s.entries().map { it.id }.toSet()
        val exists = s.exists
        val check: (String) -> Boolean = { id -> id in ids || exists?.invoke(id) == true }
        check
    }

    companion object {
        /** What an unreadable end is called: it names the module, never a record. */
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
