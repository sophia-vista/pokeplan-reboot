package app.pokeplan.ui.plan

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import app.pokeplan.plan.OutstandingReview
import app.pokeplan.plan.Task
import app.pokeplan.plan.words
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.EmptyState
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.UpTo
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.title
import app.pokeplan.ui.titleCased
import kotlinx.datetime.plus

/**
 * From before (PLAN 3.5C): what was left unfinished, one task at a time and one tap each. Nothing is scolded, and every
 * answer but *Leave it* can be undone.
 */
@Composable
internal fun FromBeforePage(model: AppModel, close: () -> Unit) {
    val store = model.store
    var skipped by remember { mutableStateOf(setOf<String>()) }
    val pending = model.data.pending.map { it.original.id }.toSet()
    val left = OutstandingReview.leftovers(planTasks(model), store.now).filter { it.id !in pending }
    val queue = left.filter { it.id !in skipped }
    val initial = remember { left.size }
    val total = maxOf(initial, queue.size)
    val current = queue.firstOrNull()
    var picking by remember(current?.id) { mutableStateOf(false) }

    fun answer(label: String, before: Task, act: () -> Unit) {
        act()
        model.offerUndo("$label: ${before.title}") {
            if (label == OutstandingReview.Choice.WONT_DO.label) store.reopen(before.id) else store.updateTask(before)
        }
    }
    SectionScaffold(
        "From before", null, onBack = close, color = ModuleAccent.PLAN.header,
        foot = when {
            current == null -> ({ PixelButton("Done", close, Modifier.weight(1f), ModuleAccent.PLAN.accent, main = true) })
            left.size > 1 -> ({
                PixelButton("Move all ${left.size} to today", {
                    val before = left
                    before.forEach { store.reviewLeftover(it.id, OutstandingReview.Choice.TODAY) }
                    model.offerUndo("Moved ${before.size} to today") { store.restoreTaskStates(before) }
                }, Modifier.weight(1f), Pixel.InkSoft)
            })
            else -> null
        },
    ) {
        UpTo(close)
        if (current == null) {
            EmptyState(if (left.isEmpty()) "All caught up" else "Nothing else to review")
            return@SectionScaffold
        }
        val at = (total - queue.size + 1).coerceIn(1, total)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text("$at of $total", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                // One segment for each task, filled up to the one shown. The words above say the same.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    repeat(total) { i -> Box(Modifier.weight(1f).height(Spacing.S).background(if (i < at) Pixel.Tone else Pixel.Border)) }
                }
            }
            Text(current.title, style = MaterialTheme.typography.titleLarge, maxLines = 4, overflow = TextOverflow.Ellipsis)
            val day = current.planned
            val list = current.listId?.let { id -> model.data.lists.firstOrNull { it.id == id }?.name }
            val facts = listOfNotNull(
                day?.let { "planned ${it.dayOfWeek.titleCased} ${it.dayOfMonth} ${it.month.titleCased}" },
                current.due?.let { "due ${it.date.dayOfWeek.titleCased} ${it.date.dayOfMonth} ${it.date.month.titleCased}" },
                list?.let { "list $it" },
            ).joinToString(", ").replaceFirstChar { it.uppercase() }
            if (facts.isNotEmpty()) Text(facts, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)

            @Composable
            fun RowScope.Key(label: String, color: Color = Pixel.InkSoft, main: Boolean = false, onClick: () -> Unit) =
                PixelButton(label, onClick, Modifier.weight(1f).defaultMinSize(minHeight = 64.dp), color, main = main)
            @Composable
            fun RowScope.Named(choice: OutstandingReview.Choice, color: Color = Pixel.InkSoft, main: Boolean = false) =
                Key(choice.label, color, main) { answer(choice.label, current) { store.reviewLeftover(current.id, choice) } }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Named(OutstandingReview.Choice.TODAY, ModuleAccent.PLAN.accent, main = true)
                Named(OutstandingReview.Choice.TOMORROW)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Named(OutstandingReview.Choice.NEXT_WEEK)
                Key("Pick a day") { picking = !picking }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Named(OutstandingReview.Choice.NO_DATE)
                Key("Already done") { model.completeTask(current.id) }
            }
            if (picking) PixelDateField(
                null, store.today, Pixel.Tone,
                { picked -> if (picked != null) answer("Moved", current) { store.updateTask(OutstandingReview.moveTo(current, picked, store.now)) } },
                presets = emptyList(), min = store.today, weekStart = store.data.settings.weekStart, initiallyOpen = true, noneSelected = false, keys = false,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                PixelButton(OutstandingReview.Choice.WONT_DO.label, { answer(OutstandingReview.Choice.WONT_DO.label, current) { store.reviewLeftover(current.id, OutstandingReview.Choice.WONT_DO) } }, color = Pixel.InkSoft, compact = true)
                PixelButton("Leave it", { skipped = skipped + current.id }, color = Pixel.InkSoft, compact = true)
            }
        }
    }
}
