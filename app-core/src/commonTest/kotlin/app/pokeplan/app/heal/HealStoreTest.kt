package app.pokeplan.app.heal

import app.pokeplan.app.testing.FakeClock
import app.pokeplan.core.pokemon.PartyIds
import app.pokeplan.core.reward.HealEvent
import app.pokeplan.core.reward.HealKind
import app.pokeplan.core.reward.Reward
import app.pokeplan.heal.ActivityType
import app.pokeplan.heal.Appointment
import app.pokeplan.heal.Food
import app.pokeplan.heal.FoodPortion
import app.pokeplan.heal.FoodRules
import app.pokeplan.heal.MealSlot
import app.pokeplan.heal.Nutrient
import app.pokeplan.heal.Nutrients
import app.pokeplan.heal.HealthNote
import app.pokeplan.heal.Severity
import app.pokeplan.heal.SymptomRecord
import app.pokeplan.heal.DoseStatus
import app.pokeplan.heal.GoalKind
import app.pokeplan.heal.GoalStatus
import app.pokeplan.heal.HealData
import app.pokeplan.heal.HealKinds
import app.pokeplan.heal.HealRules
import app.pokeplan.heal.HealSettings
import app.pokeplan.heal.TodayMetric
import app.pokeplan.heal.MeasureType
import app.pokeplan.heal.MedicationStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.pokeplan.app.AppData
import app.pokeplan.app.GameStore
import app.pokeplan.app.Place
import app.pokeplan.app.Tutorials
import app.pokeplan.app.World
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.app.completeTutorial
import app.pokeplan.app.placeOf
import app.pokeplan.app.pokemon
import app.pokeplan.app.setHealLead
import app.pokeplan.app.setInParty
import app.pokeplan.app.tutorialOffered

class HealStoreTest {

    private val utc = TimeZone.UTC
    private val saturday = LocalDateTime(2026, 11, 7, 18, 0).toInstant(utc).toEpochMilliseconds()

    private class Spy(val inner: GameStore) : World {
        val events = mutableListOf<HealEvent>()
        val keptEvents = mutableListOf<app.pokeplan.core.reward.KeptEvent>()
        override fun kept(event: app.pokeplan.core.reward.KeptEvent): List<Reward>? { keptEvents += event; return inner.kept(event) }
        override fun care(event: app.pokeplan.core.reward.CareEvent) = inner.care(event)
        override fun heal(event: HealEvent): List<Reward>? { events += event; return inner.heal(event) }
    }

    private class Setup(val game: GameStore, val heal: HealStore, val spy: Spy, val clock: FakeClock, val storage: MemoryStorage)

    private fun setup(started: Boolean = true, research: Boolean = true): Setup {
        val clock = FakeClock(saturday)
        val game = GameStore(MemoryStorage(), clock, utc, Random(7))
        if (started) game.start("Sophia", 25)
        val spy = Spy(game)
        val storage = MemoryStorage()
        val heal = HealStore(storage, clock, spy, utc, rng = Random(3))
        if (!research) heal.setFieldResearch(false)
        return Setup(game, heal, spy, clock, storage)
    }

    private val Setup.candies get() = game.data.player.inventory[app.pokeplan.core.pokemon.Items.RARE_CANDY]

    @Test
    fun aWorkoutKeepsItsExercisesAndTemplatesPayNothing() {
        val s = setup()
        val lines = listOf(
            app.pokeplan.heal.ExerciseLine("  Squat  ", sets = 3, reps = 8, load = 60.0, unit = "lb"),
            app.pokeplan.heal.ExerciseLine("   "),
            app.pokeplan.heal.ExerciseLine("Plank", minutes = 2, sets = 500),
        )
        val a = assertNotNull(s.heal.logActivity(ActivityType.STRENGTH, 40, exercises = lines).record)
        assertEquals(listOf("Squat", "Plank"), a.exercises.map { it.name })
        assertEquals("lb", a.exercises[0].unit)
        assertNull(a.exercises[1].sets)

        val candies = s.candies
        val kept = s.spy.keptEvents.size
        val events = s.spy.events.size
        val t = assertNotNull(s.heal.saveTemplate("Leg day", a.type, a.minutes, a.exercises).record)
        assertEquals(candies, s.candies)
        assertEquals(kept, s.spy.keptEvents.size)
        assertEquals(events, s.spy.events.size)
        assertNull(s.heal.saveTemplate("leg day", a.type, a.minutes, a.exercises).record)
        assertNull(s.heal.saveTemplate("  ", a.type, a.minutes, a.exercises).record)

        val again = assertNotNull(s.heal.logActivity(t.type, t.minutes, exercises = t.exercises, templateId = t.id).record)
        assertEquals(t.id, again.templateId)
        assertEquals(a.exercises, s.heal.repeatActivity().record?.exercises)
        s.heal.deleteTemplate(t.id)
        assertTrue(s.heal.data.workoutTemplates.isEmpty())
        assertTrue(HealExport.without(s.heal.data, app.pokeplan.heal.HealKinds.ACTIVITY).activities.isEmpty())
    }

