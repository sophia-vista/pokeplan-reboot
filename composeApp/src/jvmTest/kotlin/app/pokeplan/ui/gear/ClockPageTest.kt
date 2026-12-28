package app.pokeplan.ui.gear

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import app.pokeplan.app.GameStore
import app.pokeplan.app.markRewardsSeen
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.core.pokemon.GearTool
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.UiThread
import app.pokeplan.ui.theme.PixelTheme
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class ClockPageTest {
    @get:Rule val uiThread = UiThread()
    private val clock = object : Clock { override fun nowMillis() = 1_760_000_000_000L }
    private val store = GameStore(MemoryStorage(), clock).also { it.start("Sophia", 25); it.markRewardsSeen() }
    private val alarms get() = store.data.gear.alarms

    private fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
    private fun SemanticsNode.words(): String = tree().flatMap { n ->
        n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
    }.joinToString(" ")

    private inner class Page(start: GearTool = GearTool.ALARM) {
        private val model = AppModel(store)
        private val scene = ImageComposeScene(width = 540, height = 2400, density = Density(1.5f, 1f)) {
            PixelTheme { Box(Modifier.fillMaxSize()) { GearScreen(model, start) {} } }
        }
        private var nanos = 0L

        fun settle() = repeat(20) { scene.render(nanos).close(); nanos += 50_000_000; Thread.sleep(8) }
        private fun nodes() = scene.semanticsOwners.flatMap { it.rootSemanticsNode.tree() }
        fun shows(text: String) = nodes().any { text in it.words() }
        fun tap(text: String) {
            nodes().last { SemanticsActions.OnClick in it.config && text in it.words() }.config[SemanticsActions.OnClick].action?.invoke()
            settle()
        }
        fun type(label: String, text: String) {
            nodes().first { SemanticsActions.SetText in it.config && label in it.words() }.config[SemanticsActions.SetText].action?.invoke(AnnotatedString(text))
            settle()
        }
        fun off(text: String) = nodes().last { SemanticsActions.OnClick in it.config && text in it.words() }.config.contains(SemanticsProperties.Disabled)
        fun close() = scene.close()
    }

    private fun on(start: GearTool = GearTool.ALARM, steps: Page.() -> Unit) {
        val page = Page(start)
        try { page.settle(); page.steps() } finally { page.close() }
    }

    @Test
    fun anAlarmIsAddedTurnedOffSkippedAndDeleted() = on {
        assertTrue(shows("No alarm yet"))
        tap("Add alarm")
        type("Hour", "6"); type("Minute", "45")
        tap("Monday"); tap("Tuesday")
        type("Name", "Bakery")
        tap("Save")
        val saved = alarms.single()
        assertEquals(LocalTime(6, 45), saved.time)
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY), saved.days)
        assertTrue(shows("Bakery, Mon, Tue"))
        assertTrue(shows("Rings in "))
        tap("Alarm at 06:45")
        assertFalse(alarms.single().on)
        assertTrue(shows("No alarm is on"))
        tap("Alarm at 06:45")
        tap("Bakery")
        tap("Skip next")
        assertTrue(alarms.single().skip != null && shows("skips "))
        tap("Bakery")
        tap("Ring next time")
        assertEquals(null, alarms.single().skip)
        tap("Bakery")
        tap("Delete")
        assertTrue(alarms.isEmpty() && shows("No alarm yet"))
    }

    @Test
    fun aTimeThatDoesNotExistCannotBeSaved() = on {
        tap("Add alarm")
        type("Hour", "25")
        assertTrue(shows("That is no time of day") && off("Save"))
        type("Hour", "23")
        assertFalse(off("Save"))
        tap("Save")
        assertEquals(LocalTime(23, 0), alarms.single().time)
    }

    @Test
    fun soundSnoozeAndTheWakerAreKept() = on {
        val other = store.data.player.pokemon.first()
        tap("Add alarm")
        tap("Sound"); tap("Team Charm"); tap("Done")
        tap("Gets louder"); tap("Full at once")
        tap("Snooze"); tap("5 min"); tap("once"); tap("Done")
        tap("Wakes you"); tap("${other.nickname}, level")
        tap("Vibrate")
        tap("Save")
        val saved = alarms.single()
        assertEquals(app.pokeplan.app.gear.WakeSound.TUNE to app.pokeplan.app.gear.WakeTune.TEAM_CHARM, saved.sound to saved.tune)
        assertEquals(listOf(0, 5, 1), listOf(saved.growSeconds, saved.snoozeMinutes, saved.snoozeTimes))
        assertEquals(other.id, saved.pokemonId)
        assertFalse(saved.vibrate)
    }

    @Test
    fun theOldToolsOpenTheClockOnTheirTabAndTabsAreNotRecents() = on(GearTool.STOPWATCH) {
        assertTrue(shows("Clock") && shows("Lap"))
        tap("World")
        assertTrue(shows("Convert a time"))
        tap("Alarm")
        assertTrue(shows("Add alarm"))
        assertEquals(listOf(GearTool.STOPWATCH.name), store.data.gear.recents)
    }
}
