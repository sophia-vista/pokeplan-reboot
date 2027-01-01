package app.pokeplan.ui.base

import app.pokeplan.ui.theme.GroupBox
import app.pokeplan.ui.screens.stillMotion
import app.pokeplan.ui.screens.kept
import app.pokeplan.ui.screens.formDraft
import org.jetbrains.compose.resources.decodeToImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import app.pokeplan.ui.theme.longText
import app.pokeplan.base.CookingLibrary
import app.pokeplan.base.FrameworkSelection
import app.pokeplan.base.LibraryHitKind
import app.pokeplan.base.PageRecipe
import app.pokeplan.base.Recipe
import app.pokeplan.base.RecipeImport
import app.pokeplan.base.RecipeRules
import app.pokeplan.kit.Check
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Glyph
import app.pokeplan.ui.Report
import app.pokeplan.ui.screens.Actions
import app.pokeplan.ui.screens.ChoiceChip
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormLabel
import app.pokeplan.ui.screens.FormSave
import app.pokeplan.ui.screens.FormSetting
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.theme.DigitsField
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.ToggleRow
import kotlinx.coroutines.launch

internal enum class Panel { LIST, NEW, IMPORT, BROWSE }

/** Which part of the recipe page is showing, held by the page so that the keys at its foot can change it. */
internal class RecipesState(shared: String?) {
    var panel by mutableStateOf(if (shared != null) Panel.IMPORT else Panel.LIST)
    var link by mutableStateOf(shared.orEmpty())
    var auto by mutableStateOf(shared != null)

    var cooking by mutableStateOf(false)
    var picking by mutableStateOf(false)

    fun openImport() { link = ""; auto = false; panel = Panel.IMPORT }

    val browser = BrowserState()

    var query by mutableStateOf("")
    var category by mutableStateOf<String?>(null)
    var favoritesOnly by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)

    var section by mutableStateOf(RecipesSection.MY)
    var openRef by mutableStateOf<LibraryRef?>(null)
    var guideOverlayId by mutableStateOf<String?>(null)
    var addingComponent by mutableStateOf(false)
    var editingComponentId by mutableStateOf<String?>(null)
    var addingFramework by mutableStateOf(false)
    var editingFrameworkId by mutableStateOf<String?>(null)
    var builderServings by mutableStateOf(4)
    var addingSubstitution by mutableStateOf(false)
    var editingSubstitutionId by mutableStateOf<String?>(null)
    var builderSelections by mutableStateOf<Map<String, FrameworkSelection>>(emptyMap())
    val expandedGroups = androidx.compose.runtime.mutableStateSetOf<String>()
    val expandedSlots = androidx.compose.runtime.mutableStateSetOf<String>()
    val customFields = androidx.compose.runtime.mutableStateSetOf<String>()
    var reviewKey = 0
    var draft by mutableStateOf<Recipe?>(null)
    var builderRecipe by mutableStateOf<Recipe?>(null)

    fun toggleCustom(id: String) {
        if (!customFields.add(id)) customFields.remove(id)
    }

    fun resetChoices(ids: Set<String>) {
        builderSelections = builderSelections - ids
        expandedSlots.removeAll(ids)
        customFields.removeAll(ids)
    }
    var cookIndex by mutableStateOf(0)
    var cookRecipeId by mutableStateOf<String?>(null)
    var timerMinutes by mutableStateOf<Map<String, Int>>(emptyMap())
    var timerDeadline by mutableStateOf<Map<String, Long?>>(emptyMap())
    var servingsRecipeId by mutableStateOf<String?>(null)
    var servings by mutableStateOf<Int?>(null)

    fun startCooking(id: String) {
        if (cookRecipeId != id) {
            cookRecipeId = id
            cookIndex = 0
        }
        cooking = true
    }

    fun openBrowser() { panel = Panel.BROWSE }

    fun saveFromBrowser(address: String) { link = address; auto = true; panel = Panel.IMPORT }
}

private val linkKeys = KeyboardOptions(keyboardType = KeyboardType.Uri)

