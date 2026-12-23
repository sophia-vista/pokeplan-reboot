package app.pokeplan.reminders

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Looper
import app.pokeplan.AndroidTestBase
import app.pokeplan.LiveStore
import app.pokeplan.app.reminders.PlanReminderAdapter
import app.pokeplan.app.reminders.ReminderActions
import app.pokeplan.app.reminders.ReminderModule
import app.pokeplan.app.reminders.ReminderRequest
import app.pokeplan.base.ChoreState
import app.pokeplan.link.FollowUpStatus
import app.pokeplan.plan.QuietHours
import app.pokeplan.plan.ReminderOffset
import app.pokeplan.plan.Reminders
import app.pokeplan.plan.Task
import app.pokeplan.plan.TaskState
import app.pokeplan.plan.toEpochMillis
import app.pokeplan.plan.toLocalDateTime
import app.pokeplan.baseStore
import app.pokeplan.careStore
import app.pokeplan.healStore
import app.pokeplan.linkStore
import app.pokeplan.mintStore
import app.pokeplan.saveStorage
import app.pokeplan.widgetStore
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAlarmManager
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail
import app.pokeplan.app.plan.addEvent
import app.pokeplan.app.plan.addTask
import app.pokeplan.app.plan.setEventDetails
import app.pokeplan.app.plan.updateTask

@RunWith(RobolectricTestRunner::class)
class SharedRemindersTest : AndroidTestBase() {
    private val title = "Call the dentist"
    private lateinit var zoneBefore: java.util.TimeZone
    private val alarms get() = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val shade get() = context.getSystemService(NotificationManager::class.java)
    private val zone get() = TimeZone.currentSystemDefault()

