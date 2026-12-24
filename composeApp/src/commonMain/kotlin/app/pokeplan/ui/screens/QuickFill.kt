package app.pokeplan.ui.screens

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import app.pokeplan.ui.theme.quietClickable
import app.pokeplan.ui.theme.Sizes
import app.pokeplan.ui.theme.PixelBar
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.pokeplan.base.BaseFill
import app.pokeplan.base.Quantity
import app.pokeplan.kit.FillCard
import app.pokeplan.kit.FillChoice
import app.pokeplan.kit.FillDeck
import app.pokeplan.kit.FillEntry
import app.pokeplan.kit.FillStep
import app.pokeplan.kit.cleanText
import app.pokeplan.link.LinkFill
import app.pokeplan.kit.Calendars
import app.pokeplan.ui.theme.DigitsField
import app.pokeplan.mint.MintFill
import app.pokeplan.plan.PlanFill
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.theme.DecimalField
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox
import kotlin.math.abs
import kotlin.math.roundToInt
import app.pokeplan.app.plan.fillEstimate
import app.pokeplan.app.plan.setEstimate

object QuickFillSources {
    private fun open(model: AppModel, module: Module): Boolean {
        if (module.name in model.data.settings.lockedModules) return false
        return when (module) {
            Module.MINT -> model.mintReady && !model.mintData.settings.gate
            Module.BASE -> model.baseReady
            Module.LINK -> model.linkReady
            Module.PLAN -> true
            else -> false
        }
    }

    fun cards(model: AppModel, only: Module? = null): List<FillCard> = buildList {
        fun add(module: Module, build: () -> List<FillCard>) { if ((only == module || (only == null && model.uses(module))) && open(model, module)) addAll(build()) }
        add(Module.PLAN) { PlanFill.cards(model.data.tasks, model.store.today) }
        add(Module.MINT) { MintFill.cards(model.mintData) }
        add(Module.BASE) { BaseFill.cards(model.baseData) }
        add(Module.LINK) { LinkFill.cards(model.linkData) }
    }

    fun counts(model: AppModel): Map<Module, Int> =
        cards(model).groupingBy { Module.valueOf(it.module) }.eachCount()

    fun save(model: AppModel, card: FillCard, answer: String): String? {
        val record = card.id.split(":").getOrNull(1) ?: return "That card is out of date."
        return when (Module.valueOf(card.module)) {
            Module.MINT -> {
                val out = model.mint.fillCategory(record, answer)
                if (out.rewards.isNotEmpty()) model.effect(Sfx.ITEM_GET)
                out.refused
            }
            Module.LINK -> {
                val out = model.link.filled(card.id, answer)
                if (out.rewards.isNotEmpty()) model.effect(Sfx.ITEM_GET)
                out.refused
            }
            Module.BASE -> {
                val out = if (card.id.endsWith(":area")) model.base.fillArea(record, answer)
                else model.base.fillQuantity(record, Quantity.parse(answer) ?: return "Enter a number like 2 or 1.5.")
                if (out.rewards.isNotEmpty()) model.effect(Sfx.ITEM_GET)
                out.refused
            }
            Module.PLAN -> {
                val minutes = answer.toIntOrNull() ?: return "That time is not a number."
                if (model.data.tasks.none { it.id == record && it.isOpen }) "That task is done or gone." else {
                    if (model.store.fillEstimate(record, minutes).isNotEmpty()) model.effect(Sfx.ITEM_GET)
                    null
                }
            }
            else -> "That card is out of date."
        }
    }

    fun revert(model: AppModel, card: FillCard) {
        val record = card.id.split(":").getOrNull(1) ?: return
        when (Module.valueOf(card.module)) {
            Module.MINT -> model.mint.categorise(setOf(record), null)
            Module.LINK -> model.link.unfill(card.id)
            Module.BASE -> if (card.id.endsWith(":area")) model.base.clearArea(record) else model.base.setQuantity(record, null)
            Module.PLAN -> model.store.setEstimate(record, null)
            else -> Unit
        }
    }
}

private val REACH = 96.dp

