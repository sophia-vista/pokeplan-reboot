package app.pokeplan.ui.base

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalUriHandler
import app.pokeplan.ui.Glyph
import app.pokeplan.base.BaseData
import app.pokeplan.base.BaseRules
import app.pokeplan.base.Component
import app.pokeplan.base.CookingContent
import app.pokeplan.base.CookingGuide
import app.pokeplan.base.CookingLibrary
import app.pokeplan.base.CookingNote
import app.pokeplan.base.CookingPersonalRules
import app.pokeplan.base.CookingStep
import app.pokeplan.base.Framework
import app.pokeplan.base.FrameworkSelection
import app.pokeplan.base.GuideKind
import app.pokeplan.base.LibraryHitKind
import app.pokeplan.base.PersonalComponent
import app.pokeplan.base.PersonalSubstitution
import app.pokeplan.base.Recipe
import app.pokeplan.base.RecipeRules
import app.pokeplan.base.RecipeSafety
import app.pokeplan.base.Substitution
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.Report
import app.pokeplan.ui.screens.ChoiceChip
import app.pokeplan.ui.screens.FormDisclosure
import app.pokeplan.ui.screens.FormGroup
import app.pokeplan.ui.screens.FormHeadline
import app.pokeplan.ui.screens.FormStack
import app.pokeplan.ui.screens.RecordRow
import app.pokeplan.ui.screens.Rule
import app.pokeplan.ui.theme.GroupShape
import app.pokeplan.ui.theme.NoticeTone
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.PixelButton
import app.pokeplan.ui.theme.PixelField
import app.pokeplan.ui.theme.Spacing

internal enum class RecipesSection(val label: String) { MY("My Recipes"), EXPLORE("Explore"), LEARN("Learn") }

internal data class LibraryRef(val kind: LibraryHitKind, val id: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RecipesMainTabs(state: RecipesState, accentColor: androidx.compose.ui.graphics.Color) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        RecipesSection.entries.forEach { s ->
            ChoiceChip(s.label, state.section == s, {
                state.section = s
                state.openRef = null
            }, key = accentColor)
        }
    }
}

@Composable
internal fun RecipesSearchField(state: RecipesState) {
    PixelField(
        state.query, { state.query = it.take(RecipeRules.NAME_MAX) }, Modifier.fillMaxWidth(),
        label = "Search recipes and cooking library", placeholder = "Try marinate chicken or burger sauce", singleLine = true,
    )
}

@Composable
internal fun CookingSearchResults(
    model: AppModel, library: CookingLibrary?, state: RecipesState, onOpenRecipe: (String) -> Unit,
) {
    val query = state.query
    val data = model.baseData
    val recipes = data.recipes.filter { CookingContent.matches(query, it) }.sortedBy { it.name.lowercase() }
    val libraryHits = library?.let { CookingContent.search(it, query) }.orEmpty()
    val personal = CookingContent.searchPersonal(data, query)
    if (recipes.isEmpty() && libraryHits.isEmpty() && personal.isEmpty()) {
        Text("No recipe or cooking library entry matches.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        return
    }
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        if (recipes.isNotEmpty()) FormGroup(title = "My Recipes") {
            recipes.forEachIndexed { i, r ->
                if (i > 0) Rule()
                RecordRow(r.name, listOf(r.category, RecipeRules.detail(r)).filter { it.isNotBlank() }.joinToString(", "), onClick = { onOpenRecipe(r.id) }, onClickLabel = "Open the recipe")
            }
        }
        val hosted = libraryHits.filter { it.kind != LibraryHitKind.PERSONAL_COMPONENT && it.kind != LibraryHitKind.PERSONAL_SUBSTITUTION }
        if (hosted.isNotEmpty()) FormGroup(title = "Cooking library") {
            hosted.forEachIndexed { i, hit ->
                if (i > 0) Rule()
                RecordRow(hit.title, listOf(hit.kind.label, hit.detail).filter { it.isNotBlank() }.joinToString(", "), onClick = {
                    state.section = if (hit.kind == LibraryHitKind.GUIDE) RecipesSection.LEARN else RecipesSection.EXPLORE
                    state.openRef = LibraryRef(hit.kind, hit.id)
                }, onClickLabel = "Open ${hit.title}")
            }
        }
        if (personal.isNotEmpty()) FormGroup(title = "My kitchen") {
            personal.forEachIndexed { i, hit ->
                if (i > 0) Rule()
                RecordRow(hit.title, listOf(hit.kind.label, hit.detail).filter { it.isNotBlank() }.joinToString(", "), onClick = {
                    state.section = RecipesSection.EXPLORE
                    state.openRef = LibraryRef(hit.kind, hit.id)
                }, onClickLabel = "Open ${hit.title}")
            }
        }
    }
}

