package app.pokeplan.app.platform

interface RecipePhotos {
    fun pick(done: (id: String?, problem: String?) -> Unit)

    fun bytes(id: String): ByteArray?

    fun sweep(keep: Set<String>)

    fun eraseAll()
}
