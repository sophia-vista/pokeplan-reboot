package app.pokeplan.app.platform

class ExifTags(
    val make: String?,
    val model: String?,
    val dateTaken: String?,
    val description: String?,
    val software: String?,
    val orientation: Int,
    val latitude: Double?,
    val longitude: Double?,
    val exposure: String?,
    val iso: String?,
    val aperture: String?,
    val focalLength: String?,
    val width: Int,
    val height: Int,
    val mime: String,
    val canWrite: Boolean,
) {
    val hasLocation: Boolean get() = latitude != null && longitude != null
}

class ExifEdit(
    val removeLocation: Boolean = false,
    val removeAll: Boolean = false,
    val dateTaken: String? = null,
    val description: String? = null,
    val make: String? = null,
    val model: String? = null,
    val orientation: Int? = null,
)

class ExifSaved(val place: String?, val problem: String?, val after: ExifTags?)

interface ExifWorkshop {
    fun pick(done: (picked: PickedImage?, problem: String?) -> Unit)

    fun read(handle: String): ExifTags?

    fun save(handle: String, edit: ExifEdit, name: String): ExifSaved
}
