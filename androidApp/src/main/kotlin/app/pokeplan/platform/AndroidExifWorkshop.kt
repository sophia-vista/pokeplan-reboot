package app.pokeplan.platform

import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.exifinterface.media.ExifInterface
import app.pokeplan.app.platform.ExifEdit
import app.pokeplan.app.platform.ExifSaved
import app.pokeplan.app.platform.ExifTags
import app.pokeplan.app.platform.ExifWorkshop
import app.pokeplan.app.platform.PickedImage
import java.io.File
import java.util.concurrent.atomic.AtomicLong

/**
 * The Photo EXIF Editor's phone side (GEAR 5.21). The photo comes from the system file picker, is copied to the cache, edited there
 * with `androidx.exifinterface` and saved as a new picture through MediaStore (Android 10 and newer, no permission). The original is
 * never changed, the copy is read back so the screen can say what it still carries, and nothing leaves the phone.
 */
class AndroidExifWorkshop(private val activity: ComponentActivity) : ExifWorkshop {
    private var waiting: ((PickedImage?, String?) -> Unit)? = null
    private val counter = AtomicLong()

    private val pick = activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val done = waiting ?: return@registerForActivityResult
        waiting = null
        if (uri == null) return@registerForActivityResult done(null, null)
        Thread {
            val picked = PickedImage(uri.toString(), nameOf(uri), sizeOf(uri))
            activity.runOnUiThread { done(picked, null) }
        }.start()
    }

    override fun pick(done: (PickedImage?, String?) -> Unit) {
        if (waiting != null) return done(null, "A photo is already being chosen.")
        waiting = done
        runCatching { pick.launch(arrayOf("image/*")) }.onFailure { waiting = null; done(null, "This phone has no file picker.") }
    }

    override fun read(handle: String): ExifTags? = try {
        val uri = Uri.parse(handle)
        val mime = activity.contentResolver.getType(uri).orEmpty()
        activity.contentResolver.openInputStream(uri)?.use { tagsOf(ExifInterface(it), mime) }
    } catch (e: Exception) {
        null
    }

    private fun tagsOf(e: ExifInterface, mime: String): ExifTags {
        val ll = e.latLong
        return ExifTags(
            make = e.getAttribute(ExifInterface.TAG_MAKE),
            model = e.getAttribute(ExifInterface.TAG_MODEL),
            dateTaken = e.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: e.getAttribute(ExifInterface.TAG_DATETIME),
            description = e.getAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION),
            software = e.getAttribute(ExifInterface.TAG_SOFTWARE),
            orientation = e.getAttributeInt(ExifInterface.TAG_ORIENTATION, 1),
            latitude = ll?.get(0),
            longitude = ll?.get(1),
            exposure = e.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)?.toDoubleOrNull()?.let { if (it in 0.0..0.5 && it > 0) "1/${Math.round(1 / it)} s" else "$it s" },
            iso = e.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY),
            aperture = e.getAttribute(ExifInterface.TAG_F_NUMBER)?.let { "f/$it" },
            focalLength = e.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, 0.0).takeIf { it > 0 }?.let { "${Math.round(it)} mm" },
            width = e.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0),
            height = e.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0),
            mime = mime,
            canWrite = mime in WRITABLE,
        )
    }

    override fun save(handle: String, edit: ExifEdit, name: String): ExifSaved {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return ExifSaved(null, "Saving needs Android 10 or newer.", null)
        val uri = Uri.parse(handle)
        val mime = activity.contentResolver.getType(uri).orEmpty()
        val extension = WRITABLE[mime] ?: return ExifSaved(null, "Only JPEG, PNG and WebP photos can be changed. This one can be read but not edited.", null)
        val dir = File(activity.cacheDir, "exif").apply { mkdirs() }
        dir.listFiles()?.forEach { if (System.currentTimeMillis() - it.lastModified() > STALE_MS) it.delete() }
        val copy = File(dir, "photo-${counter.incrementAndGet()}.$extension")
        try {
            activity.contentResolver.openInputStream(uri)?.use { input -> copy.outputStream().use { input.copyTo(it) } } ?: return ExifSaved(null, "That photo could not be opened.", null)
            val e = ExifInterface(copy.absolutePath)
            if (edit.removeAll) ALL.forEach { e.setAttribute(it, null) }
            if (edit.removeLocation || edit.removeAll) GPS.forEach { e.setAttribute(it, null) }
            edit.dateTaken?.let { e.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, it); e.setAttribute(ExifInterface.TAG_DATETIME, it); e.setAttribute(ExifInterface.TAG_DATETIME_DIGITIZED, it) }
            edit.description?.let { e.setAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION, it.ifBlank { null }) }
            edit.make?.let { e.setAttribute(ExifInterface.TAG_MAKE, it.ifBlank { null }) }
            edit.model?.let { e.setAttribute(ExifInterface.TAG_MODEL, it.ifBlank { null }) }
            edit.orientation?.let { e.setAttribute(ExifInterface.TAG_ORIENTATION, it.toString()) }
            e.saveAttributes()
            val after = tagsOf(ExifInterface(copy.absolutePath), mime)
            val place = insert(copy, name, mime) ?: return ExifSaved(null, "The copy could not be saved.", after)
            return ExifSaved(place, null, after)
        } catch (e: Exception) {
            return ExifSaved(null, "The photo could not be changed.", null)
        } finally {
            copy.delete()
        }
    }

    private fun insert(file: File, name: String, mime: String): String? {
        val resolver = activity.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PokéLife")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { sink -> file.inputStream().use { it.copyTo(sink) } } ?: error("no stream")
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            "Pictures/PokéLife"
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }

    private fun nameOf(uri: Uri): String = try {
        activity.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (e: Exception) {
        null
    } ?: "photo"

    private fun sizeOf(uri: Uri): Long = try {
        activity.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null }
    } catch (e: Exception) {
        null
    } ?: 0L

    private companion object {
        const val STALE_MS = 60 * 60 * 1000L
        val WRITABLE = mapOf("image/jpeg" to "jpg", "image/png" to "png", "image/webp" to "webp")

        /** Every location detail. */
        val GPS = listOf(
            ExifInterface.TAG_GPS_LATITUDE, ExifInterface.TAG_GPS_LATITUDE_REF, ExifInterface.TAG_GPS_LONGITUDE, ExifInterface.TAG_GPS_LONGITUDE_REF,
            ExifInterface.TAG_GPS_ALTITUDE, ExifInterface.TAG_GPS_ALTITUDE_REF, ExifInterface.TAG_GPS_TIMESTAMP, ExifInterface.TAG_GPS_DATESTAMP,
            ExifInterface.TAG_GPS_PROCESSING_METHOD, ExifInterface.TAG_GPS_AREA_INFORMATION, ExifInterface.TAG_GPS_SPEED, ExifInterface.TAG_GPS_SPEED_REF,
            ExifInterface.TAG_GPS_TRACK, ExifInterface.TAG_GPS_TRACK_REF, ExifInterface.TAG_GPS_IMG_DIRECTION, ExifInterface.TAG_GPS_IMG_DIRECTION_REF,
            ExifInterface.TAG_GPS_DEST_LATITUDE, ExifInterface.TAG_GPS_DEST_LATITUDE_REF, ExifInterface.TAG_GPS_DEST_LONGITUDE, ExifInterface.TAG_GPS_DEST_LONGITUDE_REF,
            ExifInterface.TAG_GPS_DEST_BEARING, ExifInterface.TAG_GPS_DEST_BEARING_REF, ExifInterface.TAG_GPS_DEST_DISTANCE, ExifInterface.TAG_GPS_DEST_DISTANCE_REF,
            ExifInterface.TAG_GPS_DOP, ExifInterface.TAG_GPS_MAP_DATUM, ExifInterface.TAG_GPS_STATUS, ExifInterface.TAG_GPS_MEASURE_MODE,
            ExifInterface.TAG_GPS_SATELLITES, ExifInterface.TAG_GPS_DIFFERENTIAL, ExifInterface.TAG_GPS_VERSION_ID,
        )

        /** The camera, date, owner, lens, settings and note details the editor knows of; the picture's size and turn are kept so it still shows upright. */
        val ALL = listOf(
            ExifInterface.TAG_MAKE, ExifInterface.TAG_MODEL, ExifInterface.TAG_SOFTWARE, ExifInterface.TAG_DATETIME, ExifInterface.TAG_DATETIME_ORIGINAL,
            ExifInterface.TAG_DATETIME_DIGITIZED, ExifInterface.TAG_OFFSET_TIME, ExifInterface.TAG_OFFSET_TIME_ORIGINAL, ExifInterface.TAG_OFFSET_TIME_DIGITIZED,
            ExifInterface.TAG_SUBSEC_TIME, ExifInterface.TAG_SUBSEC_TIME_ORIGINAL, ExifInterface.TAG_SUBSEC_TIME_DIGITIZED,
            ExifInterface.TAG_IMAGE_DESCRIPTION, ExifInterface.TAG_ARTIST, ExifInterface.TAG_COPYRIGHT, ExifInterface.TAG_USER_COMMENT, ExifInterface.TAG_MAKER_NOTE,
            ExifInterface.TAG_CAMERA_OWNER_NAME, ExifInterface.TAG_BODY_SERIAL_NUMBER, ExifInterface.TAG_LENS_MAKE, ExifInterface.TAG_LENS_MODEL,
            ExifInterface.TAG_LENS_SERIAL_NUMBER, ExifInterface.TAG_LENS_SPECIFICATION, ExifInterface.TAG_IMAGE_UNIQUE_ID, ExifInterface.TAG_EXPOSURE_TIME,
            ExifInterface.TAG_F_NUMBER, ExifInterface.TAG_EXPOSURE_PROGRAM, ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY, ExifInterface.TAG_FOCAL_LENGTH,
            ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, ExifInterface.TAG_FLASH, ExifInterface.TAG_WHITE_BALANCE, ExifInterface.TAG_METERING_MODE,
            ExifInterface.TAG_LIGHT_SOURCE, ExifInterface.TAG_BRIGHTNESS_VALUE, ExifInterface.TAG_EXPOSURE_BIAS_VALUE, ExifInterface.TAG_SUBJECT_DISTANCE,
            ExifInterface.TAG_SCENE_TYPE, ExifInterface.TAG_SCENE_CAPTURE_TYPE, ExifInterface.TAG_DIGITAL_ZOOM_RATIO, ExifInterface.TAG_SHUTTER_SPEED_VALUE,
            ExifInterface.TAG_APERTURE_VALUE, ExifInterface.TAG_MAX_APERTURE_VALUE, ExifInterface.TAG_XMP,
        )
    }
}
