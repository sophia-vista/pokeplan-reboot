package app.pokeplan.ui.screens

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

/**
 * Where Quick fill gets its cards and how an answer is saved (REP-119, `DESIGN_SYSTEM.md` 12D). Each module builds its
 * own cards from its own records (`MintFill`, `LinkFill`, `BaseFill`, `PlanFill`) and an answer goes through the same
 * store call a hand edit uses. A locked, gated or still-opening module gives no cards. CARE and HEAL give none.
 */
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

    /** The cards of [only] (one module) or of every module, in the modules' rainbow order. */
    fun cards(model: AppModel, only: Module? = null): List<FillCard> = buildList {
        fun add(module: Module, build: () -> List<FillCard>) { if ((only == null || only == module) && open(model, module)) addAll(build()) }
        add(Module.PLAN) { PlanFill.cards(model.data.tasks, model.store.today) }
        add(Module.MINT) { MintFill.cards(model.mintData) }
        add(Module.BASE) { BaseFill.cards(model.baseData) }
        add(Module.LINK) { LinkFill.cards(model.linkData) }
    }

    /** How many cards each module could ask now; Home shows only these counts, never a name or an amount (6a). */
    fun counts(model: AppModel): Map<Module, Int> =
        cards(model).groupingBy { Module.valueOf(it.module) }.eachCount()

    /** Saves [answer] (a choice key, or the typed text) for [card]; null when saved, else what to tell the player. */
    fun save(model: AppModel, card: FillCard, answer: String): String? {
        val record = card.id.split(":").getOrNull(1) ?: return "That card is out of date."
        return when (Module.valueOf(card.module)) {
            Module.MINT -> {
                val out = model.mint.fillCategory(record, answer)
                if (out.rewards.isNotEmpty()) model.effect(Sfx.ITEM_GET)
                out.refused
            }
            Module.LINK -> {
                val person = model.linkData.people.firstOrNull { it.id == record } ?: return "That person is gone."
                model.link.updatePerson(person.copy(category = answer)).refused
            }
            Module.BASE -> {
                val milli = Quantity.parse(answer) ?: return "Enter a number like 2 or 1.5."
                model.base.setQuantity(record, milli)
            }
            Module.PLAN -> {
                val minutes = answer.toIntOrNull() ?: return "That time is not a number."
                if (model.data.tasks.none { it.id == record && it.isOpen }) "That task is done or gone." else { model.store.setEstimate(record, minutes); null }
            }
            else -> "That card is out of date."
        }
    }

    /** Puts a saved answer back to empty (the deck's Undo). A paid record-logged event stays paid and never pays twice. */
    fun revert(model: AppModel, card: FillCard) {
        val record = card.id.split(":").getOrNull(1) ?: return
        when (Module.valueOf(card.module)) {
            Module.MINT -> model.mint.categorise(setOf(record), null)
            Module.LINK -> model.linkData.people.firstOrNull { it.id == record }?.let { model.link.updatePerson(it.copy(category = "")) }
            Module.BASE -> model.base.setQuantity(record, null)
            Module.PLAN -> model.store.setEstimate(record, null)
            else -> Unit
        }
    }
}

/** How far a card is dragged before letting go counts as an answer. */
private val REACH = 96.dp

/**
 * The deck, full screen. A swipe right saves the suggestion (or what is typed), a swipe left puts the card off; the
 * visible keys and the card's screen-reader actions do the same, so no swipe is ever the only way (12A). Under Reduce
 * motion the card snaps back instead of sliding and tilting.
 */
