package app.pokeplan.ui.screens

import app.pokeplan.app.markSeen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.FeedbackKind
import app.pokeplan.ui.describe
import app.pokeplan.ui.rewardWhy
import app.pokeplan.app.quietRewards
import app.pokeplan.ui.nextPokemonStep

@Composable
internal fun RewardToasts(model: AppModel) {
    val log = model.data.rewardLog
    LaunchedEffect(log) {
        val fresh = model.store.quietRewards()
        if (fresh.isEmpty()) return@LaunchedEffect
        val last = fresh.last()
        val got = last.rewards.joinToString(", ") { it.describe(last.source) }
        val earlier = if (fresh.size > 1) " And ${fresh.size - 1} more." else ""
        val next = nextPokemonStep(last.source, model.data.methodProgress)?.let { " $it" }.orEmpty()
        model.say("${rewardWhy(last.source)}: $got.$earlier$next", FeedbackKind.REWARD)
        model.haptic()
        model.store.markSeen(fresh)
    }
}
