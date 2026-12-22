package app.pokeplan.capture

import android.content.Context
import app.pokeplan.mint.CaptureChannel
import app.pokeplan.mint.CaptureSource
import app.pokeplan.mint.CaptureText
import app.pokeplan.mint.MintCapture
import app.pokeplan.mintStore
import app.pokeplan.widgetStore
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.util.concurrent.Executors

internal object AlertReader {
    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "mint-capture").apply { isDaemon = true } }

    fun read(
        context: Context, source: CaptureSource, channel: CaptureChannel, title: String, text: String, atMillis: Long,
        appLabel: String = "", packageName: String = "",
    ) {
        val app = context.applicationContext
        worker.execute { readNow(app, source, channel, title, text, atMillis, appLabel, packageName) }
    }

    fun readNow(
        context: Context, source: CaptureSource, channel: CaptureChannel, title: String, text: String, atMillis: Long,
        appLabel: String = "", packageName: String = "",
    ) {
        try {
            if (title.isBlank() && text.isBlank()) return
            if (text.length > RAW_LIMIT || title.length > RAW_LIMIT) return
            val mint = runCatching { mintStore(context, widgetStore(context)) }.getOrNull() ?: return
            val settings = mint.data.settings
            val wanted = when (channel) {
                CaptureChannel.NOTIFICATION -> settings.captureNotifications
                CaptureChannel.MESSAGE -> settings.captureMessages
            }
            if (!wanted) return
            val day = Instant.fromEpochMilliseconds(atMillis).toLocalDateTime(TimeZone.currentSystemDefault()).date
            val candidate = MintCapture.parse(CaptureText(channel, source, atMillis, day, title, text, appLabel, packageName), settings.currency) ?: return
            val waiting = MintCaptureBox.add(context, listOf(candidate))
            if (waiting > 0) MintAlertNotification.show(context, waiting)
        } catch (e: Exception) {
        }
    }

    private const val RAW_LIMIT = 4_000
}