@Composable
fun QuickFillScreen(model: AppModel, only: Module?, onClose: () -> Unit) {
    var deck by remember { mutableStateOf(FillDeck.of(QuickFillSources.cards(model, only))) }
    var message by remember { mutableStateOf<String?>(null) }
    val total = remember { deck.left }
    val module = only
    SectionScaffold(
        title = if (module == null) "Quick fill" else "Quick fill: ${module.label}", subtitle = if (deck.done) null else "${deck.left} left",
        onBack = onClose, icon = "journal", color = (module?.let { ModuleAccent.valueOf(it.name) } ?: ModuleAccent.PLAN).header,
    ) {
        val card = deck.current
        if (card == null) {
            TextBox {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    PixelTitle(if (total == 0) "Nothing to fill in" else "All caught up")
                    Text(
                        if (total == 0) "Every record has what it needs right now." else "${deck.answered} filled in. Cards you put off come back next time.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    if (deck.canUndo) PixelButton("Undo last", { undo(model, deck).let { deck = it } }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
                    PixelButton("Done", onClose, Modifier.fillMaxWidth(), Pixel.Tone)
                }
            }
            return@SectionScaffold
        }
        val answer = { key: String ->
            val failed = QuickFillSources.save(model, card, key)
            if (failed != null) message = failed else { message = null; model.haptic(); deck = deck.answer(key) }
        }
        val skip = { message = null; deck = deck.skip() }
        key(card.id) { FillCardView(model, card, message, onAnswer = answer, onSkip = skip) }
        if (deck.canUndo) PixelButton("Undo last", { message = null; deck = undo(model, deck) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

private fun undo(model: AppModel, deck: FillDeck): FillDeck {
    (deck.history.lastOrNull() as? FillStep.Answered)?.let { QuickFillSources.revert(model, it.card) }
    return deck.undo()
}

@Composable
private fun FillCardView(model: AppModel, card: FillCard, message: String?, onAnswer: (String) -> Unit, onSkip: () -> Unit) {
    val accent = ModuleAccent.valueOf(card.module).accent
    val module = Module.valueOf(card.module)
    var typed by remember { mutableStateOf("") }
    val canSwipeSave = card.acceptsAtOnce || (card.entry != FillEntry.PICK && card.cleanText(typed) != null)
    val save = {
        when {
            card.acceptsAtOnce -> onAnswer(card.suggestion!!.key)
            card.entry == FillEntry.PICK -> Unit
            else -> card.cleanText(typed)?.let(onAnswer) ?: Unit
        }
    }
    val reduce = model.data.settings.reduceMotion
    val reach = with(LocalDensity.current) { REACH.toPx() }
    var dragging by remember { mutableStateOf(false) }
    var dragged by remember { mutableFloatStateOf(0f) }
    val shown by animateFloatAsState(if (dragging) dragged else 0f, if (dragging || reduce) snap() else tween(120), label = "fill")
    val saveLabel = "Save " + (card.suggestion?.label ?: "answer")
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        Box(
            Modifier.fillMaxWidth().semantics {
                customActions = buildList {
                    if (canSwipeSave) add(CustomAccessibilityAction(saveLabel) { save(); true })
                    add(CustomAccessibilityAction("Later") { onSkip(); true })
                }
            },
        ) {
            Box(
                Modifier.fillMaxWidth()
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
            ) {
                TextBox {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                            app.pokeplan.ui.ItemIcon(module.icon, size = 24.dp, description = null)
                            Text(module.label, style = MaterialTheme.typography.bodyMedium, color = accent)
                        }
                        PixelTitle(card.title)
                        if (card.detail.isNotBlank()) Text(card.detail, style = MaterialTheme.typography.bodyLarge, color = Pixel.InkSoft)
                        Text(card.question, style = MaterialTheme.typography.titleSmall)
                        if (card.suggestion != null) Text("Suggested: ${card.suggestion!!.label}", style = MaterialTheme.typography.bodyLarge, color = accent)
                        if (abs(shown) > reach / 3) Text(if (shown > 0) (if (canSwipeSave) "Save" else "Pick or type an answer first") else "Later", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
                    }
                }
            }
        }
        when (card.entry) {
            FillEntry.TEXT -> PixelField(typed, { typed = it.take(card.maxText) }, Modifier.fillMaxWidth(), singleLine = true, label = card.question)
            FillEntry.NUMBER -> DecimalField(typed, { typed = it }, card.maxText, Modifier.fillMaxWidth(), label = card.question)
            else -> Unit
        }
        if (card.choices.isNotEmpty()) PillFlow {
            card.choices.forEach { c: FillChoice -> PixelButton(c.label, { onAnswer(c.key) }, color = accent, compact = true) }
        }
        message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) }
        Row(Modifier.fillMaxWidth().padding(top = Spacing.XS), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Later", onSkip, Modifier.weight(1f), Pixel.InkSoft)
            when {
                card.acceptsAtOnce -> PixelButton("Save ${card.suggestion!!.label}", { save() }, Modifier.weight(1f), accent)
                card.entry != FillEntry.PICK -> PixelButton("Save", { save() }, Modifier.weight(1f), accent, enabled = card.cleanText(typed) != null)
            }
        }
    }
}

/** The key on a module's own home that opens its cards; nothing when it has none (never a zero). */
@Composable
fun QuickFillEntry(model: AppModel, module: Module) {
    val n = QuickFillSources.cards(model, module).size
    if (n == 0) return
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

/** Home's one row for it: the count only, so no name or amount shows on Home; the cards open in their own screen. */
@Composable
fun QuickFillHomeCard(model: AppModel) {
    val counts = QuickFillSources.counts(model)
    val n = counts.values.sum()
    if (n == 0) return
    TextBox {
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
