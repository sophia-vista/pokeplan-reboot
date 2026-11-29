package app.pokeplan.reminders

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import app.pokeplan.MainActivity
import app.pokeplan.app.AppData
import app.pokeplan.platform.AndroidAppLauncher
import app.pokeplan.plan.FocusEvent
import app.pokeplan.plan.FocusRules
import app.pokeplan.plan.FocusSession
import app.pokeplan.plan.Phase
import app.pokeplan.ui.Place
import app.pokeplan.widgetStore

/**
 * Focus as Forest (PLAN 6.3A): while a session runs, one ongoing notification with the time left, a Give up action and
 * the first allowed app. It shows the persisted session and stops the moment the session is over; the session itself
 * is settled by the app and the end alarm as before.
 */
class FocusService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val wake = Runnable { refresh() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = build(this, widgetStore(applicationContext).data, System.currentTimeMillis())
        // startForegroundService() must be answered with startForeground() even when the session is already over.
        show(notification?.first ?: placeholder(this))
        if (notification == null) end() else schedule(notification.second)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(wake)
        running = false
        super.onDestroy()
    }

    private fun refresh() {
        val now = System.currentTimeMillis()
        val built = build(this, widgetStore(applicationContext).data, now)
        if (built == null) end() else {
            notifySafely(this, ID, built.first)
            schedule(built.second)
        }
    }

    private fun schedule(session: FocusSession) {
        handler.removeCallbacks(wake)
        val now = System.currentTimeMillis()
        val finishesAt = now + session.remainingMillis(now)
        val strictAt = (session.phase as? Phase.Away)?.let { it.since + if (it.handedOff) FocusRules.HAND_OFF_MILLIS else FocusRules.GRACE_MILLIS }
        val wakeAt = listOfNotNull(finishesAt.takeIf { session.phase !is Phase.Paused }, strictAt).minOrNull() ?: (now + 60_000L)
        handler.postDelayed(wake, (wakeAt - now + 500).coerceAtLeast(500))
    }

    private fun show(notification: Notification) {
        if (Build.VERSION.SDK_INT >= 34) startForeground(ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(ID, notification)
    }

    private fun end() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        const val ID = 9110
        const val ACTION_GIVE_UP = "app.pokeplan.reminders.FOCUS_GIVE_UP"
        private const val CHANNEL = "focus-ongoing"

        @Volatile
        private var running = false

        /** Starts, updates or stops the service to match [data]; call from the foreground whenever the session changes. */
        fun sync(context: Context, data: AppData, nowMillis: Long) {
            val active = data.focus?.tick(nowMillis)?.takeIf { !it.isFinished }
            if (active == null) {
                if (running) context.stopService(Intent(context, FocusService::class.java))
                return
            }
            if (running) {
                build(context, data, nowMillis)?.let { notifySafely(context, ID, it.first) }
            } else {
                try {
                    context.startForegroundService(Intent(context, FocusService::class.java))
                } catch (e: RuntimeException) {
                    // Android refused a background start; the alarms still carry the halfway and end alerts.
                }
            }
        }

        private fun channel(context: Context): NotificationManager? {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return null
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Focus in progress", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
            return manager
        }

        private fun placeholder(context: Context): Notification {
            channel(context)
            return Notification.Builder(context, CHANNEL).setSmallIcon(notificationIcon(context, "mystery-egg")).setContentTitle("Focus").build()
        }

        private fun build(context: Context, data: AppData, nowMillis: Long): Pair<Notification, FocusSession>? {
            val session = data.focus?.tick(nowMillis)?.takeIf { !it.isFinished } ?: return null
            channel(context) ?: return null
            fun flags() = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val open = PendingIntent.getActivity(
                context, ID, Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_TAB, Place.FOCUS.name), flags(),
            )
            val giveUp = PendingIntent.getBroadcast(
                context, ID + 1, Intent(context, FocusActionReceiver::class.java).setAction(ACTION_GIVE_UP), flags(),
            )
            val title = session.taskId?.let { id -> data.tasks.firstOrNull { it.id == id }?.title } ?: "Focus"
            val paused = session.phase is Phase.Paused
            val away = session.phase is Phase.Away
            val builder = Notification.Builder(context, CHANNEL)
                .setSmallIcon(notificationIcon(context, "mystery-egg"))
                .setContentTitle(title)
                .setContentText(if (paused) "Paused" else if (away) "Away. Come back soon." else "Your Egg is warming up.")
                .setCategory(Notification.CATEGORY_STATUS)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(open)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setPublicVersion(
                    Notification.Builder(context, CHANNEL).setSmallIcon(notificationIcon(context, "mystery-egg")).setContentTitle("Focus session").build(),
                )
                .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            if (!paused) builder.setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true).setWhen(nowMillis + session.remainingMillis(nowMillis))
            builder.addAction(Notification.Action.Builder(null, "Give up", giveUp).build())
            val allowed = data.settings.focusAllowedApps.firstOrNull()
            if (allowed != null && session.phase is Phase.Running) {
                val label = AndroidAppLauncher(context).label(allowed) ?: allowed
                val hand = PendingIntent.getActivity(
                    context, ID + 2,
                    Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_TAB, Place.FOCUS.name).putExtra(MainActivity.EXTRA_FOCUS_HAND_OFF, allowed),
                    flags(),
                )
                builder.addAction(Notification.Action.Builder(null, "Open $label", hand).build())
            }
            return builder.build() to session
        }
    }
}

class FocusActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != FocusService.ACTION_GIVE_UP) return
        val app = context.applicationContext
        doAsync {
            widgetStore(app).focusEvent(FocusEvent.GaveUp)
            app.stopService(Intent(app, FocusService::class.java))
            AppAlerts.rescheduleFromSave(app)
        }
    }
}
