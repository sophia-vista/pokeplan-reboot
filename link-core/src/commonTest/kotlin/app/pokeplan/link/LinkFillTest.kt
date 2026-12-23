package app.pokeplan.link

import app.pokeplan.kit.FillEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LinkFillTest {
    @Test fun aPersonWithNothingGetsThreeCards() {
        val cards = LinkFill.cards(LinkData(people = listOf(Person("1", "Ana", organization = "Acme"))))
        assertEquals(listOf("LINK:1:group", "LINK:1:birthday", "LINK:1:contact"), cards.map { it.id })
        assertEquals(listOf(FillEntry.PICK, FillEntry.DATE, FillEntry.TEXT), cards.map { it.entry })
        assertEquals(listOf("Family", "Friends", "Work"), cards.first().choices.map { it.key })
        assertEquals("Acme", cards.first().detail)
    }

    @Test fun ownGroupsFollowTheBuiltInOnesOnce() {
        val data = LinkData(people = listOf(Person("1", "Ana")), settings = LinkSettings(groups = listOf(LinkGroup("g", "Climbing"), LinkGroup("f", "family"))))
        assertEquals(listOf("Family", "Friends", "Work", "Climbing"), LinkFill.cards(data).first().choices.map { it.key })
    }

    @Test fun filledFieldsMeAndArchivedPeopleGiveNoCard() {
        val data = LinkData(
            people = listOf(
                Person("1", "Ana", groupIds = listOf("g"), email = "a@b.co"), Person("2", "Me", isMe = true), Person("3", "Old", archived = true),
            ),
            dates = listOf(ImportantDate("d", DateKind.BIRTHDAY, "Birthday", 3, 3, personId = "1")),
        )
        assertTrue(LinkFill.cards(data).isEmpty())
    }

    @Test fun favouritesFirstAndPreferredNameShown() {
        val data = LinkData(people = listOf(Person("1", "Ana", updatedMillis = 9), Person("2", "Robert", preferred = "Bob", favorite = true)))
        assertEquals(listOf("Bob", "Ana"), LinkFill.cards(data).map { it.title }.distinct())
    }

    @Test fun datesRoundTripWithAndWithoutAYear() {
        assertEquals(Triple(null, 3, 14), LinkFill.readDate(LinkFill.date(null, 3, 14)))
        assertEquals(Triple(1994, 3, 14), LinkFill.readDate(LinkFill.date(1994, 3, 14)))
        assertEquals(null, LinkFill.readDate("march"))
    }
}
