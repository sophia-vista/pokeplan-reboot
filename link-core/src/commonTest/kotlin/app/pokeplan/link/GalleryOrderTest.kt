package app.pokeplan.link

import kotlin.test.Test
import kotlin.test.assertEquals

class GalleryOrderTest {
    private fun mem(id: String, y: Int? = null, m: Int? = null, d: Int? = null) = Memory(id, id, date = PartialDate(y, m, d))
    private fun ph(id: String, mem: String, added: Long = 0) = MemoryPhoto(id, mem, data = "", addedMillis = added)

    private val data = LinkData(
        memories = listOf(mem("old", 2019, 5, 3), mem("yearOnly", 2020), mem("new", 2020, 2, 1), mem("none")),
        photos = listOf(ph("a", "old"), ph("b", "yearOnly"), ph("c", "new"), ph("d", "none"), ph("e", "gone"), ph("f", "new", 5)),
    )

    private fun ids(sort: GallerySort, desc: Boolean) = orderPhotos(data, sort, desc).map { it.id }

    @Test fun memoryDateNewestFirstWithUndatedLast() {
        // 2020-02-01 (f added later, then c), then year-only 2020-01-01, then 2019; undated by added desc then id.
        assertEquals(listOf("f", "c", "b", "a", "d", "e"), ids(GallerySort.MEMORY_DATE, true))
    }

    @Test fun memoryDateOldestFirstStillUndatedLast() {
        assertEquals(listOf("a", "b", "f", "c", "d", "e"), ids(GallerySort.MEMORY_DATE, false))
    }

    @Test fun dateAddedBothWays() {
        assertEquals(listOf("f", "a", "b", "c", "d", "e"), ids(GallerySort.DATE_ADDED, true))
        assertEquals(listOf("a", "b", "c", "d", "e", "f"), ids(GallerySort.DATE_ADDED, false))
    }

    @Test fun unknownSavedValuesFallBack() {
        assertEquals(GallerySort.MEMORY_DATE, GallerySort.from("nonsense"))
        assertEquals(3, GalleryOrder.columns(99))
        assertEquals(4, GalleryOrder.columns(4))
    }
}
