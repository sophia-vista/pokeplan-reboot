package app.pokeplan.app.platform

data class BackupEntry(val millis: Long, val bytes: Long, val leftOut: List<String> = emptyList())

data class StagedBackup(val createdAtMillis: Long, val documents: List<String>, val needsPassphrase: Boolean = false)

data class OffPhoneState(val folderName: String, val lastCopyMillis: Long?, val problem: String?)

object CopyAge {
    private const val DAY = 24 * 60 * 60 * 1000L
    private const val WARN_DAYS = 3
    private const val NOTICE_DAYS = 7

    fun days(lastMillis: Long, nowMillis: Long): Int = ((nowMillis - lastMillis) / DAY).toInt()

    fun isOld(lastMillis: Long?, nowMillis: Long): Boolean = lastMillis != null && nowMillis - lastMillis > WARN_DAYS * DAY

    fun noticeDue(lastMillis: Long?, noticedMillis: Long?, nowMillis: Long): Boolean =
        lastMillis != null && days(lastMillis, nowMillis) >= NOTICE_DAYS && (noticedMillis == null || noticedMillis > nowMillis || days(noticedMillis, nowMillis) >= NOTICE_DAYS)
}

interface BackupAccess {
    val minPassphrase: Int get() = 10

    fun automatic(): List<BackupEntry>

    fun lowStorage(): Boolean

    fun backupNow(): String

    fun restoreAutomatic(millis: Long): String

    fun beforeUpdate(): List<BackupEntry> = emptyList()

    fun restoreBeforeUpdate(millis: Long): String = ""

    fun saveCopy(millis: Long?, passphrase: String, onDone: (String) -> Unit)

    fun eraseLeftovers(locked: List<String> = emptyList()): String = ""

    val canStartFresh: Boolean get() = false

    fun startFresh(document: String, onDone: (String) -> Unit) = onDone("")

    fun chooseFile(onChosen: (StagedBackup?, String?) -> Unit)

    fun applyChosen(passphrase: String? = null, onDone: (String) -> Unit)

    val hasOffPhone: Boolean get() = false

    fun offPhone(): OffPhoneState? = null

    fun setUpOffPhone(passphrase: String, onDone: (String) -> Unit) = onDone("")

    fun backUpOffPhoneNow(onDone: (String) -> Unit) = onDone("")

    fun stopOffPhone(): String = ""

    fun chooseOffPhoneCopy(onChosen: (StagedBackup?, String?) -> Unit) = onChosen(null, "")
}
