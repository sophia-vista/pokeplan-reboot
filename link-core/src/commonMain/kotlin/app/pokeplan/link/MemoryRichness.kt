package app.pokeplan.link

/** How much a new memory holds, counted from its own fields only (no wording is judged). LINK 9.6. */
object MemoryRichness {
    /** A note this long (characters) counts as a written story, not a label. */
    const val NOTE_STORY_MIN = 40

    /** What a memory can hold beyond a title: a full date, a place, a person, a written note, a photo. */
    const val DETAILS_MAX = 5

    /** From this many details a memory is "rich", and from [VIVID_FROM] "vivid". */
    const val RICH_FROM = 2
    const val VIVID_FROM = 4

    /** Counts the details of [m], given the number of photos it will keep. */
    fun details(m: Memory, photoCount: Int): Int {
        val d = m.date
        var n = 0
        if (d.year != null && d.month != null && d.day != null) n++
        if (m.place.isNotBlank()) n++
        if (m.personIds.isNotEmpty()) n++
        if (m.note.trim().length >= NOTE_STORY_MIN) n++
        if (photoCount > 0) n++
        return n
    }
}
