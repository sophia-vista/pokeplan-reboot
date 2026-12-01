package app.pokeplan.app.platform

/** One thing visible on a screen of another app: its words, its description for screen readers, its id, its kind, whether it can be tapped or scrolled, and where it is (`left,top,right,bottom`). */
class LocketNode(
    val text: String,
    val description: String,
    val id: String,
    val kind: String,
    val clickable: Boolean,
    val scrollable: Boolean,
    val bounds: String,
)

/** What the phone could read from one screen of the Locket app (GEAR 5.23, stage 1). [gestures] is whether the screen-reading service may tap and swipe on this phone. */
class LocketReading(val app: String, val nodes: List<LocketNode>, val gestures: Boolean) {
    /** The date and time the screen shows, if it shows both. */
    val found: LocketDates.Found? = LocketDates.find(nodes.flatMap { listOf(it.text, it.description) })
}

/** The state of the Locket Photo Dater's phone side. [waiting] is the seconds left before the next reading, 0 when none is waiting. */
class LocketState(
    val appLabel: String?,
    val appPackage: String?,
    val screenReading: Boolean,
    val canSwitchItself: Boolean,
    val waiting: Int,
)

/** Where a run of the copy loop stands (GEAR 5.23, stage 2): [copied] new dated copies, [duplicates] photos that were already there, [message] what it is doing or why it stopped, [last] the file name it saved last, [skipped] the photos it could not copy and went on from (their date, time and why). */
class LocketRun(val running: Boolean, val copied: Int, val duplicates: Int, val message: String, val last: String, val skipped: List<String> = emptyList(), val report: List<String> = emptyList())

/**
 * The phone side of the Locket Photo Dater (GEAR 5.23, temporary). It reads the Locket app's own screen through an accessibility service
 * limited to that one app, only after the person asks, and keeps what it read in memory until [clear]. Nothing is logged, stored or sent.
 */
interface LocketProbe {
    fun state(): LocketState

    /** Switches the screen-reading service on when this app is allowed to; otherwise the message says what to do by hand. Null means it is on. */
    fun turnOn(done: (String?) -> Unit)

    fun turnOff()

    /** Opens the phone's Accessibility settings, where the service is switched on by hand. */
    fun openScreenReadingSettings()

    /** Opens Locket and, [afterSeconds] later, reads whichever Locket screen is showing. The reading is kept (see [readings]); the message is null when it worked. */
    fun read(afterSeconds: Int, done: (String?) -> Unit)

    /** Whether the phone's photo permission is given; the copy loop needs it to find the picture Locket just downloaded. */
    fun photoAccess(): Boolean

    fun askPhotoAccess(done: (Boolean) -> Unit)

    /**
     * Starts the copy loop from the photo open in Locket: opens Locket, then for each photo downloads it and saves a dated copy, then swipes on.
     * [limit] is how many photos at most (0 for all); [swipeRight] is the direction of the swipe that shows the next photo. The message is null once it has started.
     */
    fun start(limit: Int, swipeRight: Boolean, done: (String?) -> Unit)

    fun stop()

    /** Fixes the file dates of the copies already saved, from the date taken written in each (the gallery sorts by them). The outcome shows in [run]. */
    fun redate()

    /** Lists what each date says on the newest saved copies, in [run]'s report, so it is clear which dates took the capture time. */
    fun report()

    fun run(): LocketRun

    /** Up to four readings, newest first. */
    fun readings(): List<LocketReading>

    fun clear()
}

/** Reads the date and time off Locket's photo screen: "2026" and "December 1st" above the photo, "9:58 PM" below it. */
object LocketDates {
    /** [year] is null when the screen shows none. [hour] is 0 to 23. */
    data class Found(val year: Int?, val month: Int, val day: Int, val hour: Int, val minute: Int) {
        /** `2026-12-01`, or `????-12-01` when no year was on the screen. */
        val date: String get() = "${year?.toString() ?: "????"}-${two(month)}-${two(day)}"
        val time: String get() = "${two(hour)}:${two(minute)}"
        private fun two(n: Int) = n.toString().padStart(2, '0')
    }

    private val months = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
    private val monthDay = Regex("""(?i)\b(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\.?\s+(\d{1,2})(?:st|nd|rd|th)?\b""")
    private val clockAmPm = Regex("""(?i)\b(\d{1,2}):(\d{2})\s*([ap])\.?m\.?""")
    private val clock24 = Regex("""\b([01]?\d|2[0-3]):([0-5]\d)\b""")
    private val yearOnly = Regex("""^\s*((?:19|20)\d{2})\s*$""")
    private val yearInside = Regex("""\b((?:19|20)\d{2})\b""")

    /** [texts] are the words and descriptions on the screen, in any order. A year on a line of its own wins over one inside a caption. */
    fun find(texts: List<String>): Found? {
        val lines = texts.map { it.trim() }.filter { it.isNotEmpty() }
        var month = 0; var day = 0; var sameLine: String? = null
        for (line in lines) {
            val m = monthDay.find(line) ?: continue
            val d = m.groupValues[2].toInt()
            val mo = months.indexOf(m.groupValues[1].lowercase()) + 1
            if (mo == 0 || d !in 1..daysIn(mo)) continue
            month = mo; day = d; sameLine = line
            break
        }
        if (month == 0) return null
        var hour = -1; var minute = 0
        for (line in lines) {
            val m = clockAmPm.find(line)
            if (m != null) {
                val h = m.groupValues[1].toInt()
                if (h !in 1..12) continue
                hour = h % 12 + if (m.groupValues[3].lowercase() == "p") 12 else 0
                minute = m.groupValues[2].toInt()
                break
            }
        }
        if (hour < 0) for (line in lines) {
            val m = clock24.find(line) ?: continue
            hour = m.groupValues[1].toInt(); minute = m.groupValues[2].toInt()
            break
        }
        if (hour < 0 || minute !in 0..59) return null
        val year = lines.firstNotNullOfOrNull { yearOnly.find(it)?.groupValues?.get(1)?.toInt() }
            ?: sameLine?.let { l -> yearInside.find(l)?.groupValues?.get(1)?.toInt() }
        return Found(year, month, day, hour, minute)
    }

    /** The days in [month], counting February as 29 because the year may not be known. */
    private fun daysIn(month: Int) = when (month) { 2 -> 29; 4, 6, 9, 11 -> 30; else -> 31 }
}
