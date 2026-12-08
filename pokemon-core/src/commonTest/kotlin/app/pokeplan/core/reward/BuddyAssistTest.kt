package app.pokeplan.core.reward

import app.pokeplan.core.pokemon.BasePerks
import app.pokeplan.core.pokemon.CarePerks
import app.pokeplan.core.pokemon.HealPerks
import app.pokeplan.core.pokemon.Ids
import app.pokeplan.core.pokemon.LinkPerks
import app.pokeplan.core.pokemon.MintPerks
import app.pokeplan.core.pokemon.PerkBucket
import app.pokeplan.core.pokemon.PerkSource
import app.pokeplan.core.pokemon.Perks
import app.pokeplan.core.pokemon.pokemon
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The global buddy's type perk is one assist in every module (REP-128). */
class BuddyAssistTest {
    private val eevee = pokemon(Ids.EEVEE, level = 100, friendship = 255)
    private val pikachu = pokemon(Ids.PIKACHU, level = 100, friendship = 255)

    @Test
    fun planCountsTheBuddyAsOneAssistWithNoLead() {
        val own = Perks.typePerks(pikachu).getValue(PerkBucket.SHINY_HUNTER)
        val total = Perks.total(null, emptyList(), companion = pikachu)
        assertEquals(own * Perks.ASSIST_SHARE, total[PerkBucket.SHINY_HUNTER], 1e-9)
        assertEquals(0.0, Perks.total(null)[PerkBucket.SHINY_HUNTER], 1e-9, "no buddy, no assist")
    }

    @Test
    fun theBuddyAssistIsListedAsASourceAndCountsOnlyItsTypePerk() {
        val sources = Perks.sources(null, emptyList(), emptyList(), pikachu)
        assertTrue(sources.isNotEmpty() && sources.all { it.kind == PerkSource.Kind.GLOBAL_BUDDY })
        val held = pikachu.copy(heldItem = "leftovers", ability = "Technician")
        assertEquals(Perks.total(null, emptyList(), companion = pikachu).percent, Perks.total(null, emptyList(), companion = held).percent, "ability and held item do not count")
    }

    @Test
    fun everyLifeModuleCountsItToo() {
        val share = Perks.ASSIST_SHARE
        assertEquals(CarePerks.typePerks(eevee).mapValues { it.value * share }, CarePerks.total(null, companion = eevee))
        assertEquals(HealPerks.typePerks(eevee).mapValues { it.value * share }, HealPerks.total(null, companion = eevee))
        assertEquals(MintPerks.typePerks(eevee).mapValues { it.value * share }, MintPerks.total(null, companion = eevee))
        assertEquals(BasePerks.typePerks(eevee).mapValues { it.value * share }, BasePerks.total(null, companion = eevee))
        assertEquals(LinkPerks.typePerks(eevee).mapValues { it.value * share }, LinkPerks.total(null, companion = eevee))
        assertTrue(CarePerks.total(null, companion = eevee).isNotEmpty())
    }

    @Test
    fun theBuddyAssistStaysInsideTheBucketCap() {
        val crowd = List(6) { eevee.copy(id = "x$it") }
        assertTrue(CarePerks.total(crowd.first(), crowd, companion = eevee).values.all { it <= Perks.BUCKET_CAP })
        assertTrue(Perks.total(eevee, crowd, companion = eevee).percent.values.all { it <= Perks.BUCKET_CAP })
    }

    @Test
    fun theBuddyFindIsRareNeedsABuddyAndAddsOneBerry() {
        val withBuddy = Outcome(PlayerState(pokemon = listOf(eevee), buddyId = eevee.id), emptyList())
        val without = Outcome(PlayerState(pokemon = listOf(eevee)), emptyList())
        var finds = 0
        for (seed in 0 until 2000) {
            val out = BuddyFind.add(withBuddy, Random(seed))
            if (out.rewards.isNotEmpty()) {
                finds++
                assertTrue(out.rewards.single() is Reward.ItemDrop)
            }
            assertEquals(without, BuddyFind.add(without, Random(seed)), "no buddy, no find")
        }
        assertTrue(finds in 30..100, "about 3% of 2000, got $finds")
    }
}
