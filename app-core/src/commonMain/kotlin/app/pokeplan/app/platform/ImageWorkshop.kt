package app.pokeplan.app.platform

class Picture(val width: Int, val height: Int, val argb: IntArray) {
    init { require(width > 0 && height > 0 && argb.size == width * height) { "Picture $width x $height needs ${width * height} pixels, got ${argb.size}" } }
}

enum class ImageFormat(val label: String, val extension: String, val mime: String, val lossy: Boolean) {
    PNG("PNG", "png", "image/png", false),
    JPEG("JPEG", "jpg", "image/jpeg", true),
    WEBP("WebP", "webp", "image/webp", true),
}

class PickedImage(val handle: String, val name: String, val bytes: Long)

class VideoInfo(val durationMs: Long, val width: Int, val height: Int)

interface ImageWorkshop {
    fun pick(max: Int, done: (picked: List<PickedImage>?, problem: String?) -> Unit)

    fun decode(handle: String, maxEdge: Int): Picture?

    fun encode(picture: Picture, format: ImageFormat, quality: Int): ByteArray?

    fun save(bytes: ByteArray, name: String, mime: String): String?

    fun pickVideo(done: (picked: PickedImage?, problem: String?) -> Unit)

    fun videoInfo(handle: String): VideoInfo?

    fun videoFrames(handle: String, timesMs: List<Long>, maxEdge: Int, each: (index: Int, picture: Picture?) -> Boolean)
}
