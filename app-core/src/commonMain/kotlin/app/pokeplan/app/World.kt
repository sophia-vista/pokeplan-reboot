package app.pokeplan.app

import app.pokeplan.core.reward.BefriendEvent
import app.pokeplan.core.reward.CareEvent
import app.pokeplan.core.reward.HealEvent
import app.pokeplan.core.reward.KeptEvent
import app.pokeplan.core.reward.BaseEvent
import app.pokeplan.core.reward.LinkEvent
import app.pokeplan.core.reward.MintEvent
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.SafariEvent

data class SafariDay(val visited: Boolean)

/**
 * The flat "record kept" reward (owner, 12 December 2026, review question 4A): a store calls it once when the player keeps a
 * record that earns nothing else, with an id that names the record (`care:journal:<id>`). One record pays once.
 */
interface KeptWorld {
    fun kept(event: KeptEvent): List<Reward>? = null

    /** Something was written in a note at [nowMillis]: pays nothing, only counts the day for a quest. Carries no note id. */
    fun wrote(nowMillis: Long) {}
}

/** What CARE asks of the rest of the app: pay an event, and the friends, berries and luck a visit uses. */
interface CareWorld : KeptWorld {
    fun care(event: CareEvent): List<Reward>?

    fun befriend(event: BefriendEvent): List<Reward>? = null

    /** How many more friends the world can pay today; 0 once the daily limit is reached. */
    fun befriendsLeft(): Int = Int.MAX_VALUE

    fun visitorLuck(): Double = 0.0

    fun berries(): Map<String, Int> = emptyMap()

    fun spendBerry(berry: String): Boolean = false
}

/** What HEAL asks of the rest of the app: pay an event. */
interface HealWorld : KeptWorld {
    fun heal(event: HealEvent): List<Reward>? = null
}

/** What MINT asks of the rest of the app: pay an event. */
interface MintWorld : KeptWorld {
    fun mint(event: MintEvent): List<Reward>? = null

    /** Pays [events] in order, in one save where the world can; null when none of them paid. */
    fun mintAll(events: List<MintEvent>): List<Reward>? =
        events.mapNotNull { mint(it) }.takeIf { it.isNotEmpty() }?.flatten()
}

/** What BASE asks of the rest of the app: pay an event, and which decorations the player owns. */
interface BaseWorld : KeptWorld {
    fun base(event: BaseEvent): List<Reward>? = null

    fun ownedDecorations(): Set<String> = emptySet()

    /** Puts [count] berries of a plot's [flavor] (spicy, sour, sweet, dry, bitter) in the Bag; false when it cannot. */
    fun grantBerries(flavor: String, count: Int): Boolean = false
}

/** What LINK asks of the rest of the app: pay an event, run the Safari, and the PLAN follow-up tasks it keeps in step. */
interface LinkWorld : KeptWorld {
    fun link(event: LinkEvent): List<Reward>? = null

    fun safari(event: SafariEvent): List<Reward>? = null

    fun safariDay(eventId: String): SafariDay = SafariDay(false)

    fun followUpTask(followUpId: String): FollowUpTask? = null

    fun planFollowUp(followUpId: String, title: String, planned: kotlinx.datetime.LocalDate?): FollowUpTask? = null
}

/** Everything the module stores may ask of the app; [GameStore] is the one implementation. A store takes only its own slice. */
interface World : CareWorld, HealWorld, MintWorld, BaseWorld, LinkWorld

data class FollowUpTask(val taskId: String, val done: Boolean, val doneAtMillis: Long? = null)