/** The Recipes tab of Belongings (`MODULES/BASE.md` 4.4B): the book, a cooking view, the form, and the import from a link. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RecipesTab(model: AppModel, state: RecipesState, openId: String?, onOpen: (String?) -> Unit) {
    val home = model.base
    val data = model.baseData
    var draft by state::draft
    var editId by remember { mutableStateOf<String?>(null) }
    var category by state::category
    var message by state::message
    var library by remember { mutableStateOf<CookingLibrary?>(null) }
    var libraryLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        library = CookingBundle.load()
        libraryLoaded = true
    }
    LaunchedEffect(model.recipeLink) {
        model.recipeLink?.let { shared ->
            state.link = shared; state.auto = true; draft = null; editId = null; state.panel = Panel.IMPORT; onOpen(null)
            model.recipeLink = null
        }
    }
    fun backToList() { state.panel = Panel.LIST; draft = null; state.link = ""; state.auto = false }
    fun delete(id: String) {
        val before = model.baseData
        home.deleteRecipe(id)
        model.offerUndo("Deleted: recipe", home.undoTo(before))
        if (openId == id) onOpen(null)
    }
    fun openRelated(id: String) {
        val lib = library ?: return
        when {
            lib.guides.any { it.id == id } -> if (state.guideOverlayId != null) state.guideOverlayId = id else {
                state.section = RecipesSection.LEARN
                state.openRef = LibraryRef(LibraryHitKind.GUIDE, id)
            }
            lib.frameworks.any { it.id == id } -> { state.guideOverlayId = null; state.section = RecipesSection.EXPLORE; state.openRef = LibraryRef(LibraryHitKind.FRAMEWORK, id) }
            lib.components.any { it.id == id } -> { state.guideOverlayId = null; state.section = RecipesSection.EXPLORE; state.openRef = LibraryRef(LibraryHitKind.COMPONENT, id) }
            lib.substitutions.any { it.id == id } -> { state.guideOverlayId = null; state.section = RecipesSection.EXPLORE; state.openRef = LibraryRef(LibraryHitKind.SUBSTITUTION, id) }
        }
    }
    val overlayId = state.guideOverlayId
    if (overlayId != null && libraryLoaded) {
        val lib = library
        val guide = lib?.guides?.firstOrNull { it.id == overlayId }
        if (lib != null && guide != null) {
            GuideDetailPage(model, lib, guide, onBack = { state.guideOverlayId = null }, onOpenGuide = { state.guideOverlayId = it })
        } else {
            FormStack {
                Text("No longer in the library.", style = MaterialTheme.typography.bodyLarge)
                PixelButton("Back", { state.guideOverlayId = null }, Modifier.fillMaxWidth(), Pixel.InkSoft)
            }
        }
        return
    }
    val pending = draft
    val reviewKey = state.reviewKey
    when {
        pending != null -> {
            androidx.compose.runtime.key(pending) {
                RecipeEditor(
                    model, pending, isNew = true, draftKey = "review:$reviewKey",
                    onSaved = { saved ->
                        state.section = RecipesSection.MY
                        state.openRef = null
                        backToList()
                        onOpen(saved.id)
                    },
                    onCancel = {
                        model.formDrafts.remove("base:recipe:review:$reviewKey")
                        backToList()
                    },
                )
            }
            return
        }
        state.addingComponent || state.editingComponentId != null -> {
            val editing = state.editingComponentId?.let { id -> data.cookingComponents.firstOrNull { it.id == id } }
            if (state.editingComponentId != null && editing == null) {
                PixelButton("Back", { state.editingComponentId = null }, Modifier.fillMaxWidth(), Pixel.InkSoft)
                return
            }
            PersonalComponentForm(model, editing,
                onSaved = { id -> state.addingComponent = false; state.editingComponentId = null; state.section = RecipesSection.EXPLORE; state.openRef = LibraryRef(LibraryHitKind.PERSONAL_COMPONENT, id) },
                onCancel = { state.addingComponent = false; state.editingComponentId = null },
            )
            return
        }
        state.addingFramework || state.editingFrameworkId != null -> {
            val editing = state.editingFrameworkId?.let { id -> data.cookingFrameworks.firstOrNull { it.id == id } }
            if (state.editingFrameworkId != null && editing == null) {
                PixelButton("Back", { state.editingFrameworkId = null }, Modifier.fillMaxWidth(), Pixel.InkSoft)
                return
            }
            fun close() { state.addingFramework = false; state.editingFrameworkId = null }
            FrameworkForm(model, editing,
                onSaved = { id -> close(); state.resetChoices(state.builderSelections.keys.toSet()); state.section = RecipesSection.EXPLORE; state.openRef = LibraryRef(LibraryHitKind.FRAMEWORK, id) },
                onCancel = ::close,
                onDelete = {
                    val before = model.baseData
                    model.base.deleteCookingFramework(state.editingFrameworkId.orEmpty())
                    close()
                    state.openRef = null
                    model.offerUndo("Deleted: framework", model.base.undoTo(before))
                },
            )
            return
        }
        state.addingSubstitution || state.editingSubstitutionId != null -> {
            val editing = state.editingSubstitutionId?.let { id -> data.cookingSubstitutions.firstOrNull { it.id == id } }
            if (state.editingSubstitutionId != null && editing == null) {
                PixelButton("Back", { state.editingSubstitutionId = null }, Modifier.fillMaxWidth(), Pixel.InkSoft)
                return
            }
            val lib = library
            if (lib != null) PersonalSubstitutionForm(model, lib, editing,
                onSaved = { id -> state.addingSubstitution = false; state.editingSubstitutionId = null; state.section = RecipesSection.EXPLORE; state.openRef = LibraryRef(LibraryHitKind.PERSONAL_SUBSTITUTION, id) },
                onCancel = { state.addingSubstitution = false; state.editingSubstitutionId = null },
            ) else PixelButton("Back", { state.addingSubstitution = false; state.editingSubstitutionId = null }, Modifier.fillMaxWidth(), Pixel.InkSoft)
            return
        }
        state.panel == Panel.NEW -> {
            RecipeEditor(model, Recipe("", ""), isNew = true, onSaved = { saved -> backToList(); onOpen(saved.id) }, onCancel = ::backToList)
            return
        }
        state.panel == Panel.IMPORT -> {
            androidx.compose.runtime.key(state.link) {
                ImportPanel(
                    model, state.link, state.auto,
                    onFound = { draft = it },
                    onExisting = { id -> backToList(); onOpen(id); message = "That page is already in your book." },
                    onCancel = ::backToList,
                )
            }
            return
        }
    }
    val opened = openId?.let { id -> data.recipes.firstOrNull { it.id == id } }
    if (opened != null) {
        if (editId == opened.id) RecipeEditor(model, opened, isNew = false, onSaved = { editId = null }, onCancel = { editId = null })
        else {
            message?.let { Report(model, it, NoticeTone.INFO) }
            RecipeView(model, state, opened, library, onOpenGuide = { state.guideOverlayId = it }, onEdit = { editId = opened.id }, onDelete = { delete(opened.id) })
        }
        return
    }
    val query = state.query
    RecipesMainTabs(state, accent)
    RecipesSearchField(state)
    if (libraryLoaded && library == null) {
        Text("Cooking library unavailable. Your recipes still work.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning)
    }
    if (libraryContentVisible(state)) {
        val lib = library
        if (lib != null) {
            CookingLibraryContent(
                model, lib, state,
                onOpenGuide = { state.guideOverlayId = it },
                onOpenRelated = ::openRelated,
            )
        }
        return
    }
    if (query.isNotBlank()) {
        CookingSearchResults(model, library, state, onOpenRecipe = { message = null; editId = null; onOpen(it) })
        return
    }
    if (state.section != RecipesSection.MY) return
    val recipes = data.recipes.sortedBy { it.name.lowercase() }
    val categories = RecipeRules.categories(recipes)
    val picked = category?.takeIf { c -> categories.any { it.equals(c, ignoreCase = true) } }
    val shown = recipes.filter { r -> (picked == null || r.category.equals(picked, ignoreCase = true)) && (!state.favoritesOnly || r.favorite) }
    if (recipes.isEmpty()) {
        app.pokeplan.ui.screens.EmptyState("No recipes yet")
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        ChoiceChip("All", picked == null && !state.favoritesOnly, { category = null; state.favoritesOnly = false }, key = accent)
        ChoiceChip("Favorites", state.favoritesOnly, { state.favoritesOnly = !state.favoritesOnly }, key = accent)
        categories.forEach { c -> ChoiceChip(c, picked.equals(c, ignoreCase = true), { category = c }, key = accent) }
    }
    if (shown.isEmpty()) Text(if (state.favoritesOnly) "No favorite recipes yet." else "No recipe matches.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    message?.let { Report(model, it, NoticeTone.INFO) }
    if (shown.isNotEmpty()) app.pokeplan.ui.theme.GroupBox {
        shown.forEachIndexed { i, r ->
            if (i > 0) Rule()
            androidx.compose.runtime.key(r.id) {
                app.pokeplan.ui.screens.SwipeRow({ delete(r.id) }, "Delete recipe", model.stillMotion()) {
                    RecordRow(
                        title = r.name,
                        detail = listOf(r.category, RecipeRules.detail(r)).filter { it.isNotBlank() }.joinToString(", "),
                        trail = { if (r.favorite) Glyph("heart", Pixel.Red, size = 20.dp, description = "Favorite") },
                        onClick = { message = null; editId = null; onOpen(r.id) },
                        onClickLabel = "Open the recipe",
                    )
                }
            }
        }
    }
}

internal fun libraryContentVisible(state: RecipesState): Boolean =
    state.section != RecipesSection.MY && (state.query.isBlank() || state.openRef != null)

/** The cooking view: servings that scale the quantities on screen, the steps, and the way to Shopping. Nothing here changes the saved recipe. */
@Composable
internal fun RowScope.RecipeFoot(state: RecipesState, r: Recipe) {
    PixelButton("Add to shopping", { state.picking = true }, Modifier.weight(1f), Pixel.InkSoft, enabled = r.ingredients.isNotEmpty())
    PixelButton("Cook", { state.startCooking(r.id) }, Modifier.weight(1f), accent, enabled = r.steps.isNotEmpty(), main = true)
}

