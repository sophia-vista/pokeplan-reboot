package app.pokeplan.reminders

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.UserManager
import app.pokeplan.MainActivity
import app.pokeplan.WakeActivity
import app.pokeplan.app.gear.WakeAlarms
import app.pokeplan.app.gear.WakeRing
import app.pokeplan.app.gear.WakeShelf
import app.pokeplan.app.gear.alarmsSettle
import app.pokeplan.plan.toLocalDateTime
import app.pokeplan.ui.Place
import app.pokeplan.widgetStore
import kotlinx.datetime.TimeZone

object WakeClock {
    private const val PREFS = "wake_clock"
    private const val SHELF = "shelf"
    private const val FIRE_CODE = 0x3A1A
    private const val OPEN_CODE = 0x3A1B
    private const val STOP_CODE = 0x3A1C
    private const val SNOOZE_CODE = 0x3A1D
    private const val SCREEN_CODE = 0x3A1E
    private const val END_CODE = 0x3A1F
    const val RING_ID = 9131
    private const val NOTE_ID = 9132

    const val ACTION_FIRE = "app.pokeplan.wake.FIRE"
    const val ACTION_STOP = "app.pokeplan.wake.STOP"
    const val ACTION_SNOOZE = "app.pokeplan.wake.SNOOZE"
    const val ACTION_END = "app.pokeplan.wake.END_SNOOZE"

    private fun prefs(context: Context) = context.createDeviceProtectedStorageContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun shelf(context: Context): WakeShelf = WakeShelf.decode(prefs(context).getString(SHELF, null))

    @Synchronized
    private fun change(context: Context, update: (WakeShelf) -> WakeShelf): WakeShelf {
        val old = shelf(context)
        val next = update(old)
        if (next != old) prefs(context).edit().putString(SHELF, next.encode()).commit()
        schedule(context, next)
        return next
    }

    fun tick(context: Context) {
        val app = context.applicationContext
        var ringing = emptyList<WakeRing>()
        var missed = emptyList<WakeRing>()
        change(app) { old ->
            val tick = WakeAlarms.tick(old, System.currentTimeMillis(), TimeZone.currentSystemDefault())
            ringing = tick.ringing
            missed = tick.missed
            tick.shelf
        }
        if (missed.isNotEmpty()) missed(app, missed)
        if (ringing.isNotEmpty()) WakeService.ring(app, ringing)
    }

    fun sync(context: Context) {
        val app = context.applicationContext
        tick(app)
        if (!unlocked(app)) return
        val store = widgetStore(app)
        store.alarmsSettle()
        val shelf = change(app) { WakeAlarms.shelve(store.data, it) }
        if (shelf.snoozed.isEmpty()) clearNote(app)
    }

    fun unlocked(context: Context): Boolean = context.getSystemService(UserManager::class.java)?.isUserUnlocked != false

    fun snooze(context: Context, rings: List<WakeRing>) {
        val app = context.applicationContext
        val now = System.currentTimeMillis()
        val again = rings.filter { it.snoozesLeft > 0 }
        if (again.isEmpty()) return
        val shelf = change(app) { WakeAlarms.snooze(it, again, now) }
        val ids = again.map { it.alarm.id }
        val until = shelf.snoozed.filter { it.shelved.alarm.id in ids }.minOf { it.at }
        note(app, "Snoozed until ${clock(shelf, until)}", WakeAlarms.title(again), Notification.Action.Builder(null, "Stop", broadcast(app, END_CODE, ACTION_END)).build(), ongoing = true)
    }

    fun endSnooze(context: Context) {
        change(context.applicationContext) { shelf -> WakeAlarms.stop(shelf, shelf.snoozed.map { it.shelved.alarm.id }) }
        clearNote(context)
    }

    fun ranOut(context: Context, rings: List<WakeRing>) = note(context, "Alarm stopped", "${label(context, rings)} rang for 10 minutes.")

    private fun missed(context: Context, rings: List<WakeRing>) = note(context, "Missed alarm", label(context, rings))

