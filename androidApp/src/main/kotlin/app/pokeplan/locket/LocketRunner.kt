package app.pokeplan.locket

import android.content.ContentUris
import android.content.ContentValues
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import app.pokeplan.app.platform.LocketDates
import app.pokeplan.app.platform.LocketReading
import app.pokeplan.app.platform.LocketRun
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.Executor

/**
 * The copy loop of the Locket Photo Dater (GEAR 5.23, stage 2). For each photo open in Locket it reads the date and time off the screen, taps share and
 * Download, takes the picture Android just saved, writes a dated copy into Pictures/Locket-dated and swipes to the next photo. It stops, and says why, at
 * anything it did not expect; it never carries on and mislabels a photo. Runs inside [LocketService] so it keeps going while Locket is in front.
 */
internal class LocketRunner(private val service: LocketService) {
    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Executor { handler.post(it) }.asCoroutineDispatcher())
    private var job: Job? = null
    private var lock: PowerManager.WakeLock? = null
    private var copied = 0
    private var duplicates = 0
    private var last = ""
    private val skipped = ArrayList<String>()

    @Volatile var state = LocketRun(false, 0, 0, "", "")
        private set

    fun start(pkg: String, limit: Int, swipeRight: Boolean) {
        if (job?.isActive == true) return
        copied = 0; duplicates = 0; last = ""; skipped.clear()
        say("Opening Locket")
        job = scope.launch {
            try {
                begin()
                loop(pkg, limit, swipeRight)
            } catch (e: CancellationException) {
                stopWith("Stopped by you.")
                throw e
            } catch (e: Exception) {
                stopWith("Stopped: something unexpected happened (${e.javaClass.simpleName}).")
            } finally {
                end()
            }
        }
    }

    fun stop() { job?.cancel() }

    private fun say(m: String) { state = LocketRun(true, copied, duplicates, m, last, skipped.toList()) }

    private fun stopWith(m: String) { state = LocketRun(false, copied, duplicates, m, last, skipped.toList()) }

    @Suppress("DEPRECATION")
    private fun begin() {
        val power = service.getSystemService(PowerManager::class.java)
        lock = power?.newWakeLock(PowerManager.SCREEN_DIM_WAKE_LOCK or PowerManager.ON_AFTER_RELEASE, "pokeplan:locket")?.apply { acquire(MAX_RUN_MS) }
    }

    private fun end() {
        runCatching { lock?.takeIf { it.isHeld }?.release() }
        lock = null
        service.narrow(null)
        if (state.running) stopWith("Stopped.")
    }

    private suspend fun loop(pkg: String, limit: Int, swipeRight: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return stopWith("Saving needs Android 10 or newer.")
        service.narrow(pkg)
        val seen = HashSet<Long>()
        delay(OPEN_MS)
        var screen = waitFor(pkg, 4000) { it.found != null }
            ?: return stopWith("Locket's photo screen is not showing. Open a photo in Locket, then start again.")
        var photos = 0
        var inARow = 0
        while (true) {
            val found = screen.found ?: return stopWith("No date and time on this screen, so nothing more was copied.")
            say("Photo ${photos + 1}: ${found.date} ${found.time}, downloading")
            val problem = copyOne(pkg, found, seen)
            if (problem != null) {
                skipped += "${found.date} ${found.time}: $problem"
                if (++inARow >= MAX_IN_A_ROW) return stopWith("Stopped: $MAX_IN_A_ROW photos in a row could not be copied (last: $problem).")
            } else inARow = 0
            say("Photo ${photos + 1}: ${if (problem == null) "saved" else "skipped"}, closing the menu")
            screen = backToPhoto(pkg) ?: return stopWith("Locket's photo screen did not come back after ${if (problem == null) "the download" else "a photo that failed"}, so the run stopped there.")
            if (problem == null) {
                // Locket turns the share button into a check for a moment after a download; let it turn back before the next photo.
                delay(AFTER_DOWNLOAD_MS)
                screen = waitFor(pkg, 3000) { it.found != null } ?: return stopWith("Locket's photo screen did not settle after the download.")
            }
            photos++
            if (limit > 0 && photos >= limit) return stopWith("Done: $photos photos.")
            if (photos >= HARD_CAP) return stopWith("Stopped at $HARD_CAP photos.")
            val before = signature(screen)
            say("Photo $photos done, swiping on")
            var moved: LocketReading? = null
            for (attempt in 0 until 2) {
                if (!service.swipe(if (swipeRight) 0.2f else 0.8f, if (swipeRight) 0.8f else 0.2f)) return stopWith("The swipe was refused by the phone.")
                moved = waitFor(pkg, 3500) { it.found != null && signature(it) != before }?.let { settle(pkg, it) }
                if (moved != null) break
            }
            screen = moved ?: return stopWith("Finished: the photo did not change after swiping, so this is the end in that direction. $photos photos.")
        }
    }

    /** Copies the photo showing. Null when it was saved or was already there; otherwise why it was not copied (the run skips it and goes on). */
    private suspend fun copyOne(pkg: String, found: LocketDates.Found, seen: MutableSet<Long>): String? {
        if (found.year == null) return "the screen shows no year"
        val since = System.currentTimeMillis()
        if (!service.tapShare(pkg)) return "the share button was not found"
        delay(SHEET_MS)
        if (!tapWhenShown(pkg, "Download", 4000)) return "the Download button did not appear"
        val picture = withContext(Dispatchers.IO) { awaitPicture(since, seen) } ?: return "no new picture appeared after Download (is photo access set to allow all?)"
        seen += picture
        return when (val r = withContext(Dispatchers.IO) { save(picture, found) }) {
            is Saved -> { copied++; last = r.name; null }
            Duplicate -> { duplicates++; null }
            is Failed -> r.why
        }
    }

    /** The photo screen again after a download or a failure: closes the menu if it is still open, and goes Back once if that was not enough. Null when it did not come back. */
    private suspend fun backToPhoto(pkg: String): LocketReading? {
        service.snapshot(pkg)?.takeIf { it.found != null }?.let { return it }
        service.tapLabel(pkg, "Cancel")
        waitFor(pkg, 3000) { it.found != null }?.let { return it }
        service.back()
        return waitFor(pkg, 3000) { it.found != null }
    }

    /** Everything on the screen that is not a plain container: the texts, descriptions and places of the photo's date, time, caption and thumbnails. */
    private fun signature(r: LocketReading): String = r.nodes.filter { it.kind != "ViewGroup" }.joinToString("|") { "${it.text}~${it.description}~${it.bounds}" }

    private suspend fun waitFor(pkg: String, ms: Long, until: (LocketReading) -> Boolean): LocketReading? {
        var waited = 0L
        while (waited <= ms) {
            service.snapshot(pkg)?.let { if (until(it)) return it }
            delay(POLL_MS); waited += POLL_MS
        }
        return null
    }

    /** Waits for the screen to stop changing after a swipe, then returns it. */
    private suspend fun settle(pkg: String, first: LocketReading): LocketReading {
        var now = first
        repeat(6) {
            delay(400)
            val again = service.snapshot(pkg) ?: return now
            if (signature(again) == signature(now)) return again
            now = again
        }
        return now
    }

    private suspend fun tapWhenShown(pkg: String, label: String, ms: Long): Boolean {
        var waited = 0L
        while (waited <= ms) {
            if (service.tapLabel(pkg, label)) return true
            delay(POLL_MS); waited += POLL_MS
        }
        return false
    }

    /** The newest picture Android added since [since], outside the output folder and not one already taken in this run; waits up to 10 seconds for it. */
    private suspend fun awaitPicture(since: Long, seen: Set<Long>): Long? {
        repeat(20) {
            newest(since, seen)?.let { return it }
            delay(500)
        }
        return null
    }

    private fun newest(since: Long, seen: Set<Long>): Long? {
        val projection = arrayOf(MediaStore.Images.Media._ID, MediaStore.MediaColumns.RELATIVE_PATH)
        service.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, projection, "${MediaStore.MediaColumns.DATE_ADDED} >= ?", arrayOf((since / 1000 - 2).toString()),
            "${MediaStore.MediaColumns.DATE_ADDED} DESC",
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                if (id in seen || c.getString(1).orEmpty().startsWith(OUT)) continue
                return id
            }
        }
        return null
    }

    private sealed interface Outcome
    private class Saved(val name: String) : Outcome
    private object Duplicate : Outcome
    private class Failed(val why: String) : Outcome

    /** Copies picture [id] into Pictures/Locket-dated with the screen's date and time written in (EXIF and the gallery's date taken) and a name made from them. */
    private fun save(id: Long, f: LocketDates.Found): Outcome {
        val cr = service.contentResolver
        val source = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
        val mime = cr.getType(source).orEmpty()
        val ext = WRITABLE[mime]
        val dir = File(service.cacheDir, "locket").apply { mkdirs() }
        dir.listFiles()?.forEach { if (System.currentTimeMillis() - it.lastModified() > STALE_MS) it.delete() }
        val tmp = File(dir, "photo-${System.nanoTime()}.${ext ?: "bin"}")
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            val opened = cr.openInputStream(source)?.use { input ->
                tmp.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) { val n = input.read(buffer); if (n < 0) break; digest.update(buffer, 0, n); out.write(buffer, 0, n) }
                }
                true
            } ?: false
            if (!opened) return Failed("The downloaded picture could not be opened.")
            val uid = digest.digest().take(8).joinToString("") { "%02x".format(it) }
            val millis = Calendar.getInstance().apply { clear(); set(f.year!!, f.month - 1, f.day, f.hour, f.minute, 0) }.timeInMillis
            if (ext != null) {
                val stamp = "%04d:%02d:%02d %02d:%02d:00".format(f.year, f.month, f.day, f.hour, f.minute)
                val offset = TimeZone.getDefault().getOffset(millis) / 60000
                val zone = "%s%02d:%02d".format(if (offset < 0) "-" else "+", Math.abs(offset) / 60, Math.abs(offset) % 60)
                val e = ExifInterface(tmp.absolutePath)
                listOf(ExifInterface.TAG_DATETIME_ORIGINAL, ExifInterface.TAG_DATETIME, ExifInterface.TAG_DATETIME_DIGITIZED).forEach { e.setAttribute(it, stamp) }
                listOf(ExifInterface.TAG_OFFSET_TIME_ORIGINAL, ExifInterface.TAG_OFFSET_TIME, ExifInterface.TAG_OFFSET_TIME_DIGITIZED).forEach { e.setAttribute(it, zone) }
                e.setAttribute(ExifInterface.TAG_IMAGE_UNIQUE_ID, uid)
                e.saveAttributes()
            }
            val outExt = ext ?: mime.substringAfter('/', "jpg").ifBlank { "jpg" }
            val base = "${f.date}_${f.time.replace(':', '-')}_locket"
            var n = 1
            while (n <= 50) {
                val name = if (n == 1) "$base.$outExt" else "${base}_$n.$outExt"
                val existing = existingId(name) ?: return insert(tmp, name, mime, millis)
                if (ext != null && uidOf(existing) == uid) return Duplicate
                n++
            }
            return Failed("Too many photos share the minute ${f.date} ${f.time}.")
        } catch (e: Exception) {
            return Failed("The copy could not be saved (${e.javaClass.simpleName}).")
        } finally {
            tmp.delete()
        }
    }

    /**
     * Gives the saved copy the capture time in every date an app may set: the gallery's date added, date taken and date modified, then the file's own modified
     * time, and has Android re-read it (Samsung Gallery sorts by the file's dates, not the date taken inside the picture). Each is tried on its own, since
     * Android may refuse one (the date added is normally the system's) without stopping the rest; [report] shows which stuck.
     */
    private fun stamp(uri: Uri, mime: String, millis: Long) {
        val resolver = service.contentResolver
        listOf(MediaStore.MediaColumns.DATE_ADDED to millis / 1000, MediaStore.Images.Media.DATE_TAKEN to millis, MediaStore.MediaColumns.DATE_MODIFIED to millis / 1000).forEach { (column, value) ->
            runCatching { resolver.update(uri, ContentValues().apply { put(column, value) }, null, null) }
        }
        val path = runCatching { resolver.query(uri, arrayOf(MediaStore.MediaColumns.DATA), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null } }.getOrNull()
        val set = path != null && runCatching { File(path).setLastModified(millis) }.getOrDefault(false)
        if (set) runCatching { MediaScannerConnection.scanFile(service, arrayOf(path), arrayOf(mime.ifBlank { "image/jpeg" }), null) }
    }

    /** Lists what each date says on the newest copies in Pictures/Locket-dated, so it is clear which ones took the capture time. */
    fun report() {
        if (job?.isActive == true) return
        job = scope.launch {
            val lines = withContext(Dispatchers.IO) { reportLines() }
            state = LocketRun(false, 0, 0, if (lines.isEmpty()) "No copies found in Pictures/Locket-dated." else "The dates on the ${lines.size} newest copies:", "", report = lines)
        }
    }

    private fun reportLines(): List<String> {
        val resolver = service.contentResolver
        val out = ArrayList<String>()
        val format = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
        fun at(ms: Long) = if (ms <= 0) "none" else format.format(java.util.Date(ms))
        val columns = arrayOf(MediaStore.Images.Media._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.Images.Media.DATE_TAKEN, MediaStore.MediaColumns.DATE_MODIFIED, MediaStore.MediaColumns.DATE_ADDED, MediaStore.MediaColumns.DATA)
        resolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, columns, "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?", arrayOf("$OUT%"), "${MediaStore.Images.Media._ID} DESC")?.use { c ->
            while (c.moveToNext() && out.size < 4 * 5) {
                val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, c.getLong(0))
                val exif = runCatching { resolver.openInputStream(uri)?.use { ExifInterface(it).getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) } }.getOrNull() ?: "none"
                val file = c.getString(5)?.let { runCatching { File(it).lastModified() }.getOrDefault(0L) } ?: 0L
                out += c.getString(1).orEmpty()
                out += "  picture says taken: $exif"
                out += "  gallery taken: ${at(c.getLong(2))}"
                out += "  gallery modified: ${at(c.getLong(3) * 1000)}, added: ${at(c.getLong(4) * 1000)}"
                out += "  file time: ${at(file)}"
            }
        }
        return out
    }

    /** Fixes the file dates of the copies already saved in Pictures/Locket-dated, from the date taken written in each one. Reports how many it changed. */
    fun redate() {
        if (job?.isActive == true) return
        copied = 0; duplicates = 0; last = ""; skipped.clear()
        say("Fixing the dates of the copies already saved")
        job = scope.launch {
            try {
                val fixed = withContext(Dispatchers.IO) { redateAll() }
                state = LocketRun(false, 0, 0, "Fixed the file dates of $fixed copies. If your gallery still orders them by when they were added, sort by date taken in a gallery that offers it.", "")
            } catch (e: CancellationException) {
                stopWith("Stopped by you."); throw e
            } catch (e: Exception) {
                stopWith("Stopped: something unexpected happened (${e.javaClass.simpleName}).")
            }
        }
    }

    private fun redateAll(): Int {
        val resolver = service.contentResolver
        var fixed = 0
        resolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, arrayOf(MediaStore.Images.Media._ID), "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?", arrayOf("$OUT%"), null,
        )?.use { c ->
            while (c.moveToNext()) {
                val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, c.getLong(0))
                val taken = runCatching { resolver.openInputStream(uri)?.use { ExifInterface(it).getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) } }.getOrNull() ?: continue
                val m = Regex("""(\d{4}):(\d{2}):(\d{2}) (\d{2}):(\d{2}):(\d{2})""").find(taken)?.groupValues?.drop(1)?.map { it.toInt() } ?: continue
                val millis = Calendar.getInstance().apply { clear(); set(m[0], m[1] - 1, m[2], m[3], m[4], m[5]) }.timeInMillis
                stamp(uri, resolver.getType(uri).orEmpty(), millis)
                fixed++
            }
        }
        return fixed
    }

    private fun existingId(name: String): Long? = service.contentResolver.query(
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, arrayOf(MediaStore.Images.Media._ID),
        "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?", arrayOf(name, "$OUT%"), null,
    )?.use { c -> if (c.moveToFirst()) c.getLong(0) else null }

    private fun uidOf(id: Long): String? = runCatching {
        service.contentResolver.openInputStream(ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id))?.use { ExifInterface(it).getAttribute(ExifInterface.TAG_IMAGE_UNIQUE_ID) }
    }.getOrNull()

    private fun insert(file: File, name: String, mime: String, takenMillis: Long): Outcome {
        val resolver = service.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, mime.ifBlank { "image/jpeg" })
            put(MediaStore.Images.Media.RELATIVE_PATH, OUT)
            put(MediaStore.Images.Media.DATE_TAKEN, takenMillis)
            put(MediaStore.MediaColumns.DATE_ADDED, takenMillis / 1000)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri: Uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return Failed("The copy could not be saved.")
        return try {
            resolver.openOutputStream(uri)?.use { sink -> file.inputStream().use { it.copyTo(sink) } } ?: error("no stream")
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            stamp(uri, mime, takenMillis)
            Saved(name)
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            Failed("The copy could not be saved (${e.javaClass.simpleName}).")
        }
    }

    private companion object {
        const val OUT = "Pictures/Locket-dated"
        const val OPEN_MS = 2500L
        const val SHEET_MS = 600L
        const val AFTER_DOWNLOAD_MS = 1500L
        const val POLL_MS = 300L
        const val HARD_CAP = 5000
        const val MAX_IN_A_ROW = 3
        const val MAX_RUN_MS = 3 * 60 * 60 * 1000L
        const val STALE_MS = 60 * 60 * 1000L
        val WRITABLE = mapOf("image/jpeg" to "jpg", "image/png" to "png", "image/webp" to "webp")
    }
}