    @Test
    fun aLoggedActivityKeepsOnlyWhatWasEnteredAndPaysOnceWhenFieldResearchIsOn() {
        val s = setup()
        val out = s.heal.logActivity(ActivityType.WALK, 30, note = "  park  ")
        val a = assertNotNull(out.record)
        assertEquals("park", a.note)
        assertEquals(30, a.minutes)
        assertEquals(saturday - 30 * 60_000L, a.startMillis)
        assertTrue(a.paid)
        assertTrue(out.rewards.any { it is Reward.Candies })
        assertTrue(s.candies > 0)
    }

    @Test
    fun theEventLeavingHealCarriesNothingButTheContract() {
        val s = setup()
        s.heal.logActivity(ActivityType.RUN, 45, distanceMeters = 7000, note = "secret")
        s.heal.logDrink(500, "water")
        assertEquals(2, s.spy.events.size)
        for (e in s.spy.events) {
            val text = GameStore.json.encodeToString(HealEvent.serializer(), e)
            assertTrue("secret" !in text && "7000" !in text && "45" !in text && "500" !in text && "water" !in text, text)
            assertEquals("heal", e.module)
            assertEquals(e.ref, e.id.substringAfterLast(':'))
        }
        assertEquals(listOf(HealKind.ACTIVITY, HealKind.PARTICIPATION), s.spy.events.map { it.kind })
        val saved = GameStore.json.encodeToString(AppData.serializer(), s.game.data)
        assertTrue("secret" !in saved && "distanceMeters" !in saved && "RUN" !in saved)
    }

    @Test
    fun fieldResearchIsOnByDefaultAndCanBeTurnedOffWithoutLosingTracking() {
        assertTrue(setup().heal.data.settings.fieldResearch)
        val s = setup(research = false)
        val before = s.candies
        val a = assertNotNull(s.heal.logActivity(ActivityType.WALK, 30).record)
        assertFalse(a.paid)
        assertNotNull(s.heal.logDrink(250).record)
        assertEquals(before, s.candies)
        assertTrue(s.spy.events.isEmpty(), "nothing is sent when Field Research is off")
        assertEquals(30, HealRules.activeMinutes(s.heal.data, s.heal.today))
    }

    @Test
    fun tooShortOrOldOrFutureSessionsAreLoggedButNeverPaid() {
        val s = setup()
        assertFalse(assertNotNull(s.heal.logActivity(ActivityType.WALK, 5).record).paid, "too short")
        assertFalse(assertNotNull(s.heal.logActivity(ActivityType.WALK, 30, endedAtMillis = saturday - 13 * 3_600_000L).record).paid, "backfilled")
        assertFalse(assertNotNull(s.heal.logActivity(ActivityType.WALK, 30, endedAtMillis = saturday + 3_600_000L).record).paid, "not happened yet")
        assertTrue(s.spy.events.isEmpty())
        assertEquals(3, s.heal.data.activities.size)
    }

    @Test
    fun thereIsNoCapOnPaidSessionsAndANewDayStartsFresh() {
        val s = setup()
        val paid = (1..5).count { assertNotNull(s.heal.logActivity(ActivityType.WALK, 20).record).paid }
        assertEquals(5, paid)
        assertEquals(5, s.heal.data.activities.size)
        s.clock.advanceDays(1)
        assertTrue(assertNotNull(s.heal.logActivity(ActivityType.WALK, 20).record).paid)
    }

    @Test
    fun onlyTheDaysFirstDrinkPaysAndNothingPaysForEveryEntry() {
        val s = setup()
        val first = s.heal.logDrink(250)
        val second = s.heal.logDrink(250)
        assertTrue(first.record!!.paid && first.rewards.isNotEmpty())
        assertFalse(second.record!!.paid)
        assertTrue(second.rewards.isEmpty())
        assertEquals(500, HealRules.hydrationOn(s.heal.data, s.heal.today))
    }

    @Test
    fun editingDeletingOrReplayingNeverPaysAgain() {
        val s = setup()
        val a = assertNotNull(s.heal.logActivity(ActivityType.WALK, 30).record)
        val candies = s.candies
        s.heal.updateActivity(a.copy(minutes = 90, type = ActivityType.RUN))
        assertTrue(s.heal.data.activities.single().paid)
        assertEquals(candies, s.candies)
        s.heal.deleteActivity(a.id)
        assertNull(s.game.heal(HealEvent("heal:activity:${a.id}", HealKind.ACTIVITY, saturday, a.id)), "the same event id never pays twice")
        assertEquals(candies, s.candies)
        val restored = HealStore(MemoryStorage(s.storage.text), s.clock, s.spy, utc)
        assertEquals(0, restored.data.activities.size)
        assertEquals(candies, s.candies)
    }

    @Test
    fun theGamePaysTheSameEventIdOnlyOnceEvenWithRoomInTheDay() {
        val s = setup()
        val e = HealEvent("heal:activity:x", HealKind.ACTIVITY, saturday, "x")
        assertNotNull(s.game.heal(e))
        assertNull(s.game.heal(e))
        assertEquals(1, s.game.data.healPaid.size)
    }

