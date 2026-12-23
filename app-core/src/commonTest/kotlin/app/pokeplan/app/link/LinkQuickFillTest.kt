package app.pokeplan.app.link

import app.pokeplan.app.GameStore
import app.pokeplan.app.storage.MemoryStorage
import app.pokeplan.link.LinkFill
import app.pokeplan.link.LinkRules
import app.pokeplan.link.birthdayOf
import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LinkQuickFillTest {
    private val clock = object : app.pokeplan.app.storage.Clock {
        override fun nowMillis(): Long = 1_772_452_800_000
    }
    private val game = GameStore(MemoryStorage(), clock, TimeZone.UTC, Random(7)).also { it.start("Sophia", 25) }
    private val link = LinkStore(MemoryStorage(), clock, game, TimeZone.UTC, rng = Random(3))

    private fun cards() = LinkFill.cards(link.data)

    @Test
    fun aPersonPaysOnceHoweverManyCardsAreFilled() {
        val id = link.addPerson("Ana Reyes").record!!.id
        val (group, birthday, contact) = cards().map { it.id }
        val before = game.data.player.coins
        assertTrue(link.filled(birthday, LinkFill.date(null, 3, 14)).rewards.isNotEmpty())
        val after = game.data.player.coins
        assertEquals(10, after - before)
        assertTrue(link.filled(group, "Friends").rewards.isEmpty())
        assertTrue(link.filled(contact, "ana@example.com").rewards.isEmpty())
        assertEquals(after, game.data.player.coins)
        val person = link.data.people.first { it.id == id }
        assertEquals(listOf("Friends"), LinkRules.groupNames(link.data, person))
        assertEquals("ana@example.com", person.email)
        assertEquals(14, link.data.birthdayOf(id)!!.day)
        assertTrue(cards().isEmpty())
    }

    @Test
    fun undoEmptiesWhatTheCardFilled() {
        link.addPerson("Ana Reyes")
        val made = cards().map { it.id }
        link.filled(made[0], "Work")
        link.filled(made[1], LinkFill.date(1994, 3, 14))
        link.filled(made[2], "0917 000 1111")
        made.forEach { link.unfill(it) }
        assertEquals(made, cards().map { it.id })
    }

    @Test
    fun anImpossibleDateIsRefused() {
        link.addPerson("Ana Reyes")
        val out = link.filled(cards()[1].id, LinkFill.date(null, 2, 31))
        assertTrue(out.refused != null && out.rewards.isEmpty())
    }
}
