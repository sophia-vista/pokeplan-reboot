package app.pokeplan.ui.gear

/**
 * A small GIF89a writer (GEAR 5.20): one 256-colour palette per frame, optional Floyd-Steinberg dithering, no native code.
 * Each frame is quantised and compressed on its own ([frame]) so the caller never holds every full-size frame at once, then
 * [assemble] strings the compressed frames together in any order (a ping-pong repeats frames without compressing them again).
 */
object GifEncoder {
    /** One compressed frame: its 256-entry palette (0xRRGGBB) and the LZW data blocks, ready to write. */
    class Frame(val palette: IntArray, val lzw: ByteArray)

    /** Quantises opaque [rgb] pixels (`width * height`, any alpha bits ignored) to 256 colours and compresses them. */
    fun frame(rgb: IntArray, width: Int, height: Int, dither: Boolean): Frame {
        require(rgb.size == width * height) { "A $width x $height frame needs ${width * height} pixels" }
        val q = Quantizer(rgb)
        val indices = if (dither) q.ditheredIndices(width, height) else ByteArray(rgb.size) { q.nearest(rgb[it]).toByte() }
        return Frame(q.palette, Lzw.compress(indices))
    }

    /**
     * The whole file. [order] lists frame numbers to play (so [0, 1, 2, 1] is a ping-pong), [delaysMs] the delay of each
     * played frame, [plays] how many times it plays (0 forever; GIF counts repeats after the first play).
     */
    fun assemble(width: Int, height: Int, frames: List<Frame>, order: List<Int>, delaysMs: List<Int>, plays: Int): ByteArray {
        require(width in 1..65535 && height in 1..65535) { "GIF size out of range" }
        require(order.size == delaysMs.size && order.all { it in frames.indices }) { "Order and delays must match the frames" }
        val out = ByteSink()
        out.text("GIF89a")
        out.short(width); out.short(height)
        out.byte(0x70); out.byte(0); out.byte(0) // no global palette, 8 bits per colour, background 0
        if (plays != 1) {
            out.byte(0x21); out.byte(0xFF); out.byte(11); out.text("NETSCAPE2.0"); out.byte(3); out.byte(1)
            out.short(if (plays <= 0) 0 else (plays - 1).coerceAtMost(65535)); out.byte(0)
        }
        for ((n, index) in order.withIndex()) {
            val f = frames[index]
            out.byte(0x21); out.byte(0xF9); out.byte(4); out.byte(0x04) // keep the frame, no transparency
            out.short((delaysMs[n] / 10).coerceIn(2, 65535)); out.byte(0); out.byte(0)
            out.byte(0x2C); out.short(0); out.short(0); out.short(width); out.short(height); out.byte(0x87) // local palette, 256 entries
            for (c in f.palette) { out.byte(c shr 16); out.byte(c shr 8); out.byte(c) }
            out.byte(8)
            f.lzw.let { data ->
                var at = 0
                while (at < data.size) { val n2 = minOf(255, data.size - at); out.byte(n2); out.bytes(data, at, n2); at += n2 }
            }
            out.byte(0)
        }
        out.byte(0x3B)
        return out.toByteArray()
    }

    private class ByteSink {
        private var data = ByteArray(1 shl 16)
        private var size = 0
        private fun room(n: Int) { if (size + n > data.size) data = data.copyOf(maxOf(data.size * 2, size + n)) }
        fun byte(v: Int) { room(1); data[size++] = v.toByte() }
        fun short(v: Int) { byte(v and 0xFF); byte(v shr 8 and 0xFF) }
        fun text(s: String) { s.forEach { byte(it.code) } }
        fun bytes(src: ByteArray, from: Int, n: Int) { room(n); src.copyInto(data, size, from, from + n); size += n }
        fun toByteArray(): ByteArray = data.copyOf(size)
    }

    /** Median cut over a 15-bit colour histogram, so a photo of any size costs about the same to quantise. */
    private class Quantizer(private val rgb: IntArray) {
        val palette = IntArray(256)
        private val cache = IntArray(32768) { -1 }
        private var used = 1

        init {
            val hist = IntArray(32768)
            for (p in rgb) hist[key(p)]++
            val keys = (0 until 32768).filter { hist[it] > 0 }.toIntArray()
            val boxes = ArrayList<IntArray>().apply { add(keys) }
            while (boxes.size < 256) {
                val at = boxes.indices.filter { boxes[it].size > 1 }.maxByOrNull { i -> boxes[i].sumOf { k -> hist[k].toLong() } } ?: break
                val box = boxes[at]
                val channel = widestChannel(box)
                val sorted = box.sortedBy { channelOf(it, channel) }
                val half = sorted.sumOf { hist[it].toLong() } / 2
                var run = 0L; var cut = 0
                for ((i, k) in sorted.withIndex()) { run += hist[k]; if (run >= half) { cut = i + 1; break } }
                cut = cut.coerceIn(1, sorted.size - 1)
                boxes[at] = sorted.subList(0, cut).toIntArray()
                boxes.add(sorted.subList(cut, sorted.size).toIntArray())
            }
            for ((i, box) in boxes.withIndex()) {
                var r = 0L; var g = 0L; var b = 0L; var n = 0L
                for (k in box) { val c = hist[k].toLong(); r += (k shr 10 and 31) * c; g += (k shr 5 and 31) * c; b += (k and 31) * c; n += c }
                fun up(v: Long): Int { val x = (v / n).toInt(); return x shl 3 or (x shr 2) }
                palette[i] = up(r) shl 16 or (up(g) shl 8) or up(b)
                for (k in box) cache[k] = i
            }
            used = boxes.size
            for (i in used until 256) palette[i] = palette[used - 1]
        }

