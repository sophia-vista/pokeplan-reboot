package app.pokeplan.ui.media

import androidx.compose.ui.graphics.ImageBitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class ImageFitTest {
    @Test fun `a big picture shrinks to the edge and keeps its shape`() {
        val out = ImageBitmap(4000, 3000).fitted(320)
        assertEquals(320, out.width)
        assertEquals(240, out.height)
    }

    @Test fun `a tall picture is limited by its height`() {
        val out = ImageBitmap(1000, 4000).fitted(400)
        assertEquals(100, out.width)
        assertEquals(400, out.height)
    }

    @Test fun `a small picture is returned as it is`() {
        val small = ImageBitmap(200, 100)
        assertSame(small, small.fitted(320))
    }

    @Test fun `a thin strip never shrinks to nothing`() {
        val out = ImageBitmap(10000, 1).fitted(100)
        assertEquals(100, out.width)
        assertEquals(1, out.height)
    }
}
