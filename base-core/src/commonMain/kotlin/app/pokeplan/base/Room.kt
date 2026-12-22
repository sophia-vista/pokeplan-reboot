package app.pokeplan.base

import kotlinx.serialization.Serializable

@Serializable
data class Placement(val id: String, val x: Int, val y: Int)
