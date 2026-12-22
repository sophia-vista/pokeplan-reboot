package app.pokeplan.app.link

val FRAME_EDGES = listOf(1600, 1200, 900, 720)

val FRAME_QUALITIES = listOf(85, 70, 55)

fun base64Length(byteCount: Int): Int = (byteCount + 2) / 3 * 4

fun fitFrame(encode: (edge: Int, quality: Int) -> ByteArray?, maxBase64Chars: Int): ByteArray? {
    for (edge in FRAME_EDGES) for (quality in FRAME_QUALITIES) {
        val bytes = encode(edge, quality) ?: continue
        if (base64Length(bytes.size) <= maxBase64Chars) return bytes
    }
    return null
}
