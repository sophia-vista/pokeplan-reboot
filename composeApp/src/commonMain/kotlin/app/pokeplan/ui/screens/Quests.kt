package app.pokeplan.ui.screens

import app.pokeplan.app.quest.RequirementKind
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.Spacing
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.pokeplan.app.quest.Quest
import app.pokeplan.app.quest.Quests
import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Sprite
import app.pokeplan.ui.theme.ListRow
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelBar
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.TextBox
import app.pokeplan.ui.pokemon.label
import app.pokeplan.app.plan.acceptQuest
import app.pokeplan.app.plan.activeQuests
import app.pokeplan.app.plan.availableQuests
import app.pokeplan.app.plan.claimQuest
import app.pokeplan.app.plan.questProgress
import app.pokeplan.app.plan.questReady

@Composable
internal fun QuestsView(model: AppModel) {
    val store = model.store
    val data = model.data
    val active = store.activeQuests
    val available = store.availableQuests
    val done = data.quests.count { it.value.completedAtMillis != null }
    val locked = Quests.all.filter { it.id !in data.quests && Quests.lockedReason(it, data) != null }.sortedBy { it.unlockRank }.take(3)
    var showAll by remember { mutableStateOf(false) }
    val shownAvailable = if (showAll) available else available.take(12)
    var tab by rememberSaveable { mutableStateOf(if (active.isEmpty()) QuestTab.AVAILABLE else QuestTab.ACTIVE) }
    val questSpecies = (if (tab == QuestTab.ACTIVE) active else shownAvailable).map { it.speciesId }
    LaunchedEffect(questSpecies) { store.markSeen(questSpecies) }

    val world = data.world
    if (app.pokeplan.world.Missions.boardOpen(world)) TextBox {
        Text(
            "World jobs: ${world.missions.size} taken, ${world.missions.count { it.done }} ready to report", // copy-ok: result
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    if (active.isEmpty() && available.isEmpty()) {
        EmptyState("No quests yet", icon = "oaks-letter", action = model.focusAction())
    }
    PageTabs(QuestTab.entries, tab, { it.label }) { tab = it }
    if (tab == QuestTab.ACTIVE) {
        if (active.isEmpty()) Text("No quest in progress.", style = MaterialTheme.typography.bodyMedium)
        active.forEach { q -> key(q.id) { QuestCard(model, q) } }
    } else {
        shownAvailable.forEach { q -> key(q.id) { QuestCard(model, q) } }
        if (!showAll && available.size > 12) PixelButton("Show ${available.size - 12} more", { showAll = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        if (locked.isNotEmpty()) {
            SectionLabel("Coming up")
            locked.forEach { q ->
                ListRow(lead = { Sprite(Dex.defaultForm(q.speciesId).id, false, "Locked", size = Sizes.SpriteS, silhouette = Pixel.Shade) }) {
                    Text(q.title, style = MaterialTheme.typography.bodyLarge)
                    Text(Quests.lockedReason(q, data) ?: "", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
            }
        }
    }
    if (done > 0) Text("$done quest${if (done == 1) "" else "s"} completed", style = MaterialTheme.typography.bodyLarge, color = Pixel.Ink)
}

@Composable
private fun QuestCard(model: AppModel, quest: Quest) {
    val store = model.store
    val state = model.data.quests[quest.id]
    val ready = store.questReady(quest)
    val progress = store.questProgress(quest)
    val overall = if (progress.isEmpty()) 0f else progress.map { (req, now) -> now.coerceAtMost(req.target).toFloat() / req.target }.average().toFloat()
    var open by rememberSaveable(quest.id) { mutableStateOf(ready) }
    val name = Dex.species(quest.speciesId).name
    TextBox {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = if (open) "Hide $name" else "Show $name") { open = !open }.semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M),
            ) {
                Sprite(Dex.defaultForm(quest.speciesId).id, false, name, size = 64.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    val next = progress.firstOrNull { (req, now) -> now < req.target } ?: progress.lastOrNull()
                    val count = next?.let { (req, now) -> "${now.coerceAtMost(req.target)} of ${req.target} ${req.kind.unit(req.target)}" }
                    PixelBar(overall, Modifier.fillMaxWidth(), if (overall >= 1f) Pixel.Green else Pixel.Tone, label = "$name: ${count ?: "${(overall * 100).toInt()} percent"}")
                    if (!open && count != null) Text(count, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                }
            }
            if (!open) return@Column
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text(quest.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                if (quest.longTerm) Text("Long-term", style = MaterialTheme.typography.labelMedium, color = Pixel.InkSoft)
            }
            var story by remember(quest.id) { mutableStateOf(false) }
            PixelButton(if (story) "Hide story" else "Story", { story = !story }, color = Pixel.InkSoft, compact = true)
            if (story) Text(quest.story, style = MaterialTheme.typography.bodyMedium)
            progress.forEach { (req, now) ->
                val shown = now.coerceAtMost(req.target)
                Text("${req.text}: $shown of ${req.target}", style = MaterialTheme.typography.bodyMedium)
                PixelBar(shown.toFloat() / req.target, color = if (shown >= req.target) Pixel.Green else Pixel.Tone, label = "${req.text}: $shown of ${req.target}")
            }
            when {
                state == null -> PixelButton(if (store.activeQuests.size < Quests.MAX_ACTIVE) "Take on this quest" else "Finish one quest first", { store.acceptQuest(quest.id) }, Modifier.fillMaxWidth(), Pixel.Tone, enabled = store.activeQuests.size < Quests.MAX_ACTIVE, compact = true)
                ready -> PixelButton("Welcome ${Dex.species(quest.speciesId).name}", { store.claimQuest(quest.id) }, Modifier.fillMaxWidth(), Pixel.Green)
            }
        }
    }
}

private fun RequirementKind.unit(target: Int): String {
    val one = target == 1
    return when (this) {
        RequirementKind.FOCUS_SESSIONS -> if (one) "focus session" else "focus sessions"
        RequirementKind.DEEP_FOCUS_SESSIONS -> if (one) "Deep Focus session" else "Deep Focus sessions"
        RequirementKind.FOCUS_MINUTES -> if (one) "focus minute" else "focus minutes"
        RequirementKind.TASKS_DONE -> if (one) "task" else "tasks"
        RequirementKind.TASKS_DONE_HARD -> if (one) "rank B or A task" else "rank B or A tasks"
        RequirementKind.HABIT_DAYS -> if (one) "routine day" else "routine days"
        RequirementKind.NOTE_DAYS -> if (one) "note day" else "note days"
        RequirementKind.THINGS_DONE -> if (one) "thing done" else "things done"
        RequirementKind.BIG_THINGS_DONE -> if (one) "bigger thing" else "bigger things"
        RequirementKind.ACTIVE_DAYS -> if (one) "active day" else "active days"
    }
}

private enum class QuestTab(val label: String) { ACTIVE("In progress"), AVAILABLE("Available") }
