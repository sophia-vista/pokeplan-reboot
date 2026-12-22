package app.pokeplan.ui.gear

import app.pokeplan.core.pokemon.GearTool
import kotlin.math.abs

/** The group a tool sits in on Gear's first page, under Favourites. */
enum class ToolCategory(val label: String) {
    TIME_SUMS("Time and sums"),
    PICTURES("Pictures and sound"),
    AROUND("Around you"),
}

class ToolInfo(val tool: GearTool, val category: ToolCategory, val description: String, val keywords: List<String>) {
    /** The name under the tool's portrait, short enough for a quarter of the page. */
    val short: String get() = when (tool) {
        GearTool.WORLD_CLOCK -> "Clocks"
        GearTool.EVERYDAY -> "Sums"
        GearTool.IMAGES -> "Pictures"
        GearTool.GIF -> "GIF"
        GearTool.MEDIA -> "Video"
        GearTool.EXIF -> "Details"
        GearTool.COMPOSITION -> "Camera"
        GearTool.SOUND -> "Sound"
        GearTool.FLASHLIGHT -> "Light"
        GearTool.WAYPOINTS -> "Places"
        GearTool.QR -> "QR"
        GearTool.NETWORK -> "Network"
        GearTool.LOCKET -> "Locket"
        else -> tool.label
    }

    /** The species whose portrait stands for the tool. */
    val face: Int get() = when (tool) {
        GearTool.PICKER -> 35
        GearTool.TIMER -> 358
        GearTool.STOPWATCH -> 291
        GearTool.WORLD_CLOCK -> 163
        GearTool.COMPASS -> 22
        GearTool.LEVEL -> 437
        GearTool.WAYPOINTS -> 18
        GearTool.SOUND -> 295
        GearTool.FLASHLIGHT -> 181
        GearTool.IMAGES -> 235
        GearTool.GIF -> 132
        GearTool.MEDIA -> 233
        GearTool.EXIF -> 479
        GearTool.LOCKET -> 370
        GearTool.COMPOSITION -> 404
        else -> tool.signature.first()
    }
}

/** One shelf of the catalogue, in catalogue order. */
data class ToolGroup(val category: ToolCategory, val tools: List<ToolInfo>)

object ToolCatalog {
    /** How many recent tools Gear's Menu lists (favourites have their own row). */
    const val RECENTS_SHOWN = 3

