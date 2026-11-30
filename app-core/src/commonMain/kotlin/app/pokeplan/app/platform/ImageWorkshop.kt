package app.pokeplan.app.platform

/** A decoded picture: [argb] holds `width * height` pixels, row by row, in 0xAARRGGBB (not premultiplied). */
class Picture(val width: Int, val height: Int, val argb: IntArray) {
    init { require(width > 0 && height > 0 && argb.size == width * height) { "Picture $width x $height needs ${width * height} pixels, got ${argb.size}" } }
}

enum class ImageFormat(val label: String, val extension: String, val mime: String, val lossy: Boolean) {
    PNG("PNG", "png", "image/png", false),
    JPEG("JPEG", "jpg", "image/jpeg", true),
    WEBP("WebP", "webp", "image/webp", true),
}

/** What the person picked: a name to show and the size on disk. */
class PickedImage(val handle: String, val name: String, val bytes: Long)

/** A video's length and picture size (turned upright), read without playing it. */
class VideoInfo(val durationMs: Long, val width: Int, val height: Int)

/**
 * The phone side of the Image Converter and the GIF Maker (GEAR 5.19 and 5.20). A picture is picked as a
 * handle and only decoded when it is needed, one at a time and never larger than asked, so twenty big photos
 * never sit in memory together. Nothing here uses the network, and no storage permission is asked.
 */
interface ImageWorkshop {
    /** The system photo picker, up to [max] pictures. A null list with a null problem means the person backed out. */
    fun pick(max: Int, done: (picked: List<PickedImage>?, problem: String?) -> Unit)

    /** Decodes [handle] with its longest side at most [maxEdge] (never enlarged), turned upright; null if it cannot be read. Call off the main thread. */
    fun decode(handle: String, maxEdge: Int): Picture?

    /** Encodes [picture] (JPEG has no transparency: flatten first); [quality] is 1 to 100 and ignored for PNG. Call off the main thread. */
    fun encode(picture: Picture, format: ImageFormat, quality: Int): ByteArray?

    /** Saves [bytes] into the Pictures folder as [name]; returns the place it went, or null with nothing saved. Call off the main thread. */
    fun save(bytes: ByteArray, name: String, mime: String): String?

    /** The system picker for one video; a null result with a null problem means the person backed out. */
    fun pickVideo(done: (picked: PickedImage?, problem: String?) -> Unit)

    /** The length and size of a picked video, or null if it cannot be read. Call off the main thread. */
    fun videoInfo(handle: String): VideoInfo?

    /**
     * Still frames from a picked video at [timesMs], each with its longest side at most [maxEdge]. [each] gets the frame number and
     * the picture (null if that moment could not be read) and returns false to stop. Call off the main thread.
     */
    fun videoFrames(handle: String, timesMs: List<Long>, maxEdge: Int, each: (index: Int, picture: Picture?) -> Boolean)
}
