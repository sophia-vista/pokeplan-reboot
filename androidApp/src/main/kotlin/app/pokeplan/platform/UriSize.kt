package app.pokeplan.platform

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns

internal fun Context.sizeOf(uri: Uri): Long = try {
    contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null }
} catch (e: Exception) {
    null
} ?: 0L
