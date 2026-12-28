package app.pokeplan.reminders

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import app.pokeplan.app.gear.WakeAlarms
import app.pokeplan.app.gear.WakeRing
import app.pokeplan.platform.WakeRinger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

class WakeService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var ringer: WakeRinger? = null
    private var lock: PowerManager.WakeLock? = null
    private val runOut = Runnable {
        WakeClock.ranOut(this, now.value)
        end()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val rings = decode(intent?.getStringExtra(EXTRA_RINGS))
        if (rings.isEmpty()) {
            if (now.value.isEmpty()) stopSelf()
            return START_NOT_STICKY
        }
        show(rings)
        val left = WakeAlarms.RING_MILLIS + WakeAlarms.LATE_MILLIS - (System.currentTimeMillis() - rings.first().at)
        if (left <= 0) {
            now.value = rings
            runOut.run()
            return START_NOT_STICKY
        }
        WakeClock.clearNote(this)
        now.value = rings
        handler.removeCallbacks(runOut)
        handler.postDelayed(runOut, minOf(left, WakeAlarms.RING_MILLIS))
        lock?.takeIf { it.isHeld }?.release()
        lock = getSystemService(PowerManager::class.java)?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pokelife:wake")?.apply { setReferenceCounted(false); acquire(WakeAlarms.RING_MILLIS + 5_000) }
        ringer?.stop()
        ringer = WakeRinger(this, rings.first().shelved, vibrate = rings.any { it.alarm.vibrate }).also { it.start() }
        return START_REDELIVER_INTENT
    }

    private fun show(rings: List<WakeRing>) {
        val notification = WakeClock.ringNotification(this, rings)
        when {
            Build.VERSION.SDK_INT < 34 -> startForeground(WakeClock.RING_ID, notification)
            Alarms.canSetExact(this) -> startForeground(WakeClock.RING_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED)
            else -> startForeground(WakeClock.RING_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        }
    }

    private fun end() {
        now.value = emptyList()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(runOut)
        ringer?.stop()
        ringer = null
        lock?.takeIf { it.isHeld }?.release()
        now.value = emptyList()
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_RINGS = "rings"
        private val now: MutableStateFlow<List<WakeRing>> = MutableStateFlow(emptyList())
        val ringing: StateFlow<List<WakeRing>> get() = now

        private val rings = ListSerializer(WakeRing.serializer())
        private val json = Json { ignoreUnknownKeys = true }
        private fun decode(text: String?): List<WakeRing> = text?.let { runCatching { json.decodeFromString(rings, it) }.getOrNull() }.orEmpty()

        fun ring(context: Context, list: List<WakeRing>) {
            val both = list + now.value.filter { old -> list.none { it.alarm.id == old.alarm.id } }
            try {
                context.startForegroundService(Intent(context, WakeService::class.java).putExtra(EXTRA_RINGS, json.encodeToString(rings, both)))
            } catch (e: RuntimeException) {
                android.util.Log.w("WakeService", "the phone refused the ring service; the notification rings instead: ${e.javaClass.simpleName}")
                now.value = both
                notifySafely(context, WakeClock.RING_ID, WakeClock.ringNotification(context, both, backup = true))
            }
        }

        fun stop(context: Context) {
            now.value = emptyList()
            context.stopService(Intent(context, WakeService::class.java))
            context.getSystemService(NotificationManager::class.java)?.cancel(WakeClock.RING_ID)
        }

        fun snooze(context: Context) {
            val list = now.value
            stop(context)
            WakeClock.snooze(context, list)
        }
    }
}
