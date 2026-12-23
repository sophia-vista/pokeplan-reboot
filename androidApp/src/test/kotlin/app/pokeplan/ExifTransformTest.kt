package app.pokeplan

import android.graphics.Bitmap
import android.media.ExifInterface
import app.pokeplan.platform.exifTransform
import app.pokeplan.platform.upright
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

@RunWith(RobolectricTestRunner::class)
class ExifTransformTest {
    private fun moved(orientation: Int): Pair<Int, Int> {
        val point = floatArrayOf(2f, 1f)
        exifTransform(orientation)!!.mapPoints(point)
        return Math.round(point[0]) to Math.round(point[1])
    }

    @Test fun everyOrientationMapsToItsTransform() {
        assertEquals(-2 to 1, moved(ExifInterface.ORIENTATION_FLIP_HORIZONTAL))
        assertEquals(-2 to -1, moved(ExifInterface.ORIENTATION_ROTATE_180))
        assertEquals(2 to -1, moved(ExifInterface.ORIENTATION_FLIP_VERTICAL))
        assertEquals(1 to 2, moved(ExifInterface.ORIENTATION_TRANSPOSE))
        assertEquals(-1 to 2, moved(ExifInterface.ORIENTATION_ROTATE_90))
        assertEquals(-1 to -2, moved(ExifInterface.ORIENTATION_TRANSVERSE))
        assertEquals(1 to -2, moved(ExifInterface.ORIENTATION_ROTATE_270))
    }

    @Test fun uprightAndUnknownPicturesAreLeftAlone() {
        assertNull(exifTransform(ExifInterface.ORIENTATION_NORMAL))
        assertNull(exifTransform(ExifInterface.ORIENTATION_UNDEFINED))
        val bitmap = Bitmap.createBitmap(4, 2, Bitmap.Config.ARGB_8888)
        assertSame(bitmap, upright(bitmap, ExifInterface.ORIENTATION_NORMAL))
    }

    @Test fun aQuarterTurnSwapsTheSides() {
        val turned = upright(Bitmap.createBitmap(4, 2, Bitmap.Config.ARGB_8888), ExifInterface.ORIENTATION_ROTATE_90)
        assertEquals(2 to 4, turned.width to turned.height)
    }
}
