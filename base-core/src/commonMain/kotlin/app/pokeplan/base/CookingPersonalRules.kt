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
    )

    fun checkComponent(c: PersonalComponent): Check {
        (BaseRules.checkTitle(c.name, "component") as? Check.Refused)?.let { return it }
        if (c.ingredients.size > RecipeRules.INGREDIENTS_MAX || c.steps.size > RecipeRules.STEPS_MAX) return Check.Refused("That component is too long.")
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