@Composable
internal fun CookingLibraryContent(
    model: AppModel, library: CookingLibrary, state: RecipesState,
    onOpenGuide: (String) -> Unit, onOpenRelated: (String) -> Unit,
) {
    val ref = state.openRef
    if (ref != null) {
        when (ref.kind) {
            LibraryHitKind.FRAMEWORK -> library.frameworks.firstOrNull { it.id == ref.id }?.let {
                FrameworkDetail(model, library, state, it, onOpenGuide)
            } ?: MissingEntry("This framework is no longer in the library.", { state.openRef = null })
            LibraryHitKind.COMPONENT -> library.components.firstOrNull { it.id == ref.id }?.let {
                ComponentDetailPage(model, library, it, onBack = { state.openRef = null }, onOpenGuide = onOpenGuide, onOpenRelated = onOpenRelated)
            } ?: MissingEntry("This component is no longer in the library.", { state.openRef = null })
            LibraryHitKind.GUIDE -> library.guides.firstOrNull { it.id == ref.id }?.let {
                GuideDetailPage(model, library, it, onBack = { state.openRef = null }, onOpenGuide = onOpenRelated)
            } ?: MissingEntry("This guide is no longer in the library.", { state.openRef = null })
            LibraryHitKind.SUBSTITUTION -> library.substitutions.firstOrNull { it.id == ref.id }?.let {
                SubstitutionDetailPage(model, library, it, onBack = { state.openRef = null }, onOpenGuide = onOpenRelated)
            } ?: MissingEntry("This substitution is no longer in the library.", { state.openRef = null })
            LibraryHitKind.PERSONAL_COMPONENT -> model.baseData.cookingComponents.firstOrNull { it.id == ref.id }?.let {
                PersonalComponentDetail(model, library, state, it, onOpenGuide, onOpenRelated)
            } ?: MissingEntry("That component is gone.", { state.openRef = null })
            LibraryHitKind.PERSONAL_SUBSTITUTION -> model.baseData.cookingSubstitutions.firstOrNull { it.id == ref.id }?.let {
                PersonalSubstitutionDetail(model, library, state, it, onOpenGuide, onOpenRelated)
            } ?: MissingEntry("That substitution is gone.", { state.openRef = null })
        }
        return
    }
    if (state.section == RecipesSection.LEARN) LearnList(model, library, state) else ExploreList(model, library, state)
}

@Composable
private fun MissingEntry(message: String, onBack: () -> Unit) {
    FormStack {
        Text(message, style = MaterialTheme.typography.bodyLarge)
        PixelButton("Back", onBack, Modifier.fillMaxWidth(), Pixel.InkSoft)
    }
}

private val COMPONENT_GROUP_ORDER = listOf("Buns and wraps", "Patties", "Chicken", "Rice and grains", "Vegetables", "Toppings", "Sauces and dressings")

private fun componentGroup(role: String): String = when (role) {
    "Bun or base" -> "Buns and wraps"
    "Patty" -> "Patties"
    "Chicken preparation" -> "Chicken"
    "Base" -> "Rice and grains"
    "Vegetable" -> "Vegetables"
    "Sauce" -> "Sauces and dressings"
    "Topping" -> "Toppings"
    else -> role.ifBlank { "Other components" }
}

private fun guideGroup(kind: GuideKind): String = when (kind) {
    GuideKind.TECHNIQUE -> "Techniques"
    GuideKind.INGREDIENT -> "Ingredients"
    GuideKind.FUNDAMENTAL -> "Fundamentals"
    GuideKind.TROUBLESHOOTING -> "Fixing problems"
    GuideKind.SAFETY -> "Food safety"
}

private fun firstSentence(text: String): String {
    val end = text.indexOf(". ")
    return if (end > 0) text.substring(0, end + 1) else text
}

@Composable
private fun ExploreList(model: AppModel, library: CookingLibrary, state: RecipesState) {
    val data = model.baseData
    fun open(kind: LibraryHitKind, id: String) { state.section = RecipesSection.EXPLORE; state.openRef = LibraryRef(kind, id) }
    val groups = library.components.groupBy { componentGroup(it.role) }
    val groupOrder = COMPONENT_GROUP_ORDER.filter { it in groups } + groups.keys.filter { it !in COMPONENT_GROUP_ORDER }
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        FormGroup(title = "Frameworks") {
            library.frameworks.forEachIndexed { i, f ->
                if (i > 0) Rule()
                RecordRow(f.title, f.summary, onClick = { open(LibraryHitKind.FRAMEWORK, f.id) }, onClickLabel = "Open ${f.title}")
            }
        }
        FormGroup(title = "Reusable components") {
            groupOrder.forEachIndexed { index, group ->
                if (index > 0) Rule()
                val items = groups[group].orEmpty()
                FormDisclosure("$group (${items.size})", group in state.expandedGroups, {
                    if (!state.expandedGroups.add(group)) state.expandedGroups.remove(group)
                }) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                        items.forEach { c ->
                            RecordRow(c.title, c.summary, onClick = { open(LibraryHitKind.COMPONENT, c.id) }, onClickLabel = "Open ${c.title}")
                        }
                    }
                }
            }
        }
        FormGroup(title = "Substitutions") {
            library.substitutions.forEachIndexed { i, s ->
                if (i > 0) Rule()
                RecordRow("${s.ingredient} substitutes", s.use, onClick = { open(LibraryHitKind.SUBSTITUTION, s.id) }, onClickLabel = "Open ${s.ingredient} substitutes")
            }
        }
        val favorites = data.cookingFavorites.mapNotNull { id -> libraryTitle(library, data, id)?.let { it to id } }
        if (favorites.isNotEmpty()) FormGroup(title = "Favorites") {
            favorites.forEachIndexed { i, (title, id) ->
                if (i > 0) Rule()
                RecordRow(title, "Saved in My kitchen", onClick = { openRelatedFromList(library, data, state, id) }, onClickLabel = "Open $title")
            }
        }
        FormGroup(title = "My kitchen") {
            PixelButton("New component", { state.addingComponent = true }, Modifier.fillMaxWidth(), accent, compact = true)
            PixelButton("New substitution", { state.addingSubstitution = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
            data.cookingComponents.forEachIndexed { i, c ->
                Rule()
                RecordRow(c.name, c.summary.ifBlank { "My component" }, onClick = { open(LibraryHitKind.PERSONAL_COMPONENT, c.id) }, onClickLabel = "Open ${c.name}")
            }
            data.cookingSubstitutions.forEachIndexed { _, s ->
                Rule()
                RecordRow("${s.ingredient} to ${s.alternative}", s.changes.ifBlank { "My substitution" }, onClick = { open(LibraryHitKind.PERSONAL_SUBSTITUTION, s.id) }, onClickLabel = "Open ${s.ingredient} substitution")
            }
        }
    }
}

