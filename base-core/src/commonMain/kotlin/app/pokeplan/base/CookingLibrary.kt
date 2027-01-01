package app.pokeplan.base

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class GuideKind(val label: String) {
    TECHNIQUE("Technique"), INGREDIENT("Ingredient guide"), FUNDAMENTAL("Fundamental"),
    TROUBLESHOOTING("Troubleshooting"), SAFETY("Food safety"),
}

@Serializable
data class CookingSource(val title: String, val url: String, val reviewed: String)

@Serializable
data class GuideSection(val heading: String, val body: String, val safetyLimit: Boolean = false)

@Serializable
data class CookingGuide(
    val id: String,
    val title: String,
    val kind: GuideKind,
    val summary: String,
    val aliases: List<String> = emptyList(),
    val keywords: List<String> = emptyList(),
    val sections: List<GuideSection> = emptyList(),
    val relatedIds: List<String> = emptyList(),
    val sources: List<CookingSource> = emptyList(),
    val reviewed: String = "",
)

@Serializable
data class CookingTip(
    val id: String,
    val text: String,
    val safety: Boolean = false,
    val guideIds: List<String> = emptyList(),
    val source: String = "",
    val reviewed: String = "",
)

@Serializable
data class CookingStep(
    val text: String,
    val tipIds: List<String> = emptyList(),
    val guideIds: List<String> = emptyList(),
)

@Serializable
data class SubstitutionOption(
    val name: String,
    val amount: String = "",
    val changes: String = "",
    val caution: String = "",
)

@Serializable
data class Substitution(
    val id: String,
    val ingredient: String,
    val targets: List<String> = emptyList(),
    val use: String = "",
    val alternatives: List<SubstitutionOption> = emptyList(),
    val tipIds: List<String> = emptyList(),
    val guideIds: List<String> = emptyList(),
)

@Serializable
data class Component(
    val id: String,
    val title: String,
    val role: String = "",
    val summary: String = "",
    val yield: String = "",
    val use: String = "",
    val aliases: List<String> = emptyList(),
    val keywords: List<String> = emptyList(),
    val ingredients: List<String> = emptyList(),
    val steps: List<CookingStep> = emptyList(),
    val tipIds: List<String> = emptyList(),
    val guideIds: List<String> = emptyList(),
    val substitutionIds: List<String> = emptyList(),
)

@Serializable
data class FrameworkSlot(
    val id: String,
    val title: String,
    val required: Boolean = true,
    val multiple: Boolean = false,
    val allowCustom: Boolean = true,
    val defaultOptionIds: List<String> = emptyList(),
    val optionIds: List<String> = emptyList(),
    val tipIds: List<String> = emptyList(),
    val guideIds: List<String> = emptyList(),
)

@Serializable
data class Framework(
    val id: String,
    val title: String,
    val category: String = "",
    val summary: String,
    val aliases: List<String> = emptyList(),
    val keywords: List<String> = emptyList(),
    val slots: List<FrameworkSlot> = emptyList(),
    val orderSlotIds: List<String> = emptyList(),
    val steps: List<CookingStep> = emptyList(),
    val assemblySteps: List<CookingStep> = emptyList(),
    val tipIds: List<String> = emptyList(),
    val guideIds: List<String> = emptyList(),
)

@Serializable
data class CookingLibrary(
    val version: Int = 1,
    val contentVersion: String = "",
    val frameworks: List<Framework> = emptyList(),
    val components: List<Component> = emptyList(),
    val guides: List<CookingGuide> = emptyList(),
    val substitutions: List<Substitution> = emptyList(),
    val tips: List<CookingTip> = emptyList(),
)

@Serializable
data class RecipeSafety(val text: String, val source: String = "", val reviewed: String = "")

@Serializable
data class RecipeLearning(
    val step: String,
    val occurrence: Int = 0,
    val tipIds: List<String> = emptyList(),
    val guideIds: List<String> = emptyList(),
    val safety: List<RecipeSafety> = emptyList(),
)