    @Test
    fun aTypedMeasurementPaysRecordKeptOnceAndEditingItDoesNot() {
        val s = setup()
        val m = assertNotNull(s.heal.logMeasurement(MeasureType.WEIGHT, 70.0, "kg").record)
        assertEquals(1, s.spy.keptEvents.size)
        assertEquals(app.pokeplan.core.reward.KeptModule.HEAL, s.spy.keptEvents.single().module)
        assertEquals("heal:measurement:${m.id}", s.spy.keptEvents.single().id)
        s.heal.updateMeasurement(m.copy(value = 71.0))
        assertEquals(1, s.spy.keptEvents.size)
    }

    @Test
    fun sleepMeasurementsAndGoalsNeverSendAnything() {
        val s = setup()
        val night = s.heal.logSleep(saturday - 8 * 3_600_000L, saturday).record
        assertNotNull(night)
        assertEquals(480, night.minutes)
        assertNotNull(s.heal.logMeasurement(MeasureType.WEIGHT, 70.0, "kg").record)
        val goal = assertNotNull(s.heal.addGoal(GoalKind.WEEKLY_ACTIVE_MINUTES, 150))
        s.heal.setGoalStatus(goal.id, GoalStatus.PAUSED)
        assertEquals(GoalStatus.PAUSED, s.heal.data.goals.single().status)
        assertTrue(s.spy.events.isEmpty())
        assertNull(s.heal.logSleep(10, 5).record)
        assertEquals("Waking up has to be after falling asleep.", s.heal.logSleep(10, 5).refused)
        assertNull(s.heal.addGoal(GoalKind.WEEKLY_ACTIVE_MINUTES, 0))
    }

    @Test
    fun aNightThatHasNotEndedAndAWeekOfEightDaysAreRefused() {
        val s = setup()
        assertEquals("That night is not over yet.", s.heal.logSleep(saturday - 3_600_000L, saturday + 3_600_000L).refused)
        assertTrue(s.heal.data.sleep.isEmpty())
        assertNull(s.heal.addGoal(GoalKind.WEEKLY_ACTIVE_DAYS, 8))
        assertNotNull(s.heal.addGoal(GoalKind.WEEKLY_ACTIVE_DAYS, 7))
    }

    @Test
    fun aPaidRecordIsSavedAlreadyMarkedInOneWrite() {
        val s = setup()
        var writes = 0
        val stop = s.heal.observe { writes++ }
        val before = writes
        assertTrue(assertNotNull(s.heal.logActivity(ActivityType.RUN, 20).record).paid)
        assertTrue(assertNotNull(s.heal.logDrink(250).record).paid)
        assertEquals(2, writes - before)
        assertTrue(s.heal.data.activities.single().paid && s.heal.data.hydration.single().paid)
        stop()
    }

    @Test
    fun aGoalPausedOrMissedLeavesItsRecordsAndPaysNothingLess() {
        val s = setup()
        s.heal.logActivity(ActivityType.WALK, 20)
        val goal = assertNotNull(s.heal.addGoal(GoalKind.WEEKLY_ACTIVE_MINUTES, 150))
        s.heal.setGoalStatus(goal.id, GoalStatus.ARCHIVED)
        s.heal.deleteGoal(goal.id)
        assertEquals(1, s.heal.data.activities.size)
    }

    @Test
    fun eraseRemovesOneKindAndLeavesEverythingElse() {
        val s = setup()
        s.heal.logActivity(ActivityType.WALK, 30)
        s.heal.logDrink(250)
        s.heal.logSleep(saturday - 7 * 3_600_000L, saturday)
        val candies = s.candies
        val pokemon = s.game.data.player.pokemon.size
        s.heal.erase(HealKinds.SLEEP)
        assertTrue(s.heal.data.sleep.isEmpty())
        assertEquals(1, s.heal.data.activities.size)
        assertEquals(1, s.heal.data.hydration.size)
        assertTrue(s.heal.data.settings.fieldResearch, "settings stay")
        s.heal.eraseAll()
        assertTrue(s.heal.data.activities.isEmpty() && s.heal.data.hydration.isEmpty())
        assertEquals(candies, s.candies)
        assertEquals(pokemon, s.game.data.player.pokemon.size)
    }

    @Test
    fun exportHoldsOnlyTheChosenKindsAndNothingOfTheGame() {
        val s = setup()
        s.heal.logActivity(ActivityType.WALK, 30, note = "park")
        s.heal.logMeasurement(MeasureType.WEIGHT, 70.0, "kg")
        val onlyActivity = s.heal.export(setOf(HealKinds.ACTIVITY))
        assertTrue("park" in onlyActivity && "weight" !in onlyActivity.lowercase())
        assertTrue("pokemon" !in s.heal.export().lowercase() && "pokelife-heal-export" in s.heal.export())
    }

    @Test
    fun hydrationRemindersAreOffByDefaultAndAtMostThree() {
        val s = setup()
        assertTrue(s.heal.data.settings.hydrationReminders.isEmpty())
        s.heal.setHydrationReminders(listOf(10, 12, 14, 16, 12).map { LocalTime(it, 0) })
        assertEquals(listOf(10, 12, 14).map { LocalTime(it, 0) }, s.heal.data.settings.hydrationReminders)
    }