private fun openRelatedFromList(library: CookingLibrary, data: BaseData, state: RecipesState, id: String) {
    val kind = when {
        library.frameworks.any { it.id == id } -> LibraryHitKind.FRAMEWORK
        library.components.any { it.id == id } -> LibraryHitKind.COMPONENT
        library.guides.any { it.id == id } -> LibraryHitKind.GUIDE
        library.substitutions.any { it.id == id } -> LibraryHitKind.SUBSTITUTION
        data.cookingComponents.any { it.id == id } -> LibraryHitKind.PERSONAL_COMPONENT
        data.cookingSubstitutions.any { it.id == id } -> LibraryHitKind.PERSONAL_SUBSTITUTION
        else -> return
    }
    state.section = if (kind == LibraryHitKind.GUIDE) RecipesSection.LEARN else RecipesSection.EXPLORE
    state.openRef = LibraryRef(kind, id)
}

private fun libraryTitle(library: CookingLibrary, data: BaseData, id: String): String? =
    library.frameworks.firstOrNull { it.id == id }?.title
        ?: library.components.firstOrNull { it.id == id }?.title
        ?: library.guides.firstOrNull { it.id == id }?.title
        ?: library.substitutions.firstOrNull { it.id == id }?.let { "${it.ingredient} substitutes" }
        ?: data.cookingComponents.firstOrNull { it.id == id }?.name
        ?: data.cookingSubstitutions.firstOrNull { it.id == id }?.let { "${it.ingredient} to ${it.alternative}" }

@Composable
private fun LearnList(model: AppModel, library: CookingLibrary, state: RecipesState) {
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        GuideKind.entries.forEach { kind ->
            val guides = library.guides.filter { it.kind == kind }
            if (guides.isNotEmpty()) FormGroup(title = "${guideGroup(kind)} (${guides.size})") {
                guides.forEachIndexed { i, g ->
                    if (i > 0) Rule()
                    RecordRow(g.title, firstSentence(g.summary), onClick = { state.openRef = LibraryRef(LibraryHitKind.GUIDE, g.id) }, onClickLabel = "Open ${g.title}")
                }
            }
        }
    }
}

@Composable
internal fun ReviewFoot(state: RecipesState) {
    val recipe = state.builderRecipe
    PixelButton("Review recipe", { state.reviewKey++; state.draft = recipe }, Modifier.fillMaxWidth(), accent, enabled = recipe != null, main = true)
}

