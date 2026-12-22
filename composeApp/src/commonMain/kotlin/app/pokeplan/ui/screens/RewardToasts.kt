package app.pokeplan.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.FeedbackKind
import app.pokeplan.ui.describe
import app.pokeplan.ui.rewardWhy

/**
 * Routine rewards are a short line at the bottom with a tick of the phone, never a box to dismiss (REP-158). The rank bar on Home
 * moves by itself and "Recently" keeps the details. Hatches and evolutions keep their scene.
 */
@Composable
internal fun RewardToasts(model: AppModel) {
    val log = model.data.rewardLog
    LaunchedEffect(log) {
        val fresh = model.store.quietRewards()
        if (fresh.isEmpty()) return@LaunchedEffect
        val last = fresh.last()
        val got = last.rewards.joinToString(", ") { it.describe(last.source) }
        val earlier = if (fresh.size > 1) " And ${fresh.size - 1} more." else ""
        model.say("${rewardWhy(last.source)}: $got.$earlier", FeedbackKind.REWARD)
        model.haptic()
        model.store.markSeen(fresh)
    }
}