    @Test
    fun nothingPaysBeforeAGameHasStarted() {
        val s = setup(started = false)
        val a = assertNotNull(s.heal.logActivity(ActivityType.WALK, 30).record)
        assertFalse(a.paid, "no trainer yet: tracking still works, the world pays nothing")
    }

    @Test
    fun theHealWalkGivesOneFieldPokemonIntoHealsPartyOnceWithNoRecordStreakOrCap() {
        val s = setup()
        assertTrue(s.game.tutorialOffered(Tutorials.HEAL_WALK))
        val rewards = assertNotNull(s.game.completeTutorial(Tutorials.HEAL_WALK))
        val egg = rewards.filterIsInstance<Reward.Hatched>().single().pokemon
        assertEquals(Place.Party(PartyIds.HEAL), s.game.placeOf(egg.id))
        assertEquals(egg.id, s.game.data.player.healLead?.id)
        assertEquals(app.pokeplan.core.dex.Region.HEAL, s.game.data.origins[egg.id]?.region)
        assertEquals(0, s.game.data.counters["heal-egg-meter"] ?: 0, "no meter")
        assertTrue(s.game.data.healPaid.isEmpty() && s.game.data.activeDays.isEmpty(), "no streak, no event, no cap used")
        assertTrue(s.heal.data.activities.isEmpty() && s.heal.data.hydration.isEmpty(), "no HEAL record")
        assertFalse(s.game.tutorialOffered(Tutorials.HEAL_WALK))
        assertNull(s.game.completeTutorial(Tutorials.HEAL_WALK))
        assertEquals(2, s.game.data.player.pokemon.size)
        assertTrue(assertNotNull(s.heal.logActivity(ActivityType.WALK, 30).record).paid)
    }

    @Test
    fun aPlayerWhoAlreadyLoggedAnActivityIsNotOfferedTheWalk() {
        val s = setup()
        assertFalse(s.game.tutorialOffered(Tutorials.HEAL_WALK, healActivities = 1))
    }

    @Test
    fun theWalkDoesNotMoveTheBuddyOrOtherPartiesAndHealPerksStayInHeal() {
        val s = setup()
        val buddy = s.game.data.player.buddyId
        s.game.completeTutorial(Tutorials.HEAL_WALK)
        assertEquals(buddy, s.game.data.player.buddyId)
        assertTrue(s.game.data.player.party.isEmpty() && s.game.data.player.partyOf(PartyIds.CARE).isEmpty())
        assertTrue(s.game.setInParty(buddy!!, true, PartyIds.HEAL))
        assertEquals(Place.Party(PartyIds.HEAL), s.game.placeOf(buddy))
        assertNull(s.game.data.player.buddyId)
        assertTrue(s.game.setHealLead(buddy))
        assertEquals(buddy, s.game.data.player.healLead?.id)
    }

    @Test
    fun aDrinkCanBeMovedToAnotherMomentAndKeepsItsPayment() {
        val s = setup()
        val d = assertNotNull(s.heal.logDrink(250).record)
        val moved = LocalDateTime(2026, 11, 3, 8, 15).toInstant(utc).toEpochMilliseconds()
        val out = s.heal.updateDrink(d.copy(ml = 300, atMillis = moved, drink = " tea "))
        val e = assertNotNull(out.record)
        assertEquals(300, e.ml)
        assertEquals("tea", e.drink)
        assertEquals(kotlinx.datetime.LocalDate(2026, 11, 3), e.day)
        assertEquals(d.paid, e.paid)
        assertEquals(1, s.heal.data.hydration.size)
        assertNull(s.heal.updateDrink(d.copy(ml = 0)).record)
        assertNull(s.heal.updateDrink(d.copy(id = "gone")).record)
    }

    @Test
    fun aNightAndAMeasurementCanBeCorrectedUnderTheSameRulesAsNewOnes() {
        val s = setup()
        val wake = LocalDateTime(2026, 11, 7, 7, 0).toInstant(utc).toEpochMilliseconds()
        val night = assertNotNull(s.heal.logSleep(wake - 7 * 3_600_000L, wake).record)
        val fixed = assertNotNull(s.heal.updateSleep(night.copy(startMillis = wake - 8 * 3_600_000L + 30 * 60_000L)).record)
        assertEquals(450, fixed.minutes)
        assertNull(s.heal.updateSleep(night.copy(endMillis = night.startMillis)).record)
        assertNull(s.heal.updateSleep(night.copy(endMillis = s.clock.millis + 3 * 3_600_000L)).record)

        val m = assertNotNull(s.heal.logMeasurement(MeasureType.WEIGHT, 60.0, "kg").record)
        val at = LocalDateTime(2026, 11, 1, 6, 30).toInstant(utc).toEpochMilliseconds()
        val edited = assertNotNull(s.heal.updateMeasurement(m.copy(value = 59.4, atMillis = at)).record)
        assertEquals(59.4, edited.value)
        assertEquals(kotlinx.datetime.LocalDate(2026, 11, 1), edited.day)
        assertNull(s.heal.updateMeasurement(m.copy(value = -1.0)).record)
    }

