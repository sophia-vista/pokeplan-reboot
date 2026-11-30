package app.pokeplan.ui.gear

import app.pokeplan.app.platform.ExifTags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExifFormatTest {
    private fun tags(
        make: String? = null, model: String? = null, date: String? = null, lat: Double? = null, lon: Double? = null,
        description: String? = null, orientation: Int = 1,
    ) = ExifTags(make, model, date, description, null, orientation, lat, lon, null, null, null, null, 4000, 3000, "image/jpeg", true)

    @Test
    fun datesAreAcceptedInTheWaysPeopleTypeThem() {
        assertEquals("2026:11:30 14:05:00", ExifFormat.toExifDate("2026-11-30 14:05"))
        assertEquals("2026:11:30 14:05:09", ExifFormat.toExifDate("2026:11:30 14:05:09"))
        assertEquals("2026:01:05 09:03:00", ExifFormat.toExifDate(" 2026-1-5 9:03 "))
        assertEquals("2024:02:29 00:00:00", ExifFormat.toExifDate("2024-02-29T00:00"))
    }

    @Test
    fun impossibleDatesAreRefused() {
        assertNull(ExifFormat.toExifDate("2026-13-01 10:00"))
        assertNull(ExifFormat.toExifDate("2026-02-29 10:00")) // 2026 is not a leap year
        assertNull(ExifFormat.toExifDate("2026-04-31 10:00"))
        assertNull(ExifFormat.toExifDate("2026-11-30 24:00"))
        assertNull(ExifFormat.toExifDate("2026-11-30 10:60"))
        assertNull(ExifFormat.toExifDate("yesterday"))
        assertNull(ExifFormat.toExifDate("1800-01-01 10:00"))
    }

    @Test
    fun theScreenShowsDatesWithDashes() {
        assertEquals("2026-11-30 14:05:09", ExifFormat.showDate("2026:11:30 14:05:09"))
        assertEquals("", ExifFormat.showDate(null))
        assertEquals("unknown", ExifFormat.showDate("unknown"))
    }

    @Test
    fun aPlaceIsShownToAboutAHundredMetres() {
        assertEquals("51.507 N, 0.128 W", ExifFormat.place(51.50735, -0.12776))
        assertEquals("33.869 S, 151.209 E", ExifFormat.place(-33.8688, 151.2093))
    }

    @Test
    fun onlyWhatThePhotoCarriesIsListed() {
        assertEquals(listOf("Size" to "4000 x 3000"), ExifFormat.lines(tags()))
        val all = ExifFormat.lines(tags(make = "Samsung", model = "SM-S938", date = "2026:11:30 14:05:09", lat = 14.5, lon = 121.0, description = "Beach", orientation = 6))
        assertEquals(listOf("Camera", "Taken", "Location", "Description", "Turned", "Size"), all.map { it.first })
        assertEquals("Samsung SM-S938", all.first().second)
    }

    @Test
    fun orientationsHaveWords() {
        assertEquals("Upright", ExifFormat.orientationLabel(1))
        assertEquals("Turned a quarter clockwise", ExifFormat.orientationLabel(6))
        assertEquals("Mirrored", ExifFormat.orientationLabel(2))
        assertEquals("Not set", ExifFormat.orientationLabel(0))
    }

    @Test
    fun theBeforeAndAfterCheckSaysWhatIsLeft() {
        assertTrue(ExifFormat.remains(tags(lat = 1.0, lon = 2.0)).contains("still has a location"))
        assertTrue(ExifFormat.remains(tags()).contains("no camera, date, place or description"))
        assertTrue(ExifFormat.remains(tags(make = "X", date = "2026:11:30 14:05:09")).contains("2 details: camera, taken"))
    }
}
