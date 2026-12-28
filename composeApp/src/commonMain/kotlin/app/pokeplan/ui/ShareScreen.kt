package app.pokeplan.ui

import app.pokeplan.app.ai.AiNames
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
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
import app.pokeplan.app.ai.planTargets
import app.pokeplan.app.ai.receiptTarget
import app.pokeplan.app.ai.clean
import app.pokeplan.app.ai.healNoteTarget
import app.pokeplan.app.ai.healTargets
import app.pokeplan.app.ai.linkTargets
import app.pokeplan.app.ai.mintTargets
import app.pokeplan.app.platform.NoteFile
import app.pokeplan.app.platform.Paper
import app.pokeplan.base.RecipeRules
import app.pokeplan.mint.Money
import app.pokeplan.mint.ReceiptRead
import app.pokeplan.mint.Receipts
import app.pokeplan.plan.QuickAdd
import app.pokeplan.ui.base.openRecipeImport
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.PageFoot
import app.pokeplan.ui.screens.PixelDateField
import app.pokeplan.ui.screens.PixelTimeField
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.SettingLine
import app.pokeplan.ui.screens.TabButton
import app.pokeplan.ui.screens.uses
import app.pokeplan.ui.theme.KeyLabel
import app.pokeplan.ui.theme.LocalFrameTone
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.ModuleTone
import app.pokeplan.ui.theme.Notice
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelKey
import app.pokeplan.ui.theme.Reveal
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.CheckRow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

data class PendingShare(val text: String? = null, val files: List<NoteFile> = emptyList(), val paper: Paper? = null) {
    val answer: String? get() = (text ?: files.singleOrNull()?.text)?.takeIf { AiAnswers.looksLike(it) }
}

internal fun AppModel.aiTargets(): List<AiTarget> =
    planTargets(store) + careTargets { care } + healTargets({ heal }, { store.nowMillis }) + mintTargets { mint } + baseTargets { base } + linkTargets { link }

@OptIn(ExperimentalEncodingApi::class)
private fun AppModel.paperTargets(paper: Paper): List<AiTarget> {
    val receipt = receiptTarget({ mint }, paper.pages.firstOrNull()?.let { Base64.encode(it.picture) }.orEmpty())
    return aiTargets().map { if (it.id == receipt.id) receipt else it } + healNoteTarget { heal }
}

private const val NOTE = "Note"
private const val RECIPE = "Recipe"
private val MODULES = listOf(Module.PLAN, Module.CARE, Module.HEAL, Module.MINT, Module.BASE, Module.LINK)

internal class ModuleLocks(val model: AppModel) {
    var opened by mutableStateOf(emptySet<String>())
    fun locked(module: String): Boolean {
        val on = module in model.data.settings.lockedModules || (module == Module.MINT.name && model.mintData.settings.gate)
        return on && module !in opened && model.gate?.available() == true
    }
    fun unlock(module: String) {
        model.gate?.authenticate { ok -> if (ok) opened = opened + module }
    }
}

private fun accentOf(module: String) = ModuleAccent.entries.first { it.name == module }

@Composable
internal fun Toned(module: String, content: @Composable () -> Unit) =
    if (ModuleAccent.entries.any { it.name == module }) ModuleTone(accentOf(module), content) else content()

@Composable
internal fun ShareScreen(model: AppModel) {
    val share = model.pendingShare ?: return
    val close = { model.pendingShare = null }
    val targets = remember(share) { share.paper?.let(model::paperTargets) ?: model.aiTargets() }
    val locks = remember(share) { ModuleLocks(model) }
    val receipt = remember(share) { share.paper?.let { Receipts.read(it.text, model.mintData.settings.currency, model.store.today) } }
    val answer = share.answer
    when {
        answer != null -> FromAi(model, targets, locks, answer, close)
        share.files.isNotEmpty() -> FromFiles(model, share.files, close)
        else -> FromText(model, targets, locks, share.paper?.text ?: share.text.orEmpty(), receipt, close)
    }
}

@Composable
private fun Page(subtitle: String?, close: () -> Unit, foot: (@Composable () -> Unit)?, body: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Add to PokéLife", subtitle = subtitle, onBack = close)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.Page, vertical = Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.M),
            content = body,
        )
        if (foot != null) PageFoot { Column(Modifier.weight(1f)) { foot() } }
    }
}

@Composable
private fun Quiet(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)

@Composable
private fun Problem(text: String) = Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
    Glyph("flag", Pixel.Danger, size = 16.dp)
    Text(text, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
}

