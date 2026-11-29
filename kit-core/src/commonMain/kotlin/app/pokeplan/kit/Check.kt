package app.pokeplan.kit

/** The answer of a rule that accepts or refuses an input; every life module's rules share it. */
sealed interface Check {
    data object Ok : Check
    data class Refused(val reason: String) : Check
}
