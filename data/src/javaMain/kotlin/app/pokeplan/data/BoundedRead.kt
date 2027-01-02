package app.pokeplan.data

import java.io.ByteArrayOutputStream
import java.io.InputStream

fun InputStream.readAtMost(limit: Int): ByteArray {
    require(limit >= 0)
    val buffer = ByteArray(minOf(limit, DEFAULT_BUFFER_SIZE))
    val result = ByteArrayOutputStream(buffer.size)
    while (result.size() < limit) {
        val count = read(buffer, 0, minOf(buffer.size, limit - result.size()))
        if (count < 0) break
        if (count == 0) throw java.io.IOException("Stream returned no bytes")
        result.write(buffer, 0, count)
    }
    return result.toByteArray()
}