@Composable
private fun FromFiles(model: AppModel, files: List<NoteFile>, close: () -> Unit) = Toned("PLAN") {
    Page(null, close, { FormSave(if (files.size == 1) "Add note" else "Add ${files.size} notes", { close(); model.openSharedNotes(files) }, accentOf("PLAN").accent) }) {
        SectionLabel("Plan notes", icon = Module.PLAN.icon)
        files.forEach { Text(it.name, style = MaterialTheme.typography.bodyLarge) }
    }
}

private class Draft(val model: AppModel, val target: AiTarget, start: Map<String, String>) {
    var values by mutableStateOf(start)
    var refused by mutableStateOf<AiRefused?>(null)

    fun set(key: String, value: String) {
        var next = values + (key to value)
        if (value.isBlank()) target.fields.filter { it.needs == key }.forEach { next = next - it.key }
        values = next
        refused = null
    }

    private fun items(): List<Map<String, String>> {
        val key = target.textField
        val lines = if (target.id == SHOPPING && key != null) values[key].orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }.take(AiAnswers.MAX_ITEMS) else emptyList()
        return if (lines.size > 1) lines.map { values + (key!! to it) } else listOf(values)
    }

    private fun cleaned(v: Map<String, String>) = target.clean(v.filterValues { it.isNotBlank() }, model.store.today, AppFormats.monthFirst).also { target.check(it) }

    fun checked(): Map<String, String>? = try {
        cleaned(values)
    } catch (e: AiRefused) {
        refused = e
        null
    } catch (e: Exception) {
        refused = AiRefused("It cannot be added.")
        null
    }

    fun add(): List<AiChange>? {
        val done = items().map { v ->
            try {
                val added = target.add(cleaned(v))
                AiChange(added.title, AiOutcome.ADDED, added.detail, target.module, added.undo)
            } catch (e: AiRefused) {
                refused = e
                AiChange(v[target.textField].orEmpty().take(80), AiOutcome.LEFT_OUT, e.why, target.module)
            } catch (e: Exception) {
                refused = AiRefused("It could not be added.")
                AiChange(target.label, AiOutcome.LEFT_OUT, "It could not be added.", target.module)
            }
        }
        return done.takeUnless { it.size == 1 && it[0].outcome == AiOutcome.LEFT_OUT }
    }
}

private const val SHOPPING = "base.shopping"
private const val EXPENSE = "mint.expense"
private const val HEALTH_NOTE = "heal.note"
private const val NOTES_KEY = "notes"

private fun draftOf(model: AppModel, target: AiTarget, text: String, receipt: ReceiptRead?): Draft {
    val key = target.textField
    val words = text.trim()
    var start = emptyMap<String, String>()
    if (receipt != null && target.id == EXPENSE) {
        start = listOfNotNull(
            receipt.amountMinor?.let { "amount" to Money.plain(it, model.mintData.settings.currency) },
            receipt.shop.takeIf { it.isNotEmpty() }?.let { "payee" to it },
            receipt.day?.let { "date" to it.toString() },
        ).toMap()
    } else if (receipt != null && target.id == HEALTH_NOTE) {
        start = mapOf("text" to words)
    } else if (key != null && words.isNotEmpty()) {
        val first = words.lineSequence().first().trim()
        val parsed = if (target.id == AiAnswers.PLAN_TASK) QuickAdd.parse(first, model.store.today) else null
        val named = parsed?.takeIf { it.planned != null && it.due == null && it.title.isNotBlank() }
        start = mapOf(key to if (target.id == SHOPPING) words else (named?.title ?: first).take(200))
        if (named != null) {
            start = start + ("planned" to named.planned.toString())
            named.plannedTime?.let { start = start + ("time" to it.toString()) }
        }
        val notes = target.fields.firstOrNull { it.key == NOTES_KEY || it.key == "text" }?.key
        if (notes != null && notes != key && '\n' in words) start = start + (notes to words.substringAfter('\n').trim())
    }
    return Draft(model, target, start)
}

@Composable
private fun ModuleKeys(modules: List<Module>, selected: Module, onSelect: (Module) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        modules.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                row.forEach { m ->
                    PixelKey({ onSelect(m) }, Modifier.weight(1f), key = accentOf(m.name).accent, selected = m == selected, fill = true, horizontal = Spacing.XS) { look ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ItemIcon(m.icon, size = 28.dp, description = null)
                            KeyLabel(m.label, look)
                        }
                    }
                }
                repeat(3 - row.size) { Column(Modifier.weight(1f)) {} }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Keys(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        options.forEach { TabButton(it, it == selected, { onSelect(it) }) }
    }
}

