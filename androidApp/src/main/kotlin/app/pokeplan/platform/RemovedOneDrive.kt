package app.pokeplan.platform

import android.content.Context
import java.io.File
import java.security.KeyStore

/**
 * LINK no longer connects to OneDrive (REP-202). A phone that signed in before still has the sealed tokens and the
 * key that sealed them; both are deleted here. Photos already added are ordinary local copies and are not touched.
 */
internal fun deleteOneDriveSignIn(context: Context) {
    runCatching { File(context.filesDir, "onedrive-tokens.bin").delete() }
    runCatching { KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry("pokeplan-onedrive") }
}