@Serializable
data class PersonalComponent(
    val id: String,
    val name: String,
    val summary: String = "",
    val slotIds: List<String> = emptyList(),
    val ingredients: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val createdMillis: Long = 0,
    val updatedMillis: Long = 0,
)

@Serializable
data class PersonalSubstitution(
    val id: String,
    val ingredient: String,
    val use: String = "",
    val targetIds: List<String> = emptyList(),
    val alternative: String,
    val amount: String = "",
    val changes: String = "",
    val caution: String = "",
    val createdMillis: Long = 0,
    val updatedMillis: Long = 0,
)

@Serializable
data class CookingNote(val targetId: String, val text: String, val updatedMillis: Long = 0)

enum class LibraryHitKind(val label: String) {
    FRAMEWORK("Framework"), COMPONENT("Component"), GUIDE("Learn"), SUBSTITUTION("Substitution"),
    PERSONAL_COMPONENT("My component"), PERSONAL_SUBSTITUTION("My substitution"),
}

data class LibraryHit(val kind: LibraryHitKind, val id: String, val title: String, val detail: String)

data class FrameworkSelection(val optionIds: List<String> = emptyList(), val custom: List<String> = emptyList())

data class FrameworkBuild(
    val recipe: Recipe? = null,
    val missingSlotIds: List<String> = emptyList(),
    val problems: List<String> = emptyList(),
)

object CookingContent {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    fun decode(text: String): CookingLibrary = json.decodeFromString<CookingLibrary>(text)

    fun encode(library: CookingLibrary): String = json.encodeToString(library)

    fun validate(library: CookingLibrary): List<String> {
        val problems = mutableListOf<String>()
        val allIds = mutableListOf<String>()
        fun id(kind: String, value: String) {
            if (value.isBlank()) problems += "$kind has a blank id"
            if (value in allIds) problems += "Duplicate id: $value"
            allIds += value
        }
        library.frameworks.forEach { id("framework", it.id) }
        library.components.forEach { id("component", it.id) }
        library.guides.forEach { id("guide", it.id) }
        library.substitutions.forEach { id("substitution", it.id) }
        library.tips.forEach { id("tip", it.id) }

        val components = library.components.map { it.id }.toSet()
        val guides = library.guides.map { it.id }.toSet()
        val substitutions = library.substitutions.map { it.id }.toSet()
        val tips = library.tips.map { it.id }.toSet()
        fun links(label: String, targets: List<String>, known: Set<String>) {
            targets.filterNot { it in known }.forEach { problems += "$label links to missing $it" }
        }
        library.frameworks.forEach { f ->
            links("Framework ${f.id}", f.guideIds, guides)
            links("Framework ${f.id}", f.tipIds, tips)
            f.steps.forEach { links("Step in ${f.id}", it.guideIds, guides); links("Step in ${f.id}", it.tipIds, tips) }
            f.assemblySteps.forEach { links("Step in ${f.id}", it.guideIds, guides); links("Step in ${f.id}", it.tipIds, tips) }
            f.orderSlotIds.filterNot { id -> f.slots.any { it.id == id } }.forEach { problems += "Framework ${f.id} orders missing slot $it" }
            f.slots.forEach { s ->
                links("Slot ${s.id}", s.optionIds, components)
                links("Slot ${s.id}", s.guideIds, guides)
                links("Slot ${s.id}", s.tipIds, tips)
            }
        }
        library.components.forEach { c ->
            links("Component ${c.id}", c.guideIds, guides)
            links("Component ${c.id}", c.tipIds, tips)
            links("Component ${c.id}", c.substitutionIds, substitutions)
            c.steps.forEach { links("Step in ${c.id}", it.guideIds, guides); links("Step in ${c.id}", it.tipIds, tips) }
        }
        library.guides.forEach { links("Guide ${it.id}", it.relatedIds, allIds.toSet()) }
        library.substitutions.forEach {
            links("Substitution ${it.id}", it.targets, components)
            links("Substitution ${it.id}", it.guideIds, guides)
            links("Substitution ${it.id}", it.tipIds, tips)
        }
        library.tips.forEach { links("Tip ${it.id}", it.guideIds, guides) }
        library.guides.filter { it.kind == GuideKind.SAFETY || it.sections.any { s -> s.safetyLimit } }.forEach {
            if (it.sources.isEmpty()) problems += "Safety guide ${it.id} has no source"
            if (it.reviewed.isBlank()) problems += "Safety guide ${it.id} has no review date"
        }
        return problems
    }

