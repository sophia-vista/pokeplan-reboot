package app.pokeplan.ui.base

import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.saved
import app.pokeplan.ui.screens.kept
import app.pokeplan.ui.screens.formDraft
import androidx.compose.ui.semantics.semantics
import app.pokeplan.core.pokemon.Items
import app.pokeplan.app.GameStore
import androidx.compose.foundation.layout.Spacer
import app.pokeplan.app.base.addBuyTask
import app.pokeplan.ui.integrations.choreMemoryPreset
import app.pokeplan.ui.link.MemoryPreset
import app.pokeplan.ui.integrations.startMemory
import app.pokeplan.ui.integrations.canStart
import app.pokeplan.ui.integrations.LinkedRecordsSection
import app.pokeplan.integrations.RecordRef
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import app.pokeplan.ui.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.pokeplan.app.Tutorials
import app.pokeplan.plan.LinkKind
import app.pokeplan.plan.TaskState
import app.pokeplan.base.Asset
import app.pokeplan.base.Chore
import app.pokeplan.base.ChoreState
import app.pokeplan.base.ChoreView
import app.pokeplan.base.DueState
import app.pokeplan.base.EntryStatus
import app.pokeplan.base.HitKind
import app.pokeplan.base.BaseArea
import app.pokeplan.base.BaseKinds
import app.pokeplan.base.BaseRules
import app.pokeplan.base.MaintenanceRecord
import app.pokeplan.base.MaintenanceSchedule
import app.pokeplan.base.Overview
import app.pokeplan.base.Quantity
import app.pokeplan.base.RecordStatus
import app.pokeplan.base.Recurrence
import app.pokeplan.base.RepeatKind
import app.pokeplan.base.RestockLine
import app.pokeplan.base.SchedulePolicy
import app.pokeplan.base.Supply
import app.pokeplan.base.Warranty
import app.pokeplan.base.WarrantyState
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import app.pokeplan.ui.theme.TickButton
import app.pokeplan.ui.theme.PillFlow
import app.pokeplan.ui.theme.Accordion
import app.pokeplan.ui.theme.ModuleAccent
import app.pokeplan.ui.theme.Notice
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.DigitsField
import app.pokeplan.ui.theme.DecimalField
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelIconButton
import app.pokeplan.ui.theme.PixelShape
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.SectionLabel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.pageFrame
import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.theme.ToggleRow
import app.pokeplan.ui.theme.focusRing
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import app.pokeplan.ui.pokemon.BasePartyPanel
import app.pokeplan.ui.pokemon.label
import app.pokeplan.ui.screens.Actions
import app.pokeplan.ui.screens.Confirm
import app.pokeplan.ui.screens.DateField
import app.pokeplan.ui.screens.FormBox
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormSetting
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.ArchivedRecords
import app.pokeplan.ui.screens.PixelChoice
import app.pokeplan.ui.screens.FirstRecordEgg
import app.pokeplan.ui.screens.MenuEntry
import app.pokeplan.ui.screens.MenuGrid
import app.pokeplan.ui.screens.ModuleMenuKey
import app.pokeplan.ui.screens.Module
import app.pokeplan.ui.screens.ModuleLeadStage
import app.pokeplan.ui.screens.ModuleTabs
import app.pokeplan.ui.screens.PixelDropdown
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.pullReveal
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.screens.ScreenSwitch
import app.pokeplan.ui.screens.SectionScaffold
import app.pokeplan.ui.screens.SectionGroup
import app.pokeplan.ui.screens.ChoiceChip
import app.pokeplan.ui.screens.SearchFieldRow
import app.pokeplan.ui.screens.dayNames
import app.pokeplan.ui.screens.label
import app.pokeplan.ui.screens.short
import app.pokeplan.app.plan.linkChore
import app.pokeplan.app.plan.unlinkTask
import app.pokeplan.app.encounters
import app.pokeplan.app.moduleEvent
import app.pokeplan.app.rockDays

enum class BaseSection(val label: String, val icon: String) {
    CHORES("Chores", "cracked-pot"), STOCK("Stock", "seal-bag"), SHOPPING("Shopping", "amulet-coin"), BELONGINGS("Things", "explorer-kit"),
    RECIPES("Recipes", "oaks-letter"), HISTORY("Done before", "journal"), HOUSE("House", "star-piece"), SETTINGS("Settings", "storage-key"),
}

internal val accent: androidx.compose.ui.graphics.Color @Composable get() = ModuleAccent.BASE.accent

internal val wordKeys = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
internal val sentenceKeys = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExampleChips(examples: List<String>, onPick: (String) -> Unit) {
    var all by remember { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        examples.take(if (all) examples.size else 3).forEach { e -> ChoiceChip(e, false, { onPick(e) }, key = accent) }
        if (!all && examples.size > 3) PixelButton("More ideas", { all = true }, color = Pixel.InkSoft, compact = true)
    }
}

internal fun AppModel.warned(text: String): String = text.also { refused(it) }

internal fun tickChore(model: AppModel, v: ChoreView) {
    val entry = model.base.complete(v.chore.id).record ?: return
    model.done("Done: ${v.chore.title}") { model.base.undo(entry.id) }
}

internal fun tickMaintenance(model: AppModel, s: MaintenanceSchedule, notes: String = "", cost: String = "") {
    val before = model.baseData
    if (model.base.completeMaintenance(s.id, notes, cost).record == null) return
    model.done("Done: ${s.title}", model.base.undoTo(before))
}

private class Jump(val section: BaseSection, val id: String? = null, val add: Boolean = false)

private var pendingJump: Jump? = null

private fun go(model: AppModel, section: BaseSection, id: String? = null, add: Boolean = false) {
    pendingJump = Jump(section, id, add)
    model.baseSection = section
}

/** A web address shared to Recipe (PokéLife): Belongings opens on its Recipes tab, which fetches the link once (`MODULES/BASE.md` 4.4B). */
fun openRecipeImport(model: AppModel, link: String) {
    model.recipeLink = link
    go(model, BaseSection.RECIPES)
}

/** Opens one chore's options on the next draw (links and the agenda; REP-122). */
internal fun openChore(model: AppModel, id: String) = go(model, BaseSection.CHORES, id)

private fun takeJump(section: BaseSection): Jump? = pendingJump?.takeIf { it.section == section }?.also { pendingJump = null }

internal fun baseSubtitle(model: AppModel): String {
    val n = BaseRules.overview(model.baseData, model.store.today, app.pokeplan.ui.AppFormats.weekStart).chores.size
    return if (n > 0) "$n to do today" else "chores, belongings, upkeep"
}