    val all: List<ToolInfo> = listOf(
        ToolInfo(GearTool.CALCULATOR, ToolCategory.TIME_SUMS, "Sums with brackets and percentages, scientific functions, memory", listOf("calc", "math", "maths", "percent", "percentage", "tip", "sum", "add", "plus", "multiply", "sin", "cos", "sqrt", "scientific")),
        ToolInfo(GearTool.EVERYDAY, ToolCategory.TIME_SUMS, "Tip and split, percent, sale and tax, a loan, savings, trip cost", listOf("tip", "split", "bill", "restaurant", "discount", "sale", "tax", "vat", "loan", "mortgage", "interest", "savings", "fuel", "gas", "petrol", "trip", "percent")),
        ToolInfo(GearTool.CURRENCY, ToolCategory.TIME_SUMS, "Money at today's rates, offline, with travel costs", listOf("money", "exchange", "convert", "converter", "rate", "rates", "yen", "peso", "dollar", "euro", "usd", "php", "jpy", "forex", "travel", "fx", "cost")),
        ToolInfo(GearTool.UNITS, ToolCategory.TIME_SUMS, "Lengths, weights, cooking, temperature, data and more", listOf("convert", "converter", "lbs", "pounds", "kg", "miles", "km", "feet", "inches", "temperature", "celsius", "fahrenheit", "cup", "oven", "weight", "length", "area", "volume", "speed", "mbps", "bytes")),
        ToolInfo(GearTool.IMAGES, ToolCategory.PICTURES, "Change pictures to PNG, JPEG or WebP and make them smaller, on the phone", listOf("image", "photo", "picture", "png", "jpg", "jpeg", "webp", "heic", "resize", "compress", "convert", "converter", "shrink", "smaller", "format")),
        ToolInfo(GearTool.GIF, ToolCategory.PICTURES, "Turn pictures or a video clip into a looping animated GIF", listOf("gif", "animation", "animated", "loop", "meme", "slideshow", "photo", "picture", "image", "frames", "flipbook", "video", "clip", "movie", "mp4", "screen recording")),
        ToolInfo(GearTool.MEDIA, ToolCategory.PICTURES, "Convert, trim and shrink a video or audio file, including AVI, or make a GIF from it", listOf("video", "audio", "avi", "mp4", "mkv", "mov", "m4a", "wav", "flac", "mp3", "movie", "clip", "trim", "cut", "compress", "extract", "convert", "converter", "ffmpeg", "mute", "rotate", "speed", "gif")),
        ToolInfo(GearTool.EXIF, ToolCategory.PICTURES, "See what a photo says about itself, and remove its location or change its details in a copy", listOf("exif", "metadata", "location", "gps", "privacy", "photo", "picture", "image", "date", "camera", "strip", "remove", "geotag", "details", "info")),
        ToolInfo(GearTool.LOCKET, ToolCategory.PICTURES, "Temporary: copy your Locket photos with the date and time they were taken (reads Locket's screen)", listOf("locket", "photo", "picture", "image", "date", "time", "metadata", "rename", "download", "copy", "backup", "widget", "exif")),
        ToolInfo(GearTool.TIMER, ToolCategory.TIME_SUMS, "Several timers that ring even when the app is closed", listOf("countdown", "alarm", "cooking", "egg", "tea", "remind", "minutes")),
        ToolInfo(GearTool.STOPWATCH, ToolCategory.TIME_SUMS, "Time something, with laps", listOf("laps", "lap", "race", "split", "timing", "run")),
        ToolInfo(GearTool.WORLD_CLOCK, ToolCategory.TIME_SUMS, "The time in other places, a time converted, and date sums", listOf("time zone", "timezone", "zone", "tokyo", "london", "new york", "utc", "gmt", "date", "days", "countdown", "difference", "jet lag", "meeting")),
        ToolInfo(GearTool.FLASHLIGHT, ToolCategory.AROUND, "The phone's torch, a screen light and an SOS signal", listOf("torch", "light", "lamp", "night", "dark", "sos", "red", "screen light")),
        ToolInfo(GearTool.PICKER, ToolCategory.TIME_SUMS, "Pick from your list, with weights, or toss a coin and roll dice", listOf("flip", "toss", "heads", "tails", "dice", "die", "roll", "d20", "d6", "coin", "choose", "decide", "random", "list", "dinner", "who", "draw", "shuffle", "lottery", "eat")),
        ToolInfo(GearTool.WAYPOINTS, ToolCategory.AROUND, "Save where you are and see how far and which way it is", listOf("gps", "location", "place", "park", "car", "parked", "find", "way back", "coordinates", "latitude", "map", "hike", "trail")),
        ToolInfo(GearTool.QR, ToolCategory.AROUND, "Make a QR code from text, or scan one with the camera", listOf("qr", "barcode", "scan", "scanner", "camera", "wifi", "link", "share", "code")),
        ToolInfo(GearTool.COMPOSITION, ToolCategory.PICTURES, "A camera with composition guides over the view: thirds, triangles, spiral, flat lay and more", listOf("camera", "photo", "picture", "composition", "guide", "grid", "thirds", "rule of thirds", "golden ratio", "spiral", "triangle", "diagonal", "symmetry", "food", "flat lay", "framing", "viewfinder", "shoot", "selfie", "cafe")),
        ToolInfo(GearTool.NETWORK, ToolCategory.AROUND, "How you are connected and how quickly the internet answers", listOf("wifi", "wi-fi", "internet", "connection", "speed", "ping", "latency", "online", "signal", "mobile data", "network")),
        ToolInfo(GearTool.COMPASS, ToolCategory.AROUND, "Which way you are facing, from the magnetic sensor", listOf("direction", "north", "heading", "bearing", "magnetic", "navigate", "sensor")),
        ToolInfo(GearTool.LEVEL, ToolCategory.AROUND, "How far from flat the phone lies, in degrees", listOf("flat", "tilt", "spirit level", "bubble", "angle", "incline", "slope", "sensor", "shelf", "picture")),
        ToolInfo(GearTool.SOUND, ToolCategory.PICTURES, "How loud it is around you, and the pitch of a sound", listOf("noise", "decibel", "db", "loud", "microphone", "mic", "pitch", "tuner", "note", "frequency", "hearing")),
    )

