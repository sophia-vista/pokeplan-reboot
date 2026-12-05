package app.pokeplan.link

import app.pokeplan.kit.FillEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LinkFillTest {
    private val settings = LinkSettings(categories = listOf("Family", "Friends"))

    @Test fun aPersonWithNoCategoryGetsAPickCard() {
        val data = LinkData(people = listOf(Person("1", "Ana", organization = "Acme")), settings = settings)
        val card = LinkFill.cards(data).single()
        assertEquals("LINK:1:category", card.id)
        assertEquals(FillEntry.PICK, card.entry)
        assertEquals(listOf("Family", "Friends"), card.choices.map { it.key })
        assertEquals("Acme", card.detail)
    }

    @Test fun skipsCategorisedPeopleMeAndNoCategoriesAtAll() {
        val data = LinkData(people = listOf(Person("1", "Ana", category = "Family"), Person("2", "Me", isMe = true)), settings = settings)
        assertTrue(LinkFill.cards(data).isEmpty())
        assertTrue(LinkFill.cards(LinkData(people = listOf(Person("3", "Bo")))).isEmpty())
    }

    @Test fun favouritesFirstAndPreferredNameShown() {
        val data = LinkData(people = listOf(Person("1", "Ana", updatedMillis = 9), Person("2", "Robert", preferred = "Bob", favorite = true)), settings = settings)
        assertEquals(listOf("Bob", "Ana"), LinkFill.cards(data).map { it.title })
    }
}
