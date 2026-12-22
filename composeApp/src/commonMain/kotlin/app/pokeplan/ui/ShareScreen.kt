package app.pokeplan.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import app.pokeplan.app.ai.AiAnswers
import app.pokeplan.app.ai.AiChange
import app.pokeplan.app.ai.AiField
import app.pokeplan.app.ai.AiKind
import app.pokeplan.app.ai.AiOutcome
import app.pokeplan.app.ai.AiProposal
import app.pokeplan.app.ai.AiRefused
import app.pokeplan.app.ai.AiTarget
import app.pokeplan.app.ai.baseTargets
import app.pokeplan.app.ai.careTargets
import app.pokeplan.app.ai.clean
import app.pokeplan.app.ai.healTargets
import app.pokeplan.app.ai.linkTargets
import app.pokeplan.app.ai.mintTargets
import app.pokeplan.app.platform.NoteFile
import app.pokeplan.base.RecipeRules
import app.pokeplan.ui.base.openRecipeImport
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.PixelTimeField
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.ToggleRow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Something shared into PokéLife, waiting for the player to say where it goes. Nothing is saved until Add. */
data class PendingShare(val text: String? = null, val files: List<NoteFile> = emptyList()) {
    /** The AI answer file in it, if it is one. */
    val answer: String? get() = (text ?: files.singleOrNull()?.text)?.takeIf { AiAnswers.looksLike(it) }
}

/** Every kind a share or an AI file can add, for all six modules. Stores open only when a kind is looked at. */
internal fun AppModel.aiTargets(): List<AiTarget> =
    listOf(AiAnswers.planTask(store)) + careTargets { care } + healTargets({ heal }, { store.nowMillis }) + mintTargets { mint } + baseTargets { base } + linkTargets { link }

private const val NOTE = "Note"
private const val RECIPE = "Recipe"
private val MODULE_ORDER = listOf("PLAN", "CARE", "HEAL", "MINT", "BASE", "LINK")

/** A module the player locked opens here only after the phone's own screen lock, as it does everywhere else. */
private class Locks(val model: AppModel) {
    var opened by mutableStateOf(emptySet<String>())
    fun locked(module: String) = module in model.data.settings.lockedModules && module !in opened
    fun unlock(module: String) {
        model.gate?.authenticate { ok -> if (ok) opened = opened + module }
    }
}

@Composable
internal fun ShareScreen(model: AppModel) {
    val share = model.pendingShare ?: return
    val close = { model.pendingShare = null }
    val targets = remember(share) { model.aiTargets() }
    val locks = remember(share) { Locks(model) }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(Spacing.L),
        verticalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        PixelTitle("Add to PokéLife")
        val answer = share.answer
        when {
            answer != null -> FromAi(model, targets, locks, answer, close)
            share.files.isNotEmpty() -> {
                Quiet(share.files.joinToString("\n") { it.name })
                Quiet("PLAN, Note")
                PixelButton("Add", { close(); model.openSharedNotes(share.files) }, Modifier.fillMaxWidth())
            }
            else -> FromText(model, targets, locks, share.text.orEmpty(), close)
        }
        PixelButton("Cancel", close, Modifier.fillMaxWidth(), Pixel.InkSoft)
    }
}

@Composable
private fun Quiet(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Keys(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Quiet(label)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        options.forEach { TabButton(it, it == selected, { onSelect(it) }) }
    }
}

@Composable
private fun FromText(model: AppModel, targets: List<AiTarget>, locks: Locks, text: String, close: () -> Unit) {
    val link = remember(text) { RecipeRules.findLink(text) }
    var module by remember(text) { mutableStateOf(if (link != null) "BASE" else "PLAN") }
    fun kindsOf(m: String) = buildList {
        if (m == "BASE" && link != null) add(RECIPE)
        targets.filter { it.module == m }.forEach { add(it.label) }
        if (m == "PLAN") add(NOTE)
    }
    var picked by remember(text) { mutableStateOf("") }
    val kind = picked.takeIf { it in kindsOf(module) } ?: kindsOf(module).first()
    Text(text.trim().let { if (it.length > 300) it.take(300) + "…" else it }, style = MaterialTheme.typography.bodyLarge)
    Keys("Module", MODULE_ORDER, module) { module = it; picked = "" }
    if (locks.locked(module)) {
        PixelButton("Unlock $module", { locks.unlock(module) }, Modifier.fillMaxWidth())
        return
    }
    Keys("As", kindsOf(module), kind) { picked = it }
    when (kind) {
        RECIPE -> PixelButton("Add", { close(); openRecipeImport(model, link.orEmpty()) }, Modifier.fillMaxWidth())
        NOTE -> PixelButton("Add", { close(); model.openSharedNotes(listOf(NoteFile("Shared note.md", text))) }, Modifier.fillMaxWidth())
        else -> targets.firstOrNull { it.module == module && it.label == kind }?.let { t ->
            Form(model, t, text) { done -> close(); model.aiChanges = done }
        }
    }
}

