package app.pokeplan.app.platform

data class AddedFile(val id: String, val name: String)

interface NoteMedia {
    fun add(picture: Boolean, room: Long, done: (added: AddedFile?, problem: String?) -> Unit)

    fun bytes(id: String): ByteArray?

    fun size(id: String): Long

    fun put(id: String, bytes: ByteArray): Boolean

    fun pages(id: String): Int

    fun page(id: String, index: Int, width: Int): ByteArray?

    fun sweep(keep: Set<String>)

    fun eraseAll()
}
