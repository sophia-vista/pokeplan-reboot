package app.pokeplan.ui.gear

import app.pokeplan.app.platform.Picture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PictureMathTest {
    @Test
    fun fitNeverEnlargesAndKeepsTheShape() {
        assertEquals(1000 to 500, PictureMath.fit(1000, 500, 0))
        assertEquals(1000 to 500, PictureMath.fit(1000, 500, 2048))
        assertEquals(1080 to 540, PictureMath.fit(4000, 2000, 1080))
        assertEquals(540 to 1080, PictureMath.fit(2000, 4000, 1080))
        assertEquals(1 to 480, PictureMath.fit(1, 4000, 480))
    }

    @Test
    fun transparencyLiesOverTheBackground() {
        assertEquals(0xFFFFFFFF.toInt(), PictureMath.over(0x00123456, 0xFFFFFF))
        assertEquals(0xFF123456.toInt(), PictureMath.over(0xFF123456.toInt(), 0xFFFFFF))
        val half = PictureMath.over(0x80000000.toInt(), 0xFFFFFF)
        assertTrue((half shr 16 and 255) in 125..130)
        assertTrue(PictureMath.hasTransparency(Picture(1, 1, intArrayOf(0x80FFFFFF.toInt()))))
        assertTrue(!PictureMath.hasTransparency(Picture(1, 1, intArrayOf(0xFFFFFFFF.toInt()))))
    }

    @Test
    fun fitLettersboxesAndCoverCrops() {
        val red = Picture(4, 2, IntArray(8) { 0xFFFF0000.toInt() })
        val fit = PictureMath.compose(red, 4, 4, cover = false, background = 0x0000FF)
        assertEquals(0xFF0000FF.toInt(), fit[0]) // top strip is background
        assertEquals(0xFFFF0000.toInt(), fit[1 * 4 + 1]) // the picture sits in the middle
        assertEquals(0xFF0000FF.toInt(), fit[3 * 4 + 3])
        val cover = PictureMath.compose(red, 4, 4, cover = true, background = 0x0000FF)
        assertTrue(cover.all { it == 0xFFFF0000.toInt() })
    }

    @Test
    fun pingPongDoesNotRepeatTheEnds() {
        assertEquals(listOf(0, 1), PictureMath.pingPong(2))
        assertEquals(listOf(0, 1, 2, 1), PictureMath.pingPong(3))
        assertEquals(listOf(0, 1, 2, 3, 4, 3, 2, 1), PictureMath.pingPong(5))
    }

    @Test
    fun theGifWidthStepsDownToFitTheLimit() {
        assertEquals(720, PictureMath.gifWidthFor(720, 1000, 1000, 60)) // 720 x 720 x 60 = 31 million
        assertEquals(480, PictureMath.gifWidthFor(720, 1000, 2000, 60)) // 720 x 1440 x 60 is too much
        assertEquals(360, PictureMath.gifWidthFor(360, 1000, 1000, 10))
        assertEquals(270, PictureMath.gifHeight(360, 4, 3))
        assertEquals(720, PictureMath.gifHeight(360, 100, 5000)) // never more than twice as tall as wide
        assertNull(PictureMath.gifWidthFor(100, 1000, 1000, 60)) // nothing narrower than the smallest preset
    }

    @Test
    fun sizesReadPlainly() {
        assertEquals("812 B", PictureMath.size(812))
        assertEquals("340 KB", PictureMath.size(340_000))
        assertEquals("1.2 MB", PictureMath.size(1_250_000))
    }

    @Test
    fun videoFramesAreSpacedByTheFrameRateAndStopAtTheEnd() {
        assertEquals(listOf(0L, 200L, 400L, 600L, 800L), PictureMath.videoFrameTimes(0, 1000, 60_000, 5))
        assertEquals(listOf(9000L, 9100L, 9200L, 9300L, 9400L), PictureMath.videoFrameTimes(9000, 3000, 9500, 10)) // the video ends at 9.5 s
        assertEquals(PictureMath.VIDEO_MAX_FRAMES, PictureMath.videoFrameTimes(0, 10_000, 60_000, 15).size) // 150 would be asked for
        assertEquals(emptyList(), PictureMath.videoFrameTimes(5000, 1000, 4000, 10))
    }

    @Test
    fun videoDelayIsWholeHundredths() {
        assertEquals(200, PictureMath.videoDelayMs(5))
        assertEquals(100, PictureMath.videoDelayMs(10))
        assertEquals(70, PictureMath.videoDelayMs(15))
        assertEquals(80, PictureMath.videoDelayMs(12))
        assertEquals("0:07", PictureMath.clock(7_400))
        assertEquals("1:05", PictureMath.clock(65_000))
    }
}
