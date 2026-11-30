package app.pokeplan.ui.gear

import app.pokeplan.app.platform.ExifTags
import kotlin.math.abs
import kotlin.math.roundToInt

/** Reading and writing a photo's details as people type and read them (GEAR 5.21). Pure, so it is tested without a phone. */
object ExifFormat {
    /** The orientations the editor offers: the EXIF code and its words. Mirrored photos (2, 4, 5, 7) are shown as such but not offered. */
    val ORIENTATIONS = listOf(1 to "Upright", 6 to "Turned a quarter clockwise", 3 to "Upside down", 8 to "Turned a quarter anticlockwise")

    fun orientationLabel(code: Int): String = ORIENTATIONS.firstOrNull { it.first == code }?.second ?: if (code in listOf(2, 4, 5, 7)) "Mirrored" else "Not set"

    /** "2026-11-30 14:05" or "2026:11:30 14:05:09" as EXIF's `2026:11:30 14:05:09`; null if it is not a real date and time. */
    fun toExifDate(text: String): String? {
        val m = Regex("^(\\d{4})[-:/.](\\d{1,2})[-:/.](\\d{1,2})[ T](\\d{1,2}):(\\d{2})(?::(\\d{2}))?$").matchEntire(text.trim()) ?: return null
        val (y, mo, d, h, mi) = m.destructured.let { listOf(it.component1(), it.component2(), it.component3(), it.component4(), it.component5()).map(String::toInt) }
        val s = m.groupValues[6].ifEmpty { "0" }.toInt()
        val leap = y % 4 == 0 && (y % 100 != 0 || y % 400 == 0)
        val days = listOf(31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31).getOrNull(mo - 1) ?: return null
        if (y !in 1900..2100 || d !in 1..days || h !in 0..23 || mi !in 0..59 || s !in 0..59) return null
        fun two(n: Int) = n.toString().padStart(2, '0')
        return "$y:${two(mo)}:${two(d)} ${two(h)}:${two(mi)}:${two(s)}"
    }

    /** EXIF's `2026:11:30 14:05:09` as `2026-11-30 14:05:09` for the screen; anything else is shown as it is. */
    fun showDate(raw: String?): String = raw?.let { Regex("^(\\d{4}):(\\d{2}):(\\d{2}) (.*)$").matchEntire(it)?.let { m -> "${m.groupValues[1]}-${m.groupValues[2]}-${m.groupValues[3]} ${m.groupValues[4]}" } ?: it }.orEmpty()

    /** "51.507 N, 0.128 W": a place to about a hundred metres, enough to know where without printing it to the metre. */
    fun place(latitude: Double, longitude: Double): String {
        fun part(v: Double, pos: String, neg: String) = "${(abs(v) * 1000).roundToInt() / 1000.0} ${if (v >= 0) pos else neg}"
        return "${part(latitude, "N", "S")}, ${part(longitude, "E", "W")}"
    }

    /** The lines to show for a photo, label then value, only for what the photo carries. */
    fun lines(t: ExifTags): List<Pair<String, String>> = buildList {
        val camera = listOfNotNull(t.make?.takeIf { it.isNotBlank() }, t.model?.takeIf { it.isNotBlank() }).joinToString(" ")
        if (camera.isNotEmpty()) add("Camera" to camera)
        t.dateTaken?.let { add("Taken" to showDate(it)) }
        if (t.hasLocation) add("Location" to place(t.latitude!!, t.longitude!!))
        t.description?.takeIf { it.isNotBlank() }?.let { add("Description" to it) }
        t.software?.takeIf { it.isNotBlank() }?.let { add("Made with" to it) }
        if (t.orientation != 1) add("Turned" to orientationLabel(t.orientation))
        val shot = listOfNotNull(t.exposure, t.aperture, t.iso?.let { "ISO $it" }, t.focalLength).joinToString(", ")
        if (shot.isNotEmpty()) add("Shot" to shot)
        if (t.width > 0 && t.height > 0) add("Size" to "${t.width} x ${t.height}")
    }

    /** A plain sentence about what is left in a saved copy, for the before-and-after check. */
    fun remains(t: ExifTags): String {
        val n = lines(t).count { it.first !in listOf("Size", "Turned") }
        return when {
            t.hasLocation -> "The copy still has a location."
            n == 0 -> "The copy carries no camera, date, place or description details."
            else -> "The copy still carries $n detail${if (n == 1) "" else "s"}: ${lines(t).filter { it.first !in listOf("Size", "Turned") }.joinToString(", ") { it.first.lowercase() }}."
        }
    }
}