    private fun tokens(query: String): List<String> = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }

    private fun matches(query: String, vararg fields: String): Boolean {
        val words = tokens(query)
        if (words.isEmpty()) return false
        val text = fields.joinToString(" ").lowercase()
        return words.all { it in text }
    }

    fun matches(query: String, recipe: Recipe): Boolean = matches(
        query, recipe.name, recipe.category, recipe.note, recipe.source, recipe.ingredients.joinToString(" "), recipe.steps.joinToString(" "),
    )

    fun search(library: CookingLibrary, query: String): List<LibraryHit> {
        if (tokens(query).isEmpty()) return emptyList()
        val components = library.components.associateBy { it.id }
        val hits = mutableListOf<LibraryHit>()
        library.frameworks.filter {
            matches(query, it.title, it.summary, it.aliases.joinToString(" "), it.keywords.joinToString(" "), it.category)
        }.forEach { f ->
            hits += LibraryHit(LibraryHitKind.FRAMEWORK, f.id, f.title, f.summary)
        }
        library.components.filter { c ->
            val substitutionWords = library.substitutions.filter { s -> s.targets.contains(c.id) || c.substitutionIds.contains(s.id) }
                .flatMap { s -> listOf(s.ingredient, s.use) + s.alternatives.map { it.name + " " + it.changes } }.joinToString(" ")
            matches(
                query, c.title, c.summary, c.role, c.aliases.joinToString(" "), c.keywords.joinToString(" "),
                c.ingredients.joinToString(" "), c.steps.joinToString(" ") { it.text }, substitutionWords,
            )
        }.forEach { c -> hits += LibraryHit(LibraryHitKind.COMPONENT, c.id, c.title, listOf(c.role, c.summary).filter { it.isNotBlank() }.joinToString(", ")) }
        library.guides.filter { g ->
            matches(
                query, g.title, g.summary, g.kind.label, g.aliases.joinToString(" "), g.keywords.joinToString(" "),
                g.sections.joinToString(" ") { it.heading + " " + it.body },
            )
        }.forEach { g -> hits += LibraryHit(LibraryHitKind.GUIDE, g.id, g.title, g.summary) }
        library.substitutions.filter { s ->
            val substituteWord = "substitute substitution replacement"
            matches(
                query, s.ingredient, s.use, substituteWord,
                s.alternatives.joinToString(" ") { listOf(it.name, it.amount, it.changes, it.caution).joinToString(" ") },
            )
        }.forEach { s ->
            val targets = s.targets.mapNotNull { components[it]?.title }.joinToString(", ")
            hits += LibraryHit(LibraryHitKind.SUBSTITUTION, s.id, "${s.ingredient} substitutes", listOf(s.use, targets).filter { it.isNotBlank() }.joinToString(", "))
        }
        return hits
    }

    fun searchPersonal(data: BaseData, query: String): List<LibraryHit> {
        if (tokens(query).isEmpty()) return emptyList()
        val hits = mutableListOf<LibraryHit>()
        data.cookingComponents.filter { c ->
            matches(query, c.name, c.summary, c.ingredients.joinToString(" "), c.steps.joinToString(" "))
        }.forEach { c -> hits += LibraryHit(LibraryHitKind.PERSONAL_COMPONENT, c.id, c.name, c.summary.ifBlank { "My component" }) }
        data.cookingSubstitutions.filter { s ->
            matches(
                query, s.ingredient, s.use, s.alternative, s.changes, s.caution, "substitute substitution replacement",
                s.targetIds.joinToString(" ") { id -> data.cookingComponents.firstOrNull { it.id == id }?.name.orEmpty() },
            )
        }.forEach { s ->
            hits += LibraryHit(LibraryHitKind.PERSONAL_SUBSTITUTION, s.id, "${s.ingredient} to ${s.alternative}", s.changes.ifBlank { "My substitution" })
        }
        return hits
    }

    fun guideMatches(library: CookingLibrary, guideId: String, query: String): Boolean {
        val g = library.guides.firstOrNull { it.id == guideId } ?: return false
        return matches(
            query, g.title, g.summary, g.kind.label, g.aliases.joinToString(" "), g.keywords.joinToString(" "),
            g.sections.joinToString(" ") { it.heading + " " + it.body },
        )
    }

    fun substitutionsFor(library: CookingLibrary, componentId: String, personal: List<PersonalSubstitution> = emptyList()): List<Substitution> =
        library.substitutions.filter { componentId in it.targets || library.components.firstOrNull { c -> c.id == componentId }?.substitutionIds?.contains(it.id) == true }

    fun personalSubstitutionsFor(personal: List<PersonalSubstitution>, componentId: String): List<PersonalSubstitution> =
        personal.filter { componentId in it.targetIds }

    fun build(
        library: CookingLibrary,
        frameworkId: String,
        selections: Map<String, FrameworkSelection>,
        personalComponents: List<PersonalComponent> = emptyList(),
    ): FrameworkBuild {
        val framework = library.frameworks.firstOrNull { it.id == frameworkId } ?: return FrameworkBuild()
        val components = library.components.associateBy { it.id }
        val personal = personalComponents.associateBy { it.id }
        val tips = library.tips.associateBy { it.id }
        fun resolved(slot: FrameworkSlot, id: String): Boolean =
            components[id] != null && id in slot.optionIds || personal[id]?.let { id in slot.optionIds || slot.id in it.slotIds } == true
        fun customLines(slot: FrameworkSlot, choice: FrameworkSelection): List<String> =
            if (slot.allowCustom) choice.custom.map { it.trim() }.filter { it.isNotEmpty() } else emptyList()
        val missing = framework.slots.filter { slot ->
            if (!slot.required) return@filter false
            val choice = selections[slot.id] ?: FrameworkSelection()
            val custom = customLines(slot, choice)
            if (!slot.multiple && custom.isNotEmpty()) return@filter false
            choice.optionIds.none { resolved(slot, it) } && custom.isEmpty()
        }.map { it.id }
        if (missing.isNotEmpty()) return FrameworkBuild(missingSlotIds = missing)

        val ingredients = mutableListOf<String>()
        val steps = mutableListOf<String>()
        val learning = mutableListOf<RecipeLearning>()
        val used = mutableListOf<String>()
        val occurrences = mutableMapOf<String, Int>()
        val safetyByText = linkedMapOf<String, RecipeSafety>()
        val yieldNotes = mutableListOf<String>()
        fun safetyFor(step: CookingStep): List<RecipeSafety> =
            step.tipIds.mapNotNull { tips[it] }.filter { it.safety }.map { RecipeSafety(it.text, it.source, it.reviewed) }.distinctBy { it.text }
        fun addStep(step: CookingStep) {
            val text = step.text.trim()
            if (text.isEmpty()) return
            val occurrence = occurrences[text] ?: 0
            occurrences[text] = occurrence + 1
            steps += text
            val safety = safetyFor(step)
            safety.forEach { safetyByText.putIfAbsent(it.text, it) }
            learning += RecipeLearning(text, occurrence, step.tipIds, step.guideIds, safety)
        }
        framework.steps.forEach(::addStep)
        val orderedSlots = framework.orderSlotIds.mapNotNull { id -> framework.slots.firstOrNull { it.id == id } } +
            framework.slots.filter { it.id !in framework.orderSlotIds }
        for (slot in orderedSlots) {
            val choice = selections[slot.id] ?: continue
            val custom = customLines(slot, choice)
            val picked = when {
                !slot.multiple && custom.isNotEmpty() -> emptyList()
                slot.multiple -> choice.optionIds.distinct()
                else -> choice.optionIds.take(1)
            }
            for (id in picked) {
                if (!resolved(slot, id)) continue
                val builtIn = components[id]?.takeIf { id in slot.optionIds }
                if (builtIn != null) {
                    if (builtIn.id !in used) {
                        used += builtIn.id
                        if (builtIn.yield.isNotBlank() || builtIn.use.isNotBlank()) {
                            yieldNotes += listOf(builtIn.title, builtIn.yield, builtIn.use).filter { it.isNotBlank() }.joinToString(": ")
                        }
                    }
                    ingredients += builtIn.ingredients
                    builtIn.tipIds.mapNotNull { tips[it] }.filter { it.safety }.forEach { safetyByText.putIfAbsent(it.text, RecipeSafety(it.text, it.source, it.reviewed)) }
                    builtIn.steps.forEach(::addStep)
                } else {
                    val mine = personal[id]?.takeIf { id in slot.optionIds || slot.id in it.slotIds }
                    if (mine != null) {
                        if (mine.id !in used) used += mine.id
                        ingredients += mine.ingredients
                        mine.steps.forEach { addStep(CookingStep(it)) }
                    }
                }
            }
            custom.forEach { ingredients += it }
        }
        framework.assemblySteps.forEach(::addStep)
        framework.tipIds.mapNotNull { tips[it] }.filter { it.safety }.forEach { safetyByText.putIfAbsent(it.text, RecipeSafety(it.text, it.source, it.reviewed)) }
        val rawIngredients = ingredients.map { it.trim() }.filter { it.isNotEmpty() }
        val rawSteps = steps.map { it.trim() }.filter { it.isNotEmpty() }
        val problems = mutableListOf<String>()
        if (rawIngredients.size > RecipeRules.INGREDIENTS_MAX) problems += "This recipe has more than ${RecipeRules.INGREDIENTS_MAX} ingredient lines. Remove a component or shorten your own entries."
        if (rawSteps.size > RecipeRules.STEPS_MAX) problems += "This recipe has more than ${RecipeRules.STEPS_MAX} steps. Remove a component and try again."
        if (rawIngredients.any { it.length > RecipeRules.INGREDIENT_MAX }) problems += "An ingredient line is longer than ${RecipeRules.INGREDIENT_MAX} characters. Shorten it before saving."
        if (rawSteps.any { it.length > RecipeRules.STEP_MAX }) problems += "A step is longer than ${RecipeRules.STEP_MAX} characters. Shorten it before saving."
        val note = yieldNotes.joinToString("\n")
        if (note.length > BaseRules.NOTE_MAX) problems += "The component notes are too long. Remove a component and try again."
        if (problems.isNotEmpty()) return FrameworkBuild(problems = problems)
        val cleanLearning = learning.filter { it.tipIds.isNotEmpty() || it.guideIds.isNotEmpty() || it.safety.isNotEmpty() }
        val stepSafety = cleanLearning.flatMap { it.safety }.map { it.text }.toSet()
        val recipeSafety = safetyByText.values.filter { it.text !in stepSafety }
        return FrameworkBuild(
            recipe = Recipe(
                id = "",
                name = framework.title,
                category = framework.category,
                ingredients = rawIngredients,
                steps = rawSteps,
                note = note,
                frameworkId = framework.id,
                componentIds = used,
                learning = cleanLearning,
                safety = recipeSafety,
            ),
        )
    }
}
