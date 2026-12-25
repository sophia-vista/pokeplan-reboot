package app.pokeplan.app

import app.pokeplan.core.reward.LifetimeMarks
import app.pokeplan.core.reward.RewardEngine
import app.pokeplan.core.reward.lifetimeMark

internal fun GameStore.settleMarks() {
    val d = data
    val checked = marksChecked
    if (!d.onboarded || checked != null && checked.first === d.activeDays && checked.second === d.player.caught) return
    val due = LifetimeMarks.all.filter { it.id !in d.marksPaid && it.met(d.activeDays.size, d.player.caught) }
    if (due.isNotEmpty()) update { start ->
        due.fold(start) { current, mark ->
            if (mark.id in current.marksPaid) return@fold current
            val outcome = RewardEngine.lifetimeMark(current.player, mark)
            val paid = log("Mark: ${mark.label}", outcome.rewards, current.copy(player = outcome.state, marksPaid = current.marksPaid + mark.id))
            noted(current, paid, "mark:${mark.id}", "PLAN", mark.id, "mark", nowMillis)
        }
    }
    marksChecked = data.activeDays to data.player.caught
}