@Composable
private fun Form(model: AppModel, target: AiTarget, text: String, given: Map<String, String> = emptyMap(), onDone: (List<AiChange>) -> Unit) {
    // A shopping list takes one item from each line.
    val many = target.id == "base.shopping"
    var values by remember(target.id, text) {
        val first = target.textField?.let { f -> mapOf(f to if (many) text.trim() else text.trim().lineSequence().first().trim().take(200)) }.orEmpty()
        val rest = if (target.textField == "title" && '\n' in text.trim() && target.fields.any { it.key == "notes" || it.key == "text" }) {
            mapOf(target.fields.first { it.key == "notes" || it.key == "text" }.key to text.trim().substringAfter('\n').trim())
        } else emptyMap()
        // A file may name a choice (an account, a person): keep it only when it is one on this phone.
        val known = given.mapNotNull { (k, v) ->
            val f = target.fields.firstOrNull { it.key == k } ?: return@mapNotNull null
            if (f.kind != AiKind.CHOICE) k to v else runCatching { f.choices() }.getOrDefault(emptyList())
                .firstOrNull { it.first == v || it.second.equals(v, ignoreCase = true) }?.let { k to it.first }
        }.toMap()
        mutableStateOf(first + rest + known)
    }
    var more by remember(target.id) { mutableStateOf(false) }
    var problem by remember(target.id, values) { mutableStateOf<String?>(null) }
    val main = target.fields.filterIndexed { i, f -> f.required || f.key == target.textField || f.key in given || i < 3 }
    (if (more) target.fields else main).forEach { f ->
        FieldRow(model, f, values[f.key].orEmpty(), many && f.key == target.textField, target.module == "MINT" && hidesAmounts(model)) { v -> values = values + (f.key to v) }
    }
    if (!more && main.size < target.fields.size) PixelButton("More", { more = true }, color = Pixel.InkSoft, compact = true)
    problem?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) }
    PixelButton("Add", {
        val lines = if (many) values[target.textField].orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }.take(AiAnswers.MAX_ITEMS) else emptyList()
        val all = if (lines.size > 1) lines.map { values + (target.textField!! to it) } else listOf(values)
        val done = all.map { v ->
            try {
                val clean = target.clean(v.filterValues { it.isNotBlank() })
                target.check(clean)
                val added = target.add(clean)
                AiChange(added.title, AiOutcome.ADDED, added.detail, added.undo)
            } catch (e: AiRefused) {
                AiChange(v[target.textField].orEmpty().take(80), AiOutcome.LEFT_OUT, e.why)
            } catch (e: Exception) {
                AiChange(target.label, AiOutcome.LEFT_OUT, "It could not be added.")
            }
        }
        // One item that cannot be added stays on this page to be put right.
        if (done.size == 1 && done[0].outcome == AiOutcome.LEFT_OUT) problem = done[0].detail else onDone(done)
    }, Modifier.fillMaxWidth())
}

@Composable
private fun FieldRow(model: AppModel, field: AiField, value: String, many: Boolean, hidden: Boolean, onChange: (String) -> Unit) {
    val none = if (field.required) null else "None"
    when (field.kind) {
        AiKind.DATE -> {
            Quiet(field.label)
            PixelDateField(runCatching { LocalDate.parse(value) }.getOrNull(), model.store.today, Pixel.Blue, { onChange(it?.toString().orEmpty()) }, noneLabel = none)
        }
        AiKind.TIME -> PixelTimeField(runCatching { LocalTime.parse(value) }.getOrNull(), { onChange(it?.toString().orEmpty()) }, Pixel.Blue, label = field.label, noneLabel = none)
        AiKind.CHOICE -> {
            val all = remember(field) { runCatching { field.choices() }.getOrDefault(emptyList()) }
            val options: List<String?> = if (field.required) all.map { it.first } else listOf<String?>(null) + all.map { it.first }
            PixelChoice(options, value.ifEmpty { null }, { v -> all.firstOrNull { it.first == v }?.second ?: "None" }, { onChange(it.orEmpty()) }, label = field.label)
        }
        AiKind.NUMBER, AiKind.TEXT -> PixelField(
            value, onChange, Modifier.fillMaxWidth(), label = if (many) "${field.label}, one per line" else field.label,
            visualTransformation = if (field.key == "amount" && hidden) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = if (field.kind == AiKind.NUMBER) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        )
    }
}

