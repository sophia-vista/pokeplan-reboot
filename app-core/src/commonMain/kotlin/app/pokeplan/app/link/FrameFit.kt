package app.pokeplan.app.link

/** Longest sides tried for a video frame, largest first. */
val FRAME_EDGES = listOf(1600, 1200, 900, 720)

/** JPEG qualities tried at each size, best first. */
val FRAME_QUALITIES = listOf(85, 70, 55)

/** Characters needed to hold [byteCount] bytes as padded base64. */
fun base64Length(byteCount: Int): Int = (byteCount + 2) / 3 * 4

/**
 * The first JPEG from [encode] (called with the longest side and the quality) whose base64 text is at most [maxBase64Chars].
 * Tries the largest size at the best quality first, then lower qualities, then the next smaller size. An encode that
 * returns null is skipped; null when nothing fits.
 */
fun fitFrame(encode: (edge: Int, quality: Int) -> ByteArray?, maxBase64Chars: Int): ByteArray? {
    for (edge in FRAME_EDGES) for (quality in FRAME_QUALITIES) {
        val bytes = encode(edge, quality) ?: continue
        if (base64Length(bytes.size) <= maxBase64Chars) return bytes
    }
    return null
}
