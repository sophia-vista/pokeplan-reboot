package app.pokeplan.ui.media

import androidx.compose.ui.graphics.ImageBitmap

internal actual fun decodeSmall(bytes: ByteArray?, maxEdge: Int): ImageBitmap? = decodePicture(bytes)?.fitted(maxEdge)
