package app.pokeplan.app.platform

import app.pokeplan.plan.Place

interface PlaceServices {
    val available: Boolean

    fun watching(): Boolean

    fun ask(done: (Boolean) -> Unit)

    fun watch(places: List<Place>)
}