    @Before fun setUp() {
        zoneBefore = java.util.TimeZone.getDefault()
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("UTC"))
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        quietHours(QuietHours(LocalTime(3, 0), LocalTime(3, 0)))
    }

    @After fun restoreZone() = java.util.TimeZone.setDefault(zoneBefore)

    private fun quietHours(q: QuietHours) = widgetStore(context).changeSettings { it.copy(quietHours = q, streakReminder = false, weeklyRecap = false) }

    private fun taskAt(at: LocalDateTime): Task {
        val store = widgetStore(context)
        val task = store.addTask(title)
        store.updateTask(task.copy(planned = at.date, plannedTime = LocalTime(at.hour, at.minute), reminders = listOf(ReminderOffset.AtTime)))
        return store.data.tasks.single { it.id == task.id }
    }

    private fun minutesFromNow(minutes: Long): LocalDateTime = (System.currentTimeMillis() + minutes * 60_000).toLocalDateTime(zone)

    private class Alarm(val atMillis: Long, val type: Int, val intent: Intent)

    private fun alarmsFor(taskId: String): List<Alarm> = alarms.scheduledAlarms.mapNotNull { a ->
        val intent = shadowOf(a.operation).savedIntent
        if (intent.action == SharedReminders.ACTION_FIRE && intent.getStringExtra("ref") == taskId) Alarm(a.triggerAtMs, a.type, intent) else null
    }

    private fun notificationFor(taskId: String) = shade.activeNotifications.firstOrNull { it.id == TaskReminders.notificationId(taskId) }

    private fun request(intent: Intent): ReminderRequest = assertNotNull(SharedReminders.requestOf(intent))

    private fun tap(taskId: String, label: String) {
        val n = assertNotNull(notificationFor(taskId), "the reminder is on show").notification
        val action = n.actions.firstOrNull { it.title == label } ?: fail("no \"$label\" button: ${n.actions.map { it.title }}")
        val sent = shadowOf(action.actionIntent).savedIntent
        runBlocking { SharedReminders.act(context, request(sent), assertNotNull(SharedReminders.keyOf(sent))) }
    }

    @Test fun eachReminderGetsAnExactWakeUpAlarmThatCarriesNoTitle() {
        val at = minutesFromNow(30)
        val task = taskAt(at)
        SharedReminders.reschedule(context)

        val alarm = alarmsFor(task.id).single()
        assertEquals(LocalDateTime(at.date, LocalTime(at.hour, at.minute)).toEpochMillis(zone), alarm.atMillis)
        assertEquals(AlarmManager.RTC_WAKEUP, alarm.type)
        val everything = alarm.intent.toUri(Intent.URI_INTENT_SCHEME) + alarm.intent.extras?.keySet()?.joinToString { "$it=${alarm.intent.extras?.get(it)}" }
        assertFalse("dentist" in everything, "an alarm holds only the opaque request, never the title: $everything")
    }

    @Test fun theAlarmShowsTheReminderAndDoneCompletesTheTask() {
        val task = taskAt(minutesFromNow(30))
        SharedReminders.reschedule(context)
        SharedReminders.fire(context, request(alarmsFor(task.id).single().intent))

        val shown = assertNotNull(notificationFor(task.id)).notification
        assertEquals(title, shown.extras.getString("android.title"))
        assertEquals(listOf("Done", "10 min", "1 hour"), shown.actions.map { it.title.toString() })

        tap(task.id, "Done")
        assertEquals(TaskState.DONE, widgetStore(context).data.tasks.single { it.id == task.id }.state)
        assertEquals(null, notificationFor(task.id), "the reminder leaves the shade")
        assertTrue(alarmsFor(task.id).isEmpty(), "a done task has no alarm left")
    }

    @Test fun tenMinutesPutsItAwayAndBringsItBackTenMinutesLater() {
        val task = taskAt(minutesFromNow(30))
        SharedReminders.reschedule(context)
        SharedReminders.fire(context, request(alarmsFor(task.id).single().intent))
        val before = System.currentTimeMillis()
        tap(task.id, "10 min")

        assertEquals(null, notificationFor(task.id))
        val held = LiveStore.get(context)!!.reminders.all().single { it.sourceRef == task.id }
        assertTrue(held.atMillis - before in (10 * 60_000L - 1_000)..(10 * 60_000L + 5_000), "held for ten minutes: ${held.atMillis - before}")
        assertTrue(alarmsFor(task.id).any { it.atMillis == held.atMillis }, "and its alarm is set")
        assertEquals(TaskState.OPEN, widgetStore(context).data.tasks.single { it.id == task.id }.state)
    }

    @Test fun inQuietHoursTheAlarmShowsNothingAndWaitsForTheirEnd() {
        val task = taskAt(minutesFromNow(30))
        SharedReminders.reschedule(context)
        val alarm = alarmsFor(task.id).single()
        val hour = minutesFromNow(0).hour
        val quiet = QuietHours(LocalTime((hour + 23) % 24, 0), LocalTime((hour + 2) % 24, 0))
        quietHours(quiet)

        val now = System.currentTimeMillis()
        SharedReminders.fire(context, request(alarm.intent))
        assertEquals(null, notificationFor(task.id), "nothing is shown in quiet hours")
        val end = Reminders.outOfQuietHours(now.toLocalDateTime(zone), quiet).toEpochMillis(zone)
        assertEquals(end, LiveStore.get(context)!!.reminders.all().single { it.sourceRef == task.id }.atMillis, "held until the quiet hours end")
        assertTrue(alarmsFor(task.id).any { it.atMillis == end })
    }

    @Test fun aReminderThatCameDueWhileThePhoneWasOffShowsOnceWhenItIsBack() {
        val task = taskAt(minutesFromNow(-60))
        context.getSharedPreferences("shared_reminders", Context.MODE_PRIVATE).edit().putLong("last_planned", System.currentTimeMillis() - 2 * 3_600_000L).commit()
        val now = System.currentTimeMillis()
        SharedReminders.reschedule(context)

        val owed = alarmsFor(task.id).single()
        assertTrue(owed.atMillis - now in 0..30_000L, "it goes off at once: ${owed.atMillis - now} ms")
        SharedReminders.fire(context, request(owed.intent))
        assertNotNull(notificationFor(task.id), "the missed reminder is shown")
        SharedReminders.reschedule(context)
        assertEquals(listOf(PlanReminderAdapter.KIND_REPEAT), alarmsFor(task.id).map { request(it.intent).kind }, "the missed one is shown only once")
    }

    @Test fun afterARestartTheBootReceiverSetsTheAlarmsAgain() {
        val task = taskAt(minutesFromNow(45))
        assertTrue(alarmsFor(task.id).isEmpty())
        broadcast(Intent.ACTION_BOOT_COMPLETED)
        awaitAlarm(task.id)
    }

    @Test fun whenTheExactAlarmPermissionChangesTheAlarmsAreSetAgainSoTheyAreExactNow() {
        val task = taskAt(minutesFromNow(45))
        assertTrue(alarmsFor(task.id).isEmpty())
        broadcast(android.app.AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)
        awaitAlarm(task.id)
    }

    @Test fun aTimeZoneChangeMovesTheAlarmToTheSameWallClockTime() {
        val tomorrow = minutesFromNow(0).date.plus(1, DateTimeUnit.DAY)
        val task = taskAt(LocalDateTime(tomorrow, LocalTime(9, 0)))
        SharedReminders.reschedule(context)
        assertEquals(LocalDateTime(tomorrow, LocalTime(9, 0)).toEpochMillis(TimeZone.UTC), alarmsFor(task.id).single().atMillis)

        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Asia/Manila"))
        broadcast(Intent.ACTION_TIMEZONE_CHANGED)
        val manila = LocalDateTime(tomorrow, LocalTime(9, 0)).toEpochMillis(TimeZone.of("Asia/Manila"))
        awaitAlarm(task.id) { it.atMillis == manila }
    }

    @Test fun theAlarmReceiverShowsTheReminder() {
        val task = taskAt(minutesFromNow(30))
        SharedReminders.reschedule(context)
        context.sendBroadcast(alarmsFor(task.id).single().intent)
        awaitUntil("the reminder is shown") { shadowOf(Looper.getMainLooper()).idle(); notificationFor(task.id) != null }
    }

    @Test fun aRepeatingTasksNextInstanceIsPlannedEvenIfTheAppWasNotOpened() {
        val store = widgetStore(context)
        val day = minutesFromNow(0).date.plus(2, DateTimeUnit.DAY)
        val seriesId = "series-1"
        val template = Task(id = seriesId, seriesId = seriesId, title = title, createdAtMillis = 1, due = LocalDateTime(day, LocalTime(18, 0)), reminders = listOf(ReminderOffset.AtTime))
        val series = app.pokeplan.app.TaskSeries(template, app.pokeplan.plan.Recurrence(app.pokeplan.plan.Repeat.Monthly(1, app.pokeplan.plan.MonthlyRule.DayOfMonth(day.day)), day))
        saveStorage(context).save(app.pokeplan.app.GameStore.json.encodeToString(app.pokeplan.app.AppData.serializer(), store.data.copy(series = listOf(series), tasks = emptyList())))
        SharedReminders.reschedule(context)
        assertEquals(1, alarmsFor("$seriesId-$day").size, "the next occurrence has its alarm")
    }

    @Test fun tenMinutesOnAnEventReminderTakesItOutOfTheShade() {
        val store = widgetStore(context)
        val at = minutesFromNow(40)
        val event = store.addEvent("Team meeting", at.date, LocalTime(at.hour, at.minute))
        store.setEventDetails(event.id, "", "", 10)
        SharedReminders.reschedule(context)
        SharedReminders.fire(context, request(alarmsFor(event.id).single().intent))
        fun shown() = shade.activeNotifications.firstOrNull { it.notification.extras.getString("android.title") == "Team meeting" }

        val action = assertNotNull(shown(), "the event reminder is on show").notification.actions.single { it.title == "10 min" }
        val sent = shadowOf(action.actionIntent).savedIntent
        runBlocking { SharedReminders.act(context, request(sent), assertNotNull(SharedReminders.keyOf(sent))) }
        assertEquals(null, shown(), "the snoozed event reminder leaves the shade")
    }

    @Test fun doneOnARoutineReminderHeldPastMidnightByQuietHoursTicksTheDayItWasFor() {
        val care = careStore(context)
        val routine = care.addRoutine("Brush teeth", LocalTime(22, 30))
        care.updateRoutine(routine.copy(createdOn = care.today.minus(3, DateTimeUnit.DAY)))
        val yesterday = care.today.minus(1, DateTimeUnit.DAY)
        val request = ReminderRequest(ReminderModule.CARE, routine.id, "routine", System.currentTimeMillis(), occurrence = yesterday.toString())

        runBlocking { SharedReminders.act(context, request, ReminderActions.DONE) }
        assertTrue(careStore(context).data.routines.single { it.id == routine.id }.doneOn(yesterday), "last night's routine is ticked")
    }

    private fun tomorrow(): LocalDate = minutesFromNow(0).date.plus(1, DateTimeUnit.DAY)

    @Test fun aBaseChoreReminderGetsAnAlarmWithoutItsTitleAndDoneCompletesTheChore() {
        val home = baseStore(context)
        home.setReminders(true)
        val chore = home.addChore("Take out the bins", firstDue = tomorrow()).record!!
        home.setChoreRemind(chore.id, true)
        app.pokeplan.app.storage.StoreWrites.flush()
        SharedReminders.reschedule(context)

        val alarm = alarmsFor(chore.id).single()
        assertEquals(LocalDateTime(tomorrow(), LocalTime(9, 0)).toEpochMillis(zone), alarm.atMillis)
        val everything = alarm.intent.toUri(Intent.URI_INTENT_SCHEME) + alarm.intent.extras?.keySet()?.joinToString { "$it=${alarm.intent.extras?.get(it)}" }
        assertFalse("bins" in everything, "an alarm holds only the opaque request: $everything")

        runBlocking { SharedReminders.act(context, request(alarm.intent), ReminderActions.DONE) }
        assertEquals(ChoreState.DONE, baseStore(context).choreView(chore.id)?.state, "Done on the reminder completes the chore")
        SharedReminders.reschedule(context)
        assertTrue(alarmsFor(chore.id).isEmpty(), "a finished one-off chore has no alarm left")
    }

    @Test fun aBaseReminderSwitchedOffSetsNoAlarm() {
        val home = baseStore(context)
        val chore = home.addChore("Water the plants", firstDue = tomorrow()).record!!
        home.setChoreRemind(chore.id, true)
        home.setReminders(false)
        app.pokeplan.app.storage.StoreWrites.flush()
        SharedReminders.reschedule(context)
        assertTrue(alarmsFor(chore.id).isEmpty(), "with BASE's reminders master switch off, a chore that asked for one sets no alarm")
    }

    @Test fun aLinkFollowUpReminderGetsAnAlarmAndDoneCompletesIt() {
        val link = linkStore(context)
        link.setReminders(true)
        val f = link.addFollowUp("Send the photos", due = tomorrow()).record!!
        link.setFollowUpRemind(f.id, true)
        app.pokeplan.app.storage.StoreWrites.flush()
        SharedReminders.reschedule(context)

        val alarm = alarmsFor(f.id).single()
        assertEquals(LocalDateTime(tomorrow(), LocalTime(9, 0)).toEpochMillis(zone), alarm.atMillis)
        assertFalse("photos" in alarm.intent.toUri(Intent.URI_INTENT_SCHEME), "an alarm never carries the title")

        runBlocking { SharedReminders.act(context, request(alarm.intent), ReminderActions.DONE) }
        assertEquals(FollowUpStatus.COMPLETED, linkStore(context).data.followUps.single { it.id == f.id }.status)
        SharedReminders.reschedule(context)
        assertTrue(alarmsFor(f.id).isEmpty(), "a done follow-up has no alarm left")
    }

    @Test fun aMedicationReminderNeverCarriesOrShowsTheMedicationsNameAndHealsRowsStaySealed() {
        val heal = healStore(context)
        val med = heal.addMedication("Zebramed", times = listOf(LocalTime(8, 30)), startDay = tomorrow().minus(2, DateTimeUnit.DAY)).record!!
        heal.setMedicationRemind(med.id, true)
        app.pokeplan.app.storage.StoreWrites.flush()
        SharedReminders.reschedule(context)

        val ours = alarms.scheduledAlarms.map { shadowOf(it.operation).savedIntent }.filter { it.getStringExtra("module") == ReminderModule.HEAL.name }
        val dose = ours.firstOrNull { it.getStringExtra("kind") == "medication" } ?: fail("no medication alarm: ${alarms.scheduledAlarms.size} alarms")
        val everything = dose.toUri(Intent.URI_INTENT_SCHEME) + dose.extras?.keySet()?.joinToString { "$it=${dose.extras?.get(it)}" }
        assertFalse("Zebramed" in everything, "the alarm holds an opaque id, never the name: $everything")

        SharedReminders.fire(context, request(dose))
        val shown = shade.activeNotifications.map { it.notification.extras }.joinToString { "${it.getString("android.title")} ${it.getString("android.text")}" }
        assertTrue("A medication is due" in shown, "the reminder says only that: $shown")
        assertFalse("Zebramed" in shown, "no name on the shade or the lock screen")
        assertFalse("Zebramed" in databaseBytes(), "the Heal row is sealed on the disk")
    }

    @Test fun aBillReminderShowsNoNameByDefaultAndTheBillIsSealedOnTheDisk() {
        val mint = mintStore(context)
        val bill = mint.addBill("Zebrautility", "PHP", app.pokeplan.mint.Frequency.MONTHLY, tomorrow().plus(1, DateTimeUnit.DAY), 80_000).record!!
        mint.setBillReminders(true)
        mint.setBillRemind(bill.id, true)
        app.pokeplan.app.storage.StoreWrites.flush()
        SharedReminders.reschedule(context)

        val alarm = alarms.scheduledAlarms.map { shadowOf(it.operation).savedIntent }.firstOrNull { it.getStringExtra("module") == ReminderModule.MINT.name } ?: fail("no MINT alarm")
        assertFalse("Zebrautility" in alarm.toUri(Intent.URI_INTENT_SCHEME) + alarm.extras?.keySet()?.joinToString { "$it=${alarm.extras?.get(it)}" }, "the alarm holds an opaque id")
        SharedReminders.fire(context, request(alarm))
        val shown = shade.activeNotifications.joinToString { "${it.notification.extras.getString("android.title")} ${it.notification.extras.getString("android.text")}" }
        assertTrue(shown.isNotBlank() && "Zebrautility" !in shown, "the lock screen reads generic words: $shown")
        assertFalse("Zebrautility" in databaseBytes(), "the Mint row is sealed on the disk")
    }

    private fun broadcast(action: String) {
        context.sendBroadcast(Intent(action).setClass(context, ReminderBootReceiver::class.java))
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun awaitAlarm(taskId: String, ok: (Alarm) -> Boolean = { true }) =
        awaitUntil("an alarm for the task") { alarmsFor(taskId).any(ok) }

    private fun awaitUntil(what: String, done: () -> Boolean) {
        val until = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < until) {
            if (done()) return
            Thread.sleep(50)
        }
        fail("timed out waiting: $what")
    }
}
