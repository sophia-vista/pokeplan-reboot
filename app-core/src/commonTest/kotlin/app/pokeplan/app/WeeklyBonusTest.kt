package app.pokeplan.app

import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.testing.FakeClock
import app.pokeplan.plan.Rank
import app.pokeplan.plan.Repeat
import app.pokeplan.plan.toEpochMillis
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import app.pokeplan.app.plan.addTask
import app.pokeplan.app.plan.completeTask
import app.pokeplan.app.plan.makeRepeating
import app.pokeplan.app.plan.refresh
import app.pokeplan.app.plan.undoCompletion

class WeeklyBonusTest {
    private val utc = TimeZone.UTC
    private val monday = LocalDate(2026, 10, 19)

    private fun started(): Pair<GameStore, FakeClock> {
        val clock = FakeClock(LocalDateTime(2026, 10, 19, 9, 0).toEpochMillis(utc))
        return GameStore(MemoryStorage(), clock, utc, Random(7)).also { it.start("Tester", 25) } to clock
    }

    private fun GameStore.repeating(title: String, repeat: Repeat) = addTask(title, Rank.C, planned = monday).also { makeRepeating(it.id, repeat) }

    private fun GameStore.doneOn(clock: FakeClock, title: String) {
        completeTask(data.tasks.first { it.title == title && it.isOpen && it.planned == today }.id)
        clock.advance(10_001)
        tick()
    }

    private fun GameStore.bonuses() = data.rewardLog.filter { it.source.startsWith("Every day kept") }
        .flatMap { it.rewards }.filterIsInstance<app.pokeplan.core.reward.Reward.Candies>().map { it.amount }

    private fun FakeClock.nextDay(s: GameStore) { advanceDays(1); s.refresh() }

    private val threeDays = Repeat.Weekly(1, setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY))

    @Test
    fun everyRepeatDayKeptPaysTenCandyADayOnce() {
        val (s, clock) = started()
        s.repeating("Run", threeDays)
        s.doneOn(clock, "Run")
        clock.nextDay(s)
        s.doneOn(clock, "Run")
        assertEquals(emptyList(), s.bonuses())
        clock.nextDay(s)
        s.doneOn(clock, "Run")
        assertEquals(listOf(30), s.bonuses())
    }

    @Test
    fun oneMissedDayPaysNothing() {
        val (s, clock) = started()
        s.repeating("Run", threeDays)
        s.doneOn(clock, "Run")
        clock.nextDay(s)
        clock.nextDay(s)
        s.doneOn(clock, "Run")
        assertEquals(emptyList(), s.bonuses())
    }

    @Test
    fun allTasksTogetherStopAtOneHundredAWeek() {
        val (s, clock) = started()
        s.repeating("Read", Repeat.Daily())
        s.repeating("Stretch", Repeat.Daily())
        repeat(7) {
            s.doneOn(clock, "Read")
            s.doneOn(clock, "Stretch")
            clock.nextDay(s)
        }
        assertEquals(100, s.bonuses().sum())
    }

    @Test
    fun anUndoneCompletionPaysNothing() {
        val (s, clock) = started()
        s.repeating("Run", Repeat.Weekly(1, setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY)))
        s.doneOn(clock, "Run")
        clock.nextDay(s)
        val id = s.data.tasks.first { it.title == "Run" && it.isOpen && it.planned == s.today }.id
        s.completeTask(id)
        s.undoCompletion(id)
        clock.advance(10_001)
        s.tick()
        assertEquals(emptyList(), s.bonuses())
    }
}
