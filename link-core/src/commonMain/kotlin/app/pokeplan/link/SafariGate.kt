package app.pokeplan.link

/**
 * A person's Friend Safari opens for visits once their card holds enough of what the player filled in (owner, 2 December 2026:
 * Safari is gated on action, "fill up info", not capped). Counted on the phone from the records themselves; nothing here is a
 * name or a figure, and the reward boundary still gets only the opaque ref.
 */
object SafariGate {
    /** Details a person needs before the Safari opens *(tune)*. */
    const val DETAILS_NEEDED = 3

    /**
     * Counts, once each: a way to reach them (phone, email or address), where they belong (organization or role), a label
     * (category or a tag), an important date, a note, a memory with them.
     */
    fun details(data: LinkData, personId: String): Int {
        val p = data.people.firstOrNull { it.id == personId } ?: return 0
        var n = 0
        if (p.phone.isNotBlank() || p.email.isNotBlank() || p.address.isNotBlank()) n++
        if (p.organization.isNotBlank() || p.role.isNotBlank()) n++
        if (p.category.isNotBlank() || p.tags.isNotEmpty()) n++
        if (data.dates.any { it.personId == personId }) n++
        if (data.notes.any { it.personId == personId && it.text.isNotBlank() }) n++
        if (data.memories.any { personId in it.personIds }) n++
        return n
    }

    fun ready(data: LinkData, personId: String): Boolean = details(data, personId) >= DETAILS_NEEDED

    /** How many more details open the Safari (0 when it is open). */
    fun missing(data: LinkData, personId: String): Int = (DETAILS_NEEDED - details(data, personId)).coerceAtLeast(0)
}