@Composable
fun QuickFillScreen(model: AppModel, only: Module?, onClose: () -> Unit) {
    var deck by remember { mutableStateOf(FillDeck.of(QuickFillSources.cards(model, only))) }
    var message by remember { mutableStateOf<String?>(null) }
    val total = remember { deck.left }
    val module = only
    val color = (module?.let { ModuleAccent.valueOf(it.name) } ?: ModuleAccent.PLAN).header
    SectionScaffold(
        title = if (module == null) "Quick fill" else "Quick fill: ${module.label}", subtitle = null,
        onBack = onClose, icon = "journal", color = color, scroll = false,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val height = maxHeight
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = height).padding(Spacing.Page),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                val card = deck.current
                if (card == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        PixelTitle(if (total == 0) "Nothing to fill in" else "All caught up")
                        Text(
                            if (total == 0) "Nothing is missing right now." else "${deck.answered} filled in. Later ones return.",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        if (deck.canUndo) PixelButton("Undo last", { undo(model, deck).let { deck = it } }, Modifier.fillMaxWidth(), Pixel.InkSoft)
                        PixelButton("Done", onClose, Modifier.fillMaxWidth(), color, main = true)
                    }
                } else {
                    val answer = { key: String ->
                        val failed = QuickFillSources.save(model, card, key)
                        if (failed != null) message = failed else { message = null; model.haptic(); deck = deck.answer(key) }
                    }
                    val skip = { message = null; deck = deck.skip() }
                    val back: (() -> Unit)? = if (deck.canUndo) ({ message = null; deck = undo(model, deck) }) else null
                    val progress = @Composable {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                            Text("${deck.left} left", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                            PixelBar((total - deck.left).toFloat() / total.coerceAtLeast(1), color = color)
                        }
                    }
                    key(card.id) { FillCardView(model, card, message, progress, onAnswer = answer, onSkip = skip, onUndo = back) }
                }
            }
        }
    }
}

private fun undo(model: AppModel, deck: FillDeck): FillDeck {
    (deck.history.lastOrNull() as? FillStep.Answered)?.let { QuickFillSources.revert(model, it.card) }
    return deck.undo()
}

@Composable
private fun FillCardView(model: AppModel, card: FillCard, message: String?, progress: @Composable () -> Unit, onAnswer: (String) -> Unit, onSkip: () -> Unit, onUndo: (() -> Unit)?) {
    val accent = ModuleAccent.valueOf(card.module).accent
    val module = Module.valueOf(card.module)
    var typed by remember { mutableStateOf("") }
    val canSwipeSave = card.acceptsAtOnce || (card.entry != FillEntry.PICK && card.entry != FillEntry.DATE && card.cleanText(typed) != null)
    val save = {
        when {
            card.acceptsAtOnce -> onAnswer(card.suggestion!!.key)
            card.entry == FillEntry.PICK || card.entry == FillEntry.DATE -> Unit
            else -> card.cleanText(typed)?.let(onAnswer) ?: Unit
        }
    }
    val reduce = model.data.settings.reduceMotion
    val reach = with(LocalDensity.current) { REACH.toPx() }
    var dragging by remember { mutableStateOf(false) }
    var dragged by remember { mutableFloatStateOf(0f) }
    val shown by animateFloatAsState(if (dragging) dragged else 0f, if (dragging || reduce) snap() else tween(120), label = "fill")
    val saveLabel = "Save " + (card.suggestion?.label ?: "answer")
    Column(Modifier.fillMaxWidth().padding(bottom = Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        progress()
        Column(
            Modifier.fillMaxWidth()
                .semantics {
                    customActions = buildList {
                        if (canSwipeSave) add(CustomAccessibilityAction(saveLabel) { save(); true })
                        add(CustomAccessibilityAction("Later") { onSkip(); true })
                    }
                }
                .offset { IntOffset(shown.roundToInt(), 0) }
                .graphicsLayer { if (!reduce) rotationZ = shown / reach * 6f }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta -> dragged = (dragged + delta).coerceIn(-reach * 1.5f, reach * 1.5f) },
                    onDragStarted = { dragging = true },
                    onDragStopped = {
                        val d = dragged
                        dragging = false
                        dragged = 0f
                        if (d <= -reach) onSkip() else if (d >= reach) save()
                    },
                ),
            verticalArrangement = Arrangement.spacedBy(Spacing.M),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                app.pokeplan.ui.ItemIcon(module.icon, size = Sizes.IconS, description = null)
                Text(listOf(module.label, detailText(model, card.detail)).filter { it.isNotBlank() }.joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = accent)
            }
            app.pokeplan.ui.theme.ModuleTone(app.pokeplan.ui.theme.ModuleAccent.valueOf(module.name)) {
                app.pokeplan.ui.theme.LeadBox {
                    PixelTitle(card.title)
                    Text(card.question, style = MaterialTheme.typography.bodyLarge)
                    if (card.suggestion != null) Text("Suggested: ${card.suggestion!!.label}", style = MaterialTheme.typography.bodyLarge, color = accent)
                }
            }
            if (abs(shown) > reach / 3) Text(if (shown > 0) (if (canSwipeSave) "Save" else "Pick or type an answer first") else "Later", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) }
        when (card.entry) {
            FillEntry.TEXT -> PixelField(typed, { typed = it.take(card.maxText) }, Modifier.fillMaxWidth(), singleLine = true, label = card.fieldLabel.ifBlank { card.question })
            FillEntry.NUMBER -> DecimalField(typed, { typed = it }, card.maxText, Modifier.fillMaxWidth(), label = card.question)
            FillEntry.DATE -> FillDate(card, accent, onAnswer)
            else -> Unit
        }
        card.choices.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                pair.forEach { c: FillChoice -> PixelButton(c.label, { onAnswer(c.key) }, Modifier.weight(1f), color = accent) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        when {
            card.acceptsAtOnce -> PixelButton("Save ${card.suggestion!!.label}", { save() }, Modifier.fillMaxWidth(), accent, main = true)
            card.entry != FillEntry.PICK && card.entry != FillEntry.DATE -> PixelButton("Save", { save() }, Modifier.fillMaxWidth(), accent, enabled = card.cleanText(typed) != null, main = true)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (onUndo != null) QuietWord("Undo last", onUndo)
            Spacer(Modifier.weight(1f))
            QuietWord("Later", onSkip)
        }
    }
}