@Composable
private fun FromText(model: AppModel, targets: List<AiTarget>, locks: ModuleLocks, text: String, receipt: ReceiptRead?, close: () -> Unit) {
    val link = remember(text) { RecipeRules.findLink(text) }
    val modules = MODULES.filter { model.uses(it) }.ifEmpty { listOf(Module.PLAN) }
    var module by remember(text) { mutableStateOf(Module.MINT.takeIf { receipt?.amountMinor != null && it in modules } ?: Module.BASE.takeIf { link != null && it in modules } ?: Module.PLAN.takeIf { it in modules } ?: modules.first()) }
    fun kindsOf(m: Module) = buildList {
        if (m == Module.BASE && link != null) add(RECIPE)
        targets.filter { it.module == m.name && it.label != RECIPE }.forEach { add(it.label) }
        if (m == Module.PLAN) add(NOTE)
    }
    var picked by remember(text) { mutableStateOf(if (receipt != null) NOTE else "") }
    val kind = picked.takeIf { it in kindsOf(module) } ?: kindsOf(module).first()
    val drafts = remember(text) { mutableStateMapOf<String, Draft>() }
    val shut = locks.locked(module.name)
    val target = targets.firstOrNull { it.module == module.name && it.label == kind }.takeUnless { shut }
    val draft = target?.let { t -> remember(t.id, text) { drafts.getOrPut(t.id) { draftOf(model, t, text, receipt) } } }
    Toned(module.name) {
        val accent = accentOf(module.name).accent
        Page(null, close, {
            when {
                shut -> FormSave("Unlock ${module.label}", { locks.unlock(module.name) }, accent)
                kind == RECIPE -> FormSave("Get recipe", { close(); openRecipeImport(model, link.orEmpty()) }, accent)
                kind == NOTE -> FormSave("Add note", { close(); model.openSharedNotes(listOf(NoteFile("Shared note.md", text))) }, accent)
                draft != null -> FormSave("Add", { draft.add()?.let { close(); model.aiChanges = it } }, accent)
            }
        }) {
            ModuleKeys(modules, module) { module = it; picked = "" }
            if (shut) {
                Quiet("${module.label} is locked.")
                return@Page
            }
            Keys(kindsOf(module), kind) { picked = it }
            if (draft == null || draft.target.textField == null) {
                Text(text.trim().let { if (it.length > 300) it.take(300) + "…" else it }, style = MaterialTheme.typography.bodyLarge)
            }
            if (draft != null) Fields(draft, emptySet())
        }
    }
}

@Composable
private fun Fields(draft: Draft, given: Set<String>) {
    val target = draft.target
    var more by remember(draft) { mutableStateOf(false) }
    val refused = draft.refused
    val main = target.fields.filterIndexed { i, f -> f.required || f.key == target.textField || f.key in given || i < 3 || f.key == "list" }
    fun shown(f: AiField) = f.needs == null || !draft.values[f.needs].isNullOrBlank()
    val hidden = target.module == "MINT" && hidesAmounts(draft.model)
    @Composable
    fun row(f: AiField) = FieldRow(draft, f, many = target.id == SHOPPING && f.key == target.textField, hidden = hidden, error = refused?.why.takeIf { refused?.field == f.key })
    main.filter(::shown).forEach { row(it) }
    val rest = target.fields.filterNot { it in main }.filter(::shown)
    if (rest.isNotEmpty()) FormDisclosure("Additional details", more || rest.any { it.key == refused?.field }, { more = !more }) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.M)) { rest.forEach { row(it) } }
    }
    if (refused != null && target.fields.none { it.key == refused.field }) Problem(refused.why)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FieldRow(draft: Draft, field: AiField, many: Boolean, hidden: Boolean, error: String?) {
    val value = draft.values[field.key].orEmpty()
    val onChange = { v: String -> draft.set(field.key, v) }
    if (field.kind == AiKind.TEXT || field.kind == AiKind.NUMBER) {
        PixelField(
            value, onChange, Modifier.fillMaxWidth(), label = if (many) "${field.label}, one per line" else field.label, error = error,
            large = field.key == draft.target.textField && !many,
            visualTransformation = if ((field.key == "amount" || field.key == "split") && hidden) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = if (field.kind == AiKind.NUMBER) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        )
        return
    }
    val accent = LocalFrameTone.current?.band ?: Pixel.Blue
    val choices = remember(field) { if (field.kind == AiKind.CHOICE) runCatching { field.choices() }.getOrDefault(emptyList()) else emptyList() }
    val day = runCatching { LocalDate.parse(value.substringBefore('T')) }.getOrNull()
    val clock = runCatching { LocalTime.parse(if (field.kind == AiKind.DATETIME) value.substringAfter('T', "") else value) }.getOrNull()
    val shown = when (field.kind) {
        AiKind.DATE -> day?.let { AppFormats.dateShort(it) }
        AiKind.TIME -> clock?.let { AppFormats.time(it) }
        AiKind.DATETIME -> day?.let { AppFormats.dateShort(it) + clock?.let { t -> ", " + AppFormats.time(t) }.orEmpty() }
        else -> choices.firstOrNull { it.first == value }?.second
    }
    var open by remember(draft, field.key) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (field.required) FormLabel(field.label) else SettingLine(field.label, shown.orEmpty(), { open = !open }, placeholder = "None")
        @Composable
        fun picker() {
            val none = if (field.required) null else "None"
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                when (field.kind) {
                    AiKind.DATE -> PixelDateField(day, draft.model.store.today, accent, { onChange(it?.toString().orEmpty()) }, noneLabel = none)
                    AiKind.TIME -> PixelTimeField(clock, { onChange(it?.toString().orEmpty()) }, accent, noneLabel = none)
                    AiKind.DATETIME -> {
                        PixelDateField(day, draft.model.store.today, accent, { d -> onChange(d?.let { "${it}T${clock ?: LocalTime(9, 0)}" }.orEmpty()) }, noneLabel = none)
                        if (day != null) PixelTimeField(clock, { t -> onChange("${day}T${t ?: LocalTime(9, 0)}") }, accent)
                    }
                    else -> FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        if (none != null) TabButton(none, value.isEmpty(), { onChange("") })
                        choices.forEach { (v, label) -> TabButton(label, v == value, { onChange(v) }) }
                    }
                }
            }
        }
        if (field.required) picker() else Reveal(open) { picker() }
        if (error != null) Problem(error)
    }
}

