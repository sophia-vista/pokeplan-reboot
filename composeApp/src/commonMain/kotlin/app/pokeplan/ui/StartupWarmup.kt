package app.pokeplan.ui

import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.theme.PmdFont

@Suppress("UNUSED_EXPRESSION")
internal suspend fun warmStartup() {
    Dex.species
    Dex.forms
    Dex.evolutions
    PmdFont.load()
}
