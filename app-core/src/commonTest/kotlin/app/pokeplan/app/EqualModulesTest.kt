package app.pokeplan.app

import app.pokeplan.app.quest.Quests
import app.pokeplan.app.quest.RequirementKind
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.core.life.LifeModule
import app.pokeplan.core.life.PokemonMethod
import app.pokeplan.core.reward.BaseEvent
import app.pokeplan.core.reward.BaseKind
import app.pokeplan.core.reward.CareEvent
import app.pokeplan.core.reward.CareKind
import app.pokeplan.core.reward.HealEvent
import app.pokeplan.core.reward.HealKind
import app.pokeplan.core.reward.KeptEvent
import app.pokeplan.core.reward.KeptModule
import app.pokeplan.core.reward.LinkEvent
import app.pokeplan.core.reward.LinkMoment
import app.pokeplan.core.reward.MintEvent
import app.pokeplan.core.reward.MintKind
import app.pokeplan.core.reward.Reward
import app.pokeplan.plan.Rank
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import app.pokeplan.app.plan.addEvent
import app.pokeplan.app.plan.addSubtask
import app.pokeplan.app.plan.addTask
import app.pokeplan.app.plan.completeTask
import app.pokeplan.app.plan.deleteTask
import app.pokeplan.app.plan.makeEvent
import app.pokeplan.app.plan.undoMakeEvent
import app.pokeplan.app.plan.reopen
import app.pokeplan.app.plan.saveCountdown
import app.pokeplan.app.plan.welcomeBackDue

