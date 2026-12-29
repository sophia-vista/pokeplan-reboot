package app.pokeplan.ui.screens

import app.pokeplan.app.RewardEntry
import app.pokeplan.core.reward.Reward
import app.pokeplan.app.markSeen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.FeedbackKind
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.describe
import app.pokeplan.ui.rewardWhy
import app.pokeplan.app.quietRewards
import app.pokeplan.ui.nextPokemonStep

private const val GOAL_KEY = "heal:goal:"

internal fun reachesGoal(source: String): Boolean = source.startsWith("Goal: ") || source == "Mint: a target reached"

internal fun RewardEntry.toastRewards(): List<Reward> =
    if (scenePlayed) rewards.filterNot { it is Reward.Hatched } else rewards

@Composable
internal fun RewardToasts(model: AppModel) {
    val log = model.data.rewardLog
    val goal = model.data.outbreakPaid.lastOrNull { it.startsWith(GOAL_KEY) }
    var heard by remember { mutableStateOf(goal) }
    LaunchedEffect(log, goal) {
        val fresh = model.store.quietRewards()
        val reached = (goal != null && goal != heard) || fresh.any { reachesGoal(it.source) }
        heard = goal
        if (fresh.isEmpty()) {
            if (reached) model.effect(Sfx.GOAL)
            return@LaunchedEffect
        }
        val pending = fresh.filter { it.toastRewards().isNotEmpty() }
        val last = pending.lastOrNull()
        if (last == null) {
            model.store.markSeen(fresh)
            if (reached) model.effect(Sfx.GOAL)
            return@LaunchedEffect
        }
        val rewards = last.toastRewards()
        val got = rewards.joinToString(", ") { it.describe(last.source, model.data.origins) }
        val earlier = if (pending.size > 1) " And ${pending.size - 1} more." else ""
        val next = nextPokemonStep(last.source, model.data.methodProgress)?.let { " $it" }.orEmpty()
        val rest = "$earlier$next"
        val stop = if (rest.isEmpty() || got.endsWith('!') || got.endsWith('.')) "" else "."
        model.say("${rewardWhy(last.source)}\n$got$stop$rest", FeedbackKind.REWARD, rewards.firstNotNullOfOrNull { it.iconItem() })
        model.effect(if (reached) Sfx.GOAL else Sfx.ITEM_GET)
        model.haptic()
        model.store.markSeen(fresh)
    }
}