        private fun key(p: Int) = (p shr 19 and 31) shl 10 or ((p shr 11 and 31) shl 5) or (p shr 3 and 31)
        private fun channelOf(k: Int, c: Int) = if (c == 0) k shr 10 and 31 else if (c == 1) k shr 5 and 31 else k and 31
        private fun widestChannel(box: IntArray): Int {
            var best = 0; var range = -1
            for (c in 0..2) {
                var lo = 31; var hi = 0
                for (k in box) { val v = channelOf(k, c); if (v < lo) lo = v; if (v > hi) hi = v }
                if (hi - lo > range) { range = hi - lo; best = c }
            }
            return best
        }

        /** The palette entry closest to [p]; the answer for a 15-bit colour is remembered. */
        fun nearest(p: Int): Int {
            val k = key(p)
            cache[k].let { if (it >= 0) return it }
            val r = p shr 16 and 255; val g = p shr 8 and 255; val b = p and 255
            var best = 0; var bestD = Int.MAX_VALUE
            for (i in 0 until used) {
                val c = palette[i]
                val dr = (c shr 16 and 255) - r; val dg = (c shr 8 and 255) - g; val db = (c and 255) - b
                val d = dr * dr * 3 + dg * dg * 4 + db * db * 2
                if (d < bestD) { bestD = d; best = i }
            }
            cache[k] = best
            return best
        }

        fun ditheredIndices(width: Int, height: Int): ByteArray {
            val out = ByteArray(rgb.size)
            var cur = IntArray((width + 2) * 3)
            var next = IntArray((width + 2) * 3)
            for (y in 0 until height) {
                java.util.Arrays.fill(next, 0)
                for (x in 0 until width) {
                    val p = rgb[y * width + x]
                    val o = (x + 1) * 3
                    val r = ((p shr 16 and 255) + cur[o] / 16).coerceIn(0, 255)
                    val g = ((p shr 8 and 255) + cur[o + 1] / 16).coerceIn(0, 255)
                    val b = ((p and 255) + cur[o + 2] / 16).coerceIn(0, 255)
                    val i = nearest(r shl 16 or (g shl 8) or b)
                    out[y * width + x] = i.toByte()
                    val c = palette[i]
                    val er = r - (c shr 16 and 255); val eg = g - (c shr 8 and 255); val eb = b - (c and 255)
                    spread(cur, o + 3, 7, er, eg, eb); spread(next, o - 3, 3, er, eg, eb); spread(next, o, 5, er, eg, eb); spread(next, o + 3, 1, er, eg, eb)
                }
                val t = cur; cur = next; next = t
            }
            return out
        }

        private fun spread(buf: IntArray, at: Int, weight: Int, r: Int, g: Int, b: Int) {
            buf[at] += r * weight; buf[at + 1] += g * weight; buf[at + 2] += b * weight
        }
    }

    /** The variable-width LZW the GIF format uses, with 8-bit palette indices (minimum code size 8). */
    internal object Lzw {
        private const val MIN_BITS = 8
        private const val CLEAR = 1 shl MIN_BITS
        private const val END = CLEAR + 1
        private const val TABLE = 5003

        fun compress(pixels: ByteArray): ByteArray {
            val out = ByteSink()
            val hashKey = IntArray(TABLE)
            val hashCode = IntArray(TABLE)
            var bits = MIN_BITS + 1
            var maxCode = (1 shl bits) - 1
            var free = CLEAR + 2
            var clearPending = false
            var acc = 0
            var held = 0

            fun put(code: Int) {
                acc = acc or (code shl held); held += bits
                while (held >= 8) { out.byte(acc and 0xFF); acc = acc ushr 8; held -= 8 }
                if (free > maxCode || clearPending) {
                    if (clearPending) { bits = MIN_BITS + 1; maxCode = (1 shl bits) - 1; clearPending = false }
                    else { bits++; maxCode = if (bits == 12) 1 shl 12 else (1 shl bits) - 1 }
                }
            }

            fun clearTable() { java.util.Arrays.fill(hashKey, -1); free = CLEAR + 2; clearPending = true; put(CLEAR) }

            java.util.Arrays.fill(hashKey, -1)
            put(CLEAR)
            if (pixels.isEmpty()) { put(END); if (held > 0) out.byte(acc and 0xFF); return out.toByteArray() }
            var prefix = pixels[0].toInt() and 255
            for (n in 1 until pixels.size) {
                val c = pixels[n].toInt() and 255
                val key = (c shl 12) + prefix
                var h = (c shl 4) xor prefix
                if (h >= TABLE) h %= TABLE
                var found = false
                while (hashKey[h] >= 0) {
                    if (hashKey[h] == key) { prefix = hashCode[h]; found = true; break }
                    h = (h + 1).let { if (it >= TABLE) it - TABLE else it }
                }
                if (found) continue
                put(prefix)
                prefix = c
                if (free < (1 shl 12)) { hashCode[h] = free++; hashKey[h] = key } else clearTable()
            }
            put(prefix)
            put(END)
            if (held > 0) out.byte(acc and 0xFF)
            return out.toByteArray()
        }
    }
}