class EqualModulesTest {
    private val utc = TimeZone.UTC
    private var millis = at(2026, 12, 1, 12)

    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0) = LocalDateTime(y, m, d, h, min).toInstant(utc).toEpochMilliseconds()

    private fun store() = GameStore(MemoryStorage(), { millis }, utc, Random(5)).also { it.start("Red", 25) }

    private var n = 0

    private fun GameStore.act(module: LifeModule): List<Reward>? {
        val id = "x${n++}"
        return when (module) {
            LifeModule.PLAN -> { completeTask(addTask(id, Rank.C).id); millis += 10_001; tick(); emptyList() }
            LifeModule.CARE -> care(CareEvent(CareKind.ROUTINE, millis))
            LifeModule.HEAL -> heal(HealEvent("heal:$id", HealKind.ACTIVITY, millis, id))
            LifeModule.MINT -> mint(MintEvent("mint:$id", MintKind.LOGGED, millis, id))
            LifeModule.BASE -> base(BaseEvent("home:$id", BaseKind.CHORE, millis, id))
            LifeModule.LINK -> link(LinkEvent("link:$id", LinkMoment.MEMORY, millis, id))
        }
    }

    @Test
    fun anyModuleMakesADayActiveAndKeepsTheWelcomeBackGiftForRealAbsences() {
        for (module in LifeModule.entries) {
            millis = at(2026, 12, 1, 12)
            val s = store()
            repeat(8) { s.act(module); millis += 24 * 3_600_000L }
            assertEquals(8, s.data.activeDays.size, module.label)
            assertFalse(s.welcomeBackDue(), module.label)
            millis += 8 * 24 * 3_600_000L
            assertTrue(s.welcomeBackDue(), module.label)
        }
    }

    @Test
    fun theDayTurnsAtFourInEveryModule() {
        millis = at(2026, 12, 2, 1)
        val s = store()
        s.act(LifeModule.HEAL)
        s.act(LifeModule.PLAN)
        assertEquals(setOf(LocalDate(2026, 12, 1)), s.data.activeDays)
    }

    @Test
    fun aTaskCountsForTheDayItWasDoneEvenWhenItSettlesTheNextMorning() {
        millis = at(2026, 12, 1, 22)
        val s = store()
        s.completeTask(s.addTask("Late", Rank.C).id)
        millis = at(2026, 12, 2, 9)
        s.tick()
        assertEquals(setOf(LocalDate(2026, 12, 1)), s.data.activeDays)
    }

    @Test
    fun everyMethodBringsAPokemonAtItsPaceAndMeetingItUsesItUp() {
        for (method in PokemonMethod.entries.filter { it != PokemonMethod.MYSTERY_GIFT && it != PokemonMethod.UNOWN && it != PokemonMethod.HOT_SPRING && it != PokemonMethod.DREAM_WORLD && it != PokemonMethod.BILL_TRADE && it.module != LifeModule.BASE || it == PokemonMethod.SECRET_BASE }) {
            val s = store()
            fun step() {
                if (method == PokemonMethod.of(method.module)) assertNotNull(s.act(method.module)) else s.healFound(method)
            }
            val (actions, found) = when (method) {
                PokemonMethod.HONEY_TREE, PokemonMethod.POKE_RADAR, PokemonMethod.GIMMIGHOUL_COINS, PokemonMethod.SECRET_BASE -> 1 to 1
                PokemonMethod.SNAP -> 1 to 4
                PokemonMethod.SAFARI_ZONE -> 4 to 1
                PokemonMethod.POKEMON_SLEEP, PokemonMethod.FISHING_ROD, PokemonMethod.POKEMON_CENTER -> 2 to 1
                else -> error("no pace for ${method.label}")
            }
            repeat(actions - 1) { step() }
            assertTrue(s.encounters(method.module).isEmpty(), method.label)
            step()
            assertEquals(found, s.encounters(method.module).size, method.label)
            val e = s.encounters(method.module).first()
            millis = e.readyAtMillis
            val rewards = assertNotNull(s.meet(e.id, e.options.first().speciesId), method.label)
            val got = rewards.filterIsInstance<Reward.Hatched>().single().pokemon
            assertEquals(method.module.partyId, got.partyId)
            assertEquals(method.name, s.data.origins.getValue(got.id).how.name, "the Pokémon remembers where it came from")
            assertNull(s.meet(e.id, e.options.first().speciesId), "used once")
        }
    }

    @Test
    fun writingOnSevenDifferentDaysBringsOneUnown() {
        val s = store()
        repeat(6) { day ->
            millis = at(2026, 12, 1 + day, 12)
            s.wrote(millis)
            s.wrote(millis)
        }
        assertTrue(s.encounters(LifeModule.PLAN).isEmpty())
        millis = at(2026, 12, 7, 12)
        s.wrote(millis)
        val e = s.encounters(LifeModule.PLAN).single()
        val got = assertNotNull(s.meet(e.id, 201)).filterIsInstance<Reward.Hatched>().single().pokemon
        assertEquals(201, got.speciesId)
        assertEquals("UNOWN", s.data.origins.getValue(got.id).how.name)
    }

    @Test
    fun aBigImportPaysEveryRowButBringsOnePokemonAndNoActiveDay() {
        val s = store()
        val rows = (1..300).map { MintEvent("mint:row$it", MintKind.LOGGED, millis, "row$it", bulk = true) }
        val candies = assertNotNull(s.mintAll(rows)).filterIsInstance<Reward.Candies>().sumOf { it.amount }
        assertTrue(candies >= 300)
        assertEquals(1, s.encounters(LifeModule.MINT).size)
        assertTrue(s.data.activeDays.isEmpty())
        assertNull(s.mintAll(rows), "each row pays once")
    }

    @Test
    fun aTaskBecomesAnEventWithItsWordsAndPaysNothing() {
        val s = store()
        val task = s.addTask("Dentist", Rank.C, LocalDate(2026, 12, 4))
        s.addSubtask(task.id, "Bring the card")
        val before = s.data.player
        val event = assertNotNull(s.makeEvent(task.id))
        assertEquals(LocalDate(2026, 12, 4), event.day)
        assertTrue(event.allDay)
        assertEquals("- Bring the card", event.description)
        assertTrue(s.data.tasks.single { it.id == task.id }.state == app.pokeplan.plan.TaskState.DELETED)
        assertEquals(before, s.data.player)
        s.undoMakeEvent(event.id, task.id)
        assertTrue(s.data.events.isEmpty())
        assertTrue(s.data.tasks.single { it.id == task.id }.state == app.pokeplan.plan.TaskState.OPEN)
    }

    @Test
    fun aCountdownMadeAheadBringsOneMysteryGiftAndARepeatingOneNone() {
        val s = store()
        s.saveCountdown(null, "Trip", LocalDate(2026, 12, 3), 0, 7, since = false)
        s.saveCountdown(null, "Birthday", LocalDate(2026, 12, 3), 12, null, since = false)
        s.tick()
        millis = at(2026, 12, 3, 12)
        s.tick()
        s.tick()
        assertEquals(1, s.encounters(LifeModule.PLAN).size)
    }

    @Test
    fun aOneOffEventSeenAheadBringsOneMysteryGift() {
        val s = store()
        val e = s.addEvent("Concert", LocalDate(2026, 12, 3), kotlinx.datetime.LocalTime(19, 0), 60)
        s.addEvent("Lunch", LocalDate(2026, 12, 1), kotlinx.datetime.LocalTime(13, 0), 60)
        s.tick()
        assertTrue(s.encounters(LifeModule.PLAN).isEmpty())
        millis = at(2026, 12, 3, 8)
        s.tick(); s.tick()
        assertEquals(1, s.encounters(LifeModule.PLAN).size, "the concert, not the lunch added on its own day")
        assertTrue(e != null)
        millis = at(2026, 12, 4, 8)
        s.tick()
        assertEquals(1, s.encounters(LifeModule.PLAN).size)
    }

    @Test
    fun aModuleWithItsRewardsOffPaysNothingLaterEither() {
        for (module in LifeModule.entries) {
            val s = store()
            s.setRewards(module, false)
            val before = s.data.player
            val task = if (module == LifeModule.PLAN) s.addTask("Quiet", Rank.A) else null
            if (task != null) { s.completeTask(task.id); millis += 10_001; s.tick() } else assertNull(s.act(module), module.label)
            assertEquals(before, s.data.player, module.label)
            assertTrue(s.data.activeDays.isEmpty(), module.label)
            s.setRewards(module, true)
            if (task != null) { s.reopen(task.id); s.completeTask(task.id); millis += 10_001; s.tick(); assertEquals(before, s.data.player, "no back pay") }
        }
    }

    @Test
    fun everyQuestCanBeFilledWithoutPlan() {
        val s = store()
        val state = QuestState(millis)
        val days = (0 until 60).associate { LocalDate(2026, 12, 1).let { d -> LocalDate.fromEpochDays(d.toEpochDays() + it) } to mapOf("care:routine:quick" to 3, "home:chore:done" to 3, "care:calm_break:done" to 2) }
        val d = s.data.copy(lifeDays = days, activeDays = days.keys)
        val stuck = Quests.all.filterNot { Quests.isComplete(it, state, d, utc) }.map { it.id }
        assertEquals(listOf("uxie"), stuck, "Uxie is about learning: focus and notes")
    }

    @Test
    fun uxieAsksForFocusAndNotesAndANoteDayCounts() {
        val s = store()
        val uxie = Quests.get("uxie")!!
        assertEquals(listOf(RequirementKind.FOCUS_SESSIONS to 15, RequirementKind.NOTE_DAYS to 5), uxie.requirements.map { it.kind to it.target })
        val state = QuestState(millis)
        s.kept(KeptEvent("plan:note:1", KeptModule.PLAN, millis))
        assertEquals(1, Quests.current(uxie.requirements[1], state, s.data, utc))
    }

    @Test
    fun addingToAnOldNoteCountsItsDayForUxieAndPaysNothing() {
        val s = store()
        val notes = app.pokeplan.app.notes.NotesStore(MemoryStorage(), s, { millis }, { "2026-12-22" })
        notes.write(app.pokeplan.plan.notes.Note("n", body = "Twenty characters and some more"))
        val state = QuestState(millis)
        val need = Quests.get("uxie")!!.requirements[1]
        assertEquals(1, Quests.current(need, state, s.data, utc), "a paid note and its writing are one day")
        millis += 24 * 3_600_000L
        val before = s.data.player
        assertTrue(notes.write(notes.note("n")!!.let { it.copy(body = it.body + " and a word") }).isEmpty())
        assertEquals(2, Quests.current(need, state, s.data, utc))
        assertEquals(before, s.data.player)
        millis += 24 * 3_600_000L
        notes.write(notes.note("n")!!.copy(body = "Less"))
        notes.import(app.pokeplan.plan.notes.Note("", body = "An imported note with many words"), replace = false)
        assertEquals(2, Quests.current(need, state, s.data, utc), "removing words and importing are not writing")
    }

    @Test
    fun deletingAFinishedTaskTakesNoQuestProgressAway() {
        val s = store()
        val state = QuestState(millis)
        val req = Quests.all.first { q -> q.requirements.any { it.kind == RequirementKind.THINGS_DONE } }.requirements.first { it.kind == RequirementKind.THINGS_DONE }
        val task = s.addTask("Done", Rank.C)
        s.completeTask(task.id); millis += 10_001; s.tick()
        assertEquals(1, Quests.current(req, state, s.data, utc))
        s.deleteTask(task.id)
        assertEquals(1, Quests.current(req, state, s.data, utc))
    }

    @Test
    fun whatWasDoneEarlierOnTheDayAQuestIsAcceptedDoesNotCount() {
        val s = store()
        s.act(LifeModule.CARE); s.act(LifeModule.CARE)
        val state = QuestState(millis, before = s.data.lifeDays.values.single())
        s.act(LifeModule.CARE)
        val req = Quests.all.flatMap { it.requirements }.first { it.kind == RequirementKind.THINGS_DONE }
        assertEquals(1, Quests.current(req, state, s.data, utc))
    }
}
