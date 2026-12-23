package app.pokeplan

import app.pokeplan.data.AesGcmCipher
import app.pokeplan.platform.NoteFileBox
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import javax.crypto.spec.SecretKeySpec
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class NoteFileBoxTest {
    @get:Rule val folder = TemporaryFolder()

    private val cipher = AesGcmCipher(SecretKeySpec(ByteArray(32) { it.toByte() }, "AES"), "test")

    @Test
    fun filesAreSealedOnDiskAndSweptOnlyLongAfterTheyLeaveEveryNote() {
        val dir = File(folder.root, "note-files")
        val box = NoteFileBox(AndroidPhotoFiles(dir), cipher)
        box.put("a1", "secret picture".encodeToByteArray())

        assertFalse("secret" in File(dir, "a1").readBytes().decodeToString())
        assertContentEquals("secret picture".encodeToByteArray(), box.bytes("a1"))

        val day = 24 * 60 * 60 * 1000L
        val now = System.currentTimeMillis()
        box.sweep(emptySet(), now)
        box.sweep(emptySet(), now + 30 * day)
        assertNotNull(box.bytes("a1"))
        box.sweep(emptySet(), now + 36 * day)
        assertNull(box.bytes("a1"))
    }
}