@Composable
private fun FromAi(model: AppModel, targets: List<AiTarget>, locks: Locks, text: String, close: () -> Unit) {
    var proposals by remember(text, locks.opened) {
        // A locked module's items are neither checked nor shown until it is unlocked.
        val open = targets.filterNot { locks.locked(it.module) }
        mutableStateOf(AiAnswers.preview(model.store, open, text).map { p ->
            val shut = targets.firstOrNull { it.id == p.to && locks.locked(it.module) }
            if (shut == null) p else p.copy(problem = "Unlock ${shut.module} to add this.")
        })
    }
    var ticked by remember(text, locks.opened) {
        mutableStateOf(proposals.indices.filter { proposals[it].problem == null && !proposals[it].sensitive }.toSet())
    }
    var finishing by remember(text) { mutableStateOf<Int?>(null) }
    var finished by remember(text) { mutableStateOf(mapOf<Int, List<AiChange>>()) }
    Quiet("From your AI: ${proposals.size} ${if (proposals.size == 1) "item" else "items"}")
    MODULE_ORDER.filter { m -> locks.locked(m) && targets.any { t -> t.module == m && "\"${t.id}\"" in text } }.forEach { m ->
        PixelButton("Unlock $m", { locks.unlock(m) }, Modifier.fillMaxWidth())
    }
    proposals.forEachIndexed { i, p ->
        Rule()
        val target = targets.firstOrNull { it.id == p.to }
        val place = target?.let { "${it.module}, ${it.label}" }
        if (i in finished) {
            Text(p.title, style = MaterialTheme.typography.bodyLarge)
            Quiet("Added")
        } else if (p.problem != null) {
            Text(p.title, style = MaterialTheme.typography.bodyLarge)
            Quiet("Not added: ${p.problem}")
            val given = p.unfinished
            if (target != null && given != null && !locks.locked(target.module)) {
                if (finishing == i) Form(model, target, "", given) { done -> finished = finished + (i to done); finishing = null }
                else PixelButton("Fill in", { finishing = i }, color = Pixel.InkSoft, compact = true)
            }
        } else {
            ToggleRow(p.title, i in ticked, detail = listOfNotNull(place, masked(model, p.to, p.detail).ifEmpty { null }).joinToString(". ")) { on ->
                ticked = if (on) ticked + i else ticked - i
            }
            val other = moved(targets, p)
            if (other != null) PixelButton("Move to ${other.second}", {
                proposals = proposals.toMutableList().also { it[i] = other.first }
            }, color = Pixel.InkSoft, compact = true)
        }
    }
    val chosen = proposals.filterIndexed { i, _ -> i in ticked }
    PixelButton("Add ${chosen.size}", {
        val left = proposals.filterIndexed { i, p -> p.problem != null && i !in finished }.map { AiChange(it.title, AiOutcome.LEFT_OUT, it.problem!!) }
        val done = AiAnswers.apply(model.store, targets, chosen, model::completeTask)
        close()
        model.aiChanges = done + finished.values.flatten() + left
    }, Modifier.fillMaxWidth(), enabled = chosen.isNotEmpty() || finished.isNotEmpty())
}

/** MINT's Hide amounts covers this screen too (MINT.md, Privacy). */
private fun hidesAmounts(model: AppModel) = runCatching { model.mint.data.settings.hideValues }.getOrDefault(true)

private fun masked(model: AppModel, to: String, detail: String) =
    if (to.startsWith("mint.") && hidesAmounts(model)) detail.replace(Regex("Amount: [^,]*"), "Amount: •••") else detail

/** A new task can become a shopping line and back: the same words, the other place. */
private fun moved(targets: List<AiTarget>, p: AiProposal): Pair<AiProposal, String>? {
    val values = p.values?.takeUnless { p.asksDone } ?: return null
    val (to, from, field) = when (p.to) {
        AiAnswers.PLAN_TASK -> Triple("base.shopping", "title", "name")
        "base.shopping" -> Triple(AiAnswers.PLAN_TASK, "name", "title")
        else -> return null
    }
    val target = targets.firstOrNull { it.id == to } ?: return null
    // Only a bare line moves: a day or notes would be lost.
    val words = values[from]?.takeIf { values.size == 1 } ?: return null
    return p.copy(to = to, values = mapOf(field to words), detail = "") to if (to == "base.shopping") "Shopping" else "Task"
}
