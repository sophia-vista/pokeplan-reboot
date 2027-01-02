package app.pokeplan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.pokeplan.app.GameStore
import app.pokeplan.app.markRewardsSeen
import app.pokeplan.app.platform.CalendarSource
import app.pokeplan.app.platform.CalendarWriteAccess
import app.pokeplan.app.platform.GearServices
import app.pokeplan.app.platform.LocketProbe
import app.pokeplan.app.platform.LocketReading
import app.pokeplan.app.platform.LocketRun
import app.pokeplan.app.platform.LocketState
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.integrations.CalendarWriter
import app.pokeplan.integrations.ProviderEvent
import app.pokeplan.integrations.ProviderRow
import app.pokeplan.integrations.TargetCalendar
import app.pokeplan.plan.CalendarEvent
import app.pokeplan.plan.DeviceCalendar
import app.pokeplan.ui.gear.LocketTool
import app.pokeplan.ui.plan.DeviceEventPanel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelTheme
import java.util.concurrent.CountDownLatch
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import org.junit.Rule

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class DeferredQueriesTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }

    @Test
    fun locketPollsOnlyWhileTheAppIsInFront() {
        val locket = object : LocketProbe {
            var polls = 0
            override fun state(): LocketState {
                polls++
                return LocketState(null, null, false, false, 0)
            }
            override fun turnOn(done: (String?) -> Unit) = done(null)
            override fun turnOff() {}
            override fun openScreenReadingSettings() {}
            override fun read(afterSeconds: Int, done: (String?) -> Unit) = done(null)
            override fun photoAccess() = false
            override fun askPhotoAccess(done: (Boolean) -> Unit) = done(true)
            override fun start(limit: Int, swipeRight: Boolean, done: (String?) -> Unit) = done(null)
            override fun stop() {}
            override fun redate() {}
            override fun report() {}
            override fun run() = LocketRun(false, 0, 0, "", "")
            override fun readings() = emptyList<LocketReading>()
            override fun clear() {}
        }
        val store = GameStore(MemoryStorage(), clock).also { it.start("Ash", 25); it.markRewardsSeen() }
        val model = AppModel(store, services = GearServices(locket = locket))
        val owner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry(this).also { it.currentState = Lifecycle.State.CREATED }
        }
        val scene = pumpedScene(540, 1400, Density(1.5f, 1f)) {
            PixelTheme {
                CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) { LocketTool(model) {} }
                }
            }
        }
        var nanos = 0L
        fun pump(frames: Int) { nanos = settleScene(scene, nanos, frames) }
        try {
            pump(30)
            assertEquals(1, locket.polls, "only the initial state read happens while the app is not in front")
            owner.lifecycle.currentState = Lifecycle.State.RESUMED
            pump(30)
            assertTrue(locket.polls > 1, "the tool polls while in front")
            owner.lifecycle.currentState = Lifecycle.State.CREATED
            pump(30)
            val paused = locket.polls
            pump(30)
            assertEquals(paused, locket.polls, "polling stops when the app leaves the front")
        } finally {
            scene.close()
        }
    }

    private class HeldCalendar : CalendarSource, CalendarWriter, CalendarWriteAccess {
        val rows = mutableMapOf<Long, ProviderRow>()
        @Volatile var gate: CountDownLatch? = null
        @Volatile var calendarsOnEdt: Boolean? = null
        override fun permitted() = true
        override fun requestPermission(done: (Boolean) -> Unit) = done(true)
        override fun calendars(): List<DeviceCalendar> {
            calendarsOnEdt = SwingUtilities.isEventDispatchThread()
            return listOf(DeviceCalendar(1, "Work", "a@b.c", google = true), DeviceCalendar(4, "Family", "a@b.c", google = true))
        }
        override fun events(calendarIds: Set<Long>, from: LocalDate, to: LocalDate) = emptyList<CalendarEvent>()
        override fun eventExists(calendarId: Long, providerId: Long) = rows.containsKey(providerId)
        override fun writePermitted() = true
        override fun requestWritePermission(done: (Boolean) -> Unit) = done(true)
        override fun writableCalendars() = listOf(TargetCalendar(4, "Family", "a@b.c"))
        override fun read(calendarId: Long, ids: Set<Long>): Map<Long, ProviderRow>? {
            gate?.await()
            return rows.filterKeys { it in ids }
        }
        override fun insert(calendarId: Long, event: ProviderEvent): Long? = null
        override fun update(id: Long, event: ProviderEvent) = true
        override fun delete(id: Long) = true
    }

    @Test
    fun devicePanelDropsEditableControlsWhileCalendarDataLoads() {
        val store = GameStore(MemoryStorage(), clock).also { it.start("Ash", 25); it.markRewardsSeen() }
        val phone = HeldCalendar()
        val model = AppModel(store, calendars = phone)
        val zone = TimeZone.currentSystemDefault()
        val day = store.today.plus(2, DateTimeUnit.DAY)
        fun at(hour: Int) = LocalDateTime(day, LocalTime(hour, 0))
        val start = with(zone) { at(15).toInstant().toEpochMilliseconds() }
        val event = CalendarEvent("77@$start", 4, "Team sync", at(15), at(16))
        phone.rows[77] = ProviderRow(77, false, ProviderEvent("Team sync", false, start, null, "PT1H", zone.id, null, null))
        model.planSync!!.enable(TargetCalendar(4, "Family", "a@b.c"))
        val owner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry(this).also { it.currentState = Lifecycle.State.RESUMED }
        }
        val scene = pumpedScene(540, 2400, Density(1.5f, 1f)) {
            PixelTheme {
                CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                    Box(Modifier.fillMaxSize().background(Pixel.Paper)) { DeviceEventPanel(model, event) {} }
                }
            }
        }
        var nanos = 0L
        fun pump(frames: Int = 10) { nanos = settleScene(scene, nanos, frames) }
        fun nodes(node: SemanticsNode): List<SemanticsNode> = listOf(node) + node.children.flatMap(::nodes)
        fun editable(): Boolean = scene.semanticsOwners.any { sem ->
            nodes(sem.rootSemanticsNode).any { "Title" in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
        }
        fun pumpUntilEditable() {
            val end = System.currentTimeMillis() + 3000
            while (!editable() && System.currentTimeMillis() < end) { Thread.sleep(10); pump(5) }
            assertTrue(editable(), "the editable form appears once the provider row loads")
        }
        try {
            pump(10)
            pumpUntilEditable()
            val calendarsEnd = System.currentTimeMillis() + 3000
            while (phone.calendarsOnEdt == null && System.currentTimeMillis() < calendarsEnd) { Thread.sleep(10); pump(2) }
            assertEquals(false, phone.calendarsOnEdt, "calendar metadata is read off the main thread")
            val gate = CountDownLatch(1)
            phone.gate = gate
            model.calendarChanged()
            pump(10)
            assertTrue(!editable(), "stale editable controls go away while the new revision loads")
            gate.countDown()
            pumpUntilEditable()
        } finally {
            phone.gate?.countDown()
            scene.close()
        }
    }
}