@Composable
private fun RecipePhoto(model: AppModel, r: Recipe) {
    val photos = model.recipePhotos ?: return
    var problem by remember(r.id) { mutableStateOf<String?>(null) }
    val image = remember(r.photo) { r.photo.takeIf { it.isNotEmpty() }?.let { photos.bytes(it) }?.let { bytes -> runCatching { bytes.decodeToImageBitmap() }.getOrNull() } }
    fun choose() {
        photos.pick { id, why ->
            problem = why
            why?.let(model::refused)
            if (id != null) { model.base.setRecipePhoto(r.id, id); model.base.sweepPhotos() }
        }
    }
    if (image != null) Image(image, "Photo of ${r.name}", Modifier.fillMaxWidth().height(200.dp), contentScale = ContentScale.Crop)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
        PixelButton(if (image == null) "Add photo" else "Change photo", ::choose, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        if (r.photo.isNotEmpty()) PixelButton("Remove", {
            val before = r.photo
            model.base.setRecipePhoto(r.id, "")
            model.offerUndo("Removed: photo") { model.base.setRecipePhoto(r.id, before) }
        }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
    }
    problem?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger) }
}

@Composable
internal fun RecipeBody(model: AppModel, r: Recipe) = RecipeView(model, remember { RecipesState(null) }, r, onEdit = {}, onDelete = {})

