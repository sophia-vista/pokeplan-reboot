package app.pokeplan.base

import app.pokeplan.kit.Check
import app.pokeplan.kit.Names

object CookingPersonalRules {
    const val ITEMS_MAX = 200
    const val NOTE_MAX = BaseRules.NOTE_MAX

    fun ingredientLines(text: String): List<String> = RecipeRules.ingredientLines(text)

    fun stepLines(text: String): List<String> = RecipeRules.stepLines(text)

    fun tidyComponent(c: PersonalComponent): PersonalComponent = c.copy(
        name = Names.tidy(c.name, RecipeRules.NAME_MAX),
        summary = Names.tidy(c.summary, BaseRules.NOTE_MAX),
        slotIds = c.slotIds.map(String::trim).filter(String::isNotEmpty).distinct().take(50),
        ingredients = RecipeRules.ingredientLines(c.ingredients.joinToString("\n")),
        steps = RecipeRules.stepLines(c.steps.joinToString("\n")),
        type = Names.tidy(c.type, BaseRules.TITLE_MAX),
        servings = c.servings?.takeIf { it in 1..RecipeRules.SERVINGS_MAX },
        batch = c.batch?.map(String::trim)?.filter(String::isNotEmpty)?.distinct(),
    )

    const val SLOTS_MAX = 20

    fun tidyFramework(f: PersonalFramework): PersonalFramework {
        val slots = f.slots.map { s ->
            s.copy(
                name = Names.tidy(s.name, RecipeRules.NAME_MAX),
                types = s.types.map(String::trim).filter(String::isNotEmpty).distinct(),
                step = s.step.trim().take(RecipeRules.STEP_MAX),
            )
        }
        return f.copy(
            name = Names.tidy(f.name, RecipeRules.NAME_MAX),
            slots = slots,
            checkBeforeSlotId = f.checkBeforeSlotId.takeIf { id -> slots.any { it.id == id } }.orEmpty(),
            finalSteps = RecipeRules.stepLines(f.finalSteps.joinToString("\n")),
        )
    }

    fun checkFramework(f: PersonalFramework): Check {
        (BaseRules.checkTitle(f.name, "framework") as? Check.Refused)?.let { return it }
        if (f.slots.isEmpty()) return Check.Refused("Add at least one slot.")
        if (f.slots.size > SLOTS_MAX) return Check.Refused("A framework holds $SLOTS_MAX slots.")
        if (f.slots.any { it.name.isBlank() }) return Check.Refused("Name every slot.")
        if (f.slots.any { it.types.isEmpty() }) return Check.Refused("Pick a type for every slot.")
        return Check.Ok
    }

    fun checkComponent(c: PersonalComponent): Check {
        (BaseRules.checkTitle(c.name, "part") as? Check.Refused)?.let { return it }
        if (c.ingredients.size > RecipeRules.INGREDIENTS_MAX || c.steps.size > RecipeRules.STEPS_MAX) return Check.Refused("That part is too long.")
        return Check.Ok
    }

    fun tidySubstitution(s: PersonalSubstitution): PersonalSubstitution = s.copy(
        ingredient = Names.tidy(s.ingredient, RecipeRules.NAME_MAX),
        use = Names.tidy(s.use, BaseRules.TITLE_MAX),
        targetIds = s.targetIds.map(String::trim).filter(String::isNotEmpty).distinct().take(100),
        alternative = Names.tidy(s.alternative, RecipeRules.NAME_MAX),
        amount = Names.tidy(s.amount, BaseRules.TITLE_MAX),
        changes = Names.tidy(s.changes, BaseRules.NOTE_MAX),
        caution = Names.tidy(s.caution, BaseRules.NOTE_MAX),
    )

    fun checkSubstitution(s: PersonalSubstitution): Check {
        (BaseRules.checkTitle(s.ingredient, "ingredient") as? Check.Refused)?.let { return it }
        (BaseRules.checkTitle(s.alternative, "substitute") as? Check.Refused)?.let { return it }
        return Check.Ok
    }

    fun tidyNote(targetId: String, text: String): CookingNote = CookingNote(targetId.trim().take(120), Names.tidy(text, NOTE_MAX))
}