@Composable
private fun FillDate(card: FillCard, accent: androidx.compose.ui.graphics.Color, onAnswer: (String) -> Unit) {
    var month by remember(card.id) { mutableStateOf<Int?>(null) }
    var day by remember(card.id) { mutableStateOf("") }
    var year by remember(card.id) { mutableStateOf("") }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelDropdown((1..12).toList(), month, { m -> if (m == null) "" else Calendars.monthName(m, short = true) }, { month = it }, Modifier.weight(1.2f), key = accent, label = "Month")
            DigitsField(day, { day = it }, 2, Modifier.weight(0.8f), label = "Day")
        }
        DigitsField(year, { year = it }, 4, Modifier.fillMaxWidth(), label = "Year, if you know it", placeholder = "unknown")
        val m = month
        val d = day.toIntOrNull()
        PixelButton("Save", { if (m != null && d != null) onAnswer(LinkFill.date(year.toIntOrNull(), m, d)) }, Modifier.fillMaxWidth(), accent, enabled = m != null && d != null, main = true)
    }
}

private fun detailText(model: AppModel, detail: String): String {
    val day = runCatching { LocalDate.parse(detail) }.getOrNull() ?: return detail
    return when (day) {
        model.store.today -> "today"
        model.store.today.plus(1, DateTimeUnit.DAY) -> "tomorrow"
        else -> day.short()
    }
}

@Composable
private fun QuietWord(label: String, onClick: () -> Unit) {
    Box(Modifier.quietClickable(onClick = onClick).defaultMinSize(Spacing.Target, Spacing.Target), contentAlignment = Alignment.Center) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
    }
}

@Composable
fun QuickFillEntry(model: AppModel, module: Module, line: Boolean = false) {
    val n = QuickFillSources.cards(model, module).size
    if (n == 0) return
    if (line) {
        app.pokeplan.ui.link.LinkLine("Quick fill", "$n to fill in") { model.quickFillModule = module; model.quickFillOpen = true }
        return
    }
    val accent = ModuleAccent.valueOf(module.name).accent
    TextBox {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Quick fill", style = MaterialTheme.typography.bodyLarge)
                Text(if (n == 1) "1 thing to fill in" else "$n things to fill in", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            PixelButton("Open", { model.quickFillModule = module; model.quickFillOpen = true }, color = accent, compact = true)
        }
    }
}

@Composable
fun QuickFillHomeCard(model: AppModel) {
    val counts = QuickFillSources.counts(model)
    val n = counts.values.sum()
    if (n == 0) return
    HomeSection {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Quick fill", style = MaterialTheme.typography.bodyLarge)
                Text(
                    (if (n == 1) "1 thing" else "$n things") + " to fill in, in " + counts.keys.sortedBy { it.ordinal }.joinToString(", ") { it.label },
                    style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
                )
            }
            PixelButton("Open", { model.quickFillModule = null; model.quickFillOpen = true }, compact = true)
        }
    }
}
