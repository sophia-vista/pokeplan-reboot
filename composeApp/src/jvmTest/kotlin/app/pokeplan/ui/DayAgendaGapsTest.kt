package app.pokeplan.ui

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.Clock
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.ui.integrations.agendaOn
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.minus
import kotlin.test.Test
import kotlin.test.assertEquals

class DayAgendaGapsTest {
    private var now = 1_760_000_000_000L
    private val clock = object : Clock { override fun nowMillis() = now }

    @Test
    fun aPastDayShowsWhatWasDoneAndUpkeepIsInTheAgenda() {
        val store = GameStore(MemoryStorage(), clock).also { it.start("Tester", 25) }
        val model = AppModel(store)
        val chore = model.base.addChore("Water plants", firstDue = store.today).record!!
        model.base.addSchedule("Clean the filter", store.today)
        assertEquals(setOf("chore", "upkeep"), agendaOn(model, store.today).filter { it.module == "BASE" }.map { it.kind }.toSet())

        model.base.complete(chore.id)
        now += 24 * 3_600_000L

        val yesterday = agendaOn(model, store.today.minus(1, DateTimeUnit.DAY)).filter { it.module == "BASE" }
        assertEquals(listOf("Water plants" to "done"), yesterday.map { it.title to it.kind })
    }
}
