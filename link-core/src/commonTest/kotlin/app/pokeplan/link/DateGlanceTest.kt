package app.pokeplan.link

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class DateGlanceTest {
    private val today = LocalDate(2026, 12, 23)

    private fun date(id: String, kind: DateKind, title: String, month: Int, day: Int, person: String? = "p") =
        ImportantDate(id, kind, title, month, day, personId = person)

    private val data = LinkData(
        people = listOf(Person("p", "Ana Reyes")),
        dates = listOf(
            date("1", DateKind.BIRTHDAY, "Birthday", 12, 23),
            date("2", DateKind.ANNIVERSARY, "Anniversary", 12, 26),
            date("3", DateKind.CUSTOM, "Visa renewal", 12, 28, person = null),
            date("4", DateKind.CUSTOM, "Far away", 6, 1),
        ),
    )

    @Test
    fun linesUseFirstNamesAndTheKind() {
        assertEquals(listOf("Ana, birthday", "Ana, anniversary", "Visa renewal"), DateGlance.lines(data, today).map { it.text })
    }

    @Test
    fun countsNeverName() {
        assertEquals(listOf("Today: 1 date", "This week: 2 more"), DateGlance.counts(DateGlance.lines(data, today)))
        assertEquals(listOf("No dates this week"), DateGlance.counts(emptyList()))
    }
}