@Composable
private fun RecipeView(
    model: AppModel, state: RecipesState, r: Recipe, library: CookingLibrary? = null, onOpenGuide: (String) -> Unit = {},
    onEdit: () -> Unit, onDelete: () -> Unit,
) {
    val servings = if (state.servingsRecipeId == r.id) state.servings else r.servings
    fun setServings(value: Int) {
        state.servingsRecipeId = r.id
        state.servings = value
    }
    var more by remember(r.id) { mutableStateOf(false) }
    val uri = LocalUriHandler.current
    val lines = RecipeRules.scaled(r, servings)
    if (state.cooking && r.steps.isNotEmpty()) { CookView(model, r, servings, library, state, onOpenGuide) { state.cooking = false }; return }
    if (state.picking) { ShoppingPicker(model, r.id, lines) { state.picking = false }; return }
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        val base = r.servings
        val now = servings
        val total = RecipeRules.totalMinutes(r)
        RecipePhoto(model, r)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (total != null) Text(RecipeRules.minutesLabel(total), style = MaterialTheme.typography.bodyLarge)
                val split = listOfNotNull(r.prepMinutes?.let { "$it to prepare" }, r.cookMinutes?.let { "$it to cook" })
                if (split.size == 2) Text(split.joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            }
            if (base != null && now != null) {
                PixelButton("−", { setServings((now - 1).coerceAtLeast(1)) }, Modifier.widthIn(min = Spacing.Target).semantics { contentDescription = "One serving less" }, Pixel.InkSoft, enabled = now > 1, compact = true)
                Text("$now", Modifier.semantics { contentDescription = "Serves $now" }, style = MaterialTheme.typography.titleSmall)
                PixelButton("+", { setServings((now + 1).coerceAtMost(RecipeRules.SERVINGS_MAX)) }, Modifier.widthIn(min = Spacing.Target).semantics { contentDescription = "One serving more" }, Pixel.InkSoft, enabled = now < RecipeRules.SERVINGS_MAX, compact = true)
            }
        }
        FormGroup(title = "You need") {
            if (lines.isEmpty()) Text("No ingredients yet. Add them under More.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            val split = lines.map(RecipeRules::splitAmount)
            val amounts = split.any { it.first.isNotEmpty() }
            split.forEachIndexed { i, (amount, thing) ->
                if (i > 0) Rule()
                Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    if (amounts) Text(amount, Modifier.width(96.dp * LocalDensity.current.fontScale), style = MaterialTheme.typography.titleSmall)
                    Text(thing, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        if (r.steps.isNotEmpty()) FormGroup(title = "Steps") {
            r.steps.forEachIndexed { i, step ->
                Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text("${i + 1}", style = MaterialTheme.typography.titleSmall)
                    val cue = RecipeRules.learningFor(r, i)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        Text(step, style = MaterialTheme.typography.bodyLarge.longText())
                        if (cue != null) StepGuidance(library, step, cue.tipIds, cue.guideIds, onOpenGuide, cue.safety)
                    }
                }
            }
        }
        if (r.note.isNotBlank()) FormGroup(title = "Note") { Text(r.note, style = MaterialTheme.typography.bodyLarge.longText()) }
        RecipeContext(library, r, model.baseData, onOpenGuide)
        FormDisclosure("More", more, { more = !more }) {
            PixelButton(if (r.favorite) "Remove from favorites" else "Favorite", { model.base.toggleRecipeFavorite(r.id) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            if (r.source.isNotBlank()) PixelButton("Open the page (${RecipeRules.site(r.source).ifEmpty { "link" }})", { uri.openUri(r.source) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            Actions {
                PixelButton("Edit", onEdit, Modifier.weight(1f), Pixel.InkSoft, compact = true)
                PixelButton("Delete", onDelete, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
        }
    }
}

@Composable
internal fun ShoppingPicker(model: AppModel, recipeId: String, lines: List<String>, onDone: () -> Unit) {
    val home = model.base
    val stock = remember(lines) { lines.map { RecipeRules.inStock(it, model.baseData.supplies) } }
    var ticked by remember(lines) { mutableStateOf(lines.indices.filter { stock[it]?.enough != true }.toSet()) }
    app.pokeplan.ui.screens.UpTo(onDone)
    FormGroup(title = "Add to Shopping") {
        lines.forEachIndexed { i, line -> ToggleRow(line, i in ticked, detail = stock[i]?.let(RecipeRules::stockNote)) { on -> ticked = if (on) ticked + i else ticked - i } }
        PixelButton("Add ${ticked.size}", {
            val before = model.baseData
            val added = home.addToShopping(lines.filterIndexed { i, _ -> i in ticked }, recipeId)
            if (added > 0) { model.haptic(); model.offerUndo("Shopping: $added added", home.undoTo(before)) }
            else model.refused("Those are already on the list.")
            onDone()
        }, Modifier.fillMaxWidth(), accent, enabled = ticked.isNotEmpty(), compact = true, main = true)
    }
}

/** Paste or confirm a link, fetch it on a tap (or once, when it was shared), and hand what was read to the form (4.4B). */
@Composable
private fun ImportPanel(model: AppModel, start: String, auto: Boolean, onFound: (Recipe) -> Unit, onExisting: (String) -> Unit, onCancel: () -> Unit) {
    val draft = model.formDraft("base:import:$start")
    app.pokeplan.ui.screens.UpTo(draft.then(onCancel))
    var text by draft.kept("text") { mutableStateOf(start) }
    var busy by draft.kept("busy") { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var linkOnly by draft.kept("linkOnly") { mutableStateOf<Recipe?>(null) }
    val client = remember { RecipeClient() }
    val scope = rememberCoroutineScope()
    fun get(raw: String) {
        if (busy) return
        val url = RecipeRules.findLink(raw) ?: raw.trim()
        (RecipeRules.checkLink(url) as? Check.Refused)?.let { message = it.reason; return }
        model.base.recipeFromLink(url)?.let { onExisting(it.id); return }
        text = url; busy = true; message = null; linkOnly = null
        scope.launch {
            when (val page = client.fetch(url)) {
                is PageFetch.Failed -> message = page.reason
                is PageFetch.Page -> when (val read = RecipeImport.parse(page.html)) {
                    is PageRecipe.Found -> { onFound(read.recipe.toRecipe("", url, 0)); model.haptic() }
                    is PageRecipe.None -> {
                        message = "That page has no recipe the phone can read."
                        linkOnly = Recipe("", read.title.orEmpty().ifEmpty { RecipeRules.site(url) }, source = url)
                    }
                }
            }
            busy = false
        }
    }
    LaunchedEffect(Unit) { if (auto && start.isNotBlank()) get(start) }
    FormStack {
        FormGroup {
            Text("Paste a recipe's web address, or share one from your browser to Recipe (PokéLife).", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            PixelField(text, { text = it.take(RecipeRules.LINK_MAX); linkOnly = null }, Modifier.fillMaxWidth(), label = "Web address", placeholder = "https://", singleLine = true, keyboardOptions = linkKeys)
        }
        FormSave("Get recipe", { get(text) }, accent, enabled = text.isNotBlank() && !busy, loading = busy)
        message?.let { Report(model, it, NoticeTone.WARNING) }
        linkOnly?.let { stub -> PixelButton("Save the link only", { onFound(stub) }, Modifier.fillMaxWidth(), Pixel.InkSoft) }
    }
}

private fun lineCount(n: Int) = if (n == 0) "" else if (n == 1) "1 line" else "$n lines"

/** The recipe form. A name is all it needs; everything else sits under Additional details, which opens by itself when there is something to check (an import, an edit). */
@Composable
private fun RecipeEditor(
    model: AppModel, start: Recipe, isNew: Boolean, draftKey: String? = null,
    onSaved: (Recipe) -> Unit, onCancel: () -> Unit,
) {
    val draft = model.formDraft("base:recipe:" + (draftKey ?: if (isNew) "new:${start.source}:${start.frameworkId}" else start.id))
    app.pokeplan.ui.screens.UpTo(onCancel)
    val home = model.base
    var name by draft.kept("name") { mutableStateOf(start.name) }
    var category by draft.kept("category") { mutableStateOf(start.category) }
    var source by draft.kept("source") { mutableStateOf(start.source) }
    var servings by draft.kept("servings") { mutableStateOf(start.servings?.toString().orEmpty()) }
    var prep by draft.kept("prep") { mutableStateOf(start.prepMinutes?.toString().orEmpty()) }
    var cook by draft.kept("cook") { mutableStateOf(start.cookMinutes?.toString().orEmpty()) }
    var ingredients by draft.kept("ingredients") { mutableStateOf(start.ingredients.joinToString("\n")) }
    var steps by draft.kept("steps") { mutableStateOf(start.steps.joinToString("\n")) }
    var note by draft.kept("note") { mutableStateOf(start.note) }
    var more by draft.kept("more") { mutableStateOf(start.name.isNotBlank()) }
    var message by remember(start) { mutableStateOf<String?>(null) }
    var editing by draft.kept("editing") { mutableStateOf<String?>(null) }
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        FormGroup {
            PixelField(name, { name = it.take(RecipeRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Recipe", placeholder = "Add a recipe", singleLine = true, large = true, keyboardOptions = sentenceKeys)
        }
        FormDisclosure("Additional details", more, { more = !more }) {
            GroupBox {
                FormSetting("Category", category, editing, { editing = it }) {
                    PixelField(category, { category = it.take(app.pokeplan.base.BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Category, optional", singleLine = true, keyboardOptions = sentenceKeys)
                }
                FormSetting("Servings", servings, editing, { editing = it }) {
                    DigitsField(servings, { servings = it }, 3, Modifier.fillMaxWidth(), label = "Servings")
                }
                FormSetting("Prep", if (prep.isEmpty()) "" else "$prep min", editing, { editing = it }) {
                    DigitsField(prep, { prep = it }, 4, Modifier.fillMaxWidth(), label = "Prep, min")
                }
                FormSetting("Cook", if (cook.isEmpty()) "" else "$cook min", editing, { editing = it }) {
                    DigitsField(cook, { cook = it }, 4, Modifier.fillMaxWidth(), label = "Cook, min")
                }
                FormSetting("Ingredients", lineCount(RecipeRules.ingredientLines(ingredients).size), editing, { editing = it }) {
                    PixelField(ingredients, { ingredients = it }, Modifier.fillMaxWidth(), label = "Ingredients, one per line", minLines = 4, long = true)
                }
                FormSetting("Steps", lineCount(RecipeRules.stepLines(steps).size), editing, { editing = it }) {
                    PixelField(steps, { steps = it }, Modifier.fillMaxWidth(), label = "Steps, one per line", minLines = 4, keyboardOptions = sentenceKeys, long = true)
                }
                FormSetting("Note", note, editing, { editing = it }) {
                    PixelField(note, { note = it.take(app.pokeplan.base.BaseRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Note, optional", minLines = 2, keyboardOptions = sentenceKeys, long = true)
                }
                FormSetting("Web address", source, editing, { editing = it }) {
                    PixelField(source, { source = it.take(RecipeRules.LINK_MAX) }, Modifier.fillMaxWidth(), label = "Web address, optional", singleLine = true, keyboardOptions = linkKeys)
                }
            }
        }
        FormSave(if (isNew) "Add recipe" else "Save", {
            val r = start.copy(
                name = name, category = category, source = source, servings = servings.toIntOrNull(), prepMinutes = prep.toIntOrNull(), cookMinutes = cook.toIntOrNull(),
                ingredients = RecipeRules.ingredientLines(ingredients), steps = RecipeRules.stepLines(steps), note = note,
            )
            val out = if (isNew) home.addRecipe(r) else home.updateRecipe(r)
            val saved = out.record
            if (saved == null) message = model.warned(out.refused ?: "Could not save. Try again.") else { draft.drop(); model.saved(); onSaved(saved) }
        }, accent, enabled = name.isNotBlank())
        message?.let { Report(model, it, NoticeTone.WARNING) }
    }
}