    @Test
    fun anActivityCanBeMovedToAnotherDay() {
        val s = setup()
        val a = assertNotNull(s.heal.logActivity(ActivityType.WALK, 30).record)
        val at = LocalDateTime(2026, 11, 2, 17, 0).toInstant(utc).toEpochMilliseconds()
        val moved = assertNotNull(s.heal.updateActivity(a.copy(startMillis = at, minutes = 45)).record)
        assertEquals(kotlinx.datetime.LocalDate(2026, 11, 2), moved.day)
        assertEquals(a.paid, moved.paid)
    }

    @Test
    fun aMedicationIsKeptAsEnteredAndTakingADoseNeverPays() {
        val s = setup()
        val out = s.heal.addMedication(
            "  Metformin ", " 500 mg ", " with food ", listOf(LocalTime(20, 0), LocalTime(8, 0), LocalTime(8, 0)),
            startDay = LocalDate(2026, 11, 1), supplyLeft = 10, refillAt = 3,
        )
        val m = assertNotNull(out.record)
        assertEquals("Metformin", m.name)
        assertEquals("500 mg", m.strength)
        assertEquals("with food", m.instructions)
        assertEquals(listOf(LocalTime(8, 0), LocalTime(20, 0)), m.times, "sorted and distinct")
        assertEquals(10, m.supplyLeft)
        assertEquals(1, s.heal.data.medications.size)
        assertTrue(s.spy.events.isEmpty() && s.candies == 0, "a medication record never pays")
        assertNull(s.heal.addMedication(" ").record)
        assertNull(s.heal.addMedication("X", times = List(HealRules.MEDICATION_TIMES_MAX + 1) { LocalTime(it, 0) }).record)
    }

    @Test
    fun aTakenDoseUsesOneOfTheSupplyItCountedAndUndoPutsItBack() {
        val s = setup()
        val m = assertNotNull(s.heal.addMedication("Metformin", times = listOf(LocalTime(8, 0), LocalTime(20, 0)), startDay = LocalDate(2026, 11, 1), supplyLeft = 10).record)
        val dose = assertNotNull(s.heal.logDose(m.id, LocalDate(2026, 11, 7), LocalTime(8, 0), DoseStatus.TAKEN).record)
        assertEquals(9, s.heal.data.medications.single().supplyLeft)
        assertNull(s.heal.logDose(m.id, LocalDate(2026, 11, 7), LocalTime(8, 0), DoseStatus.TAKEN).record, "a scheduled dose is logged once")
        s.heal.deleteDose(dose.id)
        assertEquals(10, s.heal.data.medications.single().supplyLeft)
        assertEquals(0, s.heal.data.doses.size)
        assertTrue(s.spy.events.isEmpty() && s.candies == app.pokeplan.core.reward.RewardEngine.KEPT_CANDIES, "a dose pays only the flat record-kept reward, once (4A)")
    }

    @Test
    fun undoGivesSupplyBackOnlyWhenTheDoseTookOneOff() {
        val s = setup()
        val empty = assertNotNull(s.heal.addMedication("A", times = listOf(LocalTime(8, 0)), startDay = LocalDate(2026, 11, 1), supplyLeft = 0).record)
        val untracked = assertNotNull(s.heal.addMedication("B", times = listOf(LocalTime(8, 0)), startDay = LocalDate(2026, 11, 1)).record)
        val d1 = assertNotNull(s.heal.logDose(empty.id, LocalDate(2026, 11, 7), LocalTime(8, 0), DoseStatus.TAKEN).record)
        val d2 = assertNotNull(s.heal.logDose(untracked.id, LocalDate(2026, 11, 7), LocalTime(8, 0), DoseStatus.TAKEN).record)
        assertEquals(false, d1.countedSupply)
        assertEquals(false, d2.countedSupply)
        s.heal.refillMedication(empty.id, 5)
        s.heal.refillMedication(untracked.id, 5)
        s.heal.deleteDose(d1.id)
        s.heal.deleteDose(d2.id)
        assertEquals(listOf(5, 5), s.heal.data.medications.map { it.supplyLeft }, "a dose that took nothing off gives nothing back (7A)")
    }

    @Test
    fun aSkippedDoseIsHistoryButChangesNoSupplyAndAnAsNeededDoseCanBeLogged() {
        val s = setup()
        val m = assertNotNull(s.heal.addMedication("Vitamin D", startDay = LocalDate(2026, 11, 1), supplyLeft = 5).record)
        assertTrue(s.heal.data.medications.single().times.isEmpty(), "no times means as needed")
        val dose = assertNotNull(s.heal.logDose(m.id, LocalDate(2026, 11, 7), LocalTime(13, 5), DoseStatus.SKIPPED).record)
        assertEquals(5, s.heal.data.medications.single().supplyLeft)
        assertEquals(DoseStatus.SKIPPED, dose.status)
        assertNull(s.heal.logDose(m.id, LocalDate(2026, 11, 7), LocalTime(13, 5), DoseStatus.TAKEN).record, "the same entry is not rewritten")
    }