@Composable
internal fun BaseScreen(model: AppModel, openPokemon: (String) -> Unit = {}) {
    ScreenSwitch(model.baseSection, depth = { if (it == null) 0 else 1 }) { section -> BasePage(model, section, openPokemon) }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun BasePage(model: AppModel, section: BaseSection?, openPokemon: (String) -> Unit) {
    if (section == null) {
        val toModules = { model.module = null }
        BackHandler(enabled = true, onBack = toModules)
        BaseMenu(model, toModules, openPokemon)
        return
    }
    val scroll = rememberScrollState()
    val jump = remember(section) { takeJump(section) }
    val shopping = remember(section) { ShoppingState() }
    val recipes = remember(section) { RecipesState(if (section == BaseSection.RECIPES) model.recipeLink else null) }
    var open by rememberSaveable(section) { mutableStateOf(jump?.id) }
    val chore = open?.takeIf { section == BaseSection.CHORES }?.let { id -> BaseRules.views(model.baseData, model.store.today, app.pokeplan.ui.AppFormats.weekStart).firstOrNull { it.chore.id == id } }
    val supply = open?.takeIf { section == BaseSection.STOCK }?.let { id -> model.baseData.supplies.firstOrNull { it.id == id && !it.archived } }
    val item = open?.takeIf { section == BaseSection.BELONGINGS }?.let { id -> model.baseData.assets.firstOrNull { it.id == id && !it.archived } }
    val recipe = open?.takeIf { section == BaseSection.RECIPES }?.let { id -> model.baseData.recipes.firstOrNull { it.id == id } }
    // Which add form the foot has opened.
    var adding by rememberSaveable(section) { mutableStateOf<String?>(if (jump?.add == true) "chore" else null) }
    LaunchedEffect(jump) {
        jump?.id?.let { open = it; adding = null }
        if (jump?.add == true) adding = "chore"
    }
    val foot: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = if (chore != null) ({ ChoreFoot(model, chore) })
    else if (item != null) ({ ItemFoot({ adding = "care" }, { adding = "upkeep" }) })
    else if (supply != null) null
    else if (recipes.guideOverlayId != null || recipes.draft != null) null
    else if (recipe != null) { if (recipes.cooking || recipes.picking || recipes.panel != Panel.LIST) null else ({ RecipeFoot(recipes, recipe) }) }
    else if (recipes.panel == Panel.LIST && recipes.openRef?.kind == app.pokeplan.base.LibraryHitKind.FRAMEWORK && !recipes.addingFramework && recipes.editingFrameworkId == null) ({ ReviewFoot(recipes) })
    else when (section) {
        BaseSection.CHORES -> ({
            PixelButton("Add upkeep", { adding = "upkeep" }, Modifier.weight(1f), Pixel.InkSoft)
            PixelButton("Add chore", { adding = "chore" }, Modifier.weight(1f), accent, main = true)
        })
        BaseSection.STOCK -> ({ PixelButton("Add item", { adding = "supply" }, Modifier.weight(1f), accent, main = true) })
        BaseSection.BELONGINGS -> ({ PixelButton("Add item", { adding = "item" }, Modifier.weight(1f), accent, main = true) })
        BaseSection.SHOPPING -> ({ ShoppingFoot(model, shopping) })
        BaseSection.RECIPES -> if (recipes.panel != Panel.LIST || recipes.section != RecipesSection.MY || recipes.openRef != null || recipes.guideOverlayId != null || recipes.addingComponent || recipes.editingComponentId != null || recipes.addingFramework || recipes.editingFrameworkId != null || recipes.addingSubstitution || recipes.editingSubstitutionId != null) null else ({
            PixelButton("From a link", recipes::openImport, Modifier.weight(1f), Pixel.InkSoft)
            PixelButton("Browse", recipes::openBrowser, Modifier.weight(1f), Pixel.InkSoft)
            PixelButton("Add recipe", { recipes.panel = Panel.NEW }, Modifier.weight(1f), accent, main = true)
        })
        else -> null
    }
    if (section == BaseSection.RECIPES && recipes.panel == Panel.BROWSE) {
        val close = { recipes.panel = Panel.LIST }
        SectionScaffold(
            "Browse", null, onBack = close, icon = section.icon, color = Module.BASE.look.header, scroll = false,
            foot = { BrowserFoot(recipes.browser, close, recipes::saveFromBrowser) },
        ) { RecipeBrowser(recipes.browser) }
        return
    }
    // The open form takes the page, so it is in view however long the list is.
    SectionScaffold(
        chore?.chore?.title ?: supply?.name ?: item?.name ?: recipe?.name ?: section.label, null,
        onBack = {
            when {
                adding != null -> adding = null
                recipes.guideOverlayId != null -> recipes.guideOverlayId = null
                recipes.addingComponent -> recipes.addingComponent = false
                recipes.addingFramework -> recipes.addingFramework = false
                recipes.editingFrameworkId != null -> recipes.editingFrameworkId = null
                recipes.editingComponentId != null -> recipes.editingComponentId = null
                recipes.addingSubstitution -> recipes.addingSubstitution = false
                recipes.editingSubstitutionId != null -> recipes.editingSubstitutionId = null
                recipes.openRef != null -> recipes.openRef = null
                recipes.cooking -> recipes.cooking = false
                chore != null || supply != null || item != null || recipe != null -> { open = null; recipes.picking = false }
                else -> model.baseSection = null
            }
        },
        icon = section.icon, color = Module.BASE.look.header, trailing = { BaseMenuKey(model) }, scrollState = scroll, foot = if (adding == null) foot else null,
    ) {
        val close = { adding = null }
        if (adding != null) {
            FormBox {
                when (adding) {
                    "chore" -> ChoreForm(model, chore?.chore, onDone = close, onCancel = close)
                    "upkeep" -> ScheduleForm(model, null, onDone = close, onCancel = close, presetAssetId = item?.id)
                    "care" -> LogWorkForm(model, item?.id, close)
                    "supply" -> SupplyForm(model, supply, onDone = close, onCancel = close)
                    else -> AssetForm(model, item, onDone = close, onCancel = close)
                }
            }
        } else if (chore != null) ChorePage(model, chore, onEdit = { adding = "chore" }) { open = null }
        else if (supply != null) SupplyPage(model, supply, onEdit = { adding = "supply" }) { open = null }
        else if (item != null) ItemPage(model, item, onEdit = { adding = "item" }) { open = null }
        else if (recipe != null && recipes.panel == Panel.LIST) RecipesPage(model, recipes, open) { open = it }
        else {
            BasePageScene(model, section, openPokemon)
            when (section) {
                BaseSection.CHORES -> ChoresPage(model, open) { open = it }
                BaseSection.STOCK -> StockPage(model) { open = it }
                BaseSection.SHOPPING -> ShoppingPage(model, shopping)
                BaseSection.BELONGINGS -> SectionGroup { ItemsPage(model) { open = it } }
                BaseSection.RECIPES -> RecipesPage(model, recipes, open) { open = it }
                BaseSection.HISTORY -> DoneBeforePage(model)
                BaseSection.HOUSE -> { HouseView(model); BerryPlotsView(model); BasePartyPanel(model, openPokemon) }
                BaseSection.SETTINGS -> app.pokeplan.ui.screens.SettingsFrame(model, app.pokeplan.ui.screens.Module.BASE) { BaseSettingsView(model) }
            }
        }
    }
    LaunchedEffect(adding, open, recipes.openRef, recipes.draft, recipes.guideOverlayId, recipes.addingComponent, recipes.editingComponentId, recipes.addingFramework, recipes.editingFrameworkId) { scroll.scrollTo(0) }
}

@Composable
private fun BasePageScene(model: AppModel, section: BaseSection, openPokemon: (String) -> Unit) {
    val scene = when (section) {
        BaseSection.CHORES -> "base-chores"
        BaseSection.STOCK -> "base-stock"
        BaseSection.SHOPPING -> "base-shopping"
        BaseSection.RECIPES -> "base-recipes"
        else -> return
    }
    app.pokeplan.ui.screens.ModuleLeadStage(
        model, Module.BASE, model.data.player.baseLead, model.store.moduleEvent(app.pokeplan.app.GameStore.BASE_LOG_PREFIX),
        scene = scene, height = app.pokeplan.ui.theme.Sizes.PageScene, openPokemon = openPokemon,
    )
    when (section) {
        BaseSection.STOCK -> app.pokeplan.ui.world.ShopVoice(115, "Kangaskhan", "This is Kangaskhan Storage. What you keep here never goes missing.")
        BaseSection.SHOPPING -> app.pokeplan.ui.world.ShopVoice(app.pokeplan.ui.world.Keepers.KECLEON, "Kecleon", "Hello~! Welcome to the Kecleon Shop~!")
        else -> Unit
    }
}

@Composable
private fun BaseMenuKey(model: AppModel) {
    val sections = listOf(BaseSection.CHORES, BaseSection.STOCK, BaseSection.BELONGINGS, BaseSection.RECIPES, BaseSection.SETTINGS)
        .map { MenuEntry(it.name, it.icon, it.label, tint = if (it == BaseSection.SETTINGS) Pixel.InkSoft else ModuleAccent.BASE.accent) }
    // A page reached from another sits in that page's place; the room belongs to Today.
    val current = when (val s = model.baseSection) {
        BaseSection.SHOPPING -> BaseSection.STOCK
        BaseSection.HISTORY -> BaseSection.CHORES
        BaseSection.HOUSE -> null
        else -> s
    }
    ModuleMenuKey(model, Module.BASE, sections, current?.name) { key -> model.baseSection = key?.let(BaseSection::valueOf) }
}

@Composable
private fun BaseMenu(model: AppModel, onBack: () -> Unit, openPokemon: (String) -> Unit) {
    val data = model.baseData
    val today = model.store.today
    val overview = BaseRules.overview(data, today, app.pokeplan.ui.AppFormats.weekStart)
    val scroll = rememberScrollState()
    var query by remember { mutableStateOf("") }
    val reveal = app.pokeplan.ui.screens.rememberPullReveal(scroll, keepOpen = { query.isNotBlank() }, onClose = { query = "" })
    val hasRecords = data.chores.isNotEmpty() || data.supplies.isNotEmpty() || data.assets.isNotEmpty() || data.recipes.isNotEmpty() || data.schedules.isNotEmpty()
    val fresh = !hasRecords && BaseRules.restockList(data).isEmpty()
    app.pokeplan.ui.screens.ModuleHome(Module.BASE, onBack, { BaseMenuKey(model) }, Modifier.pullReveal(reveal).verticalScroll(scroll).pageFrame(), gap = 0.dp) {
            if (hasRecords) app.pokeplan.ui.screens.PullRevealSlot(reveal, model.stillMotion()) { BaseSearch(model, query, { query = it }, reveal::close) }
            app.pokeplan.ui.screens.TodayStack(
                scene = {
                    HouseOutside(model, openPokemon) { go(model, BaseSection.HOUSE) }
                    FirstRecordEgg(model, Tutorials.BASE_TIDY, data.chores.size + data.supplies.size + data.assets.size)
                },
                today = { BaseOverview(model, overview, fresh) },
                actions = {
                    Actions {
                        if (!fresh) PixelButton("Shopping", { go(model, BaseSection.SHOPPING) }, Modifier.weight(1f), Pixel.InkSoft)
                        PixelButton("Add chore", { go(model, BaseSection.CHORES, add = true) }, Modifier.weight(1f), accent, main = true)
                    }
                },
                lines = {
                    if (!fresh) {
                        HouseLine(model) { go(model, BaseSection.HOUSE) }
                        app.pokeplan.ui.screens.QuickFillEntry(model, Module.BASE, line = true)
                        app.pokeplan.ui.pokemon.MethodPanel(model, app.pokeplan.core.life.LifeModule.BASE, line = true, found = false)
                        Rewards(model)
                    }
                },
                party = { BasePartyPanel(model, openPokemon) },
                found = {
                    app.pokeplan.ui.pokemon.MethodPanel(model, app.pokeplan.core.life.LifeModule.BASE, found = true)
                    RockFind(model)
                },
            )
    }
}

private const val TODAY_ROWS = 3

/** Today: what is due with a tick, what runs low, warranties ending, the berry plots as one line, and the two keys. */
@Composable
private fun BaseOverview(model: AppModel, o: Overview, fresh: Boolean) {
    val data = model.baseData
    val today = model.store.today
    val attention = o.chores.isNotEmpty() || o.maintenance.isNotEmpty() || o.warranties.isNotEmpty() || o.low.isNotEmpty()
    val empty = data.chores.isEmpty() && data.supplies.isEmpty() && data.assets.isEmpty()
    app.pokeplan.ui.screens.TodayBox {
        if (!attention) Text(if (fresh) "Add a chore to keep your home in order." else if (empty) "No chores yet" else "Nothing needs attention", style = MaterialTheme.typography.bodyLarge)
        val chores = o.chores.take(TODAY_ROWS)
        val upkeep = o.maintenance.take(TODAY_ROWS - chores.size)
        val warranties = o.warranties.take(TODAY_ROWS - chores.size - upkeep.size)
        chores.forEach { v ->
            RecordRow(
                v.chore.title, listOfNotNull(if (v.state == ChoreState.OVERDUE) "Due since ${v.dueDay?.short()}" else null, areaName(data, v.chore.areaId), repeatText(v.chore.recurrence).takeIf { it.isNotEmpty() }).joinToString(", "),
                lead = { TickButton("Mark ${v.chore.title} done", { tickChore(model, v) }) },
                onClick = { go(model, BaseSection.CHORES, v.chore.id) }, onClickLabel = "Open chores",
            )
        }
        upkeep.forEach { v ->
            RecordRow(
                v.schedule.title, listOfNotNull(if (v.state == DueState.OVERDUE) "Due since ${v.schedule.nextDue.short()}" else scheduleLine(data, v), data.assets.firstOrNull { it.id == v.schedule.assetId }?.name?.takeIf { v.state == DueState.OVERDUE }).joinToString(", "),
                lead = { TickButton("Mark ${v.schedule.title} done", { tickMaintenance(model, v.schedule) }) },
                onClick = { go(model, BaseSection.CHORES, v.schedule.id) }, onClickLabel = "Open upkeep",
            )
        }
        warranties.forEach { w ->
            val asset = data.assets.firstOrNull { it.id == w.assetId }
            RecordRow(
                asset?.name ?: "Warranty", listOfNotNull("Warranty ends ${w.expiryDay?.short()}", w.provider.takeIf { it.isNotBlank() }).joinToString(", "),
                onClick = { go(model, BaseSection.BELONGINGS, w.assetId) }, onClickLabel = "Open belongings",
            )
        }
        val more = o.chores.size + o.maintenance.size + o.warranties.size - chores.size - upkeep.size - warranties.size
        val onlyWarranties = chores.size == o.chores.size && upkeep.size == o.maintenance.size
        if (more > 0) app.pokeplan.ui.link.LinkLine("$more more") { go(model, if (onlyWarranties) BaseSection.BELONGINGS else BaseSection.CHORES) }
        if (o.low.isNotEmpty()) app.pokeplan.ui.link.LinkLine("${o.low.size} running low") { go(model, BaseSection.STOCK) }
        BerryLine(model, onlyRipe = fresh)
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.BaseSearch(model: AppModel, query: String, onQuery: (String) -> Unit, onDone: () -> Unit) {
    val hits = model.base.search(query).take(8)
    SearchFieldRow(query, onQuery, onDone, "Search the household", 40)
    if (query.isNotBlank() && hits.isEmpty()) Text("Nothing matches.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    hits.forEach { h ->
        RecordRow(h.title, listOf(h.kind.label, h.detail.takeIf { it.isNotBlank() }).filterNotNull().joinToString(", "), onClick = { openHit(model, h.kind, h.id); onDone() }, onClickLabel = "Open")
    }
}

private fun openHit(model: AppModel, kind: HitKind, id: String) {
    val data = model.baseData
    when (kind) {
        HitKind.CHORE, HitKind.MAINTENANCE -> go(model, BaseSection.CHORES, id)
        HitKind.SUPPLY -> go(model, BaseSection.STOCK, id)
        HitKind.ASSET -> go(model, BaseSection.BELONGINGS, id)
        HitKind.WARRANTY -> go(model, BaseSection.BELONGINGS, data.warranties.firstOrNull { it.id == id }?.assetId)
        HitKind.RECIPE -> go(model, BaseSection.RECIPES, id)
    }
}

internal fun repeatText(r: Recurrence): String {
    if (r.kind == RepeatKind.ONCE) return ""
    val base = if (r.every <= 1) r.kind.label else "Every ${r.every} ${r.kind.unit}s"
    return if (r.kind == RepeatKind.WEEKLY && r.weekdays.isNotEmpty()) "$base on ${r.weekdays.sorted().joinToString(", ") { dayNames[it - 1] }}" else base
}

internal fun areaName(data: app.pokeplan.base.BaseData, id: String?): String? = id?.let { a -> data.areas.firstOrNull { it.id == a }?.name }

private fun quantityText(s: Supply): String {
    val unit = if (s.quantityMilli == 1000L && s.unit.length > 3 && s.unit.endsWith("s")) s.unit.dropLast(1) else s.unit
    return Quantity.format(s.quantityMilli) + if (s.quantityMilli != null && unit.isNotEmpty()) " $unit" else ""
}

private fun scheduleLine(data: app.pokeplan.base.BaseData, v: app.pokeplan.base.ScheduleView): String {
    val s = v.schedule
    val when_ = if (v.state == DueState.PAUSED) "Paused, ${s.nextDue.short()}" else if (v.state == DueState.DUE) "Due today" else "${v.state.label}, ${s.nextDue.short()}"
    return listOfNotNull(when_, data.assets.firstOrNull { it.id == s.assetId }?.name, repeatText(s.recurrence).takeIf { it.isNotEmpty() }).joinToString(", ")
}

@Composable
private fun FormActions(adding: Boolean, addLabel: String, enabled: Boolean, onSave: () -> Unit) {
    FormSave(if (adding) addLabel else "Save", onSave, accent, enabled = enabled)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RepeatEditor(r: Recurrence, onChange: (Recurrence) -> Unit) {
    var every by remember { mutableStateOf(r.every.toString()) }
    LaunchedEffect(r.every) { if ((every.toIntOrNull() ?: 1) != r.every) every = r.every.toString() }
    PixelChoice(
        RepeatKind.entries.toList(), r.kind, { it?.label ?: "" }, { k -> if (k != null) onChange(r.copy(kind = k, weekdays = if (k == RepeatKind.WEEKLY) r.weekdays else emptyList())) },
        label = "Repeat", key = accent,
    )
    if (r.kind != RepeatKind.ONCE) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            Text("Every", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            DigitsField(every, { t -> every = t; onChange(r.copy(every = (every.toIntOrNull() ?: 1).coerceIn(1, BaseRules.EVERY_MAX))) }, 2, Modifier.width(88.dp))
            Text(r.kind.unit + if (r.every == 1) "" else "s", style = MaterialTheme.typography.bodyLarge)
        }
        if (r.kind == RepeatKind.WEEKLY) FormLabel("On")
        if (r.kind == RepeatKind.WEEKLY) FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            (1..7).forEach { d -> ChoiceChip(dayNames[d - 1], d in r.weekdays, { onChange(r.copy(weekdays = if (d in r.weekdays) r.weekdays - d else (r.weekdays + d).sorted())) }, key = accent) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AreaChips(areas: List<BaseArea>, selected: String?, onPick: (String?) -> Unit) {
    val shown = areas.filter { !it.archived || it.id == selected }
    if (shown.isEmpty()) return
    PixelDropdown(listOf<String?>(null) + shown.map { it.id }, selected, { id -> shown.firstOrNull { it.id == id }?.name ?: "None" }, onPick, Modifier.fillMaxWidth(), key = accent, label = "Area")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssetChips(assets: List<Asset>, selected: String?, onPick: (String?) -> Unit) {
    val shown = assets.filter { !it.archived || it.id == selected }
    if (shown.isEmpty()) return
    PixelDropdown(listOf<String?>(null) + shown.map { it.id }, selected, { id -> shown.firstOrNull { it.id == id }?.name ?: "None" }, onPick, Modifier.fillMaxWidth(), key = accent, label = "Item")
}

@Composable
internal fun ChoreOptions(model: AppModel, v: ChoreView, today: LocalDate, page: Boolean = false, onDone: () -> Unit) {
    val home = model.base
    var editing by remember(v.chore.id) { mutableStateOf(false) }
    val id = v.chore.id
    val waiting = v.state != ChoreState.DONE && v.state != ChoreState.SKIPPED && v.state != ChoreState.PAUSED
    if (editing) { ChoreForm(model, v.chore, onDone = { editing = false; onDone() }, onCancel = { editing = false }); return }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.padding(bottom = Spacing.S)) {
        if (v.chore.instructions.isNotBlank()) Text(v.chore.instructions, style = MaterialTheme.typography.bodyLarge)
        LinkedRecordsSection(model, RecordRef(RecordRef.CHORE, id), listOf(RecordRef.MEMORY, RecordRef.EVENT, RecordRef.JOURNAL, RecordRef.BILL))
        // A memory started from this chore: its title and today (REP-121).
        if (canStart(model, app.pokeplan.ui.screens.Module.LINK)) PixelButton(
            "Remember this", { startMemory(model, RecordRef(RecordRef.CHORE, id), choreMemoryPreset(v.chore.title, (v.occurrence ?: v.dueDay)?.takeIf { it <= today } ?: today)) },
            Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true,
        )
        var more by remember(id) { mutableStateOf(false) }
        Actions {
            if (waiting && !page) PixelButton("Skip", { home.skip(id); onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Edit", { editing = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            if (v.state == ChoreState.PAUSED) PixelButton("Resume", { home.setChoreStatus(id, RecordStatus.ACTIVE); onDone() }, Modifier.weight(1f), accent, compact = true)
        }
        FormDisclosure("More", more, { more = !more }) { Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        if (waiting && v.chore.recurrence.kind != RepeatKind.DAILY) {
            FormLabel("Put off")
            Actions {
                listOf(1 to "Tomorrow", 3 to "In 3 days", 7 to "Next week").forEach { (d, l) ->
                    PixelButton(l, { home.defer(id, today.plus(d, DateTimeUnit.DAY)); onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                }
            }
        }
        if (v.state != ChoreState.PAUSED) Actions {
            PixelButton("Pause", { home.setChoreStatus(id, RecordStatus.PAUSED); onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        val linked = model.data.tasks.any { it.link?.kind == LinkKind.HOME_CHORE && it.link?.ref == id && it.state != TaskState.DELETED }
        if (linked || (waiting && v.chore.status == RecordStatus.ACTIVE)) Actions {
            if (linked) PixelButton("Remove from Plan", { model.store.data.tasks.firstOrNull { it.link?.ref == id && it.state != TaskState.DELETED }?.let { t -> model.store.unlinkTask(t.id); model.offerUndo("Removed from Plan: ${v.chore.title}") { model.store.linkChore(id) } } }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            else PixelButton("Show in Plan", { model.store.linkChore(id) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        if (v.chore.status == RecordStatus.ACTIVE) Actions {
            PixelButton(if (v.chore.remind) "Reminder on" else "Remind me", { home.setChoreRemind(id, !v.chore.remind) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        Actions {
            PixelButton("Archive", { val before = model.baseData; home.setChoreStatus(id, RecordStatus.ARCHIVED); model.offerUndo("Archived", home.undoTo(before)); onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Delete", { deleteWithUndo(model, v.chore); onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        } }
    }
}

@Composable
internal fun ChoreForm(model: AppModel, initial: Chore?, onDone: () -> Unit, onCancel: (() -> Unit)? = null) {
    val draft = model.formDraft("base:chore:${initial?.id}")
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    onCancel?.let { app.pokeplan.ui.screens.UpTo(it) }
    val home = model.base
    val data = model.baseData
    val today = model.store.today
    val adding = initial == null
    var title by draft.saved("title") { mutableStateOf(initial?.title.orEmpty()) }
    var repeat by draft.kept("repeat") { mutableStateOf(initial?.recurrence ?: Recurrence()) }
    var first by draft.kept("first") { mutableStateOf(initial?.firstDue) }
    var fromDone by draft.kept("fromDone") { mutableStateOf(initial?.fromDone == true) }
    var areaId by draft.kept("areaId") { mutableStateOf(initial?.areaId) }
    var category by draft.saved("category") { mutableStateOf(initial?.category.orEmpty()) }
    var minutes by draft.saved("minutes") { mutableStateOf(initial?.minutes?.toString().orEmpty()) }
    var instructions by draft.saved("instructions") { mutableStateOf(initial?.instructions.orEmpty()) }
    var more by draft.saved("more") { mutableStateOf(!adding) }
    var message by remember { mutableStateOf<String?>(null) }
    var editing by draft.kept("editing") { mutableStateOf<String?>(null) }
    fun save() {
        val mins = if (minutes.isBlank()) null else minutes.toIntOrNull()
        if (minutes.isNotBlank() && mins == null) { message = model.warned("Minutes is a whole number."); return }
        val out = if (initial == null) home.addChore(title, repeat, first, instructions, areaId, category, mins, fromDone)
        else home.updateChore(initial.copy(title = title, fromDone = fromDone, recurrence = repeat, firstDue = first, areaId = areaId, category = category, minutes = mins, instructions = instructions))
        if (out.record == null) { message = model.warned(out.refused ?: "Could not save. Try again."); return }
        message = null
        if (adding) { title = ""; repeat = Recurrence(); first = null; fromDone = false; areaId = null; category = ""; minutes = ""; instructions = ""; more = false }
        model.saved()
        onDone()
    }
    FormStack {
        FormGroup {
            PixelField(title, { title = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Chore", placeholder = if (adding) "Add a chore" else null, singleLine = true, large = true, keyboardOptions = wordKeys)
            if (adding && data.chores.isEmpty() && title.isEmpty()) ExampleChips(listOf("Wipe the kitchen counter", "Take out the trash", "Water the plants")) { title = it }
        }
        FormDisclosure("Additional details", more, { more = !more }) {
            GroupBox {
                FormSetting("Repeat", repeatText(repeat).ifEmpty { "Does not repeat" }, editing, { editing = it }) {
                    RepeatEditor(repeat) { repeat = it }
                    if (repeat.kind != RepeatKind.ONCE && repeat.weekdays.isEmpty()) ToggleRow("Count from when done", fromDone) { fromDone = it }
                }
                FormSetting(if (repeat.kind == RepeatKind.ONCE) "Date" else "First date", first?.let { app.pokeplan.ui.AppFormats.date(it) }.orEmpty(), editing, { editing = it }) {
                    DateField(if (repeat.kind == RepeatKind.ONCE) "Date, optional" else "First date", first, { first = it }, today, accent, optional = repeat.kind == RepeatKind.ONCE)
                }
                if (data.areas.any { !it.archived || it.id == areaId }) FormSetting("Area", data.areas.firstOrNull { it.id == areaId }?.name ?: "None", editing, { editing = it }) {
                    AreaChips(data.areas, areaId) { areaId = it; editing = null }
                }
                FormSetting("Category", category, editing, { editing = it }) {
                    PixelField(category, { category = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Category, optional", singleLine = true, keyboardOptions = sentenceKeys)
                }
                FormSetting("Minutes", minutes, editing, { editing = it }) {
                    DigitsField(minutes, { minutes = it }, 4, Modifier.fillMaxWidth(), label = "Minutes, optional")
                }
                FormSetting("Instructions", instructions, editing, { editing = it }) {
                    PixelField(instructions, { instructions = it.take(BaseRules.TEXT_MAX) }, Modifier.fillMaxWidth(), label = "Instructions, optional", minLines = 2, keyboardOptions = sentenceKeys)
                }
            }
        }
        FormActions(adding, "Add chore", title.isNotBlank(), ::save)
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

@Composable
private fun RecipesPage(model: AppModel, state: RecipesState, openId: String?, onOpen: (String?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) { RecipesTab(model, state, openId, onOpen) }
}

/** Which way an adjust form changes the quantity. */
private enum class StockChange(val label: String) { SET("Set"), ADD("Add"), REMOVE("Remove") }

@Composable
internal fun SupplyOptions(model: AppModel, s: Supply, onShopping: () -> Unit, page: Boolean = false, onDone: () -> Unit) {
    val home = model.base
    val data = model.baseData
    var editing by remember(s.id) { mutableStateOf(false) }
    var adjusting by remember(s.id) { mutableStateOf(false) }
    if (editing) { SupplyForm(model, s, onDone = { editing = false; onDone() }, onCancel = { editing = false }); return }
    if (adjusting) { AdjustStockForm(model, s) { adjusting = false }; return }
    val history = home.recentAdjustments(s.id)
    val detail = listOfNotNull(s.category.takeIf { it.isNotBlank() }, areaName(data, s.areaId), s.lowMilli?.let { "Low at ${Quantity.format(it)}" }).joinToString(", ")
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.padding(bottom = Spacing.S)) {
        if (page) PixelButton("Adjust stock", { adjusting = true }, Modifier.fillMaxWidth(), accent, compact = true)
        else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(quantityText(s), style = MaterialTheme.typography.titleMedium)
                if (BaseRules.isLow(s)) Text("Low", style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning)
                else if (detail.isNotBlank()) Text(detail, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            PixelButton("Adjust stock", { adjusting = true }, color = accent, compact = true)
        }
        if (s.id in BaseRules.restockList(data).mapNotNull { it.supply?.id }) PixelButton("Open the shopping list", onShopping, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        PixelButton(
            "Add to Plan", { if (model.store.addBuyTask(s.name) != null) model.saved("Added to Plan: Buy ${s.name}") else model.refused("That is already in Plan.") },
            Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true,
        )
        if (s.id in BaseRules.restockList(data).mapNotNull { it.supply?.id }) Unit
        else PixelButton("Add to shopping list", { val before = model.baseData; if (home.addRestock(s.name, s.id) != null) model.offerUndo("On the shopping list: ${s.name}", home.undoTo(before)) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        if (history.isNotEmpty() && !page) Accordion("History", summary = "${history.size} changes") {
            history.forEachIndexed { i, a ->
                if (i > 0) Rule()
                RecordRow(a.reason.ifBlank { "Changed" }, "${Quantity.format(a.beforeMilli)} to ${Quantity.format(a.afterMilli)}, ${home.dayOf(a.atMillis).short()}")
            }
        }
        if (BaseRules.isLow(s) && !s.lowDismissed) PixelButton("Not now", { home.dismissLow(s.id) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        if (model.baseData.settings.reminders && s.lowMilli != null) Actions {
            PixelButton(if (s.remind) "Low-stock reminder on" else "Tell me when low", { home.setSupplyRemind(s.id, !s.remind) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        Actions {
            PixelButton("Edit", { editing = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Archive", { val before = model.baseData; home.setSupplyArchived(s.id, true); model.offerUndo("Archived: ${s.name}", home.undoTo(before)); onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Delete", { deleteWithUndo(model, s); onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
    }
}

/** Set, add or remove stock with an optional reason; the change is one `StockAdjustment`. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdjustStockForm(model: AppModel, s: Supply, onDone: () -> Unit) {
    val draft = model.formDraft("base:adjust:${s.id}")
    app.pokeplan.ui.screens.UpTo(onDone)
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    val home = model.base
    var change by draft.kept("change") { mutableStateOf(StockChange.SET) }
    var amount by draft.kept("amount") { mutableStateOf("") }
    var reason by draft.kept("reason") { mutableStateOf("") }
    var message by remember(s.id) { mutableStateOf<String?>(null) }
    fun save() {
        if (amount.isBlank()) { message = model.warned("Enter a quantity."); return }
        val milli = Quantity.parse(amount)
        if (milli == null || (milli == 0L && change != StockChange.SET)) { message = model.warned("Check the quantity."); return }
        val before = model.baseData
        val refusal = when (change) {
            StockChange.SET -> home.setQuantity(s.id, milli, reason)
            StockChange.ADD -> home.adjust(s.id, milli, reason)
            StockChange.REMOVE -> home.adjust(s.id, -milli, reason)
        }
        if (refusal != null) { message = model.warned(refusal); return }
        model.haptic()
        model.offerUndo("Stock: ${s.name}", home.undoTo(before))
        onDone()
    }
    val unit = if (s.unit.isNotEmpty()) " (${s.unit})" else ""
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        FormGroup {
            FormLabel("Now ${quantityText(s)}")
            PixelChoice(StockChange.entries.toList(), change, { it?.label ?: "" }, { if (it != null) change = it }, key = accent)
            DecimalField(
                amount, { amount = it }, 12, Modifier.fillMaxWidth(),
                label = when (change) { StockChange.SET -> "New quantity$unit"; StockChange.ADD -> "How much to add$unit"; StockChange.REMOVE -> "How much to remove$unit" },
            )
            FormLabel("Reason, optional")
            PillFlow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                BaseRules.ADJUSTMENT_REASONS.forEach { r -> ChoiceChip(r, reason == r, onClick = { reason = if (reason == r) "" else r }, key = accent) }
            }
        }
        PixelButton(if (change == StockChange.SET) "Set stock" else "Save", ::save, Modifier.fillMaxWidth(), accent, compact = true, main = true)
        if (change == StockChange.SET) PixelButton("Count as unknown", {
            val before = model.baseData
            if (home.setQuantity(s.id, null, reason) == null) {
                model.haptic(); model.offerUndo("Stock: ${s.name}", home.undoTo(before)); onDone()
            }
        }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

/** Durable things: the assets, their warranties, maintenance and history. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemsPage(model: AppModel, onOpen: (String) -> Unit) {
    val home = model.base
    val data = model.baseData
    val today = model.store.today
    var showArchived by remember { mutableStateOf(false) }
    val assets = data.assets.filter { !it.archived }
    val archivedAssets = data.assets.filter { it.archived }
    if (assets.isEmpty()) PixelTitle("No belongings yet")
    else GroupBox {
        assets.forEachIndexed { i, a ->
            if (i > 0) Rule()
            val warranties = data.warranties.filter { it.assetId == a.id }
            val states = warranties.map { BaseRules.warrantyState(it, today) }
            val word = if (WarrantyState.ENDING in states) "Warranty ends soon" else if (WarrantyState.ACTIVE in states || WarrantyState.UNDATED in states) "Covered" else if (states.isNotEmpty()) "Warranty expired" else null
            androidx.compose.runtime.key(a.id) {
                app.pokeplan.ui.screens.SwipeRow({ deleteWithUndo(model, a) }, "Delete belonging", model.stillMotion()) {
                    RecordRow(
                        a.name, listOfNotNull(listOf(a.brand, a.model).filter { it.isNotBlank() }.joinToString(" ").takeIf { it.isNotBlank() }, areaName(data, a.areaId), word).joinToString(", "),
                        warn = WarrantyState.ENDING in states,
                        onClick = { onOpen(a.id) }, onClickLabel = "Open",
                    )
                }
            }
        }
    }
    ArchivedRecords(archivedAssets, showArchived, { showArchived = !showArchived }, { it.name }, accent, { home.setAssetArchived(it.id, false) }, model.stillMotion()) { deleteWithUndo(model, it) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SupplyForm(model: AppModel, initial: Supply?, onDone: () -> Unit, onCancel: (() -> Unit)? = null) {
    val draft = model.formDraft("base:supply:${initial?.id}")
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    onCancel?.let { app.pokeplan.ui.screens.UpTo(it) }
    val home = model.base
    val data = model.baseData
    val adding = initial == null
    var name by draft.saved("name") { mutableStateOf(initial?.name.orEmpty()) }
    var unit by draft.saved("unit") { mutableStateOf(initial?.unit.orEmpty()) }
    var quantity by draft.saved("quantity") { mutableStateOf("") }
    var low by draft.saved("low") { mutableStateOf(initial?.lowMilli?.let { Quantity.format(it) }.orEmpty()) }
    var category by draft.saved("category") { mutableStateOf(initial?.category.orEmpty()) }
    var areaId by draft.kept("areaId") { mutableStateOf(initial?.areaId) }
    var notes by draft.saved("notes") { mutableStateOf(initial?.notes.orEmpty()) }
    var newUnit by draft.saved("newUnit") { mutableStateOf("") }
    var more by draft.saved("more") { mutableStateOf(!adding) }
    var message by remember { mutableStateOf<String?>(null) }
    var editing by draft.kept("editing") { mutableStateOf<String?>(null) }
    fun save() {
        val qty = if (quantity.isBlank()) null else Quantity.parse(quantity)
        val lowMilli = if (low.isBlank()) null else Quantity.parse(low)
        if (quantity.isNotBlank() && qty == null) { message = model.warned("Check the quantity."); return }
        if (low.isNotBlank() && lowMilli == null) { message = model.warned("Check the low mark."); return }
        val out = if (initial == null) home.addSupply(name, unit, qty, lowMilli, category, areaId, notes)
        else home.updateSupply(initial.copy(name = name, unit = unit, lowMilli = lowMilli, category = category, areaId = areaId, notes = notes))
        if (out.record == null) { message = model.warned(out.refused ?: "Could not save. Try again."); return }
        message = null
        if (adding) { name = ""; unit = ""; quantity = ""; low = ""; category = ""; areaId = null; notes = ""; more = false }
        model.saved()
        onDone()
    }
    FormStack {
        FormGroup {
            PixelField(name, { name = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Supply", placeholder = if (adding) "Add a supply" else null, singleLine = true, large = true, keyboardOptions = wordKeys)
            if (adding && data.supplies.isEmpty() && name.isEmpty()) ExampleChips(listOf("Dish soap", "Light bulbs", "Trash bags")) { name = it }
        }
        if (adding) GroupBox {
            FormSetting("Quantity", quantity, editing, { editing = it }, placeholder = "Unknown") {
                DecimalField(quantity, { quantity = it }, 12, Modifier.fillMaxWidth(), label = "Quantity, blank if unknown")
            }
        }
        FormDisclosure("Additional details", more, { more = !more }) {
            GroupBox {
                FormSetting("Unit", unit.ifEmpty { "None" }, editing, { editing = it }) {
                    PixelDropdown(listOf<String?>(null) + (data.settings.units + unit).filter { it.isNotBlank() }.distinct(), unit.ifEmpty { null }, { it ?: "None" }, { unit = it ?: ""; editing = null }, Modifier.fillMaxWidth(), key = accent, label = "Unit")
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                        PixelField(newUnit, { newUnit = it.take(16) }, Modifier.weight(1f), label = "Another unit", singleLine = true)
                        PixelButton("Add unit", { home.addUnit(newUnit); if (newUnit.isNotBlank()) { unit = newUnit.trim(); newUnit = "" } }, color = Pixel.InkSoft, enabled = newUnit.isNotBlank(), compact = true)
                    }
                }
                FormSetting("Low at", low, editing, { editing = it }, placeholder = "None") {
                    DecimalField(low, { low = it }, 12, Modifier.fillMaxWidth(), label = "Low at or under, blank for none")
                }
                if (data.areas.any { !it.archived || it.id == areaId }) FormSetting("Area", data.areas.firstOrNull { it.id == areaId }?.name ?: "None", editing, { editing = it }) {
                    AreaChips(data.areas, areaId) { areaId = it; editing = null }
                }
                FormSetting("Category", category, editing, { editing = it }) {
                    PixelField(category, { category = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Category, optional", singleLine = true, keyboardOptions = sentenceKeys)
                }
                FormSetting("Notes", notes, editing, { editing = it }) {
                    PixelField(notes, { notes = it.take(BaseRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Notes, optional", minLines = 2, keyboardOptions = sentenceKeys)
                }
            }
        }
        FormActions(adding, "Add item", name.isNotBlank(), ::save)
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

/** Upkeep already done, with "Add work done" for work that had no schedule. */
@Composable
internal fun UpkeepHistory(model: AppModel) {
    val home = model.base
    val data = model.baseData
    var logging by rememberSaveable { mutableStateOf(false) }
    val history = BaseRules.maintenanceHistory(data).take(60)
    app.pokeplan.ui.theme.GroupBox("Upkeep") {
        if (logging) LogWorkForm(model) { logging = false }
        else PixelButton("Add work done", { logging = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        if (history.isEmpty()) Text("Nothing here yet", Modifier.padding(top = Spacing.Tight), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        var editingRec by remember { mutableStateOf<String?>(null) }
        var openRec by remember { mutableStateOf<String?>(null) }
        history.forEachIndexed { i, r ->
            if (i > 0) Rule()
            androidx.compose.runtime.key(r.id) {
                app.pokeplan.ui.screens.SwipeRow({ deleteWithUndo(model, r); openRec = null }, "Delete record", model.stillMotion()) {
                    RecordRow(
                        r.title, listOfNotNull(r.day.short(), data.assets.firstOrNull { it.id == r.assetId }?.name, r.notes.takeIf { it.isNotBlank() }, r.cost.takeIf { it.isNotBlank() }).joinToString(", "),
                        onClick = { openRec = if (openRec == r.id) null else r.id; editingRec = null }, onClickLabel = if (openRec == r.id) "Hide options" else "Show options",
                    )
                }
            }
            if (openRec == r.id && editingRec != r.id) RowKeys({ editingRec = r.id }) { deleteWithUndo(model, r); openRec = null }
            if (editingRec == r.id) MaintenanceRecordForm(model, r) { editingRec = null; openRec = null }
        }
    }
}

internal fun deleteWithUndo(model: AppModel, chore: Chore) {
    val before = model.baseData
    model.base.deleteChore(chore.id)
    model.offerUndo("Deleted: ${chore.title}", model.base.undoTo(before))
}

internal fun deleteWithUndo(model: AppModel, supply: Supply) {
    val before = model.baseData
    model.base.deleteSupply(supply.id)
    model.offerUndo("Deleted: ${supply.name}", model.base.undoTo(before))
}

internal fun deleteWithUndo(model: AppModel, asset: Asset) {
    val before = model.baseData
    model.base.deleteAsset(asset.id)
    model.offerUndo("Deleted: ${asset.name}", model.base.undoTo(before))
}

internal fun deleteWithUndo(model: AppModel, schedule: MaintenanceSchedule) {
    val before = model.baseData
    model.base.deleteSchedule(schedule.id)
    model.offerUndo("Deleted: ${schedule.title}", model.base.undoTo(before))
}

internal fun deleteWithUndo(model: AppModel, record: MaintenanceRecord) {
    val before = model.baseData
    model.base.deleteMaintenanceRecord(record.id)
    model.offerUndo("Deleted: record", model.base.undoTo(before))
}

internal fun deleteWithUndo(model: AppModel, warranty: Warranty) {
    val before = model.baseData
    model.base.deleteWarranty(warranty.id)
    model.offerUndo("Deleted: warranty", model.base.undoTo(before))
}

internal fun deleteWithUndo(model: AppModel, area: BaseArea) {
    val before = model.baseData
    model.base.deleteArea(area.id)
    model.offerUndo("Deleted: ${area.name}", model.base.undoTo(before))
}

/** The keys of an opened row: Edit (the one accent key) and Delete (neutral). A null [onDelete] shows Edit alone. */
@Composable
internal fun RowKeys(onEdit: () -> Unit, onDelete: (() -> Unit)?) {
    Actions {
        PixelButton("Edit", onEdit, Modifier.weight(1f), accent, compact = true)
        if (onDelete != null) PixelButton("Delete", onDelete, Modifier.weight(1f), Pixel.InkSoft, compact = true)
    }
}

@Composable
internal fun ScheduleOptions(model: AppModel, s: MaintenanceSchedule, onDone: () -> Unit) {
    val home = model.base
    var editing by remember(s.id) { mutableStateOf(false) }
    var notes by remember(s.id) { mutableStateOf("") }
    var cost by remember(s.id) { mutableStateOf("") }
    if (editing) { ScheduleForm(model, s, onDone = { editing = false; onDone() }, onCancel = { editing = false }); return }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.padding(bottom = Spacing.S)) {
        if (s.instructions.isNotBlank()) Text(s.instructions, style = MaterialTheme.typography.bodyLarge)
        PixelField(notes, { notes = it.take(BaseRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Notes, optional", keyboardOptions = sentenceKeys)
        PixelField(cost, { cost = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Cost, optional", singleLine = true)
        Actions {
            PixelButton("Edit", { editing = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            if (s.status != RecordStatus.PAUSED) PixelButton("Done", { tickMaintenance(model, s, notes, cost); onDone() }, Modifier.weight(1f), accent, compact = true)
        }
        if (model.baseData.settings.reminders && s.status == RecordStatus.ACTIVE) Actions {
            PixelButton(if (s.remind) "Reminder on" else "Remind me", { home.setScheduleRemind(s.id, !s.remind) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        Actions {
            if (s.status == RecordStatus.PAUSED) PixelButton("Resume", { home.setScheduleStatus(s.id, RecordStatus.ACTIVE); onDone() }, Modifier.weight(1f), accent, compact = true)
            else PixelButton("Pause", { home.setScheduleStatus(s.id, RecordStatus.PAUSED); onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Delete", { deleteWithUndo(model, s); onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ScheduleForm(model: AppModel, initial: MaintenanceSchedule?, onDone: () -> Unit, onCancel: (() -> Unit)? = null, presetAssetId: String? = null) {
    val draft = model.formDraft("base:schedule:${initial?.id}:$presetAssetId")
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    onCancel?.let { app.pokeplan.ui.screens.UpTo(it) }
    val home = model.base
    val data = model.baseData
    val today = model.store.today
    val adding = initial == null
    var title by draft.saved("title") { mutableStateOf(initial?.title.orEmpty()) }
    var due by draft.kept("due") { mutableStateOf<LocalDate?>(initial?.nextDue) }
    var repeat by draft.kept("repeat") { mutableStateOf(initial?.recurrence ?: Recurrence()) }
    var policy by draft.kept("policy") { mutableStateOf(initial?.policy ?: SchedulePolicy.FIXED) }
    var assetId by draft.kept("assetId") { mutableStateOf(initial?.assetId ?: presetAssetId) }
    var instructions by draft.saved("instructions") { mutableStateOf(initial?.instructions.orEmpty()) }
    var more by draft.saved("more") { mutableStateOf(!adding) }
    var message by remember { mutableStateOf<String?>(null) }
    var editing by draft.kept("editing") { mutableStateOf<String?>(null) }
    fun save() {
        val out = if (initial == null) home.addSchedule(title, due, repeat, policy, assetId, instructions)
        else home.updateSchedule(initial.copy(title = title, nextDue = due ?: initial.nextDue, recurrence = repeat, policy = policy, assetId = assetId, instructions = instructions))
        if (out.record == null) { message = model.warned(out.refused ?: "Could not save. Try again."); return }
        message = null
        if (adding) { title = ""; due = null; repeat = Recurrence(); policy = SchedulePolicy.FIXED; assetId = null; instructions = ""; more = false }
        model.saved()
        onDone()
    }
    FormStack {
        FormGroup {
            PixelField(title, { title = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Maintenance", placeholder = if (adding) "Add maintenance" else null, singleLine = true, large = true, keyboardOptions = wordKeys)
            if (adding && data.schedules.isEmpty() && title.isEmpty()) ExampleChips(listOf("Change the aircon filter", "Test smoke alarm", "Descale the kettle")) { title = it }
        }
        FormDisclosure("Additional details", more, { more = !more }) {
            GroupBox {
                FormSetting(if (adding) "First due" else "Next due", due?.let { app.pokeplan.ui.AppFormats.date(it) }.orEmpty(), editing, { editing = it }) {
                    DateField(if (adding) "First due, optional" else "Next due", due, { due = it }, today, accent, optional = adding)
                }
                FormSetting("Repeat", repeatText(repeat).ifEmpty { "Does not repeat" }, editing, { editing = it }) {
                    RepeatEditor(repeat) { repeat = it }
                }
                if (repeat.kind != RepeatKind.ONCE) FormSetting("Counts from", policy.label, editing, { editing = it }) {
                    PixelChoice(SchedulePolicy.entries.toList(), policy, { it?.label ?: "" }, { p -> if (p != null) { policy = p; editing = null } }, label = "Next date counts from", key = accent)
                }
                if (data.assets.any { !it.archived || it.id == assetId }) FormSetting("Item", data.assets.firstOrNull { it.id == assetId }?.name ?: "None", editing, { editing = it }) {
                    AssetChips(data.assets, assetId) { assetId = it; editing = null }
                }
                FormSetting("Instructions", instructions, editing, { editing = it }) {
                    PixelField(instructions, { instructions = it.take(BaseRules.TEXT_MAX) }, Modifier.fillMaxWidth(), label = "Instructions, optional", minLines = 2, keyboardOptions = sentenceKeys)
                }
            }
        }
        FormActions(adding, "Add upkeep", title.isNotBlank() && (adding || due != null), ::save)
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

@Composable
internal fun MaintenanceRecordForm(model: AppModel, r: MaintenanceRecord, onDone: () -> Unit) {
    val draft = model.formDraft("base:record:${r.id}")
    app.pokeplan.ui.screens.UpTo(onDone)
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    val today = model.store.today
    var title by draft.kept("title") { mutableStateOf(r.title) }
    var day by draft.kept("day") { mutableStateOf<LocalDate?>(r.day) }
    var assetId by draft.kept("assetId") { mutableStateOf(r.assetId) }
    var notes by draft.kept("notes") { mutableStateOf(r.notes) }
    var cost by draft.kept("cost") { mutableStateOf(r.cost) }
    var message by remember(r.id) { mutableStateOf<String?>(null) }
    var editing by draft.kept("editing") { mutableStateOf<String?>(null) }
    var more by draft.kept("more") { mutableStateOf(r.notes.isNotBlank() || r.cost.isNotBlank()) }
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        FormGroup {
            PixelField(title, { title = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "What was done", singleLine = true, large = true, keyboardOptions = wordKeys)
        }
        GroupBox {
            FormSetting("Day", day?.let { app.pokeplan.ui.AppFormats.date(it) }.orEmpty(), editing, { editing = it }) {
                DateField("Day", day, { day = it }, today, accent, past = true)
            }
            if (model.baseData.assets.any { !it.archived || it.id == assetId }) FormSetting("Item", model.baseData.assets.firstOrNull { it.id == assetId }?.name ?: "None", editing, { editing = it }) {
                AssetChips(model.baseData.assets, assetId) { assetId = it; editing = null }
            }
        }
        FormDisclosure("Additional details", more, { more = !more }) {
            GroupBox {
                FormSetting("Notes", notes, editing, { editing = it }) {
                    PixelField(notes, { notes = it.take(BaseRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Notes, optional", keyboardOptions = sentenceKeys)
                }
                FormSetting("Cost", cost, editing, { editing = it }) {
                    PixelField(cost, { cost = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Cost, optional", singleLine = true)
                }
            }
        }
        FormActions(false, "Save", title.isNotBlank() && day != null) {
            val d = day
            if (d == null) message = model.warned("Choose the day.")
            else {
                val out = model.base.updateMaintenanceRecord(r.copy(title = title, day = d, assetId = assetId, notes = notes, cost = cost))
                if (out.record == null) message = model.warned(out.refused ?: "Could not save. Try again.") else { model.saved(); onDone() }
            }
        }
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

@Composable
internal fun LogWorkForm(model: AppModel, presetAssetId: String? = null, onDone: () -> Unit) {
    val draft = model.formDraft("base:work:$presetAssetId")
    app.pokeplan.ui.screens.UpTo(onDone)
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    val home = model.base
    val data = model.baseData
    val today = model.store.today
    var title by draft.saved("title") { mutableStateOf("") }
    var day by draft.kept("day") { mutableStateOf<LocalDate?>(today) }
    var assetId by draft.kept("assetId") { mutableStateOf(presetAssetId) }
    var notes by draft.saved("notes") { mutableStateOf("") }
    var cost by draft.saved("cost") { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var editing by draft.kept("editing") { mutableStateOf<String?>(null) }
    var more by draft.saved("more") { mutableStateOf(false) }
    FormStack {
        FormGroup {
            PixelField(title, { title = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "What was done", singleLine = true, large = true, keyboardOptions = wordKeys)
        }
        GroupBox {
            FormSetting("Day", day?.let { app.pokeplan.ui.AppFormats.date(it) }.orEmpty(), editing, { editing = it }) {
                DateField("Day", day, { day = it }, today, accent, past = true)
            }
            if (data.assets.any { !it.archived || it.id == assetId }) FormSetting("Item", data.assets.firstOrNull { it.id == assetId }?.name ?: "None", editing, { editing = it }) {
                AssetChips(data.assets, assetId) { assetId = it; editing = null }
            }
        }
        FormDisclosure("Additional details", more, { more = !more }) {
            GroupBox {
                FormSetting("Notes", notes, editing, { editing = it }) {
                    PixelField(notes, { notes = it.take(BaseRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Notes, optional", keyboardOptions = sentenceKeys)
                }
                FormSetting("Cost", cost, editing, { editing = it }) {
                    PixelField(cost, { cost = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Cost, optional", singleLine = true)
                }
            }
        }
        FormSave("Save", {
            val d = day
            if (d == null) message = model.warned("Choose the day.")
            else {
                val out = home.logMaintenance(title, assetId, notes, cost, d)
                if (out.record == null) message = model.warned(out.refused ?: "Could not save. Try again.")
                else { model.saved(); onDone() }
            }
        }, accent, enabled = title.isNotBlank() && day != null)
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

@Composable
internal fun AssetDetail(model: AppModel, a: Asset, page: Boolean = false, onDone: () -> Unit) {
    val home = model.base
    val data = model.baseData
    val today = model.store.today
    var editing by remember(a.id) { mutableStateOf(false) }
    var warranty by remember(a.id) { mutableStateOf<String?>(null) }
    var editingRecord by remember(a.id) { mutableStateOf<String?>(null) }
    var openWarranty by remember(a.id) { mutableStateOf<String?>(null) }
    var openRecord by remember(a.id) { mutableStateOf<String?>(null) }
    var logging by remember(a.id) { mutableStateOf(false) }
    if (editing) { AssetForm(model, a, onDone = { editing = false }, onCancel = { editing = false }); return }
    val warranties = data.warranties.filter { it.assetId == a.id }
    val schedules = BaseRules.schedules(data, today).filter { it.schedule.assetId == a.id }
    val history = BaseRules.maintenanceHistory(data, a.id).take(10)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.padding(bottom = Spacing.S)) {
        listOf(
            "Category" to a.category, "Brand" to a.brand, "Model" to a.model, "Serial" to a.serial, "Bought" to (a.purchaseDay?.short() ?: ""), "Area" to (areaName(data, a.areaId) ?: ""), "Notes" to a.notes,
        ).filter { it.second.isNotBlank() && !page }.forEach { (k, v) -> Text("$k: $v", style = MaterialTheme.typography.bodyLarge) }
        if (warranties.isNotEmpty()) SectionLabel("Warranty")
        warranties.forEach { w ->
            val state = BaseRules.warrantyState(w, today)
            androidx.compose.runtime.key(w.id) {
                app.pokeplan.ui.screens.SwipeRow({ deleteWithUndo(model, w); openWarranty = null }, "Delete warranty", model.stillMotion()) {
                    RecordRow(
                        listOf(w.provider, w.coverage).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "Warranty" },
                        listOfNotNull(state.label, w.expiryDay?.let { "until ${it.short()}" }, w.reference.takeIf { it.isNotBlank() }).joinToString(", "), warn = state == WarrantyState.ENDING,
                        onClick = { openWarranty = if (openWarranty == w.id) null else w.id; warranty = null }, onClickLabel = if (openWarranty == w.id) "Hide options" else "Show options",
                    )
                }
            }
            if (openWarranty == w.id && warranty != w.id) RowKeys({ warranty = w.id }) { deleteWithUndo(model, w); openWarranty = null }
            if (warranty == w.id) WarrantyForm(model, a.id, w) { warranty = null; openWarranty = null }
            if (model.baseData.settings.reminders && w.expiryDay != null) PixelButton(if (w.remind) "Reminder on" else "Remind me before it ends", { home.setWarrantyRemind(w.id, !w.remind) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        }
        if (warranty == "") WarrantyForm(model, a.id, null) { warranty = null }
        else PixelButton("Add warranty", { warranty = "" }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        if (page) Unit else if (logging) LogWorkForm(model, a.id) { logging = false }
        else PixelButton("Log maintenance done", { logging = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        if (schedules.isNotEmpty() && !page) SectionLabel("Maintenance")
        if (!page) schedules.forEach { v -> RecordRow(v.schedule.title, scheduleLine(data, v).substringBefore(", ${data.assets.firstOrNull { it.id == a.id }?.name}"), warn = v.state == DueState.OVERDUE) }
        if (history.isNotEmpty() && !page) SectionLabel("History")
        if (!page) history.forEach { r ->
            RecordRow(
                r.title, listOfNotNull(r.day.short(), r.notes.takeIf { it.isNotBlank() }, r.cost.takeIf { it.isNotBlank() }).joinToString(", "),
                onClick = { openRecord = if (openRecord == r.id) null else r.id; editingRecord = null }, onClickLabel = if (openRecord == r.id) "Hide options" else "Show options",
            )
            if (openRecord == r.id && editingRecord != r.id) RowKeys({ editingRecord = r.id }, null)
            if (editingRecord == r.id) MaintenanceRecordForm(model, r) { editingRecord = null; openRecord = null }
        }
        Actions {
            PixelButton("Edit", { editing = true }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Archive", { val before = model.baseData; home.setAssetArchived(a.id, true); model.offerUndo("Archived: ${a.name}", home.undoTo(before)); onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Delete", { deleteWithUndo(model, a); onDone() }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
private fun WarrantyForm(model: AppModel, assetId: String, initial: Warranty?, onDone: () -> Unit) {
    val draft = model.formDraft("base:warranty:$assetId:${initial?.id}")
    app.pokeplan.ui.screens.UpTo(onDone)
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    val today = model.store.today
    var provider by draft.saved("provider") { mutableStateOf(initial?.provider.orEmpty()) }
    var coverage by draft.saved("coverage") { mutableStateOf(initial?.coverage.orEmpty()) }
    var start by draft.kept("start") { mutableStateOf(initial?.startDay) }
    var end by draft.kept("end") { mutableStateOf(initial?.expiryDay) }
    var reference by draft.saved("reference") { mutableStateOf(initial?.reference.orEmpty()) }
    var message by remember { mutableStateOf<String?>(null) }
    var editing by draft.kept("editing") { mutableStateOf<String?>(null) }
    var more by draft.saved("more") { mutableStateOf(initial != null && (initial.coverage.isNotBlank() || initial.startDay != null || initial.reference.isNotBlank())) }
    FormStack {
        FormGroup {
            PixelField(provider, { provider = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Provider", singleLine = true, large = true, keyboardOptions = wordKeys)
        }
        GroupBox {
            FormSetting("Ends", end?.let { app.pokeplan.ui.AppFormats.date(it) }.orEmpty(), editing, { editing = it }) {
                DateField("Ends, optional", end, { end = it }, today, accent, optional = true)
            }
        }
        FormDisclosure("Additional details", more, { more = !more }) {
            GroupBox {
                FormSetting("Coverage", coverage, editing, { editing = it }) {
                    PixelField(coverage, { coverage = it.take(BaseRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Coverage, optional", keyboardOptions = sentenceKeys)
                }
                FormSetting("Starts", start?.let { app.pokeplan.ui.AppFormats.date(it) }.orEmpty(), editing, { editing = it }) {
                    DateField("Starts, optional", start, { start = it }, today, accent, optional = true, past = true)
                }
                FormSetting("Reference", reference, editing, { editing = it }) {
                    PixelField(reference, { reference = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Reference, optional", singleLine = true)
                }
            }
        }
        FormActions(false, "Save", true) {
            val out = if (initial == null) model.base.addWarranty(assetId, provider, coverage, start, end, reference)
            else model.base.updateWarranty(initial.copy(provider = provider, coverage = coverage, startDay = start, expiryDay = end, reference = reference))
            if (out.record == null) message = model.warned(out.refused ?: "Could not save. Try again.") else { model.saved(); onDone() }
        }
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

@Composable
internal fun AssetForm(model: AppModel, initial: Asset?, onDone: () -> Unit, onCancel: (() -> Unit)? = null) {
    val draft = model.formDraft("base:asset:${initial?.id}")
    @Suppress("NAME_SHADOWING") val onDone = draft.then(onDone)
    onCancel?.let { app.pokeplan.ui.screens.UpTo(it) }
    val home = model.base
    val data = model.baseData
    val today = model.store.today
    val adding = initial == null
    var name by draft.saved("name") { mutableStateOf(initial?.name.orEmpty()) }
    var category by draft.saved("category") { mutableStateOf(initial?.category.orEmpty()) }
    var brand by draft.saved("brand") { mutableStateOf(initial?.brand.orEmpty()) }
    var modelName by draft.saved("modelName") { mutableStateOf(initial?.model.orEmpty()) }
    var serial by draft.saved("serial") { mutableStateOf(initial?.serial.orEmpty()) }
    var bought by draft.kept("bought") { mutableStateOf(initial?.purchaseDay) }
    var areaId by draft.kept("areaId") { mutableStateOf(initial?.areaId) }
    var notes by draft.saved("notes") { mutableStateOf(initial?.notes.orEmpty()) }
    var more by draft.saved("more") { mutableStateOf(!adding) }
    var message by remember { mutableStateOf<String?>(null) }
    var editing by draft.kept("editing") { mutableStateOf<String?>(null) }
    fun save() {
        val out = if (initial == null) home.addAsset(name, category, brand, modelName, serial, bought, areaId, notes)
        else home.updateAsset(initial.copy(name = name, category = category, brand = brand, model = modelName, serial = serial, purchaseDay = bought, areaId = areaId, notes = notes))
        if (out.record == null) { message = model.warned(out.refused ?: "Could not save. Try again."); return }
        message = null
        if (adding) { name = ""; category = ""; brand = ""; modelName = ""; serial = ""; bought = null; areaId = null; notes = ""; more = false }
        model.saved()
        onDone()
    }
    FormStack {
        FormGroup {
            PixelField(name, { name = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Item", placeholder = if (adding) "Add an item" else null, singleLine = true, large = true, keyboardOptions = wordKeys)
            if (adding && data.assets.isEmpty() && name.isEmpty()) ExampleChips(listOf("Rice cooker", "Washing machine", "Bike")) { name = it }
        }
        FormDisclosure("Additional details", more, { more = !more }) {
            GroupBox {
                FormSetting("Category", category, editing, { editing = it }) {
                    PixelField(category, { category = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Category, optional", singleLine = true, keyboardOptions = sentenceKeys)
                }
                FormSetting("Brand", brand, editing, { editing = it }) {
                    PixelField(brand, { brand = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Brand, optional", singleLine = true, keyboardOptions = wordKeys)
                }
                FormSetting("Model", modelName, editing, { editing = it }) {
                    PixelField(modelName, { modelName = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Model, optional", singleLine = true)
                }
                FormSetting("Serial number", serial, editing, { editing = it }) {
                    PixelField(serial, { serial = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Serial number, optional", singleLine = true)
                }
                FormSetting("Bought", bought?.let { app.pokeplan.ui.AppFormats.date(it) }.orEmpty(), editing, { editing = it }) {
                    DateField("Bought, optional", bought, { bought = it }, today, accent, optional = true, past = true)
                }
                if (data.areas.any { !it.archived || it.id == areaId }) FormSetting("Area", data.areas.firstOrNull { it.id == areaId }?.name ?: "None", editing, { editing = it }) {
                    AreaChips(data.areas, areaId) { areaId = it; editing = null }
                }
                FormSetting("Notes", notes, editing, { editing = it }) {
                    PixelField(notes, { notes = it.take(BaseRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Notes, optional", minLines = 2, keyboardOptions = sentenceKeys)
                }
            }
        }
        FormActions(adding, "Add item", name.isNotBlank(), ::save)
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BaseSettingsView(model: AppModel) {
    val home = model.base
    val settings = model.baseData.settings
    var choosing by remember { mutableStateOf<String?>(null) }
    fun leadWords(leads: List<Pair<Int, String>>, days: Int) = leads.firstOrNull { it.first == days }?.second ?: "$days days before"
    @Composable
    fun lead(label: String, leads: List<Pair<Int, String>>, days: Int, set: (Int) -> Unit) {
        Column(Modifier.fillMaxWidth()) {
            app.pokeplan.ui.screens.MeLine(label, leadWords(leads, days)) { choosing = if (choosing == label) null else label }
            if (choosing == label) app.pokeplan.ui.screens.SettingBlock {
                PixelChoice(leads.map { it.first }, days, { leadWords(leads, it ?: 0) }, { d -> if (d != null) { set(d); choosing = null } }, label = label, key = accent)
            }
        }
    }
    app.pokeplan.ui.screens.SettingsSection("Warn me early") {
        lead("Upkeep", listOf(0 to "On the day", 1 to "1 day before", 3 to "3 days before", 7 to "A week before"), settings.maintenanceLeadDays, home::setMaintenanceLeadDays)
        lead("Warranties", listOf(7 to "A week before", 14 to "2 weeks before", 30 to "A month before", 60 to "2 months before"), settings.warrantyLeadDays, home::setWarrantyLeadDays)
    }
    AreasBox(model)
    app.pokeplan.ui.screens.InMe(model, if (settings.reminders) "On, ${app.pokeplan.ui.AppFormats.hour(settings.reminderHour)}" else "Off", settings.progression, Module.BASE.name in model.data.settings.lockedModules)
    app.pokeplan.ui.screens.CopyModulePrompt(model, app.pokeplan.ui.screens.Module.BASE)
}

@Composable
internal fun AreasBox(model: AppModel, startOpen: String? = null) {
    val home = model.base
    val data = model.baseData
    var name by rememberSaveable { mutableStateOf("") }
    var adding by rememberSaveable { mutableStateOf(false) }
    var openId by remember { mutableStateOf(startOpen) }
    var renaming by remember { mutableStateOf(data.areas.firstOrNull { it.id == startOpen }?.name.orEmpty()) }
    var renameOpen by remember { mutableStateOf(false) }
    GroupBox("Areas") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            data.areas.forEachIndexed { i, a ->
                if (i > 0) Rule()
                androidx.compose.runtime.key(a.id) {
                    app.pokeplan.ui.screens.SwipeRow({ deleteWithUndo(model, a); openId = null }, "Delete area", model.stillMotion()) {
                        RecordRow(
                            a.name, if (a.archived) "Archived" else "",
                            onClick = { openId = if (openId == a.id) null else a.id; renaming = a.name; renameOpen = false }, onClickLabel = if (openId == a.id) "Hide options" else "Show options",
                        )
                    }
                }
                if (openId == a.id) Column(verticalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.padding(bottom = Spacing.S)) {
                    if (renameOpen) Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.Bottom) {
                        PixelField(renaming, { renaming = it.take(BaseRules.TITLE_MAX) }, Modifier.weight(1f), label = "Name", singleLine = true, keyboardOptions = wordKeys)
                        PixelButton("Save", { home.renameArea(a.id, renaming); renameOpen = false; model.saved() }, color = accent, enabled = renaming.isNotBlank() && renaming.trim() != a.name, compact = true, main = true)
                    } else RowKeys({ renameOpen = true }) { deleteWithUndo(model, a); openId = null }
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                        PixelIconButton("arrow-up", "Move ${a.name} up", { home.moveArea(a.id, true) }, enabled = i > 0)
                        PixelIconButton("arrow-down", "Move ${a.name} down", { home.moveArea(a.id, false) }, enabled = i < data.areas.lastIndex)
                    }
                    Actions {
                        PixelButton(if (a.archived) "Restore" else "Archive", { home.setAreaArchived(a.id, !a.archived); openId = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                    }
                }
            }
            if (adding && data.areas.isNotEmpty()) app.pokeplan.ui.screens.UpTo { adding = false; name = "" }
            if (adding || data.areas.isEmpty()) Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
                PixelField(name, { name = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Area", placeholder = "Add an area", singleLine = true, keyboardOptions = wordKeys)
                FormSave("Add area", { if (home.addArea(name) != null) { name = ""; adding = false; model.saved() } else model.refused("Could not save. Try again.") }, accent, enabled = name.isNotBlank())
            } else PixelButton("Add area", { adding = true }, Modifier.fillMaxWidth(), accent, main = true)
        }
    }
}

@Composable
private fun RockFind(model: AppModel) {
    model.data
    if (!model.baseData.settings.progression) return
    val store = model.store
    store.data.rockFind?.takeIf { it.day == store.streakDay }?.let { find ->
        GroupBox("Rock digging") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Text("You dug up: ${Items.name(find.itemId)}. Revive it in World.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun Rewards(model: AppModel) {
    model.data
    if (!model.baseData.settings.progression) return
    val store = model.store
    val base = app.pokeplan.core.life.LifeModule.BASE
    val waiting = store.encounters(base).map { it.method }.toSet()
    val methods = app.pokeplan.core.life.PokemonMethod.entries.count { it.module == base && it.needed > 1 && it !in waiting }
    Accordion("Rewards", count = methods + 1) {
        Column {
            app.pokeplan.ui.pokemon.MethodPanel(model, base, line = true, found = false)
            Rule()
            Row(Modifier.fillMaxWidth().padding(vertical = Spacing.M).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
                Text("Rock digging", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Text("${store.rockDays()} of ${GameStore.ROCK_DIG_DAYS} restock days", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
        }
    }
}