@Composable
private fun FromAi(model: AppModel, targets: List<AiTarget>, locks: ModuleLocks, text: String, close: () -> Unit) {
    val read = remember(text, locks.opened) {
        AiAnswers.preview(model.store, targets.filterNot { locks.locked(it.module) }, text).map { p ->
            val shut = targets.firstOrNull { it.id == p.to && locks.locked(it.module) }
            if (shut == null) p else p.copy(title = shut.label, problem = "Unlock ${moduleNamed(shut.module).label} to add this.")
        }
    }
    val choice = remember(text) { mutableStateMapOf<Int, Boolean>() }
    val changed = remember(text) { mutableStateMapOf<Int, AiProposal>() }
    var finishing by remember(text) { mutableStateOf<Pair<Int, Draft>?>(null) }
    val items = read.mapIndexed { i, p -> changed[i] ?: p }
    fun ticked(i: Int) = items[i].problem == null && (choice[i] ?: (!items[i].sensitive && items[i].warning == null))
    val chosen = items.filterIndexed { i, _ -> ticked(i) }
    val refusedFile = items.size == 1 && items[0].to.isEmpty() && items[0].problem != null
    val count = if (refusedFile) null else "From your AI: ${items.size} ${if (items.size == 1) "item" else "items"}"
    Page(count, close, {
        if (refusedFile) FormSave("Close", close, Pixel.Blue)
        else FormSave("Add ${chosen.size}", {
            val left = items.filter { it.problem != null }.map { AiChange(it.title, AiOutcome.LEFT_OUT, it.problem!!, moduleOf(targets, it)) }
            val done = AiAnswers.apply(model.store, targets, chosen, model::completeTask)
            close()
            model.aiChanges = done + left
        }, Pixel.Blue, enabled = chosen.isNotEmpty())
    }) {
        if (refusedFile) {
            Notice(items[0].problem!!, tone = NoticeTone.DANGER)
            return@Page
        }
        @Composable
        fun item(i: Int) {
            val p = items[i]
            val target = targets.firstOrNull { it.id == p.to }
            val module = moduleOf(targets, p)
            Toned(module) {
                val indent = Modifier.padding(start = Spacing.XL + Spacing.M)
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    if (p.problem != null) Column(indent.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        Text(p.title, style = MaterialTheme.typography.bodyLarge)
                        Problem(p.problem!!)
                        val given = p.unfinished
                        if (target != null && given != null && !locks.locked(target.module)) {
                            val open = finishing?.takeIf { it.first == i }?.second
                            if (open == null) PixelButton("Fill in", { finishing = i to filling(model, target, given) }, compact = true)
                            else {
                                Fields(open, given.keys)
                                PixelButton("Done", {
                                    open.checked()?.let { values ->
                                        val filled = p.copy(title = target.textField?.let { values[it] } ?: p.title, values = values, problem = null, detail = summary(target, values))
                                        val next = AiAnswers.warned(targets, items.mapIndexed { j, other -> if (j == i) filled else other })[i]
                                        changed[i] = next
                                        choice[i] = next.warning == null
                                        finishing = null
                                    }
                                }, Modifier.fillMaxWidth())
                            }
                        }
                    } else {
                        val words = listOfNotNull("Change".takeIf { !p.isAdd }, target?.label, masked(model, p.to, readable(p.detail)).ifEmpty { null }).joinToString(". ")
                        CheckRow(p.title, ticked(i), detail = words, color = LocalFrameTone.current?.band ?: Pixel.Green) { choice[i] = it }
                        p.warning?.let { Column(indent) { Problem(it) } }
                        moved(targets, p)?.let { (other, place) -> PixelButton("Move to $place", { changed[i] = other }, indent, color = Pixel.InkSoft, compact = true) }
                    }
                }
            }
        }
        (MODULES.map { it.name } + "").forEach { name ->
            val which = items.indices.filter { moduleOf(targets, items[it]) == name }
            if (which.isEmpty()) return@forEach
            val m = MODULES.firstOrNull { it.name == name }
            Toned(name) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    SectionLabel(m?.label ?: "Not known", icon = m?.icon)
                    if (m != null) Rule(m.look.accent.copy(alpha = 0.6f))
                    if (locks.locked(name)) PixelButton("Unlock ${m?.label}", { locks.unlock(name) }, Modifier.fillMaxWidth())
                    which.forEach { item(it) }
                }
            }
        }
    }
}