    @Test
    fun pausingStopsTheScheduleAndDeletingTakesItsHistory() {
        val s = setup()
        val m = assertNotNull(s.heal.addMedication("Metformin", times = listOf(LocalTime(8, 0)), startDay = LocalDate(2026, 11, 1)).record)
        s.heal.logDose(m.id, LocalDate(2026, 11, 7), LocalTime(8, 0), DoseStatus.TAKEN)
        s.heal.setMedicationStatus(m.id, MedicationStatus.PAUSED)
        assertEquals(emptyList(), HealRules.medicationTimesOn(s.heal.data.medications.single(), LocalDate(2026, 11, 7)))
        s.heal.setMedicationStatus(m.id, MedicationStatus.ACTIVE)
        assertEquals(listOf(LocalTime(8, 0)), HealRules.medicationTimesOn(s.heal.data.medications.single(), LocalDate(2026, 11, 7)))
        s.heal.deleteMedication(m.id)
        assertTrue(s.heal.data.medications.isEmpty() && s.heal.data.doses.isEmpty(), "the dose log goes with its medication")
    }

    @Test
    fun aRefillIsOnlyTheCountThePlayerTypesAndTheKindEraseCoversBothFamilies() {
        val s = setup()
        val m = assertNotNull(s.heal.addMedication("Metformin", times = listOf(LocalTime(8, 0)), startDay = LocalDate(2026, 11, 1), supplyLeft = 2, refillAt = 3).record)
        assertTrue(HealRules.medicationLowSupply(s.heal.data.medications.single()))
        s.heal.refillMedication(m.id, 30)
        assertEquals(30, s.heal.data.medications.single().supplyLeft)
        assertFalse(HealRules.medicationLowSupply(s.heal.data.medications.single()))
        assertNull(s.heal.refillMedication(m.id, -1).record)
        s.heal.setMedicationRemind(m.id, true)
        assertTrue(s.heal.data.medications.single().remind)
        s.heal.logDose(m.id, LocalDate(2026, 11, 7), LocalTime(8, 0), DoseStatus.TAKEN)
        s.heal.erase(HealKinds.MEDICATIONS)
        assertTrue(s.heal.data.medications.isEmpty() && s.heal.data.doses.isEmpty())
        val export = HealExport.json(HealData(medications = listOf(m), doses = listOf()), setOf(HealKinds.MEDICATIONS))
        assertTrue(export.contains("medications") && export.contains("Metformin") && export.contains("doses"))
        assertTrue(!export.contains("activities"))
    }

    @Test
    fun repeatLastLogsAnotherLikeTheNewestThroughTheOrdinaryCall() {
        val s = setup()
        assertNull(s.heal.repeatActivity().record)
        s.heal.logActivity(ActivityType.WALK, 35, note = "Along the river", distanceMeters = 2000)
        val repeated = assertNotNull(s.heal.repeatActivity().record)
        assertEquals(35, repeated.minutes)
        assertEquals(ActivityType.WALK, repeated.type)
        assertEquals("", repeated.note)
        assertEquals(2, s.heal.data.activities.size)
    }

    @Test
    fun repeatWeightCopiesTheValueButNotTwiceOnTheSameDay() {
        val s = setup()
        val today = s.game.today
        assertNull(s.heal.repeatWeight(today).record)
        s.heal.logMeasurement(MeasureType.WEIGHT, 68.4, "kg", atMillis = saturday - 3 * 86_400_000L)
        val again = assertNotNull(s.heal.repeatWeight(today).record)
        assertEquals(68.4, again.value)
        assertEquals("kg", again.unit)
        assertNull(s.heal.repeatWeight(today).record)
        assertEquals(2, s.heal.data.measurements.size)
    }

    @Test
    fun theTodayChoiceIsStoredInTheHealSettingsAndCanBeTurnedBackOn() {
        val s = setup()
        s.heal.setTodayMetric(TodayMetric.WATER, false)
        s.heal.setTodayMetric(TodayMetric.WEIGHT, true)
        assertFalse(HealRules.onToday(s.heal.data.settings, TodayMetric.WATER))
        assertTrue(HealRules.onToday(s.heal.data.settings, TodayMetric.WEIGHT))
        assertTrue(s.heal.data.settings.showMeasurementsOnToday)
        s.heal.setTodayMetric(TodayMetric.WATER, true)
        s.heal.setTodayMetric(TodayMetric.WEIGHT, false)
        assertEquals(HealSettings().todayHidden, s.heal.data.settings.todayHidden)
        assertFalse(s.heal.data.settings.showMeasurementsOnToday)
    }