@Composable
private fun FrameworkDetail(
    model: AppModel, library: CookingLibrary, state: RecipesState, framework: Framework,
    onOpenGuide: (String) -> Unit,
) {
    val data = model.baseData
    val slots = framework.slots
    val selectionFor: (String) -> FrameworkSelection = { slotId ->
        state.builderSelections[slotId] ?: FrameworkSelection(slots.first { it.id == slotId }.defaultOptionIds)
    }
    val result = remember(library, framework, state.builderSelections, data.cookingComponents) {
        CookingContent.build(library, framework.id, slots.associate { it.id to selectionFor(it.id) }, data.cookingComponents)
    }
    androidx.compose.runtime.DisposableEffect(state, result.recipe) {
        state.builderRecipe = result.recipe
        onDispose { state.builderRecipe = null }
    }
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Back", { state.openRef = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton(if (framework.id in data.cookingFavorites) "Unfavorite" else "Favorite", { model.base.toggleCookingFavorite(framework.id) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        FormHeadline(framework.title)
        Text(firstSentence(framework.summary), style = MaterialTheme.typography.bodyLarge)
        app.pokeplan.ui.theme.GroupBox {
            slots.forEachIndexed { index, slot ->
                if (index > 0) Rule()
                val sel = selectionFor(slot.id)
                val options = slot.optionIds.mapNotNull { id -> library.components.firstOrNull { it.id == id }?.let { it.id to it.title } } +
                    data.cookingComponents.filter { slot.id in it.slotIds }.map { it.id to it.name }
                val names = options.filter { it.first in sel.optionIds }.map { it.second } + sel.custom.filter(String::isNotBlank)
                val title = "${index + 1}. ${slot.title} · " + if (slot.required) "required" else "optional"
                FormDisclosure(title, slot.id in state.expandedSlots, {
                    if (!state.expandedSlots.add(slot.id)) state.expandedSlots.remove(slot.id)
                }, detail = names.joinToString().ifBlank { if (slot.required) "Choose an option" else "Skipped" }) {
                    SlotChoices(state, slot, sel, options, library, data, onOpenGuide)
                }
            }
        }
        if (result.missingSlotIds.isNotEmpty()) {
            val missing = slots.filter { it.id in result.missingSlotIds }.joinToString(", ") { it.title }
            Text("Choose something for: $missing.", style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning)
        }
        result.problems.forEach { problem -> Text(problem, style = MaterialTheme.typography.bodyMedium, color = Pixel.Warning) }
        PixelButton("Reset choices", { state.resetChoices(slots.map { it.id }.toSet()) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
        LearningLinks(library, framework.tipIds, framework.guideIds, onOpenGuide)
        NoteEditor(model, framework.id, data.cookingNotes)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SlotChoices(
    state: RecipesState, slot: app.pokeplan.base.FrameworkSlot, sel: FrameworkSelection,
    options: List<Pair<String, String>>, library: CookingLibrary, data: BaseData, onOpenGuide: (String) -> Unit,
) {
    val showCustom = slot.id in state.customFields
    val hasCustom = sel.custom.any(String::isNotBlank)
    fun select(value: FrameworkSelection) {
        state.builderSelections = state.builderSelections + (slot.id to value)
    }
    Column(Modifier.padding(vertical = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            if (!slot.required) ChoiceChip("Skip", sel.optionIds.isEmpty() && !hasCustom, {
                state.customFields.remove(slot.id)
                select(FrameworkSelection())
            }, key = accent)
            options.forEach { (id, title) ->
                val chosen = id in sel.optionIds
                ChoiceChip(title, chosen, {
                    if (slot.multiple) {
                        select(sel.copy(optionIds = if (chosen) sel.optionIds - id else sel.optionIds + id))
                    } else {
                        state.customFields.remove(slot.id)
                        select(FrameworkSelection(if (chosen && !slot.required) emptyList() else listOf(id)))
                    }
                }, key = accent)
            }
            if (slot.allowCustom) ChoiceChip(if (hasCustom) "Edit my own" else "Add my own", showCustom, {
                state.toggleCustom(slot.id)
            }, key = accent)
        }
        if (slot.allowCustom && showCustom) {
            PixelField(sel.custom.joinToString("\n"), { text ->
                val chosen = if (!slot.multiple && text.isNotBlank()) emptyList() else sel.optionIds
                select(FrameworkSelection(chosen, text.lines()))
            }, Modifier.fillMaxWidth(), label = "My own choice, one per line", singleLine = false, minLines = 1)
            if (hasCustom) {
                Text("Add quantities and instructions when you review.", style = MaterialTheme.typography.bodyMedium)
                PixelButton("Remove my entries", {
                    state.customFields.remove(slot.id)
                    select(sel.copy(custom = emptyList()))
                }, color = Pixel.InkSoft, compact = true)
            }
        }
        sel.optionIds.forEach { id ->
            val builtIn = library.components.firstOrNull { it.id == id && id in slot.optionIds }
            val mine = data.cookingComponents.firstOrNull { it.id == id && slot.id in it.slotIds }
            if (builtIn != null) key(id) {
                var open by remember { mutableStateOf(false) }
                val detail = listOf(builtIn.summary, builtIn.yield).filter(String::isNotBlank).joinToString(" ")
                FormDisclosure("Details for ${builtIn.title}", open, { open = !open }, detail = detail) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) { ComponentInfo(library, data, builtIn, onOpenGuide) }
                }
            } else if (mine != null) ComponentInfo(library, data, mine, onOpenGuide)
        }
        LearningLinks(library, slot.tipIds, slot.guideIds, onOpenGuide)
    }
}

@Composable
private fun ComponentInfo(library: CookingLibrary, data: BaseData, component: Component, onOpenGuide: (String) -> Unit) {
    if (component.yield.isNotBlank()) Text(component.yield, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    if (component.use.isNotBlank()) Text(component.use, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    if (component.ingredients.isNotEmpty()) IngredientLines(component.ingredients)
    component.steps.forEach { step -> StepLearning(library, step, onOpenGuide) }
    if (component.tipIds.isNotEmpty() || component.guideIds.isNotEmpty()) LearningLinks(library, component.tipIds, component.guideIds, onOpenGuide)
    component.substitutionIds.mapNotNull { id -> library.substitutions.firstOrNull { it.id == id } }.forEach { s ->
        key(s.id) {
            var open by remember(s.id) { mutableStateOf(false) }
            FormDisclosure("${s.ingredient} substitutes", open, { open = !open }, detail = s.use) { SubstitutionBody(s, library, onOpenGuide) }
        }
    }
    CookingContent.personalSubstitutionsFor(data.cookingSubstitutions, component.id).forEach { s ->
        key(s.id) {
            var open by remember(s.id) { mutableStateOf(false) }
            FormDisclosure("${s.ingredient} to ${s.alternative}", open, { open = !open }, detail = s.use) { PersonalSubstitutionBody(s) }
        }
    }
}

@Composable
private fun ComponentInfo(library: CookingLibrary, data: BaseData, component: PersonalComponent, onOpenGuide: (String) -> Unit) {
    if (component.ingredients.isNotEmpty()) IngredientLines(component.ingredients)
    component.steps.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
    CookingContent.personalSubstitutionsFor(data.cookingSubstitutions, component.id).forEach { s ->
        key(s.id) {
            var open by remember(s.id) { mutableStateOf(false) }
            FormDisclosure("${s.ingredient} to ${s.alternative}", open, { open = !open }, detail = s.use) { PersonalSubstitutionBody(s) }
        }
    }
}

@Composable
private fun ComponentDetailPage(
    model: AppModel, library: CookingLibrary, component: Component,
    onBack: () -> Unit, onOpenGuide: (String) -> Unit, onOpenRelated: (String) -> Unit,
) {
    val data = model.baseData
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Back", onBack, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton(if (component.id in data.cookingFavorites) "Unfavorite" else "Favorite", { model.base.toggleCookingFavorite(component.id) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        FormHeadline(component.title)
        if (component.role.isNotBlank()) Text(component.role, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        Text(component.summary, style = MaterialTheme.typography.bodyLarge)
        if (component.yield.isNotBlank()) Text(component.yield, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        if (component.use.isNotBlank()) Text(component.use, style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        if (component.ingredients.isNotEmpty()) FormGroup(title = "Ingredients") { IngredientLines(component.ingredients) }
        if (component.steps.isNotEmpty()) FormGroup(title = "Method") { component.steps.forEach { StepLearning(library, it, onOpenGuide) } }
        val subs = CookingContent.substitutionsFor(library, component.id)
        val personalSubs = CookingContent.personalSubstitutionsFor(data.cookingSubstitutions, component.id)
        if (subs.isNotEmpty() || personalSubs.isNotEmpty()) FormGroup(title = "Substitutions for this component") {
            subs.forEach { s ->
                key(s.id) {
                    var open by remember(s.id) { mutableStateOf(false) }
                    FormDisclosure("${s.ingredient} substitutes", open, { open = !open }, detail = s.use) { SubstitutionBody(s, library, onOpenGuide) }
                }
            }
            personalSubs.forEach { s ->
                key(s.id) {
                    var open by remember(s.id) { mutableStateOf(false) }
                    FormDisclosure("${s.ingredient} to ${s.alternative}", open, { open = !open }, detail = s.use) { PersonalSubstitutionBody(s) }
                }
            }
        }
        if (component.tipIds.isNotEmpty() || component.guideIds.isNotEmpty()) FormGroup(title = "Guidance") { LearningLinks(library, component.tipIds, component.guideIds, onOpenGuide) }
        NoteEditor(model, component.id, data.cookingNotes)
        RelatedList(library, component.id, onOpenRelated)
    }
}

@Composable
private fun PersonalComponentDetail(
    model: AppModel, library: CookingLibrary, state: RecipesState, component: PersonalComponent,
    onOpenGuide: (String) -> Unit, onOpenRelated: (String) -> Unit,
) {
    val data = model.baseData
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Back", { state.openRef = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton(if (component.id in data.cookingFavorites) "Unfavorite" else "Favorite", { model.base.toggleCookingFavorite(component.id) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        FormHeadline(component.name)
        if (component.summary.isNotBlank()) Text(component.summary, style = MaterialTheme.typography.bodyLarge)
        if (component.ingredients.isNotEmpty()) FormGroup(title = "Ingredients") { IngredientLines(component.ingredients) }
        if (component.steps.isNotEmpty()) FormGroup(title = "Method") { component.steps.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) } }
        val personalSubs = CookingContent.personalSubstitutionsFor(data.cookingSubstitutions, component.id)
        if (personalSubs.isNotEmpty()) FormGroup(title = "Substitutions for this component") {
            personalSubs.forEach { s -> key(s.id) { PersonalSubstitutionBody(s) } }
        }
        NoteEditor(model, component.id, data.cookingNotes)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Edit", { state.editingComponentId = component.id }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Delete", {
                val before = model.baseData
                model.base.deleteCookingComponent(component.id)
                state.openRef = null
                model.offerUndo("Deleted: component", model.base.undoTo(before))
            }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
internal fun GuideDetailPage(
    model: AppModel, library: CookingLibrary, guide: CookingGuide, onBack: () -> Unit, onOpenGuide: (String) -> Unit,
) {
    val data = model.baseData
    val uri = LocalUriHandler.current
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Back", onBack, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton(if (guide.id in data.cookingFavorites) "Unfavorite" else "Favorite", { model.base.toggleCookingFavorite(guide.id) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        FormHeadline(guide.title)
        Text(guideGroup(guide.kind), style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        Text(guide.summary, style = MaterialTheme.typography.bodyLarge)
        FormGroup {
            guide.sections.forEachIndexed { i, section ->
                if (i > 0) Rule()
                if (section.safetyLimit) {
                    Column(
                        Modifier.fillMaxWidth().clip(GroupShape).background(Pixel.Danger.copy(alpha = 0.10f).compositeOver(Pixel.Panel)).padding(Spacing.M),
                        verticalArrangement = Arrangement.spacedBy(Spacing.S),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
                            Glyph("shield", Pixel.Danger, size = Spacing.XL, description = "Safety limit")
                            Text(section.heading, style = MaterialTheme.typography.titleMedium, color = Pixel.Danger)
                        }
                        Text(section.body, style = MaterialTheme.typography.bodyLarge)
                    }
                } else Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    Text(section.heading, style = MaterialTheme.typography.titleMedium)
                    Text(section.body, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        if (guide.reviewed.isNotBlank()) Text("Reviewed ${guide.reviewed}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        if (guide.sources.isNotEmpty()) FormGroup(title = "Sources") {
            guide.sources.forEach { source ->
                PixelButton(source.title, { uri.openUri(source.url) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true, maxLines = 2)
            }
        }
        if (guide.relatedIds.isNotEmpty()) FormGroup(title = "Related") {
            guide.relatedIds.forEach { id ->
                val title = libraryTitle(library, data, id) ?: return@forEach
                RecordRow(title, "", onClick = { onOpenGuide(id) }, onClickLabel = "Open $title")
            }
        }
        NoteEditor(model, guide.id, data.cookingNotes)
    }
}

@Composable
private fun SubstitutionDetailPage(
    model: AppModel, library: CookingLibrary, substitution: Substitution, onBack: () -> Unit, onOpenGuide: (String) -> Unit,
) {
    val data = model.baseData
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Back", onBack, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton(if (substitution.id in data.cookingFavorites) "Unfavorite" else "Favorite", { model.base.toggleCookingFavorite(substitution.id) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        FormHeadline("${substitution.ingredient} substitutes")
        Text(listOf(substitution.use, "Context matters: amounts below are starting points, not guaranteed swaps.").filter { it.isNotBlank() }.joinToString(" "), style = MaterialTheme.typography.bodyLarge)
        SubstitutionBody(substitution, library, onOpenGuide)
        NoteEditor(model, substitution.id, data.cookingNotes)
    }
}

@Composable
private fun PersonalSubstitutionDetail(
    model: AppModel, library: CookingLibrary, state: RecipesState, substitution: PersonalSubstitution,
    onOpenGuide: (String) -> Unit, onOpenRelated: (String) -> Unit,
) {
    val data = model.baseData
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Back", { state.openRef = null }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton(if (substitution.id in data.cookingFavorites) "Unfavorite" else "Favorite", { model.base.toggleCookingFavorite(substitution.id) }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
        FormHeadline("${substitution.ingredient} to ${substitution.alternative}")
        PersonalSubstitutionBody(substitution)
        NoteEditor(model, substitution.id, data.cookingNotes)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Edit", { state.editingSubstitutionId = substitution.id }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton("Delete", {
                val before = model.baseData
                model.base.deleteCookingSubstitution(substitution.id)
                state.openRef = null
                model.offerUndo("Deleted: substitution", model.base.undoTo(before))
            }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
        }
    }
}

@Composable
private fun SubstitutionBody(s: Substitution, library: CookingLibrary, onOpenGuide: (String) -> Unit) {
    if (s.use.isNotBlank()) Text("Use: ${s.use}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    s.alternatives.forEach { alt ->
        Rule()
        Text(alt.name, style = MaterialTheme.typography.titleMedium)
        if (alt.amount.isNotBlank()) Text("Starting amount: ${alt.amount}", style = MaterialTheme.typography.bodyLarge)
        if (alt.changes.isNotBlank()) Text("What changes: ${alt.changes}", style = MaterialTheme.typography.bodyLarge)
        if (alt.caution.isNotBlank()) Text("Caution: ${alt.caution}", style = MaterialTheme.typography.bodyLarge, color = Pixel.Warning)
    }
    LearningLinks(library, s.tipIds, s.guideIds, onOpenGuide)
}

@Composable
private fun PersonalSubstitutionBody(s: PersonalSubstitution) {
    if (s.use.isNotBlank()) Text("Use: ${s.use}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
    Text("Replace ${s.ingredient} with ${s.alternative}.", style = MaterialTheme.typography.bodyLarge)
    if (s.amount.isNotBlank()) Text("Starting amount: ${s.amount}", style = MaterialTheme.typography.bodyLarge)
    if (s.changes.isNotBlank()) Text("What changes: ${s.changes}", style = MaterialTheme.typography.bodyLarge)
    if (s.caution.isNotBlank()) Text("Caution: ${s.caution}", style = MaterialTheme.typography.bodyLarge, color = Pixel.Warning)
}

@Composable
private fun IngredientLines(lines: List<String>) {
    lines.forEach { line -> Text(line, style = MaterialTheme.typography.bodyLarge) }
}

@Composable
internal fun LearningLinks(library: CookingLibrary?, tipIds: List<String>, guideIds: List<String>, onOpenGuide: (String) -> Unit) {
    if (library == null) return
    val tips = tipIds.mapNotNull { id -> library.tips.firstOrNull { it.id == id } }
    val safety = tips.filter { it.safety }
    val ordinary = tips.filterNot { it.safety }
    if (safety.isNotEmpty()) FormGroup(title = "Safety") {
        safety.forEach { tip ->
            Text(tip.text, style = MaterialTheme.typography.bodyLarge, color = Pixel.Danger)
            if (tip.reviewed.isNotBlank()) Text("Reviewed ${tip.reviewed}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
    val guides = guideIds.mapNotNull { id -> library.guides.firstOrNull { it.id == id } }
    if (ordinary.isNotEmpty() || guides.isNotEmpty()) {
        var open by remember(tipIds, guideIds) { mutableStateOf(false) }
        FormDisclosure("Tips and guides", open, { open = !open }) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                ordinary.forEach { tip ->
                    Text(tip.text, style = MaterialTheme.typography.bodyLarge)
                    tip.guideIds.mapNotNull { id -> library.guides.firstOrNull { it.id == id } }.forEach { g ->
                        PixelButton(g.title, { onOpenGuide(g.id) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true, maxLines = 2)
                    }
                }
                guides.forEach { g ->
                    PixelButton(g.title, { onOpenGuide(g.id) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true, maxLines = 2)
                }
            }
        }
    }
}

@Composable
internal fun StepLearning(library: CookingLibrary?, step: CookingStep, onOpenGuide: (String) -> Unit) {
    Text(step.text, style = MaterialTheme.typography.bodyLarge)
    StepGuidance(library, step.text, step.tipIds, step.guideIds, onOpenGuide)
}

@Composable
internal fun StepGuidance(
    library: CookingLibrary?, recipeStep: String, tipIds: List<String>, guideIds: List<String>,
    onOpenGuide: (String) -> Unit, storedSafety: List<RecipeSafety> = emptyList(),
) {
    val tips = library?.let { lib -> tipIds.mapNotNull { id -> lib.tips.firstOrNull { it.id == id } } }.orEmpty()
    val safety = storedSafety + tips.filter { it.safety }.filter { tip -> storedSafety.none { it.text == tip.text } }
        .map { RecipeSafety(it.text, it.source, it.reviewed) }
    safety.forEach { note -> SafetyNote(safetyMessage(recipeStep, note.text)) }
    if (library == null) return
    val ordinary = tips.filterNot { it.safety }
    val guides = guideIds.mapNotNull { id -> library.guides.firstOrNull { it.id == id } }
    if (ordinary.isNotEmpty() || guides.isNotEmpty()) {
        var open by remember(recipeStep, tipIds, guideIds) { mutableStateOf(false) }
        FormDisclosure("Tips and guides for this step", open, { open = !open }) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                ordinary.forEach { tip -> Text(tip.text, style = MaterialTheme.typography.bodyLarge) }
                guides.forEach { g -> PixelButton(g.title, { onOpenGuide(g.id) }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true, maxLines = 2) }
            }
        }
    }
}

@Composable
internal fun RecipeContext(library: CookingLibrary?, r: Recipe, data: BaseData, onOpenGuide: (String) -> Unit) {
    if (r.frameworkId.isBlank() && r.componentIds.isEmpty() && r.learning.isEmpty() && r.safety.isEmpty()) return
    val framework = library?.frameworks?.firstOrNull { it.id == r.frameworkId }
    val components = r.componentIds.mapNotNull { id -> library?.components?.firstOrNull { it.id == id } }
    val personalNames = r.componentIds.mapNotNull { id -> data.cookingComponents.firstOrNull { it.id == id }?.name }
    val tipIds = (framework?.tipIds.orEmpty() + components.flatMap { it.tipIds }).distinct()
    val guideIds = (framework?.guideIds.orEmpty() + components.flatMap { it.guideIds }).distinct()
    if (r.frameworkId.isNotBlank() || r.componentIds.isNotEmpty() || r.learning.isNotEmpty()) FormGroup(title = "From the Cooking Library") {
        val names = listOfNotNull(framework?.title, *components.map { it.title }.toTypedArray(), *personalNames.toTypedArray())
        Text(
            if (names.isNotEmpty()) "Adapted from ${names.joinToString(", ")}. Your saved recipe is a separate copy."
            else "Adapted from a Cooking Library framework. Your saved recipe is a separate copy.",
            style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft,
        )
    }
    if (r.safety.isNotEmpty()) FormGroup(title = "Safety") {
        r.safety.forEach { note ->
            SafetyNote(note.text)
            if (note.reviewed.isNotBlank()) Text("Reviewed ${note.reviewed}", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
        }
    }
    LearningLinks(library, tipIds, guideIds, onOpenGuide)
}

internal fun safetyMessage(step: String, note: String): String = when {
    step.endsWith("reaches 74°C (165°F).") &&
        note == "Safety limit: cook chicken until the thickest part reaches 74°C (165°F). Colour alone is not a reliable guide." ->
        "Check the thickest part with a food thermometer. Colour alone is not a reliable guide."
    step.endsWith("the centre reaches 71°C (160°F).") &&
        note == "Safety limit: cook ground beef patties until the centre reaches 71°C (160°F)." ->
        "Check the centre of the patty with a food thermometer."
    else -> note
}

@Composable
internal fun SafetyNote(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(GroupShape).background(Pixel.Danger.copy(alpha = 0.10f).compositeOver(Pixel.Panel)).padding(horizontal = Spacing.M, vertical = Spacing.S),
        horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph("shield", Pixel.Danger, size = Spacing.XL, description = "Safety limit")
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Pixel.Danger)
    }
}

@Composable
private fun RelatedList(library: CookingLibrary, id: String, onOpenRelated: (String) -> Unit) {
    val related = library.guides.filter { id in it.relatedIds }.map { it.id to it.title } +
        library.components.filter { id in it.guideIds }.map { it.id to it.title }
    val unique = related.distinctBy { it.first }
    if (unique.isNotEmpty()) FormGroup(title = "Related") {
        unique.forEach { (rid, title) ->
            if (rid == id) return@forEach
            RecordRow(title, "", onClick = { onOpenRelated(rid) }, onClickLabel = "Open $title")
        }
    }
}

@Composable
private fun NoteEditor(model: AppModel, targetId: String, notes: List<CookingNote>) {
    val existing = notes.firstOrNull { it.targetId == targetId }?.text.orEmpty()
    var editing by remember(targetId) { mutableStateOf(false) }
    var text by remember(targetId, existing) { mutableStateOf(existing) }
    if (editing) {
        FormGroup(title = "My note") {
            PixelField(text, { text = it.take(CookingPersonalRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Personal note", minLines = 2, long = true)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                PixelButton("Save note", { model.base.setCookingNote(targetId, text); editing = false }, Modifier.weight(1f), accent, compact = true, main = true)
                PixelButton("Cancel", { text = existing; editing = false }, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            }
        }
    } else {
        if (existing.isNotBlank()) FormGroup(title = "My note") { Text(existing, style = MaterialTheme.typography.bodyLarge) }
        PixelButton(if (existing.isBlank()) "Add my note" else "Edit my note", { editing = true }, Modifier.fillMaxWidth(), Pixel.InkSoft, compact = true)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonalComponentForm(model: AppModel, library: CookingLibrary, start: PersonalComponent?, onSaved: (String) -> Unit, onCancel: () -> Unit) {
    val data = model.baseData
    var name by remember(start?.id) { mutableStateOf(start?.name.orEmpty()) }
    var summary by remember(start?.id) { mutableStateOf(start?.summary.orEmpty()) }
    var slotIds by remember(start?.id) { mutableStateOf(start?.slotIds.orEmpty()) }
    var ingredients by remember(start?.id) { mutableStateOf(start?.ingredients.orEmpty().joinToString("\n")) }
    var steps by remember(start?.id) { mutableStateOf(start?.steps.orEmpty().joinToString("\n")) }
    var message by remember { mutableStateOf<String?>(null) }
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        FormHeadline(if (start == null) "New component" else "Edit component")
        FormGroup {
            PixelField(name, { name = it.take(RecipeRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Component name", singleLine = true)
            PixelField(summary, { summary = it.take(BaseRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Summary, optional", minLines = 2, long = true)
        }
        FormGroup(title = "Works in") {
            Text("Choose the framework slots where this component can be picked.", style = MaterialTheme.typography.bodyMedium, color = Pixel.InkSoft)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                library.frameworks.forEach { f ->
                    f.slots.forEach { slot ->
                        val id = slot.id
                        ChoiceChip("${f.title}: ${slot.title}", id in slotIds, {
                            slotIds = if (id in slotIds) slotIds - id else slotIds + id
                        }, key = accent)
                    }
                }
            }
        }
        FormGroup {
            PixelField(ingredients, { ingredients = it }, Modifier.fillMaxWidth(), label = "Ingredients, one per line", minLines = 3, long = true)
            PixelField(steps, { steps = it }, Modifier.fillMaxWidth(), label = "Steps, one per line", minLines = 3, long = true)
        }
        message?.let { Report(model, it, NoticeTone.WARNING) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Cancel", onCancel, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton(if (start == null) "Add component" else "Save", {
                val draft = (start ?: PersonalComponent("", "")).copy(
                    name = name, summary = summary, slotIds = slotIds,
                    ingredients = CookingPersonalRules.ingredientLines(ingredients), steps = CookingPersonalRules.stepLines(steps),
                )
                val out = if (start == null) model.base.addCookingComponent(draft) else model.base.updateCookingComponent(draft)
                val saved = out.record
                if (saved == null) message = model.warned(out.refused ?: "Could not save. Try again.") else { model.saved(); onSaved(saved.id) }
            }, Modifier.weight(1f), accent, enabled = name.isNotBlank(), compact = true, main = true)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonalSubstitutionForm(model: AppModel, library: CookingLibrary, start: PersonalSubstitution?, onSaved: (String) -> Unit, onCancel: () -> Unit) {
    val data = model.baseData
    var ingredient by remember(start?.id) { mutableStateOf(start?.ingredient.orEmpty()) }
    var use by remember(start?.id) { mutableStateOf(start?.use.orEmpty()) }
    var targetIds by remember(start?.id) { mutableStateOf(start?.targetIds.orEmpty()) }
    var alternative by remember(start?.id) { mutableStateOf(start?.alternative.orEmpty()) }
    var amount by remember(start?.id) { mutableStateOf(start?.amount.orEmpty()) }
    var changes by remember(start?.id) { mutableStateOf(start?.changes.orEmpty()) }
    var caution by remember(start?.id) { mutableStateOf(start?.caution.orEmpty()) }
    var message by remember { mutableStateOf<String?>(null) }
    FormStack(Modifier.padding(bottom = Spacing.S)) {
        FormHeadline(if (start == null) "New substitution" else "Edit substitution")
        FormGroup {
            PixelField(ingredient, { ingredient = it.take(RecipeRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Ingredient to replace", singleLine = true)
            PixelField(alternative, { alternative = it.take(RecipeRules.NAME_MAX) }, Modifier.fillMaxWidth(), label = "Use instead", singleLine = true)
            PixelField(amount, { amount = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Starting amount, optional", singleLine = true)
            PixelField(use, { use = it.take(BaseRules.TITLE_MAX) }, Modifier.fillMaxWidth(), label = "Where it works, optional", singleLine = true)
        }
        FormGroup(title = "Show on these components") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                library.components.forEach { c ->
                    ChoiceChip(c.title, c.id in targetIds, { targetIds = if (c.id in targetIds) targetIds - c.id else targetIds + c.id }, key = accent)
                }
                data.cookingComponents.forEach { c ->
                    ChoiceChip(c.name, c.id in targetIds, { targetIds = if (c.id in targetIds) targetIds - c.id else targetIds + c.id }, key = accent)
                }
            }
        }
        FormGroup {
            PixelField(changes, { changes = it.take(BaseRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "What changes in flavour or texture", minLines = 2, long = true)
            PixelField(caution, { caution = it.take(BaseRules.NOTE_MAX) }, Modifier.fillMaxWidth(), label = "Caution, optional", minLines = 2, long = true)
        }
        message?.let { Report(model, it, NoticeTone.WARNING) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            PixelButton("Cancel", onCancel, Modifier.weight(1f), Pixel.InkSoft, compact = true)
            PixelButton(if (start == null) "Add substitution" else "Save", {
                val draft = (start ?: PersonalSubstitution("", "", alternative = "")).copy(
                    ingredient = ingredient, use = use, targetIds = targetIds, alternative = alternative, amount = amount, changes = changes, caution = caution,
                )
                val out = if (start == null) model.base.addCookingSubstitution(draft) else model.base.updateCookingSubstitution(draft)
                val saved = out.record
                if (saved == null) message = model.warned(out.refused ?: "Could not save. Try again.") else { model.saved(); onSaved(saved.id) }
            }, Modifier.weight(1f), accent, enabled = ingredient.isNotBlank() && alternative.isNotBlank(), compact = true, main = true)
        }
    }
}
