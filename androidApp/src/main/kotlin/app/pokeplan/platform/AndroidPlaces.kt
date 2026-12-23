package app.pokeplan.platform

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.ComponentActivity
import app.pokeplan.MainActivity
import app.pokeplan.app.PlacesStore
import app.pokeplan.app.platform.PlaceServices
import app.pokeplan.plan.Place
import app.pokeplan.placesStorage
import app.pokeplan.reminders.Channels
import app.pokeplan.reminders.doAsync
import app.pokeplan.reminders.notificationIcon
import app.pokeplan.reminders.notifySafely
import app.pokeplan.reminders.withGameSound
import app.pokeplan.widgetStore
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices

object PlaceWatch {
    fun available(context: Context): Boolean =
        runCatching { GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS }.getOrDefault(false)

    fun allowed(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
            (Build.VERSION.SDK_INT < 29 || context.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED)

    private fun pending(context: Context) = PendingIntent.getBroadcast(
        context, 0, Intent(context, PlaceReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0),
    )

    @SuppressLint("MissingPermission")
    fun watch(context: Context, places: List<Place>) {
        if (!available(context) || !allowed(context)) return
        runCatching {
            val client = LocationServices.getGeofencingClient(context)
            client.removeGeofences(pending(context)).addOnCompleteListener {
                if (places.isEmpty()) return@addOnCompleteListener
                val fences = places.map {
                    Geofence.Builder().setRequestId(it.id)
                        .setCircularRegion(it.latitude, it.longitude, it.size.metres.toFloat())
                        .setExpirationDuration(Geofence.NEVER_EXPIRE)
                        .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
                        .build()
                }
                val request = GeofencingRequest.Builder().setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER).addGeofences(fences).build()
                client.addGeofences(request, pending(context)).addOnFailureListener { Log.w("Places", "not watching: ${it.javaClass.simpleName}") }
            }
        }.onFailure { Log.w("Places", "not watching: ${it.javaClass.simpleName}") }
    }

    fun rewatch(context: Context) {
        val storage = placesStorage(context) ?: return
        runCatching { PlacesStore(storage).read().places }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { watch(context, it) }
    }

    fun noticed(context: Context, ids: List<String>, arrive: Boolean) {
        val storage = placesStorage(context) ?: return
        val world = widgetStore(context)
        val store = PlacesStore(storage)
        for (id in ids) for ((title, words) in store.noticed(id, arrive, world.today, world)) notify(context, title, words)
    }

    private fun notify(context: Context, title: String, words: String) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(NotificationChannel(Channels.TASK_REMINDERS, "Task reminders", NotificationManager.IMPORTANCE_HIGH).withGameSound(context))
        val id = ("place:$title:$words").hashCode()
        val open = PendingIntent.getActivity(context, id, Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_TAB, app.pokeplan.ui.Place.PLANNER.name), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        notifySafely(
            context, id,
            Notification.Builder(context, Channels.TASK_REMINDERS).setSmallIcon(notificationIcon(context, "poke-ball")).setContentTitle(title).setContentText(words)
                .setCategory(Notification.CATEGORY_REMINDER).setContentIntent(open).setAutoCancel(true).build(),
        )
    }
}

class PlaceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) return
        val arrive = when (event.geofenceTransition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> true
            Geofence.GEOFENCE_TRANSITION_EXIT -> false
            else -> return
        }
        val ids = event.triggeringGeofences.orEmpty().map { it.requestId }
        val app = context.applicationContext
        doAsync { PlaceWatch.noticed(app, ids, arrive) }
    }
}

class AndroidPlaceServices(private val activity: ComponentActivity) : PlaceServices {
    private val fine = PermissionAsker(activity, Manifest.permission.ACCESS_FINE_LOCATION)
    private val always = PermissionAsker(activity, Manifest.permission.ACCESS_BACKGROUND_LOCATION)

    override val available: Boolean get() = PlaceWatch.available(activity)

    override fun watching(): Boolean = PlaceWatch.allowed(activity)

    override fun ask(done: (Boolean) -> Unit) = fine.ask { ok ->
        if (!ok || Build.VERSION.SDK_INT < 29) done(ok) else always.ask(done)
    }

    override fun watch(places: List<Place>) = PlaceWatch.watch(activity, places)
}
