package app.pokeplan.widgets

import android.graphics.Bitmap
import app.pokeplan.AndroidTestBase
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetGroundTest : AndroidTestBase() {
    private fun lowest(picture: Bitmap): Int = (picture.height - 1 downTo 0).first { y -> (0 until picture.width).any { x -> picture.getPixel(x, y) ushr 24 != 0 } }

    @Test
    fun everyBuddyStandsOnTheSameLine() {
        for ((id, name) in listOf(25 to "Pikachu", 41 to "Zubat, which hovers", 483 to "Dialga", 520 to "Tranquill, in older art", 732 to "Trumbeak, a still")) {
            assertEquals(179, lowest(assertNotNull(WidgetArt.still(context, id, false), name)), name)
        }
    }
}
