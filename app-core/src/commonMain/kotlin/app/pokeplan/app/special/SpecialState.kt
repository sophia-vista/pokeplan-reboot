package app.pokeplan.app.special

import app.pokeplan.core.special.SpecialWay
import kotlinx.serialization.Serializable

@Serializable
data class SpecialMeeting(val id: String, val way: SpecialWay, val speciesIds: List<Int>, val module: String = "")

@Serializable
data class SpecialState(
    val progress: Map<String, Int> = emptyMap(),
    val roamer: Int = 0,
    val roamerModule: String = "",
    val sightings: Int = 0,
    val ruin: String = "",
    val keys: Set<Int> = emptySet(),
    val milestones: Set<String> = emptySet(),
    val waiting: List<SpecialMeeting> = emptyList(),
    val pastDay: Long = 0,
    val serial: Int = 0,
)
