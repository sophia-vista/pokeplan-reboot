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
enum class MeatState(val label: String) {
    COOKED("Fully cooked"), CHICKEN("Chicken"), GROUND_BEEF("Ground beef"), OTHER_RAW("Other raw meat"),
}

object CookingTypes {
    val FIXED = listOf("Aromatics", "Protein", "Liquid", "Slow add-in", "Quick greens", "Vegetable", "Topping", "Sauce", "Base")

    fun of(role: String): String = when (role) {
        "Patty", "Chicken preparation" -> "Protein"
        "Bun or base" -> "Base"
        else -> role
    }
}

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
    val servings: Int? = null,
    val batch: List<String> = emptyList(),
    val meat: MeatState = MeatState.COOKED,
    val personal: Boolean = false,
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
    val step: String = "",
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
    val checkBeforeSlotId: String = "",
    val personal: Boolean = false,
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
    val type: String = "",
    val servings: Int? = null,
    val batch: List<String>? = null,
    val meat: MeatState = MeatState.COOKED,
) {
    val batchLines: List<String> get() = batch ?: if (type == "Sauce") ingredients else emptyList()
}

@Serializable
data class PersonalSlot(
    val id: String,
    val name: String,
    val types: List<String> = emptyList(),
    val multiple: Boolean = false,
    val required: Boolean = true,
    val step: String = "",
)

@Serializable
data class PersonalFramework(
    val id: String,
    val name: String,
    val slots: List<PersonalSlot> = emptyList(),
    val checkBeforeSlotId: String = "",
    val finalSteps: List<String> = emptyList(),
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
    FRAMEWORK("Framework"), COMPONENT("Part"), GUIDE("Learn"), SUBSTITUTION("Substitution"),
    PERSONAL_COMPONENT("My part"), PERSONAL_SUBSTITUTION("My substitution"),
}

data class LibraryHit(val kind: LibraryHitKind, val id: String, val title: String, val detail: String)

data class FrameworkSelection(val optionIds: List<String> = emptyList(), val custom: List<String> = emptyList())

