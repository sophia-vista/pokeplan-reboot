package app.pokeplan.reminders

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import app.pokeplan.AndroidTestBase
import app.pokeplan.app.gear.WakeAlarm
import app.pokeplan.app.gear.WakeAlarms
import app.pokeplan.app.gear.alarmRemove
import app.pokeplan.app.gear.alarmSet
import app.pokeplan.plan.toEpochMillis
import app.pokeplan.plan.toLocalDateTime
import app.pokeplan.widgetStore
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAlarmManager
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class WakeClockTest : AndroidTestBase() {
    private lateinit var zoneBefore: java.util.TimeZone
    private val zone get() = TimeZone.currentSystemDefault()
    private val alarms get() = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val shade get() = context.getSystemService(NotificationManager::class.java)

    @Before fun setUp() {
        zoneBefore = java.util.TimeZone.getDefault()
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("UTC"))
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    @After fun restoreZone() {
        WakeService.stop(context)
        java.util.TimeZone.setDefault(zoneBefore)
    }

    private fun planned(): Long? = alarms.scheduledAlarms.firstOrNull { shadowOf(it.operation).savedIntent.action == WakeClock.ACTION_FIRE }?.triggerAtMs

    private fun daily(minutesFromNow: Long): WakeAlarm {
        val at = (System.currentTimeMillis() + minutesFromNow * 60_000).toLocalDateTime(zone)
        return WakeAlarm("a", LocalTime(at.hour, at.minute), DayOfWeek.entries.toSet(), name = "Early shift")
    }

    private fun setDaily(minutesFromNow: Long = 90): WakeAlarm {
        val alarm = daily(minutesFromNow)
        assertTrue(widgetStore(context).alarmSet(alarm))
        WakeClock.sync(context)
        return alarm
    }

    @Test
    fun aSetAlarmIsGivenToThePhoneAndADeletedOneTakenBack() {
        val alarm = setDaily()
        assertEquals(WakeAlarms.next(widgetStore(context).data.gear.alarms.single(), System.currentTimeMillis(), zone), planned())
        assertNotNull(context.getSystemService(AlarmManager::class.java).nextAlarmClock, "the phone shows its alarm sign")
        widgetStore(context).alarmRemove(alarm.id)
        WakeClock.sync(context)
        assertNull(planned())
    }

    @Test
    fun itIsPlannedAgainFromTheShelfAloneBeforeThePhoneIsUnlocked() {
        setDaily()
        val before = planned()
        alarms.scheduledAlarms.map { it.operation }.forEach { context.getSystemService(AlarmManager::class.java).cancel(it) }
        assertNull(planned())
        processDeath()
        WakeClock.tick(context)
        assertEquals(before, planned())
    }

    @Test
    fun anotherZoneKeepsTheClockTime() {
        val alarm = setDaily()
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Asia/Tokyo"))
        WakeClock.tick(context)
        assertEquals(alarm.time, assertNotNull(planned()).toLocalDateTime(zone).time)
    }

    @Test
    fun ringingStartsTheServiceAndSnoozeRingsAgain() {
        val alarm = setDaily()
        val now = System.currentTimeMillis()
        val ring = app.pokeplan.app.gear.WakeRing(WakeClock.shelf(context).alarms.single(), now)
        WakeService.ring(context, listOf(ring))
        val started = shadowOf(context as Application).nextStartedService
        assertEquals(WakeService::class.java.name, started.component?.className)
        val service = Robolectric.buildService(WakeService::class.java, started).create().startCommand(0, 1)
        assertEquals(listOf(alarm.id), WakeService.ringing.value.map { it.alarm.id })
        val shown = shadowOf(service.get()).lastForegroundNotification
        assertEquals("Early shift", shown.extras.getString("android.title"))
        assertNotNull(shown.fullScreenIntent)
        WakeService.snooze(context)
        service.destroy()
        assertTrue(WakeService.ringing.value.isEmpty())
        val again = assertNotNull(planned())
        assertTrue(again - now in 9 * 60_000L..11 * 60_000L, "ten minutes later")
        assertTrue(shade.activeNotifications.any { it.notification.extras.getString("android.title").orEmpty().startsWith("Snoozed until") })
        WakeReceiver().onReceive(context, Intent(WakeClock.ACTION_END))
        assertTrue(assertNotNull(planned()) > again)
    }

    @Test
    fun anAlarmThePhoneSleptThroughLeavesANote() {
        val at = (System.currentTimeMillis() - 60 * 60_000).toLocalDateTime(zone)
        val alarm = WakeAlarm("a", LocalTime(at.hour, at.minute), DayOfWeek.entries.toSet(), name = "Early shift", since = System.currentTimeMillis() - 3 * 60 * 60_000)
        val shelf = app.pokeplan.app.gear.WakeShelf(listOf(app.pokeplan.app.gear.ShelvedAlarm(alarm)), handledAt = LocalDateTime(at.date, alarm.time).toEpochMillis(zone) - 1)
        context.createDeviceProtectedStorageContext().getSharedPreferences("wake_clock", 0).edit().putString("shelf", shelf.encode()).commit()
        WakeClock.tick(context)
        assertTrue(WakeService.ringing.value.isEmpty())
        assertTrue(shade.activeNotifications.any { it.notification.extras.getString("android.title") == "Missed alarm" })
    }
}
