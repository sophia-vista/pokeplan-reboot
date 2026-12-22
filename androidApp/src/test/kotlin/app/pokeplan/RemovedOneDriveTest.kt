package app.pokeplan

import app.pokeplan.platform.deleteOneDriveSignIn
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RemovedOneDriveTest : AndroidTestBase() {
    @Test
    fun theOldSignInIsDeletedAndOtherFilesStay() {
        val tokens = File(files, "onedrive-tokens.bin").apply { writeText("sealed") }
        val other = File(files, "photo.jpg").apply { writeText("picture") }
        deleteOneDriveSignIn(context)
        deleteOneDriveSignIn(context)
        assertFalse(tokens.exists())
        assertTrue(other.exists())
    }
}