private fun moduleNamed(name: String) = MODULES.first { it.name == name }

private fun moduleOf(targets: List<AiTarget>, p: AiProposal) = targets.firstOrNull { it.id == p.to }?.module.orEmpty()

private fun filling(model: AppModel, target: AiTarget, given: Map<String, String>): Draft {
    val known = given.mapNotNull { (k, v) ->
        val f = target.fields.firstOrNull { it.key == k } ?: return@mapNotNull null
        if (f.kind != AiKind.CHOICE) k to v else runCatching { f.choices() }.getOrDefault(emptyList())
            .let { all -> AiNames.match(all, v) }?.let { k to it }
    }.toMap()
    return Draft(model, target, known)
}

private fun summary(target: AiTarget, values: Map<String, String>) = target.fields.mapNotNull { f ->
    values[f.key]?.takeIf { f.key != target.textField }?.let { v -> "${f.label}: " + (runCatching { f.choices() }.getOrDefault(emptyList()).firstOrNull { it.first == v }?.second ?: v).replace('\n', ' ').take(60) }
}.joinToString(", ")

private val DATES = Regex("\\d{4}-\\d{2}-\\d{2}(T\\d{2}:\\d{2})?|\\b\\d{2}:\\d{2}\\b")

internal fun readable(detail: String): String = DATES.replace(detail) { m ->
    val v = m.value
    runCatching {
        when {
            v.length == 5 -> AppFormats.time(LocalTime.parse(v))
            'T' in v -> AppFormats.dateShort(LocalDate.parse(v.take(10))) + " " + AppFormats.time(LocalTime.parse(v.drop(11)))
            else -> AppFormats.dateShort(LocalDate.parse(v))
        }
    }.getOrDefault(v)
}

private fun hidesAmounts(model: AppModel) = runCatching { model.mint.data.settings.hideValues }.getOrDefault(true)

private fun masked(model: AppModel, to: String, detail: String) =
    if (to.startsWith("mint.") && hidesAmounts(model)) detail.replace(Regex("(Amount|Fee|Fee each installment): \\d+([.,]\\d+)*"), "$1: •••").replace(Regex("Split by category: .*"), "Split by category: •••") else detail

private fun moved(targets: List<AiTarget>, p: AiProposal): Pair<AiProposal, String>? {
    val values = p.values?.takeUnless { p.asksDone } ?: return null
    val (to, from, field) = when (p.to) {
        AiAnswers.PLAN_TASK -> Triple("base.shopping", "title", "name")
        "base.shopping" -> Triple(AiAnswers.PLAN_TASK, "name", "title")
        else -> return null
    }
    val target = targets.firstOrNull { it.id == to } ?: return null
    val words = values[from]?.takeIf { values.size == 1 } ?: return null
    return p.copy(to = to, values = mapOf(field to words), detail = "") to if (to == "base.shopping") "Shopping" else "Task"
}
