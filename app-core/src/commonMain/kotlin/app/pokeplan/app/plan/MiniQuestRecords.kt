package app.pokeplan.app.plan

import app.pokeplan.app.Counters
import app.pokeplan.app.GameStore
import app.pokeplan.app.base.BaseStore
import app.pokeplan.app.care.CareStore
import app.pokeplan.app.heal.HealStore
import app.pokeplan.app.link.LinkStore
import app.pokeplan.app.mint.MintStore
import app.pokeplan.base.BaseRules
import app.pokeplan.base.EntryStatus
import app.pokeplan.link.FollowUpState
import app.pokeplan.link.FollowUpStatus
import app.pokeplan.link.LinkRules
import app.pokeplan.mint.Installments
import app.pokeplan.mint.MintRules
import app.pokeplan.mint.MonthlyBills
import app.pokeplan.mint.OccurrenceState
import app.pokeplan.mint.ReviewInbox
import app.pokeplan.mint.SettleStatus
import app.pokeplan.plan.MiniQuest
import app.pokeplan.plan.MiniQuests
import app.pokeplan.plan.Task
import app.pokeplan.plan.Streaks
import app.pokeplan.plan.TaskState
import app.pokeplan.plan.toEpochMillis
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

class MiniQuestStores(
    val care: CareStore? = null,
    val heal: HealStore? = null,
    val mint: MintStore? = null,
    val base: BaseStore? = null,
    val link: LinkStore? = null,
)

fun GameStore.miniQuestsPicked(): Boolean = Counters.MINI_QUEST_PICK.isSet(data.counters, streakDay)

fun GameStore.pickMiniQuests(stores: MiniQuestStores) {
    if (!data.onboarded || miniQuestsPicked()) return
    val day = streakDay
    val slots = MiniQuests.PER_DAY - miniQuests().count { miniQuestDone(it.id) }
    val picks = MiniQuests.chooseRecords(day, candidates(stores, day), slots)
    update { d ->
        var counters = Counters.MINI_QUEST_PICK.set(d.counters, day, 1)
        picks.forEachIndexed { i, (module, ref) -> counters = Counters.MINI_QUEST_PICK.set(counters, day, i, "$module=$ref") }
        d.copy(counters = counters)
    }
}

fun GameStore.tickMiniQuests(stores: MiniQuestStores) {
    val picks = miniQuestPicks().toMap()
    miniQuests().forEach { q ->
        val module = q.from ?: return@forEach
        val ref = picks[module] ?: return@forEach
        if (!miniQuestDone(q.id) && recordDone(stores, module, ref)) completeMiniQuest(q.id)
    }
}

fun GameStore.miniQuestText(quest: MiniQuest, stores: MiniQuestStores, locked: Set<String>): String {
    val module = quest.from ?: return quest.text
    if (module in locked) return quest.text
    val ref = miniQuestPicks().toMap()[module] ?: return quest.text
    fun named(id: String) = GameStore.keptKey(id) == ref
    val name = when (module) {
        "PLAN" -> data.tasks.firstOrNull { named(it.id) && it.state != TaskState.DELETED }?.let { "Task: ${it.title}" }
        "CARE" -> stores.care?.data?.routines?.firstOrNull { named(it.id) }?.let { "Routine: ${it.title}" }
        "BASE" -> stores.base?.data?.chores?.firstOrNull { named(it.id) }?.let { "Chore: ${it.title}" }
        "LINK" -> stores.link?.data?.followUps?.firstOrNull { named(it.id) }?.let { "To do: ${it.title}" }
        else -> null
    }
    return name ?: quest.text
}

private fun GameStore.dayStartMillis(): Long = LocalDateTime(streakDay, LocalTime(Streaks.ROLLOVER_HOUR, 0)).toEpochMillis(zone)

private fun Task.dueDay(): LocalDate? = listOfNotNull(planned, due?.date).minOrNull()

private fun GameStore.candidates(stores: MiniQuestStores, day: LocalDate): Map<String, String> {
    val since = dayStartMillis()
    val found = mutableMapOf<String, String>()
    fun offer(module: String, id: String?) {
        if (id != null && module !in data.settings.hiddenModules) found[module] = GameStore.keptKey(id)
    }
    val pending = data.pending.map { it.original.id }.toSet()
    offer("PLAN", data.tasks.filter { t -> t.isOpen && !t.ownedElsewhere && t.id !in pending && t.dueDay()?.let { it <= day } == true }.minByOrNull { it.dueDay()!! }?.id)
    offer("CARE", stores.care?.let { care -> care.routinesOn(day).firstOrNull { !it.archived && !it.doneOn(day) }?.id })
    offer("BASE", stores.base?.let { base -> BaseRules.attention(BaseRules.views(base.data, day)).minByOrNull { it.dueDay ?: day }?.chore?.id })
    offer("LINK", stores.link?.let { link -> LinkRules.open(link.data, day).firstOrNull { LinkRules.state(it, day) == FollowUpState.DUE && followUpTask(it.id) == null }?.id })
    stores.heal?.let { heal -> if ("HEAL" !in data.settings.hiddenModules && heal.data.hydration.none { it.atMillis >= since }) found["HEAL"] = "drink" }
    stores.mint?.let { mint ->
        val ref = when {
            billDue(mint, day) -> MiniQuests.MINT_BILL
            mint.reviewInbox().any { it.kind == ReviewInbox.Kind.BALANCE } -> MiniQuests.MINT_CHECK
            else -> null
        }
        if (ref != null && "MINT" !in data.settings.hiddenModules) found["MINT"] = ref
    }
    return found
}

private fun billDue(mint: MintStore, day: LocalDate): Boolean =
    MintRules.upcoming(mint.data, day, 0).any { !it.bill.income && (it.state == OccurrenceState.DUE || it.state == OccurrenceState.OVERDUE) } ||
        mint.data.accounts.any { a -> Installments.allowedFor(a.type) && MonthlyBills.open(mint.data, a.id, day).any { it.dueDay <= day } }

private fun GameStore.recordDone(stores: MiniQuestStores, module: String, ref: String): Boolean {
    val day = streakDay
    val since = dayStartMillis()
    fun named(id: String) = GameStore.keptKey(id) == ref
    return when (module) {
        "PLAN" -> data.pending.map { it.original.id }.toSet().let { pending ->
            data.tasks.any { named(it.id) && it.state == TaskState.DONE && it.id !in pending && (it.completedAtMillis ?: 0L) >= since }
        }
        "CARE" -> stores.care?.let { care -> care.data.routines.any { named(it.id) && (it.doneOn(day) || it.doneOn(care.today)) } } == true
        "BASE" -> stores.base?.data?.entries?.any { named(it.choreId) && it.status == EntryStatus.DONE && it.atMillis >= since } == true
        "LINK" -> stores.link?.data?.followUps?.any { named(it.id) && it.status == FollowUpStatus.COMPLETED && (it.completedMillis ?: 0L) >= since } == true
        "HEAL" -> stores.heal?.data?.hydration?.any { it.atMillis >= since } == true
        "MINT" -> stores.mint?.data?.let { d ->
            if (ref == MiniQuests.MINT_CHECK) d.reconciliations.any { it.createdMillis >= since }
            else d.billPayments.any { p -> p.status != SettleStatus.SKIPPED && p.createdMillis >= since && d.bills.any { it.id == p.billId && !it.income } } ||
                d.transactions.any { t -> t.createdMillis >= since && d.accounts.any { it.id == t.toAccountId && Installments.allowedFor(it.type) } }
        } == true
        else -> false
    }
}
