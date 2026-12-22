package app.pokeplan.platform

import android.content.Context
import java.io.File
import java.security.KeyStore

internal fun deleteOneDriveSignIn(context: Context) {
    runCatching { File(context.filesDir, "onedrive-tokens.bin").delete() }
    runCatching { KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry("pokeplan-onedrive") }
}
