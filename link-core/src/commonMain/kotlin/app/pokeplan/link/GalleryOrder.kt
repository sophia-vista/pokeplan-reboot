package app.pokeplan.link

/** What the Memories gallery sorts photos by. */
enum class GallerySort(val label: String) {
    MEMORY_DATE("Memory date"),
    DATE_ADDED("Date added");

    companion object {
        /** The sort saved under [name]; anything unknown is the default, memory date. */
        fun from(name: String?): GallerySort = entries.firstOrNull { it.name == name } ?: MEMORY_DATE
    }
}

object GalleryOrder {
    const val MIN_COLUMNS = 2
    const val MAX_COLUMNS = 6
    const val DEFAULT_COLUMNS = 3

    fun columns(saved: Int): Int = if (saved in MIN_COLUMNS..MAX_COLUMNS) saved else DEFAULT_COLUMNS
}

/**
 * The gallery's photos in order. A photo's date is its memory's date; a partial date sorts by the earliest day it could mean
 * (a year alone is 1 January, a year and month the 1st), never guessed further. Photos whose memory has no year, or is gone, come last in
 * either direction. Ties go newest added first, then by id, in both directions.
 */
fun orderPhotos(data: LinkData, sort: GallerySort, descending: Boolean): List<MemoryPhoto> {
    val memories = data.memories.associateBy { it.id }
    fun key(p: MemoryPhoto): Int? = memories[p.memoryId]?.date?.takeIf { it.year != null }?.let { LinkRules.dateKey(it) }
    val ties = compareByDescending<MemoryPhoto> { it.addedMillis }.thenBy { it.id }
    return when (sort) {
        GallerySort.DATE_ADDED -> {
            val main = if (descending) compareByDescending<MemoryPhoto> { it.addedMillis } else compareBy { it.addedMillis }
            data.photos.sortedWith(main.thenBy { it.id })
        }
        GallerySort.MEMORY_DATE -> {
            val (dated, undated) = data.photos.partition { key(it) != null }
            val main = if (descending) compareByDescending<MemoryPhoto> { key(it)!! } else compareBy { key(it)!! }
            dated.sortedWith(main.then(ties)) + undated.sortedWith(ties)
        }
    }
}
