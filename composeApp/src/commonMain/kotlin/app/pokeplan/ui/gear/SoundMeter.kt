package app.pokeplan.ui.gear

data class SoundReading(
    val dbFs: Float,
    val low: Float,
    val high: Float,
    val average: Float,
    val pitchHz: Float?,
    val bands: List<Float>,
    val samples: Int,
)

class SoundMeter(
    private val spectrumSize: Int = 1024,
    private val bandCount: Int = 24,
    private val redrawMillis: Long = UI_MILLIS,
) {
    companion object {
        const val UI_MILLIS = 100L
    }

    private var smooth: Float? = null
    private var low: Float? = null
    private var high: Float? = null
    private var sum = 0.0
    private var count = 0
    private var lastEmit = 0L
    private var last: SoundReading? = null
    private var forced = false

    fun reset() {
        smooth = null; low = null; high = null; sum = 0.0; count = 0; lastEmit = 0L; last = null; forced = false
    }

    fun resetExtremes() { low = null; high = null; sum = 0.0; count = 0; forced = true }

    fun onFrame(frame: ShortArray, sampleRate: Int, nowMillis: Long): SoundReading? {
        val level = SoundMath.dbFs(frame)
        smooth = smooth?.let { it + (level - it) * 0.35f } ?: level
        val s = smooth!!
        if (s > -119f) {
            low = low?.let { minOf(it, s) } ?: s
            high = high?.let { maxOf(it, s) } ?: s
            sum += s
            count++
        }
        if (last != null && nowMillis - lastEmit < redrawMillis) return null
        lastEmit = nowMillis
        val spec = SoundMath.spectrum(frame, spectrumSize)
        val pitch = SoundMath.dominantHz(spec, sampleRate)
        val bands = List(bandCount) { b ->
            val from = (spec.size * (b / bandCount.toFloat()) * (b / bandCount.toFloat())).toInt()
            val to = maxOf(from + 1, (spec.size * ((b + 1) / bandCount.toFloat()) * ((b + 1) / bandCount.toFloat())).toInt())
            (spec.slice(from until minOf(to, spec.size)).maxOrNull() ?: 0.0).toFloat()
        }
        val next = SoundReading(s, low ?: s, high ?: s, if (count > 0) (sum / count).toFloat() else s, pitch, bands, count)
        if (!forced && sameShown(last, next)) return null
        forced = false
        last = next
        return next
    }

    internal fun sameShown(previous: SoundReading?, next: SoundReading): Boolean {
        if (previous == null) return false
        if (previous.dbFs.toInt() != next.dbFs.toInt()) return false
        if (previous.pitchHz?.toInt() != next.pitchHz?.toInt()) return false
        if (previous.bands.size != next.bands.size) return false
        return previous.bands.indices.all { (previous.bands[it] * 20f).toInt() == (next.bands[it] * 20f).toInt() }
    }
}
