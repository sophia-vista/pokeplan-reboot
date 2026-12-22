package app.pokeplan.link

object MemoryRichness {
    const val NOTE_STORY_MIN = 40

    const val DETAILS_MAX = 5

    const val RICH_FROM = 2
    const val VIVID_FROM = 4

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
