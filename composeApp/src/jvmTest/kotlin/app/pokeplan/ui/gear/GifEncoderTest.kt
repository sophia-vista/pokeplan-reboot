package app.pokeplan.ui.gear

import app.pokeplan.app.platform.Picture
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import javax.imageio.ImageReader
import javax.imageio.stream.MemoryCacheImageInputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GifEncoderTest {
    private fun reader(bytes: ByteArray): ImageReader {
        val r = ImageIO.getImageReadersByFormatName("gif").next()
        r.input = MemoryCacheImageInputStream(ByteArrayInputStream(bytes))
        return r
    }

    private fun solid(w: Int, h: Int, rgb: Int) = IntArray(w * h) { rgb }

    private fun gradient(w: Int, h: Int) = IntArray(w * h) { i ->
        val x = i % w; val y = i / w
        ((x * 255 / (w - 1)) shl 16) or ((y * 255 / (h - 1)) shl 8) or ((x + y) * 255 / (w + h - 2))
    }

    private fun near(expected: Int, actual: Int, tolerance: Int): Boolean =
        (0..2).all { s -> kotlin.math.abs((expected shr (16 - s * 8) and 255) - (actual shr (16 - s * 8) and 255)) <= tolerance }

    @Test
    fun aSolidFrameReadsBackAsTheSameColour() {
        val f = GifEncoder.frame(solid(16, 8, 0xE04020), 16, 8, dither = false)
        val gif = GifEncoder.assemble(16, 8, listOf(f), listOf(0), listOf(100), plays = 0)
        val r = reader(gif)
        assertEquals(1, r.getNumImages(true))
        val img = r.read(0)
        assertEquals(16, img.width); assertEquals(8, img.height)
        assertTrue(near(0xE04020, img.getRGB(5, 3) and 0xFFFFFF, 8))
    }

    @Test
    fun aPhotoLikeFrameKeepsItsColoursWithAndWithoutDithering() {
        val src = gradient(64, 48)
        for (dither in listOf(false, true)) {
            val f = GifEncoder.frame(src, 64, 48, dither)
            val img = reader(GifEncoder.assemble(64, 48, listOf(f), listOf(0), listOf(100), plays = 1)).read(0)
            var worst = 0; var total = 0L
            for (i in src.indices) {
                val got = img.getRGB(i % 64, i / 64) and 0xFFFFFF
                for (s in 0..2) { val e = kotlin.math.abs((src[i] shr (16 - s * 8) and 255) - (got shr (16 - s * 8) and 255)); worst = maxOf(worst, e); total += e }
            }
            val mean = total.toDouble() / (src.size * 3)
            // 256 colours for a smooth 3-channel gradient: a few levels of error on average. Dithering trades a larger error
            // per pixel for the right average over a neighbourhood, so only the worst case is bounded for it.
            assertTrue(worst <= if (dither) 64 else 40, "worst channel error $worst (dither $dither)")
            if (!dither) assertTrue(mean <= 8.0, "mean channel error $mean")
        }
    }

    @Test
    fun manyColoursAndALongRunStillDecode() {
        // 4096+ codes force the table to reset, and the compression width to grow all the way to 12 bits.
        val w = 300; val h = 300
        val src = IntArray(w * h) { i -> ((i * 2654435761L) ushr 8).toInt() and 0xFFFFFF }
        val f = GifEncoder.frame(src, w, h, dither = false)
        val img = reader(GifEncoder.assemble(w, h, listOf(f), listOf(0), listOf(50), plays = 1)).read(0)
        assertEquals(w, img.width)
        // Compare with the palette index the encoder chose: decoding is exact, so every pixel is a palette colour.
        val palette = f.palette.toSet()
        for (i in 0 until w * h step 7) assertTrue((img.getRGB(i % w, i / w) and 0xFFFFFF) in palette)
    }

    @Test
    fun framesPlayInTheOrderGivenWithTheirDelays() {
        val frames = listOf(0xFF0000, 0x00FF00, 0x0000FF).map { GifEncoder.frame(solid(8, 8, it), 8, 8, false) }
        val order = PictureMath.pingPong(3)
        assertEquals(listOf(0, 1, 2, 1), order)
        val gif = GifEncoder.assemble(8, 8, frames, order, listOf(100, 200, 300, 400), plays = 3)
        val r = reader(gif)
        assertEquals(4, r.getNumImages(true))
        val colours = (0 until 4).map { r.read(it).getRGB(2, 2) and 0xFFFFFF }
        assertTrue(near(0xFF0000, colours[0], 8)); assertTrue(near(0x00FF00, colours[1], 8)); assertTrue(near(0x0000FF, colours[2], 8)); assertTrue(near(0x00FF00, colours[3], 8))
        val text = gif.decodeToString(throwOnInvalidSequence = false)
        assertTrue(text.startsWith("GIF89a"))
        assertTrue("NETSCAPE2.0" in text)
        // 3 plays = 2 repeats after the first: the loop field is 2.
        val at = gif.indexOfSlice("NETSCAPE2.0".encodeToByteArray())
        assertEquals(2, gif[at + 11 + 2].toInt() and 255)
        // The first frame's delay is 100 ms = 10 hundredths.
        val gce = gif.indexOfSlice(byteArrayOf(0x21, 0xF9.toByte(), 4, 4))
        assertEquals(10, gif[gce + 4].toInt() and 255)
    }

    @Test
    fun aSinglePlayWritesNoLoopBlock() {
        val f = GifEncoder.frame(solid(4, 4, 0x808080), 4, 4, false)
        val gif = GifEncoder.assemble(4, 4, listOf(f, f), listOf(0, 1), listOf(100, 100), plays = 1)
        assertTrue("NETSCAPE2.0" !in gif.decodeToString(throwOnInvalidSequence = false))
    }

    private fun ByteArray.indexOfSlice(needle: ByteArray): Int {
        outer@ for (i in 0..size - needle.size) { for (j in needle.indices) if (this[i + j] != needle[j]) continue@outer; return i }
        return -1
    }
}
