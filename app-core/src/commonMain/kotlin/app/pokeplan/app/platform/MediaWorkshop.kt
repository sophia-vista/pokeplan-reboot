package app.pokeplan.app.platform

/** What ffprobe found in a video or audio file (GEAR 5.22). [fps] is 0 when the file has no picture or no rate. */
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

/** How a conversion ended. [problem] is a sentence a person can read; [detail] is the last line of the encoder's own message. */
class MediaResult(val outputPath: String?, val cancelled: Boolean, val problem: String?, val detail: String?, val bytes: Long = 0) {
    val ok: Boolean get() = outputPath != null && !cancelled && problem == null
}

/** A running conversion. */
interface MediaJob {
    fun cancel()
}

/**
 * The phone side of the Media Converter (GEAR 5.22), backed by a bundled ffmpeg. The command is a list of arguments built from typed
 * options; [IN] and [OUT] stand for the picked file and the output file and are filled in here, so no text a person types is ever part
 * of a command. Nothing here uses the network.
 */
interface MediaWorkshop {
    /** False on a phone whose architecture the bundled library does not cover. */
    val available: Boolean

    /** The system file picker for one video or audio file (`OpenDocument`); null with a null problem means the person backed out. */
    fun pick(done: (picked: PickedImage?, problem: String?) -> Unit)

    /** Reads the file's streams and length; null if it cannot be read. Call off the main thread. */
    fun probe(handle: String): MediaInfo?

    /** The names of the encoders this build has (for example `aac`, `h264_mediacodec`), read once. Call off the main thread. */
    fun encoders(): Set<String>

    /**
     * Runs ffmpeg on [handle] with [args] (which hold [IN] and [OUT]) into a file ending in [extension]. [progress] reports 0.0 to 1.0
     * from the encoder's own clock against [outputDurationMs]; [done] is called once, on any thread.
     */
    fun run(handle: String, args: List<String>, extension: String, outputDurationMs: Long, progress: (Double) -> Unit, done: (MediaResult) -> Unit): MediaJob

    /** Moves a finished file into Movies, Music or Pictures/PokéLife by its [mime] (Android 10 and newer) and deletes the cache copy; returns the place or null. */
    fun save(outputPath: String, displayName: String, mime: String): String?

    /** Deletes a finished file that is not going to be saved. */
    fun discard(outputPath: String)

    companion object {
        const val IN = "{in}"
        const val OUT = "{out}"
    }
}