    private fun label(context: Context, rings: List<WakeRing>): String = "${WakeAlarms.title(rings)}, ${clock(shelf(context), rings.first().at)}"

    fun clock(shelf: WakeShelf, atMillis: Long): String =
        shelf.display.time(atMillis.toLocalDateTime(TimeZone.currentSystemDefault()).time)

    private fun schedule(context: Context, shelf: WakeShelf) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val fire = broadcast(context, FIRE_CODE, ACTION_FIRE)
        val at = WakeAlarms.nextAt(shelf, System.currentTimeMillis(), TimeZone.currentSystemDefault())
        if (at == null) {
            alarms.cancel(fire)
            return
        }
        if (Alarms.canSetExact(context)) {
            try {
                alarms.setAlarmClock(AlarmManager.AlarmClockInfo(at, openApp(context)), fire)
                return
            } catch (e: SecurityException) {
                android.util.Log.w("WakeClock", "exact alarms were refused")
            }
        }
        Alarms.set(context, alarms, at, fire)
    }

    fun broadcast(context: Context, code: Int, action: String): PendingIntent =
        PendingIntent.getBroadcast(context, code, Intent(context, WakeReceiver::class.java).setAction(action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context, OPEN_CODE, Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_TAB, Place.CLOCK.name),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun channels(context: Context): NotificationManager? {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return null
        manager.createNotificationChannel(
            NotificationChannel(Channels.WAKE_ALARMS, "Alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(Channels.WAKE_BACKUP, "Alarms, if the ring screen cannot open", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
        manager.createNotificationChannel(NotificationChannel(Channels.WAKE_NOTES, "Snoozed and missed alarms", NotificationManager.IMPORTANCE_LOW))
        return manager
    }

    fun ringNotification(context: Context, rings: List<WakeRing>, backup: Boolean = false): Notification {
        channels(context)
        val screen = PendingIntent.getActivity(
            context, SCREEN_CODE, Intent(context, WakeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val shelf = shelf(context)
        return Notification.Builder(context, if (backup) Channels.WAKE_BACKUP else Channels.WAKE_ALARMS)
            .setSmallIcon(icon(context))
            .setContentTitle(WakeAlarms.title(rings))
            .setContentText(clock(shelf, rings.first().at))
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(screen)
            .setFullScreenIntent(screen, true)
            .addAction(Notification.Action.Builder(null, "Stop", broadcast(context, STOP_CODE, ACTION_STOP)).build())
            .apply {
                if (rings.any { it.snoozesLeft > 0 }) addAction(Notification.Action.Builder(null, "Snooze", broadcast(context, SNOOZE_CODE, ACTION_SNOOZE)).build())
                if (android.os.Build.VERSION.SDK_INT >= 31) setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            }
            .build().apply { if (backup) flags = flags or Notification.FLAG_INSISTENT }
    }

    private fun note(context: Context, title: String, text: String, action: Notification.Action? = null, ongoing: Boolean = false) {
        channels(context) ?: return
        val built = Notification.Builder(context, Channels.WAKE_NOTES)
            .setSmallIcon(icon(context))
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp(context))
            .setAutoCancel(!ongoing)
            .setOngoing(ongoing)
            .apply { action?.let(::addAction) }
            .build()
        notifySafely(context, NOTE_ID, built)
    }

    fun clearNote(context: Context) {
        context.getSystemService(NotificationManager::class.java)?.cancel(NOTE_ID)
    }

    private fun icon(context: Context): android.graphics.drawable.Icon =
        if (unlocked(context)) notificationIcon(context, "timer-ball") else android.graphics.drawable.Icon.createWithResource(context, android.R.drawable.ic_lock_idle_alarm)
}

class WakeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        when (intent.action) {
            WakeClock.ACTION_STOP -> WakeService.stop(app)
            WakeClock.ACTION_SNOOZE -> WakeService.snooze(app)
            WakeClock.ACTION_END -> WakeClock.endSnooze(app)
            else -> {
                WakeClock.tick(app)
                if (WakeClock.unlocked(app)) doAsync { WakeClock.sync(app) }
            }
        }
    }
}
