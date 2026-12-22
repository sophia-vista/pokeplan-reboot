package app.pokeplan.data

/**
 * Where LINK photo bytes live outside the database (`MODULES/LINK.md` 3.3A, REP-131): one file per photo, named by the photo's id, in the
 * app's private storage. The platform provides it; with none set (tests) photos stay inline in the LINK document as before.
 * Implementations write to a temporary name and rename, so a file is never half written.
 */
interface PhotoFiles {
    fun put(id: String, bytes: ByteArray)

    fun get(id: String): ByteArray?

    /** The file's length in bytes, or null when there is none. */
    fun size(id: String): Long?

    fun delete(id: String)

    /** Removes half-written files a crash left behind. */
    fun clearPartial() {}

    /** Every stored photo id with the time its file was last written, in milliseconds. */
    fun list(): List<Pair<String, Long>>
}
