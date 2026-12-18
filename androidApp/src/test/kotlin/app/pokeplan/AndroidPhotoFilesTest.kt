package app.pokeplan

import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** The real LINK photo files on disk (`MODULES/LINK.md` 3.3A): written whole or not at all, and never outside their folder. */
class AndroidPhotoFilesTest {
    private val dir: File = Files.createTempDirectory("photos").toFile().also { it.deleteOnExit() }
    private val photos = AndroidPhotoFiles(File(dir, "link-photos"))

    @Test
    fun aPhotoReadsBackAndAReplacementWins() {
        photos.put("p1", byteArrayOf(1, 2, 3))
        assertContentEquals(byteArrayOf(1, 2, 3), photos.get("p1"))
        assertEquals(3L, photos.size("p1"))
        photos.put("p1", byteArrayOf(9))
        assertContentEquals(byteArrayOf(9), photos.get("p1"))
        photos.delete("p1")
        assertNull(photos.get("p1"))
        assertNull(photos.size("p1"))
    }

    @Test
    fun aWriteThatFailsLeavesTheOldPhotoWhole() {
        photos.put("p1", byteArrayOf(1, 2, 3))
        File(dir, "link-photos/p1.tmp").mkdirs() // the temporary file cannot be created
        assertFailsWith<Exception> { photos.put("p1", byteArrayOf(7, 7)) }
        assertContentEquals(byteArrayOf(1, 2, 3), photos.get("p1"), "the photo is not half replaced")
    }

    @Test
    fun theListLeavesOutUnfinishedFilesAndIdsCannotLeaveTheFolder() {
        photos.put("p1", byteArrayOf(1))
        File(dir, "link-photos/p2.tmp").writeBytes(byteArrayOf(2))
        assertEquals(listOf("p1"), photos.list().map { it.first })
        for (bad in listOf("", ".", "..", "../x", "a/b", "a\\b")) assertFailsWith<IllegalArgumentException>(bad) { photos.put(bad, byteArrayOf(1)) }
        assertNull(photos.get("../link-photos/p1"), "a read outside the folder finds nothing")
    }
}