data class FrameworkBuild(
    val recipe: Recipe? = null,
    val missingSlotIds: List<String> = emptyList(),
    val problems: List<String> = emptyList(),
    val checks: List<String> = emptyList(),
    val stepsStateAmounts: Boolean = false,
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
        data.cookingFrameworks.filter { f ->
            matches(query, f.name, f.slots.joinToString(" ") { it.name })
        }.forEach { f -> hits += LibraryHit(LibraryHitKind.FRAMEWORK, f.id, f.name, "My framework") }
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

    fun withPersonal(
        library: CookingLibrary,
        components: List<PersonalComponent>,
        frameworks: List<PersonalFramework> = emptyList(),
    ): CookingLibrary {
        val known = library.components.map { it.id }.toSet()
        val mine = components.filter { it.id !in known }.map { c ->
            Component(
                id = c.id, title = c.name, role = c.type, summary = c.summary, ingredients = c.ingredients,
                steps = c.steps.map { CookingStep(it) }, servings = c.servings, batch = c.batchLines, meat = c.meat, personal = true,
            )
        }
        val all = library.components + mine
        val typeById = all.associate { it.id to CookingTypes.of(it.role) }
        val builtIn = library.frameworks.map { f ->
            if (f.personal) f else f.copy(slots = f.slots.map { slot ->
                val types = slot.optionIds.mapNotNull { typeById[it] }.toSet()
                val extra = components.filter { slot.id in it.slotIds || it.type.isNotBlank() && it.type in types }.map { it.id }
                slot.copy(optionIds = (slot.optionIds + extra).distinct())
            })
        }
        val knownFrameworks = builtIn.map { it.id }.toSet()
        val own = frameworks.filter { it.id !in knownFrameworks }.map { f ->
            Framework(
                id = f.id, title = f.name, summary = "", personal = true,
                slots = f.slots.map { slot ->
                    FrameworkSlot(
                        slot.id, slot.name, required = slot.required, multiple = slot.multiple, allowCustom = false,
                        optionIds = all.filter { typeById[it.id] in slot.types }.map { it.id }, step = slot.step,
                    )
                },
                assemblySteps = f.finalSteps.map { CookingStep(it) }, checkBeforeSlotId = f.checkBeforeSlotId,
            )
        }
        return library.copy(frameworks = builtIn + own, components = all)
    }

    private val PER = Regex("""\s+per (?:(\d+) )?(?:servings?|bun)\b""", RegexOption.IGNORE_CASE)
    private val STATED_AMOUNT = Regex("""\d\s*(?:g|kg|ml|l|cups?|tbsp|tsp)\b""", RegexOption.IGNORE_CASE)

    private class Line(val text: String, val fixed: Boolean)

    private fun scaledLines(c: Component, servings: Int?): List<Line> {
        if (servings == null) return c.ingredients.map { Line(it, false) }
        if (c.personal) return c.ingredients.map { line ->
            val fixed = line in c.batch
            Line(if (fixed) line else RecipeRules.scaleLine(line, c.servings, servings), fixed || c.servings == null)
        }
        if (c.yield.isNotBlank()) return c.ingredients.map { Line(it, true) }
        val from = c.ingredients.firstNotNullOfOrNull { PER.find(it)?.groupValues?.get(1)?.toIntOrNull() } ?: 1
        return c.ingredients.map { Line(RecipeRules.scaleLine(PER.replace(it, ""), from, servings), false) }
    }

    private fun meatCheck(c: Component): CookingStep = when (c.meat) {
        MeatState.CHICKEN -> CookingStep("Cook until the thickest part of the chicken reaches 74°C (165°F).", tipIds = listOf("tip.chicken-doneness"))
        MeatState.GROUND_BEEF -> CookingStep("Cook the ground beef until the centre reaches 71°C (160°F).", tipIds = listOf("tip.beef-doneness"))
        else -> CookingStep("Cook ${c.title} right through before going on. The app has no sourced temperature for it.")
    }

    fun build(
        library: CookingLibrary,
        frameworkId: String,
        selections: Map<String, FrameworkSelection>,
        personalComponents: List<PersonalComponent> = emptyList(),
        personalFrameworks: List<PersonalFramework> = emptyList(),
        servings: Int? = null,
    ): FrameworkBuild {
        val all = withPersonal(library, personalComponents, personalFrameworks)
        val framework = all.frameworks.firstOrNull { it.id == frameworkId } ?: return FrameworkBuild()
        val components = all.components.associateBy { it.id }
        val tips = all.tips.associateBy { it.id }
        fun resolved(slot: FrameworkSlot, id: String): Boolean = components[id] != null && id in slot.optionIds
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

        val ingredients = mutableListOf<Line>()
        val cookingSteps = mutableListOf<CookingStep>()
        val used = mutableListOf<String>()
        val safetyByText = linkedMapOf<String, RecipeSafety>()
        val yieldNotes = mutableListOf<String>()
        val raw = mutableListOf<Component>()
        var checkAt: Int? = null
        var afterRaw = 0
        var rescaled = false
        fun safetyOf(ids: List<String>): List<RecipeSafety> =
            ids.mapNotNull { tips[it] }.filter { it.safety }.map { RecipeSafety(it.text, it.source, it.reviewed) }.distinctBy { it.text }
        cookingSteps += framework.steps
        val orderedSlots = framework.orderSlotIds.mapNotNull { id -> framework.slots.firstOrNull { it.id == id } } +
            framework.slots.filter { it.id !in framework.orderSlotIds }
        for (slot in orderedSlots) {
            if (slot.id == framework.checkBeforeSlotId) checkAt = cookingSteps.size
            val choice = selections[slot.id] ?: continue
            val custom = customLines(slot, choice)
            val picked = when {
                !slot.multiple && custom.isNotEmpty() -> emptyList()
                slot.multiple -> choice.optionIds.distinct()
                else -> choice.optionIds.take(1)
            }.mapNotNull { id -> components[id]?.takeIf { resolved(slot, id) } }
            for (part in picked) {
                if (part.id !in used) {
                    used += part.id
                    if (part.yield.isNotBlank() || part.use.isNotBlank()) {
                        yieldNotes += listOf(part.title, part.yield, part.use).filter { it.isNotBlank() }.joinToString(": ")
                    }
                }
                val lines = scaledLines(part, servings)
                if (lines.map { it.text } != part.ingredients) rescaled = true
                ingredients += lines
                safetyOf(part.tipIds).forEach { safetyByText.putIfAbsent(it.text, it) }
                cookingSteps += part.steps
            }
            if (slot.step.isNotBlank() && picked.isNotEmpty() && picked.all { it.steps.isEmpty() }) cookingSteps += CookingStep(slot.step)
            val rawHere = picked.filter { it.meat != MeatState.COOKED }
            if (rawHere.isNotEmpty()) {
                raw += rawHere
                afterRaw = cookingSteps.size
            }
            ingredients += custom.map { Line(it, servings != null) }
        }
        val checks = raw.distinctBy { if (it.meat == MeatState.OTHER_RAW) it.id else it.meat.name }.map(::meatCheck)
        cookingSteps.addAll(maxOf(checkAt ?: cookingSteps.size, afterRaw), checks)
        cookingSteps += framework.assemblySteps
        safetyOf(framework.tipIds).forEach { safetyByText.putIfAbsent(it.text, it) }

        val steps = mutableListOf<String>()
        val learning = mutableListOf<RecipeLearning>()
        val occurrences = mutableMapOf<String, Int>()
        for (step in cookingSteps) {
            val text = step.text.trim()
            if (text.isEmpty()) continue
            val occurrence = occurrences[text] ?: 0
            occurrences[text] = occurrence + 1
            steps += text
            val safety = safetyOf(step.tipIds)
            safety.forEach { safetyByText.putIfAbsent(it.text, it) }
            learning += RecipeLearning(text, occurrence, step.tipIds, step.guideIds, safety)
        }
        val kept = ingredients.map { Line(it.text.trim(), it.fixed) }.filter { it.text.isNotEmpty() }
        val rawIngredients = kept.map { it.text }
        val problems = mutableListOf<String>()
        if (rawIngredients.size > RecipeRules.INGREDIENTS_MAX) problems += "This recipe has more than ${RecipeRules.INGREDIENTS_MAX} ingredient lines. Remove a part or shorten your own entries."
        if (steps.size > RecipeRules.STEPS_MAX) problems += "This recipe has more than ${RecipeRules.STEPS_MAX} steps. Remove a part and try again."
        if (rawIngredients.any { it.length > RecipeRules.INGREDIENT_MAX }) problems += "An ingredient line is longer than ${RecipeRules.INGREDIENT_MAX} characters. Shorten it before saving."
        if (steps.any { it.length > RecipeRules.STEP_MAX }) problems += "A step is longer than ${RecipeRules.STEP_MAX} characters. Shorten it before saving."
        val note = yieldNotes.joinToString("\n")
        if (note.length > BaseRules.NOTE_MAX) problems += "The component notes are too long. Remove a part and try again."
        if (problems.isNotEmpty()) return FrameworkBuild(problems = problems)
        val cleanLearning = learning.filter { it.tipIds.isNotEmpty() || it.guideIds.isNotEmpty() || it.safety.isNotEmpty() }
        val stepSafety = cleanLearning.flatMap { it.safety }.map { it.text }.toSet()
        return FrameworkBuild(
            checks = checks.map { it.text },
            stepsStateAmounts = rescaled && steps.any { STATED_AMOUNT.containsMatchIn(it) },
            recipe = Recipe(
                id = "",
                name = framework.title,
                category = framework.category,
                servings = servings,
                ingredients = rawIngredients,
                fixedIngredients = kept.filter { it.fixed }.map { it.text }.distinct(),
                steps = steps,
                note = note,
                frameworkId = framework.id,
                componentIds = used,
                learning = cleanLearning,
                safety = safetyByText.values.filter { it.text !in stepSafety },
            ),
        )
    }
}
