package app.pokeplan.link

object SafariGate {
    const val DETAILS_NEEDED = 3

    fun details(data: LinkData, personId: String): Int {
        val p = data.people.firstOrNull { it.id == personId } ?: return 0
        var n = 0
        if (p.phone.isNotBlank() || p.email.isNotBlank() || p.address.isNotBlank()) n++
        if (p.organization.isNotBlank() || p.role.isNotBlank()) n++
        if (p.category.isNotBlank() || p.tags.isNotEmpty()) n++
        if (data.dates.any { it.involves(personId) }) n++
        if (data.notes.any { it.personId == personId && it.text.isNotBlank() }) n++
        if (data.memories.any { personId in it.personIds }) n++
        return n
    }

    fun ready(data: LinkData, personId: String): Boolean = details(data, personId) >= DETAILS_NEEDED

    fun missing(data: LinkData, personId: String): Int = (DETAILS_NEEDED - details(data, personId)).coerceAtLeast(0)
}