    @Test
    fun anOlderSaveWithoutTheNewSettingOpensWithTheOldToday() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val old = json.decodeFromString(HealSettings.serializer(), """{"fieldResearch":true,"showMeasurementsOnToday":true}""")
        assertTrue(old.todayHidden.isEmpty())
        assertTrue(HealRules.onToday(old, TodayMetric.WEIGHT) && HealRules.onToday(old, TodayMetric.ACTIVITY))
    }

    @Test
    fun aDrinksGoalFillsAnEmptyWaterTargetOnceAndStaysStored() {
        val s = setup()
        val goal = assertNotNull(s.heal.addGoal(GoalKind.DAILY_HYDRATION, 1800))
        val opened = HealStore(s.storage, s.clock, s.spy, utc)
        assertEquals(1800, opened.data.settings.hydrationTargetMl)
        assertEquals(goal.id to GoalStatus.ARCHIVED, opened.data.goals.single().let { it.id to it.status })
        opened.setHydrationTarget(null)
        assertNull(HealStore(s.storage, s.clock, s.spy, utc).data.settings.hydrationTargetMl)
    }

    @Test
    fun aDrinksGoalNeverReplacesATargetNorFillsOneOutOfRange() {
        val kept = setup()
        kept.heal.setHydrationTarget(2000)
        kept.heal.addGoal(GoalKind.DAILY_HYDRATION, 1800)
        val opened = HealStore(kept.storage, kept.clock, kept.spy, utc)
        assertEquals(2000, opened.data.settings.hydrationTargetMl)
        assertEquals(GoalStatus.ACTIVE, opened.data.goals.single().status)

        val tiny = setup()
        tiny.heal.addGoal(GoalKind.DAILY_HYDRATION, 8)
        val again = HealStore(tiny.storage, tiny.clock, tiny.spy, utc)
        assertNull(again.data.settings.hydrationTargetMl)
        assertEquals(GoalStatus.ACTIVE, again.data.goals.single().status)
    }

    @Test
    fun againOnAnOlderActivityLogsThatOne() {
        val s = setup()
        val older = assertNotNull(s.heal.logActivity(ActivityType.RUN, 25, endedAtMillis = saturday - 86_400_000L).record)
        s.heal.logActivity(ActivityType.WALK, 40)
        val again = assertNotNull(s.heal.repeatActivity(older).record)
        assertEquals(ActivityType.RUN to 25, again.type to again.minutes)
        assertEquals(3, s.heal.data.activities.size)
    }

    @Test
    fun aPeriodStartMarkedByHandIsKeptOncePerDayNeverAheadAndPaysNothing() {
        val s = setup()
        val day = s.heal.today
        s.heal.markPeriodStart(day)
        s.heal.markPeriodStart(day)
        s.heal.markPeriodStart(LocalDate.fromEpochDays(day.toEpochDays() + 1))
        assertEquals(listOf(day), s.heal.data.periods.map { it.day })
        assertTrue(s.spy.events.isEmpty() && s.spy.keptEvents.isEmpty())
        s.heal.unmarkPeriodStart(day)
        assertTrue(s.heal.data.periods.isEmpty())
    }

    @Test
    fun thePeriodLengthIsKeptWithinItsBoundsAndCanBeTakenBack() {
        val s = setup()
        val day = s.heal.today
        s.heal.markPeriodStart(day)
        s.heal.setPeriodDays(day, 40)
        assertEquals(14, s.heal.data.periods.single().periodDays)
        s.heal.setPeriodDays(day, null)
        assertNull(s.heal.data.periods.single().periodDays)
        assertTrue(s.spy.events.isEmpty() && s.spy.keptEvents.isEmpty())
    }

    @Test
    fun symptomsVisitsAndNotesAreKeptEditedErasedAndPayNothing() {
        val s = setup()
        val symptom = assertNotNull(s.heal.saveSymptom(SymptomRecord("", "Headache", saturday - 3_600_000L, s.heal.today, Severity.MILD)).record)
        assertNotNull(s.heal.saveSymptom(symptom.copy(severity = Severity.STRONG)).record)
        assertEquals(listOf(Severity.STRONG), s.heal.data.symptoms.map { it.severity })
        assertNull(s.heal.saveSymptom(symptom.copy(endMillis = symptom.startMillis - 1)).record)
        assertNull(s.heal.saveSymptom(symptom.copy(id = "", startMillis = saturday + 60_000)).record)
        assertNull(s.heal.saveAppointment(Appointment("", "  ", s.heal.today)).record)
        assertNotNull(s.heal.saveAppointment(Appointment("", "Dentist", s.heal.today, place = "Clinic")).record)
        assertNotNull(s.heal.saveHealthNote(HealthNote("", s.heal.today, "Slept with the window open")).record)
        assertTrue(s.spy.events.isEmpty() && s.spy.keptEvents.isEmpty())
        val export = s.heal.export(setOf(HealKinds.SYMPTOMS))
        assertTrue("Headache" in export && "Dentist" !in export)
        s.heal.erase(HealKinds.APPOINTMENTS)
        assertTrue(s.heal.data.appointments.isEmpty() && s.heal.data.symptoms.size == 1)
        s.heal.eraseAll()
        assertTrue(s.heal.data.symptoms.isEmpty() && s.heal.data.healthNotes.isEmpty())
    }

    @Test
    fun foodsAndMealsKeepUnknownsAndPayOnceADayTogetherWithDrinks() {
        val s = setup()
        val rice = assertNotNull(s.heal.saveFood(Food("", "Rice", "1 cup", Nutrients(mapOf(Nutrient.KCAL to 242.0, Nutrient.PROTEIN to 4.4)))).record)
        val egg = assertNotNull(s.heal.saveFood(Food("", "Egg", nutrients = Nutrients(mapOf(Nutrient.KCAL to 78.0)))).record)
        assertTrue(s.spy.events.isEmpty(), "saving a food pays nothing")
        val first = assertNotNull(s.heal.logFood(rice.id, 2.0, MealSlot.LUNCH).record)
        assertTrue(first.paid)
        s.heal.logDrink(250)
        assertFalse(assertNotNull(s.heal.logFood(egg.id, 1.0, MealSlot.LUNCH).record).paid)
        assertEquals(1, s.spy.events.size)
        val total = FoodRules.total(FoodRules.onDay(s.heal.data, s.heal.today).map { it.total })
        assertEquals(562.0, total.known[Nutrient.KCAL])
        assertTrue(Nutrient.PROTEIN in total.incomplete && Nutrient.KCAL !in total.incomplete)

        val dish = assertNotNull(s.heal.saveFood(Food("", "Egg rice", parts = listOf(FoodPortion(rice.id, 1.0), FoodPortion(egg.id, 2.0)), makes = 2.0)).record)
        assertEquals(199.0, dish.nutrients[Nutrient.KCAL])
        assertNull(dish.nutrients[Nutrient.PROTEIN], "an unknown part leaves the recipe unknown")

        val saved = assertNotNull(s.heal.saveMealOf("Usual", s.heal.data.meals).record)
        assertEquals(2, assertNotNull(s.heal.logSavedMeal(saved.id, MealSlot.DINNER).record).size)
        s.heal.saveFood(rice.copy(nutrients = Nutrients()))
        assertEquals(484.0, s.heal.data.meals.first().total[Nutrient.KCAL], "a past day keeps its own figures")

        s.heal.deleteFood(egg.id)
        assertEquals(listOf(rice.id), s.heal.data.savedMeals.single().parts.map { it.foodId })
        s.heal.erase(HealKinds.FOODS)
        assertTrue(s.heal.data.foods.isEmpty() && s.heal.data.savedMeals.isEmpty() && s.heal.data.meals.size == 4)
    }

    @Test
    fun repeatingADayCopiesItsMealsIntoTheSameSlots() {
        val s = setup()
        val food = assertNotNull(s.heal.saveFood(Food("", "Pandesal")).record)
        val yesterday = LocalDate.fromEpochDays(s.heal.today.toEpochDays() - 1)
        s.heal.logFood(food.id, 2.0, MealSlot.BREAKFAST, s.heal.noonOf(yesterday))
        assertEquals(1, assertNotNull(s.heal.repeatDay(yesterday).record).size)
        assertEquals(listOf(MealSlot.BREAKFAST to 2.0), FoodRules.onDay(s.heal.data, s.heal.today).map { it.slot to it.portions })
        assertNull(s.heal.repeatDay(LocalDate.fromEpochDays(s.heal.today.toEpochDays() - 9)).record)
    }

    @Test
    fun aFoodTableIsAddOnlyAndAFoodIsCopiedOutOfItWhenUsed() {
        val s = setup()
        val rows = listOf(Food("", "Rice", "1 cup", Nutrients(mapOf(Nutrient.KCAL to 205.0))), Food("", "rice", "1 CUP"), Food("", "Egg"))
        assertEquals(2, s.heal.importFoodTable(rows))
        assertEquals(0, s.heal.importFoodTable(rows))
        assertTrue(s.heal.data.foods.isEmpty())
        val rice = s.heal.data.foodTable.first { it.name == "Rice" }
        val kept = assertNotNull(s.heal.keepTableFood(rice.id))
        assertEquals(kept.id, assertNotNull(s.heal.keepTableFood(rice.id)).id)
        assertEquals(1, s.heal.data.foods.size)
        s.heal.erase(HealKinds.FOODS)
        assertTrue(s.heal.data.foodTable.isEmpty() && s.heal.data.foods.isEmpty())
    }

    @Test
    fun drinkSizesAreKeptSortedAndTheUsualOnesAreNotStored() {
        val s = setup()
        assertEquals(listOf(150, 250, 330, 500), HealRules.drinkSizes(s.heal.data.settings))
        s.heal.setDrinkSizes(listOf(750, 200, 250, 200, 0, 9000))
        assertEquals(listOf(200, 250, 750), HealRules.drinkSizes(s.heal.data.settings))
        assertEquals(listOf(200, 250, 750), HealRules.drinkSizes(HealStore(s.storage, s.clock, s.spy, utc).data.settings), "they survive a restart")
        s.heal.setDrinkSizes(listOf(500, 330, 250, 150))
        assertNull(s.heal.data.settings.drinkSizesMl)
        s.heal.setDrinkSizes(listOf(1, 2, 3, 4, 5, 6, 7))
        assertEquals(6, HealRules.drinkSizes(s.heal.data.settings).size)
        s.heal.setDrinkSizes(emptyList())
        assertEquals(HealRules.USUAL_DRINKS_ML, HealRules.drinkSizes(s.heal.data.settings))
    }

    @Test
    fun aNewDrinkSizeIsCheckedBeforeItIsAdded() {
        val six = listOf(100, 200, 300, 400, 500, 600)
        assertTrue(HealRules.checkDrinkSize(listOf(250), 750) is app.pokeplan.kit.Check.Ok)
        listOf(listOf(250) to 250, six to 700, listOf(250) to 0, listOf(250) to 5001).forEach { (sizes, ml) ->
            assertTrue(HealRules.checkDrinkSize(sizes, ml) is app.pokeplan.kit.Check.Refused, "$ml")
        }
    }
}
