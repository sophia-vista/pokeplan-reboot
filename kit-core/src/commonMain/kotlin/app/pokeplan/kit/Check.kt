package app.pokeplan.kit

sealed interface Check {
    data object Ok : Check
    data class Refused(val reason: String) : Check
}
