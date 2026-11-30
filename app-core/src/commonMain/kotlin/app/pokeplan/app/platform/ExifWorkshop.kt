package app.pokeplan.app.platform

/**
 * What a photo says about itself (GEAR 5.21). Text fields are as stored; a missing one is null. [dateTaken] is EXIF's own
 * `yyyy:MM:dd HH:mm:ss`. [orientation] is the EXIF code (1 upright, 3 upside down, 6 and 8 turned a quarter). [canWrite] is false for
 * formats the editor can read but not change (HEIC).
 */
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

/** What to change in a copy of the photo. A null field is left as it is; [removeAll] clears every detail the editor knows of first. */
class ExifEdit(
    val removeLocation: Boolean = false,
    val removeAll: Boolean = false,
    val dateTaken: String? = null,
    val description: String? = null,
    val make: String? = null,
    val model: String? = null,
    val orientation: Int? = null,
)

/** The result of saving a copy: where it went, or why not, and what the saved copy still says about itself. */
class ExifSaved(val place: String?, val problem: String?, val after: ExifTags?)

/**
 * The phone side of the Photo EXIF Editor. The photo is read from the system file picker (which returns the original file, with its
 * location where Android allows it), edited as a temporary copy and saved as a new picture; the original is never changed. Nothing
 * here uses the network and no file name is remembered.
 */
interface ExifWorkshop {
    /** The system file picker for one photo; null with a null problem means the person backed out. */
    fun pick(done: (picked: PickedImage?, problem: String?) -> Unit)

    /** Reads the photo's details; null if it cannot be read. Call off the main thread. */
    fun read(handle: String): ExifTags?

    /** Saves an edited copy into Pictures/PokéLife as [name] and reads the copy back. Call off the main thread. */
    fun save(handle: String, edit: ExifEdit, name: String): ExifSaved
}
