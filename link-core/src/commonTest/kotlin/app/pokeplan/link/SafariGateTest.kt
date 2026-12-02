package app.pokeplan.link

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SafariGateTest {
    private val bare = LinkData(people = listOf(Person("p", "Ana")))

    @Test fun aBareCardIsNotEnough() {
        assertEquals(0, SafariGate.details(bare, "p"))
        assertFalse(SafariGate.ready(bare, "p"))
        assertEquals(SafariGate.DETAILS_NEEDED, SafariGate.missing(bare, "p"))
    }

    @Test fun eachKindCountsOnceHoweverMuchIsInIt() {
        val ana = Person("p", "Ana", phone = "1", email = "a@b.c", address = "x", organization = "Org", role = "Boss", category = "Friends", tags = listOf("a", "b"))
        assertEquals(3, SafariGate.details(LinkData(people = listOf(ana)), "p"))
        assertTrue(SafariGate.ready(LinkData(people = listOf(ana)), "p"))
    }

    @Test fun aNoteADateAndAMemoryCount() {
        val data = bare.copy(
            notes = listOf(PersonNote("n", "p", "Likes tea"), PersonNote("blank", "p", " ")),
            dates = listOf(ImportantDate("d", DateKind.BIRTHDAY, "Birthday", 5, 2, personId = "p")),
            memories = listOf(Memory("m", "Lunch", personIds = listOf("p"))),
        )
        assertEquals(3, SafariGate.details(data, "p"))
        assertEquals(0, SafariGate.missing(data, "p"))
    }

    @Test fun otherPeoplesRecordsDoNotCount() {
        val data = bare.copy(notes = listOf(PersonNote("n", "other", "Hi")), memories = listOf(Memory("m", "Lunch", personIds = listOf("other"))))
        assertEquals(0, SafariGate.details(data, "p"))
    }
}