    fun info(tool: GearTool): ToolInfo = all.first { it.tool == tool }

    /** Always the first two keys of the page (GEAR, "Finding a tool"). */
    val PINNED = listOf(GearTool.UNITS, GearTool.CURRENCY)

    /** The first row or rows of the page: Units, Currency, then the starred tools. */
    fun top(favorites: List<String>): List<ToolInfo> = (PINNED.map { info(it) } + favorites(favorites)).distinctBy { it.tool }

    /** The catalogue as groups, in [ToolCategory] order; [category] narrows it to one group. Empty groups are left out. */
    fun groups(category: ToolCategory? = null): List<ToolGroup> = ToolCategory.entries.mapNotNull { c ->
        if (category != null && c != category) return@mapNotNull null
        all.filter { it.category == c }.takeIf { it.isNotEmpty() }?.let { ToolGroup(c, it) }
    }

    /** Favourites in the order the person put them in; unknown saved names are skipped. */
    fun favorites(names: List<String>): List<ToolInfo> = names.mapNotNull { name -> all.firstOrNull { it.tool.name == name } }

    /** Recently used tools newest first, without the favourites (their own strip already shows them). */
    fun recents(names: List<String>, favorites: List<String> = emptyList(), limit: Int = RECENTS_SHOWN): List<ToolInfo> =
        names.filter { it !in favorites }.mapNotNull { name -> all.firstOrNull { it.tool.name == name } }.distinctBy { it.tool }.take(limit)

    fun search(query: String, favorites: List<String> = emptyList(), recents: List<String> = emptyList()): List<ToolInfo> {
        val q = query.trim().lowercase()
        fun bonus(t: ToolInfo) = (if (t.tool.name in favorites) 10 else 0) + (if (t.tool.name in recents) 5 - recents.indexOf(t.tool.name).coerceAtMost(4) else 0)
        if (q.isEmpty()) return all.sortedByDescending { bonus(it) }
        return all.map { t ->
            val names = listOf(t.tool.label.lowercase(), t.category.label.lowercase()) + t.keywords
            val score = names.maxOf { n -> match(q, n) }
            val desc = if (t.description.lowercase().contains(q) && q.length >= 3) 15 else 0
            (maxOf(score, desc) * 100 + bonus(t)) to t
        }.filter { it.first >= 100 }.sortedByDescending { it.first }.map { it.second }
    }

    private fun match(q: String, n: String): Int = when {
        n == q -> 100
        n.startsWith(q) -> 60
        q.length >= 2 && n.contains(q) -> 40
        q.length >= 4 && n.split(' ').any { w -> w.length >= 4 && withinOne(q, w) } -> 20
        else -> 0
    }

    private fun withinOne(a: String, b: String): Boolean {
        if (abs(a.length - b.length) > 1) return false
        var i = 0; var j = 0; var edits = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) { i++; j++; continue }
            if (++edits > 1) return false
            when { a.length > b.length -> i++; a.length < b.length -> j++; else -> { i++; j++ } }
        }
        return edits + (a.length - i) + (b.length - j) <= 1
    }
}
