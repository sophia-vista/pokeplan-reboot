package app.pokeplan.app.platform

class MediaInfo(
    val name: String,
    val bytes: Long,
    val durationMs: Long,
    val container: String,
    val width: Int,
    val height: Int,
    val fps: Double,
    val videoCodec: String?,
    val audioCodec: String?,
) {
    val hasVideo: Boolean get() = videoCodec != null && width > 0 && height > 0
    val hasAudio: Boolean get() = audioCodec != null
}

class MediaResult(val outputPath: String?, val cancelled: Boolean, val problem: String?, val detail: String?, val bytes: Long = 0) {
    val ok: Boolean get() = outputPath != null && !cancelled && problem == null
}

interface MediaJob {
    fun cancel()
}

interface MediaWorkshop {
    val available: Boolean

    fun pick(done: (picked: PickedImage?, problem: String?) -> Unit)

    fun probe(handle: String): MediaInfo?

    fun encoders(): Set<String>

    fun run(handle: String, args: List<String>, extension: String, outputDurationMs: Long, progress: (Double) -> Unit, done: (MediaResult) -> Unit): MediaJob

    fun save(outputPath: String, displayName: String, mime: String): String?

    fun discard(outputPath: String)

    companion object {
        const val IN = "{in}"
        const val OUT = "{out}"
    }
}
