package app.pokeplan.app

import app.pokeplan.core.reward.BefriendEvent
import app.pokeplan.core.reward.CareEvent
import app.pokeplan.core.reward.HealEvent
import app.pokeplan.core.reward.BaseEvent
import app.pokeplan.core.reward.LinkEvent
import app.pokeplan.core.reward.MintEvent
import app.pokeplan.core.reward.Reward
import app.pokeplan.core.reward.SafariEvent

data class SafariDay(val visited: Boolean)

/** What CARE asks of the rest of the app: pay an event, and the friends, berries and luck a visit uses. */
interface CareWorld {
    fun care(event: CareEvent): List<Reward>?

    fun befriend(event: BefriendEvent): List<Reward>? = null

    /** How many more friends the world can pay today; 0 once the daily limit is reached. */
    fun befriendsLeft(): Int = Int.MAX_VALUE

    fun visitorLuck(): Double = 0.0

    fun berries(): Map<String, Int> = emptyMap()

    fun spendBerry(berry: String): Boolean = false
}

/** What HEAL asks of the rest of the app: pay an event. */
interface HealWorld {
    fun heal(event: HealEvent): List<Reward>? = null
}

/** What MINT asks of the rest of the app: pay an event. */
interface MintWorld {
    fun mint(event: MintEvent): List<Reward>? = null

    /** Pays [events] in order, in one save where the world can; null when none of them paid. */
    fun mintAll(events: List<MintEvent>): List<Reward>? =
        events.mapNotNull { mint(it) }.takeIf { it.isNotEmpty() }?.flatten()
}

/** What BASE asks of the rest of the app: pay an event, and which decorations the player owns. */
interface BaseWorld {
    fun base(event: BaseEvent): List<Reward>? = null

    fun ownedDecorations(): Set<String> = emptySet()

    /** Puts [count] berries of a plot's [flavor] (spicy, sour, sweet, dry, bitter) in the Bag; false when it cannot. */
    fun grantBerries(flavor: String, count: Int): Boolean = false
}

/** What LINK asks of the rest of the app: pay an event, run the Safari, and the PLAN follow-up tasks it keeps in step. */
interface LinkWorld {
    fun link(event: LinkEvent): List<Reward>? = null

    fun safari(event: SafariEvent): List<Reward>? = null

    fun safariDay(eventId: String): SafariDay = SafariDay(false)

    fun followUpTask(followUpId: String): FollowUpTask? = null

    fun planFollowUp(followUpId: String, title: String, planned: kotlinx.datetime.LocalDate?): FollowUpTask? = null
}

/** Everything the module stores may ask of the app; [GameStore] is the one implementation. A store takes only its own slice. */
interface World : CareWorld, HealWorld, MintWorld, BaseWorld, LinkWorld

data class FollowUpTask(val taskId: String, val done: Boolean, val doneAtMillis: Long? = null)
