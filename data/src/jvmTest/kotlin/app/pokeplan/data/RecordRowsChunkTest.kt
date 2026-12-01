package app.pokeplan.data

import kotlin.test.Test
import kotlin.test.assertEquals

/** A row too long for Android's 2 MB cursor window (a LINK `photos` row) is read in slices and comes back whole. */
class RecordRowsChunkTest {
    private fun store(): DataStore = JvmDatabase.open().also { it.live.activate(null, null, 1); it.live.moveLinkToTables(2) }

    @Test
    fun aLongStateRowComesBackWholeFromSlices() {
        val s = store()
        val long = "é☃".repeat(1_000) + "x".repeat(37)
        val rows = RecordRows(s, chunk = 64)
        rows.diffState("link_state", mapOf("photos" to long, "short" to "[]"))
        assertEquals(mapOf("photos" to long, "short" to "[]"), rows.state("link_state"))
    }

    @Test
    fun aLongRecordRowComesBackWholeFromSlices() {
        val s = store()
        val long = "{\"id\":\"p1\",\"data\":\"" + "A".repeat(5_000) + "\"}"
        val rows = RecordRows(s, chunk = 128)
        rows.diffRecords("link_note", listOf(RecordRows.Row("p1", 0, null, long), RecordRows.Row("p2", 1, null, "{}")))
        assertEquals(listOf(long, "{}"), rows.records("link_note").map { it.json })
    }
}
